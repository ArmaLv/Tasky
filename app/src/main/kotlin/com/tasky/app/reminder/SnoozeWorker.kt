package com.tasky.app.reminder

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tasky.app.data.repo.TaskRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Moves a task's reminder forward when the user snoozes its notification. */
@HiltWorker
class SnoozeWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: TaskRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getLong(KEY_TASK_ID, -1L)
        val until = inputData.getLong(KEY_UNTIL, 0L)
        if (taskId == -1L || until <= 0L) return Result.failure()
        return runCatching {
            repository.snoozeReminder(taskId, until)
            Result.success()
        }.getOrElse { Result.retry() }
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
        const val KEY_UNTIL = "until"
    }
}
