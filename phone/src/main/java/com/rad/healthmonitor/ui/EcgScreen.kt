package com.rad.healthmonitor.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rad.healthmonitor.data.EcgRecording
import com.rad.healthmonitor.data.EcgStore
import kotlin.math.max
import kotlin.math.roundToInt

private const val DP_PER_SECOND = 90
private const val DP_PER_MV = 44

@Composable
private fun EcgWave(rec: EcgRecording, modifier: Modifier = Modifier) {
    val widthDp = (rec.seconds * DP_PER_SECOND).roundToInt().coerceAtLeast(200)
    Box(modifier.horizontalScroll(rememberScrollState())) {
        Canvas(Modifier.width(widthDp.dp).height(190.dp)) {
            val pps = DP_PER_SECOND.dp.toPx()
            val h = this.size.height
            val w = this.size.width
            drawRect(Color(0xFF1B0F24))
            var x = 0f
            val minor = pps * 0.04f
            var i = 0
            while (x <= w) {
                val major = i % 5 == 0
                drawLine(Rose.copy(alpha = if (major) 0.28f else 0.10f), Offset(x, 0f), Offset(x, h), if (major) 1.2f else 0.6f)
                x += minor
                i++
            }
            var y = 0f
            val perMv = DP_PER_MV.dp.toPx()
            var j = 0
            while (y <= h) {
                val major = j % 5 == 0
                drawLine(Rose.copy(alpha = if (major) 0.28f else 0.10f), Offset(0f, y), Offset(w, y), if (major) 1.2f else 0.6f)
                y += minor
                j++
            }
            val mean = rec.mv.average().toFloat()
            val mid = h / 2f
            val step = max(1, rec.hz / 125)
            val path = Path()
            var k = 0
            var first = true
            while (k < rec.mv.size) {
                val px = k.toFloat() / rec.hz * pps
                val py = (mid - (rec.mv[k] - mean) * perMv).coerceIn(2f, h - 2f)
                if (first) { path.moveTo(px, py); first = false } else path.lineTo(px, py)
                k += step
            }
            drawPath(path, Rose, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun EcgScreen(pad: PaddingValues, onBack: () -> Unit) {
    val recs by EcgStore.recordings.collectAsState()
    var sel by remember { mutableIntStateOf(0) }
    val rec = recs.getOrNull(sel) ?: recs.firstOrNull()
    DetailPage("ECG", pad, onBack) {
        item {
            InfoCard(
                "How to record",
                "Open Rad Health Monitor on your watch, tap ECG and Start. Rest your arm on a table, touch the top button with a finger of your other hand and hold still for 30 seconds.",
            )
        }
        if (rec == null) {
            item { InfoCard("No ECG yet", "Your recordings will appear here after the watch sends them.") }
        } else {
            item {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = Card) {
                    Column(Modifier.padding(16.dp)) {
                        Text(fmtTime(rec.t), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("${rec.seconds.roundToInt()} s · ${rec.hz} Hz · swipe the trace sideways", fontSize = 12.sp, color = Mist)
                        Spacer(Modifier.height(12.dp))
                        EcgWave(rec, Modifier.fillMaxWidth())
                    }
                }
            }
            if (recs.size > 1) {
                item {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        recs.forEachIndexed { index, r ->
                            FilterChip(
                                selected = rec === r,
                                onClick = { sel = index },
                                label = { Text(fmtTime(r.t)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Rose.copy(alpha = 0.35f),
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }
                }
            }
        }
        item {
            Disclaimer(
                "This is the raw ECG trace only. Rad Health Monitor does not analyse rhythm or look for atrial fibrillation. Use Samsung Health Monitor for that, and see a doctor about any concern.",
            )
        }
    }
}
