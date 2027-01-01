package com.tanyiqu.tanlist.data.repository

import androidx.room.withTransaction
import com.tanyiqu.tanlist.data.api.AppError
import com.tanyiqu.tanlist.data.api.MetaApi
import com.tanyiqu.tanlist.data.api.TaskApi
import com.tanyiqu.tanlist.data.api.apiCall
import com.tanyiqu.tanlist.data.local.AppDatabase
import com.tanyiqu.tanlist.data.local.CachedTasks
import com.tanyiqu.tanlist.data.local.KeyValueEntity
import com.tanyiqu.tanlist.data.local.TaskEntity
import com.tanyiqu.tanlist.data.local.ViewCacheEntity
import com.tanyiqu.tanlist.data.local.toDto
import com.tanyiqu.tanlist.data.local.toEntity
import com.tanyiqu.tanlist.data.model.CompleteResponseDto
import com.tanyiqu.tanlist.data.model.OverviewDto
import com.tanyiqu.tanlist.data.model.PageDto
import com.tanyiqu.tanlist.data.model.TagDto
import com.tanyiqu.tanlist.data.model.TaskDto
import com.tanyiqu.tanlist.data.model.TaskListDto
import com.tanyiqu.tanlist.data.model.ListRequest
import com.tanyiqu.tanlist.data.model.TagRequest
import com.tanyiqu.tanlist.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

private const val KEY_OVERVIEW = "cache_overview"
private const val KEY_LAST_VIEW = "cache_last_view"

