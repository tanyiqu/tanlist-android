package com.tanyiqu.tanlist.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanyiqu.tanlist.ui.calendar.CalendarScreen
import com.tanyiqu.tanlist.ui.lists.ListsScreen
import com.tanyiqu.tanlist.ui.profile.ProfileScreen
import com.tanyiqu.tanlist.ui.theme.Background
import com.tanyiqu.tanlist.ui.theme.Primary
import com.tanyiqu.tanlist.ui.theme.PrimarySoft
import com.tanyiqu.tanlist.ui.theme.SurfaceWhite
import com.tanyiqu.tanlist.ui.theme.TextSecondary
import kotlinx.coroutines.launch

private data class HomeTab(val label: String, val icon: ImageVector)

private val tabs = listOf(
    HomeTab("待办", Icons.Filled.CheckCircle),
    HomeTab("日历", Icons.Filled.DateRange),
    HomeTab("清单", Icons.Filled.List),
    HomeTab("我的", Icons.Filled.Person),
)

@Composable
fun HomeScreen(
    onOpenTask: (Long) -> Unit,
    onCreateTask: (date: String?, listId: Long?) -> Unit,
    onOpenList: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCompleted: () -> Unit,
    onOpenTags: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(0) }
    var calendarDate by rememberSaveable { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        containerColor = Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = SurfaceWhite, tonalElevation = 0.dp) {
                tabs.forEachIndexed { index, item ->
                    val selected = tab == index
                    NavigationBarItem(
                        selected = selected,
                        onClick = { tab = index },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = {
                            Text(
                                text = item.label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Primary,
                            selectedTextColor = Primary,
                            indicatorColor = PrimarySoft,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                        ),
                    )
                }
            }
        },
        floatingActionButton = {
            if (tab == 0 || tab == 1) {
                FloatingActionButton(
                    onClick = {
                        if (tab == 0) {
                            onCreateTask(null, null)
                        } else {
                            onCreateTask(calendarDate.ifBlank { null }, null)
                        }
                    },
                    containerColor = Primary,
                    contentColor = Color.White,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "新建任务")
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            when (tab) {
                0 -> TaskListScreen(
                    onOpenTask = onOpenTask,
                    onOpenSearch = onOpenSearch,
                    onOpenCompleted = onOpenCompleted,
                    showMessage = showMessage,
                )
                1 -> CalendarScreen(
                    selectedDate = calendarDate,
                    onSelectDate = { calendarDate = it },
                    onOpenTask = onOpenTask,
                    showMessage = showMessage,
                )
                2 -> ListsScreen(
                    onOpenList = { listId -> onCreateTask(null, listId) },
                    onOpenTags = onOpenTags,
                    showMessage = showMessage,
                )
                else -> ProfileScreen(
                    onOpenTags = onOpenTags,
                    onOpenCompleted = onOpenCompleted,
                    showMessage = showMessage,
                )
            }
        }
    }
}
