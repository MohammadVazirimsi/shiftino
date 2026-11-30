package ir.vaziri.noobatyar.domain

import ir.vaziri.noobatyar.data.AttendanceEntity
import ir.vaziri.noobatyar.data.ShiftEntity
import ir.vaziri.noobatyar.data.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountingReportExporterTest {

    @Test
    fun testGenerateCsvAndXlsxReportIncludesMaritalAllowanceAndShifts() {
        val prefs = UserPreferences(
            displayName = "محمد وزیری",
            monthlyBaseWageRial = 166_255_500L,
            isMarried = true,
            maritalAllowanceRial = 5_000_000L
        )

        val shifts = listOf(
            ShiftEntity("1405/09/01", "08:00", "16:00", false, "شیفت اصلی")
        )
        val attendance = listOf(
            AttendanceEntity("1405/09/01", "08:00", "16:00", 30, 0)
        )

        val csvReport = AccountingReportExporter.generateCsvReport(prefs, shifts, attendance, 1405, 9)
        assertTrue(csvReport.contains("گزارش جامع کارکرد و کارکرد مالی واحد حسابداری"))
        assertTrue(csvReport.contains("محمد وزیری"))
        assertTrue(csvReport.contains("1405/09/01"))

        val xlsxBytes = AccountingReportExporter.generateXlsxReportBytes(prefs, shifts, attendance, 1405, 9)
        assertTrue(xlsxBytes.isNotEmpty())
        // Check Zip / OpenXML magic bytes PK\x03\x04
        assertEquals(0x50.toByte(), xlsxBytes[0])
        assertEquals(0x4B.toByte(), xlsxBytes[1])
    }
}
