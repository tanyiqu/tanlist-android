package com.tanyiqu.tanlist.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Upsert
    suspend fun upsert(user: UserEntity)

    @Query("SELECT * FROM users LIMIT 1")
    suspend fun first(): UserEntity?

    @Query("DELETE FROM users")
    suspend fun clear()
}

@Dao
interface ListDao {
    @Query("SELECT * FROM lists ORDER BY position ASC, id ASC")
    fun observe(): Flow<List<ListEntity>>

    @Query("SELECT * FROM lists ORDER BY position ASC, id ASC")
    suspend fun getAll(): List<ListEntity>

    @Upsert
    suspend fun upsertAll(items: List<ListEntity>)

    @Query("DELETE FROM lists")
    suspend fun clear()
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY position ASC, id ASC")
    fun observe(): Flow<List<TagEntity>>

    @Upsert
    suspend fun upsertAll(items: List<TagEntity>)

    @Query("DELETE FROM tags")
    suspend fun clear()
}

@Dao
interface TaskDao {
    @Upsert
    suspend fun upsert(items: List<TaskEntity>)

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun byId(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE id IN (:ids)")
    suspend fun byIds(ids: List<Long>): List<TaskEntity>

    @Query("SELECT * FROM tasks")
    suspend fun all(): List<TaskEntity>

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM tasks")
    suspend fun clear()
}

@Dao
interface ViewCacheDao {
    @Query("SELECT * FROM view_cache WHERE viewKey = :key")
    suspend fun get(key: String): ViewCacheEntity?

    @Upsert
    suspend fun put(item: ViewCacheEntity)

    @Query("DELETE FROM view_cache")
    suspend fun clear()
}

@Dao
interface KvDao {
    @Query("SELECT value FROM kv WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Query("SELECT value FROM kv WHERE `key` = :key")
    fun observe(key: String): Flow<String?>

    @Upsert
    suspend fun put(item: KeyValueEntity)

    @Query("DELETE FROM kv")
    suspend fun clear()
}
