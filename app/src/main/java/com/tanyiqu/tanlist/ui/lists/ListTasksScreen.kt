package com.tanyiqu.tanlist.ui.lists

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.tanyiqu.tanlist.ui.components.EmptyState
import com.tanyiqu.tanlist.ui.components.ErrorState
import com.tanyiqu.tanlist.ui.components.LoadingState
import com.tanyiqu.tanlist.ui.components.OfflineBanner
import com.tanyiqu.tanlist.ui.home.TaskGroupedList
import com.tanyiqu.tanlist.ui.theme.Background
import com.tanyiqu.tanlist.ui.theme.Primary
import com.tanyiqu.tanlist.ui.theme.SurfaceWhite
import com.tanyiqu.tanlist.ui.theme.TextPrimary
import com.tanyiqu.tanlist.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun ListTasksScreen(
    onBack: () -> Unit,
    onOpenTask: (Long) -> Unit,
    onCreateTask: (listId: Long) -> Unit,
    viewModel: ListTasksViewModel = hiltViewModel(),
) {
    val list by viewModel.currentList.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel.deleted) {
        if (viewModel.deleted) onBack()
    }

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
                    text = list?.let { "${it.icon} ${it.name}" } ?: "清单",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { onCreateTask(viewModel.listId) }) {
                    Text("＋ 新建任务", fontSize = 13.sp, color = Primary)
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            if (viewModel.offline) {
                OfflineBanner(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    viewModel.loading && viewModel.tasks.isEmpty() -> LoadingState()
                    viewModel.error != null && viewModel.tasks.isEmpty() -> ErrorState(
                        message = viewModel.error ?: "加载失败",
                        onRetry = { viewModel.refresh() },
                    )
                    viewModel.tasks.isEmpty() -> EmptyState("这个清单里还没有待办")
                    else -> TaskGroupedList(
                        tasks = viewModel.tasks,
                        loadingMore = viewModel.loadingMore,
                        hasMore = viewModel.hasMore,
                        onLoadMore = { viewModel.loadMore() },
                        onOpenTask = onOpenTask,
                        onToggle = { task ->
                            viewModel.toggleTask(task) { message ->
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(message)
                                }
                            }
                        },
                        showListName = false,
                    )
                }
            }
        }
    }
}
