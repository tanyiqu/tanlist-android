package com.tanyiqu.tanlist.ui.home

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tanyiqu.tanlist.data.model.TaskDto
import com.tanyiqu.tanlist.domain.groupTasksByDue
import com.tanyiqu.tanlist.ui.components.EmptyState
import com.tanyiqu.tanlist.ui.components.ErrorState
import com.tanyiqu.tanlist.ui.components.LoadingState
import com.tanyiqu.tanlist.ui.components.OfflineBanner
import com.tanyiqu.tanlist.ui.components.SelectChip
import com.tanyiqu.tanlist.ui.components.TaskItemRow
import com.tanyiqu.tanlist.ui.theme.Primary
import com.tanyiqu.tanlist.ui.theme.TextPrimary
import com.tanyiqu.tanlist.ui.theme.TextSecondary
import com.tanyiqu.tanlist.ui.theme.TextTertiary

private val scopeOptions = listOf(
    "all" to "全部",
    "today" to "今天",
    "tomorrow" to "明天",
    "week" to "本周",
    "month" to "本月",
    "unscheduled" to "未安排",
)

private fun emptyTextFor(scope: String): String = when (scope) {
    "all" -> "还没有待办，点击右下角 + 记录第一件事"
    "today" -> "今天没有需要处理的任务"
    "tomorrow" -> "明天没有安排任务"
    "week" -> "本周没有安排任务"
    "month" -> "本月没有安排任务"
    "unscheduled" -> "没有未安排的任务"
    else -> "这里暂时没有任务"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    onOpenTask: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCompleted: () -> Unit,
    showMessage: (String) -> Unit,
    viewModel: TaskListViewModel = hiltViewModel(),
) {
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("待办", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clickable(onClick = onOpenCompleted)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "已完成 ${overview.completed}",
                    fontSize = 13.sp,
                    color = Primary,
                    fontWeight = FontWeight.Medium,
                )
            }
            IconButton(onClick = onOpenSearch) {
                Icon(Icons.Filled.Search, contentDescription = "搜索", tint = TextSecondary)
            }
        }

        if (viewModel.offline) {
            OfflineBanner(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            scopeOptions.forEach { (key, label) ->
                SelectChip(
                    text = label,
                    selected = viewModel.scope == key,
                    onClick = { viewModel.selectScope(key) },
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val contentModifier = Modifier.fillMaxSize()
            when {
                viewModel.loading && viewModel.tasks.isEmpty() -> LoadingState(contentModifier)
                viewModel.error != null && viewModel.tasks.isEmpty() -> ErrorState(
                    message = viewModel.error ?: "加载失败",
                    onRetry = { viewModel.refresh(true) },
                    modifier = contentModifier,
                )
                else -> PullToRefreshBox(
                    isRefreshing = viewModel.refreshing && viewModel.tasks.isNotEmpty(),
                    onRefresh = { viewModel.refresh() },
                    modifier = contentModifier,
                ) {
                    if (viewModel.tasks.isEmpty()) {
                        EmptyState(emptyTextFor(viewModel.scope), modifier = contentModifier)
                    } else {
                        TaskGroupedList(
                            tasks = viewModel.tasks,
                            loadingMore = viewModel.loadingMore,
                            hasMore = viewModel.hasMore,
                            onLoadMore = { viewModel.loadMore() },
                            onOpenTask = onOpenTask,
                            onToggle = { task -> viewModel.toggleTask(task, showMessage) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TaskGroupedList(
    tasks: List<TaskDto>,
    loadingMore: Boolean,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    onOpenTask: (Long) -> Unit,
    onToggle: (TaskDto) -> Unit,
    showListName: Boolean = true,
) {
    val groups = remember(tasks) { groupTasksByDue(tasks) }
    var collapsed by rememberSaveable { mutableStateOf(setOf<String>()) }
    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 3
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore()
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
    ) {
        groups.forEach { group ->
            val isCollapsed = group.key in collapsed
            item(key = "header-${group.key}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            collapsed = if (isCollapsed) collapsed - group.key else collapsed + group.key
                        }
                        .padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = group.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = group.tasks.size.toString(),
                        fontSize = 12.sp,
                        color = TextTertiary,
                    )
                    Spacer(Modifier.weight(1f))
                    Icon(
                        imageVector = if (isCollapsed) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                        contentDescription = if (isCollapsed) "展开" else "收起",
                        tint = TextTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (!isCollapsed) {
                items(group.tasks, key = { it.id }) { task ->
                    TaskItemRow(
                        task = task,
                        showListName = showListName,
                        onClick = { onOpenTask(task.id) },
                        onToggle = { onToggle(task) },
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }
        }
        if (loadingMore) {
            item(key = "loading-more") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = Primary, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                }
            }
        } else if (!hasMore) {
            item(key = "list-end") {
                Spacer(Modifier.height(72.dp))
            }
        }
    }
}
