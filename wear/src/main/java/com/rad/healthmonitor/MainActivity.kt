package com.rad.healthmonitor

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.rad.healthmonitor.data.EcgSensor
import com.rad.healthmonitor.data.EcgSession
import com.rad.healthmonitor.data.HealthStore
import com.rad.healthmonitor.data.PhoneLink
import com.rad.healthmonitor.data.SensorController
import com.rad.healthmonitor.ui.RadWearApp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var sensors: SensorController
    private var pendingStart = false
    private var pendingEcg = false

    private val permissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.ACTIVITY_RECOGNITION] == true) sensors.startSteps()
        if (result[Manifest.permission.BODY_SENSORS] == true) {
            if (pendingStart) sensors.startHeart()
            if (pendingEcg) EcgSensor.start(applicationContext)
        }
        pendingStart = false
        pendingEcg = false
    }

    private fun granted(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sensors = SensorController(applicationContext)
        sensors.onHeartSample = { bpm -> PhoneLink.send(applicationContext, bpm, HealthStore.steps.value) }

        if (granted(Manifest.permission.ACTIVITY_RECOGNITION)) {
            sensors.startSteps()
        } else {
            permissions.launch(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION, Manifest.permission.BODY_SENSORS))
        }
        PhoneLink.refresh(applicationContext)

        lifecycleScope.launch {
            HealthStore.measuring.collect { on ->
                if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        setContent {
            RadWearApp(
                onToggleMeasure = ::toggleMeasure,
                onRefreshLink = { PhoneLink.refresh(applicationContext) },
                onStartEcg = ::startEcg,
            )
        }
    }

    private fun toggleMeasure() {
        if (HealthStore.measuring.value) {
            sensors.stopHeart()
            return
        }
        if (!granted(Manifest.permission.BODY_SENSORS)) {
            pendingStart = true
            permissions.launch(arrayOf(Manifest.permission.BODY_SENSORS, Manifest.permission.ACTIVITY_RECOGNITION))
            return
        }
        sensors.startHeart()
    }

    private fun startEcg() {
        if (HealthStore.measuring.value) sensors.stopHeart()
        if (!granted(Manifest.permission.BODY_SENSORS)) {
            pendingEcg = true
            permissions.launch(arrayOf(Manifest.permission.BODY_SENSORS, Manifest.permission.ACTIVITY_RECOGNITION))
            return
        }
        EcgSensor.start(applicationContext)
    }

    override fun onStop() {
        if (EcgSession.active) EcgSession.cancel()
        if (HealthStore.measuring.value) sensors.stopHeart()
        super.onStop()
    }

    override fun onDestroy() {
        sensors.release()
        super.onDestroy()
    }
}
