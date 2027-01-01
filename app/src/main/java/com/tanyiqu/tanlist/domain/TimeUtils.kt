package com.tanyiqu.tanlist.domain

import com.tanyiqu.tanlist.data.model.PresetColors
import com.tanyiqu.tanlist.data.model.RecurrenceRuleDto
import com.tanyiqu.tanlist.data.model.TaskDto
import com.tanyiqu.tanlist.data.model.WeekdayLabels
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

val SHANGHAI: ZoneId = ZoneId.of("Asia/Shanghai")

private val ISO_MILLIS: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).withZone(ZoneOffset.UTC)

private val WEEKDAY_CHARS = "一二三四五六日"

fun nowShanghai(): ZonedDateTime = ZonedDateTime.now(SHANGHAI)

fun todayShanghai(): LocalDate = LocalDate.now(SHANGHAI)

fun parseInstantOrNull(iso: String?): Instant? {
    if (iso.isNullOrBlank()) return null
    return runCatching { Instant.parse(iso) }.getOrNull()
}

fun toShanghai(iso: String?): ZonedDateTime? = parseInstantOrNull(iso)?.atZone(SHANGHAI)

fun isoToMillis(iso: String?): Long? = parseInstantOrNull(iso)?.toEpochMilli()

fun millisToIso(millis: Long): String = ISO_MILLIS.format(Instant.ofEpochMilli(millis))

fun localMidnightToIso(date: LocalDate): String =
    millisToIso(date.atStartOfDay(SHANGHAI).toInstant().toEpochMilli())

fun localDateTimeToIso(date: LocalDate, time: LocalTime): String =
    millisToIso(ZonedDateTime.of(date, time, SHANGHAI).toInstant().toEpochMilli())

fun defaultNextHourTime(now: ZonedDateTime = nowShanghai()): LocalTime =
    now.plusHours(1).truncatedTo(ChronoUnit.HOURS).toLocalTime()

fun formatDateLabel(date: LocalDate): String =
    String.format(Locale.CHINA, "%d年%d月%d日", date.year, date.monthValue, date.dayOfMonth)

fun weekdayLabel(dayOfWeek: java.time.DayOfWeek): String = "周" + WEEKDAY_CHARS[dayOfWeek.value - 1]

enum class DueTone { Danger, Primary, Normal, Muted }

data class DueDescription(val text: String, val tone: DueTone)

fun describeDue(
    dueIso: String?,
    isAllDay: Boolean,
    now: ZonedDateTime = nowShanghai(),
): DueDescription {
    val local = toShanghai(dueIso) ?: return DueDescription("未安排", DueTone.Muted)
    val today = now.toLocalDate()
    val diff = ChronoUnit.DAYS.between(today, local.toLocalDate())
    val timePart = if (isAllDay) "" else " " + local.format(DateTimeFormatter.ofPattern("HH:mm"))
    val yearPrefix = if (local.year == now.year) {
        "${local.monthValue}月${local.dayOfMonth}日"
    } else {
        "${local.year}年${local.monthValue}月${local.dayOfMonth}日"
    }
    return when {
        diff < 0 -> DueDescription("$yearPrefix$timePart · 已过期", DueTone.Danger)
        diff == 0L -> DueDescription("今天$timePart", DueTone.Primary)
        diff == 1L -> DueDescription("明天$timePart", DueTone.Normal)
        diff > 1L -> DueDescription(
            "$yearPrefix ${weekdayLabel(local.dayOfWeek)}$timePart",
            DueTone.Normal,
        )
        else -> DueDescription("未安排", DueTone.Muted)
    }
}

fun describeDateTime(iso: String?, fallback: String = ""): String {
    val local = toShanghai(iso) ?: return fallback
    val now = nowShanghai()
    val pattern = if (local.year == now.year) "M月d日 HH:mm" else "yyyy年M月d日 HH:mm"
    return local.format(DateTimeFormatter.ofPattern(pattern, Locale.CHINA))
}

