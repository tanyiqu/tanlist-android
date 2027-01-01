package com.tanyiqu.tanlist.ui.completed

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanyiqu.tanlist.data.api.AppError
import com.tanyiqu.tanlist.data.api.displayMessage
import com.tanyiqu.tanlist.data.model.TaskDto
import com.tanyiqu.tanlist.data.repository.TanListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CompletedViewModel @Inject constructor(
    private val repository: TanListRepository,
) : ViewModel() {

    var tasks by mutableStateOf<List<TaskDto>>(emptyList())
        private set
    var total by mutableStateOf(0)
        private set
    var loading by mutableStateOf(true)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var hasMore by mutableStateOf(false)
        private set

    private var page = 1
    private val pageSize = 50
    private var loadJob: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val key = "completed"
            loading = tasks.isEmpty()
            error = null
            val cached = repository.loadCachedTasks(key)
            if (cached != null) {
                tasks = cached.tasks
                total = cached.total
            }
            val result = repository.fetchTasks(key, params(1), append = false)
            result.onSuccess { pageDto ->
                tasks = pageDto.items
                total = pageDto.total
                page = 1
                hasMore = tasks.size < pageDto.total
                error = null
            }.onFailure { throwable ->
                if (throwable !is AppError.Network || tasks.isEmpty()) error = throwable.displayMessage()
            }
            loading = false
        }
    }

    fun loadMore() {
        if (loadingMore || loading || !hasMore) return
        viewModelScope.launch {
            loadingMore = true
            val next = page + 1
            repository.fetchTasks("completed", params(next), append = true)
                .onSuccess { pageDto ->
                    tasks = (tasks + pageDto.items).distinctBy { it.id }
                    total = pageDto.total
                    page = next
                    hasMore = tasks.size < pageDto.total
                }
            loadingMore = false
        }
    }

    fun toggleTask(task: TaskDto, onMessage: (String) -> Unit) {
        if (!task.isCompleted) return
        viewModelScope.launch {
            repository.uncompleteTask(task.id)
                .onSuccess {
                    onMessage("已恢复到待办")
                    refresh()
                }
                .onFailure { onMessage(it.displayMessage()) }
        }
    }

    private fun params(pageNumber: Int): Map<String, String> = mapOf(
        "status" to "completed",
        "page" to pageNumber.toString(),
        "page_size" to pageSize.toString(),
    )
}
