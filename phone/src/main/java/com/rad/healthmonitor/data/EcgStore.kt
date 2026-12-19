package com.rad.healthmonitor.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import java.nio.ByteBuffer

/** One 30-second ECG waveform recorded on the watch. [mv] is in millivolts. */
class EcgRecording(val t: Long, val hz: Int, val mv: FloatArray) {
    val seconds: Float get() = mv.size.toFloat() / hz
}

object EcgStore {
    val recordings = MutableStateFlow<List<EcgRecording>>(emptyList())
    private var dir: File? = null

    @Synchronized
    fun init(ctx: Context) {
        if (dir != null) return
        val d = File(ctx.applicationContext.filesDir, "ecg").apply { mkdirs() }
        dir = d
        recordings.value = (d.listFiles() ?: emptyArray())
            .mapNotNull { f -> try { parse(f.readBytes()) } catch (e: Exception) { null } }
            .sortedByDescending { it.t }
    }

    /** Packet layout: long timestamp, int Hz, then one short per sample (microvolts / 1). */
    fun parse(bytes: ByteArray): EcgRecording? {
        if (bytes.size < 14) return null
        val bb = ByteBuffer.wrap(bytes)
        val t = bb.long
        val hz = bb.int
        if (hz <= 0) return null
        val n = (bytes.size - 12) / 2
        val mv = FloatArray(n) { bb.short / 1000f }
        return EcgRecording(t, hz, mv)
    }

    @Synchronized
    fun add(ctx: Context, bytes: ByteArray) {
        init(ctx)
        val rec = parse(bytes) ?: return
        val d = dir ?: return
        File(d, "${rec.t}.bin").writeBytes(bytes)
        recordings.value = (listOf(rec) + recordings.value).take(20)
        (d.listFiles() ?: emptyArray()).sortedByDescending { it.name }.drop(20).forEach { it.delete() }
    }
}
