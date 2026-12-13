package com.mediremind.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for taken/skipped medicine history records.
 */
@Dao
interface HistoryDao {
    @Query("SELECT * FROM medicine_history ORDER BY recordedAtMillis DESC, id DESC")
    fun observeAllHistory(): Flow<List<MedicineHistoryEntity>>

    @Query("SELECT * FROM medicine_history WHERE scheduledDateEpochDay = :epochDay ORDER BY recordedAtMillis DESC")
    fun observeHistoryForDate(epochDay: Long): Flow<List<MedicineHistoryEntity>>

    @Query(
        "SELECT * FROM medicine_history WHERE medicineId = :medicineId AND scheduledDateEpochDay = :epochDay LIMIT 1"
    )
    suspend fun getByMedicineAndDate(medicineId: Long, epochDay: Long): MedicineHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(record: MedicineHistoryEntity): Long

    @Update
    suspend fun updateHistory(record: MedicineHistoryEntity)

    @Query("DELETE FROM medicine_history")
    suspend fun clearAllHistory()
}
