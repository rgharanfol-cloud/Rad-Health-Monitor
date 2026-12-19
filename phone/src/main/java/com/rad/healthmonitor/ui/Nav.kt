package com.rad.healthmonitor.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.wearable.Wearable
import com.rad.healthmonitor.R
import com.rad.healthmonitor.data.HcRepo
import com.rad.healthmonitor.data.PhoneStore
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Dest { Home, Heart, Ecg, Bp, Sleep, Watch }

fun refreshNodes(ctx: Context) {
    Wearable.getNodeClient(ctx).connectedNodes
        .addOnSuccessListener { nodes ->
            PhoneStore.connected.value = nodes.isNotEmpty()
            PhoneStore.nodeName.value = nodes.firstOrNull()?.displayName ?: ""
        }
        .addOnFailureListener {
            PhoneStore.connected.value = false
            PhoneStore.nodeName.value = ""
        }
}

fun fmtTime(ms: Long): String = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(ms))
fun fmtClock(ms: Long): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ms))
fun fmtHm(minutes: Int): String = if (minutes >= 60) "${minutes / 60}h ${minutes % 60}m" else "${minutes}m"

@Composable
fun RadPhoneApp() {
    var dest by rememberSaveable { mutableStateOf(Dest.Home) }
    val ctx = LocalContext.current
    LaunchedEffect(Unit) {
        while (true) {
            refreshNodes(ctx)
            delay(5000)
        }
    }
    LaunchedEffect(Unit) { HcRepo.refresh(ctx) }
    BackHandler(dest != Dest.Home) { dest = Dest.Home }
    Scaffold(containerColor = Ink) { pad ->
        AnimatedContent(
            targetState = dest,
            transitionSpec = {
                if (targetState == Dest.Home) {
                    (fadeIn(tween(250)) + slideInHorizontally(tween(300)) { -it / 5 }) togetherWith
                        (fadeOut(tween(200)) + slideOutHorizontally(tween(300)) { it / 4 })
                } else {
                    (fadeIn(tween(250)) + slideInHorizontally(tween(300)) { it / 4 }) togetherWith
                        (fadeOut(tween(200)) + slideOutHorizontally(tween(300)) { -it / 5 })
                }
            },
            label = "nav",
        ) { d ->
            val back = { dest = Dest.Home }
            when (d) {
                Dest.Home -> HomeScreen(pad) { dest = it }
                Dest.Heart -> HeartScreen(pad, back)
                Dest.Ecg -> EcgScreen(pad, back)
                Dest.Bp -> BpScreen(pad, back)
                Dest.Sleep -> SleepScreen(pad, back)
                Dest.Watch -> WatchScreen(pad, back)
            }
        }
    }
}

fun listPadding(pad: PaddingValues) = PaddingValues(
    start = 20.dp, end = 20.dp,
    top = pad.calculateTopPadding() + 8.dp,
    bottom = pad.calculateBottomPadding() + 28.dp,
)

@Composable
fun DetailPage(title: String, pad: PaddingValues, onBack: () -> Unit, content: LazyListScope.() -> Unit) {
    LazyColumn(contentPadding = listPadding(pad), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(Card).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Spacer(Modifier.width(14.dp))
                Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
        }
        content()
    }
}

@Composable
fun Header(connected: Boolean, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            painterResource(R.drawable.logo_tile), null,
            Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Rad Health Monitor", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, fontSize = 12.sp, color = Mist)
        }
        StatusPill(connected)
    }
}

@Composable
fun StatusPill(connected: Boolean) {
    val c = if (connected) Color(0xFF4ADE80) else Mist
    Row(
        Modifier.clip(CircleShape).background(c.copy(alpha = 0.14f)).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(c))
        Spacer(Modifier.width(6.dp))
        Text(if (connected) "Watch linked" else "Not linked", fontSize = 12.sp, color = c)
    }
}

@Composable
fun StatCard(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(24.dp), color = Card) {
        Column(Modifier.padding(16.dp)) {
            Text(label, fontSize = 12.sp, color = Mist)
            Spacer(Modifier.height(6.dp))
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(unit, fontSize = 11.sp, color = Mist)
        }
    }
}

@Composable
fun InfoCard(title: String, body: String, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = Card) {
        Column(Modifier.padding(18.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(body, fontSize = 13.sp, color = Mist)
        }
    }
}

@Composable
fun Disclaimer(text: String) {
    Text(text, fontSize = 11.sp, color = Mist)
}

/** Fades and slides a card in, one after another. */
@Composable
fun Stagger(index: Int, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * 70L)
        shown = true
    }
    AnimatedVisibility(shown, enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 6 }) { content() }
}

@Composable
fun FeatureCard(
    title: String,
    subtitle: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Surface(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = Card,
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) { icon() }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, fontSize = 12.sp, color = Mist)
            }
            Text(value, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Mist)
        }
    }
}
