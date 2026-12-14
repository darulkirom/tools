package com.tools.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import com.tools.app.updater.UpdateScheduler
import com.tools.app.updater.UpdateNotifications

@HiltAndroidApp
class ToolsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        UpdateNotifications.createChannel(this)
        UpdateScheduler.schedule(this)
    }
}
