package com.mediremind.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mediremind.app.data.local.MedicineEntity
import com.mediremind.app.data.preferences.SettingsPreferences
import com.mediremind.app.domain.AlarmScheduler
import com.mediremind.app.domain.ScheduleCalculator
import java.time.ZonedDateTime

/**
 * Schedules, updates, and cancels medicine reminders using Android AlarmManager.
 */
class ReminderScheduler(
    private val context: Context,
    private val settingsPreferences: SettingsPreferences
) : AlarmScheduler {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    override fun schedule(medicine: MedicineEntity) {
        if (medicine.id <= 0L) return
        if (!medicine.isActive || !settingsPreferences.notificationsEnabled.value) {
            cancel(medicine.id)
            return
        }

        val nextTrigger = ScheduleCalculator.nextTriggerDateTime(
            medicine = medicine,
            fromDateTime = ZonedDateTime.now()
        )
        if (nextTrigger == null) {
            cancel(medicine.id)
            return
        }

        val triggerAtMillis = nextTrigger.toInstant().toEpochMilli()
        val pendingIntent = buildReminderPendingIntent(
            medicineId = medicine.id,
            medicineName = medicine.name,
            dosage = medicine.dosage,
            hour = medicine.reminderHour,
            minute = medicine.reminderMinute
        )

        // Cancel any previous alarm for this medicine before scheduling the updated trigger.
        alarmManager.cancel(pendingIntent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }

    override fun cancel(medicineId: Long) {
        if (medicineId <= 0L) return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TRIGGER_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeForMedicine(medicineId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
        NotificationHelper.cancelNotification(context, medicineId)
    }

    override fun rescheduleAll(medicines: List<MedicineEntity>) {
        medicines.forEach { medicine ->
            if (medicine.isActive && settingsPreferences.notificationsEnabled.value) {
                schedule(medicine)
            } else {
                cancel(medicine.id)
            }
        }
    }

    override fun cancelAll(medicines: List<MedicineEntity>) {
        medicines.forEach { cancel(it.id) }
    }

    private fun buildReminderPendingIntent(
        medicineId: Long,
        medicineName: String,
        dosage: String,
        hour: Int,
        minute: Int
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TRIGGER_REMINDER
            putExtra(ReminderReceiver.EXTRA_MEDICINE_ID, medicineId)
            putExtra(ReminderReceiver.EXTRA_MEDICINE_NAME, medicineName)
            putExtra(ReminderReceiver.EXTRA_DOSAGE, dosage)
            putExtra(ReminderReceiver.EXTRA_HOUR, hour)
            putExtra(ReminderReceiver.EXTRA_MINUTE, minute)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeForMedicine(medicineId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCodeForMedicine(medicineId: Long): Int {
        return (medicineId % Int.MAX_VALUE).toInt().coerceAtLeast(1)
    }
}
