package com.mediremind.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mediremind.app.MediRemindApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives scheduled AlarmManager reminder broadcasts, shows the notification,
 * and schedules the next valid occurrence.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TRIGGER_REMINDER) return
        val medicineId = intent.getLongExtra(EXTRA_MEDICINE_ID, -1L)
        if (medicineId <= 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as MediRemindApplication
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                val medicine = app.container.repository.getMedicineById(medicineId)
                if (medicine != null && medicine.isActive && app.container.settingsPreferences.notificationsEnabled.value) {
                    NotificationHelper.showMedicineReminderNotification(
                        context = context,
                        medicineId = medicine.id,
                        medicineName = medicine.name,
                        dosage = medicine.dosage,
                        hour = medicine.reminderHour,
                        minute = medicine.reminderMinute
                    )
                    app.container.reminderScheduler.schedule(medicine)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_REMINDER = "com.mediremind.app.ACTION_TRIGGER_REMINDER"
        const val EXTRA_MEDICINE_ID = "extra_medicine_id"
        const val EXTRA_MEDICINE_NAME = "extra_medicine_name"
        const val EXTRA_DOSAGE = "extra_dosage"
        const val EXTRA_HOUR = "extra_hour"
        const val EXTRA_MINUTE = "extra_minute"
    }
}
