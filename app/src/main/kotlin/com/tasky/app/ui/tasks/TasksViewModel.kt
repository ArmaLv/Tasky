package com.tasky.app.ui.tasks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tasky.app.data.model.ListWithCount
import com.tasky.app.data.model.Task
import com.tasky.app.data.model.TaskWithProgress
import com.tasky.app.data.model.TaskWithSubtasks
import com.tasky.app.data.prefs.PreferencesRepository
import com.tasky.app.data.repo.TaskRepository
import com.tasky.app.ui.navigation.Destinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class TaskSort(val label: String) {
    MANUAL("My order"),
    DUE_DATE("Due date"),
    PRIORITY("Priority"),
    ALPHABETICAL("Name"),
}

/** Comparator for the active-task ordering under a given [sort]. Extracted for unit testing. */
fun taskComparator(sort: TaskSort): Comparator<TaskWithProgress> = when (sort) {
    TaskSort.MANUAL -> compareBy { it.task.position }
    TaskSort.DUE_DATE -> compareBy(nullsLast()) { it.task.dueAt }
    TaskSort.PRIORITY -> compareBy { it.task.priority.sortWeight }
    TaskSort.ALPHABETICAL -> compareBy { it.task.title.lowercase() }
}

data class TasksUiState(
    val listName: String = "",
    val active: List<TaskWithProgress> = emptyList(),
    val completed: List<TaskWithProgress> = emptyList(),
    val sort: TaskSort = TaskSort.MANUAL,
    val selecting: Boolean = false,
    val selectedIds: Set<Long> = emptySet(),
    val loading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TasksViewModel @Inject constructor(
    private val repository: TaskRepository,
    private val preferences: PreferencesRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val listId: Long = checkNotNull(savedStateHandle.get<String>(Destinations.ARG_LIST_ID)).toLong()

    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val selecting = MutableStateFlow(false)

    /** Other lists this list's tasks can be moved into (excludes the current list). */
    val otherLists: StateFlow<List<ListWithCount>> = repository.observeLists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val sortFlow = combine(
        repository.observeTasks(listId),
        preferences.preferences,
    ) { tasks, prefs -> tasks to runCatching { TaskSort.valueOf(prefs.taskSort) }.getOrDefault(TaskSort.MANUAL) }

    val uiState: StateFlow<TasksUiState> = combine(
        repository.observeList(listId),
        sortFlow,
        selecting,
        selectedIds,
    ) { list, (tasks, sortOption), isSelecting, selected ->
        val (done, active) = tasks.partition { it.task.isDone }
        // Drop ids that no longer exist (e.g. after delete) from the selection.
        val present = tasks.mapTo(HashSet()) { it.task.id }
        TasksUiState(
            listName = list?.name ?: "",
            active = active.sortedWith(taskComparator(sortOption)),
            completed = done.sortedByDescending { it.task.completedAt ?: 0L },
            sort = sortOption,
            selecting = isSelecting,
            selectedIds = selected.intersect(present),
            loading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksUiState())

    fun setSort(option: TaskSort) {
        viewModelScope.launch { preferences.setTaskSort(option.name) }
    }

    fun reorderTasks(orderedIds: List<Long>) {
        viewModelScope.launch { repository.reorderTasks(orderedIds) }
    }

    fun toggleDone(task: Task, done: Boolean) {
        viewModelScope.launch { repository.setTaskDone(task, done) }
    }

    // --- Selection mode ---

    fun startSelection(taskId: Long) {
        selecting.value = true
        selectedIds.value = setOf(taskId)
    }

    fun toggleSelection(taskId: Long) {
        val current = selectedIds.value
        val next = if (taskId in current) current - taskId else current + taskId
        selectedIds.value = next
        if (next.isEmpty()) selecting.value = false
    }

    fun clearSelection() {
        selectedIds.value = emptySet()
        selecting.value = false
    }

    fun selectAll(ids: List<Long>) {
        selectedIds.value = ids.toSet()
        if (ids.isNotEmpty()) selecting.value = true
    }

    private var lastDeletedBatch: List<TaskWithSubtasks> = emptyList()

    fun completeSelected(done: Boolean = true) {
        val ids = selectedIds.value.toList()
        clearSelection()
        viewModelScope.launch { repository.completeTasks(ids, done) }
    }

    fun moveSelected(targetListId: Long) {
        val ids = selectedIds.value.toList()
        clearSelection()
        viewModelScope.launch { repository.moveTasks(ids, targetListId) }
    }

    /** Deletes the selected tasks, keeping snapshots so the batch can be restored. */
    fun deleteSelected() {
        val ids = selectedIds.value.toList()
        clearSelection()
        viewModelScope.launch {
            lastDeletedBatch = repository.snapshotTasks(ids)
            repository.deleteTasks(ids)
        }
    }

    fun undoDeleteBatch() {
        val batch = lastDeletedBatch
        lastDeletedBatch = emptyList()
        if (batch.isEmpty()) return
        viewModelScope.launch { repository.restoreTasks(batch) }
    }

    // --- Single-task swipe delete + undo ---

    private var lastDeleted: TaskWithSubtasks? = null

    /** Deletes a task, keeping a snapshot so it can be restored via [undoDelete]. */
    fun deleteTask(task: Task) {
        viewModelScope.launch {
            lastDeleted = repository.snapshotTask(task.id)
            repository.deleteTask(task)
        }
    }

    /** Restores the most recently swiped-away task (and its subtasks). */
    fun undoDelete() {
        val snapshot = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch { repository.restoreTask(snapshot) }
    }
}
