package com.tanyiqu.tanlist.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tanyiqu.tanlist.data.session.SessionManager
import com.tanyiqu.tanlist.data.session.SessionState
import com.tanyiqu.tanlist.ui.auth.LoginScreen
import com.tanyiqu.tanlist.ui.auth.RegisterScreen
import com.tanyiqu.tanlist.ui.home.HomeScreen
import com.tanyiqu.tanlist.ui.search.SearchScreen
import com.tanyiqu.tanlist.ui.tags.TagManagerScreen
import com.tanyiqu.tanlist.ui.taskedit.TaskEditScreen
import com.tanyiqu.tanlist.ui.theme.Background
import com.tanyiqu.tanlist.ui.theme.Primary
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun AppRoot(sessionManager: SessionManager, pendingTaskId: MutableStateFlow<Long?>) {
    val session by sessionManager.state.collectAsStateWithLifecycle()
    when (session) {
        SessionState.Loading -> SplashScreen()
        else -> {
            val loggedIn = session is SessionState.LoggedIn
            val navController = rememberNavController()
            var lastLoggedIn by remember { mutableStateOf(loggedIn) }

            LaunchedEffect(loggedIn) {
                if (loggedIn != lastLoggedIn) {
                    lastLoggedIn = loggedIn
                    navController.navigate(if (loggedIn) "home" else "login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            val pending by pendingTaskId.collectAsStateWithLifecycle()
            LaunchedEffect(pending, loggedIn) {
                val id = pending
                if (loggedIn && id != null) {
                    pendingTaskId.value = null
                    navController.navigate("task_edit?taskId=$id")
                }
            }

            NavHost(
                navController = navController,
                startDestination = if (loggedIn) "home" else "login",
                modifier = Modifier
                    .fillMaxSize()
                    .background(Background),
            ) {
                composable("login") {
                    LoginScreen(onNavigateRegister = { navController.navigate("register") })
                }
                composable("register") {
                    RegisterScreen(onBackToLogin = { navController.popBackStack() })
                }
                composable("home") {
                    HomeScreen(
                        onOpenTask = { id -> navController.navigate("task_edit?taskId=$id") },
                        onCreateTask = { date, listId ->
                            val query = buildString {
                                append("task_edit")
                                val parts = mutableListOf<String>()
                                if (date != null) parts += "date=$date"
                                if (listId != null) parts += "listId=$listId"
                                if (parts.isNotEmpty()) append("?").append(parts.joinToString("&"))
                            }
                            navController.navigate(query)
                        },
                        onOpenList = { id -> navController.navigate("list/$id") },
                        onOpenSearch = { navController.navigate("search") },
                        onOpenCompleted = { navController.navigate("completed") },
                        onOpenTags = { navController.navigate("tags") },
                    )
                }
                composable(
                    route = "task_edit?taskId={taskId}&date={date}&listId={listId}",
                    arguments = listOf(
                        navArgument("taskId") { type = NavType.StringType; defaultValue = "" },
                        navArgument("date") { type = NavType.StringType; defaultValue = "" },
                        navArgument("listId") { type = NavType.StringType; defaultValue = "" },
                    ),
                ) { entry ->
                    val taskId = entry.arguments?.getString("taskId")?.toLongOrNull()
                    val date = entry.arguments?.getString("date")?.takeIf { it.isNotBlank() }
                    val listId = entry.arguments?.getString("listId")?.toLongOrNull()
                    TaskEditScreen(
                        taskId = taskId,
                        prefillDate = date,
                        prefillListId = listId,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(
                    route = "list/{listId}",
                    arguments = listOf(navArgument("listId") { type = NavType.LongType }),
                ) {
                    com.tanyiqu.tanlist.ui.lists.ListTasksScreen(
                        onBack = { navController.popBackStack() },
                        onOpenTask = { id -> navController.navigate("task_edit?taskId=$id") },
                        onCreateTask = { listId -> navController.navigate("task_edit?listId=$listId") },
                    )
                }
                composable("search") {
                    SearchScreen(
                        onBack = { navController.popBackStack() },
                        onOpenTask = { id -> navController.navigate("task_edit?taskId=$id") },
                    )
                }
                composable("completed") {
                    CompletedScreenRoute(
                        onBack = { navController.popBackStack() },
                        onOpenTask = { id -> navController.navigate("task_edit?taskId=$id") },
                    )
                }
                composable("tags") {
                    TagManagerScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun CompletedScreenRoute(onBack: () -> Unit, onOpenTask: (Long) -> Unit) {
    com.tanyiqu.tanlist.ui.completed.CompletedScreen(onBack = onBack, onOpenTask = onOpenTask)
}

@Composable
private fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = Primary)
    }
}
