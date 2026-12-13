package ir.vaziri.noobatyar.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

object ShiftReminderPlanner {
    data class Reminder(
        val kind: String,
        val scheduledAt: LocalDateTime,
        val shiftStart: String
    )

    fun datesToCancel(previouslyScheduled: Set<String>, currentSchedule: Set<String>): Set<String> =
        previouslyScheduled - currentSchedule

    fun plan(
        date: LocalDate,
        startTime: String,
        endTime: String?,
        remindersEnabled: Boolean,
        beforeEnabled: Boolean,
        beforeMinutes: Int,
        startEnabled: Boolean,
        endEnabled: Boolean,
        endMinutesAfter: Int,
        missingClockInReminderEnabled: Boolean = false,
        missingClockInGraceMinutes: Int = 15
    ): List<Reminder> {
        if (!remindersEnabled) return emptyList()
        val start = runCatching { LocalTime.parse(startTime) }.getOrNull() ?: return emptyList()
        val end = endTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
        val result = mutableListOf<Reminder>()

        if (beforeEnabled) {
            result += Reminder(
                kind = "shift_before",
                scheduledAt = date.atTime(start).minusMinutes(beforeMinutes.coerceIn(5, 180).toLong()),
                shiftStart = start.toString()
            )
        }
        if (startEnabled) {
            result += Reminder("shift_start", date.atTime(start), start.toString())
        }
        if (missingClockInReminderEnabled) {
            result += Reminder(
                kind = "clock_in_nudge",
                scheduledAt = date.atTime(start).plusMinutes(missingClockInGraceMinutes.coerceIn(5, 180).toLong()),
                shiftStart = start.toString()
            )
        }
        if (endEnabled && end != null) {
            val endDate = if (end <= start) date.plusDays(1) else date
            result += Reminder(
                kind = "shift_end",
                scheduledAt = endDate.atTime(end).plusMinutes(endMinutesAfter.coerceIn(0, 180).toLong()),
                shiftStart = start.toString()
            )
        }
        return result
    }
}
