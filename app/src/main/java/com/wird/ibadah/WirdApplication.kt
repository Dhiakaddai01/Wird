package com.wird.ibadah

import android.app.Application
import com.wird.ibadah.system.NotificationHelper

class WirdApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
    }
}
