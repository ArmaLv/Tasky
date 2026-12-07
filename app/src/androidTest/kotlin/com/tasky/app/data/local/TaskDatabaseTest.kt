package com.tasky.app.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.tasky.app.data.model.Subtask
import com.tasky.app.data.model.Task
import com.tasky.app.data.model.TaskList
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskDatabaseTest {

    private lateinit var db: TaskyDatabase
    private lateinit var listDao: ListDao
    private lateinit var taskDao: TaskDao
    private lateinit var subtaskDao: SubtaskDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, TaskyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        listDao = db.listDao()
        taskDao = db.taskDao()
        subtaskDao = db.subtaskDao()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun openCount_reflectsIncompleteTasks() = runTest {
        val listId = listDao.insert(TaskList(name = "Groceries", colorSeed = 0))
        taskDao.insert(Task(listId = listId, title = "Milk", isDone = false))
        taskDao.insert(Task(listId = listId, title = "Bread", isDone = true))

        val summary = listDao.observeListsWithCounts().first().first()
        assertThat(summary.totalCount).isEqualTo(2)
        assertThat(summary.openCount).isEqualTo(1)
    }

    @Test
    fun deletingList_cascadesToTasksAndSubtasks() = runTest {
        val listId = listDao.insert(TaskList(name = "Trip", colorSeed = 0))
        val taskId = taskDao.insert(Task(listId = listId, title = "Pack"))
        subtaskDao.insert(Subtask(taskId = taskId, title = "Socks"))

        listDao.delete(listDao.getList(listId)!!)

        assertThat(taskDao.getTask(taskId)).isNull()
        assertThat(subtaskDao.nextPosition(taskId)).isEqualTo(0) // no subtasks remain
    }

    @Test
    fun search_matchesTitleAndNotes() = runTest {
        val listId = listDao.insert(TaskList(name = "Work", colorSeed = 0))
        taskDao.insert(Task(listId = listId, title = "Email Alex", notes = "about budget"))
        taskDao.insert(Task(listId = listId, title = "Lunch", notes = "with Sam"))

        val byTitle = taskDao.searchTasks("email").first()
        val byNotes = taskDao.searchTasks("budget").first()
        assertThat(byTitle).hasSize(1)
        assertThat(byNotes).hasSize(1)
        assertThat(byTitle.first().task.title).isEqualTo("Email Alex")
    }
}