fun groupTitleForDate(date: LocalDate, today: LocalDate = todayShanghai()): String {
    val diff = ChronoUnit.DAYS.between(today, date)
    return when {
        diff < 0 -> "今天以前"
        diff == 0L -> "今天"
        diff == 1L -> "明天"
        date.year == today.year -> String.format(Locale.CHINA, "%02d月%02d日", date.monthValue, date.dayOfMonth)
        else -> String.format(Locale.CHINA, "%d年%02d月%02d日", date.year, date.monthValue, date.dayOfMonth)
    }
}

data class TaskGroup(
    val key: String,
    val title: String,
    val tasks: List<TaskDto>,
)

fun groupTasksByDue(
    tasks: List<TaskDto>,
    now: ZonedDateTime = nowShanghai(),
): List<TaskGroup> {
    val today = now.toLocalDate()
    val groups = LinkedHashMap<String, MutableList<TaskDto>>()
    val titles = HashMap<String, String>()
    for (task in tasks) {
        val local = toShanghai(task.dueAt)
        val key: String
        val title: String
        if (local == null) {
            key = "unscheduled"
            title = "未安排"
        } else {
            val date = local.toLocalDate()
            val diff = ChronoUnit.DAYS.between(today, date)
            when {
                diff < 0 -> {
                    key = "overdue"
                    title = "今天以前"
                }
                diff == 0L -> {
                    key = "today"
                    title = "今天"
                }
                diff == 1L -> {
                    key = "tomorrow"
                    title = "明天"
                }
                else -> {
                    key = date.toString()
                    title = groupTitleForDate(date, today)
                }
            }
        }
        groups.getOrPut(key) { ArrayList() }.add(task)
        titles[key] = title
    }
    val order = { key: String ->
        when (key) {
            "overdue" -> 0
            "today" -> 1
            "tomorrow" -> 2
            "unscheduled" -> 4
            else -> 3
        }
    }
    return groups.entries
        .sortedWith(compareBy<MutableMap.MutableEntry<String, MutableList<TaskDto>>> { order(it.key) }.thenBy { if (order(it.key) == 3) it.key else "" })
        .map { TaskGroup(it.key, titles[it.key] ?: it.key, it.value) }
}

fun recurrenceSummary(rule: RecurrenceRuleDto?): String {
    if (rule == null) return "不重复"
    val unitLabel = mapOf("day" to "天", "week" to "周", "month" to "月", "year" to "年")[rule.unit] ?: rule.unit
    val base = "每 ${rule.interval} $unitLabel"
    return when (rule.mode) {
        "after_completion" -> "$base（完成后）"
        "fixed_day" -> {
            val names = rule.weekdays.sorted().mapNotNull { WeekdayLabels[it] }.joinToString("、")
            if (names.isEmpty()) "$base · 未选择星期" else "$base · $names"
        }
        else -> base
    }
}

fun nextOccurrenceText(task: TaskDto): String {
    val local = toShanghai(task.dueAt) ?: return "未安排"
    val now = nowShanghai()
    val dateText = if (local.year == now.year) {
        "${local.monthValue}月${local.dayOfMonth}日"
    } else {
        "${local.year}年${local.monthValue}月${local.dayOfMonth}日"
    }
    return if (task.isAllDay) "$dateText 全天" else "$dateText ${local.format(DateTimeFormatter.ofPattern("HH:mm"))}"
}

fun pendingDateSet(tasks: List<TaskDto>): Set<LocalDate> =
    tasks.asSequence()
        .filter { it.isPending && it.dueAt != null }
        .mapNotNull { toShanghai(it.dueAt)?.toLocalDate() }
        .toSet()

fun reminderAtMillis(task: TaskDto): Long? {
    if (!task.isPending) return null
    if (task.isAllDay) return null
    val minutes = task.reminderMinutesBefore ?: return null
    val dueMillis = isoToMillis(task.dueAt) ?: return null
    return dueMillis - minutes * 60_000L
}

fun monthRange(month: YearMonth): Pair<String, String> =
    month.atDay(1).toString() to month.atEndOfMonth().toString()

fun avatarColorFor(userId: Long): String =
    PresetColors[(abs(userId) % PresetColors.size).toInt()]
