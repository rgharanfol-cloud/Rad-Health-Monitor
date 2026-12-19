package com.rad.healthmonitor.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListScope
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.Vignette
import androidx.wear.compose.material.VignettePosition
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.rad.healthmonitor.data.EcgPhase
import com.rad.healthmonitor.data.EcgSession
import com.rad.healthmonitor.data.HealthStore
import com.rad.healthmonitor.data.STEP_GOAL
import kotlinx.coroutines.launch
import kotlin.math.ceil

private val ChipBg = Color(0xFF1A1224)

private val RadColors = Colors(
    primary = Rose,
    primaryVariant = Violet,
    secondary = Pink,
    background = Color.Black,
    surface = ChipBg,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White,
)

@Composable
fun RadWearApp(onToggleMeasure: () -> Unit, onRefreshLink: () -> Unit, onStartEcg: () -> Unit) {
    val nav = rememberSwipeDismissableNavController()
    MaterialTheme(colors = RadColors) {
        SwipeDismissableNavHost(navController = nav, startDestination = "home") {
            composable("home") { HomeScreen(nav) }
            composable("hr") { HeartScreen(onToggleMeasure) }
            composable("ecg") { EcgScreen(onStartEcg, onRefreshLink) }
            composable("steps") { StepsScreen() }
            composable("trend") { TrendScreen() }
            composable("link") { LinkScreen(onRefreshLink) }
            composable("more") { MoreScreen() }
        }
    }
}

/** Scrollable round-screen page; the physical bezel / crown scrolls it. */
@Composable
private fun RadPage(state: ScalingLazyListState, content: ScalingLazyListScope.() -> Unit) {
    val focus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = { PositionIndicator(scalingLazyListState = state) },
    ) {
        ScalingLazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .onRotaryScrollEvent {
                    scope.launch { state.scrollBy(it.verticalScrollPixels) }
                    true
                }
                .focusRequester(focus)
                .focusable(),
            state = state,
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(top = 34.dp, start = 10.dp, end = 10.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
}

@Composable
private fun NavChip(label: String, secondary: String, accent: Color, onClick: () -> Unit) {
    Chip(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label, maxLines = 1) },
        secondaryLabel = { Text(secondary, maxLines = 1, color = Mist) },
        icon = { Box(Modifier.size(10.dp).clip(CircleShape).background(accent)) },
        colors = ChipDefaults.chipColors(backgroundColor = ChipBg),
    )
}

@Composable
private fun HomeScreen(nav: NavHostController) {
    val bpm by HealthStore.bpm.collectAsState()
    val steps by HealthStore.steps.collectAsState()
    val measuring by HealthStore.measuring.collectAsState()
    val linked by HealthStore.linked.collectAsState()
    val (zone, zoneColor) = zoneOf(bpm)
    val state = rememberScalingLazyListState()
    RadPage(state) {
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).clickable { nav.navigate("hr") },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PulseHeart(if (measuring) bpm else 0, 54.dp)
                Text(if (bpm > 0) "$bpm" else "--", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(if (bpm > 0) "BPM · $zone" else "BPM", fontSize = 11.sp, color = if (bpm > 0) zoneColor else Mist)
            }
        }
        item { NavChip("Heart rate", if (measuring) "Measuring…" else "Tap to measure", Rose) { nav.navigate("hr") } }
        item { NavChip("ECG", "30-second trace", Pink) { nav.navigate("ecg") } }
        item { NavChip("Steps", "$steps today", Ember) { nav.navigate("steps") } }
        item { NavChip("Trend", "Heart rate curve", Pink) { nav.navigate("trend") } }
        item { NavChip("Phone", if (linked) "Connected" else "Not connected", Violet) { nav.navigate("link") } }
        item { NavChip("More", "BP, sleep, IHRN", Mist) { nav.navigate("more") } }
    }
}

