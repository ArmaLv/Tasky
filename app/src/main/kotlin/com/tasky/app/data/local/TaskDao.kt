package com.tasky.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.tasky.app.data.model.Task
import com.tasky.app.data.model.TaskWithProgress
import com.tasky.app.data.model.TaskWithSubtasks
import com.tasky.app.data.model.WidgetTask
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Transaction
    @Query(
        """
        SELECT t.*,
               (SELECT COUNT(*) FROM subtasks s WHERE s.taskId = t.id) AS subtaskTotal,
               (SELECT COUNT(*) FROM subtasks s WHERE s.taskId = t.id AND s.isDone = 1) AS subtaskDone
        FROM tasks t
        WHERE t.listId = :listId
        ORDER BY t.isDone ASC, t.position ASC, t.createdAt ASC
        """
    )
    fun observeTasksForList(listId: Long): Flow<List<TaskWithProgress>>

    @Transaction
    @Query(
        """
        SELECT t.*,
               (SELECT COUNT(*) FROM subtasks s WHERE s.taskId = t.id) AS subtaskTotal,
               (SELECT COUNT(*) FROM subtasks s WHERE s.taskId = t.id AND s.isDone = 1) AS subtaskDone
        FROM tasks t
        WHERE t.title LIKE '%' || :query || '%' ESCAPE '\'
           OR t.notes LIKE '%' || :query || '%' ESCAPE '\'
        ORDER BY t.isDone ASC, t.createdAt DESC
        """
    )
    fun searchTasks(query: String): Flow<List<TaskWithProgress>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :id")
    fun observeTaskWithSubtasks(id: Long): Flow<TaskWithSubtasks?>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskWithSubtasks(id: Long): TaskWithSubtasks?

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTask(id: Long): Task?

    @Query("SELECT * FROM tasks WHERE listId = :listId")
    suspend fun getTasksForList(listId: Long): List<Task>

    @Query("SELECT * FROM tasks WHERE reminderAt IS NOT NULL AND isDone = 0")
    suspend fun getTasksWithPendingReminders(): List<Task>

    @Query(
        """
        SELECT t.id AS id, t.title AS title, t.dueAt AS dueAt, l.name AS listName
        FROM tasks t JOIN lists l ON l.id = t.listId
        WHERE t.isDone = 0
        ORDER BY (t.dueAt IS NULL) ASC, t.dueAt ASC, t.position ASC
        LIMIT :limit
        """
    )
    suspend fun getUpcomingTasks(limit: Int): List<WidgetTask>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM tasks WHERE listId = :listId")
    suspend fun nextPosition(listId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Query("UPDATE tasks SET isDone = :done, completedAt = :completedAt WHERE id = :id")
    suspend fun setDone(id: Long, done: Boolean, completedAt: Long?)

    @Query("UPDATE tasks SET isDone = :done, completedAt = :completedAt WHERE id IN (:ids)")
    suspend fun setDoneForIds(ids: List<Long>, done: Boolean, completedAt: Long?)

    @Query("UPDATE tasks SET position = :position WHERE id = :id")
    suspend fun setPosition(id: Long, position: Int)

    @Query("UPDATE tasks SET listId = :listId, position = :position WHERE id = :id")
    suspend fun moveToList(id: Long, listId: Long, position: Int)

    @Delete
    suspend fun delete(task: Task)

    @Query("SELECT * FROM tasks WHERE id IN (:ids)")
    suspend fun getTasksByIds(ids: List<Long>): List<Task>

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM tasks WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}
