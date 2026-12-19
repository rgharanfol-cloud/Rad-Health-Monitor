package com.rad.healthmonitor.data

import android.content.Context
import com.samsung.android.service.health.tracking.ConnectionListener
import com.samsung.android.service.health.tracking.HealthTracker
import com.samsung.android.service.health.tracking.HealthTrackerException
import com.samsung.android.service.health.tracking.HealthTrackingService
import com.samsung.android.service.health.tracking.data.DataPoint
import com.samsung.android.service.health.tracking.data.HealthTrackerType
import com.samsung.android.service.health.tracking.data.ValueKey

/**
 * ECG through Samsung's Health Sensor SDK (on-demand ECG, ~500 Hz).
 * Needs Developer mode in Samsung's Health Platform on the watch (see README).
 */
object EcgSensor {
    val available: Boolean = true

    private var service: HealthTrackingService? = null
    private var tracker: HealthTracker? = null

    private val trackerListener = object : HealthTracker.TrackerEventListener {
        override fun onDataReceived(list: List<DataPoint>) {
            val values = ArrayList<Float>(list.size)
            var leadOff = false
            for (dp in list) {
                val off: Int = dp.getValue(ValueKey.EcgSet.LEAD_OFF)
                if (off != 0) leadOff = true
                val mv: Float = dp.getValue(ValueKey.EcgSet.ECG)
                values.add(mv)
            }
            EcgSession.onSamples(values, leadOff)
        }

        override fun onFlushCompleted() {}

        override fun onError(error: HealthTracker.TrackerError) {
            EcgSession.fail("ECG sensor error: $error")
        }
    }

    fun start(ctx: Context) {
        EcgSession.begin(ctx)
        val listener = object : ConnectionListener {
            override fun onConnectionSuccess() {
                try {
                    val t = service!!.getHealthTracker(HealthTrackerType.ECG_ON_DEMAND)
                    tracker = t
                    t.setEventListener(trackerListener)
                    EcgSession.waiting()
                } catch (e: Exception) {
                    EcgSession.fail("ECG is not available: ${e.message}")
                }
            }

            override fun onConnectionEnded() {}

            override fun onConnectionFailed(e: HealthTrackerException) {
                EcgSession.fail("Samsung Health Platform is not available (code ${e.errorCode}).")
            }
        }
        service = HealthTrackingService(listener, ctx.applicationContext)
        service?.connectService()
    }

    fun stop() {
        try { tracker?.unsetEventListener() } catch (e: Exception) { }
        try { service?.disconnectService() } catch (e: Exception) { }
        tracker = null
        service = null
    }
}
