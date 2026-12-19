package com.rad.healthmonitor.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val Rose = Color(0xFFFF3B5C)
val Pink = Color(0xFFE05CFF)
val Violet = Color(0xFF7C4DFF)
val Ink = Color(0xFF0B0712)
val Card = Color(0xFF171022)
val Mist = Color(0xFFB8B3C7)
val Ember = Color(0xFFFF6A3D)

val RadBrush = Brush.linearGradient(listOf(Ember, Rose, Pink, Violet))

@Composable
fun RadTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Rose,
            secondary = Violet,
            tertiary = Pink,
            background = Ink,
            surface = Card,
            onBackground = Color.White,
            onSurface = Color.White,
        ),
        content = content,
    )
}

fun zoneOf(bpm: Int): Pair<String, Color> = when {
    bpm <= 0 -> "—" to Mist
    bpm < 60 -> "Low" to Color(0xFF6EA8FF)
    bpm <= 100 -> "Normal" to Color(0xFF4ADE80)
    bpm <= 140 -> "Elevated" to Color(0xFFFFB84D)
    else -> "High" to Rose
}

fun heartPath(w: Float, h: Float): Path = Path().apply {
    moveTo(w * 0.5f, h * 0.90f)
    cubicTo(w * 0.10f, h * 0.60f, w * 0.04f, h * 0.24f, w * 0.26f, h * 0.15f)
    cubicTo(w * 0.40f, h * 0.10f, w * 0.50f, h * 0.20f, w * 0.50f, h * 0.30f)
    cubicTo(w * 0.50f, h * 0.20f, w * 0.60f, h * 0.10f, w * 0.74f, h * 0.15f)
    cubicTo(w * 0.96f, h * 0.24f, w * 0.90f, h * 0.60f, w * 0.50f, h * 0.90f)
    close()
}

/** Heart that beats at the real BPM (slow idle pulse when bpm == 0). */
@Composable
fun PulseHeart(bpm: Int, heartSize: Dp, modifier: Modifier = Modifier) {
    val period = if (bpm > 0) (60000 / bpm).coerceIn(350, 2000) else 1500
    val transition = rememberInfiniteTransition(label = "pulse")
    val beat by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(period / 2, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "beat",
    )
    Canvas(modifier.size(heartSize)) {
        val w = this.size.width
        val h = this.size.height
        scale(beat) {
            drawPath(
                heartPath(w, h),
                Brush.linearGradient(listOf(Ember, Rose, Pink, Violet), start = Offset(0f, 0f), end = Offset(w, h)),
                style = Stroke(w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            val ecg = Path().apply {
                moveTo(w * 0.10f, h * 0.56f)
                lineTo(w * 0.30f, h * 0.56f)
                lineTo(w * 0.37f, h * 0.48f)
                lineTo(w * 0.44f, h * 0.72f)
                lineTo(w * 0.52f, h * 0.30f)
                lineTo(w * 0.60f, h * 0.62f)
                lineTo(w * 0.66f, h * 0.52f)
                lineTo(w * 0.72f, h * 0.56f)
                lineTo(w * 0.90f, h * 0.56f)
            }
            drawPath(ecg, Color.White, style = Stroke(w * 0.05f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun StepsRing(steps: Int, goal: Int, ringSize: Dp, strokeWidth: Dp = 10.dp) {
    val progress by animateFloatAsState((steps.toFloat() / goal).coerceIn(0f, 1f), tween(900), label = "ring")
    Canvas(Modifier.size(ringSize)) {
        val sw = strokeWidth.toPx()
        val arc = Size(this.size.width - sw, this.size.height - sw)
        val tl = Offset(sw / 2, sw / 2)
        drawArc(Color(0xFF2A1F3A), 0f, 360f, false, topLeft = tl, size = arc, style = Stroke(sw, cap = StrokeCap.Round))
        rotate(-90f) {
            drawArc(
                brush = Brush.sweepGradient(listOf(Ember, Rose, Pink, Violet, Ember)),
                startAngle = 0f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = tl,
                size = arc,
                style = Stroke(sw, cap = StrokeCap.Round),
            )
        }
    }
}

/** Smooth gradient line chart with soft fill. */
@Composable
fun TrendChart(values: List<Int>, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val lo = (values.min() - 5).toFloat()
        val hi = (values.max() + 5).toFloat()
        val range = (hi - lo).coerceAtLeast(1f)
        val dx = this.size.width / (values.size - 1)
        fun yOf(v: Int) = this.size.height - (v - lo) / range * this.size.height
        val line = Path()
        val fill = Path()
        var px = 0f
        var py = 0f
        values.forEachIndexed { i, v ->
            val x = i * dx
            val y = yOf(v)
            if (i == 0) {
                line.moveTo(x, y); fill.moveTo(x, this.size.height); fill.lineTo(x, y)
            } else {
                line.cubicTo(px + dx / 2, py, x - dx / 2, y, x, y)
                fill.cubicTo(px + dx / 2, py, x - dx / 2, y, x, y)
            }
            px = x; py = y
        }
        fill.lineTo(this.size.width, this.size.height)
        fill.close()
        drawPath(fill, Brush.verticalGradient(listOf(Rose.copy(alpha = 0.35f), Color.Transparent)))
        drawPath(
            line,
            Brush.horizontalGradient(listOf(Violet, Pink, Rose)),
            style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(Rose, 5.dp.toPx(), Offset(px, py))
        drawCircle(Color.White, 2.dp.toPx(), Offset(px, py))
    }
}
