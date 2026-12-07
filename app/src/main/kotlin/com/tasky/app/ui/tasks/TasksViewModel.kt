package com.tasky.app.ui.tasks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tasky.app.data.model.Task
import com.tasky.app.data.model.TaskWithProgress
import com.tasky.app.data.model.TaskWithSubtasks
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
    val loading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TasksViewModel @Inject constructor(
    private val repository: TaskRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val listId: Long = checkNotNull(savedStateHandle.get<String>(Destinations.ARG_LIST_ID)).toLong()

    private val sort = MutableStateFlow(TaskSort.MANUAL)

    val uiState: StateFlow<TasksUiState> = combine(
        repository.observeList(listId),
        repository.observeTasks(listId),
        sort,
    ) { list, tasks, sortOption ->
        val (done, active) = tasks.partition { it.task.isDone }
        TasksUiState(
            listName = list?.name ?: "",
            active = active.sortedWith(taskComparator(sortOption)),
            completed = done.sortedByDescending { it.task.completedAt ?: 0L },
            sort = sortOption,
            loading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksUiState())

    fun setSort(option: TaskSort) {
        sort.value = option
    }

    fun reorderTasks(orderedIds: List<Long>) {
        viewModelScope.launch { repository.reorderTasks(orderedIds) }
    }

    fun toggleDone(task: Task, done: Boolean) {
        viewModelScope.launch { repository.setTaskDone(task, done) }
    }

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
