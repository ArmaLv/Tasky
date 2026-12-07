package com.tasky.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Receives the exact-alarm broadcast and posts the reminder notification. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        if (taskId == -1L || title.isBlank()) return
        NotificationHelper.showReminder(context, taskId, title)
    }

    companion object {
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_LIST_ID = "extra_list_id"
    }
}
