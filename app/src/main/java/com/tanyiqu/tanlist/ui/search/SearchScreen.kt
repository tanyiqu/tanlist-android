package com.tanyiqu.tanlist.ui.search

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tanyiqu.tanlist.ui.components.AppTextField
import com.tanyiqu.tanlist.ui.components.EmptyState
import com.tanyiqu.tanlist.ui.components.ErrorState
import com.tanyiqu.tanlist.ui.components.LoadingState
import com.tanyiqu.tanlist.ui.components.SelectChip
import com.tanyiqu.tanlist.ui.components.TaskItemRow
import com.tanyiqu.tanlist.ui.theme.Background
import com.tanyiqu.tanlist.ui.theme.Primary
import com.tanyiqu.tanlist.ui.theme.SurfaceWhite
import com.tanyiqu.tanlist.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenTask: (Long) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(viewModel.query, viewModel.tab) {
        if (viewModel.query.isBlank()) return@LaunchedEffect
        delay(300)
        viewModel.search(reset = true)
    }

    Scaffold(
        containerColor = Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
                    .padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = TextPrimary)
                    }
                    AppTextField(
                        value = viewModel.query,
                        onValueChange = { viewModel.updateQuery(it) },
                        placeholder = "搜索任务标题或备注",
                        singleLine = true,
                        maxLength = 100,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.padding(start = 14.dp, top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SelectChip(
                        text = "待办",
                        selected = viewModel.tab == "pending",
                        onClick = { viewModel.selectTab("pending") },
                    )
                    SelectChip(
                        text = "已完成",
                        selected = viewModel.tab == "completed",
                        onClick = { viewModel.selectTab("completed") },
                    )
                    if (viewModel.searched && viewModel.total > 0) {
                        Spacer(Modifier.size(4.dp))
                        Text("共 ${viewModel.total} 条结果", fontSize = 12.sp, color = Primary)
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            when {
                viewModel.query.isBlank() -> EmptyState("输入关键词搜索标题和备注")
                viewModel.loading -> LoadingState()
                viewModel.error != null && viewModel.results.isEmpty() -> ErrorState(
                    message = viewModel.error ?: "搜索失败",
                    onRetry = { viewModel.search(reset = true) },
                )
                viewModel.searched && viewModel.results.isEmpty() -> EmptyState("没有找到相关任务")
                else -> {
                    val listState = rememberLazyListState()
                    val shouldLoadMore by remember {
                        derivedStateOf {
                            val info = listState.layoutInfo
                            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 3
                        }
                    }
                    LaunchedEffect(shouldLoadMore) {
                        if (shouldLoadMore) viewModel.search(reset = false)
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(viewModel.results, key = { it.id }) { task ->
                            TaskItemRow(
                                task = task,
                                showListName = true,
                                onClick = { onOpenTask(task.id) },
                                onToggle = { viewModel.toggleTask(task, showMessage) },
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                        }
                        if (viewModel.loadingMore) {
                            item(key = "loading-more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        color = Primary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                        if (viewModel.hasMore) {
                            item(key = "load-more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    TextButton(onClick = { viewModel.search(reset = false) }) {
                                        Text(
                                            "加载更多（已显示 ${viewModel.results.size} / ${viewModel.total}）",
                                            fontSize = 13.sp,
                                            color = Primary,
                                        )
                                    }
                                }
                            }
                        }
                        item(key = "bottom-space") {
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }
}
