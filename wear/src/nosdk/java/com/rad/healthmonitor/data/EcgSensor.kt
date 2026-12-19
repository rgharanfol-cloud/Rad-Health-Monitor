package com.rad.healthmonitor.data

import android.content.Context

/** Used when wear/libs has no Samsung SDK file: ECG is unavailable. */
object EcgSensor {
    val available: Boolean = false
    fun start(ctx: Context) {
        EcgSession.fail("Samsung Health Sensor SDK file is missing.")
    }
    fun stop() {}
}
