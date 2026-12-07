package com.tasky.app.reminder

import com.tasky.app.data.model.Task

/** Schedules and cancels due-time reminder notifications for tasks. */
interface ReminderScheduler {
    /** Schedule (or replace) the reminder for [task]. No-op if [Task.reminderAt] is null. */
    fun schedule(task: Task)

    /** Cancel any pending reminder for the given task id. */
    fun cancel(taskId: Long)
}
