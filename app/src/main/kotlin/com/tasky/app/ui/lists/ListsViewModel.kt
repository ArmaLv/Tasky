package com.tasky.app.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tasky.app.data.model.ListWithCount
import com.tasky.app.data.model.TaskList
import com.tasky.app.data.repo.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ListsUiState(
    val lists: List<ListWithCount> = emptyList(),
    val loading: Boolean = true,
)

@HiltViewModel
class ListsViewModel @Inject constructor(
    private val repository: TaskRepository,
) : ViewModel() {

    val uiState: StateFlow<ListsUiState> =
        repository.observeLists()
            .map { ListsUiState(lists = it, loading = false) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListsUiState())

    fun createList(name: String, colorSeed: Int) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.createList(name, colorSeed) }
    }

    fun renameList(list: TaskList, newName: String, colorSeed: Int = list.colorSeed) {
        if (newName.isBlank()) return
        viewModelScope.launch { repository.renameList(list, newName, colorSeed) }
    }

    fun deleteList(list: TaskList) {
        viewModelScope.launch { repository.deleteList(list) }
    }

    fun reorderLists(orderedIds: List<Long>) {
        viewModelScope.launch { repository.reorderLists(orderedIds) }
    }
}
