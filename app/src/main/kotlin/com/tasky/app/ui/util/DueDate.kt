package com.tasky.app.ui.util

import java.text.DateFormat
import java.util.Calendar
import java.util.Date

/** How a task's due date relates to now, for styling. */
enum class DueState { NONE, OVERDUE, TODAY, UPCOMING }

object DueDate {

    fun state(dueAt: Long?, now: Long = System.currentTimeMillis()): DueState {
        if (dueAt == null) return DueState.NONE
        return when {
            dueAt < now -> DueState.OVERDUE
            isSameDay(dueAt, now) -> DueState.TODAY
            else -> DueState.UPCOMING
        }
    }

    /** Human label, e.g. "Today 14:30", "Overdue", "Tomorrow", or a formatted date. */
    fun label(dueAt: Long?, now: Long = System.currentTimeMillis()): String {
        if (dueAt == null) return ""
        val date = Date(dueAt)
        val timePart = DateFormat.getTimeInstance(DateFormat.SHORT).format(date)
        val hasTime = !isMidnight(dueAt)
        return when {
            isSameDay(dueAt, now) -> if (hasTime) "Today $timePart" else "Today"
            isSameDay(dueAt, now + DAY_MS) -> if (hasTime) "Tomorrow $timePart" else "Tomorrow"
            else -> {
                val datePart = DateFormat.getDateInstance(DateFormat.MEDIUM).format(date)
                if (hasTime) "$datePart $timePart" else datePart
            }
        }
    }

    private fun isMidnight(millis: Long): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.HOUR_OF_DAY) == 0 && cal.get(Calendar.MINUTE) == 0
    }

    private fun isSameDay(a: Long, b: Long): Boolean {
        val ca = Calendar.getInstance().apply { timeInMillis = a }
        val cb = Calendar.getInstance().apply { timeInMillis = b }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
            ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
    }

    private const val DAY_MS = 24L * 60 * 60 * 1000
}
