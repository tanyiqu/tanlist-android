package com.tanyiqu.tanlist.ui.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanyiqu.tanlist.data.api.displayMessage
import com.tanyiqu.tanlist.data.model.TaskDto
import com.tanyiqu.tanlist.data.repository.TanListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: TanListRepository,
) : ViewModel() {

    var query by mutableStateOf("")
        private set
    var tab by mutableStateOf("pending")
        private set
    var results by mutableStateOf<List<TaskDto>>(emptyList())
        private set
    var total by mutableStateOf(0)
        private set
    var loading by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var hasMore by mutableStateOf(false)
        private set
    var searched by mutableStateOf(false)
        private set

    private var page = 1
    private val pageSize = 20
    private var searchJob: Job? = null

    fun updateQuery(value: String) {
        query = value
        if (value.isBlank()) {
            searchJob?.cancel()
            results = emptyList()
            total = 0
            searched = false
            error = null
            loading = false
        }
    }

    fun selectTab(value: String) {
        if (tab == value) return
        tab = value
        if (query.isNotBlank()) search(reset = true)
    }

    fun search(reset: Boolean) {
        val keyword = query.trim().take(100)
        if (keyword.isEmpty()) return
        if (!reset && (loadingMore || !hasMore)) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val targetPage = if (reset) 1 else page + 1
            if (reset) {
                loading = true
                error = null
            } else {
                loadingMore = true
            }
            val activeTab = tab
            repository.searchTasks(keyword, activeTab, targetPage, pageSize)
                .onSuccess { pageDto ->
                    if (activeTab != tab) return@onSuccess
                    results = if (reset) pageDto.items else (results + pageDto.items).distinctBy { it.id }
                    total = pageDto.total
                    page = targetPage
                    hasMore = results.size < pageDto.total
                    searched = true
                    error = null
                }
                .onFailure { throwable ->
                    error = throwable.displayMessage()
                    searched = true
                }
            loading = false
            loadingMore = false
        }
    }

    fun toggleTask(task: TaskDto, onMessage: (String) -> Unit) {
        viewModelScope.launch {
            val result = if (task.isPending) {
                repository.completeTask(task.id, UUID.randomUUID().toString()).map { Unit }
            } else {
                repository.uncompleteTask(task.id).map { Unit }
            }
            result.onSuccess {
                onMessage(if (task.isPending) "已完成" else "已恢复到待办")
                search(reset = true)
            }.onFailure { onMessage(it.displayMessage()) }
        }
    }
}
