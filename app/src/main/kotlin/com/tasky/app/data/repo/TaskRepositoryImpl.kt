package com.tasky.app.data.repo

import com.tasky.app.data.local.ListDao
import com.tasky.app.data.local.SubtaskDao
import com.tasky.app.data.local.TaskDao
import com.tasky.app.data.local.Transactor
import com.tasky.app.data.model.ListWithCount
import com.tasky.app.data.model.Subtask
import com.tasky.app.data.model.RecurrenceRule
import com.tasky.app.data.model.Task
import com.tasky.app.data.model.TaskList
import com.tasky.app.data.model.nextOccurrence
import com.tasky.app.data.model.TaskWithProgress
import com.tasky.app.data.model.TaskWithSubtasks
import com.tasky.app.reminder.ReminderScheduler
import com.tasky.app.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val transaction: Transactor,
    private val listDao: ListDao,
    private val taskDao: TaskDao,
    private val subtaskDao: SubtaskDao,
    private val reminderScheduler: ReminderScheduler,
    private val widgetUpdater: WidgetUpdater,
) : TaskRepository {

    /** Escapes LIKE wildcards so a query containing % or _ matches those characters literally. */
    private fun escapeLike(query: String): String =
        query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

    override fun observeLists(): Flow<List<ListWithCount>> = listDao.observeListsWithCounts()

    override fun observeList(id: Long): Flow<TaskList?> = listDao.observeList(id)

    override suspend fun createList(name: String, colorSeed: Int): Long {
        val position = listDao.nextPosition()
        return listDao.insert(TaskList(name = name.trim(), colorSeed = colorSeed, position = position))
    }

    override suspend fun renameList(list: TaskList, newName: String) {
        listDao.update(list.copy(name = newName.trim()))
    }

    override suspend fun deleteList(list: TaskList) {
        // Cancel reminders for every task in the list before the cascade delete removes them.
        taskDao.getTasksForList(list.id).forEach { reminderScheduler.cancel(it.id) }
        listDao.delete(list)
        widgetUpdater.update()
    }

    override suspend fun reorderLists(orderedIds: List<Long>) {
        // One transaction instead of N independent writes.
        transaction {
            orderedIds.forEachIndexed { index, id -> listDao.setPosition(id, index) }
        }
    }

    override fun observeTasks(listId: Long): Flow<List<TaskWithProgress>> =
        taskDao.observeTasksForList(listId)

    override fun searchTasks(query: String): Flow<List<TaskWithProgress>> =
        taskDao.searchTasks(escapeLike(query.trim()))

    override fun observeTask(id: Long): Flow<TaskWithSubtasks?> =
        taskDao.observeTaskWithSubtasks(id)

    override suspend fun getTask(id: Long): Task? = taskDao.getTask(id)

    override suspend fun upsertTask(task: Task): Long {
        val id: Long
        if (task.id == 0L) {
            val position = taskDao.nextPosition(task.listId)
            id = taskDao.insert(task.copy(position = position))
        } else {
            id = task.id
            taskDao.update(task)
        }
        val saved = task.copy(id = id)
        if (saved.reminderAt != null && !saved.isDone) {
            reminderScheduler.schedule(saved)
        } else {
            reminderScheduler.cancel(id)
        }
        widgetUpdater.update()
        return id
    }

    override suspend fun setTaskDone(task: Task, done: Boolean) {
        // Completing a recurring task rolls it forward to the next occurrence instead of
        // marking it done, so a repeating chore keeps coming back.
        if (done && task.recurrence != RecurrenceRule.NONE && task.dueAt != null) {
            val nextDue = task.recurrence.nextOccurrence(task.dueAt, task.recurrenceInterval)
            val nextReminder = task.reminderAt?.let {
                task.recurrence.nextOccurrence(it, task.recurrenceInterval)
            }
            val advanced = task.copy(
                isDone = false,
                completedAt = null,
                dueAt = nextDue,
                reminderAt = nextReminder,
            )
            taskDao.update(advanced)
            if (nextReminder != null) reminderScheduler.schedule(advanced)
            else reminderScheduler.cancel(task.id)
            widgetUpdater.update()
            return
        }

        taskDao.setDone(task.id, done, if (done) System.currentTimeMillis() else null)
        if (done) {
            reminderScheduler.cancel(task.id)
        } else if (task.reminderAt != null) {
            reminderScheduler.schedule(task.copy(isDone = false))
        }
        widgetUpdater.update()
    }

    override suspend fun deleteTask(task: Task) {
        reminderScheduler.cancel(task.id)
        taskDao.delete(task)
        widgetUpdater.update()
    }

    override suspend fun reorderTasks(orderedIds: List<Long>) {
        transaction {
            orderedIds.forEachIndexed { index, id -> taskDao.setPosition(id, index) }
        }
        widgetUpdater.update()
    }

    override suspend fun completeTasks(ids: List<Long>, done: Boolean) {
        if (ids.isEmpty()) return
        taskDao.setDoneForIds(ids, done, if (done) System.currentTimeMillis() else null)
        // Completed tasks no longer fire reminders; bulk-complete does not roll recurring
        // tasks forward (use the single-task toggle for that).
        if (done) ids.forEach { reminderScheduler.cancel(it) }
        widgetUpdater.update()
    }

    override suspend fun moveTasks(ids: List<Long>, targetListId: Long) {
        if (ids.isEmpty()) return
        transaction {
            var position = taskDao.nextPosition(targetListId)
            ids.forEach { id -> taskDao.moveToList(id, targetListId, position++) }
        }
        widgetUpdater.update()
    }

    override suspend fun snapshotTasks(ids: List<Long>): List<TaskWithSubtasks> =
        ids.mapNotNull { taskDao.getTaskWithSubtasks(it) }

    override suspend fun restoreTasks(snapshots: List<TaskWithSubtasks>) {
        if (snapshots.isEmpty()) return
        transaction {
            snapshots.forEach { snapshot ->
                taskDao.insert(snapshot.task)
                snapshot.subtasks.forEach { subtaskDao.insert(it) }
            }
        }
        snapshots.forEach { snapshot ->
            if (snapshot.task.reminderAt != null && !snapshot.task.isDone) {
                reminderScheduler.schedule(snapshot.task)
            }
        }
        widgetUpdater.update()
    }

    override suspend fun deleteTasks(ids: List<Long>) {
        if (ids.isEmpty()) return
        ids.forEach { reminderScheduler.cancel(it) }
        taskDao.deleteByIds(ids)
        widgetUpdater.update()
    }

    override suspend fun snapshotTask(id: Long): TaskWithSubtasks? =
        taskDao.getTaskWithSubtasks(id)

    override suspend fun restoreTask(snapshot: TaskWithSubtasks) {
        // Re-insert the task with its original id (REPLACE), then its subtasks.
        taskDao.insert(snapshot.task)
        snapshot.subtasks.forEach { subtaskDao.insert(it) }
        if (snapshot.task.reminderAt != null && !snapshot.task.isDone) {
            reminderScheduler.schedule(snapshot.task)
        }
        widgetUpdater.update()
    }

    override suspend fun addSubtask(taskId: Long, title: String): Long {
        val position = subtaskDao.nextPosition(taskId)
        return subtaskDao.insert(Subtask(taskId = taskId, title = title.trim(), position = position))
    }

    override suspend fun upsertSubtask(subtask: Subtask): Long =
        subtaskDao.insert(subtask)

    override suspend fun deleteSubtaskById(id: Long) {
        subtaskDao.deleteById(id)
    }

    override suspend fun rescheduleAllReminders() {
        taskDao.getTasksWithPendingReminders().forEach { task ->
            task.reminderAt?.let { reminderScheduler.schedule(task) }
        }
    }

    override suspend fun snoozeReminder(taskId: Long, untilMillis: Long) {
        val task = taskDao.getTask(taskId) ?: return
        if (task.isDone) return
        val snoozed = task.copy(reminderAt = untilMillis)
        taskDao.update(snoozed)
        reminderScheduler.schedule(snoozed)
        widgetUpdater.update()
    }
}
