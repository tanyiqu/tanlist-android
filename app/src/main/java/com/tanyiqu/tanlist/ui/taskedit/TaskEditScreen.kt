package com.tanyiqu.tanlist.ui.taskedit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tanyiqu.tanlist.data.model.Priorities
import com.tanyiqu.tanlist.data.model.RecurrenceRuleDto
import com.tanyiqu.tanlist.data.model.ReminderOptions
import com.tanyiqu.tanlist.data.model.WeekdayLabels
import com.tanyiqu.tanlist.domain.defaultNextHourTime
import com.tanyiqu.tanlist.domain.formatDateLabel
import com.tanyiqu.tanlist.domain.recurrenceSummary
import com.tanyiqu.tanlist.domain.todayShanghai
import com.tanyiqu.tanlist.ui.components.AppTextField
import com.tanyiqu.tanlist.ui.components.DropdownField
import com.tanyiqu.tanlist.ui.components.FormLabel
import com.tanyiqu.tanlist.ui.components.LoadingState
import com.tanyiqu.tanlist.ui.components.PrimaryButton
import com.tanyiqu.tanlist.ui.components.SelectChip
import com.tanyiqu.tanlist.ui.components.parseHexColor
import com.tanyiqu.tanlist.ui.theme.Background
import com.tanyiqu.tanlist.ui.theme.BorderColor
import com.tanyiqu.tanlist.ui.theme.DangerColor
import com.tanyiqu.tanlist.ui.theme.Primary
import com.tanyiqu.tanlist.ui.theme.PrimarySoft
import com.tanyiqu.tanlist.ui.theme.SurfaceMuted
import com.tanyiqu.tanlist.ui.theme.SurfaceWhite
import com.tanyiqu.tanlist.ui.theme.TextPrimary
import com.tanyiqu.tanlist.ui.theme.TextSecondary
import com.tanyiqu.tanlist.ui.theme.TextTertiary
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditScreen(
    taskId: Long?,
    prefillDate: String?,
    prefillListId: Long?,
    onBack: () -> Unit,
    viewModel: TaskEditViewModel = hiltViewModel(),
) {
    val lists by viewModel.lists.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }
    var showDiscard by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showRecurrence by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.notice) {
        viewModel.notice?.let { message ->
            viewModel.clearNotice()
            showMessage(message)
        }
    }
    LaunchedEffect(viewModel.savingError) {
        viewModel.savingError?.let { message ->
            viewModel.clearSavingError()
            showMessage(message)
        }
    }

    BackHandler(enabled = true) {
        if (viewModel.isDirty()) showDiscard = true else onBack()
    }

    Scaffold(
        containerColor = Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { if (viewModel.isDirty()) showDiscard = true else onBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = TextPrimary)
                }
                Text(
                    text = if (viewModel.isEditing) "编辑任务" else "新建任务",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (viewModel.isEditing) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !viewModel.saving && !viewModel.deleting,
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "删除任务", tint = DangerColor)
                    }
                }
                TextButton(
                    onClick = {
                        viewModel.save { onBack() }
                    },
                    enabled = !viewModel.loading && !viewModel.saving && viewModel.loadError == null,
                ) {
                    Text(
                        text = if (viewModel.saving) "保存中…" else "保存",
                        color = if (viewModel.loading) TextTertiary else Primary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding(),
        ) {
            when {
                viewModel.loading -> LoadingState()
                viewModel.loadError != null -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = viewModel.loadError ?: "加载失败",
                        fontSize = 14.sp,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onBack) { Text("返回", color = Primary) }
                }
                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    TaskFormContent(
                        viewModel = viewModel,
                        lists = lists,
                        tags = tags,
                        onPickDate = { showDatePicker = true },
                        onPickTime = { showTimePicker = true },
                        onPickRecurrence = { showRecurrence = true },
                    )
                    Spacer(Modifier.height(28.dp))
                }
            }
        }
    }

    if (showDiscard) {
        AlertDialog(
            onDismissRequest = { showDiscard = false },
            containerColor = SurfaceWhite,
            title = { Text("放弃修改？", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary) },
            text = { Text("当前修改尚未保存，退出后将丢失。", fontSize = 14.sp, color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscard = false
                    onBack()
                }) {
                    Text("放弃", color = DangerColor, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscard = false }) {
                    Text("继续编辑", color = TextSecondary)
                }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = SurfaceWhite,
            title = { Text("删除任务", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary) },
            text = {
                Text(
                    "删除后不会出现在任何列表中，且无法恢复",
                    fontSize = 14.sp,
                    color = TextSecondary,
                    lineHeight = 21.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.delete(
                        onDone = {
                            showMessage("任务已删除")
                            onBack()
                        },
                        onError = { message -> showMessage(message) },
                    )
                }) {
                    Text("删除", color = DangerColor, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消", color = TextSecondary)
                }
            },
        )
    }

    if (showDatePicker) {
        val initialMillis = (viewModel.dueDate ?: todayShanghai())
            .atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val selected = state.selectedDateMillis
                    if (selected != null) {
                        val date = Instant.ofEpochMilli(selected).atZone(ZoneOffset.UTC).toLocalDate()
                        viewModel.updateDueDate(date)
                    }
                    showDatePicker = false
                }) {
                    Text("确定", color = Primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("取消", color = TextSecondary)
                }
            },
        ) {
            DatePicker(state = state)
        }
    }

    if (showTimePicker) {
        val initial = viewModel.dueTime ?: defaultNextHourTime()
        val state = rememberTimePickerState(
            initialHour = initial.hour,
            initialMinute = initial.minute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = SurfaceWhite,
            title = { Text("选择时间", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateDueTime(LocalTime.of(state.hour, state.minute))
                    showTimePicker = false
                }) {
                    Text("确定", color = Primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("取消", color = TextSecondary)
                }
            },
        )
    }

    if (showRecurrence) {
        RecurrenceDialog(
            dueDate = viewModel.dueDate,
            existing = viewModel.recurrence,
            onDismiss = { showRecurrence = false },
            onConfirm = { rule ->
                viewModel.updateRecurrence(rule)
                showRecurrence = false
            },
        )
    }
}

