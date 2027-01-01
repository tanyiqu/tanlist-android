package com.tanyiqu.tanlist.ui.lists

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanyiqu.tanlist.data.model.TaskListDto
import com.tanyiqu.tanlist.data.repository.TanListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ListsViewModel @Inject constructor(
    private val repository: TanListRepository,
) : ViewModel() {

    val lists: StateFlow<List<TaskListDto>> =
        repository.listsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var loading by mutableStateOf(true)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            error = null
            val result = repository.refreshMeta()
            result.onFailure { if (lists.value.isEmpty()) error = it.message ?: "加载失败" }
            loading = false
        }
    }

    fun createList(name: String, color: String, icon: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = repository.createList(name.trim(), color, icon)
            onDone(result.map { Unit })
        }
    }

    fun updateList(id: Long, name: String, color: String, icon: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = repository.updateList(id, name.trim(), color, icon)
            onDone(result.map { Unit })
        }
    }

    fun deleteList(id: Long, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteList(id)
            onDone(result)
        }
    }
}
