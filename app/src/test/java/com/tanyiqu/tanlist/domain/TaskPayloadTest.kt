package com.tanyiqu.tanlist.domain

import com.tanyiqu.tanlist.data.model.RecurrenceRuleDto
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class TaskPayloadTest {

    @Test
    fun allDayTaskUsesShanghaiMidnightAndClearsReminder() {
        val payload = buildTaskPayload(
            title = "  写周报  ",
            notes = "",
            listId = 3L,
            dueDate = LocalDate.of(2027, 1, 2),
            dueTime = LocalTime.of(9, 30),
            isAllDay = true,
            priority = 2,
            reminderMinutes = 15,
            recurrence = null,
            tagIds = listOf(1L, 2L, 1L),
        )
        assertEquals("写周报", payload["title"]!!.jsonPrimitive.content)
        assertEquals(JsonNull, payload["notes"])
        assertEquals("2027-01-01T16:00:00.000Z", payload["due_at"]!!.jsonPrimitive.content)
        assertTrue(payload["is_all_day"]!!.jsonPrimitive.boolean)
        assertEquals(JsonNull, payload["reminder_minutes_before"])
        assertEquals(JsonNull, payload["recurrence_rule"])
        assertEquals(listOf(1L, 2L), payload["tag_ids"]!!.jsonArray.map { it.jsonPrimitive.long })
    }

    @Test
    fun timedTaskKeepsReminderAndClearsNotesWhenBlank() {
        val payload = buildTaskPayload(
            title = "开会",
            notes = "第一行\n第二行",
            listId = 1L,
            dueDate = LocalDate.of(2027, 1, 2),
            dueTime = LocalTime.of(9, 0),
            isAllDay = false,
            priority = 0,
            reminderMinutes = 30,
            recurrence = RecurrenceRuleDto(mode = "scheduled", interval = 2, unit = "week", anchorDate = "2027-01-02"),
            tagIds = emptyList(),
        )
        assertEquals("第一行\n第二行", payload["notes"]!!.jsonPrimitive.content)
        assertEquals("2027-01-02T01:00:00.000Z", payload["due_at"]!!.jsonPrimitive.content)
        assertEquals("30", payload["reminder_minutes_before"]!!.jsonPrimitive.content)
        val rule = payload["recurrence_rule"]!!.jsonObject
        assertEquals("scheduled", rule["mode"]!!.jsonPrimitive.content)
        assertEquals("2027-01-02", rule["anchor_date"]!!.jsonPrimitive.content)
        assertEquals("2", rule["interval"]!!.jsonPrimitive.content)
    }

    @Test
    fun unscheduledTaskClearsDueAllDayAndReminder() {
        val payload = buildTaskPayload(
            title = "买牛奶",
            notes = null,
            listId = 2L,
            dueDate = null,
            dueTime = null,
            isAllDay = false,
            priority = 1,
            reminderMinutes = 15,
            recurrence = RecurrenceRuleDto(mode = "after_completion", interval = 3, unit = "day"),
            tagIds = emptyList(),
        )
        assertEquals(JsonNull, payload["due_at"])
        assertEquals("false", payload["is_all_day"]!!.jsonPrimitive.content)
        assertEquals(JsonNull, payload["reminder_minutes_before"])
        val rule = payload["recurrence_rule"]!!.jsonObject
        assertEquals(JsonNull, rule["anchor_date"])
        assertEquals("after_completion", rule["mode"]!!.jsonPrimitive.content)
        assertEquals("3", rule["interval"]!!.jsonPrimitive.content)
    }

    @Test
    fun tagIdsAreLimitedToTenDistinct() {
        val payload = buildTaskPayload(
            title = "多标签",
            notes = null,
            listId = 1L,
            dueDate = null,
            dueTime = null,
            isAllDay = false,
            priority = 0,
            reminderMinutes = null,
            recurrence = null,
            tagIds = (1L..12L).toList(),
        )
        val ids = payload["tag_ids"]!!.jsonArray.map { it.jsonPrimitive.long }
        assertEquals(10, ids.size)
        assertEquals((1L..10L).toList(), ids)
    }

    @Test
    fun fixedDayRecurrenceSerializesSortedWeekdays() {
        val payload = buildTaskPayload(
            title = "健身",
            notes = null,
            listId = 1L,
            dueDate = LocalDate.of(2027, 1, 2),
            dueTime = null,
            isAllDay = true,
            priority = 0,
            reminderMinutes = null,
            recurrence = RecurrenceRuleDto(
                mode = "fixed_day",
                interval = 1,
                unit = "week",
                weekdays = listOf(5, 1, 3),
                anchorDate = "2027-01-02",
            ),
            tagIds = emptyList(),
        )
        val rule: JsonObject = payload["recurrence_rule"]!!.jsonObject
        assertEquals("fixed_day", rule["mode"]!!.jsonPrimitive.content)
        assertEquals("week", rule["unit"]!!.jsonPrimitive.content)
        assertEquals(
            listOf("1", "3", "5"),
            rule["weekdays"]!!.jsonArray.map { it.jsonPrimitive.content },
        )
        assertEquals("2027-01-02", rule["anchor_date"]!!.jsonPrimitive.content)
    }
}
