package com.tasky.app.data.local

import androidx.room.TypeConverter
import com.tasky.app.data.model.Priority

class Converters {
    @TypeConverter
    fun priorityToString(priority: Priority): String = priority.name

    @TypeConverter
    fun stringToPriority(value: String): Priority =
        runCatching { Priority.valueOf(value) }.getOrDefault(Priority.NORMAL)
}
