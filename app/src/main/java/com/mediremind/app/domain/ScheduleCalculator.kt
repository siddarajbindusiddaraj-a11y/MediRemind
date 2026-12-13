package com.mediremind.app.domain

import com.mediremind.app.data.local.MedicineEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Pure Kotlin date, weekday, and reminder trigger calculation helpers.
 */
object ScheduleCalculator {

    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault())
    private val dateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.getDefault())
    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM dd", Locale.getDefault())
    private val fullDateFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.getDefault())
    private val historyTimestampFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy • hh:mm a", Locale.getDefault())

    fun parseWeekdays(csv: String): Set<DayOfWeek> {
        if (csv.isBlank()) return emptySet()
        return csv.split(",")
            .mapNotNull { token -> token.trim().toIntOrNull() }
            .mapNotNull { value -> DayOfWeek.entries.firstOrNull { it.value == value } }
            .toSet()
    }

    fun formatWeekdaysCsv(days: Set<DayOfWeek>): String {
        return days.sortedBy { it.value }.joinToString(",") { it.value.toString() }
    }

    fun isScheduledOnDate(medicine: MedicineEntity, date: LocalDate): Boolean {
        if (!medicine.isActive) return false
        val startDate = LocalDate.ofEpochDay(medicine.startDateEpochDay)
        val endDate = LocalDate.ofEpochDay(medicine.endDateEpochDay)
        if (endDate.isBefore(startDate)) return false
        if (date.isBefore(startDate) || date.isAfter(endDate)) return false

        if (medicine.isDaily) return true
        val selectedDays = parseWeekdays(medicine.weekdaysCsv)
        return date.dayOfWeek in selectedDays
    }

    /**
     * Finds the next alarm trigger strictly after [fromDateTime] within the medicine's date range.
     */
    fun nextTriggerDateTime(
        medicine: MedicineEntity,
        fromDateTime: ZonedDateTime
    ): ZonedDateTime? {
        if (!medicine.isActive) return null
        val startDate = LocalDate.ofEpochDay(medicine.startDateEpochDay)
        val endDate = LocalDate.ofEpochDay(medicine.endDateEpochDay)
        if (endDate.isBefore(startDate)) return null

        val selectedDays = if (medicine.isDaily) emptySet() else parseWeekdays(medicine.weekdaysCsv)
        if (!medicine.isDaily && selectedDays.isEmpty()) return null

        val reminderTime = LocalTime.of(
            medicine.reminderHour.coerceIn(0, 23),
            medicine.reminderMinute.coerceIn(0, 59)
        )
        val fromDate = fromDateTime.toLocalDate()
        val searchStart = if (fromDate.isAfter(startDate)) fromDate else startDate
        if (searchStart.isAfter(endDate)) return null

        // Seven consecutive days guarantees hitting any selected DayOfWeek if range permits.
        val maxSearchDate = minOfDate(endDate, searchStart.plusDays(14))
        var candidateDate = searchStart
        while (!candidateDate.isAfter(maxSearchDate)) {
            if (medicine.isDaily || candidateDate.dayOfWeek in selectedDays) {
                val candidateDateTime = ZonedDateTime.of(candidateDate, reminderTime, fromDateTime.zone)
                if (candidateDateTime.isAfter(fromDateTime)) {
                    return candidateDateTime
                }
            }
            candidateDate = candidateDate.plusDays(1)
        }
        return null
    }

    private fun minOfDate(a: LocalDate, b: LocalDate): LocalDate = if (a.isBefore(b)) a else b

    fun formatTime(hour: Int, minute: Int): String {
        val time = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        return time.format(timeFormatter)
    }

    fun formatDate(epochDay: Long): String {
        return LocalDate.ofEpochDay(epochDay).format(dateFormatter)
    }

    fun formatShortDate(epochDay: Long): String {
        return LocalDate.ofEpochDay(epochDay).format(shortDateFormatter)
    }

    fun formatFullTodayDate(date: LocalDate = LocalDate.now()): String {
        return date.format(fullDateFormatter)
    }

    fun formatDateTimeMillis(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(millis).atZone(zoneId).format(historyTimestampFormatter)
    }

    fun formatScheduleSummary(medicine: MedicineEntity): String {
        if (medicine.isDaily) return "Daily"
        val days = parseWeekdays(medicine.weekdaysCsv).sortedBy { it.value }
        if (days.isEmpty()) return "No days selected"
        if (days.size == 7) return "Daily"
        return days.joinToString(", ") {
            it.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        }
    }
}
