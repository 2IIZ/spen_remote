package com.twiz.spen_remote

import android.app.Activity
import com.samsung.android.sdk.penremote.AirMotionEvent
import com.samsung.android.sdk.penremote.ButtonEvent
import com.samsung.android.sdk.penremote.SpenRemote
import com.samsung.android.sdk.penremote.SpenUnit
import com.samsung.android.sdk.penremote.SpenUnitManager

/** The part of Samsung's SDK that [PenConnection] drives. */
internal interface PenSdk {
    /** Whether this phone has the system classes the SDK calls. */
    val isAvailable: Boolean

    /** True from the moment the SDK starts binding to its service, even if that fails. */
    val isBound: Boolean

    /**
     * Starts connecting. [onConnected] is called again each time the pen service
     * restarts. On a phone without a Bluetooth S Pen nothing starts and neither
     * callback is called.
     */
    fun connect(activity: Activity, onConnected: () -> Unit, onFailed: (Int) -> Unit)

    /** Only works with the activity given to [connect]. */
    fun disconnect(activity: Activity)
}

/** Samsung's SDK, with the pen's events passed on to [onEvent] from any thread. */
internal class SamsungPenSdk(private val onEvent: (Map<String, Any>) -> Unit) : PenSdk {
    override val isAvailable: Boolean by lazy {
        try {
            Class.forName("com.samsung.android.feature.SemFloatingFeature")
            true
        } catch (e: ClassNotFoundException) {
            false
        }
    }

    override val isBound: Boolean
        get() = SpenRemote.getInstance().isConnected

    override fun connect(activity: Activity, onConnected: () -> Unit, onFailed: (Int) -> Unit) {
        SpenRemote.getInstance().connect(
            activity,
            object : SpenRemote.ConnectionResultCallback {
                override fun onSuccess(manager: SpenUnitManager) {
                    listen(manager)
                    onConnected()
                }

                override fun onFailure(error: Int) = onFailed(error)
            },
        )
    }

    override fun disconnect(activity: Activity) = SpenRemote.getInstance().disconnect(activity)

    private fun listen(manager: SpenUnitManager) {
        manager.getUnit(SpenUnit.TYPE_BUTTON)?.let { unit ->
            manager.registerSpenEventListener({ event ->
                onEvent(mapOf("type" to "button", "action" to ButtonEvent(event).action))
            }, unit)
        }
        manager.getUnit(SpenUnit.TYPE_AIR_MOTION)?.let { unit ->
            manager.registerSpenEventListener({ event ->
                val motion = AirMotionEvent(event)
                onEvent(mapOf("type" to "motion", "dx" to motion.deltaX, "dy" to motion.deltaY))
            }, unit)
        }
    }
}
