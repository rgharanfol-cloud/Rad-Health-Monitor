package com.rad.healthmonitor

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.rad.healthmonitor.data.EcgStore
import com.rad.healthmonitor.data.PhoneStore

/** Receives live heart-rate packets sent by the watch app: "timestamp|bpm|steps". */
class WatchListenerService : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        if (event.path == "/rad/ecg") {
            EcgStore.add(applicationContext, event.data)
            return
        }
        if (event.path != "/rad/hr") return
        val p = String(event.data).split("|")
        if (p.size < 3) return
        val ts = p[0].toLongOrNull() ?: System.currentTimeMillis()
        val bpm = p[1].toIntOrNull() ?: return
        val steps = p[2].toIntOrNull() ?: 0
        PhoneStore.init(applicationContext)
        PhoneStore.onPacket(ts, bpm, steps)
    }
}
