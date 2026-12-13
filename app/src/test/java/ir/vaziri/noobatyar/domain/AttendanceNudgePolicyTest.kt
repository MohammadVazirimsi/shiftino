package ir.vaziri.noobatyar.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AttendanceNudgePolicyTest {
    @Test
    fun remindsWhenNoClockInHasBeenRecorded() {
        assertTrue(AttendanceNudgePolicy.shouldRemind(null, emptyList()))
        assertTrue(AttendanceNudgePolicy.shouldRemind("", listOf("CLOCK_OUT")))
    }

    @Test
    fun doesNotRemindWhenClockInExistsInSummaryOrEventLog() {
        assertFalse(AttendanceNudgePolicy.shouldRemind("08:12", emptyList()))
        assertFalse(AttendanceNudgePolicy.shouldRemind(null, listOf("CLOCK_IN")))
    }
}
