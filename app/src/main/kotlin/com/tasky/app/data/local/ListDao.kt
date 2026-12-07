package com.tasky.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.tasky.app.data.model.ListWithCount
import com.tasky.app.data.model.TaskList
import kotlinx.coroutines.flow.Flow

@Dao
interface ListDao {

    @Query(
        """
        SELECT l.id AS id, l.name AS name, l.colorSeed AS colorSeed,
               l.position AS position, l.createdAt AS createdAt,
               COALESCE(SUM(CASE WHEN t.isDone = 0 THEN 1 ELSE 0 END), 0) AS openCount,
               COUNT(t.id) AS totalCount
        FROM lists l
        LEFT JOIN tasks t ON t.listId = l.id
        GROUP BY l.id
        ORDER BY l.position ASC, l.createdAt ASC
        """
    )
    fun observeListsWithCounts(): Flow<List<ListWithCount>>

    @Query("SELECT * FROM lists WHERE id = :id")
    fun observeList(id: Long): Flow<TaskList?>

    @Query("SELECT * FROM lists WHERE id = :id")
    suspend fun getList(id: Long): TaskList?

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM lists")
    suspend fun nextPosition(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(list: TaskList): Long

    @Update
    suspend fun update(list: TaskList)

    @Query("UPDATE lists SET position = :position WHERE id = :id")
    suspend fun setPosition(id: Long, position: Int)

    @Delete
    suspend fun delete(list: TaskList)
}
