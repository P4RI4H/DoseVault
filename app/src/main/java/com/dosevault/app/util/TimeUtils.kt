package com.dosevault.app.util

import android.content.Context
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.*

data class CycleInfo(
    val cycleNumber: Int,
    val suggestedStartDate: Long,
    val actualStartDate: Long?,
    val activeEndDate: Long?,
    val lastDoseDate: Long?
)

object TimeUtils {
    /**
     * Calculates all cycle sequences for a medication based on start date, weeks on, weeks off, and actual taken logs.
     */
    fun calculateMedicationCycles(med: com.dosevault.app.data.local.Medication, logs: List<com.dosevault.app.data.local.DoseLog>): List<CycleInfo> {
        if (!med.cycleEnabled || med.cycleStartDate == null) return emptyList()

        val weeksOn = if (med.cycleWeeksOn > 0) med.cycleWeeksOn else med.cycleDurationValue
        val weeksOff = med.cycleWeeksOff
        val weeksOnMillis = weeksOn * 7L * 24 * 60 * 60 * 1000L
        val weeksOffMillis = weeksOff * 7L * 24 * 60 * 60 * 1000L

        val takenLogs = logs.filter { it.medicationId == med.id && it.status == "TAKEN" }
            .sortedBy { it.takenTime ?: it.scheduledTime }

        val cycles = mutableListOf<CycleInfo>()
        var currentCycleNum = 1
        var nextSuggestedStart: Long = med.cycleStartDate

        while (true) {
            val suggestedStart = nextSuggestedStart
            val firstLog = takenLogs.firstOrNull { (it.takenTime ?: it.scheduledTime) >= suggestedStart }
            val actualStart = firstLog?.let { it.takenTime ?: it.scheduledTime }

            if (actualStart == null) {
                cycles.add(CycleInfo(currentCycleNum, suggestedStart, null, null, null))
                break
            }

            val activeEnd = actualStart + weeksOnMillis
            val cycleLogs = takenLogs.filter { (it.takenTime ?: it.scheduledTime) >= actualStart }
            val lastLog = cycleLogs.lastOrNull()
            val lastDose = lastLog?.let { it.takenTime ?: it.scheduledTime } ?: (actualStart + weeksOnMillis - 1)

            cycles.add(CycleInfo(currentCycleNum, suggestedStart, actualStart, activeEnd, lastDose))

            if (!med.autoStartCycle) {
                break
            }

            nextSuggestedStart = lastDose + weeksOffMillis
            currentCycleNum++

            val hasMoreLogs = takenLogs.any { (it.takenTime ?: it.scheduledTime) > activeEnd }
            if (!hasMoreLogs && actualStart == suggestedStart && takenLogs.none { (it.takenTime ?: it.scheduledTime) > lastDose }) {
                break
            }
            if (currentCycleNum > 50) break
        }

        if (cycles.isEmpty()) {
            cycles.add(CycleInfo(1, med.cycleStartDate, null, null, null))
        }

        return cycles
    }
    /**
     * Formats a time string in "HH:mm" format (24-hour) to the system's preferred format.
     */
    fun formatTime(context: Context, timeStr: String, prefFormat: String = "SYSTEM"): String {
        if (timeStr.isBlank()) return ""
        return try {
            val parts = timeStr.split(":")
            val hour = parts[0].toInt()
            val minute = parts[1].toInt()

            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
            }

            val is24Hour = when (prefFormat) {
                "12H" -> false
                "24H" -> true
                else -> DateFormat.is24HourFormat(context)
            }
            val pattern = if (is24Hour) "HH:mm" else "h:mm a"
            SimpleDateFormat(pattern, Locale.getDefault()).format(calendar.time)
        } catch (e: Exception) {
            timeStr
        }
    }

    /**
     * Formats a timestamp (Long) to the system's preferred time format.
     */
    fun formatTimestamp(context: Context, timestamp: Long, prefFormat: String = "SYSTEM"): String {
        val is24Hour = when (prefFormat) {
            "12H" -> false
            "24H" -> true
            else -> DateFormat.is24HourFormat(context)
        }
        val pattern = if (is24Hour) "HH:mm" else "h:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestamp))
    }

    /**
     * Calculates the current status of a medication cycle.
     */
    fun getCycleStatus(startDate: Long?, durationValue: Int, durationUnit: String): String? {
        if (startDate == null) return null

        val now = Calendar.getInstance()
        // Reset time parts for date-only comparison if needed, but here we probably want precise or date-based
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val start = Calendar.getInstance().apply {
            timeInMillis = startDate
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val end = Calendar.getInstance().apply {
            timeInMillis = start.timeInMillis
            when (durationUnit) {
                "Days" -> add(Calendar.DAY_OF_YEAR, durationValue - 1)
                "Weeks" -> add(Calendar.DAY_OF_YEAR, (durationValue * 7) - 1)
            }
        }

        if (today.after(end)) return "Cycle Completed"

        if (today.get(Calendar.YEAR) == end.get(Calendar.YEAR) &&
            today.get(Calendar.DAY_OF_YEAR) == end.get(Calendar.DAY_OF_YEAR)) {
            return "Last Dose"
        }

        val lastWeekStart = Calendar.getInstance().apply {
            timeInMillis = end.timeInMillis
            add(Calendar.DAY_OF_YEAR, -6)
        }

        if (!today.before(lastWeekStart)) return "Last Week"

        return null
    }
}
