package com.mediremind.app.ui

import com.mediremind.app.data.local.HistoryStatus
import com.mediremind.app.data.local.MedicineEntity
import com.mediremind.app.data.repository.FakeAlarmScheduler
import com.mediremind.app.data.repository.FakeHistoryDao
import com.mediremind.app.data.repository.FakeMedicineDao
import com.mediremind.app.data.repository.MediRemindRepository
import com.mediremind.app.ui.screens.addedit.AddEditMedicineViewModel
import com.mediremind.app.ui.screens.history.HistoryFilter
import com.mediremind.app.ui.screens.history.HistoryViewModel
import com.mediremind.app.ui.screens.home.HomeViewModel
import com.mediremind.app.ui.screens.medicines.MedicinesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelFeaturesTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: MediRemindRepository
    private val fixedDate = LocalDate.of(2026, 12, 13)
    private val fixedTime = LocalTime.of(10, 0)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = MediRemindRepository(
            FakeMedicineDao(),
            FakeHistoryDao(),
            FakeAlarmScheduler()
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `AddEditMedicineViewModel validates blank inputs and saves valid medicine`() = runTest {
        val vm = AddEditMedicineViewModel(repository, existingMedicineId = null)
        vm.saveMedicine()
        advanceUntilIdle()

        assertNotNull(vm.uiState.value.nameError)
        assertNotNull(vm.uiState.value.dosageError)
        assertFalse(vm.uiState.value.savedSuccessfully)

        vm.onNameChange("Ibuprofen")
        vm.onDosageChange("400 mg")
        vm.onTimeSelected(9, 15)
        vm.saveMedicine()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.savedSuccessfully)
    }

    @Test
    fun `HomeViewModel MedicinesViewModel and HistoryViewModel stay in sync`() = runTest {
        val med1 = MedicineEntity(
            name = "Amoxicillin",
            dosage = "500 mg",
            startDateEpochDay = fixedDate.toEpochDay(),
            endDateEpochDay = fixedDate.plusDays(7).toEpochDay(),
            reminderHour = 8,
            reminderMinute = 0,
            isDaily = true,
            weekdaysCsv = ""
        )
        val med2 = med1.copy(name = "Vitamin C", dosage = "1 tablet", reminderHour = 14)
        val id1 = repository.saveMedicine(med1)
        val id2 = repository.saveMedicine(med2)

        val homeVm = HomeViewModel(repository, { fixedDate }, { fixedTime })
        val medsVm = MedicinesViewModel(repository, { fixedDate })
        val historyVm = HistoryViewModel(repository)

        val job1 = launch { homeVm.uiState.collect() }
        val job2 = launch { medsVm.uiState.collect() }
        val job3 = launch { historyVm.uiState.collect() }

        advanceUntilIdle()
        assertEquals(2, homeVm.uiState.value.totalMedicinesCount)
        assertEquals(2, homeVm.uiState.value.pendingCount)
        assertEquals(0, homeVm.uiState.value.takenCount)

        homeVm.markMedicineStatus(med1.copy(id = id1), HistoryStatus.TAKEN)
        medsVm.markStatus(med2.copy(id = id2), HistoryStatus.SKIPPED)
        advanceUntilIdle()

        assertEquals(1, homeVm.uiState.value.takenCount)
        assertEquals(1, homeVm.uiState.value.skippedCount)
        assertEquals(0, homeVm.uiState.value.pendingCount)

        assertEquals(2, historyVm.uiState.value.totalCount)
        historyVm.updateFilter(HistoryFilter.TAKEN)
        advanceUntilIdle()
        assertEquals(1, historyVm.uiState.value.records.size)
        assertEquals("Amoxicillin", historyVm.uiState.value.records.first().medicineName)

        medsVm.updateSearchQuery("Vitamin")
        advanceUntilIdle()
        assertEquals(1, medsVm.uiState.value.medicines.size)
        assertEquals("Vitamin C", medsVm.uiState.value.medicines.first().medicine.name)

        job1.cancel()
        job2.cancel()
        job3.cancel()
    }
}
