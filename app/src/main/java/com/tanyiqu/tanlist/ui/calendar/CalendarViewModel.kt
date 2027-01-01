package com.tanyiqu.tanlist.ui.calendar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanyiqu.tanlist.data.api.AppError
import com.tanyiqu.tanlist.data.api.displayMessage
import com.tanyiqu.tanlist.data.model.TaskDto
import com.tanyiqu.tanlist.data.repository.TanListRepository
import com.tanyiqu.tanlist.domain.nextOccurrenceText
import com.tanyiqu.tanlist.domain.todayShanghai
import com.tanyiqu.tanlist.domain.toShanghai
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val repository: TanListRepository,
) : ViewModel() {

    var month by mutableStateOf(YearMonth.from(todayShanghai()))
        private set
    var tasks by mutableStateOf<List<TaskDto>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var offline by mutableStateOf(false)
        private set

    private var loadJob: Job? = null
    private var loadedKey: String? = null

    init {
        loadMonth()
    }

    fun previousMonth() {
        month = month.minusMonths(1)
        loadMonth()
    }

    fun nextMonth() {
        month = month.plusMonths(1)
        loadMonth()
    }

    fun goToMonth(target: YearMonth) {
        if (target == month) return
        month = target
        loadMonth()
    }

    fun tasksOn(date: LocalDate): List<TaskDto> = tasks.filter { task ->
        val local = toShanghai(task.dueAt)?.toLocalDate()
        local == date
    }

    fun loadMonth() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val current = month
            val key = "calendar:$current"
            val from = current.atDay(1).toString()
            val to = current.atEndOfMonth().toString()
            if (loadedKey != key) {
                tasks = emptyList()
                loadedKey = key
            }
            loading = tasks.isEmpty()
            error = null
            val cached = repository.loadCachedTasks(key)
            if (cached != null) {
                tasks = cached.tasks
            }
            val result = repository.fetchTasks(
                key,
                mapOf(
                    "from" to from,
                    "to" to to,
                    "page" to "1",
                    "page_size" to "200",
                ),
                append = false,
            )
            result.onSuccess { pageDto ->
                if (month == current) {
                    tasks = pageDto.items
                    offline = false
                    error = null
                }
            }.onFailure { throwable ->
                if (month == current) {
                    if (throwable is AppError.Network) {
                        offline = true
                        if (tasks.isEmpty()) error = throwable.displayMessage()
                    } else {
                        error = throwable.displayMessage()
                    }
                }
            }
            loading = false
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
                    loadMonth()
                }
                .onFailure { onMessage(it.displayMessage()) }
        }
    }
}
