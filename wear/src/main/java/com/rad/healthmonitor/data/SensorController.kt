package com.rad.healthmonitor.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import java.time.LocalDate

/** Reads heart rate and steps from the watch sensors. */
class SensorController(ctx: Context) : SensorEventListener {
    private val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val heart: Sensor? = sm.getDefaultSensor(Sensor.TYPE_HEART_RATE)
    private val stepSensor: Sensor? = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val prefs = ctx.getSharedPreferences("rad_watch", Context.MODE_PRIVATE)
    private var stepsOn = false

    var onHeartSample: ((Int) -> Unit)? = null

    val hasHeartSensor: Boolean get() = heart != null

    fun startHeart() {
        val s = heart ?: return
        sm.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL)
        HealthStore.measuring.value = true
    }

    fun stopHeart() {
        heart?.let { sm.unregisterListener(this, it) }
        HealthStore.measuring.value = false
        HealthStore.bpm.value = 0
    }

    fun startSteps() {
        val s = stepSensor ?: return
        if (stepsOn) return
        stepsOn = true
        sm.registerListener(this, s, SensorManager.SENSOR_DELAY_UI)
    }

    fun release() {
        sm.unregisterListener(this)
        stepsOn = false
        HealthStore.measuring.value = false
    }

    override fun onSensorChanged(e: SensorEvent) {
        when (e.sensor.type) {
            Sensor.TYPE_HEART_RATE -> {
                val v = e.values[0].toInt()
                if (v > 0 && e.accuracy != SensorManager.SENSOR_STATUS_NO_CONTACT) {
                    HealthStore.contact.value = true
                    HealthStore.addSample(v)
                    onHeartSample?.invoke(v)
                } else {
                    HealthStore.contact.value = false
                }
            }
            Sensor.TYPE_STEP_COUNTER -> onSteps(e.values[0])
        }
    }

    private fun onSteps(total: Float) {
        val today = LocalDate.now().toString()
        var base = prefs.getFloat("base", -1f)
        if (prefs.getString("day", "") != today || base < 0f || total < base) {
            base = total
            prefs.edit().putString("day", today).putFloat("base", base).apply()
        }
        HealthStore.steps.value = (total - base).toInt()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
