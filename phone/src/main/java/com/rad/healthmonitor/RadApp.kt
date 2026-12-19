package com.rad.healthmonitor

import android.app.Application
import com.rad.healthmonitor.data.BpStore
import com.rad.healthmonitor.data.EcgStore
import com.rad.healthmonitor.data.PhoneStore

class RadApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PhoneStore.init(this)
        BpStore.init(this)
        EcgStore.init(this)
    }
}
