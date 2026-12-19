package com.rad.healthmonitor.data

import kotlinx.coroutines.flow.MutableStateFlow

data class Sample(val t: Long, val bpm: Int)

const val STEP_GOAL = 8000

/** Live state shared between the sensors, the UI and the phone link. */
object HealthStore {
    val bpm = MutableStateFlow(0)
    val measuring = MutableStateFlow(false)
    val contact = MutableStateFlow(true)
    val steps = MutableStateFlow(0)
    val samples = MutableStateFlow<List<Sample>>(emptyList())
    val linked = MutableStateFlow(false)
    val nodeName = MutableStateFlow("")

    fun addSample(b: Int) {
        bpm.value = b
        samples.value = (samples.value + Sample(System.currentTimeMillis(), b)).takeLast(300)
    }
}
