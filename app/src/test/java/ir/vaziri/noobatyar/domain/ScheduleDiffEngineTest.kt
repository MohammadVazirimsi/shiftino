package ir.vaziri.noobatyar.domain

import ir.vaziri.noobatyar.data.ShiftEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class ScheduleDiffEngineTest {

    @Test
    fun testCompareSchedulesDetectsAddedRemovedTimeChangedAndStatusChanged() {
        val oldShifts = listOf(
            ShiftEntity("1405/09/01", "08:00", "16:00", false, "شیفت کاری"),
            ShiftEntity("1405/09/02", "08:00", "16:00", false, "شیفت کاری"),
            ShiftEntity("1405/09/03", null, null, true, "استراحت")
        )

        val newShifts = listOf(
            ShiftEntity("1405/09/01", "17:00", "01:00", false, "شیفت کاری"), // Time changed
            ShiftEntity("1405/09/02", null, null, true, "استراحت"), // Status changed to off
            ShiftEntity("1405/09/04", "08:00", "16:00", false, "شیفت کاری") // Added
            // 1405/09/03 is removed in newShifts
        )

        val diffs = ScheduleDiffEngine.compareSchedules(oldShifts, newShifts)

        assertEquals(4, diffs.size)

        val timeDiff = diffs.first { it.jalaliDate == "1405/09/01" }
        assertEquals(ScheduleChangeType.TIME_CHANGED, timeDiff.changeType)

        val statusDiff = diffs.first { it.jalaliDate == "1405/09/02" }
        assertEquals(ScheduleChangeType.STATUS_CHANGED, statusDiff.changeType)

        val removedDiff = diffs.first { it.jalaliDate == "1405/09/03" }
        assertEquals(ScheduleChangeType.REMOVED, removedDiff.changeType)

        val addedDiff = diffs.first { it.jalaliDate == "1405/09/04" }
        assertEquals(ScheduleChangeType.ADDED, addedDiff.changeType)
    }
}
