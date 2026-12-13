package com.mediremind.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a scheduled medicine and its reminder configuration.
 */
@Entity(tableName = "medicines")
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val dosage: String,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long,
    val reminderHour: Int,
    val reminderMinute: Int,
    val isDaily: Boolean,
    val weekdaysCsv: String,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)
