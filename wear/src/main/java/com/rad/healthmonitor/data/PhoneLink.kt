package com.rad.healthmonitor.data

import android.content.Context
import com.google.android.gms.wearable.Wearable
import java.nio.ByteBuffer

/** Streams readings to the Rad Health Monitor phone app over the Wearable Data Layer. */
object PhoneLink {
    private var nodeIds: List<String> = emptyList()
    private var lastRefresh = 0L

    fun refresh(ctx: Context) {
        lastRefresh = System.currentTimeMillis()
        Wearable.getNodeClient(ctx.applicationContext).connectedNodes
            .addOnSuccessListener { nodes ->
                nodeIds = nodes.map { it.id }
                HealthStore.linked.value = nodes.isNotEmpty()
                HealthStore.nodeName.value = nodes.firstOrNull()?.displayName ?: ""
            }
            .addOnFailureListener {
                nodeIds = emptyList()
                HealthStore.linked.value = false
            }
    }

    fun send(ctx: Context, bpm: Int, steps: Int) {
        if (System.currentTimeMillis() - lastRefresh > 10_000) refresh(ctx)
        val data = "${System.currentTimeMillis()}|$bpm|$steps".toByteArray()
        val client = Wearable.getMessageClient(ctx.applicationContext)
        nodeIds.forEach { client.sendMessage(it, "/rad/hr", data) }
    }

    /** Sends a finished ECG to the phone. Returns false when no phone is connected. */
    fun sendEcg(ctx: Context, ts: Long, hz: Int, mv: FloatArray): Boolean {
        if (nodeIds.isEmpty()) return false
        val bb = ByteBuffer.allocate(12 + mv.size * 2)
        bb.putLong(ts)
        bb.putInt(hz)
        for (v in mv) bb.putShort((v * 1000f).coerceIn(-32767f, 32767f).toInt().toShort())
        val client = Wearable.getMessageClient(ctx.applicationContext)
        nodeIds.forEach { client.sendMessage(it, "/rad/ecg", bb.array()) }
        return true
    }
}
