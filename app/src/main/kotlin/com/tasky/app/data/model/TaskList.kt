package com.tasky.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A named collection of tasks, e.g. "Groceries" or "Work". */
@Entity(tableName = "lists")
data class TaskList(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Seed color (ARGB int) used to derive a per-list accent over the Material scheme. */
    val colorSeed: Int,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

/** A list together with its count of not-yet-done tasks, for the home screen. */
data class ListWithCount(
    val id: Long,
    val name: String,
    val colorSeed: Int,
    val position: Int,
    val createdAt: Long,
    val openCount: Int,
    val totalCount: Int,
) {
    val list: TaskList
        get() = TaskList(id, name, colorSeed, position, createdAt)
}
