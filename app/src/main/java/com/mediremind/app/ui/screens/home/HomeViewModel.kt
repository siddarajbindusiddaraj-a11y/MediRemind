package com.mediremind.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mediremind.app.data.local.HistoryStatus
import com.mediremind.app.data.local.MedicineEntity
import com.mediremind.app.data.repository.MediRemindRepository
import com.mediremind.app.domain.ScheduleCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class TodayReminderItem(
    val medicine: MedicineEntity,
    val todayStatus: HistoryStatus?,
    val isDueOrPassed: Boolean
)

data class HomeUiState(
    val todayDateFormatted: String = ScheduleCalculator.formatFullTodayDate(LocalDate.now()),
    val totalMedicinesCount: Int = 0,
    val scheduledTodayCount: Int = 0,
    val takenCount: Int = 0,
    val skippedCount: Int = 0,
    val pendingCount: Int = 0,
    val upcomingReminders: List<TodayReminderItem> = emptyList(),
    val completedTodayReminders: List<TodayReminderItem> = emptyList()
)

class HomeViewModel(
    private val repository: MediRemindRepository,
    private val dateProvider: () -> LocalDate = { LocalDate.now() },
    private val timeProvider: () -> LocalTime = { LocalTime.now() }
) : ViewModel() {

    private val today = dateProvider()

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeAllMedicines(),
        repository.observeHistoryForDate(today)
    ) { medicines, todayHistory ->
        val currentDate = dateProvider()
        val currentTime = timeProvider()
        val statusByMedicineId = todayHistory.associateBy({ it.medicineId }, { it.status })

        val scheduledToday = medicines
            .filter { ScheduleCalculator.isScheduledOnDate(it, currentDate) }
            .sortedWith(compareBy({ it.reminderHour }, { it.reminderMinute }, { it.name }))

        val reminderItems = scheduledToday.map { medicine ->
            val reminderTime = LocalTime.of(
                medicine.reminderHour.coerceIn(0, 23),
                medicine.reminderMinute.coerceIn(0, 59)
            )
            TodayReminderItem(
                medicine = medicine,
                todayStatus = statusByMedicineId[medicine.id],
                isDueOrPassed = !reminderTime.isAfter(currentTime)
            )
        }

        val upcoming = reminderItems.filter { it.todayStatus == null }
        val completed = reminderItems.filter { it.todayStatus != null }
        val takenCount = reminderItems.count { it.todayStatus == HistoryStatus.TAKEN }
        val skippedCount = reminderItems.count { it.todayStatus == HistoryStatus.SKIPPED }

        HomeUiState(
            todayDateFormatted = ScheduleCalculator.formatFullTodayDate(currentDate),
            totalMedicinesCount = medicines.size,
            scheduledTodayCount = scheduledToday.size,
            takenCount = takenCount,
            skippedCount = skippedCount,
            pendingCount = upcoming.size,
            upcomingReminders = upcoming,
            completedTodayReminders = completed
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(todayDateFormatted = ScheduleCalculator.formatFullTodayDate(today))
    )

    fun markMedicineStatus(medicine: MedicineEntity, status: HistoryStatus) {
        viewModelScope.launch {
            repository.markDoseStatus(medicine, dateProvider(), status)
        }
    }
}
