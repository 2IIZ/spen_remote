package com.twiz.spen_remote

import android.app.Activity
import com.samsung.android.sdk.penremote.SpenRemote
import io.flutter.plugin.common.MethodChannel.Result

/** Runs an action later, unless the returned function is called first. */
internal typealias Delay = (millis: Long, action: () -> Unit) -> () -> Unit

/**
 * One Flutter engine's connection to the pen. Runs on the main thread.
 *
 * Every call gets exactly one answer, and a try that fails is always closed, so
 * the next one starts afresh. The connection follows the engine from one
 * activity to the next, because the SDK binds its service through an activity.
 *
 * [onLost] hears about each connection that fails on a phone that supports the
 * pen, including one that fails after "connect" was answered.
 */
internal class PenConnection(
    private val sdk: PenSdk,
    private val delay: Delay,
    private val onLost: (code: String, message: String) -> Unit,
) {
    private var activity: Activity? = null

    /** The activity the SDK is bound through, while it is. */
    private var boundThrough: Activity? = null

    /** Tells the current try's callbacks from those of a closed one. */
    private var attempt: Any? = null
    private var isConnected = false
    private var cancelTimeout: (() -> Unit)? = null

    /** The "connect" calls that wait for the current try. */
    private val waiting = mutableListOf<Result>()

    /** Whether to connect again as soon as there is an activity. */
    private var resumes = false

    fun attach(activity: Activity) {
        this.activity = activity
        if (resumes) open(activity)
    }

    fun detachActivity() {
        activity = null
        resumes = resumes || attempt != null
        close()
    }

    fun connect(result: Result) {
        if (!sdk.isAvailable) {
            result.error(NOT_SUPPORTED, "This is not a supported Samsung device", null)
            return
        }
        val activity = activity
        when {
            activity == null -> result.error("NO_ACTIVITY", "Activity context not available", null)
            isConnected -> result.success(null)
            else -> {
                waiting += result
                if (attempt == null) open(activity)
            }
        }
    }

    /** Also answers the "connect" calls that still wait. */
    fun disconnect() {
        resumes = false
        close()
        answerWaiting { it.error(CONNECT_FAILED, "Disconnected before the S Pen was ready", null) }
    }

    private fun open(activity: Activity) {
        resumes = false
        // The SDK holds one connection for the whole app: the newest engine gets it.
        owner?.disconnect()
        owner = this

        val current = Any()
        attempt = current
        boundThrough = activity
        sdk.connect(
            activity,
            onConnected = { if (attempt === current) connected() },
            onFailed = { error -> if (attempt === current) failed(error) },
        )
        if (attempt !== current || isConnected) return
        if (!sdk.isBound) {
            failed(SpenRemote.Error.UNSUPPORTED_DEVICE)
            return
        }
        cancelTimeout = delay(CONNECT_TIMEOUT_MILLIS) {
            if (attempt === current) lose(CONNECT_FAILED, "The S Pen service did not reply")
        }
    }

    private fun connected() {
        isConnected = true
        stopTimeout()
        answerWaiting { it.success(null) }
    }

    private fun failed(error: Int) = when (error) {
        SpenRemote.Error.UNSUPPORTED_DEVICE ->
            lose(NOT_SUPPORTED, "This device does not support the S Pen Remote")
        else -> lose(CONNECT_FAILED, "Connection failed with error code $error")
    }

    private fun lose(code: String, message: String) {
        close()
        answerWaiting { it.error(code, message, null) }
        if (code == CONNECT_FAILED) onLost(code, message)
    }

    private fun close() {
        stopTimeout()
        attempt = null
        isConnected = false
        val activity = boundThrough ?: return
        boundThrough = null
        if (sdk.isBound) sdk.disconnect(activity)
        if (owner === this) owner = null
    }

    private fun stopTimeout() {
        cancelTimeout?.invoke()
        cancelTimeout = null
    }

    private fun answerWaiting(answer: (Result) -> Unit) {
        val results = waiting.toList()
        waiting.clear()
        results.forEach(answer)
    }

    private companion object {
        const val NOT_SUPPORTED = "NOT_SUPPORTED"
        const val CONNECT_FAILED = "CONNECT_FAILED"

        /** Binding takes far less when it works. */
        const val CONNECT_TIMEOUT_MILLIS = 5000L

        var owner: PenConnection? = null
    }
}
