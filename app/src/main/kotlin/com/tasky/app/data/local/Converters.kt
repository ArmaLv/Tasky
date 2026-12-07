package com.tasky.app.data.local

import androidx.room.TypeConverter
import com.tasky.app.data.model.Priority
import com.tasky.app.data.model.RecurrenceRule

class Converters {
    @TypeConverter
    fun priorityToString(priority: Priority): String = priority.name

    @TypeConverter
    fun stringToPriority(value: String): Priority =
        runCatching { Priority.valueOf(value) }.getOrDefault(Priority.NORMAL)

    @TypeConverter
    fun recurrenceToString(rule: RecurrenceRule): String = rule.name

    @TypeConverter
    fun stringToRecurrence(value: String): RecurrenceRule =
        runCatching { RecurrenceRule.valueOf(value) }.getOrDefault(RecurrenceRule.NONE)
}
