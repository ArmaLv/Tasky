package com.tasky.app.widget

/** Refreshes any placed home screen widgets after the task data changes. */
interface WidgetUpdater {
    suspend fun update()
}
