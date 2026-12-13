package com.mediremind.app.data.repository

import com.mediremind.app.data.local.HistoryDao
import com.mediremind.app.data.local.HistoryStatus
import com.mediremind.app.data.local.MedicineDao
import com.mediremind.app.data.local.MedicineEntity
import com.mediremind.app.data.local.MedicineHistoryEntity
import com.mediremind.app.domain.AlarmScheduler
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Single source of truth coordinating Room persistence and AlarmManager reminder scheduling.
 */
class MediRemindRepository(
    private val medicineDao: MedicineDao,
    private val historyDao: HistoryDao,
    private val alarmScheduler: AlarmScheduler
) {
    fun observeAllMedicines(): Flow<List<MedicineEntity>> = medicineDao.observeAllMedicines()

    fun observeAllHistory(): Flow<List<MedicineHistoryEntity>> = historyDao.observeAllHistory()

    fun observeHistoryForDate(date: LocalDate): Flow<List<MedicineHistoryEntity>> =
        historyDao.observeHistoryForDate(date.toEpochDay())

    suspend fun getMedicineById(id: Long): MedicineEntity? = medicineDao.getMedicineById(id)

    suspend fun saveMedicine(medicine: MedicineEntity): Long {
        val savedId = if (medicine.id == 0L) {
            medicineDao.insertMedicine(medicine)
        } else {
            medicineDao.updateMedicine(medicine)
            medicine.id
        }
        val persisted = medicine.copy(id = savedId)
        if (persisted.isActive) {
            alarmScheduler.schedule(persisted)
        } else {
            alarmScheduler.cancel(persisted.id)
        }
        return savedId
    }

    suspend fun deleteMedicine(medicine: MedicineEntity) {
        alarmScheduler.cancel(medicine.id)
        medicineDao.deleteMedicine(medicine)
    }

    suspend fun markDoseStatus(
        medicine: MedicineEntity,
        date: LocalDate,
        status: HistoryStatus
    ) {
        val epochDay = date.toEpochDay()
        val existing = historyDao.getByMedicineAndDate(medicine.id, epochDay)
        val now = System.currentTimeMillis()
        if (existing != null) {
            historyDao.updateHistory(
                existing.copy(
                    medicineName = medicine.name,
                    dosage = medicine.dosage,
                    scheduledHour = medicine.reminderHour,
                    scheduledMinute = medicine.reminderMinute,
                    status = status,
                    recordedAtMillis = now
                )
            )
        } else {
            historyDao.insertHistory(
                MedicineHistoryEntity(
                    medicineId = medicine.id,
                    medicineName = medicine.name,
                    dosage = medicine.dosage,
                    scheduledDateEpochDay = epochDay,
                    scheduledHour = medicine.reminderHour,
                    scheduledMinute = medicine.reminderMinute,
                    status = status,
                    recordedAtMillis = now
                )
            )
        }
    }

    suspend fun markDoseStatusById(
        medicineId: Long,
        date: LocalDate,
        status: HistoryStatus
    ) {
        val medicine = medicineDao.getMedicineById(medicineId) ?: return
        markDoseStatus(medicine, date, status)
    }

    suspend fun clearHistory() {
        historyDao.clearAllHistory()
    }

    suspend fun rescheduleAllActiveReminders() {
        val medicines = medicineDao.getAllMedicinesOnce()
        alarmScheduler.rescheduleAll(medicines)
    }

    suspend fun cancelAllReminders() {
        val medicines = medicineDao.getAllMedicinesOnce()
        alarmScheduler.cancelAll(medicines)
    }
}
