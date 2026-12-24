package com.tasky.app.ui.edit

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasky.app.data.model.Priority
import com.tasky.app.data.model.RecurrenceRule
import com.tasky.app.ui.util.DueDate
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditScreen(
    onDone: () -> Unit,
    viewModel: TaskEditViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var pendingDateMillis by remember { mutableStateOf<Long?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    val attemptExit: () -> Unit = {
        if (viewModel.hasUnsavedChanges()) showDiscardConfirm = true else onDone()
    }
    BackHandler(enabled = true) { attemptExit() }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Reminder is kept regardless; a denied permission just suppresses the notification. */ }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.isNew) "New task" else "Edit task") },
                navigationIcon = {
                    IconButton(onClick = attemptExit) {
                        Icon(Icons.Outlined.Close, contentDescription = "Cancel")
                    }
                },
                actions = {
                    if (!state.isNew) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete")
                        }
                    }
                    TextButton(
                        onClick = { viewModel.save { onDone() } },
                        enabled = state.canSave,
                    ) { Text("Save") }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.notes,
                onValueChange = viewModel::onNotesChange,
                label = { Text("Notes") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            ListPickerField(
                lists = state.availableLists.map { it.id to it.name },
                selectedId = state.listId,
                onSelect = viewModel::onListChange,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Priority", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val options = listOf(Priority.LOW, Priority.NORMAL, Priority.HIGH)
                    options.forEachIndexed { index, priority ->
                        SegmentedButton(
                            selected = state.priority == priority,
                            onClick = { viewModel.onPriorityChange(priority) },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                        ) {
                            Text(priority.name.lowercase().replaceFirstChar { it.uppercase() })
                        }
                    }
                }
            }

            // Due date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Due date", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = if (state.dueAt == null) "None"
                        else DueDate.label(state.dueAt),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.dueAt != null) {
                    IconButton(onClick = { viewModel.onDueChange(null) }) {
                        Icon(Icons.Outlined.Clear, contentDescription = "Clear due date")
                    }
                }
                TextButton(onClick = { showDatePicker = true }) {
                    Text(if (state.dueAt == null) "Set" else "Change")
                }
            }

            // Reminder
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Remind me", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = when {
                            state.dueAt == null -> "Set a due date to enable reminders"
                            state.reminderAt != null -> "On"
                            else -> "Off"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = state.reminderAt != null,
                    enabled = state.dueAt != null,
                    onCheckedChange = { enabled ->
                        viewModel.setReminderEnabled(enabled)
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )
            }

            if (state.reminderAt != null) {
                ReminderLeadField(
                    leadMinutes = state.reminderLeadMinutes,
                    onLeadChange = viewModel::onReminderLeadChange,
                )
            }

            // Repeat (only meaningful with a due date to roll forward from)
            if (state.dueAt != null) {
                RecurrenceField(
                    recurrence = state.recurrence,
                    interval = state.recurrenceInterval,
                    onRecurrenceChange = viewModel::onRecurrenceChange,
                    onIntervalChange = viewModel::onIntervalChange,
                )
            }

            // Subtasks
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Subtasks", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.subtasks.forEachIndexed { index, subtask ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = subtask.isDone,
                                onCheckedChange = { viewModel.toggleSubtask(index, it) },
                            )
                            OutlinedTextField(
                                value = subtask.title,
                                onValueChange = { viewModel.editSubtaskTitle(index, it) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                textStyle = if (subtask.isDone) {
                                    MaterialTheme.typography.bodyLarge.copy(textDecoration = TextDecoration.LineThrough)
                                } else {
                                    MaterialTheme.typography.bodyLarge
                                },
                            )
                            IconButton(onClick = { viewModel.removeSubtask(index) }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Remove subtask")
                            }
                        }
                    }
                    AddSubtaskField(onAdd = viewModel::addSubtask)
                }
            }
        }
    }

    if (showDatePicker) {
        // The picker interprets its initial value as UTC midnight, so map the local due day
        // to UTC midnight to highlight the correct day.
        val local = Calendar.getInstance().apply {
            timeInMillis = state.dueAt ?: System.currentTimeMillis()
        }
        val initialUtcMillis = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialUtcMillis,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pendingDateMillis = datePickerState.selectedDateMillis
                    showDatePicker = false
                    showTimePicker = true
                }) { Text("Next") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = state.dueAt ?: System.currentTimeMillis()
        }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Due time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    val base = pendingDateMillis ?: System.currentTimeMillis()
                    // DatePicker reports the selected day as UTC midnight; read the calendar
                    // day in UTC and re-apply it in the local zone so the date doesn't shift.
                    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                        timeInMillis = base
                    }
                    val result = Calendar.getInstance().apply {
                        set(Calendar.YEAR, utc.get(Calendar.YEAR))
                        set(Calendar.MONTH, utc.get(Calendar.MONTH))
                        set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
                        set(Calendar.HOUR_OF_DAY, timeState.hour)
                        set(Calendar.MINUTE, timeState.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    viewModel.onDueChange(result)
                    showTimePicker = false
                }) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes. If you leave now, they'll be lost.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    onDone()
                }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) { Text("Keep editing") }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete task?") },
            text = { Text("This task will be permanently removed.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.delete { onDone() }
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListPickerField(
    lists: List<Pair<Long, String>>,
    selectedId: Long,
    onSelect: (Long) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = lists.firstOrNull { it.first == selectedId }?.second ?: "Select a list"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text("List") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            lists.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelect(id)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** Reminder lead-time options: label shown to the user mapped to minutes before the due time. */
private val REMINDER_LEAD_OPTIONS = listOf(
    0 to "At time of event",
    10 to "10 minutes before",
    30 to "30 minutes before",
    60 to "1 hour before",
    1440 to "1 day before",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderLeadField(
    leadMinutes: Int,
    onLeadChange: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = REMINDER_LEAD_OPTIONS.firstOrNull { it.first == leadMinutes }?.second
        ?: "$leadMinutes minutes before"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text("Notify") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            REMINDER_LEAD_OPTIONS.forEach { (minutes, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        onLeadChange(minutes)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecurrenceField(
    recurrence: RecurrenceRule,
    interval: Int,
    onRecurrenceChange: (RecurrenceRule) -> Unit,
    onIntervalChange: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Repeat", style = MaterialTheme.typography.labelLarge)
        var expanded by remember { mutableStateOf(false) }
        val options = RecurrenceRule.entries

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
        ) {
            OutlinedTextField(
                value = recurrence.label,
                onValueChange = {},
                readOnly = true,
                label = { Text("Frequency") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                options.forEach { rule ->
                    DropdownMenuItem(
                        text = { Text(rule.label) },
                        onClick = {
                            onRecurrenceChange(rule)
                            expanded = false
                        },
                    )
                }
            }
        }

        if (recurrence != RecurrenceRule.NONE) {
            val unit = when (recurrence) {
                RecurrenceRule.DAILY -> "day"
                RecurrenceRule.WEEKLY -> "week"
                RecurrenceRule.MONTHLY -> "month"
                RecurrenceRule.YEARLY -> "year"
                RecurrenceRule.NONE -> ""
            }
            val plural = if (interval == 1) unit else unit + "s"
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Every", style = MaterialTheme.typography.bodyLarge)
                IconButton(
                    onClick = { onIntervalChange(interval - 1) },
                    enabled = interval > 1,
                ) { Text("-", style = MaterialTheme.typography.titleLarge) }
                Text(
                    text = "$interval $plural",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                IconButton(onClick = { onIntervalChange(interval + 1) }) {
                    Text("+", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

@Composable
private fun AddSubtaskField(onAdd: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(modifier = Modifier.width(48.dp)) // Lines up with the fields beside checkboxes.
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Add subtask") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = {
                onAdd(text)
                text = ""
            },
            enabled = text.isNotBlank(),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add subtask")
        }
    }
}