@Composable
private fun HeartScreen(onToggle: () -> Unit) {
    val bpm by HealthStore.bpm.collectAsState()
    val measuring by HealthStore.measuring.collectAsState()
    val contact by HealthStore.contact.collectAsState()
    val samples by HealthStore.samples.collectAsState()
    val (zone, zoneColor) = zoneOf(bpm)
    val values = samples.map { it.bpm }
    val state = rememberScalingLazyListState()
    RadPage(state) {
        item { PulseHeart(if (measuring) bpm else 0, 62.dp) }
        item { Text(if (bpm > 0) "$bpm" else "--", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Color.White) }
        item {
            Text(
                when {
                    !measuring -> "Tap start to measure"
                    !contact -> "Wear the watch snugly"
                    bpm > 0 -> "BPM · $zone"
                    else -> "Reading…"
                },
                fontSize = 12.sp, color = if (bpm > 0 && measuring) zoneColor else Mist, textAlign = TextAlign.Center,
            )
        }
        if (values.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    MiniStat("MIN", "${values.min()}")
                    MiniStat("AVG", "${values.average().toInt()}")
                    MiniStat("MAX", "${values.max()}")
                }
            }
        }
        item {
            Chip(
                onClick = onToggle,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (measuring) "Stop" else "Start", fontWeight = FontWeight.SemiBold) },
                colors = ChipDefaults.chipColors(backgroundColor = if (measuring) ChipBg else Rose),
            )
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text(label, fontSize = 9.sp, color = Mist)
    }
}

