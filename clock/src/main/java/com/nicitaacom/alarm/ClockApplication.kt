package com.nicitaacom.alarm

import android.app.Application
import com.nicitaacom.alarm.data.Store
import com.nicitaacom.alarm.ring.Notifications

class ClockApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Notifications.createChannels(this)
    }
}
