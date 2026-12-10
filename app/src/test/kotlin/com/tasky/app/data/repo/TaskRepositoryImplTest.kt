package com.tasky.app.data.repo

import com.google.common.truth.Truth.assertThat
import com.tasky.app.data.local.ListDao
import com.tasky.app.data.local.SubtaskDao
import com.tasky.app.data.local.TaskDao
import com.tasky.app.data.local.Transactor
import com.tasky.app.data.model.ListWithCount
import com.tasky.app.data.model.RecurrenceRule
import com.tasky.app.data.model.Subtask
import com.tasky.app.data.model.Task
import com.tasky.app.data.model.TaskList
import com.tasky.app.data.model.TaskWithProgress
import com.tasky.app.data.model.TaskWithSubtasks
import com.tasky.app.data.model.WidgetTask
import com.tasky.app.reminder.ReminderScheduler
import com.tasky.app.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class TaskRepositoryImplTest {

    private lateinit var scheduler: RecordingScheduler
    private lateinit var taskDao: FakeTaskDao
    private lateinit var subtaskDao: FakeSubtaskDao
    private lateinit var repository: TaskRepositoryImpl

    @Before
    fun setUp() {
        scheduler = RecordingScheduler()
        taskDao = FakeTaskDao()
        subtaskDao = FakeSubtaskDao()
        repository = TaskRepositoryImpl(
            ImmediateTransactor(), FakeListDao(), taskDao, subtaskDao, scheduler, NoopWidgetUpdater(),
        )
    }

    @Test
    fun `upserting a new task with a reminder schedules it`() = runTest {
        val id = repository.upsertTask(
            Task(listId = 1, title = "Milk", reminderAt = 9_999_999_999),
        )
        assertThat(taskDao.store).containsKey(id)
        assertThat(scheduler.scheduled).contains(id)
    }

    @Test
    fun `upserting a task without a reminder cancels any existing one`() = runTest {
        val id = repository.upsertTask(Task(listId = 1, title = "Bread"))
        assertThat(scheduler.cancelled).contains(id)
    }

    @Test
    fun `completing a task cancels its reminder`() = runTest {
        val id = repository.upsertTask(Task(listId = 1, title = "Eggs", reminderAt = 9_999_999_999))
        val task = taskDao.store.getValue(id)
        repository.setTaskDone(task, true)
        assertThat(scheduler.cancelled).contains(id)
    }

    @Test
    fun `deleting a task cancels its reminder`() = runTest {
        val id = repository.upsertTask(Task(listId = 1, title = "Butter", reminderAt = 9_999_999_999))
        repository.deleteTask(taskDao.store.getValue(id))
        assertThat(scheduler.cancelled).contains(id)
        assertThat(taskDao.store).doesNotContainKey(id)
    }

    @Test
    fun `reorderTasks assigns positions by index`() = runTest {
        val a = repository.upsertTask(Task(listId = 1, title = "A"))
        val b = repository.upsertTask(Task(listId = 1, title = "B"))
        val c = repository.upsertTask(Task(listId = 1, title = "C"))
        repository.reorderTasks(listOf(c, a, b))
        assertThat(taskDao.store.getValue(c).position).isEqualTo(0)
        assertThat(taskDao.store.getValue(a).position).isEqualTo(1)
        assertThat(taskDao.store.getValue(b).position).isEqualTo(2)
    }

    @Test
    fun `completing a recurring task rolls it forward instead of finishing it`() = runTest {
        val due = 1_000_000_000_000L
        val id = repository.upsertTask(
            Task(
                listId = 1,
                title = "Water plants",
                dueAt = due,
                recurrence = RecurrenceRule.DAILY,
                recurrenceInterval = 2,
            ),
        )
        repository.setTaskDone(taskDao.store.getValue(id), true)
        val rolled = taskDao.store.getValue(id)
        assertThat(rolled.isDone).isFalse()
        assertThat(rolled.completedAt).isNull()
        // Two days later (2-day interval).
        assertThat(rolled.dueAt).isEqualTo(due + 2 * 24 * 60 * 60 * 1000L)
    }

    @Test
    fun `snoozing moves the reminder forward and reschedules`() = runTest {
        val id = repository.upsertTask(
            Task(listId = 1, title = "Call", reminderAt = 9_999_999_999),
        )
        scheduler.scheduled.clear()
        repository.snoozeReminder(id, 123_456_789_000L)
        assertThat(taskDao.store.getValue(id).reminderAt).isEqualTo(123_456_789_000L)
        assertThat(scheduler.scheduled).contains(id)
    }

    @Test
    fun `snoozing a completed task does nothing`() = runTest {
        val id = repository.upsertTask(Task(listId = 1, title = "Done", isDone = true))
        scheduler.scheduled.clear()
        repository.snoozeReminder(id, 123_456_789_000L)
        assertThat(taskDao.store.getValue(id).reminderAt).isNull()
        assertThat(scheduler.scheduled).isEmpty()
    }

    @Test
    fun `moveTasks reassigns listId and appends positions in the target list`() = runTest {
        val a = repository.upsertTask(Task(listId = 1, title = "A"))
        val b = repository.upsertTask(Task(listId = 1, title = "B"))
        // An existing task in the target list so new positions append after it.
        repository.upsertTask(Task(listId = 2, title = "Existing"))
        repository.moveTasks(listOf(a, b), targetListId = 2)
        assertThat(taskDao.store.getValue(a).listId).isEqualTo(2L)
        assertThat(taskDao.store.getValue(b).listId).isEqualTo(2L)
        assertThat(taskDao.store.getValue(a).position).isEqualTo(1)
        assertThat(taskDao.store.getValue(b).position).isEqualTo(2)
    }

    @Test
    fun `completeTasks marks several done and cancels their reminders`() = runTest {
        val a = repository.upsertTask(Task(listId = 1, title = "A", reminderAt = 9_999_999_999))
        val b = repository.upsertTask(Task(listId = 1, title = "B", reminderAt = 9_999_999_999))
        repository.completeTasks(listOf(a, b), done = true)
        assertThat(taskDao.store.getValue(a).isDone).isTrue()
        assertThat(taskDao.store.getValue(b).isDone).isTrue()
        assertThat(scheduler.cancelled).containsAtLeast(a, b)
    }

    @Test
    fun `deleteTasks then restoreTasks round-trips through a snapshot`() = runTest {
        val a = repository.upsertTask(Task(listId = 1, title = "A"))
        val b = repository.upsertTask(Task(listId = 1, title = "B"))
        val snapshot = repository.snapshotTasks(listOf(a, b))
        repository.deleteTasks(listOf(a, b))
        assertThat(taskDao.store).doesNotContainKey(a)
        assertThat(taskDao.store).doesNotContainKey(b)
        repository.restoreTasks(snapshot)
        assertThat(taskDao.store).containsKey(a)
        assertThat(taskDao.store).containsKey(b)
    }

    @Test
    fun `restore re-inserts the task and its subtasks`() = runTest {
        val snapshot = TaskWithSubtasks(
            task = Task(id = 42, listId = 1, title = "Party"),
            subtasks = listOf(
                Subtask(id = 1, taskId = 42, title = "Cake"),
                Subtask(id = 2, taskId = 42, title = "Balloons"),
            ),
        )
        repository.restoreTask(snapshot)
        assertThat(taskDao.store).containsKey(42L)
        assertThat(subtaskDao.store.values.map { it.title })
            .containsExactly("Cake", "Balloons")
    }
}

