package com.tanyiqu.tanlist.ui.taskedit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanyiqu.tanlist.data.api.displayMessage
import com.tanyiqu.tanlist.data.model.RecurrenceRuleDto
import com.tanyiqu.tanlist.data.model.TagDto
import com.tanyiqu.tanlist.data.model.TaskDto
import com.tanyiqu.tanlist.data.model.TaskListDto
import com.tanyiqu.tanlist.data.repository.TanListRepository
import com.tanyiqu.tanlist.domain.buildTaskPayload
import com.tanyiqu.tanlist.domain.defaultNextHourTime
import com.tanyiqu.tanlist.domain.validateTaskTitle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class TaskFormSnapshot(
    val title: String,
    val notes: String,
    val listId: Long,
    val dueDate: LocalDate?,
    val dueTime: LocalTime?,
    val isAllDay: Boolean,
    val priority: Int,
    val reminderMinutes: Int?,
    val recurrence: RecurrenceRuleDto?,
    val tagIds: Set<Long>,
)

@HiltViewModel
class TaskEditViewModel @Inject constructor(
    private val repository: TanListRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val taskId: Long? = savedStateHandle.get<String>("taskId")?.toLongOrNull()
    val isEditing: Boolean = taskId != null

    var loading by mutableStateOf(isEditing)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var saving by mutableStateOf(false)
        private set
    var deleting by mutableStateOf(false)
        private set
    var savingError by mutableStateOf<String?>(null)
        private set
    var notice by mutableStateOf<String?>(null)
        private set

    var title by mutableStateOf("")
        private set
    var notes by mutableStateOf("")
        private set
    var listId by mutableStateOf(0L)
        private set
    var dueDate by mutableStateOf<LocalDate?>(null)
        private set
    var dueTime by mutableStateOf<LocalTime?>(null)
        private set
    var isAllDay by mutableStateOf(false)
        private set
    var priority by mutableStateOf(0)
        private set
    var reminderMinutes by mutableStateOf<Int?>(null)
        private set
    var recurrence by mutableStateOf<RecurrenceRuleDto?>(null)
        private set
    var tagIds by mutableStateOf<Set<Long>>(emptySet())
        private set
    var titleError by mutableStateOf<String?>(null)
        private set
    var isCompleted by mutableStateOf(false)
        private set

    private var initialSnapshot: TaskFormSnapshot? = null
    private var loadedEditingTask: TaskDto? = null

    val lists: StateFlow<List<TaskListDto>> =
        repository.listsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val tags: StateFlow<List<TagDto>> =
        repository.tagsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        val prefillDate = savedStateHandle.get<String>("date")?.takeIf { it.isNotBlank() }
        val prefillListId = savedStateHandle.get<String>("listId")?.toLongOrNull()
        viewModelScope.launch {
            repository.refreshMeta()
            val cachedLists = repository.cachedListsOnce()
            if (taskId != null) {
                val result = repository.getTask(taskId)
                result.onSuccess { task ->
                    applyTask(task)
                    loadedEditingTask = task
                    loading = false
                    initialSnapshot = currentSnapshot()
                }.onFailure { throwable ->
                    val cached = repository.getCachedTask(taskId)
                    if (cached != null) {
                        applyTask(cached)
                        loadedEditingTask = cached
                        initialSnapshot = currentSnapshot()
                    } else {
                        loadError = throwable.displayMessage()
                    }
                    loading = false
                }
            } else {
                if (!prefillDate.isNullOrBlank()) {
                    runCatching { LocalDate.parse(prefillDate) }.getOrNull()?.let { date ->
                        dueDate = date
                        isAllDay = true
                    }
                }
                listId = prefillListId
                    ?: cachedLists.firstOrNull { it.isInbox }?.id
                    ?: cachedLists.firstOrNull()?.id
                    ?: 0L
                loading = false
                initialSnapshot = currentSnapshot()
            }
        }
    }

    private fun applyTask(task: TaskDto) {
        title = task.title
        notes = task.notes.orEmpty()
        listId = task.list.id
        val local = com.tanyiqu.tanlist.domain.toShanghai(task.dueAt)
        dueDate = local?.toLocalDate()
        isAllDay = task.isAllDay
        dueTime = if (task.isAllDay) null else local?.toLocalTime()?.withSecond(0)?.withNano(0)
        priority = task.priority
        reminderMinutes = task.reminderMinutesBefore
        recurrence = task.recurrenceRule
        tagIds = task.tags.map { it.id }.toSet()
        isCompleted = task.isCompleted
        loadedEditingTask = task
    }

    private fun currentSnapshot(): TaskFormSnapshot = TaskFormSnapshot(
        title = title,
        notes = notes,
        listId = listId,
        dueDate = dueDate,
        dueTime = dueTime,
        isAllDay = isAllDay,
        priority = priority,
        reminderMinutes = reminderMinutes,
        recurrence = recurrence,
        tagIds = tagIds,
    )

    fun isDirty(): Boolean {
        val base = initialSnapshot ?: return false
        if (isEditing) return currentSnapshot() != base
        return title.isNotBlank() || notes.isNotBlank() || dueDate != null ||
            priority != 0 || reminderMinutes != null || recurrence != null || tagIds.isNotEmpty()
    }

    fun clearNotice() {
        notice = null
    }

    fun clearSavingError() {
        savingError = null
    }

    fun updateTitle(value: String) {
        title = value
        titleError = null
        savingError = null
    }

    fun updateNotes(value: String) {
        notes = value
        savingError = null
    }

    fun updateListId(value: Long) {
        listId = value
        savingError = null
    }

    fun updateDueDate(date: LocalDate?) {
        savingError = null
        if (date == null) {
            val rule = recurrence
            if (rule != null && (rule.mode == "scheduled" || rule.mode == "fixed_day")) {
                notice = "当前重复规则需要截止日期，请先修改重复规则"
                return
            }
            dueDate = null
            isAllDay = false
            reminderMinutes = null
            dueTime = null
            return
        }
        dueDate = date
        val rule = recurrence
        if (rule != null && rule.mode != "after_completion") {
            recurrence = rule.copy(anchorDate = date.toString())
        }
    }

    fun updateDueTime(time: LocalTime?) {
        savingError = null
        dueTime = time
        if (time != null) isAllDay = false
    }

    fun updateAllDay(value: Boolean) {
        savingError = null
        isAllDay = value
        if (value) {
            reminderMinutes = null
            dueTime = null
        } else {
            reminderMinutes = null
            if (dueTime == null) dueTime = defaultNextHourTime()
        }
    }

    fun updateReminder(minutes: Int?) {
        savingError = null
        if (dueDate == null || isAllDay) {
            notice = if (isAllDay) "全天任务不支持提醒，设置具体时间后才能提醒" else "设置具体时间后才能提醒"
            return
        }
        reminderMinutes = minutes
    }

    fun updatePriority(value: Int) {
        priority = value
        savingError = null
    }

    fun updateRecurrence(rule: RecurrenceRuleDto?) {
        savingError = null
        if (isCompleted) {
            notice = "已完成的非重复任务不支持设置重复"
            return
        }
        recurrence = if (rule != null && rule.mode != "after_completion") {
            rule.copy(anchorDate = dueDate?.toString())
        } else {
            rule
        }
    }

    fun toggleTag(id: Long) {
        val current = tagIds
        tagIds = if (id in current) {
            current - id
        } else {
            if (current.size >= 10) {
                notice = "一个任务最多添加 10 个标签"
                current
            } else {
                current + id
            }
        }
        savingError = null
    }

    fun save(onDone: (TaskDto) -> Unit) {
        if (saving) return
        val titleProblem = validateTaskTitle(title)
        if (titleProblem != null) {
            titleError = if (title.trim().isEmpty()) "标题不能为空" else titleProblem
            return
        }
        if (listId <= 0L) {
            savingError = "请选择所属清单"
            return
        }
        saving = true
        savingError = null
        viewModelScope.launch {
            val payload = buildTaskPayload(
                title = title,
                notes = notes.ifBlank { null },
                listId = listId,
                dueDate = dueDate,
                dueTime = dueTime,
                isAllDay = isAllDay,
                priority = priority,
                reminderMinutes = if (isAllDay || dueDate == null) null else reminderMinutes,
                recurrence = recurrence,
                tagIds = tagIds.toList(),
            )
            val result = if (taskId != null) {
                repository.updateTask(taskId, payload)
            } else {
                repository.createTask(payload)
            }
            saving = false
            result.onSuccess { task ->
                initialSnapshot = currentSnapshot()
                onDone(task)
            }.onFailure { throwable ->
                savingError = throwable.displayMessage()
            }
        }
    }

    fun delete(onDone: () -> Unit, onError: (String) -> Unit) {
        val id = taskId ?: return
        if (deleting) return
        deleting = true
        viewModelScope.launch {
            repository.deleteTask(id)
                .onSuccess {
                    deleting = false
                    onDone()
                }
                .onFailure { throwable ->
                    deleting = false
                    onError(throwable.displayMessage())
                }
        }
    }
}
