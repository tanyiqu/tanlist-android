package com.tanyiqu.tanlist.ui.tags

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.tanyiqu.tanlist.data.model.PresetColors
import com.tanyiqu.tanlist.data.model.TagDto
import com.tanyiqu.tanlist.domain.validateTagName
import com.tanyiqu.tanlist.ui.components.AppTextField
import com.tanyiqu.tanlist.ui.components.EmptyState
import com.tanyiqu.tanlist.ui.components.FormLabel
import com.tanyiqu.tanlist.ui.components.LoadingState
import com.tanyiqu.tanlist.ui.components.parseHexColor
import com.tanyiqu.tanlist.ui.theme.Background
import com.tanyiqu.tanlist.ui.theme.DangerColor
import com.tanyiqu.tanlist.ui.theme.Primary
import com.tanyiqu.tanlist.ui.theme.SurfaceWhite
import com.tanyiqu.tanlist.ui.theme.TextPrimary
import com.tanyiqu.tanlist.ui.theme.TextSecondary
import com.tanyiqu.tanlist.ui.theme.TextTertiary
import kotlinx.coroutines.launch

@Composable
fun TagManagerScreen(
    onBack: () -> Unit,
    viewModel: TagManagerViewModel = hiltViewModel(),
) {
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TagDto?>(null) }
    var deleting by remember { mutableStateOf<TagDto?>(null) }

    Scaffold(
        containerColor = Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = TextPrimary)
                }
                Text(
                    text = "标签管理",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { creating = true }) {
                    Text("＋ 新建标签", fontSize = 13.sp, color = Primary)
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            Text(
                text = "标签可以跨清单复用，一个任务最多绑定 10 个标签。",
                fontSize = 12.sp,
                color = TextTertiary,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
            )
            when {
                viewModel.loading && tags.isEmpty() -> LoadingState()
                tags.isEmpty() -> EmptyState("还没有标签，点击右上角新建一个")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 14.dp,
                        vertical = 8.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(tags, key = { it.id }) { tag ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceWhite)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(tag.color)),
                            )
                            Spacer(Modifier.size(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tag.name, fontSize = 15.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                                Text("${tag.pendingCount} 个待办", fontSize = 12.sp, color = TextTertiary)
                            }
                            Text(
                                text = "编辑",
                                fontSize = 13.sp,
                                color = Primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { editing = tag }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                            Text(
                                text = "删除",
                                fontSize = 13.sp,
                                color = DangerColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { deleting = tag }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (creating) {
        TagEditDialog(
            initial = null,
            onDismiss = { creating = false },
            onSave = { name, color, onDone ->
                viewModel.createTag(name, color) { result ->
                    onDone(result)
                    result.onSuccess {
                        creating = false
                        showMessage("标签已创建")
                    }
                }
            },
        )
    }

    editing?.let { target ->
        TagEditDialog(
            initial = target,
            onDismiss = { editing = null },
            onSave = { name, color, onDone ->
                viewModel.updateTag(target.id, name, color) { result ->
                    onDone(result)
                    result.onSuccess {
                        editing = null
                        showMessage("标签已更新")
                    }
                }
            },
        )
    }

    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = SurfaceWhite,
            title = { Text("删除标签", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary) },
            text = {
                Text(
                    "删除标签只会解除它与任务的关联，不会删除任务。",
                    fontSize = 14.sp,
                    color = TextSecondary,
                    lineHeight = 21.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val targetId = target.id
                    deleting = null
                    viewModel.deleteTag(targetId) { result ->
                        result.onSuccess { showMessage("标签已删除") }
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
        )
    }
}

@Composable
private fun TagEditDialog(
    initial: TagDto?,
    onDismiss: () -> Unit,
    onSave: (name: String, color: String, onDone: (Result<Unit>) -> Unit) -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var color by remember(initial) { mutableStateOf(initial?.color ?: PresetColors.first()) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        containerColor = SurfaceWhite,
        title = {
            Text(
                if (initial == null) "新建标签" else "编辑标签",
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
                    placeholder = "标签名称（1–20 字）",
                    singleLine = true,
                    maxLength = 20,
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
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, fontSize = 13.sp, color = DangerColor)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving,
                onClick = {
                    val validation = validateTagName(name)
                    if (validation != null) {
                        error = validation
                    } else {
                        saving = true
                        onSave(name.trim(), color.uppercase()) { result ->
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
