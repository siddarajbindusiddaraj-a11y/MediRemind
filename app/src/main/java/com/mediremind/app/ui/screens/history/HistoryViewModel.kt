package com.mediremind.app.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mediremind.app.data.local.HistoryStatus
import com.mediremind.app.data.local.MedicineHistoryEntity
import com.mediremind.app.data.repository.MediRemindRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class HistoryFilter(val label: String) {
    ALL("All"),
    TAKEN("Taken"),
    SKIPPED("Skipped")
}

data class HistoryUiState(
    val selectedFilter: HistoryFilter = HistoryFilter.ALL,
    val records: List<MedicineHistoryEntity> = emptyList(),
    val totalCount: Int = 0,
    val takenCount: Int = 0,
    val skippedCount: Int = 0
)

class HistoryViewModel(
    repository: MediRemindRepository
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(HistoryFilter.ALL)

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.observeAllHistory(),
        selectedFilter
    ) { allRecords, filter ->
        val filtered = when (filter) {
            HistoryFilter.ALL -> allRecords
            HistoryFilter.TAKEN -> allRecords.filter { it.status == HistoryStatus.TAKEN }
            HistoryFilter.SKIPPED -> allRecords.filter { it.status == HistoryStatus.SKIPPED }
        }
        HistoryUiState(
            selectedFilter = filter,
            records = filtered,
            totalCount = allRecords.size,
            takenCount = allRecords.count { it.status == HistoryStatus.TAKEN },
            skippedCount = allRecords.count { it.status == HistoryStatus.SKIPPED }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun updateFilter(filter: HistoryFilter) {
        selectedFilter.value = filter
    }
}
