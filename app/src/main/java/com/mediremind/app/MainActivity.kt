package com.mediremind.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mediremind.app.notifications.NotificationHelper
import com.mediremind.app.ui.MediRemindViewModelFactory
import com.mediremind.app.ui.navigation.MediRemindNavGraph
import com.mediremind.app.ui.screens.settings.SettingsViewModel
import com.mediremind.app.ui.theme.MediRemindTheme

class MainActivity : ComponentActivity() {

    private var hasNotificationPermission by mutableStateOf(true)
    private lateinit var settingsViewModel: SettingsViewModel

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || NotificationHelper.hasNotificationPermission(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            )
        )

        val appContainer = (application as MediRemindApplication).container
        settingsViewModel = ViewModelProvider(
            this,
            MediRemindViewModelFactory(appContainer)
        )[SettingsViewModel::class.java]

        refreshPermissionStates()
        requestNotificationPermissionIfNeeded(initialLaunch = true)

        setContent {
            MediRemindTheme {
                val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
                MediRemindNavGraph(
                    container = appContainer,
                    hasNotificationPermission = hasNotificationPermission,
                    canScheduleExactAlarms = settingsState.canScheduleExactAlarms,
                    onRequestNotificationPermission = {
                        requestNotificationPermissionIfNeeded(initialLaunch = false)
                    },
                    onOpenNotificationSettings = { openAppNotificationSettings() },
                    onRequestExactAlarmPermission = { openExactAlarmSettings() },
                    onSendTestNotification = { sendTestNotification() },
                    settingsViewModel = settingsViewModel
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionStates()
    }

    private fun refreshPermissionStates() {
        hasNotificationPermission = NotificationHelper.hasNotificationPermission(this)
        if (::settingsViewModel.isInitialized) {
            settingsViewModel.refreshExactAlarmState()
        }
    }

    private fun requestNotificationPermissionIfNeeded(initialLaunch: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!NotificationHelper.hasNotificationPermission(this)) {
                if (initialLaunch || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openAppNotificationSettings()
                }
            }
        } else if (!initialLaunch) {
            openAppNotificationSettings()
        }
    }

    private fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        startActivity(intent)
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }
    }

    private fun sendTestNotification() {
        if (!NotificationHelper.hasNotificationPermission(this)) {
            requestNotificationPermissionIfNeeded(initialLaunch = false)
            settingsViewModel.setStatusMessage("Grant notification permission to test alerts")
            return
        }
        val shown = NotificationHelper.showTestNotification(this)
        settingsViewModel.setStatusMessage(
            if (shown) "Test reminder notification sent" else "Unable to display notification"
        )
    }
}
