package com.rad.healthmonitor.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant
import java.time.temporal.ChronoUnit

enum class HcStatus { Checking, Unavailable, UpdateNeeded, NeedsPermission, Ready }

/** group: 0 awake, 1 REM, 2 light, 3 deep */
class SleepStage(val start: Long, val end: Long, val group: Int)

class SleepNight(
    val start: Long,
    val end: Long,
    val stages: List<SleepStage>,
    val spo2Avg: Int?,
    val spo2Min: Int?,
) {
    fun minutes(group: Int): Int = (stages.filter { it.group == group }.sumOf { it.end - it.start } / 60_000L).toInt()
    val asleepMinutes: Int
        get() = if (stages.isEmpty()) ((end - start) / 60_000L).toInt() else minutes(1) + minutes(2) + minutes(3)
}

/** Reads sleep, blood pressure and oxygen saturation that Samsung Health shares with Health Connect. */
object HcRepo {
    val status = MutableStateFlow(HcStatus.Checking)
    val night = MutableStateFlow<SleepNight?>(null)
    val bp = MutableStateFlow<List<BpReading>>(emptyList())

    val permissions: Set<String> = setOf(
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(BloodPressureRecord::class),
        HealthPermission.getReadPermission(OxygenSaturationRecord::class),
    )

    private fun groupOf(type: Int): Int = when (type) {
        6 -> 1
        4, 2 -> 2
        5 -> 3
        else -> 0
    }

    suspend fun refresh(ctx: Context) {
        val sdk = HealthConnectClient.getSdkStatus(ctx)
        if (sdk == HealthConnectClient.SDK_UNAVAILABLE) { status.value = HcStatus.Unavailable; return }
        if (sdk == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED) { status.value = HcStatus.UpdateNeeded; return }
        try {
            val client = HealthConnectClient.getOrCreate(ctx)
            val granted = client.permissionController.getGrantedPermissions()
            if (granted.intersect(permissions).isEmpty()) { status.value = HcStatus.NeedsPermission; return }
            val now = Instant.now()

            if (HealthPermission.getReadPermission(SleepSessionRecord::class) in granted) {
                val sessions = client.readRecords(
                    ReadRecordsRequest(
                        recordType = SleepSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(now.minus(48, ChronoUnit.HOURS), now),
                    )
                ).records
                val s = sessions.maxByOrNull { it.endTime }
                if (s == null) {
                    night.value = null
                } else {
                    var avg: Int? = null
                    var min: Int? = null
                    if (HealthPermission.getReadPermission(OxygenSaturationRecord::class) in granted) {
                        val ox = client.readRecords(
                            ReadRecordsRequest(
                                recordType = OxygenSaturationRecord::class,
                                timeRangeFilter = TimeRangeFilter.between(s.startTime, s.endTime),
                            )
                        ).records.map { it.percentage.value }
                        if (ox.isNotEmpty()) { avg = ox.average().toInt(); min = ox.min().toInt() }
                    }
                    night.value = SleepNight(
                        s.startTime.toEpochMilli(),
                        s.endTime.toEpochMilli(),
                        s.stages.map { SleepStage(it.startTime.toEpochMilli(), it.endTime.toEpochMilli(), groupOf(it.stage)) },
                        avg, min,
                    )
                }
            }

            if (HealthPermission.getReadPermission(BloodPressureRecord::class) in granted) {
                bp.value = client.readRecords(
                    ReadRecordsRequest(
                        recordType = BloodPressureRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(now.minus(30, ChronoUnit.DAYS), now),
                    )
                ).records.map {
                    BpReading(
                        it.time.toEpochMilli(),
                        it.systolic.inMillimetersOfMercury.toInt(),
                        it.diastolic.inMillimetersOfMercury.toInt(),
                        0,
                        "Health Connect",
                    )
                }
            }
            status.value = HcStatus.Ready
        } catch (e: Exception) {
            status.value = HcStatus.Unavailable
        }
    }
}
