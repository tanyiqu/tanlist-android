package com.tanyiqu.tanlist.ui.lists

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tanyiqu.tanlist.data.model.PresetColors
import com.tanyiqu.tanlist.data.model.PresetIcons
import com.tanyiqu.tanlist.data.model.TaskListDto
import com.tanyiqu.tanlist.domain.validateListName
import com.tanyiqu.tanlist.ui.components.AppTextField
import com.tanyiqu.tanlist.ui.components.EmptyState
import com.tanyiqu.tanlist.ui.components.ErrorState
import com.tanyiqu.tanlist.ui.components.FormLabel
import com.tanyiqu.tanlist.ui.components.LoadingState
import com.tanyiqu.tanlist.ui.components.parseHexColor
import com.tanyiqu.tanlist.ui.theme.DangerColor
import com.tanyiqu.tanlist.ui.theme.Primary
import com.tanyiqu.tanlist.ui.theme.SurfaceWhite
import com.tanyiqu.tanlist.ui.theme.TextPrimary
import com.tanyiqu.tanlist.ui.theme.TextSecondary
import com.tanyiqu.tanlist.ui.theme.TextTertiary

@Composable
fun ListsScreen(
    onOpenList: (Long) -> Unit,
    onOpenTags: () -> Unit,
    showMessage: (String) -> Unit,
    viewModel: ListsViewModel = hiltViewModel(),
) {
    val lists by viewModel.lists.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<TaskListDto?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<TaskListDto?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("清单", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onOpenTags) {
                Text("标签", fontSize = 13.sp, color = TextSecondary)
            }
            TextButton(onClick = { creating = true }) {
                Text("＋ 新建清单", fontSize = 13.sp, color = Primary, fontWeight = FontWeight.Medium)
            }
        }

        when {
            viewModel.loading && lists.isEmpty() -> LoadingState()
            viewModel.error != null && lists.isEmpty() -> ErrorState(
                message = viewModel.error ?: "加载失败",
                onRetry = { viewModel.refresh() },
            )
            lists.isEmpty() -> EmptyState("还没有清单")
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 8.dp,
                    bottom = 88.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(lists, key = { it.id }) { list ->
                    ListCard(
                        list = list,
                        onClick = { onOpenList(list.id) },
                        onEdit = { editing = list },
                        onDelete = { deleting = list },
                    )
                }
            }
        }
    }

    if (creating) {
        ListEditDialog(
            initial = null,
            onDismiss = { creating = false },
            onSave = { name, color, icon, onDone ->
                viewModel.createList(name, color, icon) { result ->
                    onDone(result)
                    result.onSuccess {
                        creating = false
                        showMessage("清单已创建")
                    }
                }
            },
        )
    }

    editing?.let { target ->
        ListEditDialog(
            initial = target,
            onDismiss = { editing = null },
            onSave = { name, color, icon, onDone ->
                viewModel.updateList(target.id, name, color, icon) { result ->
                    onDone(result)
                    result.onSuccess {
                        editing = null
                        showMessage("清单已更新")
                    }
                }
            },
        )
    }

    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("删除清单", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary) },
            text = {
                Text(
                    "删除清单后，该清单下的任务将移动到收集箱，任务不会被删除。",
                    fontSize = 14.sp,
                    color = TextSecondary,
                    lineHeight = 21.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val targetId = target.id
                    deleting = null
                    viewModel.deleteList(targetId) { result ->
                        result.onSuccess { showMessage("清单已删除，任务已移入收集箱") }
                            .onFailure { showMessage(it.message ?: "删除失败，请稍后重试") }
                    }
                }) {
                    Text("删除", color = DangerColor, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text("取消", color = TextSecondary)
                }
            },
            containerColor = SurfaceWhite,
        )
    }
}

@Composable
private fun ListCard(
    list: TaskListDto,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val accent = parseHexColor(list.color)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceWhite)
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(list.icon, fontSize = 19.sp)
            }
            Spacer(Modifier.weight(1f))
            if (list.isInbox) {
                Text(
                    text = "默认",
                    fontSize = 11.sp,
                    color = Primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Primary.copy(alpha = 0.1f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = list.name,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "${list.pendingCount} 个待办",
            fontSize = 12.sp,
            color = TextTertiary,
        )
        if (!list.isInbox) {
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "编辑",
                    fontSize = 12.sp,
                    color = Primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onEdit)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
                Text(
                    text = "删除",
                    fontSize = 12.sp,
                    color = DangerColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onDelete)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun ListEditDialog(
    initial: TaskListDto?,
    onDismiss: () -> Unit,
    onSave: (name: String, color: String, icon: String, onDone: (Result<Unit>) -> Unit) -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var color by remember(initial) { mutableStateOf(initial?.color ?: PresetColors.first()) }
    var icon by remember(initial) { mutableStateOf(initial?.icon ?: "📋") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        containerColor = SurfaceWhite,
        title = {
            Text(
                if (initial == null) "新建清单" else "编辑清单",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
        },
        text = {
            Column {
                FormLabel("名称")
                Spacer(Modifier.height(6.dp))
                AppTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    placeholder = "清单名称（1–30 字）",
                    singleLine = true,
                    maxLength = 30,
                    enabled = !saving,
                )
                Spacer(Modifier.height(12.dp))
                FormLabel("颜色")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PresetColors.forEach { hex ->
                        val selected = color.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .then(
                                    if (selected) Modifier.border(2.dp, TextPrimary, CircleShape) else Modifier,
                                )
                                .clickable(enabled = !saving) { color = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) Text("✓", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                FormLabel("图标")
                Spacer(Modifier.height(8.dp))
                PresetIcons.chunked(8).forEach { rowIcons ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowIcons.forEach { emoji ->
                            val selected = icon == emoji
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) Primary.copy(alpha = 0.14f) else Color.Transparent)
                                    .then(
                                        if (selected) Modifier.border(1.dp, Primary, RoundedCornerShape(9.dp)) else Modifier,
                                    )
                                    .clickable(enabled = !saving) { icon = emoji },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(emoji, fontSize = 17.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                error?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, fontSize = 13.sp, color = DangerColor)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving,
                onClick = {
                    val validation = validateListName(name)
                    if (validation != null) {
                        error = validation
                    } else {
                        saving = true
                        onSave(name.trim(), color.uppercase(), icon) { result ->
                            saving = false
                            result.onFailure { error = it.message ?: "保存失败，请稍后重试" }
                        }
                    }
                },
            ) {
                Text(if (saving) "保存中…" else "保存", color = Primary, fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text("取消", color = TextSecondary)
            }
        },
    )
}
