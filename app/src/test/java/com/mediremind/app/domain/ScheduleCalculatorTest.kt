package com.mediremind.app.domain

import com.mediremind.app.data.local.MedicineEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ScheduleCalculatorTest {

    private val zone: ZoneId = ZoneId.of("UTC")

    @Test
    fun `daily medicine is scheduled only within start and end dates when active`() {
        val start = LocalDate.of(2026, 12, 10)
        val end = LocalDate.of(2026, 12, 15)
        val medicine = sampleMedicine(start, end, isDaily = true)

        assertFalse(ScheduleCalculator.isScheduledOnDate(medicine, start.minusDays(1)))
        assertTrue(ScheduleCalculator.isScheduledOnDate(medicine, start))
        assertTrue(ScheduleCalculator.isScheduledOnDate(medicine, LocalDate.of(2026, 12, 13)))
        assertTrue(ScheduleCalculator.isScheduledOnDate(medicine, end))
        assertFalse(ScheduleCalculator.isScheduledOnDate(medicine, end.plusDays(1)))
        assertFalse(ScheduleCalculator.isScheduledOnDate(medicine.copy(isActive = false), start))
    }

    @Test
    fun `selected weekdays medicine matches only configured days`() {
        val start = LocalDate.of(2026, 12, 7) // Monday
        val end = LocalDate.of(2026, 12, 20)
        val csv = ScheduleCalculator.formatWeekdaysCsv(
            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        )
        val medicine = sampleMedicine(start, end, isDaily = false, weekdaysCsv = csv)

        assertTrue(ScheduleCalculator.isScheduledOnDate(medicine, LocalDate.of(2026, 12, 7))) // Mon
        assertFalse(ScheduleCalculator.isScheduledOnDate(medicine, LocalDate.of(2026, 12, 8))) // Tue
        assertTrue(ScheduleCalculator.isScheduledOnDate(medicine, LocalDate.of(2026, 12, 9))) // Wed
        assertFalse(ScheduleCalculator.isScheduledOnDate(medicine, LocalDate.of(2026, 12, 10))) // Thu
        assertTrue(ScheduleCalculator.isScheduledOnDate(medicine, LocalDate.of(2026, 12, 11))) // Fri
    }

    @Test
    fun `nextTriggerDateTime returns today if time is in future otherwise next valid day`() {
        val start = LocalDate.of(2026, 12, 7) // Monday
        val end = LocalDate.of(2026, 12, 20)
        val csv = ScheduleCalculator.formatWeekdaysCsv(setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY))
        val medicine = sampleMedicine(
            start = start,
            end = end,
            hour = 9,
            minute = 30,
            isDaily = false,
            weekdaysCsv = csv
        )

        // Monday 08:00 -> Monday 09:30
        val mondayMorning = ZonedDateTime.of(2026, 12, 7, 8, 0, 0, 0, zone)
        val firstTrigger = ScheduleCalculator.nextTriggerDateTime(medicine, mondayMorning)
        assertNotNull(firstTrigger)
        assertEquals(LocalDate.of(2026, 12, 7), firstTrigger!!.toLocalDate())
        assertEquals(9, firstTrigger.hour)
        assertEquals(30, firstTrigger.minute)

        // Monday 10:00 -> Thursday 09:30
        val mondayLate = ZonedDateTime.of(2026, 12, 7, 10, 0, 0, 0, zone)
        val nextTrigger = ScheduleCalculator.nextTriggerDateTime(medicine, mondayLate)
        assertNotNull(nextTrigger)
        assertEquals(LocalDate.of(2026, 12, 10), nextTrigger!!.toLocalDate())
    }

    @Test
    fun `nextTriggerDateTime returns null after end date`() {
        val start = LocalDate.of(2026, 12, 1)
        val end = LocalDate.of(2026, 12, 5)
        val medicine = sampleMedicine(start, end, hour = 8, minute = 0, isDaily = true)

        val afterEnd = ZonedDateTime.of(2026, 12, 5, 8, 1, 0, 0, zone)
        assertNull(ScheduleCalculator.nextTriggerDateTime(medicine, afterEnd))
    }

    private fun sampleMedicine(
        start: LocalDate,
        end: LocalDate,
        hour: Int = 8,
        minute: Int = 0,
        isDaily: Boolean = true,
        weekdaysCsv: String = ""
    ) = MedicineEntity(
        id = 1L,
        name = "Vitamin D3",
        dosage = "1000 IU",
        startDateEpochDay = start.toEpochDay(),
        endDateEpochDay = end.toEpochDay(),
        reminderHour = hour,
        reminderMinute = minute,
        isDaily = isDaily,
        weekdaysCsv = weekdaysCsv,
        isActive = true
    )
}
