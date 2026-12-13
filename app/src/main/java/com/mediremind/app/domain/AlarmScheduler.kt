package com.mediremind.app.domain

import com.mediremind.app.data.local.MedicineEntity

/**
 * Abstraction over Android AlarmManager scheduling for testability and clean separation.
 */
interface AlarmScheduler {
    fun schedule(medicine: MedicineEntity)
    fun cancel(medicineId: Long)
    fun rescheduleAll(medicines: List<MedicineEntity>)
    fun cancelAll(medicines: List<MedicineEntity>)
}
