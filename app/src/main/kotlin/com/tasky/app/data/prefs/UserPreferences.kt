package com.tasky.app.data.prefs

/** Which color scheme the app should use, independent of dynamic color. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/**
 * User-adjustable preferences backed by DataStore. Defaults here are the values a
 * fresh install starts with.
 */
data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    /** Name of the last-used [com.tasky.app.ui.tasks.TaskSort]; stored as a string to keep data off the UI layer. */
    val taskSort: String = "MANUAL",
    /** Default minutes-before-due used to pre-fill a new task's reminder lead time. */
    val defaultReminderLeadMinutes: Int = 0,
)
