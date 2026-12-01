package com.focus.timemanager

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.focus.timemanager.ui.FocusViewModel
import com.focus.timemanager.ui.screens.AllowedAppsScreen
import com.focus.timemanager.ui.screens.AssistantScreen
import com.focus.timemanager.ui.screens.BlockPreviewScreen
import com.focus.timemanager.ui.screens.BreakScreen
import com.focus.timemanager.ui.screens.ChatTaskAddScreen
import com.focus.timemanager.ui.screens.FocusScreen
import com.focus.timemanager.ui.screens.HomeScreen
import com.focus.timemanager.ui.screens.RoutineScreen
import com.focus.timemanager.ui.screens.ScheduleScreen
import com.focus.timemanager.ui.screens.SettingsScreen
import com.focus.timemanager.ui.screens.SetupScreen
import com.focus.timemanager.ui.screens.TaskDetailScreen
import com.focus.timemanager.ui.screens.WelcomeScreen
import com.focus.timemanager.ui.theme.FocusGreen
import com.focus.timemanager.ui.theme.FocusNavyCard
import com.focus.timemanager.ui.theme.FocusNavySurface
import com.focus.timemanager.ui.theme.FocusTextMuted
import com.focus.timemanager.ui.theme.FocusTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val vmFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return FocusViewModel(application) as T
            }
        }
        val focusViewModel = ViewModelProvider(this, vmFactory)[FocusViewModel::class.java]

        setContent {
            FocusRootApp(viewModel = focusViewModel)
        }
    }
}

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

@Composable
private fun FocusRootApp(viewModel: FocusViewModel) {
    val data by viewModel.appData.collectAsState()
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val requestNotifications = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val requestMic = {
        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    val tabs = remember {
        listOf(
            BottomTab("home", "الرئيسية", Icons.Rounded.Home),
            BottomTab("schedule", "الجدول", Icons.Rounded.CalendarToday),
            BottomTab("assistant", "المساعد", Icons.Rounded.AutoAwesome),
            BottomTab("routine", "الروتين", Icons.Rounded.Repeat),
            BottomTab("settings", "الإعدادات", Icons.Rounded.Settings)
        )
    }
    val showBottomBar = currentRoute in tabs.map { it.route }
    val startDestination = remember {
        if (data.settings.onboardingCompleted) "home" else "welcome"
    }

    FocusTheme(themeIndex = data.settings.colorThemeIndex) {
        Scaffold(
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(containerColor = FocusNavySurface) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, fontSize = 11.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = FocusGreen,
                                    selectedTextColor = FocusGreen,
                                    unselectedIconColor = FocusTextMuted,
                                    unselectedTextColor = FocusTextMuted,
                                    indicatorColor = FocusNavyCard
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable("welcome") {
                    WelcomeScreen(onContinue = { navController.navigate("setup") })
                }
                composable("setup") {
                    SetupScreen(
                        viewModel = viewModel,
                        onRequestNotifications = requestNotifications,
                        onRequestMic = requestMic,
                        onFinish = {
                            navController.navigate("home") {
                                popUpTo("welcome") { inclusive = true }
                            }
                        }
                    )
                }
                composable("home") {
                    HomeScreen(
                        viewModel = viewModel,
                        onOpenFocus = { navController.navigate("focus") },
                        onOpenAssistant = { navController.navigate("assistant") },
                        onOpenChatAdd = { navController.navigate("chat_add") },
                        onOpenSchedule = { navController.navigate("schedule") },
                        onOpenTaskDetail = { id -> navController.navigate("task_detail/$id") },
                        onOpenRoutine = { navController.navigate("routine") }
                    )
                }
                composable("assistant") {
                    AssistantScreen(
                        viewModel = viewModel,
                        onRequestMic = requestMic,
                        onOpenChatTaskAdd = { navController.navigate("chat_add") }
                    )
                }
                composable("chat_add") {
                    ChatTaskAddScreen(
                        viewModel = viewModel,
                        onRequestMic = requestMic,
                        onBack = { navController.popBackStack() },
                        onSaved = {
                            navController.navigate("schedule") {
                                popUpTo("home")
                            }
                        }
                    )
                }
                composable("schedule") {
                    ScheduleScreen(
                        viewModel = viewModel,
                        onOpenTaskDetail = { id -> navController.navigate("task_detail/$id") },
                        onOpenNewTask = { navController.navigate("task_detail/new") },
                        onOpenChatAdd = { navController.navigate("chat_add") },
                        onStartFocus = { task ->
                            viewModel.startTaskFocus(task)
                            navController.navigate("focus")
                        }
                    )
                }
                composable("task_detail/{taskId}") { entry ->
                    val arg = entry.arguments?.getString("taskId")
                    val taskId = if (arg == "new") null else arg
                    TaskDetailScreen(
                        taskId = taskId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onPickTaskApps = { id -> navController.navigate("allowed_apps/$id") },
                        onStartTask = { task ->
                            viewModel.startTaskFocus(task)
                            navController.navigate("focus")
                        }
                    )
                }
                composable("focus") {
                    FocusScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenBreak = { navController.navigate("break") },
                        onOpenSchedule = { navController.navigate("schedule") }
                    )
                }
                composable("break") {
                    BreakScreen(
                        viewModel = viewModel,
                        onReturnToTask = { navController.popBackStack() },
                        onBackHome = {
                            navController.navigate("home") {
                                popUpTo("home") { inclusive = true }
                            }
                        }
                    )
                }
                composable("block_preview") {
                    BlockPreviewScreen(onBack = { navController.popBackStack() })
                }
                composable("allowed_apps/{mode}") { entry ->
                    val mode = entry.arguments?.getString("mode") ?: "essential"
                    AllowedAppsScreen(
                        mode = mode,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("routine") {
                    RoutineScreen(
                        viewModel = viewModel,
                        onImportedToSchedule = { navController.navigate("schedule") }
                    )
                }
                composable("settings") {
                    SettingsScreen(
                        viewModel = viewModel,
                        onRequestNotifications = requestNotifications,
                        onRequestMic = requestMic,
                        onOpenEssentialApps = { navController.navigate("allowed_apps/essential") },
                        onOpenRoutine = { navController.navigate("routine") },
                        onOpenBlockPreview = { navController.navigate("block_preview") }
                    )
                }
            }
        }
    }
}