private class RecordingScheduler : ReminderScheduler {
    val scheduled = mutableListOf<Long>()
    val cancelled = mutableListOf<Long>()
    override fun schedule(task: Task) { scheduled.add(task.id) }
    override fun cancel(taskId: Long) { cancelled.add(taskId) }
}

private class NoopWidgetUpdater : WidgetUpdater {
    override suspend fun update() = Unit
}

/** Runs transaction blocks inline; no real database in unit tests. */
private class ImmediateTransactor : Transactor {
    override suspend operator fun <R> invoke(block: suspend () -> R): R = block()
}

private class FakeTaskDao : TaskDao {
    val store = linkedMapOf<Long, Task>()
    private var nextId = 1L

    override fun observeTasksForList(listId: Long): Flow<List<TaskWithProgress>> =
        flowOf(store.values.filter { it.listId == listId }.map { TaskWithProgress(it, 0, 0) })

    override fun searchTasks(query: String): Flow<List<TaskWithProgress>> =
        flowOf(emptyList())

    override fun observeTaskWithSubtasks(id: Long): Flow<TaskWithSubtasks?> =
        flowOf(store[id]?.let { TaskWithSubtasks(it) })

    override suspend fun getTaskWithSubtasks(id: Long): TaskWithSubtasks? =
        store[id]?.let { TaskWithSubtasks(it) }

