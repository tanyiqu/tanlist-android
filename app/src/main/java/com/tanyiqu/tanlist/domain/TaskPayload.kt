package com.tanyiqu.tanlist.domain

import com.tanyiqu.tanlist.data.model.RecurrenceRuleDto
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.LocalTime

/**
 * 构造新建/编辑任务的 JSON 请求体。
 * 显式放入 JsonNull 表示清空可空字段（如 due_at、notes、reminder_minutes_before、recurrence_rule）。
 */
fun buildTaskPayload(
    title: String,
    notes: String?,
    listId: Long,
    dueDate: LocalDate?,
    dueTime: LocalTime?,
    isAllDay: Boolean,
    priority: Int,
    reminderMinutes: Int?,
    recurrence: RecurrenceRuleDto?,
    tagIds: List<Long>,
): JsonObject = buildJsonObject {
    put("title", title.trim())
    if (notes.isNullOrBlank()) put("notes", JsonNull) else put("notes", notes)
    put("list_id", listId)
    if (dueDate == null) {
        put("due_at", JsonNull)
        put("is_all_day", false)
        put("reminder_minutes_before", JsonNull)
    } else if (isAllDay) {
        put("due_at", localMidnightToIso(dueDate))
        put("is_all_day", true)
        put("reminder_minutes_before", JsonNull)
    } else {
        put("due_at", localDateTimeToIso(dueDate, dueTime ?: defaultNextHourTime()))
        put("is_all_day", false)
        if (reminderMinutes != null) put("reminder_minutes_before", reminderMinutes) else put("reminder_minutes_before", JsonNull)
    }
    put("priority", priority)
    if (recurrence == null) {
        put("recurrence_rule", JsonNull)
    } else {
        put(
            "recurrence_rule",
            buildJsonObject {
                put("version", 1)
                put("mode", recurrence.mode)
                put("interval", recurrence.interval.coerceIn(1, 365))
                put("unit", recurrence.unit)
                put(
                    "weekdays",
                    buildJsonArray {
                        recurrence.weekdays.distinct().sorted().forEach { add(JsonPrimitive(it)) }
                    },
                )
                if (recurrence.mode == "after_completion" || dueDate == null) {
                    put("anchor_date", JsonNull)
                } else {
                    put("anchor_date", dueDate.toString())
                }
            },
        )
    }
    put(
        "tag_ids",
        buildJsonArray {
            tagIds.distinct().take(10).forEach { add(JsonPrimitive(it)) }
        },
    )
}

@Suppress("unused")
private fun JsonArray.isEmptyArray(): Boolean = isEmpty()
