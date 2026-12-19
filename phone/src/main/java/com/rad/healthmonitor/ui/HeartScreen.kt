package com.rad.healthmonitor.ui

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rad.healthmonitor.data.PhoneStore
import com.rad.healthmonitor.data.STEP_GOAL
import kotlinx.coroutines.delay

@Composable
fun HeartScreen(pad: PaddingValues, onBack: () -> Unit) {
    val bpm by PhoneStore.bpm.collectAsState()
    val steps by PhoneStore.steps.collectAsState()
    val last by PhoneStore.lastTs.collectAsState()
    val samples by PhoneStore.samples.collectAsState()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    var hours by rememberSaveable { mutableIntStateOf(1) }
    val live = bpm > 0 && now - last < 15_000
    val shown by animateIntAsState(bpm, tween(600), label = "bpm")
    val (zoneLabel, zoneColor) = zoneOf(if (live) bpm else 0)
    val values = remember(samples, hours, now / 30_000) {
        samples.filter { it.t > now - hours * 3_600_000L }.map { it.bpm }
    }
    val chartValues = remember(values) {
        if (values.size <= 120) values else {
            val step = values.size / 120.0
            List(120) { i -> values[(i * step).toInt()] }
        }
    }

    DetailPage("Heart rate", pad, onBack) {
        item {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF4A1736), Color(0xFF1E1247)))),
            ) {
                Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(if (bpm > 0) "$shown" else "--", fontSize = 64.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Text("BPM", fontSize = 14.sp, color = Mist, modifier = Modifier.padding(bottom = 12.dp))
                        }
                        Text(
                            if (live) zoneLabel else if (bpm > 0) "Last reading" else "Start measuring on your watch",
                            fontSize = 13.sp, color = if (live) zoneColor else Mist,
                        )
                    }
                    PulseHeart(if (live) bpm else 0, 96.dp)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "1 h", 6 to "6 h", 24 to "24 h").forEach { (h, label) ->
                    FilterChip(
                        selected = hours == h,
                        onClick = { hours = h },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Rose.copy(alpha = 0.35f),
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }
        }
        item {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = Card) {
                Column(Modifier.padding(20.dp)) {
                    if (values.size < 2) {
                        Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                            Text("No readings in this range yet.", color = Mist, fontSize = 13.sp)
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${values.max()} max", fontSize = 12.sp, color = Mist)
                            Text("${values.size} readings", fontSize = 12.sp, color = Mist)
                        }
                        Spacer(Modifier.height(8.dp))
                        TrendChart(chartValues, Modifier.fillMaxWidth().height(180.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("${values.min()} min", fontSize = 12.sp, color = Mist)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Average", if (values.isEmpty()) "--" else "${values.average().toInt()}", "BPM", Modifier.weight(1f))
                StatCard("Lowest", if (values.isEmpty()) "--" else "${values.min()}", "BPM", Modifier.weight(1f))
                StatCard("Highest", if (values.isEmpty()) "--" else "${values.max()}", "BPM", Modifier.weight(1f))
            }
        }
        item {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = Card) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center) {
                        StepsRing(steps, STEP_GOAL, 84.dp, 9.dp)
                        Text("${(steps * 100 / STEP_GOAL).coerceAtMost(100)}%", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.width(20.dp))
                    Column {
                        Text("Steps", fontSize = 12.sp, color = Mist)
                        Text("$steps", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                        Text("Goal $STEP_GOAL", fontSize = 11.sp, color = Mist)
                    }
                }
            }
        }
    }
}
