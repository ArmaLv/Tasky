package com.tasky.app.data.repo

import com.tasky.app.data.model.ListWithCount
import com.tasky.app.data.model.Subtask
import com.tasky.app.data.model.Task
import com.tasky.app.data.model.TaskList
import com.tasky.app.data.model.TaskWithProgress
import com.tasky.app.data.model.TaskWithSubtasks
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    // Lists
    fun observeLists(): Flow<List<ListWithCount>>
    fun observeList(id: Long): Flow<TaskList?>
    suspend fun createList(name: String, colorSeed: Int): Long
    suspend fun renameList(list: TaskList, newName: String, colorSeed: Int = list.colorSeed)
    suspend fun deleteList(list: TaskList)
    /** Persist a new list ordering; [orderedIds] is the lists top-to-bottom. */
    suspend fun reorderLists(orderedIds: List<Long>)

    // Tasks
    fun observeTasks(listId: Long): Flow<List<TaskWithProgress>>
    fun searchTasks(query: String): Flow<List<TaskWithProgress>>
    fun observeTask(id: Long): Flow<TaskWithSubtasks?>
    suspend fun getTask(id: Long): Task?
    suspend fun upsertTask(task: Task): Long
    suspend fun setTaskDone(task: Task, done: Boolean)
    suspend fun deleteTask(task: Task)
    /** Persist a new task ordering within a list; [orderedIds] is the tasks top-to-bottom. */
    suspend fun reorderTasks(orderedIds: List<Long>)

    /** Marks several tasks done/undone at once (does not advance recurring tasks). */
    suspend fun completeTasks(ids: List<Long>, done: Boolean)

    /** Moves several tasks to the end of [targetListId]. */
    suspend fun moveTasks(ids: List<Long>, targetListId: Long)

    /** Captures several tasks and their subtasks so a bulk delete can be undone. */
    suspend fun snapshotTasks(ids: List<Long>): List<TaskWithSubtasks>

    /** Re-inserts tasks and subtasks captured by [snapshotTasks]. */
    suspend fun restoreTasks(snapshots: List<TaskWithSubtasks>)

    /** Permanently deletes several tasks and cancels their reminders. */
    suspend fun deleteTasks(ids: List<Long>)

    /** Captures a task and its subtasks so a swipe-delete can be undone. */
    suspend fun snapshotTask(id: Long): TaskWithSubtasks?

    /** Re-inserts a task and its subtasks captured by [snapshotTask]. */
    suspend fun restoreTask(snapshot: TaskWithSubtasks)

    // Subtasks
    suspend fun addSubtask(taskId: Long, title: String): Long
    suspend fun upsertSubtask(subtask: Subtask): Long
    suspend fun deleteSubtaskById(id: Long)

    // Reminders maintenance (e.g. after reboot)
    suspend fun rescheduleAllReminders()

    /** Moves a task's reminder to [untilMillis] and reschedules it (used by notification snooze). */
    suspend fun snoozeReminder(taskId: Long, untilMillis: Long)
}
