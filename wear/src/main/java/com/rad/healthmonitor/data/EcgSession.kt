package com.rad.healthmonitor.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow

enum class EcgPhase { Idle, Connecting, Waiting, Recording, Done, Error, Unavailable }

data class EcgUi(
    val phase: EcgPhase = EcgPhase.Idle,
    val progress: Float = 0f,
    val wave: List<Float> = emptyList(),
    val message: String = "",
    val sent: Boolean = false,
)

/** Collects a 30-second ECG from whichever sensor source is compiled in and sends it to the phone. */
object EcgSession {
    const val HZ = 500
    const val SECONDS = 30
    private const val TARGET = HZ * SECONDS

    val ui = MutableStateFlow(EcgUi(if (EcgSensor.available) EcgPhase.Idle else EcgPhase.Unavailable))

    private val buf = ArrayList<Float>(TARGET)
    private var appCtx: Context? = null

    private fun idle() = if (EcgSensor.available) EcgPhase.Idle else EcgPhase.Unavailable

    @Synchronized
    fun begin(ctx: Context) {
        buf.clear()
        appCtx = ctx.applicationContext
        ui.value = EcgUi(EcgPhase.Connecting)
    }

    fun waiting() {
        ui.value = EcgUi(EcgPhase.Waiting)
    }

    fun fail(msg: String) {
        ui.value = EcgUi(EcgPhase.Error, message = msg)
    }

    @Synchronized
    fun onSamples(values: List<Float>, leadOff: Boolean) {
        val phase = ui.value.phase
        if (phase != EcgPhase.Waiting && phase != EcgPhase.Recording) return
        if (leadOff) {
            if (phase == EcgPhase.Recording) {
                buf.clear()
                ui.value = EcgUi(EcgPhase.Waiting, message = "Touch lost. Keep your finger on the top button.")
            }
            return
        }
        buf.addAll(values)
        if (buf.size >= TARGET) {
            finish()
            return
        }
        ui.value = EcgUi(EcgPhase.Recording, progress = buf.size.toFloat() / TARGET, wave = buf.takeLast(1000))
    }

    private fun finish() {
        EcgSensor.stop()
        val data = buf.take(TARGET).toFloatArray()
        val sent = appCtx?.let { PhoneLink.sendEcg(it, System.currentTimeMillis(), HZ, data) } ?: false
        ui.value = EcgUi(EcgPhase.Done, progress = 1f, wave = data.toList().takeLast(1000), sent = sent)
    }

    @Synchronized
    fun cancel() {
        EcgSensor.stop()
        buf.clear()
        ui.value = EcgUi(idle())
    }

    val active: Boolean
        get() = ui.value.phase.let { it == EcgPhase.Connecting || it == EcgPhase.Waiting || it == EcgPhase.Recording }
}