@Composable
private fun StepsScreen() {
    val steps by HealthStore.steps.collectAsState()
    val state = rememberScalingLazyListState()
    RadPage(state) {
        item {
            Box(contentAlignment = Alignment.Center) {
                StepsRing(steps, STEP_GOAL, 110.dp, 11.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$steps", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("steps", fontSize = 11.sp, color = Mist)
                }
            }
        }
        item { Text("Goal $STEP_GOAL · ${(steps * 100 / STEP_GOAL).coerceAtMost(100)}%", fontSize = 12.sp, color = Mist) }
        item { Text("Counted since the app first saw your step sensor today.", fontSize = 10.sp, color = Mist, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun TrendScreen() {
    val samples by HealthStore.samples.collectAsState()
    val values = samples.map { it.bpm }.takeLast(60)
    val state = rememberScalingLazyListState()
    RadPage(state) {
        item { Text("Heart rate trend", fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.SemiBold) }
        if (values.size < 2) {
            item { Text("Measure your heart rate to see the curve.", fontSize = 12.sp, color = Mist, textAlign = TextAlign.Center) }
        } else {
            item { TrendChart(values, Modifier.fillMaxWidth().height(90.dp)) }
            item {
                Text("${values.min()} – ${values.max()} BPM", fontSize = 12.sp, color = Mist)
            }
        }
    }
}

@Composable
private fun LinkScreen(onRefresh: () -> Unit) {
    val linked by HealthStore.linked.collectAsState()
    val name by HealthStore.nodeName.collectAsState()
    val state = rememberScalingLazyListState()
    LaunchedEffect(Unit) { onRefresh() }
    RadPage(state) {
        item {
            Text(
                if (linked) "Connected" else "Not connected",
                fontSize = 18.sp, fontWeight = FontWeight.Bold,
                color = if (linked) Color(0xFF4ADE80) else Mist,
            )
        }
        item { Text(if (linked && name.isNotBlank()) name else "Phone", fontSize = 12.sp, color = Mist) }
        item {
            Text(
                "Heart rate streams live to the Rad Health Monitor app on your phone.",
                fontSize = 11.sp, color = Mist, textAlign = TextAlign.Center,
            )
        }
        item {
            Chip(
                onClick = onRefresh,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Refresh") },
                colors = ChipDefaults.chipColors(backgroundColor = ChipBg),
            )
        }
    }
}

@Composable
private fun MoreScreen() {
    val state = rememberScalingLazyListState()
    RadPage(state) {
        item { Text("More health data", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center) }
        item { Text("Blood pressure and sleep are on the phone app.", fontSize = 11.sp, color = Mist, textAlign = TextAlign.Center) }
        item { Text("Irregular rhythm alerts and sleep apnea checks only exist in Samsung Health Monitor.", fontSize = 11.sp, color = Mist, textAlign = TextAlign.Center) }
        item { Text("Not a medical device. For general wellness only.", fontSize = 10.sp, color = Mist, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun LiveWave(values: List<Float>, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val mean = values.average().toFloat()
        var lo = Float.MAX_VALUE
        var hi = -Float.MAX_VALUE
        values.forEach { v ->
            val d = v - mean
            if (d < lo) lo = d
            if (d > hi) hi = d
        }
        val range = (hi - lo).coerceAtLeast(0.2f)
        val dx = this.size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * dx
            val y = this.size.height - ((v - mean) - lo) / range * this.size.height
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, Rose, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun EcgScreen(onStart: () -> Unit, onRefreshLink: () -> Unit) {
    val ui by EcgSession.ui.collectAsState()
    val state = rememberScalingLazyListState()
    LaunchedEffect(Unit) { onRefreshLink() }
    DisposableEffect(Unit) { onDispose { EcgSession.cancel() } }
    RadPage(state) {
        item { Text("ECG", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White) }
        when (ui.phase) {
            EcgPhase.Unavailable -> {
                item { Text("ECG needs Samsung's Health Sensor SDK file. See the README (section ECG).", fontSize = 11.sp, color = Mist, textAlign = TextAlign.Center) }
            }
            EcgPhase.Idle -> {
                item { Text("Rest your arm. Touch the top button with a finger of your other hand and hold still for 30 s.", fontSize = 11.sp, color = Mist, textAlign = TextAlign.Center) }
                item {
                    Chip(
                        onClick = onStart,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Start", fontWeight = FontWeight.SemiBold) },
                        colors = ChipDefaults.chipColors(backgroundColor = Rose),
                    )
                }
            }
            EcgPhase.Connecting -> {
                item { Text("Connecting…", fontSize = 12.sp, color = Mist) }
            }
            EcgPhase.Waiting -> {
                item {
                    Text(
                        ui.message.ifBlank { "Touch the top button and hold still." },
                        fontSize = 12.sp, color = Color.White, textAlign = TextAlign.Center,
                    )
                }
                item {
                    Chip(
                        onClick = { EcgSession.cancel() },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Cancel") },
                        colors = ChipDefaults.chipColors(backgroundColor = ChipBg),
                    )
                }
            }
            EcgPhase.Recording -> {
                item {
                    Box(contentAlignment = Alignment.Center) {
                        StepsRing((ui.progress * 100).toInt(), 100, 84.dp, 8.dp)
                        Text("${ceil((1f - ui.progress) * EcgSession.SECONDS).toInt()}s", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                item { LiveWave(ui.wave, Modifier.fillMaxWidth().height(60.dp)) }
                item { Text("Keep still", fontSize = 11.sp, color = Mist) }
            }
            EcgPhase.Done -> {
                item { Text("ECG recorded", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4ADE80)) }
                item { LiveWave(ui.wave, Modifier.fillMaxWidth().height(60.dp)) }
                item {
                    Text(
                        if (ui.sent) "Sent to your phone." else "Phone not connected, so it was not saved.",
                        fontSize = 11.sp, color = Mist, textAlign = TextAlign.Center,
                    )
                }
                item {
                    Chip(
                        onClick = { EcgSession.cancel() },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Again") },
                        colors = ChipDefaults.chipColors(backgroundColor = ChipBg),
                    )
                }
            }
            EcgPhase.Error -> {
                item { Text(ui.message.ifBlank { "Something went wrong." }, fontSize = 11.sp, color = Mist, textAlign = TextAlign.Center) }
                item {
                    Chip(
                        onClick = { EcgSession.cancel() },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Back") },
                        colors = ChipDefaults.chipColors(backgroundColor = ChipBg),
                    )
                }
            }
        }
        item { Text("Trace only, no diagnosis.", fontSize = 9.sp, color = Mist) }
    }
}
