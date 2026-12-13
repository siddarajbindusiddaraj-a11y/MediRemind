package com.mediremind.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity storing taken or skipped medicine dose records.
 */
@Entity(
    tableName = "medicine_history",
    indices = [
        Index(value = ["medicineId"]),
        Index(value = ["scheduledDateEpochDay"])
    ]
)
data class MedicineHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val medicineId: Long,
    val medicineName: String,
    val dosage: String,
    val scheduledDateEpochDay: Long,
    val scheduledHour: Int,
    val scheduledMinute: Int,
    val status: HistoryStatus,
    val recordedAtMillis: Long = System.currentTimeMillis()
)
