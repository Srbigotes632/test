package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.screens.ActionsScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CyanReactor

object JarvisRoutes {
    const val ROUTE_ASSISTANT = "assistant"
    const val ROUTE_ACTIONS = "actions"
    const val ROUTE_HISTORY = "history"
    const val ROUTE_SETTINGS = "settings"
}

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun JarvisApp(
    viewModel: JarvisViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val rootStatus by viewModel.rootStatus.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val isExecuting by viewModel.isExecuting.collectAsStateWithLifecycle()
    val lastExecution by viewModel.lastExecution.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val macros by viewModel.macros.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val diagnosticsOutput by viewModel.diagnosticsOutput.collectAsStateWithLifecycle()

    val destinations = listOf(
        NavDestinationItem(JarvisRoutes.ROUTE_ASSISTANT, R.string.nav_voice, Icons.Rounded.Mic, Icons.Outlined.Mic),
        NavDestinationItem(JarvisRoutes.ROUTE_ACTIONS, R.string.nav_control, Icons.Rounded.Tune, Icons.Outlined.Tune),
        NavDestinationItem(JarvisRoutes.ROUTE_HISTORY, R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History),
        NavDestinationItem(JarvisRoutes.ROUTE_SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
    )

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 0.dp
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanReactor,
                                    selectedTextColor = CyanReactor,
                                    indicatorColor = CyanReactor.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyanReactor,
                                    selectedTextColor = CyanReactor,
                                    indicatorColor = CyanReactor.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = JarvisRoutes.ROUTE_ASSISTANT,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(JarvisRoutes.ROUTE_ASSISTANT) {
                        AssistantScreen(
                            rootStatus = rootStatus,
                            voiceState = voiceState,
                            isExecuting = isExecuting,
                            lastExecution = lastExecution,
                            preferences = preferences,
                            onMicClick = viewModel::toggleVoiceListening,
                            onSubmitCommand = viewModel::processTranscript,
                            onRefreshRoot = viewModel::refreshRootStatus,
                            onNavigateToSettings = { navigateTo(JarvisRoutes.ROUTE_SETTINGS) }
                        )
                    }
                    composable(JarvisRoutes.ROUTE_ACTIONS) {
                        ActionsScreen(
                            rootStatus = rootStatus,
                            preferences = preferences,
                            contacts = contacts,
                            onExecuteAction = viewModel::executeDirectAction,
                            onSwipe = viewModel::triggerSwipe,
                            onNavKey = viewModel::triggerNavKey,
                            onContactsPermissionGranted = viewModel::refreshContacts
                        )
                    }
                    composable(JarvisRoutes.ROUTE_HISTORY) {
                        HistoryScreen(
                            history = history,
                            macros = macros,
                            onRerunTranscript = { transcript ->
                                viewModel.processTranscript(transcript)
                                navigateTo(JarvisRoutes.ROUTE_ASSISTANT)
                            },
                            onDeleteHistory = viewModel::deleteHistoryItem,
                            onClearHistory = viewModel::clearAllHistory,
                            onRunMacro = { macro ->
                                viewModel.runMacro(macro)
                                navigateTo(JarvisRoutes.ROUTE_ASSISTANT)
                            },
                            onAddMacro = viewModel::addMacro,
                            onDeleteMacro = viewModel::deleteMacro
                        )
                    }
                    composable(JarvisRoutes.ROUTE_SETTINGS) {
                        SettingsScreen(
                            rootStatus = rootStatus,
                            preferences = preferences,
                            diagnosticsOutput = diagnosticsOutput,
                            onRefreshRoot = viewModel::refreshRootStatus,
                            onRunDiagnostics = viewModel::runDiagnostics,
                            onTtsChanged = viewModel::setTtsEnabled,
                            onWakeWordChanged = viewModel::setRequireWakeWord,
                            onSavePin = viewModel::setUnlockPin,
                            onPreferRootCallChanged = viewModel::setPreferRootDirectCall,
                            onMessageChannelChanged = viewModel::setPreferredMessageChannel,
                            onHapticsChanged = viewModel::setHapticsEnabled,
                            onPreviewModeChanged = viewModel::setPreviewModeOnly
                        )
                    }
                }
            }
        }
    }
}
