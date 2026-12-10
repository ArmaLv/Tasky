package com.tasky.app.ui.navigation

object Destinations {
    const val LISTS = "lists"
    const val SEARCH = "search"
    const val SETTINGS = "settings"

    // tasks/{listId}
    const val TASKS = "tasks"
    fun tasks(listId: Long) = "$TASKS/$listId"

    // edit/{listId}/{taskId}  (taskId == 0 means a new task)
    const val EDIT = "edit"
    fun edit(listId: Long, taskId: Long = 0L) = "$EDIT/$listId/$taskId"

    const val ARG_LIST_ID = "listId"
    const val ARG_TASK_ID = "taskId"
}
