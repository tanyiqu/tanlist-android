package com.tanyiqu.tanlist.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tanyiqu.tanlist.domain.formatDateLabel
import com.tanyiqu.tanlist.domain.todayShanghai
import com.tanyiqu.tanlist.ui.components.OfflineBanner
import com.tanyiqu.tanlist.ui.components.TaskItemRow
import com.tanyiqu.tanlist.ui.theme.BorderColor
import com.tanyiqu.tanlist.ui.theme.Primary
import com.tanyiqu.tanlist.ui.theme.PrimarySoft
import com.tanyiqu.tanlist.ui.theme.SurfaceWhite
import com.tanyiqu.tanlist.ui.theme.TextPrimary
import com.tanyiqu.tanlist.ui.theme.TextSecondary
import com.tanyiqu.tanlist.ui.theme.TextTertiary
import java.time.LocalDate
import java.time.YearMonth

private val weekHeaders = listOf("一", "二", "三", "四", "五", "六", "日")

@Composable
fun CalendarScreen(
    selectedDate: String,
    onSelectDate: (String) -> Unit,
    onOpenTask: (Long) -> Unit,
    showMessage: (String) -> Unit,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val today = remember { todayShanghai() }
    val selected = remember(selectedDate, today) {
        runCatching { LocalDate.parse(selectedDate) }.getOrNull() ?: today
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.loadMonth()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
    ) {
        Text(
            text = "日历",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 4.dp),
        )
        if (viewModel.offline) {
            OfflineBanner(modifier = Modifier.padding(top = 4.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${viewModel.month.year}年${viewModel.month.monthValue}月",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.padding(start = 4.dp),
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { viewModel.goToMonth(YearMonth.from(today)) }) {
                Text("回到今天", fontSize = 13.sp, color = Primary)
            }
            IconButton(onClick = { viewModel.previousMonth() }) {
                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "上个月", tint = TextSecondary)
            }
            IconButton(onClick = { viewModel.nextMonth() }) {
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "下个月", tint = TextSecondary)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                .background(SurfaceWhite)
                .padding(horizontal = 6.dp, vertical = 8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                weekHeaders.forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        color = TextTertiary,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            val monthCells = remember(viewModel.month) { buildMonthCells(viewModel.month) }
            monthCells.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        if (date == null) {
                            Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val hasTasks = viewModel.tasksOn(date).isNotEmpty()
                            val isSelected = date == selected
                            val isToday = date == today
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> Primary
                                            else -> Color.Transparent
                                        },
                                    )
                                    .then(
                                        if (isToday && !isSelected) {
                                            Modifier.border(1.dp, Primary, CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable { onSelectDate(date.toString()) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = date.dayOfMonth.toString(),
                                        fontSize = 14.sp,
                                        fontWeight = if (isToday || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = when {
                                            isSelected -> Color.White
                                            isToday -> Primary
                                            else -> TextPrimary
                                        },
                                    )
                                    if (hasTasks) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else Primary),
                                        )
                                    } else {
                                        Spacer(Modifier.height(6.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val dayTasks = viewModel.tasksOn(selected)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, top = 14.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatDateLabel(selected),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = "${dayTasks.size} 项任务",
                fontSize = 12.sp,
                color = TextSecondary,
            )
            if (viewModel.loading) {
                Spacer(Modifier.size(8.dp))
                CircularProgressIndicator(
                    color = Primary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        if (viewModel.error != null && viewModel.tasks.isEmpty()) {
            Row(
                modifier = Modifier.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = viewModel.error ?: "",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { viewModel.loadMonth() }) {
                    Text("重试", color = Primary)
                }
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 88.dp),
        ) {
            if (dayTasks.isEmpty()) {
                Text(
                    text = "这一天没有安排任务",
                    fontSize = 13.sp,
                    color = TextTertiary,
                    modifier = Modifier.padding(start = 6.dp, top = 16.dp),
                )
            } else {
                dayTasks.forEach { task ->
                    TaskItemRow(
                        task = task,
                        showListName = true,
                        onClick = { onOpenTask(task.id) },
                        onToggle = { viewModel.toggleTask(task, showMessage) },
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }
            }
        }
    }
}

private fun buildMonthCells(month: YearMonth): List<LocalDate?> {
    val first = month.atDay(1)
    val offset = first.dayOfWeek.value - 1
    val length = month.lengthOfMonth()
    val cells = ArrayList<LocalDate?>()
    repeat(offset) { cells.add(null) }
    for (day in 1..length) cells.add(month.atDay(day))
    while (cells.size % 7 != 0) cells.add(null)
    return cells
}
