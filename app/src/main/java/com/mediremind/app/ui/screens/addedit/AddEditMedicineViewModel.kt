package com.mediremind.app.ui.screens.addedit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mediremind.app.data.local.MedicineEntity
import com.mediremind.app.data.repository.MediRemindRepository
import com.mediremind.app.domain.ScheduleCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

data class AddEditMedicineUiState(
    val isEditing: Boolean = false,
    val medicineId: Long = 0L,
    val name: String = "",
    val dosage: String = "",
    val startDateEpochDay: Long = LocalDate.now().toEpochDay(),
    val endDateEpochDay: Long = LocalDate.now().plusDays(30).toEpochDay(),
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val isDaily: Boolean = true,
    val selectedWeekdays: Set<DayOfWeek> = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.FRIDAY
    ),
    val isActive: Boolean = true,
    val nameError: String? = null,
    val dosageError: String? = null,
    val dateRangeError: String? = null,
    val weekdaysError: String? = null,
    val isSaving: Boolean = false,
    val savedSuccessfully: Boolean = false
)

class AddEditMedicineViewModel(
    private val repository: MediRemindRepository,
    private val existingMedicineId: Long?
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AddEditMedicineUiState(isEditing = existingMedicineId != null && existingMedicineId > 0L)
    )
    val uiState: StateFlow<AddEditMedicineUiState> = _uiState.asStateFlow()

    init {
        if (existingMedicineId != null && existingMedicineId > 0L) {
            loadExistingMedicine(existingMedicineId)
        }
    }

    private fun loadExistingMedicine(id: Long) {
        viewModelScope.launch {
            val medicine = repository.getMedicineById(id) ?: return@launch
            val parsedDays = ScheduleCalculator.parseWeekdays(medicine.weekdaysCsv)
            _uiState.update {
                it.copy(
                    isEditing = true,
                    medicineId = medicine.id,
                    name = medicine.name,
                    dosage = medicine.dosage,
                    startDateEpochDay = medicine.startDateEpochDay,
                    endDateEpochDay = medicine.endDateEpochDay,
                    reminderHour = medicine.reminderHour,
                    reminderMinute = medicine.reminderMinute,
                    isDaily = medicine.isDaily,
                    selectedWeekdays = if (parsedDays.isNotEmpty()) parsedDays else it.selectedWeekdays,
                    isActive = medicine.isActive
                )
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = null) }
    }

    fun onDosageChange(value: String) {
        _uiState.update { it.copy(dosage = value, dosageError = null) }
    }

    fun onStartDateSelected(epochDay: Long) {
        _uiState.update { state ->
            val adjustedEnd = if (state.endDateEpochDay < epochDay) epochDay else state.endDateEpochDay
            state.copy(
                startDateEpochDay = epochDay,
                endDateEpochDay = adjustedEnd,
                dateRangeError = null
            )
        }
    }

    fun onEndDateSelected(epochDay: Long) {
        _uiState.update { state ->
            val error = if (epochDay < state.startDateEpochDay) {
                "End date cannot be before start date"
            } else {
                null
            }
            state.copy(endDateEpochDay = epochDay, dateRangeError = error)
        }
    }

    fun onTimeSelected(hour: Int, minute: Int) {
        _uiState.update { it.copy(reminderHour = hour, reminderMinute = minute) }
    }

    fun onScheduleModeChanged(isDaily: Boolean) {
        _uiState.update { it.copy(isDaily = isDaily, weekdaysError = null) }
    }

    fun toggleWeekday(day: DayOfWeek) {
        _uiState.update { state ->
            val updated = state.selectedWeekdays.toMutableSet()
            if (day in updated) {
                updated.remove(day)
            } else {
                updated.add(day)
            }
            state.copy(selectedWeekdays = updated, weekdaysError = null)
        }
    }

    fun onActiveChanged(active: Boolean) {
        _uiState.update { it.copy(isActive = active) }
    }

    fun saveMedicine() {
        val current = _uiState.value
        val trimmedName = current.name.trim()
        val trimmedDosage = current.dosage.trim()

        val nameError = if (trimmedName.isEmpty()) "Enter a medicine name" else null
        val dosageError = if (trimmedDosage.isEmpty()) "Enter the dosage (e.g. 500 mg)" else null
        val dateError = if (current.endDateEpochDay < current.startDateEpochDay) {
            "End date must be on or after start date"
        } else {
            null
        }
        val weekdaysError = if (!current.isDaily && current.selectedWeekdays.isEmpty()) {
            "Select at least one weekday"
        } else {
            null
        }

        if (nameError != null || dosageError != null || dateError != null || weekdaysError != null) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    dosageError = dosageError,
                    dateRangeError = dateError,
                    weekdaysError = weekdaysError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val entity = MedicineEntity(
                id = current.medicineId,
                name = trimmedName,
                dosage = trimmedDosage,
                startDateEpochDay = current.startDateEpochDay,
                endDateEpochDay = current.endDateEpochDay,
                reminderHour = current.reminderHour,
                reminderMinute = current.reminderMinute,
                isDaily = current.isDaily,
                weekdaysCsv = if (current.isDaily) {
                    ""
                } else {
                    ScheduleCalculator.formatWeekdaysCsv(current.selectedWeekdays)
                },
                isActive = current.isActive
            )
            repository.saveMedicine(entity)
            _uiState.update { it.copy(isSaving = false, savedSuccessfully = true) }
        }
    }
}
