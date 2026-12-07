package com.tasky.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf

/** Receives the exact-alarm broadcast and posts the reminder notification, or snoozes it. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        if (taskId == -1L) return

        if (intent.action == ACTION_SNOOZE) {
            // Dismiss the shown notification and push the reminder forward in the database so it
            // survives a reboot (the SnoozeWorker reschedules the alarm).
            NotificationManagerCompat.from(context).cancel(taskId.toInt())
            val until = System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L
            val request = OneTimeWorkRequestBuilder<SnoozeWorker>()
                .setInputData(
                    workDataOf(
                        SnoozeWorker.KEY_TASK_ID to taskId,
                        SnoozeWorker.KEY_UNTIL to until,
                    ),
                )
                .build()
            WorkManager.getInstance(context).enqueue(request)
            return
        }

        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        if (title.isBlank()) return
        NotificationHelper.showReminder(context, taskId, title)
    }

    companion object {
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_LIST_ID = "extra_list_id"
        const val ACTION_SNOOZE = "com.tasky.app.action.SNOOZE"
        const val SNOOZE_MINUTES = 10
    }
}
