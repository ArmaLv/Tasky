package com.tasky.app.data.model

/** A trimmed task projection for the home screen widget: just what a compact row needs. */
data class WidgetTask(
    val id: Long,
    val title: String,
    val dueAt: Long?,
    val listName: String,
)
