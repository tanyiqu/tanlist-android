package com.tanyiqu.tanlist.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.tanyiqu.tanlist.data.model.TaskDto
import com.tanyiqu.tanlist.data.model.TagDto
import com.tanyiqu.tanlist.data.model.TaskListDto
import com.tanyiqu.tanlist.data.model.UserDto

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: Long,
    val username: String,
    val displayName: String,
    val timezone: String,
    val createdAt: String,
)

fun UserEntity.toDto(): UserDto = UserDto(
    id = id,
    username = username,
    displayName = displayName,
    timezone = timezone,
    createdAt = createdAt,
)

fun UserDto.toEntity(): UserEntity = UserEntity(
    id = id,
    username = username,
    displayName = displayName,
    timezone = timezone,
    createdAt = createdAt,
)

@Entity(tableName = "lists")
data class ListEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val color: String,
    val icon: String,
    val isInbox: Boolean,
    val pendingCount: Int,
    val position: Int,
)

fun ListEntity.toDto(): TaskListDto = TaskListDto(
    id = id,
    name = name,
    color = color,
    icon = icon,
    isInbox = isInbox,
    pendingCount = pendingCount,
)

fun TaskListDto.toEntity(position: Int): ListEntity = ListEntity(
    id = id,
    name = name,
    color = color,
    icon = icon,
    isInbox = isInbox,
    pendingCount = pendingCount,
    position = position,
)

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val color: String,
    val pendingCount: Int,
    val position: Int,
)

fun TagEntity.toDto(): TagDto = TagDto(id = id, name = name, color = color, pendingCount = pendingCount)

fun TagDto.toEntity(position: Int): TagEntity = TagEntity(
    id = id,
    name = name,
    color = color,
    pendingCount = pendingCount,
    position = position,
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: Long,
    val rawJson: String,
)

@Entity(tableName = "view_cache")
data class ViewCacheEntity(
    @PrimaryKey val viewKey: String,
    val taskIdsJson: String,
    val total: Int,
)

@Entity(tableName = "kv")
data class KeyValueEntity(
    @PrimaryKey val key: String,
    val value: String,
)

data class CachedTasks(
    val tasks: List<TaskDto>,
    val total: Int,
)
