package ir.vaziri.noobatyar.domain

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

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
}
