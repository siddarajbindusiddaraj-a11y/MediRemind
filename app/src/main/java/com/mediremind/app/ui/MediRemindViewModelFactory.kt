package com.mediremind.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.mediremind.app.AppContainer
import com.mediremind.app.ui.screens.addedit.AddEditMedicineViewModel
import com.mediremind.app.ui.screens.history.HistoryViewModel
import com.mediremind.app.ui.screens.home.HomeViewModel
import com.mediremind.app.ui.screens.medicines.MedicinesViewModel
import com.mediremind.app.ui.screens.settings.SettingsViewModel

/**
 * Shared ViewModel factory wiring MediRemind ViewModels with AppContainer dependencies.
 */
class MediRemindViewModelFactory(
    private val container: AppContainer,
    private val editingMedicineId: Long? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> {
                HomeViewModel(container.repository) as T
            }
            modelClass.isAssignableFrom(MedicinesViewModel::class.java) -> {
                MedicinesViewModel(container.repository) as T
            }
            modelClass.isAssignableFrom(AddEditMedicineViewModel::class.java) -> {
                AddEditMedicineViewModel(container.repository, editingMedicineId) as T
            }
            modelClass.isAssignableFrom(HistoryViewModel::class.java) -> {
                HistoryViewModel(container.repository) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(
                    repository = container.repository,
                    settingsPreferences = container.settingsPreferences,
                    reminderScheduler = container.reminderScheduler
                ) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
