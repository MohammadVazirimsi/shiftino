package ir.vaziri.noobatyar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class JalaliDateTest {
    @Test fun azar1405StartsOnSundayNovember22() {
        val date = JalaliDate(1405, 9, 1)
        assertEquals(LocalDate.of(2026, 11, 22), date.toGregorian())
        assertEquals(DayOfWeek.SUNDAY, date.dayOfWeek())
    }

    @Test fun gregorianAndJalaliConversionAreInverseForAzar() {
        val expected = JalaliDate(1405, 9, 1)
        assertEquals(expected, JalaliDate.fromGregorian(expected.toGregorian()))
        assertEquals(expected, JalaliDate.fromGregorian(LocalDate.of(2026, 11, 22)))
    }

    @Test fun leapYearsUseIranianCalendarBreaks() {
        assertTrue(JalaliDate.isLeapYear(1403))
        assertFalse(JalaliDate.isLeapYear(1405))
        assertEquals(29, JalaliDate.monthLength(1405, 12))
        assertEquals(30, JalaliDate.monthLength(1403, 12))
    }
}
