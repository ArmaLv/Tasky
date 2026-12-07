package com.tasky.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.tasky.app.data.model.Subtask
import com.tasky.app.data.model.Task
import com.tasky.app.data.model.TaskList

@Database(
    entities = [TaskList::class, Task::class, Subtask::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class TaskyDatabase : RoomDatabase() {
    abstract fun listDao(): ListDao
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao

    companion object {
        const val NAME = "tasky.db"
    }
}
