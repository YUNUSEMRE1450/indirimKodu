package com.example.indirimkodu

import android.app.Application
import com.example.indirimkodu.di.AppContainer
import com.example.indirimkodu.notification.NotificationHelper
import com.example.indirimkodu.worker.ReminderScheduler

class KuponApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        ReminderScheduler.schedule(this)
    }
}
