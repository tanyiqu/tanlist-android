package com.tanyiqu.tanlist.ui.lists

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanyiqu.tanlist.data.api.AppError
import com.tanyiqu.tanlist.data.api.displayMessage
import com.tanyiqu.tanlist.data.model.TaskDto
import com.tanyiqu.tanlist.data.model.TaskListDto
import com.tanyiqu.tanlist.data.repository.TanListRepository
import com.tanyiqu.tanlist.domain.nextOccurrenceText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ListTasksViewModel @Inject constructor(
    private val repository: TanListRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val listId: Long = savedStateHandle.get<Long>("listId") ?: 0L

    var tasks by mutableStateOf<List<TaskDto>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var offline by mutableStateOf(false)
        private set
    var hasMore by mutableStateOf(false)
        private set
    var deleted by mutableStateOf(false)
        private set

    val lists: StateFlow<List<TaskListDto>> =
        repository.listsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val currentList: StateFlow<TaskListDto?> = repository.listsFlow
        .map { all -> all.firstOrNull { it.id == listId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private var page = 1
    private val pageSize = 50
    private var loadJob: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val key = cacheKey()
            loading = tasks.isEmpty()
            error = null
            val cached = repository.loadCachedTasks(key)
            if (cached != null) {
                tasks = cached.tasks
                hasMore = cached.tasks.size < cached.total
            }
            repository.refreshMeta()
            if (repository.cachedListsOnce().none { it.id == listId }) deleted = true
            val result = repository.fetchTasks(key, params(1), append = false)
            result.onSuccess { pageDto ->
                tasks = pageDto.items
                page = 1
                hasMore = tasks.size < pageDto.total
                offline = false
                error = null
            }.onFailure { throwable ->
                if (throwable is AppError.Network) {
                    offline = true
                    if (tasks.isEmpty()) error = throwable.displayMessage()
                } else {
                    error = throwable.displayMessage()
                }
            }
            loading = false
        }
    }

    fun loadMore() {
        if (loadingMore || loading || !hasMore) return
        viewModelScope.launch {
            loadingMore = true
            val next = page + 1
            repository.fetchTasks(cacheKey(), params(next), append = true)
                .onSuccess { pageDto ->
                    tasks = (tasks + pageDto.items).distinctBy { it.id }
                    page = next
                    hasMore = tasks.size < pageDto.total
                }
            loadingMore = false
        }
    }

    fun toggleTask(task: TaskDto, onMessage: (String) -> Unit) {
        if (!task.isPending) return
        viewModelScope.launch {
            repository.completeTask(task.id, UUID.randomUUID().toString())
                .onSuccess { response ->
                    if (response.advanced) {
                        onMessage("已完成本次，下次：${nextOccurrenceText(response.task)}")
                    }
                    refresh()
                }
                .onFailure { onMessage(it.displayMessage()) }
        }
    }

    private fun cacheKey(): String = "list:$listId"

    private fun params(pageNumber: Int): Map<String, String> = mapOf(
        "scope" to "all",
        "list_id" to listId.toString(),
        "page" to pageNumber.toString(),
        "page_size" to pageSize.toString(),
    )
}
