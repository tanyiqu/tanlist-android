package com.tanyiqu.tanlist.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    val id: Long,
    val username: String,
    @SerialName("display_name") val displayName: String,
    val timezone: String = "Asia/Shanghai",
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class AuthResponseDto(
    val user: UserDto,
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("token_type") val tokenType: String = "bearer",
    @SerialName("expires_in") val expiresIn: Int = 0,
)

@Serializable
data class RefreshResponseDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String = "bearer",
    @SerialName("expires_in") val expiresIn: Int = 0,
)

@Serializable
data class TaskListDto(
    val id: Long,
    val name: String,
    val color: String,
    val icon: String,
    @SerialName("is_inbox") val isInbox: Boolean = false,
    @SerialName("pending_count") val pendingCount: Int = 0,
)

@Serializable
data class TagDto(
    val id: Long,
    val name: String,
    val color: String,
    @SerialName("pending_count") val pendingCount: Int = 0,
)

@Serializable
data class TaskListBriefDto(
    val id: Long,
    val name: String,
    val color: String,
    val icon: String,
    @SerialName("is_inbox") val isInbox: Boolean = false,
)

@Serializable
data class TagBriefDto(
    val id: Long,
    val name: String,
    val color: String,
)

@Serializable
data class RecurrenceRuleDto(
    val version: Int = 1,
    val mode: String,
    val interval: Int = 1,
    val unit: String = "day",
    val weekdays: List<Int> = emptyList(),
    @SerialName("anchor_date") val anchorDate: String? = null,
)

@Serializable
data class TaskDto(
    val id: Long,
    val title: String,
    val notes: String? = null,
    val list: TaskListBriefDto,
    val tags: List<TagBriefDto> = emptyList(),
    @SerialName("due_at") val dueAt: String? = null,
    @SerialName("is_all_day") val isAllDay: Boolean = false,
    val priority: Int = 0,
    @SerialName("reminder_minutes_before") val reminderMinutesBefore: Int? = null,
    val status: String = "pending",
    @SerialName("completed_at") val completedAt: String? = null,
    @SerialName("recurrence_rule") val recurrenceRule: RecurrenceRuleDto? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
) {
    val isPending: Boolean get() = status == "pending"
    val isCompleted: Boolean get() = status == "completed"
}

@Serializable
data class TaskCompletionDto(
    val id: Long = 0,
    @SerialName("title_snapshot") val titleSnapshot: String = "",
    @SerialName("occurrence_due_at") val occurrenceDueAt: String? = null,
    @SerialName("completed_at") val completedAt: String = "",
)

@Serializable
data class CompleteResponseDto(
    val task: TaskDto,
    val advanced: Boolean = false,
    val completion: TaskCompletionDto? = null,
)

@Serializable
data class PageDto<T>(
    val items: List<T> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 50,
)

@Serializable
data class OverviewDto(
    val pending: Map<String, Int> = emptyMap(),
    val completed: Int = 0,
) {
    fun count(scope: String): Int = pending[scope] ?: 0
}

@Serializable
data class ErrorDetailDto(
    val field: String = "",
    val reason: String = "",
)

@Serializable
data class ErrorPayloadDto(
    val code: String = "ERROR",
    val message: String = "请求失败",
    val details: List<ErrorDetailDto>? = null,
)

@Serializable
data class ErrorEnvelopeDto(
    val error: ErrorPayloadDto,
)

@Serializable
data class RegisterRequest(
    val username: String,
    val password: String,
    @SerialName("display_name") val displayName: String? = null,
)

@Serializable
data class LoginRequest(
    val username: String,
    val password: String,
)

@Serializable
data class RefreshRequest(
    @SerialName("refresh_token") val refreshToken: String,
)

@Serializable
data class LogoutRequest(
    @SerialName("refresh_token") val refreshToken: String? = null,
)

@Serializable
data class ListRequest(
    val name: String? = null,
    val color: String? = null,
    val icon: String? = null,
)

@Serializable
data class TagRequest(
    val name: String? = null,
    val color: String? = null,
)

object Priorities {
    const val NONE = 0
    const val LOW = 1
    const val MEDIUM = 2
    const val HIGH = 3

    val labels = listOf("无", "低", "中", "高")
}

object ReminderOptions {
    val values: List<Int?> = listOf(null, 0, 5, 15, 30, 60, 1440)

    fun label(minutes: Int?): String = when {
        minutes == null -> "不提醒"
        minutes == 0 -> "准时"
        minutes % 1440 == 0 -> "提前 ${minutes / 1440} 天"
        minutes % 60 == 0 -> "提前 ${minutes / 60} 小时"
        else -> "提前 $minutes 分钟"
    }
}

object RecurrenceUnits {
    val labels: Map<String, String> = mapOf("day" to "天", "week" to "周", "month" to "月", "year" to "年")
}

val WeekdayLabels: Map<Int, String> = mapOf(
    1 to "周一",
    2 to "周二",
    3 to "周三",
    4 to "周四",
    5 to "周五",
    6 to "周六",
    7 to "周日",
)

val PresetColors: List<String> = listOf(
    "#4C7DF0", "#7C6CF2", "#4C9AFF", "#2F9E6B", "#D99A1B", "#E5484D", "#D9639B", "#6B7280",
)

val PresetIcons: List<String> = listOf(
    "📥", "👤", "💻", "📋", "📌", "🏠", "💼", "📚", "🏃", "🛒", "❤️", "🐾", "🎯", "✈️", "💡", "⭐",
)

@Serializable
data class UpdateMeRequest(
    @SerialName("display_name") val displayName: String,
)

@Serializable
data class ChangePasswordRequest(
    @SerialName("old_password") val oldPassword: String,
    @SerialName("new_password") val newPassword: String,
)
