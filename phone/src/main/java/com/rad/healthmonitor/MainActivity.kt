package com.rad.healthmonitor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rad.healthmonitor.data.PhoneStore
import com.rad.healthmonitor.ui.RadPhoneApp
import com.rad.healthmonitor.ui.RadTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        PhoneStore.init(applicationContext)
        setContent { RadTheme { RadPhoneApp() } }
    }

    override fun onStop() {
        PhoneStore.save()
        super.onStop()
    }
}
