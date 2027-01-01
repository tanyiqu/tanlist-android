package com.tanyiqu.tanlist

import android.app.Application
import com.tanyiqu.tanlist.reminder.Notifications
import com.tanyiqu.tanlist.work.WorkScheduler
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TanListApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannel(this)
        WorkScheduler.ensurePeriodic(this)
    }
}
