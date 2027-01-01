package com.tanyiqu.tanlist.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanyiqu.tanlist.data.api.AppError
import com.tanyiqu.tanlist.data.api.displayMessage
import com.tanyiqu.tanlist.data.model.OverviewDto
import com.tanyiqu.tanlist.data.model.TagDto
import com.tanyiqu.tanlist.data.model.TaskDto
import com.tanyiqu.tanlist.data.model.TaskListDto
import com.tanyiqu.tanlist.data.repository.TanListRepository
import com.tanyiqu.tanlist.domain.TaskGroup
import com.tanyiqu.tanlist.domain.groupTasksByDue
import com.tanyiqu.tanlist.domain.nextOccurrenceText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class TaskListViewModel @Inject constructor(
    private val repository: TanListRepository,
) : ViewModel() {

    var scope by mutableStateOf("all")
        private set
    var tasks by mutableStateOf<List<TaskDto>>(emptyList())
        private set
    var total by mutableStateOf(0)
        private set
    var loading by mutableStateOf(true)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var offline by mutableStateOf(false)
        private set
    var hasMore by mutableStateOf(false)
        private set

    val overview: StateFlow<OverviewDto> = repository.overview
    val lists: StateFlow<List<TaskListDto>> =
        repository.listsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val tags: StateFlow<List<TagDto>> =
        repository.tagsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var page = 1
    private val pageSize = 50
    private var loadJob: Job? = null

    init {
        refresh(true)
    }

    fun groups(): List<TaskGroup> = groupTasksByDue(tasks)

    fun selectScope(newScope: String) {
        if (scope == newScope) return
        scope = newScope
        tasks = emptyList()
        total = 0
        hasMore = false
        loading = true
        refresh(true)
    }

    fun refresh(showLoading: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val key = cacheKey()
            if (showLoading && tasks.isEmpty()) loading = true
            refreshing = true
            error = null
            val cached = repository.loadCachedTasks(key)
            if (cached != null) {
                tasks = cached.tasks
                total = cached.total
                hasMore = cached.tasks.size < cached.total
            }
            viewModelScope.launch { repository.refreshMeta() }
            val result = repository.fetchTasks(key, params(1), append = false)
            result.onSuccess { pageDto ->
                tasks = pageDto.items
                total = pageDto.total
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
            refreshing = false
        }
    }

    fun loadMore() {
        if (loadingMore || loading || refreshing || !hasMore) return
        viewModelScope.launch {
            loadingMore = true
            val key = cacheKey()
            val next = page + 1
            repository.fetchTasks(key, params(next), append = true)
                .onSuccess { pageDto ->
                    tasks = (tasks + pageDto.items).distinctBy { it.id }
                    total = pageDto.total
                    page = next
                    hasMore = tasks.size < pageDto.total
                    offline = false
                }
                .onFailure { throwable ->
                    if (throwable is AppError.Network) offline = true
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

    private fun cacheKey(): String = "scope:$scope"

    private fun params(pageNumber: Int): Map<String, String> = mapOf(
        "scope" to scope,
        "page" to pageNumber.toString(),
        "page_size" to pageSize.toString(),
    )
}
