package com.tanyiqu.tanlist.domain

import com.tanyiqu.tanlist.data.model.RecurrenceRuleDto
import com.tanyiqu.tanlist.data.model.TaskDto
import com.tanyiqu.tanlist.data.model.TaskListBriefDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

class TimeUtilsTest {

    private fun task(
        id: Long,
        dueAt: String?,
        isAllDay: Boolean = false,
        priority: Int = 0,
        reminder: Int? = null,
    ) = TaskDto(
        id = id,
        title = "任务$id",
        list = TaskListBriefDto(id = 1, name = "收集箱", color = "#4C7DF0", icon = "📥", isInbox = true),
        dueAt = dueAt,
        isAllDay = isAllDay,
        priority = priority,
        reminderMinutesBefore = reminder,
    )

    @Test
    fun localMidnightConvertsToPreviousDayUtc() {
        val iso = localMidnightToIso(LocalDate.of(2027, 1, 2))
        assertEquals("2027-01-01T16:00:00.000Z", iso)
        assertEquals("Asia/Shanghai", SHANGHAI.id)
    }

    @Test
    fun localDateTimeConvertsWithEightHourOffset() {
        val iso = localDateTimeToIso(LocalDate.of(2027, 1, 2), LocalTime.of(9, 0))
        assertEquals("2027-01-02T01:00:00.000Z", iso)
    }

    @Test
    fun describeDueHandlesUnscheduledTodayTomorrowAndOverdue() {
        val now = ZonedDateTime.parse("2027-01-02T10:00:00+08:00[Asia/Shanghai]")
        assertEquals(DueTone.Muted, describeDue(null, false, now).tone)
        assertEquals("未安排", describeDue(null, false, now).text)

        val todayIso = localDateTimeToIso(LocalDate.of(2027, 1, 2), LocalTime.of(9, 0))
        val today = describeDue(todayIso, false, now)
        assertEquals("今天 09:00", today.text)
        assertEquals(DueTone.Primary, today.tone)

        val tomorrowIso = localMidnightToIso(LocalDate.of(2027, 1, 3))
        val tomorrow = describeDue(tomorrowIso, true, now)
        assertEquals("明天", tomorrow.text)

        val overdueIso = localMidnightToIso(LocalDate.of(2027, 1, 1))
        val overdue = describeDue(overdueIso, true, now)
        assertTrue(overdue.text.contains("已过期"))
        assertEquals(DueTone.Danger, overdue.tone)
    }

    @Test
    fun describeDueAddsYearWhenDifferentYear() {
        val now = ZonedDateTime.parse("2027-12-30T10:00:00+08:00[Asia/Shanghai]")
        val iso = localMidnightToIso(LocalDate.of(2028, 1, 3))
        val result = describeDue(iso, true, now)
        assertTrue(result.text.startsWith("2028年1月3日"))
    }

    @Test
    fun groupTasksByDueOrdersOverdueTodayTomorrowFutureUnscheduled() {
        val now = ZonedDateTime.parse("2027-01-02T10:00:00+08:00[Asia/Shanghai]")
        val tasks = listOf(
            task(1, null),
            task(2, localMidnightToIso(LocalDate.of(2027, 1, 5))),
            task(3, localMidnightToIso(LocalDate.of(2027, 1, 3))),
            task(4, localMidnightToIso(LocalDate.of(2027, 1, 2))),
            task(5, localMidnightToIso(LocalDate.of(2027, 1, 1))),
        )
        val groups = groupTasksByDue(tasks, now)
        assertEquals(listOf("overdue", "today", "tomorrow", "2027-01-05", "unscheduled"), groups.map { it.key })
        assertEquals("今天以前", groups[0].title)
        assertEquals("今天", groups[1].title)
        assertEquals("明天", groups[2].title)
        assertEquals(listOf(5L), groups[0].tasks.map { it.id })
        assertEquals(listOf(1L), groups[4].tasks.map { it.id })
    }

    @Test
    fun groupTitleCrossYearIncludesYear() {
        val today = LocalDate.of(2027, 12, 30)
        assertEquals("2028年01月05日", groupTitleForDate(LocalDate.of(2028, 1, 5), today))
        assertEquals("01月20日", groupTitleForDate(LocalDate.of(2027, 1, 20), LocalDate.of(2027, 1, 10)))
        assertEquals("今天", groupTitleForDate(today, today))
    }

    @Test
    fun reminderAtMillisOnlyForPendingTimedTasksWithReminder() {
        val due = localDateTimeToIso(LocalDate.of(2027, 1, 2), LocalTime.of(9, 0))
        val dueMillis = isoToMillis(due)!!
        assertNotNull(reminderAtMillis(task(1, due, reminder = 30)))
        assertEquals(dueMillis - 30 * 60_000L, reminderAtMillis(task(1, due, reminder = 30)))
        assertEquals(null, reminderAtMillis(task(2, due, isAllDay = true, reminder = 30)))
        assertEquals(null, reminderAtMillis(task(3, due, reminder = null)))
        assertEquals(null, reminderAtMillis(task(4, null, reminder = 30)))
        assertEquals(null, reminderAtMillis(task(5, due, reminder = 0).copy(status = "completed")))
    }

    @Test
    fun recurrenceSummaryFormatsModes() {
        assertEquals("不重复", recurrenceSummary(null))
        assertEquals("每 2 天", recurrenceSummary(RecurrenceRuleDto(mode = "scheduled", interval = 2, unit = "day")))
        assertEquals(
            "每 1 周（完成后）",
            recurrenceSummary(RecurrenceRuleDto(mode = "after_completion", interval = 1, unit = "week")),
        )
        assertEquals(
            "每 1 周 · 周一、周三",
            recurrenceSummary(
                RecurrenceRuleDto(mode = "fixed_day", interval = 1, unit = "week", weekdays = listOf(3, 1)),
            ),
        )
    }

    @Test
    fun avatarColorIsStableForSameUser() {
        assertEquals(avatarColorFor(1), avatarColorFor(1))
        assertTrue(avatarColorFor(11) in com.tanyiqu.tanlist.data.model.PresetColors)
    }
}
