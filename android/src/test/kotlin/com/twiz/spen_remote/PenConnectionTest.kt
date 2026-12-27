package com.twiz.spen_remote

import android.app.Activity
import io.flutter.plugin.common.MethodChannel.Result
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class PenConnectionTest {
    /** Behaves like Samsung's SDK 1.0.1: one connection for the whole app. */
    private class FakeSdk : PenSdk {
        override var isAvailable = true
        override val isBound get() = boundThrough != null

        var hasBluetoothPen = true
        var boundThrough: Activity? = null
        var binds = 0
        lateinit var reportConnected: () -> Unit
        lateinit var reportFailed: (Int) -> Unit

        override fun connect(activity: Activity, onConnected: () -> Unit, onFailed: (Int) -> Unit) {
            check(boundThrough == null) { "Bound twice" }
            if (!hasBluetoothPen) return
            binds++
            boundThrough = activity
            reportConnected = onConnected
            reportFailed = onFailed
        }

        override fun disconnect(activity: Activity) {
            // Android throws when another context unbinds the service.
            assertSame(boundThrough, activity, "unbound through the wrong activity")
            boundThrough = null
        }
    }

    /** Like Flutter, refuses a second answer. */
    private class Reply : Result {
        var answer: String? = null
            private set

        override fun success(result: Any?) = set("success")
        override fun error(code: String, message: String?, details: Any?) = set(code)
        override fun notImplemented() = set("notImplemented")

        private fun set(text: String) {
            check(answer == null) { "Reply already submitted" }
            answer = text
        }
    }

    private val sdk = FakeSdk()
    private val lost = mutableListOf<String>()
    private var timeout: (() -> Unit)? = null
    private val screen = Activity()
    private val connection = newConnection().apply { attach(screen) }

    private fun newConnection() = PenConnection(
        sdk = sdk,
        delay = { _, action ->
            timeout = action
            ({ timeout = null })
        },
        onLost = { code, _ -> lost += code },
    )

    private fun connect(to: PenConnection = connection) = Reply().also(to::connect)

    @AfterTest
    fun close() = connection.disconnect()

    @Test
    fun `connect answers once the pen is ready`() {
        val reply = connect()
        assertNull(reply.answer)

        sdk.reportConnected()

        assertEquals("success", reply.answer)
        assertNull(timeout)
    }

    @Test
    fun `a pen service that restarts does not answer the same connect again`() {
        val reply = connect()
        sdk.reportConnected()
        sdk.reportConnected()

        assertEquals("success", reply.answer)
        assertEquals("success", connect().answer)
        assertEquals(1, sdk.binds)
    }

    @Test
    fun `a connect during a try waits for it`() {
        val replies = listOf(connect(), connect())
        assertEquals(listOf(null, null), replies.map { it.answer })

        sdk.reportConnected()

        assertEquals(listOf("success", "success"), replies.map { it.answer })
        assertEquals(1, sdk.binds)
    }

    @Test
    fun `after a failure the next connect really tries again`() {
        val failed = connect()
        sdk.reportFailed(-2)
        assertEquals("CONNECT_FAILED", failed.answer)
        assertEquals(listOf("CONNECT_FAILED"), lost)
        assertEquals(false, sdk.isBound)

        val second = connect()
        assertNull(second.answer)
        sdk.reportConnected()
        assertEquals("success", second.answer)
    }

    @Test
    fun `a pen service that never replies fails the connect`() {
        val reply = connect()
        val lateSuccess = sdk.reportConnected

        timeout!!()
        assertEquals("CONNECT_FAILED", reply.answer)
        assertEquals(false, sdk.isBound)

        lateSuccess()
        assertNull(connect().answer)
    }

    @Test
    fun `a connection lost after it was ready is reported and can be made again`() {
        connect()
        sdk.reportConnected()
        sdk.reportFailed(-2)

        assertEquals(listOf("CONNECT_FAILED"), lost)
        assertNull(connect().answer)
        assertEquals(2, sdk.binds)
    }

    @Test
    fun `phones without a supported pen are told so`() {
        sdk.hasBluetoothPen = false
        assertEquals("NOT_SUPPORTED", connect().answer)

        sdk.hasBluetoothPen = true
        val reply = connect()
        sdk.reportFailed(-1)
        assertEquals("NOT_SUPPORTED", reply.answer)

        sdk.isAvailable = false
        assertEquals("NOT_SUPPORTED", connect().answer)
        assertEquals(emptyList(), lost)
    }

    @Test
    fun `disconnect is safe when nothing is connected`() {
        connection.disconnect()
        connection.disconnect()
        assertEquals(false, sdk.isBound)
    }

    @Test
    fun `disconnect ends a try and answers its connect`() {
        val reply = connect()
        connection.disconnect()

        assertEquals("CONNECT_FAILED", reply.answer)
        assertEquals(false, sdk.isBound)
        assertEquals(emptyList(), lost)
    }

    @Test
    fun `the pen is released when Android destroys the app`() {
        connect()
        sdk.reportConnected()

        connection.detachActivity()
        assertEquals(false, sdk.isBound)

        connection.disconnect()
        connection.attach(Activity())
        assertEquals(1, sdk.binds)
    }

    @Test
    fun `the pen follows the app to a new activity`() {
        connect()
        sdk.reportConnected()
        val rotated = Activity()

        connection.detachActivity()
        connection.attach(rotated)

        assertSame(rotated, sdk.boundThrough)
        sdk.reportConnected()
        assertEquals("success", connect().answer)
    }

    @Test
    fun `a connect under way survives a new activity`() {
        val reply = connect()
        connection.detachActivity()
        connection.attach(Activity())
        assertNull(reply.answer)

        sdk.reportConnected()
        assertEquals("success", reply.answer)
    }

    @Test
    fun `a new activity does not connect a pen nobody asked for`() {
        connection.detachActivity()
        connection.attach(Activity())
        assertEquals(0, sdk.binds)
    }

    @Test
    fun `the newest engine gets the pen and keeps it when the older one closes`() {
        connect()
        sdk.reportConnected()
        val newScreen = Activity()
        val newer = newConnection().apply { attach(newScreen) }

        val reply = connect(newer)
        sdk.reportConnected()
        connection.detachActivity()
        connection.disconnect()

        assertEquals("success", reply.answer)
        assertSame(newScreen, sdk.boundThrough)
        newer.disconnect()
    }

    @Test
    fun `connect without an activity is refused`() {
        connection.detachActivity()
        assertEquals("NO_ACTIVITY", connect().answer)
    }
}
