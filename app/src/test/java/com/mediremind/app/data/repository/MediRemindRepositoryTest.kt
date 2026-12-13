package com.mediremind.app.data.repository

import com.mediremind.app.data.local.HistoryDao
import com.mediremind.app.data.local.HistoryStatus
import com.mediremind.app.data.local.MedicineDao
import com.mediremind.app.data.local.MedicineEntity
import com.mediremind.app.data.local.MedicineHistoryEntity
import com.mediremind.app.domain.AlarmScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class MediRemindRepositoryTest {

    private lateinit var medicineDao: FakeMedicineDao
    private lateinit var historyDao: FakeHistoryDao
    private lateinit var alarmScheduler: FakeAlarmScheduler
    private lateinit var repository: MediRemindRepository

    @Before
    fun setUp() {
        medicineDao = FakeMedicineDao()
        historyDao = FakeHistoryDao()
        alarmScheduler = FakeAlarmScheduler()
        repository = MediRemindRepository(medicineDao, historyDao, alarmScheduler)
    }

    @Test
    fun `save insert update and delete manage Room data and AlarmScheduler`() = runTest {
        val today = LocalDate.of(2026, 12, 13)
        val med = MedicineEntity(
            name = "Metformin",
            dosage = "500 mg",
            startDateEpochDay = today.toEpochDay(),
            endDateEpochDay = today.plusDays(14).toEpochDay(),
            reminderHour = 9,
            reminderMinute = 0,
            isDaily = true,
            weekdaysCsv = ""
        )

        val id = repository.saveMedicine(med)
        assertTrue(id > 0L)
        assertEquals(listOf(id), alarmScheduler.scheduledIds)

        val updated = med.copy(id = id, dosage = "850 mg", reminderHour = 20)
        repository.saveMedicine(updated)
        assertEquals("850 mg", repository.getMedicineById(id)?.dosage)
        assertEquals(listOf(id, id), alarmScheduler.scheduledIds)

        repository.deleteMedicine(updated)
        assertEquals(emptyList<MedicineEntity>(), repository.observeAllMedicines().first())
        assertEquals(listOf(id), alarmScheduler.cancelledIds)
    }

    @Test
    fun `markDoseStatus updates existing daily record and clearHistory wipes all`() = runTest {
        val today = LocalDate.of(2026, 12, 13)
        val med = MedicineEntity(
            id = 1L,
            name = "Aspirin",
            dosage = "75 mg",
            startDateEpochDay = today.toEpochDay(),
            endDateEpochDay = today.plusDays(10).toEpochDay(),
            reminderHour = 8,
            reminderMinute = 0,
            isDaily = true,
            weekdaysCsv = ""
        )
        medicineDao.insertMedicine(med)

        repository.markDoseStatus(med, today, HistoryStatus.SKIPPED)
        var history = repository.observeAllHistory().first()
        assertEquals(1, history.size)
        assertEquals(HistoryStatus.SKIPPED, history.first().status)

        // Updating status on same day should update the existing entry instead of duplicating
        repository.markDoseStatus(med, today, HistoryStatus.TAKEN)
        history = repository.observeAllHistory().first()
        assertEquals(1, history.size)
        assertEquals(HistoryStatus.TAKEN, history.first().status)

        repository.clearHistory()
        assertTrue(repository.observeAllHistory().first().isEmpty())
    }

    @Test
    fun `rescheduleAllActiveReminders and cancelAllReminders delegate properly`() = runTest {
        val today = LocalDate.of(2026, 12, 13)
        val activeMed = MedicineEntity(
            id = 1L,
            name = "ActiveMed",
            dosage = "1 tab",
            startDateEpochDay = today.toEpochDay(),
            endDateEpochDay = today.plusDays(5).toEpochDay(),
            reminderHour = 8,
            reminderMinute = 0,
            isDaily = true,
            weekdaysCsv = "",
            isActive = true
        )
        val pausedMed = activeMed.copy(id = 2L, name = "PausedMed", isActive = false)
        medicineDao.insertMedicine(activeMed)
        medicineDao.insertMedicine(pausedMed)

        repository.rescheduleAllActiveReminders()
        assertEquals(listOf(1L), alarmScheduler.scheduledIds)
        assertEquals(listOf(2L), alarmScheduler.cancelledIds)

        repository.cancelAllReminders()
        assertTrue(alarmScheduler.cancelledIds.containsAll(listOf(1L, 2L)))
    }
}

class FakeMedicineDao : MedicineDao {
    private val items = MutableStateFlow<List<MedicineEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAllMedicines(): Flow<List<MedicineEntity>> = items

    override suspend fun getActiveMedicinesOnce(): List<MedicineEntity> =
        items.value.filter { it.isActive }

    override suspend fun getAllMedicinesOnce(): List<MedicineEntity> = items.value

    override suspend fun getMedicineById(id: Long): MedicineEntity? =
        items.value.firstOrNull { it.id == id }

    override suspend fun insertMedicine(medicine: MedicineEntity): Long {
        val assignedId = if (medicine.id > 0L) medicine.id else nextId++
        val stored = medicine.copy(id = assignedId)
        items.value = items.value.filterNot { it.id == assignedId } + stored
        return assignedId
    }

    override suspend fun updateMedicine(medicine: MedicineEntity) {
        items.value = items.value.map { if (it.id == medicine.id) medicine else it }
    }

    override suspend fun deleteMedicine(medicine: MedicineEntity) {
        items.value = items.value.filterNot { it.id == medicine.id }
    }

    override suspend fun deleteMedicineById(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }
}

class FakeHistoryDao : HistoryDao {
    private val items = MutableStateFlow<List<MedicineHistoryEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAllHistory(): Flow<List<MedicineHistoryEntity>> = items

    override fun observeHistoryForDate(epochDay: Long): Flow<List<MedicineHistoryEntity>> =
        items.map { list -> list.filter { it.scheduledDateEpochDay == epochDay } }

    override suspend fun getByMedicineAndDate(
        medicineId: Long,
        epochDay: Long
    ): MedicineHistoryEntity? =
        items.value.firstOrNull { it.medicineId == medicineId && it.scheduledDateEpochDay == epochDay }

    override suspend fun insertHistory(record: MedicineHistoryEntity): Long {
        val id = if (record.id > 0L) record.id else nextId++
        items.value = listOf(record.copy(id = id)) + items.value
        return id
    }

    override suspend fun updateHistory(record: MedicineHistoryEntity) {
        items.value = items.value.map { if (it.id == record.id) record else it }
    }

    override suspend fun clearAllHistory() {
        items.value = emptyList()
    }
}

class FakeAlarmScheduler : AlarmScheduler {
    val scheduledIds = mutableListOf<Long>()
    val cancelledIds = mutableListOf<Long>()

    override fun schedule(medicine: MedicineEntity) {
        scheduledIds.add(medicine.id)
    }

    override fun cancel(medicineId: Long) {
        cancelledIds.add(medicineId)
    }

    override fun rescheduleAll(medicines: List<MedicineEntity>) {
        medicines.forEach {
            if (it.isActive) schedule(it) else cancel(it.id)
        }
    }

    override fun cancelAll(medicines: List<MedicineEntity>) {
        medicines.forEach { cancel(it.id) }
    }
}
