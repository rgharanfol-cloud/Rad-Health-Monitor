package com.rad.healthmonitor.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rad.healthmonitor.data.BpStore
import com.rad.healthmonitor.data.EcgStore
import com.rad.healthmonitor.data.HcRepo
import com.rad.healthmonitor.data.PhoneStore
import com.rad.healthmonitor.data.STEP_GOAL
import kotlinx.coroutines.delay

const val SAMSUNG_MONITOR_PKG = "com.samsung.android.shealthmonitor"

fun openSamsungMonitor(ctx: Context) {
    val launch = ctx.packageManager.getLaunchIntentForPackage(SAMSUNG_MONITOR_PKG)
    try {
        if (launch != null) {
            ctx.startActivity(launch)
        } else {
            ctx.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$SAMSUNG_MONITOR_PKG"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    } catch (e: Exception) {
        // nothing to open on this phone
    }
}

@Composable
fun HomeScreen(pad: PaddingValues, onOpen: (Dest) -> Unit) {
    val ctx = LocalContext.current
    val bpm by PhoneStore.bpm.collectAsState()
    val steps by PhoneStore.steps.collectAsState()
    val last by PhoneStore.lastTs.collectAsState()
    val connected by PhoneStore.connected.collectAsState()
    val ecgs by EcgStore.recordings.collectAsState()
    val manualBp by BpStore.manual.collectAsState()
    val hcBp by HcRepo.bp.collectAsState()
    val night by HcRepo.night.collectAsState()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val live = bpm > 0 && now - last < 15_000
    val shown by animateIntAsState(bpm, tween(600), label = "bpm")
    val (zoneLabel, zoneColor) = zoneOf(if (live) bpm else 0)
    val latestBp = (manualBp + hcBp).maxByOrNull { it.t }

    LazyColumn(contentPadding = listPadding(pad), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Stagger(0) { Header(connected, if (live) "Live from your watch" else "Waiting for your watch") } }
        item {
            Stagger(1) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF4A1736), Color(0xFF1E1247))))
                        .clickable { onOpen(Dest.Heart) },
                ) {
                    Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Heart rate", fontSize = 13.sp, color = Mist)
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(if (bpm > 0) "$shown" else "--", fontSize = 60.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                Text("BPM", fontSize = 14.sp, color = Mist, modifier = Modifier.padding(bottom = 12.dp))
                            }
                            Text(
                                if (live) zoneLabel else if (bpm > 0) "Last reading" else "Start measuring on your watch",
                                fontSize = 13.sp, color = if (live) zoneColor else Mist,
                            )
                        }
                        PulseHeart(if (live) bpm else 0, 92.dp)
                    }
                }
            }
        }
        item {
            Stagger(2) {
                FeatureCard(
                    "ECG", "Record on your watch",
                    ecgs.firstOrNull()?.let { fmtTime(it.t) } ?: "None yet",
                    Rose, { onOpen(Dest.Ecg) },
                ) { Icon(Icons.Rounded.MonitorHeart, null, tint = Rose) }
            }
        }
        item {
            Stagger(3) {
                FeatureCard(
                    "Blood pressure", "Cuff readings and Health Connect",
                    latestBp?.let { "${it.sys}/${it.dia}" } ?: "—",
                    Pink, { onOpen(Dest.Bp) },
                ) { Icon(Icons.Rounded.Speed, null, tint = Pink) }
            }
        }
        item {
            Stagger(4) {
                FeatureCard(
                    "Sleep", "Stages and oxygen",
                    night?.let { fmtHm(it.asleepMinutes) } ?: "—",
                    Violet, { onOpen(Dest.Sleep) },
                ) { Icon(Icons.Rounded.Bedtime, null, tint = Violet) }
            }
        }
        item {
            Stagger(5) {
                FeatureCard(
                    "IHRN & sleep apnea", "Samsung Health Monitor", "Open",
                    Ember, { openSamsungMonitor(ctx) },
                ) { Icon(Icons.Rounded.Notifications, null, tint = Ember) }
            }
        }
        item {
            Stagger(6) {
                FeatureCard(
                    "Steps", "Goal $STEP_GOAL", "$steps",
                    Rose, { onOpen(Dest.Heart) },
                ) { StepsRing(steps, STEP_GOAL, 34.dp, 4.dp) }
            }
        }
        item {
            Stagger(7) {
                FeatureCard(
                    "Watch", "Connection", if (connected) "Linked" else "Not linked",
                    Mist, { onOpen(Dest.Watch) },
                ) { Icon(Icons.Rounded.Watch, null, tint = Mist) }
            }
        }
    }
}