@Singleton
class TanListRepository @Inject constructor(
    private val database: AppDatabase,
    private val taskApi: TaskApi,
    private val metaApi: MetaApi,
    private val json: Json,
    private val reminderScheduler: ReminderScheduler,
) {
    private val listDao = database.listDao()
    private val tagDao = database.tagDao()
    private val taskDao = database.taskDao()
    private val viewCacheDao = database.viewCacheDao()
    private val kvDao = database.kvDao()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jsonMediaType = "application/json".toMediaType()

    val listsFlow: Flow<List<TaskListDto>> = listDao.observe().map { list -> list.map { it.toDto() } }
    val tagsFlow: Flow<List<TagDto>> = tagDao.observe().map { list -> list.map { it.toDto() } }

    private val _overview = MutableStateFlow(OverviewDto())
    val overview: StateFlow<OverviewDto> = _overview.asStateFlow()

    init {
        scope.launch {
            val cached = kvDao.get(KEY_OVERVIEW) ?: return@launch
            runCatching { json.decodeFromString<OverviewDto>(cached) }.getOrNull()?.let { _overview.value = it }
        }
    }

    suspend fun cachedListsOnce(): List<TaskListDto> = listDao.getAll().map { it.toDto() }

    /** 同步清单、标签与数量统计；失败时保留本地缓存并返回错误。 */
    suspend fun refreshMeta(): Result<OverviewDto> {
        val result = apiCall {
            val lists = metaApi.lists()
            val tags = metaApi.tags()
            val overview = metaApi.overview()
            database.withTransaction {
                listDao.clear()
                listDao.upsertAll(lists.mapIndexed { index, dto -> dto.toEntity(index) })
                tagDao.clear()
                tagDao.upsertAll(tags.mapIndexed { index, dto -> dto.toEntity(index) })
                kvDao.put(KeyValueEntity(KEY_OVERVIEW, json.encodeToString(overview)))
            }
            overview
        }
        result.onSuccess { _overview.value = it }
        return result
    }

    private fun refreshMetaAsync() {
        scope.launch { refreshMeta() }
    }

    suspend fun createList(name: String, color: String, icon: String): Result<TaskListDto> {
        val result = apiCall { metaApi.createList(ListRequest(name = name, color = color, icon = icon)) }
        if (result.isSuccess) refreshMeta()
        return result
    }

    suspend fun updateList(id: Long, name: String, color: String, icon: String): Result<TaskListDto> {
        val result = apiCall { metaApi.updateList(id, ListRequest(name = name, color = color, icon = icon)) }
        if (result.isSuccess) refreshMeta()
        return result
    }

    suspend fun deleteList(id: Long): Result<Unit> {
        val result = apiCall { metaApi.deleteList(id) }
        if (result.isSuccess) refreshMeta()
        return result
    }

    suspend fun createTag(name: String, color: String): Result<TagDto> {
        val result = apiCall { metaApi.createTag(TagRequest(name = name, color = color)) }
        if (result.isSuccess) refreshMeta()
        return result
    }

    suspend fun updateTag(id: Long, name: String, color: String): Result<TagDto> {
        val result = apiCall { metaApi.updateTag(id, TagRequest(name = name, color = color)) }
        if (result.isSuccess) refreshMeta()
        return result
    }

    suspend fun deleteTag(id: Long): Result<Unit> {
        val result = apiCall { metaApi.deleteTag(id) }
        if (result.isSuccess) refreshMeta()
        return result
    }

    suspend fun fetchTasks(viewKey: String, params: Map<String, String>, append: Boolean): Result<PageDto<TaskDto>> {
        val result = apiCall { taskApi.list(params) }
        result.onSuccess { page ->
            database.withTransaction {
                if (page.items.isNotEmpty()) {
                    taskDao.upsert(page.items.map { TaskEntity(it.id, json.encodeToString(it)) })
                }
                val existingIds = if (append) {
                    viewCacheDao.get(viewKey)?.let { decodeIds(it.taskIdsJson) } ?: emptyList()
                } else {
                    emptyList()
                }
                val ids = (existingIds + page.items.map { it.id }).distinct()
                viewCacheDao.put(ViewCacheEntity(viewKey, json.encodeToString(ids), page.total))
                kvDao.put(KeyValueEntity(KEY_LAST_VIEW, viewKey))
            }
            rescheduleRemindersInternal()
        }
        return result
    }

    suspend fun loadCachedTasks(viewKey: String): CachedTasks? {
        val cache = viewCacheDao.get(viewKey) ?: return null
        val ids = decodeIds(cache.taskIdsJson)
        if (ids.isEmpty()) return CachedTasks(emptyList(), cache.total)
        val entities = taskDao.byIds(ids).associateBy { it.id }
        val tasks = ids.mapNotNull { id ->
            entities[id]?.let { entity -> decodeTask(entity.rawJson) }
        }
        return CachedTasks(tasks, cache.total)
    }

    suspend fun getCachedTask(id: Long): TaskDto? = taskDao.byId(id)?.let { decodeTask(it.rawJson) }

    suspend fun getTask(id: Long): Result<TaskDto> {
        val result = apiCall { taskApi.get(id) }
        result.onSuccess { task ->
            taskDao.upsert(listOf(TaskEntity(task.id, json.encodeToString(task))))
        }
        if (result.isFailure && result.exceptionOrNull() is AppError.Network) {
            val cached = getCachedTask(id)
            if (cached != null) return Result.success(cached)
        }
        return result
    }

    suspend fun createTask(payload: JsonObject): Result<TaskDto> {
        val result = apiCall { taskApi.create(payload.asRequestBody()) }
        result.onSuccess { task ->
            taskDao.upsert(listOf(TaskEntity(task.id, json.encodeToString(task))))
            rescheduleRemindersInternal()
            refreshMetaAsync()
        }
        return result
    }

    suspend fun updateTask(id: Long, payload: JsonObject): Result<TaskDto> {
        val result = apiCall { taskApi.update(id, payload.asRequestBody()) }
        result.onSuccess { task ->
            taskDao.upsert(listOf(TaskEntity(task.id, json.encodeToString(task))))
            rescheduleRemindersInternal()
            refreshMetaAsync()
        }
        return result
    }

    suspend fun completeTask(id: Long, idempotencyKey: String): Result<CompleteResponseDto> {
        val result = apiCall { taskApi.complete(id, idempotencyKey) }
        result.onSuccess { response ->
            taskDao.upsert(listOf(TaskEntity(response.task.id, json.encodeToString(response.task))))
            rescheduleRemindersInternal()
            refreshMetaAsync()
        }
        return result
    }

    suspend fun uncompleteTask(id: Long): Result<TaskDto> {
        val result = apiCall { taskApi.uncomplete(id) }
        result.onSuccess { task ->
            taskDao.upsert(listOf(TaskEntity(task.id, json.encodeToString(task))))
            rescheduleRemindersInternal()
            refreshMetaAsync()
        }
        return result
    }

    suspend fun deleteTask(id: Long): Result<Unit> {
        val result = apiCall { taskApi.delete(id) }
        result.onSuccess {
            taskDao.delete(id)
            rescheduleRemindersInternal()
            refreshMetaAsync()
        }
        return result
    }

    suspend fun searchTasks(q: String, status: String, page: Int, pageSize: Int): Result<PageDto<TaskDto>> {
        val params = mapOf(
            "q" to q,
            "status" to status,
            "page" to page.toString(),
            "page_size" to pageSize.toString(),
        )
        return apiCall { taskApi.list(params) }
    }

    /** 周期同步：刷新清单/标签/统计，并拉取全部待办任务用于重新注册本地提醒。 */
    suspend fun syncForReminders(): Result<Unit> {
        val meta = refreshMeta()
        if (meta.isFailure) return Result.failure(meta.exceptionOrNull() ?: AppError.Unknown())
        val all = ArrayList<TaskDto>()
        var page = 1
        while (page <= 10) {
            val result = apiCall {
                taskApi.list(
                    mapOf(
                        "scope" to "all",
                        "page" to page.toString(),
                        "page_size" to "200",
                    ),
                )
            }
            val data = result.getOrElse { return Result.failure(it) }
            all.addAll(data.items)
            if (all.size >= data.total || data.items.isEmpty()) break
            page += 1
        }
        database.withTransaction {
            if (all.isNotEmpty()) {
                taskDao.upsert(all.map { TaskEntity(it.id, json.encodeToString(it)) })
            }
        }
        reminderScheduler.sync(all)
        return Result.success(Unit)
    }

    suspend fun rescheduleRemindersFromCache() {
        withContext(Dispatchers.IO) { rescheduleRemindersInternal() }
    }

    private suspend fun rescheduleRemindersInternal() {
        val tasks = taskDao.all().mapNotNull { decodeTask(it.rawJson) }
        reminderScheduler.sync(tasks)
    }

    suspend fun clearCache() {
        withContext(Dispatchers.IO) {
            runCatching { database.clearAllTables() }
            runCatching { reminderScheduler.clearAll() }
        }
        _overview.value = OverviewDto()
    }

    private fun decodeTask(raw: String): TaskDto? =
        runCatching { json.decodeFromString<TaskDto>(raw) }.getOrNull()

    private fun decodeIds(raw: String): List<Long> =
        runCatching { json.decodeFromString<List<Long>>(raw) }.getOrDefault(emptyList())

    private fun JsonObject.asRequestBody(): RequestBody = toString().toRequestBody(jsonMediaType)
}
