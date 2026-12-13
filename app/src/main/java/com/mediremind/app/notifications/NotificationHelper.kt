package com.mediremind.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mediremind.app.MainActivity
import com.mediremind.app.R
import com.mediremind.app.data.preferences.SettingsPreferences
import com.mediremind.app.domain.ScheduleCalculator

/**
 * Builds and displays medicine reminder notifications with quick Taken/Skip actions.
 */
object NotificationHelper {
    const val CHANNEL_ID = "mediremind_reminders_channel"
    private const val CHANNEL_NAME = "Medicine Reminders"
    private const val CHANNEL_DESC = "Scheduled medicine dosage alerts and reminders"
    private const val TEST_NOTIFICATION_ID = 999999

    fun createNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = CHANNEL_DESC
            enableVibration(true)
            enableLights(true)
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showMedicineReminderNotification(
        context: Context,
        medicineId: Long,
        medicineName: String,
        dosage: String,
        hour: Int,
        minute: Int
    ) {
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) return

        val prefs = SettingsPreferences(context)
        if (!prefs.notificationsEnabled.value) return

        val notificationId = notificationIdForMedicine(medicineId)
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val takenIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_MARK_TAKEN
            putExtra(NotificationActionReceiver.EXTRA_MEDICINE_ID, medicineId)
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val takenPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 1,
            takenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val skipIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_SKIP
            putExtra(NotificationActionReceiver.EXTRA_MEDICINE_ID, medicineId)
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val skipPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 2,
            skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formattedTime = ScheduleCalculator.formatTime(hour, minute)
        val title = context.getString(R.string.notification_title_format, medicineName)
        val body = context.getString(R.string.notification_body_format, dosage, formattedTime)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_med)
            .setColor(ContextCompat.getColor(context, R.color.med_teal))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, context.getString(R.string.action_mark_taken), takenPendingIntent)
            .addAction(0, context.getString(R.string.action_skip), skipPendingIntent)

        applyAlertPreferences(context, builder, prefs)

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun showTestNotification(context: Context): Boolean {
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) return false

        val prefs = SettingsPreferences(context)
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            TEST_NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_med)
            .setColor(ContextCompat.getColor(context, R.color.med_teal))
            .setContentTitle(context.getString(R.string.test_notification_title))
            .setContentText(context.getString(R.string.test_notification_body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        applyAlertPreferences(context, builder, prefs)

        return try {
            NotificationManagerCompat.from(context).notify(TEST_NOTIFICATION_ID, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelNotification(context: Context, medicineId: Long) {
        NotificationManagerCompat.from(context).cancel(notificationIdForMedicine(medicineId))
    }

    private fun applyAlertPreferences(
        context: Context,
        builder: NotificationCompat.Builder,
        prefs: SettingsPreferences
    ) {
        val soundEnabled = prefs.soundEnabled.value
        val vibrationEnabled = prefs.vibrationEnabled.value
        if (!soundEnabled && !vibrationEnabled) {
            builder.setSilent(true)
        } else {
            if (soundEnabled) {
                builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            } else {
                builder.setSound(null)
            }
            if (vibrationEnabled) {
                builder.setVibrate(longArrayOf(0, 250, 150, 250))
            } else {
                builder.setVibrate(longArrayOf(0L))
            }
        }
    }

    fun notificationIdForMedicine(medicineId: Long): Int {
        return (medicineId % Int.MAX_VALUE).toInt().coerceAtLeast(1)
    }
}
