package com.tasky.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tasky.app.data.model.Priority
import com.tasky.app.ui.theme.PriorityHigh
import com.tasky.app.ui.theme.PriorityLow
import com.tasky.app.ui.theme.PriorityNormal

fun priorityColor(priority: Priority): Color = when (priority) {
    Priority.HIGH -> PriorityHigh
    Priority.NORMAL -> PriorityNormal
    Priority.LOW -> PriorityLow
}

@Composable
fun PriorityChip(priority: Priority, modifier: Modifier = Modifier) {
    if (priority == Priority.NORMAL) return // Normal priority needs no chip.
    val color = priorityColor(priority)
    Text(
        text = priority.name.lowercase().replaceFirstChar { it.uppercase() },
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}
