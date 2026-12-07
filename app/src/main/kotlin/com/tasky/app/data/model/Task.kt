package com.tasky.app.data.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskList::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("listId")],
)
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listId: Long,
    val title: String,
    val notes: String = "",
    val isDone: Boolean = false,
    val priority: Priority = Priority.NORMAL,
    /** Due date/time as epoch millis, or null if none. */
    val dueAt: Long? = null,
    /** Reminder fire time as epoch millis, or null if no reminder. */
    val reminderAt: Long? = null,
    /** How many minutes before [dueAt] the reminder fires; 0 means at the due time. */
    val reminderLeadMinutes: Int = 0,
    /** How this task repeats; NONE means it does not. */
    val recurrence: RecurrenceRule = RecurrenceRule.NONE,
    /** Repeat every N units of [recurrence] (e.g. every 2 weeks). */
    val recurrenceInterval: Int = 1,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("taskId")],
)
data class Subtask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String,
    val isDone: Boolean = false,
    val position: Int = 0,
)

/** A task with its subtasks, for the edit/detail view. */
data class TaskWithSubtasks(
    @Embedded val task: Task,
    @Relation(parentColumn = "id", entityColumn = "taskId")
    val subtasks: List<Subtask> = emptyList(),
) {
    val doneSubtaskCount: Int get() = subtasks.count { it.isDone }
    val totalSubtaskCount: Int get() = subtasks.size
}

/** A task row annotated with how many of its subtasks are done, for list rows. */
data class TaskWithProgress(
    @Embedded val task: Task,
    @ColumnInfo(name = "subtaskTotal") val subtaskTotal: Int,
    @ColumnInfo(name = "subtaskDone") val subtaskDone: Int,
)
