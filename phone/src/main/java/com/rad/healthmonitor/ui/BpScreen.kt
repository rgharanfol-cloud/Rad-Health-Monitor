package com.rad.healthmonitor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rad.healthmonitor.data.BpReading
import com.rad.healthmonitor.data.BpStore
import com.rad.healthmonitor.data.HcRepo

/** Category thresholds as published by the American Heart Association. */
fun bpCategory(sys: Int, dia: Int): Pair<String, Color> = when {
    sys > 180 || dia > 120 -> "Very high · seek medical care" to Color(0xFFFF3B5C)
    sys >= 140 || dia >= 90 -> "High · stage 2" to Color(0xFFFF6A3D)
    sys >= 130 || dia >= 80 -> "High · stage 1" to Color(0xFFFFB84D)
    sys >= 120 -> "Elevated" to Color(0xFFFFD84D)
    else -> "Normal" to Color(0xFF4ADE80)
}

@Composable
fun BpScreen(pad: PaddingValues, onBack: () -> Unit) {
    val manual by BpStore.manual.collectAsState()
    val hc by HcRepo.bp.collectAsState()
    val all = (manual + hc).sortedByDescending { it.t }
    val latest = all.firstOrNull()
    var adding by remember { mutableStateOf(false) }

    DetailPage("Blood pressure", pad, onBack) {
        item {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), color = Card) {
                Column(Modifier.padding(24.dp)) {
                    if (latest == null) {
                        Text("No readings yet", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("Add a reading from your cuff, or connect Health Connect below.", fontSize = 13.sp, color = Mist)
                    } else {
                        val (label, color) = bpCategory(latest.sys, latest.dia)
                        Text("Latest · ${fmtTime(latest.t)}", fontSize = 12.sp, color = Mist)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("${latest.sys}/${latest.dia}", fontSize = 56.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            Text("mmHg", fontSize = 14.sp, color = Mist, modifier = Modifier.padding(bottom = 10.dp))
                        }
                        Text(
                            label, fontSize = 13.sp, color = color,
                            modifier = Modifier.clip(CircleShape).background(color.copy(alpha = 0.14f)).padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { adding = true }, colors = ButtonDefaults.buttonColors(containerColor = Rose)) {
                        Text("Add reading")
                    }
                }
            }
        }
        val chart = all.take(14).reversed().map { it.sys }
        if (chart.size >= 2) {
            item {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = Card) {
                    Column(Modifier.padding(20.dp)) {
                        Text("Systolic trend", fontSize = 13.sp, color = Mist)
                        Spacer(Modifier.height(8.dp))
                        TrendChart(chart, Modifier.fillMaxWidth().height(140.dp))
                    }
                }
            }
        }
        item { HcConnectCard() }
        if (all.isNotEmpty()) {
            item { Text("History", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            items(all.take(12)) { r ->
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Card) {
                    Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${r.sys}/${r.dia} mmHg", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("${fmtTime(r.t)} · ${r.source}", fontSize = 11.sp, color = Mist)
                        }
                        val c = bpCategory(r.sys, r.dia).second
                        Text(bpCategory(r.sys, r.dia).first.substringBefore(" ·"), fontSize = 12.sp, color = c)
                    }
                }
            }
        }
        item {
            Disclaimer(
                "Samsung's own watch blood-pressure feature needs calibration with a cuff and is only available inside Samsung Health Monitor. Rad Health Monitor does not measure blood pressure; it shows cuff readings you add and readings Samsung Health shares with Health Connect. Categories follow American Heart Association ranges and are not a diagnosis.",
            )
        }
    }

    if (adding) AddBpDialog(onDismiss = { adding = false })
}

@Composable
private fun AddBpDialog(onDismiss: () -> Unit) {
    var sys by remember { mutableStateOf("") }
    var dia by remember { mutableStateOf("") }
    var pulse by remember { mutableStateOf("") }
    val s = sys.toIntOrNull()
    val d = dia.toIntOrNull()
    val p = pulse.toIntOrNull() ?: 0
    val valid = s != null && d != null && s in 60..260 && d in 30..160 && s > d && p in 0..220
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add blood pressure") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val kb = KeyboardOptions(keyboardType = KeyboardType.Number)
                OutlinedTextField(sys, { sys = it.filter(Char::isDigit).take(3) }, label = { Text("Systolic (top number)") }, singleLine = true, keyboardOptions = kb)
                OutlinedTextField(dia, { dia = it.filter(Char::isDigit).take(3) }, label = { Text("Diastolic (bottom number)") }, singleLine = true, keyboardOptions = kb)
                OutlinedTextField(pulse, { pulse = it.filter(Char::isDigit).take(3) }, label = { Text("Pulse (optional)") }, singleLine = true, keyboardOptions = kb)
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    BpStore.add(BpReading(System.currentTimeMillis(), s!!, d!!, p, "Manual"))
                    onDismiss()
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
