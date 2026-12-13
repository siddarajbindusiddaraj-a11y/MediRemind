package com.mediremind.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.mediremind.app.MediRemindApplication
import com.mediremind.app.data.local.HistoryStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Handles "Mark Taken" and "Skip" actions directly from a reminder notification.
 */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = when (intent.action) {
            ACTION_MARK_TAKEN -> HistoryStatus.TAKEN
            ACTION_SKIP -> HistoryStatus.SKIPPED
            else -> return
        }
        val medicineId = intent.getLongExtra(EXTRA_MEDICINE_ID, -1L)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (medicineId <= 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as MediRemindApplication
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                app.container.repository.markDoseStatusById(
                    medicineId = medicineId,
                    date = LocalDate.now(),
                    status = status
                )
                if (notificationId > 0) {
                    NotificationManagerCompat.from(context).cancel(notificationId)
                } else {
                    NotificationHelper.cancelNotification(context, medicineId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_TAKEN = "com.mediremind.app.ACTION_MARK_TAKEN"
        const val ACTION_SKIP = "com.mediremind.app.ACTION_SKIP"
        const val EXTRA_MEDICINE_ID = "extra_medicine_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
