package com.rad.healthmonitor.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow

data class Sample(val t: Long, val bpm: Int)

const val STEP_GOAL = 8000

/** Holds everything the watch streams to the phone, and persists the history. */
object PhoneStore {
    val bpm = MutableStateFlow(0)
    val steps = MutableStateFlow(0)
    val lastTs = MutableStateFlow(0L)
    val samples = MutableStateFlow<List<Sample>>(emptyList())
    val connected = MutableStateFlow(false)
    val nodeName = MutableStateFlow("")

    private var prefs: SharedPreferences? = null
    private var sinceSave = 0

    @Synchronized
    fun init(ctx: Context) {
        if (prefs != null) return
        val p = ctx.applicationContext.getSharedPreferences("rad_health", Context.MODE_PRIVATE)
        prefs = p
        val raw = p.getString("samples", "") ?: ""
        val list = raw.split(";").mapNotNull { item ->
            val parts = item.split(",")
            val t = parts.getOrNull(0)?.toLongOrNull()
            val b = parts.getOrNull(1)?.toIntOrNull()
            if (t != null && b != null) Sample(t, b) else null
        }
        samples.value = list
        list.lastOrNull()?.let { bpm.value = it.bpm; lastTs.value = it.t }
        steps.value = p.getInt("steps", 0)
    }

    @Synchronized
    fun onPacket(ts: Long, b: Int, st: Int) {
        bpm.value = b
        steps.value = st
        lastTs.value = ts
        samples.value = (samples.value + Sample(ts, b)).takeLast(3000)
        sinceSave++
        if (sinceSave >= 10) save()
    }

    @Synchronized
    fun save() {
        val p = prefs ?: return
        sinceSave = 0
        p.edit()
            .putString("samples", samples.value.joinToString(";") { "${it.t},${it.bpm}" })
            .putInt("steps", steps.value)
            .apply()
    }
}