    override suspend fun getTask(id: Long): Task? = store[id]

    override suspend fun getTasksForList(listId: Long): List<Task> =
        store.values.filter { it.listId == listId }

    override suspend fun getTasksWithPendingReminders(): List<Task> =
        store.values.filter { it.reminderAt != null && !it.isDone }

    override suspend fun getUpcomingTasks(limit: Int): List<WidgetTask> =
        store.values.filter { !it.isDone }
            .sortedWith(compareBy({ it.dueAt == null }, { it.dueAt ?: Long.MAX_VALUE }, { it.position }))
            .take(limit)
            .map { WidgetTask(it.id, it.title, it.dueAt, "") }

    override suspend fun nextPosition(listId: Long): Int =
        store.values.filter { it.listId == listId }.maxOfOrNull { it.position + 1 } ?: 0

    override suspend fun insert(task: Task): Long {
        val id = if (task.id == 0L) nextId++ else task.id
        store[id] = task.copy(id = id)
        return id
    }

    override suspend fun update(task: Task) { store[task.id] = task }

    override suspend fun setDone(id: Long, done: Boolean, completedAt: Long?) {
        store[id]?.let { store[id] = it.copy(isDone = done, completedAt = completedAt) }
    }

    override suspend fun setDoneForIds(ids: List<Long>, done: Boolean, completedAt: Long?) {
        ids.forEach { setDone(it, done, completedAt) }
    }

    override suspend fun setPosition(id: Long, position: Int) {
        store[id]?.let { store[id] = it.copy(position = position) }
    }

    override suspend fun moveToList(id: Long, listId: Long, position: Int) {
        store[id]?.let { store[id] = it.copy(listId = listId, position = position) }
    }

    override suspend fun delete(task: Task) { store.remove(task.id) }

    override suspend fun getTasksByIds(ids: List<Long>): List<Task> = ids.mapNotNull { store[it] }

    override suspend fun deleteById(id: Long) { store.remove(id) }

    override suspend fun deleteByIds(ids: List<Long>) { ids.forEach { store.remove(it) } }
}

private class FakeSubtaskDao : SubtaskDao {
    val store = linkedMapOf<Long, Subtask>()
    private var nextId = 1L

    override suspend fun nextPosition(taskId: Long): Int =
        store.values.filter { it.taskId == taskId }.maxOfOrNull { it.position + 1 } ?: 0

    override suspend fun insert(subtask: Subtask): Long {
        val id = if (subtask.id == 0L) nextId++ else subtask.id
        store[id] = subtask.copy(id = id)
        return id
    }

    override suspend fun update(subtask: Subtask) { store[subtask.id] = subtask }
    override suspend fun setDone(id: Long, done: Boolean) {
        store[id]?.let { store[id] = it.copy(isDone = done) }
    }
    override suspend fun delete(subtask: Subtask) { store.remove(subtask.id) }
    override suspend fun deleteById(id: Long) { store.remove(id) }
}

private class FakeListDao : ListDao {
    val store = linkedMapOf<Long, TaskList>()
    private var nextId = 1L
    override fun observeListsWithCounts(): Flow<List<ListWithCount>> = flowOf(emptyList())
    override fun observeList(id: Long): Flow<TaskList?> = flowOf(store[id])
    override suspend fun getList(id: Long): TaskList? = store[id]
    override suspend fun nextPosition(): Int = store.values.maxOfOrNull { it.position + 1 } ?: 0
    override suspend fun insert(list: TaskList): Long {
        val id = if (list.id == 0L) nextId++ else list.id
        store[id] = list.copy(id = id)
        return id
    }
    override suspend fun update(list: TaskList) { store[list.id] = list }
    override suspend fun setPosition(id: Long, position: Int) {
        store[id]?.let { store[id] = it.copy(position = position) }
    }
    override suspend fun delete(list: TaskList) { store.remove(list.id) }
}
