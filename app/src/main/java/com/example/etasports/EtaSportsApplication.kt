package com.example.etasports

import android.app.Application
import com.example.etasports.alarm.ReminderScheduler
import com.example.etasports.di.AppContainer

class EtaSportsApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderScheduler.ensureChannels(this)
        // Alarms do not survive a reinstall or a cleared app: aim the next one now.
        container.reminders.reschedule()
    }
}
