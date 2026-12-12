package com.tasky.app.ui.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tasky.app.data.model.ListWithCount
import com.tasky.app.data.model.Priority
import com.tasky.app.data.model.RecurrenceRule
import com.tasky.app.data.model.Subtask
import com.tasky.app.data.model.Task
import com.tasky.app.data.prefs.PreferencesRepository
import com.tasky.app.data.repo.TaskRepository
import com.tasky.app.ui.navigation.Destinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One editable subtask row. [id] is null for a subtask not yet persisted. */
data class SubtaskDraft(
    val id: Long? = null,
    val title: String,
    val isDone: Boolean = false,
)

data class TaskEditUiState(
    val isNew: Boolean = true,
    val title: String = "",
    val notes: String = "",
    val priority: Priority = Priority.NORMAL,
    val dueAt: Long? = null,
    val reminderAt: Long? = null,
    val reminderLeadMinutes: Int = 0,
    val recurrence: RecurrenceRule = RecurrenceRule.NONE,
    val recurrenceInterval: Int = 1,
    val listId: Long = 0,
    val subtasks: List<SubtaskDraft> = emptyList(),
    val availableLists: List<ListWithCount> = emptyList(),
    val loaded: Boolean = false,
) {
    val canSave: Boolean get() = title.isNotBlank() && listId != 0L
}

