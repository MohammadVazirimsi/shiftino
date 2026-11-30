package ir.vaziri.noobatyar.domain

import ir.vaziri.noobatyar.data.AttendanceEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkTimeCalculatorTest {

    @Test
    fun testWorkSessionAndClockInClockOutLogic() {
        val date = "1405/09/01"
        var record = AttendanceEntity(jalaliDate = date, actualStart = "08:05")

        // Clock In recorded at 08:05
        assertEquals("08:05", record.actualStart)
        assertTrue(record.actualEnd.isBlank())

        // Clock Out recorded at 16:15
        record = record.copy(actualEnd = "16:15")
        assertEquals("16:15", record.actualEnd)

        val result = WorkTimeCalculator.calculateWorkSession(
            plannedStart = "08:00",
            plannedEnd = "16:00",
            actualStart = record.actualStart,
            actualEnd = record.actualEnd,
            breakMinutes = 30
        )

        assertNotNull(result)
        // Gross = 490 mins (8h 10m), Net = 460 mins (7h 40m)
        assertEquals(460, result.netWorkMinutes)
    }
}
