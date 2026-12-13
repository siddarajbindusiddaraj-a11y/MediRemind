package com.mediremind.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Persistent Room database for MediRemind medicines and adherence history.
 */
@Database(
    entities = [MedicineEntity::class, MedicineHistoryEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(MediRemindConverters::class)
abstract class MediRemindDatabase : RoomDatabase() {
    abstract fun medicineDao(): MedicineDao
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var instance: MediRemindDatabase? = null

        fun getInstance(context: Context): MediRemindDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MediRemindDatabase::class.java,
                    "mediremind_database"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