@HiltViewModel
class TaskEditViewModel @Inject constructor(
    private val repository: TaskRepository,
    private val preferences: PreferencesRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val taskId: Long =
        checkNotNull(savedStateHandle.get<String>(Destinations.ARG_TASK_ID)).toLong()
    private val initialListId: Long =
        checkNotNull(savedStateHandle.get<String>(Destinations.ARG_LIST_ID)).toLong()

    private val originalSubtaskIds = mutableSetOf<Long>()

    private val _state = MutableStateFlow(TaskEditUiState(isNew = taskId == 0L, listId = initialListId))
    val state: StateFlow<TaskEditUiState> = _state.asStateFlow()

    /** Snapshot of the editable fields as last loaded/saved, for detecting unsaved edits. */
    private var baseline: TaskEditUiState = _state.value

    init {
        viewModelScope.launch {
            val lists = repository.observeLists().first()
            if (taskId == 0L) {
                // Pre-fill a new task's reminder lead time from the user's default.
                _state.value = _state.value.copy(
                    reminderLeadMinutes = preferences.preferences.first().defaultReminderLeadMinutes,
                )
            }
            if (taskId != 0L) {
                repository.observeTask(taskId).first()?.let { tws ->
                    originalSubtaskIds.addAll(tws.subtasks.map { it.id })
                    _state.value = _state.value.copy(
                        isNew = false,
                        title = tws.task.title,
                        notes = tws.task.notes,
                        priority = tws.task.priority,
                        dueAt = tws.task.dueAt,
                        reminderAt = tws.task.reminderAt,
                        reminderLeadMinutes = tws.task.reminderLeadMinutes,
                        recurrence = tws.task.recurrence,
                        recurrenceInterval = tws.task.recurrenceInterval,
                        listId = tws.task.listId,
                        subtasks = tws.subtasks
                            .sortedBy { it.position }
                            .map { SubtaskDraft(it.id, it.title, it.isDone) },
                    )
                }
            }
            _state.value = _state.value.copy(availableLists = lists, loaded = true)
            baseline = _state.value
        }
    }

    /** True when the user has edited a field since the task was loaded (or last saved). */
    fun hasUnsavedChanges(): Boolean {
        val b = baseline
        val s = _state.value
        return b.title != s.title ||
            b.notes != s.notes ||
            b.priority != s.priority ||
            b.dueAt != s.dueAt ||
            b.reminderAt != s.reminderAt ||
            b.reminderLeadMinutes != s.reminderLeadMinutes ||
            b.recurrence != s.recurrence ||
            b.recurrenceInterval != s.recurrenceInterval ||
            b.listId != s.listId ||
            b.subtasks != s.subtasks
    }

    fun onTitleChange(value: String) { _state.value = _state.value.copy(title = value) }
    fun onNotesChange(value: String) { _state.value = _state.value.copy(notes = value) }
    fun onPriorityChange(value: Priority) { _state.value = _state.value.copy(priority = value) }
    fun onListChange(value: Long) { _state.value = _state.value.copy(listId = value) }
    fun onRecurrenceChange(value: RecurrenceRule) {
        _state.value = _state.value.copy(
            recurrence = value,
            // Reset to a sane interval when switching off/on so the field never shows a stale value.
            recurrenceInterval = if (value == RecurrenceRule.NONE) 1 else _state.value.recurrenceInterval.coerceAtLeast(1),
        )
    }
    fun onIntervalChange(value: Int) {
        _state.value = _state.value.copy(recurrenceInterval = value.coerceIn(1, 365))
    }
    fun onDueChange(value: Long?) {
        // The reminder tracks the due time minus its lead offset; moving or clearing the due date
        // moves or clears it.
        val s = _state.value
        val reminderOn = s.reminderAt != null
        _state.value = s.copy(
            dueAt = value,
            reminderAt = reminderAt(value, reminderOn, s.reminderLeadMinutes),
        )
    }

    fun setReminderEnabled(enabled: Boolean) {
        val s = _state.value
        _state.value = s.copy(reminderAt = reminderAt(s.dueAt, enabled, s.reminderLeadMinutes))
    }

    fun onReminderLeadChange(minutes: Int) {
        val s = _state.value
        val reminderOn = s.reminderAt != null
        _state.value = s.copy(
            reminderLeadMinutes = minutes,
            reminderAt = reminderAt(s.dueAt, reminderOn, minutes),
        )
    }

    /** The absolute reminder time, or null when there is no due date or the reminder is off. */
    private fun reminderAt(dueAt: Long?, enabled: Boolean, leadMinutes: Int): Long? =
        if (enabled && dueAt != null) dueAt - leadMinutes * 60_000L else null

    fun addSubtask(title: String) {
        if (title.isBlank()) return
        _state.value = _state.value.copy(
            subtasks = _state.value.subtasks + SubtaskDraft(title = title.trim()),
        )
    }

    fun toggleSubtask(index: Int, done: Boolean) {
        _state.value = _state.value.copy(
            subtasks = _state.value.subtasks.mapIndexed { i, s ->
                if (i == index) s.copy(isDone = done) else s
            },
        )
    }

    fun editSubtaskTitle(index: Int, title: String) {
        _state.value = _state.value.copy(
            subtasks = _state.value.subtasks.mapIndexed { i, s ->
                if (i == index) s.copy(title = title) else s
            },
        )
    }

    fun removeSubtask(index: Int) {
        _state.value = _state.value.copy(
            subtasks = _state.value.subtasks.filterIndexed { i, _ -> i != index },
        )
    }

    /** Saves the task and its subtasks, then invokes [onSaved] with the resolved task id. */
    fun save(onSaved: (Long) -> Unit) {
        val s = _state.value
        if (!s.canSave) return
        viewModelScope.launch {
            val task = Task(
                id = taskId,
                listId = s.listId,
                title = s.title.trim(),
                notes = s.notes.trim(),
                priority = s.priority,
                dueAt = s.dueAt,
                reminderAt = s.reminderAt,
                reminderLeadMinutes = s.reminderLeadMinutes,
                recurrence = if (s.dueAt != null) s.recurrence else RecurrenceRule.NONE,
                recurrenceInterval = s.recurrenceInterval,
            )
            val savedId = repository.upsertTask(task)

            val keptIds = mutableSetOf<Long>()
            s.subtasks.filter { it.title.isNotBlank() }.forEachIndexed { index, draft ->
                val subtask = Subtask(
                    id = draft.id ?: 0L,
                    taskId = savedId,
                    title = draft.title.trim(),
                    isDone = draft.isDone,
                    position = index,
                )
                val id = repository.upsertSubtask(subtask)
                keptIds.add(if (draft.id != null) draft.id else id)
            }
            (originalSubtaskIds - keptIds).forEach { repository.deleteSubtaskById(it) }

            onSaved(savedId)
        }
    }

    fun delete(onDeleted: () -> Unit) {
        if (taskId == 0L) { onDeleted(); return }
        viewModelScope.launch {
            repository.getTask(taskId)?.let { repository.deleteTask(it) }
            onDeleted()
        }
    }
}
