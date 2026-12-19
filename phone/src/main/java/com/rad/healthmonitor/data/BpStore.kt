package com.rad.healthmonitor.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow

data class BpReading(val t: Long, val sys: Int, val dia: Int, val pulse: Int, val source: String)

/** Blood-pressure readings typed in by the user (for example from a cuff). */
object BpStore {
    val manual = MutableStateFlow<List<BpReading>>(emptyList())
    private var prefs: SharedPreferences? = null

    @Synchronized
    fun init(ctx: Context) {
        if (prefs != null) return
        val p = ctx.applicationContext.getSharedPreferences("rad_bp", Context.MODE_PRIVATE)
        prefs = p
        manual.value = (p.getString("list", "") ?: "").split(";").mapNotNull { item ->
            val a = item.split(",")
            val t = a.getOrNull(0)?.toLongOrNull()
            val s = a.getOrNull(1)?.toIntOrNull()
            val d = a.getOrNull(2)?.toIntOrNull()
            val pl = a.getOrNull(3)?.toIntOrNull() ?: 0
            if (t != null && s != null && d != null) BpReading(t, s, d, pl, "Manual") else null
        }
    }

    @Synchronized
    fun add(r: BpReading) {
        manual.value = (manual.value + r).sortedBy { it.t }.takeLast(500)
        prefs?.edit()?.putString("list", manual.value.joinToString(";") { "${it.t},${it.sys},${it.dia},${it.pulse}" })?.apply()
    }
}
