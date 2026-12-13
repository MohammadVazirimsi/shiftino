package ir.vaziri.noobatyar.domain

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ShiftAlarmSchedulerTest {

    @Test
    fun testMalformedDateParsingReturnsNullSafely() {
        val invalidDates = listOf("", "invalid_date", "1405-09-01", "1405/13/01")

        invalidDates.forEach { date ->
            val parsed = runCatching { JalaliDate.parse(date) }.getOrNull()
            assertNull(parsed)
        }

        val validFlexDate = runCatching { JalaliDate.parse("1405/09/01") }.getOrNull()
        assertNotNull(validFlexDate)
    }

    @Test
    fun shiftReminderPlanUsesCustomOffsetsAndHandlesOvernightShifts() {
        val plan = ShiftReminderPlanner.plan(
            date = LocalDate.of(2026, 12, 13),
            startTime = "23:00",
            endTime = "07:00",
            remindersEnabled = true,
            beforeEnabled = true,
            beforeMinutes = 45,
            startEnabled = true,
            endEnabled = true,
            endMinutesAfter = 10,
            missingClockInReminderEnabled = true,
            missingClockInGraceMinutes = 20
        )

        assertEquals(listOf("shift_before", "shift_start", "clock_in_nudge", "shift_end"), plan.map { it.kind })
        assertEquals(LocalDate.of(2026, 12, 13).atTime(22, 15), plan[0].scheduledAt)
        assertEquals(LocalDate.of(2026, 12, 13).atTime(23, 0), plan[1].scheduledAt)
        assertEquals(LocalDate.of(2026, 12, 13).atTime(23, 20), plan[2].scheduledAt)
        assertEquals(LocalDate.of(2026, 12, 14).atTime(7, 10), plan[3].scheduledAt)
    }

    @Test
    fun shiftReminderPlanHonorsDisabledRemindersAndClampsOffsets() {
        val date = LocalDate.of(2026, 12, 13)
        assertEquals(
            emptyList<ShiftReminderPlanner.Reminder>(),
            ShiftReminderPlanner.plan(date, "08:00", "16:00", false, true, 30, true, true, 0)
        )
        val plan = ShiftReminderPlanner.plan(
            date, "08:00", "16:00", true,
            beforeEnabled = true, beforeMinutes = 999,
            startEnabled = false, endEnabled = true, endMinutesAfter = 999
        )
        assertEquals(listOf("shift_before", "shift_end"), plan.map { it.kind })
        assertEquals(date.atTime(5, 0), plan[0].scheduledAt)
        assertEquals(date.atTime(19, 0), plan[1].scheduledAt)
    }

    @Test
    fun removedShiftDatesAreReturnedForStaleAlarmCancellation() {
        assertEquals(
            setOf("1405/09/01", "1405/09/03"),
            ShiftReminderPlanner.datesToCancel(
                previouslyScheduled = setOf("1405/09/01", "1405/09/02", "1405/09/03"),
                currentSchedule = setOf("1405/09/02", "1405/09/04")
            )
        )
        assertEquals(
            emptySet<String>(),
            ShiftReminderPlanner.datesToCancel(setOf("1405/09/01"), setOf("1405/09/01"))
        )
    }
}
