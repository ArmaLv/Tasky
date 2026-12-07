package com.tasky.app.reminder

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tasky.app.data.repo.TaskRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Re-registers all pending reminders after a device reboot. */
@HiltWorker
class RescheduleWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: TaskRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            repository.rescheduleAllReminders()
            Result.success()
        }.getOrElse { Result.retry() }
    }

    companion object {
        const val WORK_NAME = "reschedule_reminders"
    }
}
