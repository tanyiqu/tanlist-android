package com.tanyiqu.tanlist.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanyiqu.tanlist.data.model.TaskDto
import com.tanyiqu.tanlist.domain.DueTone
import com.tanyiqu.tanlist.domain.describeDateTime
import com.tanyiqu.tanlist.domain.describeDue
import com.tanyiqu.tanlist.ui.theme.BorderColor
import com.tanyiqu.tanlist.ui.theme.DangerColor
import com.tanyiqu.tanlist.ui.theme.Primary
import com.tanyiqu.tanlist.ui.theme.PriorityHigh
import com.tanyiqu.tanlist.ui.theme.PriorityLow
import com.tanyiqu.tanlist.ui.theme.PriorityMedium
import com.tanyiqu.tanlist.ui.theme.SurfaceMuted
import com.tanyiqu.tanlist.ui.theme.SurfaceWhite
import com.tanyiqu.tanlist.ui.theme.TextPrimary
import com.tanyiqu.tanlist.ui.theme.TextSecondary
import com.tanyiqu.tanlist.ui.theme.TextTertiary

val LocalSnackbarHostState = staticCompositionLocalOf<SnackbarHostState> {
    error("LocalSnackbarHostState 未提供")
}

fun parseHexColor(hex: String, fallback: Color = Primary): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

fun priorityColor(priority: Int): Color = when (priority) {
    1 -> PriorityLow
    2 -> PriorityMedium
    3 -> PriorityHigh
    else -> TextTertiary
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        enabled = enabled && !loading,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Primary, contentColor = Color.White),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Color.White,
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = TextPrimary,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
    ) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    maxLength: Int? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    textStyle: androidx.compose.ui.text.TextStyle? = null,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            if (maxLength != null) {
                if (input.length <= maxLength) onValueChange(input)
            } else {
                onValueChange(input)
            }
        },
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = TextTertiary) },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        enabled = enabled,
        isError = isError,
        textStyle = textStyle ?: androidx.compose.ui.text.TextStyle(fontSize = 15.sp, color = TextPrimary),
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Primary,
            unfocusedBorderColor = BorderColor,
            focusedContainerColor = SurfaceWhite,
            unfocusedContainerColor = SurfaceWhite,
            cursorColor = Primary,
        ),
    )
}

/** 通用下拉选择框：点击展开 DropdownMenu，展示当前选中的文字。 */
@Composable
fun <T> DropdownField(
    valueText: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "请选择",
    emptyText: String = "暂无选项",
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                .background(if (enabled) SurfaceWhite else SurfaceMuted)
                .clickable(enabled = enabled) { expanded = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = valueText.ifBlank { placeholder },
                modifier = Modifier.weight(1f),
                fontSize = 14.sp,
                color = if (enabled) TextPrimary else TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = TextTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = SurfaceWhite,
        ) {
            if (options.isEmpty()) {
                DropdownMenuItem(
                    text = { Text(emptyText, fontSize = 14.sp, color = TextTertiary) },
                    onClick = { expanded = false },
                )
            }
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label, fontSize = 14.sp, color = TextPrimary) },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    },
                )
            }
        }
    }
}

@Composable
fun FormLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        fontSize = 13.sp,
        color = TextSecondary,
        fontWeight = FontWeight.Medium,
    )
}

@Composable
fun TaskItemRow(
    task: TaskDto,
    showListName: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val due = remember(task.dueAt, task.isAllDay) { describeDue(task.dueAt, task.isAllDay) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(24.dp)
                .clip(CircleShape)
                .border(1.8.dp, if (task.isCompleted) Primary else Color(0xFFCBD4E2), CircleShape)
                .background(if (task.isCompleted) Primary else SurfaceWhite)
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            if (task.isCompleted) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "取消完成",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
            Text(
                text = task.title,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                color = if (task.isCompleted) TextSecondary else TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (task.isCompleted) {
                    Text(
                        text = "完成于 ${describeDateTime(task.completedAt)}",
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                } else {
                    Text(
                        text = due.text,
                        fontSize = 12.sp,
                        color = when (due.tone) {
                            DueTone.Danger -> DangerColor
                            DueTone.Primary -> Primary
                            DueTone.Normal -> TextSecondary
                            DueTone.Muted -> TextTertiary
                        },
                    )
                    if (task.recurrenceRule != null) {
                        Text("  🔁", fontSize = 12.sp, color = TextTertiary)
                    }
                    if (task.dueAt != null && !task.isAllDay && task.reminderMinutesBefore != null) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "有提醒",
                            tint = TextTertiary,
                            modifier = Modifier.padding(start = 5.dp).size(13.dp),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.padding(start = 8.dp).widthIn(max = 120.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (task.priority > 0 && !task.isCompleted) {
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(priorityColor(task.priority)),
                )
            }
            if (showListName) {
                Text(
                    text = if (task.isCompleted) task.list.name else "${task.list.icon} ${task.list.name}",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(PrimarySoftForEmpty),
            contentAlignment = Alignment.Center,
        ) {
            Text("🗒️", fontSize = 30.sp)
        }
        Spacer(Modifier.height(14.dp))
        Text(text, fontSize = 14.sp, color = TextSecondary, textAlign = TextAlign.Center)
    }
}

private val PrimarySoftForEmpty = Color(0xFFEAF1FF)

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("加载失败，请检查网络后重试", fontSize = 15.sp, color = TextSecondary)
        if (message.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(message, fontSize = 13.sp, color = TextTertiary, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(14.dp))
        SecondaryButton(text = "重试", onClick = onRetry)
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().padding(40.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = Primary, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
    }
}

@Composable
fun OfflineBanner(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFFFF4E5))
            .padding(vertical = 6.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text("当前离线，仅显示上次同步的内容", fontSize = 12.sp, color = Color(0xFF9A5B13))
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary) },
        text = { Text(text, fontSize = 14.sp, color = TextSecondary, lineHeight = 21.sp) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText, color = if (danger) DangerColor else Primary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = TextSecondary)
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
    )
}

@Composable
fun SelectChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selectedColor: Color = Primary,
    selectedContentColor: Color = Color.White,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) selectedColor else SurfaceWhite)
            .border(
                1.dp,
                if (selected) selectedColor else BorderColor,
                RoundedCornerShape(999.dp),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                !enabled -> TextTertiary
                selected -> selectedContentColor
                else -> TextPrimary
            },
            maxLines = 1,
        )
    }
}

