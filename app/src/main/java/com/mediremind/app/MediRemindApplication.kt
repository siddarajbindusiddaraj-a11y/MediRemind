package com.mediremind.app

import android.app.Application
import com.mediremind.app.data.local.MediRemindDatabase
import com.mediremind.app.data.preferences.SettingsPreferences
import com.mediremind.app.data.repository.MediRemindRepository
import com.mediremind.app.notifications.NotificationHelper
import com.mediremind.app.notifications.ReminderScheduler

/**
 * Application dependency container holding persistent Room, preferences,
 * alarm scheduler, and repository singletons.
 */
class AppContainer(application: Application) {
    val database: MediRemindDatabase = MediRemindDatabase.getInstance(application)
    val settingsPreferences: SettingsPreferences = SettingsPreferences(application)
    val reminderScheduler: ReminderScheduler = ReminderScheduler(application, settingsPreferences)
    val repository: MediRemindRepository = MediRemindRepository(
        medicineDao = database.medicineDao(),
        historyDao = database.historyDao(),
        alarmScheduler = reminderScheduler
    )
}

/**
 * Application entry point for MediRemind.
 */
class MediRemindApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createNotificationChannel(this)
    }
}
