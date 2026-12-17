package com.hridoy.presence.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hridoy.presence.data.model.PresenceDraft

object Destinations {
    const val DASHBOARD = "dashboard"
    const val PROFILE = "profile"
    const val EDITOR = "editor"
    const val TOOLS = "tools"
    const val GAMES = "games"
    const val AUTOMATION = "automation"
    const val MEDIA = "media"
    const val PRESETS = "presets"
    const val HISTORY = "history"
    const val PERMISSIONS = "permissions"
    const val SETTINGS = "settings"
}

@Composable
fun PresenceApp(viewModel: PresenceViewModel, initialCallback: android.net.Uri?) {
    val state by viewModel.state.collectAsState()
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val selectedRoute = backStack?.destination?.route ?: Destinations.DASHBOARD

    androidx.compose.runtime.LaunchedEffect(initialCallback) {
        viewModel.handleOAuthCallback(initialCallback)
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                val items = listOf(
                    Triple(Destinations.DASHBOARD, "Home", Icons.Filled.Dashboard),
                    Triple(Destinations.PROFILE, "Profile", Icons.Filled.AccountCircle),
                    Triple(Destinations.EDITOR, "Custom", Icons.Filled.EditNote),
                    Triple(Destinations.TOOLS, "More", Icons.Filled.GridView)
                )
                items.forEach { (route, label, icon) ->
                    NavigationBarItem(
                        selected = selectedRoute == route,
                        onClick = {
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Destinations.DASHBOARD,
            modifier = Modifier.padding(padding)
        ) {
            composable(Destinations.DASHBOARD) {
                DashboardScreen(state) { navController.navigate(it) }
            }
            composable(Destinations.PROFILE) {
                ProfileScreen(state, viewModel::beginDiscordLogin, viewModel::disconnect)
            }
            composable(Destinations.EDITOR) {
                EditorScreen(state.draft, viewModel::updateDraft, viewModel::savePreset)
            }
            composable(Destinations.TOOLS) {
                ToolsScreen { navController.navigate(it) }
            }
            composable(Destinations.GAMES) {
                GameCatalogScreen(state, viewModel::saveGame, viewModel::deleteGame)
            }
            composable(Destinations.AUTOMATION) {
                AutomationScreen(state, viewModel::refreshPermissions, viewModel::detectForegroundPackage)
            }
            composable(Destinations.MEDIA) { MediaScreen(state) }
            composable(Destinations.PRESETS) {
                PresetsScreen(
                    state,
                    viewModel::restorePreset,
                    { preset ->
                        viewModel.duplicatePreset(preset)
                        navController.navigate(Destinations.EDITOR)
                    },
                    viewModel::deletePreset
                )
            }
            composable(Destinations.HISTORY) { HistoryScreen(state.history, viewModel::clearHistory) }
            composable(Destinations.PERMISSIONS) {
                PermissionsScreen(state, viewModel::refreshPermissions) {
                    navController.navigate(Destinations.PROFILE)
                }
            }
            composable(Destinations.SETTINGS) {
                SettingsScreen(
                    state,
                    viewModel::disconnect,
                    viewModel::clearHistory,
                    viewModel::setManualPriority,
                    viewModel::setAutomaticSwitching,
                    viewModel::setDetectionPaused
                )
            }
        }
    }
}

@Composable
private fun DashboardScreen(state: PresenceUiState, navigate: (String) -> Unit) {
    DashboardPage(state, navigate)
}

@Composable
private fun ProfileScreen(
    state: PresenceUiState,
    login: ((String?) -> Unit) -> Unit,
    disconnect: () -> Unit
) {
    ProfilePage(state, login, disconnect)
}

@Composable
private fun EditorScreen(
    draft: PresenceDraft,
    update: (PresenceDraft) -> Unit,
    save: () -> Unit
) = EditorPage(draft, update, save)
