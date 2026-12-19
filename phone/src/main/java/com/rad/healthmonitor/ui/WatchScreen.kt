package com.rad.healthmonitor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rad.healthmonitor.data.PhoneStore

@Composable
private fun FeatureRow(name: String, status: String, ok: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), fontSize = 15.sp)
        val c = if (ok) Color(0xFF4ADE80) else Color(0xFFFFB84D)
        Text(
            status, fontSize = 12.sp, color = c,
            modifier = Modifier.clip(CircleShape).background(c.copy(alpha = 0.14f)).padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
fun WatchScreen(pad: PaddingValues, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val connected by PhoneStore.connected.collectAsState()
    val name by PhoneStore.nodeName.collectAsState()
    DetailPage("Watch", pad, onBack) {
        item {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = Card) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        if (connected) (if (name.isNotBlank()) name else "Watch") else "No watch found",
                        fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (connected) "Connected. Open Rad Health Monitor on the watch and tap Heart rate or ECG."
                        else "Make sure the watch is paired, Bluetooth is on, and the watch app is installed.",
                        fontSize = 13.sp, color = Mist,
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = { refreshNodes(ctx) }, colors = ButtonDefaults.buttonColors(containerColor = Rose)) {
                        Text("Check connection")
                    }
                }
            }
        }
        item {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = Card) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                    FeatureRow("Heart rate", "Live", true)
                    FeatureRow("Steps", "Live", true)
                    FeatureRow("ECG trace", "Needs Samsung SDK file", false)
                    FeatureRow("Blood pressure", "Cuff / Health Connect", true)
                    FeatureRow("Sleep", "Health Connect", true)
                    FeatureRow("IHRN & apnea", "Samsung app only", false)
                }
            }
        }
        item {
            Disclaimer("Rad Health Monitor is not a medical device. Readings are for general wellness only and must not be used to diagnose or treat any condition.")
        }
    }
}
