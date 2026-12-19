package com.rad.healthmonitor.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import com.rad.healthmonitor.data.HcRepo
import com.rad.healthmonitor.data.HcStatus
import com.rad.healthmonitor.data.SleepNight
import kotlinx.coroutines.launch

private val StageAwake = Color(0xFFFF6A3D)
private val StageRem = Color(0xFFE05CFF)
private val StageLight = Color(0xFF8E7BFF)
private val StageDeep = Color(0xFF4B2FBF)
private val StageColors = listOf(StageAwake, StageRem, StageLight, StageDeep)
private val StageNames = listOf("Awake", "REM", "Light", "Deep")

/** Asks for Health Connect access, or explains why it isn't available. */
@Composable
fun HcConnectCard() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val status by HcRepo.status.collectAsState()
    val launcher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        scope.launch { HcRepo.refresh(ctx) }
    }
    when (status) {
        HcStatus.Ready -> Unit
        HcStatus.Checking -> Unit
        HcStatus.NeedsPermission -> InfoCardWithButton(
            "Connect Health Connect",
            "Rad Health Monitor can read sleep, oxygen and blood pressure that Samsung Health shares with Health Connect.",
            "Allow access",
        ) { launcher.launch(HcRepo.permissions) }
        HcStatus.UpdateNeeded -> InfoCard("Update Health Connect", "Health Connect needs an update from Google Play before Rad Health Monitor can read your data.")
        HcStatus.Unavailable -> InfoCard(
            "Health Connect not available",
            "On Android 13 or older, install Health Connect from Google Play. Then in Samsung Health turn on sharing data to Health Connect.",
        )
    }
}

@Composable
private fun InfoCardWithButton(title: String, body: String, button: String, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = Card) {
        Column(Modifier.padding(18.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(body, fontSize = 13.sp, color = Mist)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = Rose)) { Text(button) }
        }
    }
}

@Composable
private fun Hypnogram(night: SleepNight, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val total = (night.end - night.start).coerceAtLeast(1L).toFloat()
        val rowH = this.size.height / 4f
        for (i in 0 until 4) {
            drawRoundRect(
                Color.White.copy(alpha = 0.04f),
                Offset(0f, i * rowH + 3f),
                Size(this.size.width, rowH - 6f),
                CornerRadius(8f, 8f),
            )
        }
        night.stages.forEach { s ->
            val x = (s.start - night.start) / total * this.size.width
            val w = ((s.end - s.start) / total * this.size.width).coerceAtLeast(2f)
            drawRoundRect(
                StageColors[s.group],
                Offset(x, s.group * rowH + 3f),
                Size(w, rowH - 6f),
                CornerRadius(8f, 8f),
            )
        }
    }
}

@Composable
fun SleepScreen(pad: PaddingValues, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val status by HcRepo.status.collectAsState()
    val night by HcRepo.night.collectAsState()

    DetailPage("Sleep", pad, onBack) {
        item { HcConnectCard() }
        val n = night
        if (n != null) {
            item {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), color = Card) {
                    Column(Modifier.padding(24.dp)) {
                        Text("Time asleep", fontSize = 12.sp, color = Mist)
                        Text(fmtHm(n.asleepMinutes), fontSize = 48.sp, fontWeight = FontWeight.Bold)
                        Text("${fmtClock(n.start)} – ${fmtClock(n.end)}", fontSize = 13.sp, color = Mist)
                        if (n.stages.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    StageNames.forEachIndexed { i, name ->
                                        Text(name, fontSize = 10.sp, color = StageColors[i], modifier = Modifier.height(30.dp))
                                    }
                                }
                                Hypnogram(n, Modifier.weight(1f).height(120.dp).padding(start = 12.dp))
                            }
                        }
                    }
                }
            }
            if (n.stages.isNotEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (g in 0 until 4) {
                            StatCard(StageNames[g], fmtHm(n.minutes(g)), "", Modifier.weight(1f))
                        }
                    }
                }
            }
            if (n.spo2Avg != null && n.spo2Min != null) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatCard("Oxygen avg", "${n.spo2Avg}%", "SpO₂ while asleep", Modifier.weight(1f))
                        StatCard("Oxygen lowest", "${n.spo2Min}%", "SpO₂ while asleep", Modifier.weight(1f))
                    }
                }
            }
        } else if (status == HcStatus.Ready) {
            item {
                InfoCard(
                    "No sleep found",
                    "Nothing in the last 48 hours. Wear your watch to bed and make sure Samsung Health shares sleep with Health Connect.",
                )
            }
        }
        item {
            InfoCardWithButton(
                "Sleep apnea & irregular rhythm",
                "These checks use Samsung's medically cleared algorithms and only exist inside Samsung Health Monitor. Rad Health Monitor cannot run them.",
                "Open Samsung Health Monitor",
            ) { openSamsungMonitor(ctx) }
        }
        item { Disclaimer("Sleep data is for general wellness only and cannot diagnose sleep apnea or any other condition.") }
    }
}