@Composable
private fun TaskFormContent(
    viewModel: TaskEditViewModel,
    lists: List<com.tanyiqu.tanlist.data.model.TaskListDto>,
    tags: List<com.tanyiqu.tanlist.data.model.TagDto>,
    onPickDate: () -> Unit,
    onPickTime: () -> Unit,
    onPickRecurrence: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .padding(top = 6.dp),
    ) {
        AppTextField(
            value = viewModel.title,
            onValueChange = { viewModel.updateTitle(it) },
            placeholder = "准备做什么？",
            maxLength = 200,
            minLines = 1,
            maxLines = 3,
            isError = viewModel.titleError != null,
            enabled = !viewModel.saving,
            textStyle = androidx.compose.ui.text.TextStyle(
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            ),
        )
        viewModel.titleError?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, fontSize = 12.sp, color = DangerColor)
        }
        Spacer(Modifier.height(10.dp))
        AppTextField(
            value = viewModel.notes,
            onValueChange = { viewModel.updateNotes(it) },
            placeholder = "添加备注（纯文本，可换行）",
            maxLength = 10000,
            minLines = 2,
            maxLines = 8,
            enabled = !viewModel.saving,
        )

        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .padding(vertical = 2.dp),
        ) {
            // 所属清单
            FormLabel("所属清单")
            Spacer(Modifier.height(6.dp))
            val listOptions = lists.map { it.id to "${it.icon} ${it.name}" }
            val currentListText = lists.firstOrNull { it.id == viewModel.listId }
                ?.let { "${it.icon} ${it.name}" } ?: "请选择清单"
            DropdownField(
                valueText = currentListText,
                options = listOptions,
                onSelect = { viewModel.updateListId(it) },
                enabled = !viewModel.saving,
                placeholder = "请选择清单",
            )

            Spacer(Modifier.height(14.dp))
            FormLabel("截止日期")
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !viewModel.saving, onClick = onPickDate)
                        .padding(vertical = 4.dp),
                ) {
                    val dateText = viewModel.dueDate?.let { formatDateLabel(it) } ?: "未安排"
                    Text(
                        text = dateText,
                        fontSize = 15.sp,
                        color = if (viewModel.dueDate == null) TextTertiary else TextPrimary,
                    )
                }
                if (viewModel.dueDate != null) {
                    Text(
                        text = "清除",
                        fontSize = 13.sp,
                        color = Primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !viewModel.saving) { viewModel.updateDueDate(null) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }

            if (viewModel.dueDate != null) {
                Spacer(Modifier.height(10.dp))
                SelectChip(
                    text = "全天",
                    selected = viewModel.isAllDay,
                    onClick = { viewModel.updateAllDay(!viewModel.isAllDay) },
                    enabled = !viewModel.saving,
                )
                if (!viewModel.isAllDay) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FormLabel("时间")
                        Spacer(Modifier.size(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !viewModel.saving, onClick = onPickTime)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = (viewModel.dueTime ?: defaultNextHourTime()).let { time ->
                                    "%02d:%02d".format(time.hour, time.minute)
                                },
                                fontSize = 15.sp,
                                color = Primary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            FormLabel("提醒")
            Spacer(Modifier.height(6.dp))
            val reminderEnabled = viewModel.dueDate != null && !viewModel.isAllDay
            val reminderOptions = ReminderOptions.values.map { it to ReminderOptions.label(it) }
            val reminderText = if (viewModel.reminderMinutes == null) {
                "不提醒"
            } else {
                ReminderOptions.label(viewModel.reminderMinutes)
            }
            DropdownField(
                valueText = reminderText,
                options = reminderOptions,
                onSelect = { viewModel.updateReminder(it) },
                enabled = reminderEnabled && !viewModel.saving,
            )
            if (!reminderEnabled) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (viewModel.isAllDay) "全天任务不支持提醒，设置具体时间后才能提醒" else "设置具体时间后才能提醒",
                    fontSize = 12.sp,
                    color = TextTertiary,
                )
            }

            Spacer(Modifier.height(14.dp))
            FormLabel("重复")
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !viewModel.saving && !viewModel.isCompleted, onClick = onPickRecurrence)
                    .padding(vertical = 6.dp),
            ) {
                Text(
                    text = recurrenceSummary(viewModel.recurrence),
                    fontSize = 15.sp,
                    color = if (viewModel.isCompleted) TextTertiary else TextPrimary,
                )
            }
            if (viewModel.isCompleted) {
                Text("已完成的非重复任务不支持设置重复", fontSize = 12.sp, color = TextTertiary)
            }

            Spacer(Modifier.height(14.dp))
            FormLabel("优先级")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Priorities.labels.forEachIndexed { index, label ->
                    SelectChip(
                        text = label,
                        selected = viewModel.priority == index,
                        onClick = { viewModel.updatePriority(index) },
                        enabled = !viewModel.saving,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            FormLabel("标签")
            Spacer(Modifier.height(8.dp))
            if (tags.isEmpty()) {
                Text("还没有标签，可在「我的 - 标签管理」中创建", fontSize = 12.sp, color = TextTertiary)
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tags.forEach { tag ->
                        val selected = tag.id in viewModel.tagIds
                        SelectChip(
                            text = tag.name,
                            selected = selected,
                            onClick = { viewModel.toggleTag(tag.id) },
                            enabled = !viewModel.saving,
                            selectedColor = parseHexColor(tag.color),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "已选 ${viewModel.tagIds.size}/10 个标签",
                    fontSize = 12.sp,
                    color = TextTertiary,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        PrimaryButton(
            text = if (viewModel.saving) "保存中…" else "保存",
            onClick = { viewModel.save { } },
            enabled = !viewModel.saving,
            loading = viewModel.saving,
        )
    }
}

@Composable
private fun RecurrenceDialog(
    dueDate: LocalDate?,
    existing: RecurrenceRuleDto?,
    onDismiss: () -> Unit,
    onConfirm: (RecurrenceRuleDto?) -> Unit,
) {
    var mode by remember { mutableStateOf(existing?.mode ?: "none") }
    var interval by remember { mutableStateOf(existing?.interval ?: 1) }
    var unit by remember { mutableStateOf(existing?.unit ?: "day") }
    var weekdays by remember { mutableStateOf((existing?.weekdays ?: emptyList()).toSet()) }
    var error by remember { mutableStateOf<String?>(null) }

    val dueMissing = dueDate == null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = { Text("重复规则", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectChip("不重复", mode == "none", { mode = "none"; error = null })
                    SelectChip("按时间", mode == "scheduled", {
                        if (!dueMissing) { mode = "scheduled"; error = null }
                    }, enabled = !dueMissing)
                    SelectChip("完成后", mode == "after_completion", { mode = "after_completion"; error = null })
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectChip("固定日", mode == "fixed_day", {
                        if (!dueMissing) {
                            mode = "fixed_day"
                            unit = "week"
                            error = null
                        }
                    }, enabled = !dueMissing)
                }
                if (dueMissing) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "请先设置日期，才能使用「按时间」或「固定日」。",
                        fontSize = 12.sp,
                        color = TextTertiary,
                        lineHeight = 17.sp,
                    )
                }

                if (mode != "none") {
                    Spacer(Modifier.height(12.dp))
                    FormLabel("频率")
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("每", fontSize = 14.sp, color = TextPrimary)
                        Spacer(Modifier.size(6.dp))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { interval = (interval - 1).coerceAtLeast(1) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("−", fontSize = 18.sp, color = Primary)
                        }
                        Text(
                            text = interval.toString(),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { interval = (interval + 1).coerceAtMost(365) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("＋", fontSize = 16.sp, color = Primary)
                        }
                        Spacer(Modifier.size(8.dp))
                        val units = listOf("day", "week", "month", "year")
                        val unitLabel = com.tanyiqu.tanlist.data.model.RecurrenceUnits.labels[unit] ?: "天"
                        DropdownField(
                            valueText = unitLabel,
                            options = units.map { it to (com.tanyiqu.tanlist.data.model.RecurrenceUnits.labels[it] ?: it) },
                            onSelect = { unit = it },
                            enabled = mode != "fixed_day",
                            modifier = Modifier.size(width = 96.dp, height = 44.dp),
                        )
                    }
                }

                if (mode == "fixed_day") {
                    Spacer(Modifier.height(10.dp))
                    FormLabel("星期（可多选）")
                    Spacer(Modifier.height(6.dp))
                    (1..7).chunked(4).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { day ->
                                SelectChip(
                                    text = WeekdayLabels[day] ?: day.toString(),
                                    selected = day in weekdays,
                                    onClick = {
                                        weekdays = if (day in weekdays) weekdays - day else weekdays + day
                                        error = null
                                    },
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }

                Spacer(Modifier.height(8.dp))
                val previewRule = when (mode) {
                    "scheduled" -> RecurrenceRuleDto(mode = "scheduled", interval = interval, unit = unit, anchorDate = dueDate?.toString())
                    "after_completion" -> RecurrenceRuleDto(mode = "after_completion", interval = interval, unit = unit, anchorDate = null)
                    "fixed_day" -> RecurrenceRuleDto(mode = "fixed_day", interval = interval, unit = "week", weekdays = weekdays.sorted(), anchorDate = dueDate?.toString())
                    else -> null
                }
                Text(
                    text = if (previewRule == null) "不重复" else "预览：${recurrenceSummary(previewRule)}",
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
                error?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, fontSize = 12.sp, color = DangerColor)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (mode == "fixed_day" && weekdays.isEmpty()) {
                    error = "请至少选择一个星期"
                    return@TextButton
                }
                val rule: RecurrenceRuleDto? = when (mode) {
                    "scheduled" -> RecurrenceRuleDto(mode = "scheduled", interval = interval.coerceIn(1, 365), unit = unit, anchorDate = dueDate?.toString())
                    "after_completion" -> RecurrenceRuleDto(mode = "after_completion", interval = interval.coerceIn(1, 365), unit = unit, anchorDate = null)
                    "fixed_day" -> RecurrenceRuleDto(
                        mode = "fixed_day",
                        interval = interval.coerceIn(1, 365),
                        unit = "week",
                        weekdays = weekdays.sorted(),
                        anchorDate = dueDate?.toString(),
                    )
                    else -> null
                }
                onConfirm(rule)
            }) {
                Text("确定", color = Primary, fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = TextSecondary)
            }
        },
    )
}
