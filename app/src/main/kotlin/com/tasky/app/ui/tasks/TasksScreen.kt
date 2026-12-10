package com.tasky.app.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasky.app.data.model.TaskWithProgress
import com.tasky.app.ui.components.EmptyState
import com.tasky.app.ui.components.TaskRow
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    onBack: () -> Unit,
    onAddTask: () -> Unit,
    onOpenTask: (Long) -> Unit,
    viewModel: TasksViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val otherLists by viewModel.otherLists.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var sortMenuOpen by remember { mutableStateOf(false) }
    var completedExpanded by rememberSaveable { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }

    // While selecting, the system back gesture cancels the selection instead of leaving the screen.
    BackHandler(enabled = state.selecting) { viewModel.clearSelection() }

    // Local, mutable copy of the active tasks so drag-reorder can update order live; it is
    // re-synced whenever the persisted order changes.
    val lazyListState = rememberLazyListState()
    val activeItems = remember { mutableStateListOf<TaskWithProgress>() }
    LaunchedEffect(state.active) {
        activeItems.clear()
        activeItems.addAll(state.active)
    }
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val fromIdx = activeItems.indexOfFirst { it.task.id == from.key }
        val toIdx = activeItems.indexOfFirst { it.task.id == to.key }
        if (fromIdx in activeItems.indices && toIdx in activeItems.indices) {
            activeItems.add(toIdx, activeItems.removeAt(fromIdx))
        }
    }

    fun deleteSelectedWithUndo() {
        val count = state.selectedIds.size
        viewModel.deleteSelected()
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = if (count == 1) "Task deleted" else "$count tasks deleted",
                actionLabel = "Undo",
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDeleteBatch()
        }
    }

    Scaffold(
        topBar = {
            if (state.selecting) {
                SelectionTopBar(
                    count = state.selectedIds.size,
                    onClose = { viewModel.clearSelection() },
                    onComplete = { viewModel.completeSelected(done = true) },
                    onMove = { showMoveDialog = true },
                    onDelete = { deleteSelectedWithUndo() },
                )
            } else {
                TopAppBar(
                    title = { Text(state.listName) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (state.active.isNotEmpty()) {
                            IconButton(onClick = { viewModel.selectAll(state.active.map { it.task.id }) }) {
                                Icon(Icons.Outlined.Checklist, contentDescription = "Select tasks")
                            }
                        }
                        Box {
                            IconButton(onClick = { sortMenuOpen = true }) {
                                Icon(Icons.Outlined.Sort, contentDescription = "Sort")
                            }
                            DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                                TaskSort.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.label) },
                                        leadingIcon = {
                                            RadioButton(selected = option == state.sort, onClick = null)
                                        },
                                        onClick = {
                                            viewModel.setSort(option)
                                            sortMenuOpen = false
                                        },
                                    )
                                }
                            }
                        }
                    },
                )
            }
        },
        floatingActionButton = {
            if (!state.selecting) {
                FloatingActionButton(onClick = onAddTask) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add task")
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (!state.loading && state.active.isEmpty() && state.completed.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.CheckCircle,
                title = "Nothing here yet",
                subtitle = "Tap + to add your first task to this list.",
                modifier = Modifier.padding(padding),
            )
        } else {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 8.dp, bottom = 96.dp),
            ) {
                items(activeItems, key = { it.task.id }) { item ->
                    ReorderableItem(reorderableState, key = item.task.id) { isDragging ->
                        if (state.selecting) {
                            SelectableTaskRow(
                                item = item,
                                selected = item.task.id in state.selectedIds,
                                onToggle = { viewModel.toggleSelection(item.task.id) },
                            )
                        } else {
                            SwipeableTaskRow(
                                item = item,
                                dragHandle = Modifier.longPressDraggableHandle(
                                    enabled = state.sort == TaskSort.MANUAL,
                                    onDragStopped = {
                                        viewModel.reorderTasks(activeItems.map { it.task.id })
                                    },
                                ),
                                dragging = isDragging,
                                onToggleDone = { done -> viewModel.toggleDone(item.task, done) },
                                onClick = { onOpenTask(item.task.id) },
                                onLongClick = { viewModel.startSelection(item.task.id) },
                                onDelete = {
                                    viewModel.deleteTask(item.task)
                                    scope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Task deleted",
                                            actionLabel = "Undo",
                                        )
                                        if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete()
                                    }
                                },
                            )
                        }
                    }
                }

                if (state.completed.isNotEmpty()) {
                    item(key = "completed_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { completedExpanded = !completedExpanded }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Completed (${state.completed.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = if (completedExpanded) Icons.Outlined.ExpandLess
                                else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider()
                    }
                    if (completedExpanded) {
                        items(state.completed, key = { it.task.id }) { item ->
                            Box(modifier = Modifier.clickable { onOpenTask(item.task.id) }) {
                                TaskRow(item = item, onToggleDone = { done -> viewModel.toggleDone(item.task, done) })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMoveDialog) {
        MoveToListDialog(
            lists = otherLists.filter { it.id != viewModel.listId },
            onDismiss = { showMoveDialog = false },
            onPick = { targetId ->
                showMoveDialog = false
                viewModel.moveSelected(targetId)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(
    count: Int,
    onClose: () -> Unit,
    onComplete: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
) {
    TopAppBar(
        title = { Text("$count selected") },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = "Cancel selection")
            }
        },
        actions = {
            IconButton(onClick = onComplete, enabled = count > 0) {
                Icon(Icons.Outlined.DoneAll, contentDescription = "Mark done")
            }
            IconButton(onClick = onMove, enabled = count > 0) {
                Icon(Icons.Outlined.DriveFileMove, contentDescription = "Move to list")
            }
            IconButton(onClick = onDelete, enabled = count > 0) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete")
            }
        },
    )
}

@Composable
private fun SelectableTaskRow(
    item: TaskWithProgress,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    val background = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .clickable { onToggle() }
            .padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = selected, onCheckedChange = { onToggle() })
        Box(modifier = Modifier.weight(1f)) {
            TaskRow(item = item, onToggleDone = { /* disabled in selection mode */ })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTaskRow(
    item: TaskWithProgress,
    onToggleDone: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
    dragHandle: Modifier = Modifier,
    dragging: Boolean = false,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart || value == SwipeToDismissBoxValue.StartToEnd) {
                onDelete()
                true
            } else {
                false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        },
    ) {
        val background = if (dragging) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surface
        }
        Box(
            modifier = dragHandle
                .background(background)
                .combinedClickableCompat(onClick = onClick, onLongClick = onLongClick),
        ) {
            TaskRow(item = item, onToggleDone = onToggleDone)
        }
    }
}

/** Small wrapper so the long-press (enter selection) and tap (open) gestures share one modifier. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
): Modifier = this.combinedClickable(onClick = onClick, onLongClick = onLongClick)

@Composable
private fun MoveToListDialog(
    lists: List<com.tasky.app.data.model.ListWithCount>,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move to list") },
        text = {
            if (lists.isEmpty()) {
                Text("There are no other lists to move these tasks to.")
            } else {
                androidx.compose.foundation.layout.Column {
                    lists.forEach { list ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(list.id) }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(list.name)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
