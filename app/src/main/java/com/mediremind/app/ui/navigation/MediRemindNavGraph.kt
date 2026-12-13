package com.mediremind.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mediremind.app.AppContainer
import com.mediremind.app.ui.MediRemindViewModelFactory
import com.mediremind.app.ui.screens.addedit.AddEditMedicineScreen
import com.mediremind.app.ui.screens.addedit.AddEditMedicineViewModel
import com.mediremind.app.ui.screens.history.HistoryScreen
import com.mediremind.app.ui.screens.history.HistoryViewModel
import com.mediremind.app.ui.screens.home.HomeScreen
import com.mediremind.app.ui.screens.home.HomeViewModel
import com.mediremind.app.ui.screens.medicines.MedicinesScreen
import com.mediremind.app.ui.screens.medicines.MedicinesViewModel
import com.mediremind.app.ui.screens.settings.SettingsScreen
import com.mediremind.app.ui.screens.settings.SettingsViewModel
import com.mediremind.app.ui.theme.SoftSurface
import com.mediremind.app.ui.theme.TealContainer
import com.mediremind.app.ui.theme.TealDark
import com.mediremind.app.ui.theme.TealPrimary
import com.mediremind.app.ui.theme.TextSecondary
import com.mediremind.app.ui.theme.WhiteBackground

sealed class MediRemindRoute(val route: String) {
    data object Home : MediRemindRoute("home")
    data object Medicines : MediRemindRoute("medicines")
    data object History : MediRemindRoute("history")
    data object Settings : MediRemindRoute("settings")
    data object AddEditMedicine : MediRemindRoute("add_edit_medicine?medicineId={medicineId}") {
        fun createRoute(medicineId: Long? = null): String {
            return if (medicineId != null && medicineId > 0L) {
                "add_edit_medicine?medicineId=$medicineId"
            } else {
                "add_edit_medicine"
            }
        }
    }
}

private data class BottomNavDestination(
    val route: MediRemindRoute,
    val label: String,
    val icon: ImageVector
)

private val bottomNavItems = listOf(
    BottomNavDestination(MediRemindRoute.Home, "Home", Icons.Rounded.Home),
    BottomNavDestination(MediRemindRoute.Medicines, "Medicines", Icons.Rounded.Medication),
    BottomNavDestination(MediRemindRoute.History, "History", Icons.Rounded.History),
    BottomNavDestination(MediRemindRoute.Settings, "Settings", Icons.Rounded.Settings)
)

@Composable
fun MediRemindNavGraph(
    container: AppContainer,
    hasNotificationPermission: Boolean,
    canScheduleExactAlarms: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    settingsViewModel: SettingsViewModel
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = bottomNavItems.any { item ->
        currentDestination?.hierarchy?.any { it.route == item.route.route } == true
    }

    Scaffold(
        containerColor = WhiteBackground,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = SoftSurface,
                    tonalElevation = 0.dp
                ) {
                    bottomNavItems.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == destination.route.route
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(destination.route.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = { Text(destination.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = TealDark,
                                selectedTextColor = TealPrimary,
                                indicatorColor = TealContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = MediRemindRoute.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(MediRemindRoute.Home.route) {
                val homeViewModel: HomeViewModel = viewModel(
                    factory = MediRemindViewModelFactory(container)
                )
                val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
                HomeScreen(
                    uiState = uiState,
                    hasNotificationPermission = hasNotificationPermission,
                    canScheduleExactAlarms = canScheduleExactAlarms,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onRequestExactAlarmPermission = onRequestExactAlarmPermission,
                    onAddMedicineClick = {
                        navController.navigate(MediRemindRoute.AddEditMedicine.createRoute())
                    },
                    onEditMedicineClick = { id ->
                        navController.navigate(MediRemindRoute.AddEditMedicine.createRoute(id))
                    },
                    onMarkStatus = homeViewModel::markMedicineStatus
                )
            }

            composable(MediRemindRoute.Medicines.route) {
                val medicinesViewModel: MedicinesViewModel = viewModel(
                    factory = MediRemindViewModelFactory(container)
                )
                val uiState by medicinesViewModel.uiState.collectAsStateWithLifecycle()
                MedicinesScreen(
                    uiState = uiState,
                    onSearchQueryChange = medicinesViewModel::updateSearchQuery,
                    onFilterChange = medicinesViewModel::updateFilter,
                    onAddMedicineClick = {
                        navController.navigate(MediRemindRoute.AddEditMedicine.createRoute())
                    },
                    onEditMedicineClick = { id ->
                        navController.navigate(MediRemindRoute.AddEditMedicine.createRoute(id))
                    },
                    onDeleteMedicine = medicinesViewModel::deleteMedicine,
                    onMarkStatus = medicinesViewModel::markStatus
                )
            }

            composable(MediRemindRoute.History.route) {
                val historyViewModel: HistoryViewModel = viewModel(
                    factory = MediRemindViewModelFactory(container)
                )
                val uiState by historyViewModel.uiState.collectAsStateWithLifecycle()
                HistoryScreen(
                    uiState = uiState,
                    onFilterChange = historyViewModel::updateFilter
                )
            }

            composable(MediRemindRoute.Settings.route) {
                val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
                SettingsScreen(
                    uiState = uiState,
                    hasNotificationPermission = hasNotificationPermission,
                    onNotificationsEnabledChange = settingsViewModel::setNotificationsEnabled,
                    onSoundEnabledChange = settingsViewModel::setSoundEnabled,
                    onVibrationEnabledChange = settingsViewModel::setVibrationEnabled,
                    onRequestNotificationPermission = {
                        if (hasNotificationPermission) {
                            onOpenNotificationSettings()
                        } else {
                            onRequestNotificationPermission()
                        }
                    },
                    onRequestExactAlarmPermission = onRequestExactAlarmPermission,
                    onSendTestNotification = onSendTestNotification,
                    onClearHistory = settingsViewModel::clearHistory,
                    onStatusMessageShown = settingsViewModel::consumeStatusMessage
                )
            }

            composable(
                route = MediRemindRoute.AddEditMedicine.route,
                arguments = listOf(
                    navArgument("medicineId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { backStackEntry ->
                val rawId = backStackEntry.arguments?.getLong("medicineId") ?: -1L
                val editingId = if (rawId > 0L) rawId else null
                val addEditViewModel: AddEditMedicineViewModel = viewModel(
                    factory = MediRemindViewModelFactory(container, editingId)
                )
                val uiState by addEditViewModel.uiState.collectAsStateWithLifecycle()
                AddEditMedicineScreen(
                    uiState = uiState,
                    onNameChange = addEditViewModel::onNameChange,
                    onDosageChange = addEditViewModel::onDosageChange,
                    onStartDateSelected = addEditViewModel::onStartDateSelected,
                    onEndDateSelected = addEditViewModel::onEndDateSelected,
                    onTimeSelected = addEditViewModel::onTimeSelected,
                    onScheduleModeChanged = addEditViewModel::onScheduleModeChanged,
                    onToggleWeekday = addEditViewModel::toggleWeekday,
                    onActiveChanged = addEditViewModel::onActiveChanged,
                    onSaveClick = addEditViewModel::saveMedicine,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
