package com.mediremind.app.data.local

import androidx.room.TypeConverter

/**
 * Room type converters for custom domain enums.
 */
class MediRemindConverters {
    @TypeConverter
    fun fromHistoryStatus(status: HistoryStatus): String = status.name

    @TypeConverter
    fun toHistoryStatus(value: String): HistoryStatus =
        HistoryStatus.entries.firstOrNull { it.name == value } ?: HistoryStatus.SKIPPED
}
