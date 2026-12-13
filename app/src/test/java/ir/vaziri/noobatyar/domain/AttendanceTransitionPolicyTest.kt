package ir.vaziri.noobatyar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AttendanceTransitionPolicyTest {
    @Test
    fun firstClockInAndClockOutAfterOpenShiftAreAllowed() {
        assertNull(AttendanceTransitionPolicy.rejectionMessage("CLOCK_IN", null))
        assertNull(AttendanceTransitionPolicy.rejectionMessage("CLOCK_OUT", "CLOCK_IN"))
    }

    @Test
    fun consecutiveClockInsAndClockOutWithoutOpenShiftAreRejected() {
        assertEquals(
            "برای این کارکرد هنوز خروج ثبت نشده است.",
            AttendanceTransitionPolicy.rejectionMessage("CLOCK_IN", "CLOCK_IN")
        )
        assertEquals(
            "برای ثبت خروج، ابتدا باید ورود ثبت شود.",
            AttendanceTransitionPolicy.rejectionMessage("CLOCK_OUT", null)
        )
        assertEquals(
            "برای ثبت خروج، ابتدا باید ورود ثبت شود.",
            AttendanceTransitionPolicy.rejectionMessage("CLOCK_OUT", "CLOCK_OUT")
        )
    }

    @Test
    fun unsupportedEventTypesAreRejected() {
        assertEquals(
            "نوع تردد معتبر نیست.",
            AttendanceTransitionPolicy.rejectionMessage("BREAK_START", "CLOCK_IN")
        )
    }
}
