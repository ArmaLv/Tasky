package com.tasky.app.data.model

import java.util.Calendar

/** How a task repeats. [NONE] means it does not repeat. */
enum class RecurrenceRule(val label: String) {
    NONE("Does not repeat"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly");

    companion object {
        val DEFAULT = NONE
    }
}

/**
 * The next occurrence after [fromMillis], advancing by [interval] units of this rule.
 * Returns [fromMillis] unchanged for [RecurrenceRule.NONE].
 */
fun RecurrenceRule.nextOccurrence(fromMillis: Long, interval: Int = 1): Long {
    if (this == RecurrenceRule.NONE) return fromMillis
    val step = interval.coerceAtLeast(1)
    val cal = Calendar.getInstance().apply { timeInMillis = fromMillis }
    when (this) {
        RecurrenceRule.DAILY -> cal.add(Calendar.DAY_OF_MONTH, step)
        RecurrenceRule.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, step)
        RecurrenceRule.MONTHLY -> cal.add(Calendar.MONTH, step)
        RecurrenceRule.YEARLY -> cal.add(Calendar.YEAR, step)
        RecurrenceRule.NONE -> Unit
    }
    return cal.timeInMillis
}
