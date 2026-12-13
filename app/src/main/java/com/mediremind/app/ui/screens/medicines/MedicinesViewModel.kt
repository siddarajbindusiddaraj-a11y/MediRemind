package com.mediremind.app.ui.screens.medicines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mediremind.app.data.local.HistoryStatus
import com.mediremind.app.data.local.MedicineEntity
import com.mediremind.app.data.repository.MediRemindRepository
import com.mediremind.app.domain.ScheduleCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class MedicineFilter(val label: String) {
    ALL("All"),
    TODAY("Scheduled Today"),
    ACTIVE("Active")
}

data class MedicineWithTodayStatus(
    val medicine: MedicineEntity,
    val todayStatus: HistoryStatus?,
    val isScheduledToday: Boolean
)

data class MedicinesUiState(
    val searchQuery: String = "",
    val selectedFilter: MedicineFilter = MedicineFilter.ALL,
    val medicines: List<MedicineWithTodayStatus> = emptyList(),
    val totalCount: Int = 0
)

class MedicinesViewModel(
    private val repository: MediRemindRepository,
    private val dateProvider: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(MedicineFilter.ALL)

    val uiState: StateFlow<MedicinesUiState> = combine(
        repository.observeAllMedicines(),
        repository.observeHistoryForDate(dateProvider()),
        searchQuery,
        selectedFilter
    ) { allMedicines, todayHistory, query, filter ->
        val today = dateProvider()
        val statusMap = todayHistory.associateBy({ it.medicineId }, { it.status })

        val mapped = allMedicines.map { medicine ->
            MedicineWithTodayStatus(
                medicine = medicine,
                todayStatus = statusMap[medicine.id],
                isScheduledToday = ScheduleCalculator.isScheduledOnDate(medicine, today)
            )
        }

        val filtered = mapped.filter { item ->
            val matchesQuery = query.isBlank() ||
                item.medicine.name.contains(query, ignoreCase = true) ||
                item.medicine.dosage.contains(query, ignoreCase = true)
            val matchesFilter = when (filter) {
                MedicineFilter.ALL -> true
                MedicineFilter.TODAY -> item.isScheduledToday
                MedicineFilter.ACTIVE -> item.medicine.isActive
            }
            matchesQuery && matchesFilter
        }

        MedicinesUiState(
            searchQuery = query,
            selectedFilter = filter,
            medicines = filtered,
            totalCount = allMedicines.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MedicinesUiState()
    )

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun updateFilter(filter: MedicineFilter) {
        selectedFilter.value = filter
    }

    fun markStatus(medicine: MedicineEntity, status: HistoryStatus) {
        viewModelScope.launch {
            repository.markDoseStatus(medicine, dateProvider(), status)
        }
    }

    fun deleteMedicine(medicine: MedicineEntity) {
        viewModelScope.launch {
            repository.deleteMedicine(medicine)
        }
    }
}
