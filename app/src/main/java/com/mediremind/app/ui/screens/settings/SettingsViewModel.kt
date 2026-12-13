package com.mediremind.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mediremind.app.data.preferences.SettingsPreferences
import com.mediremind.app.data.repository.MediRemindRepository
import com.mediremind.app.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val notificationsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val historyCount: Int = 0,
    val canScheduleExactAlarms: Boolean = true,
    val statusMessage: String? = null
)

class SettingsViewModel(
    private val repository: MediRemindRepository,
    private val settingsPreferences: SettingsPreferences,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val exactAlarmGranted = MutableStateFlow(reminderScheduler.canScheduleExactAlarms())
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsPreferences.notificationsEnabled,
        settingsPreferences.soundEnabled,
        settingsPreferences.vibrationEnabled,
        repository.observeAllHistory(),
        exactAlarmGranted,
        statusMessage
    ) { values ->
        val notifEnabled = values[0] as Boolean
        val sound = values[1] as Boolean
        val vibration = values[2] as Boolean
        @Suppress("UNCHECKED_CAST")
        val history = values[3] as List<*>
        val exact = values[4] as Boolean
        val msg = values[5] as String?

        SettingsUiState(
            notificationsEnabled = notifEnabled,
            soundEnabled = sound,
            vibrationEnabled = vibration,
            historyCount = history.size,
            canScheduleExactAlarms = exact,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(
            canScheduleExactAlarms = reminderScheduler.canScheduleExactAlarms()
        )
    )

    fun refreshExactAlarmState() {
        val canSchedule = reminderScheduler.canScheduleExactAlarms()
        exactAlarmGranted.value = canSchedule
        if (canSchedule && settingsPreferences.notificationsEnabled.value) {
            viewModelScope.launch {
                repository.rescheduleAllActiveReminders()
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        settingsPreferences.setNotificationsEnabled(enabled)
        viewModelScope.launch {
            if (enabled) {
                repository.rescheduleAllActiveReminders()
                statusMessage.value = "Medicine reminders enabled and rescheduled"
            } else {
                repository.cancelAllReminders()
                statusMessage.value = "Medicine reminders paused"
            }
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        settingsPreferences.setSoundEnabled(enabled)
    }

    fun setVibrationEnabled(enabled: Boolean) {
        settingsPreferences.setVibrationEnabled(enabled)
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            statusMessage.value = "Medicine history cleared"
        }
    }

    fun setStatusMessage(message: String) {
        statusMessage.value = message
    }

    fun consumeStatusMessage() {
        statusMessage.value = null
    }
}
