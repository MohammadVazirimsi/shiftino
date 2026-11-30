package ir.vaziri.noobatyar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.Charset

class ScheduleParserImportFixesTest {

    @Test
    fun testMultiPersonFileMissingNameThrowsExceptionWithAvailableNames() {
        val csvData = """
            تاریخ, علی رضایی, رضا احمدی
            1405/09/01, 08:00-16:00, تعطیل
        """.trimIndent()

        try {
            ScheduleParser.parseCsv(ByteArrayInputStream(csvData.toByteArray()), userName = "محمد وزیری")
            assertTrue("Expected exception when user name is missing", false)
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("نام «محمد وزیری» در فایل پیدا نشد") == true)
            assertTrue(e.message?.contains("علی رضایی") == true)
        }
    }

    @Test
    fun testMultiPersonAmbiguousNameThrowsException() {
        val csvData = """
            تاریخ, محمد رضایی, محمد علی
            1405/09/01, 08:00-16:00, تعطیل
        """.trimIndent()

        try {
            ScheduleParser.parseCsv(ByteArrayInputStream(csvData.toByteArray()), userName = "محمد")
            assertTrue("Expected exception for ambiguous name match", false)
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("چند نام مشابه") == true)
        }
    }

    @Test
    fun testWindows1256EncodedCsv() {
        val csvData = """
            1405/09/01, 08:00, 16:00, شیفت کاری
            1405/09/02, تعطیل
        """.trimIndent()

        val windows1256Bytes = csvData.toByteArray(Charset.forName("windows-1256"))
        val shifts = ScheduleParser.parseCsv(ByteArrayInputStream(windows1256Bytes))

        assertEquals(2, shifts.size)
        assertEquals("1405/09/01", shifts[0].jalaliDate)
        assertFalse(shifts[0].isOff)
        assertTrue(shifts[1].isOff)
    }

    @Test
    fun testGregorianDateConversion() {
        val csvData = """
            2026/11/22, 17:00, 01:00, شیفت کاری
        """.trimIndent()

        val shifts = ScheduleParser.parseCsv(ByteArrayInputStream(csvData.toByteArray()))

        assertEquals(1, shifts.size)
        assertEquals("1405/09/01", shifts[0].jalaliDate)
    }

    @Test
    fun testDayNumbersOnlyFallbackYearMonth() {
        val csvData = """
            1, 08:00, 16:00, شیفت کاری
            2, تعطیل
        """.trimIndent()

        val shifts = ScheduleParser.parseCsv(
            ByteArrayInputStream(csvData.toByteArray()),
            fallbackYear = 1405,
            fallbackMonth = 9
        )

        assertEquals(2, shifts.size)
        assertEquals("1405/09/01", shifts[0].jalaliDate)
        assertEquals("1405/09/02", shifts[1].jalaliDate)
    }

    @Test
    fun testTimeRangeFormats() {
        val csvData = """
            1405/09/01, 17-01
            1405/09/02, ۱۷ تا ۰۱
        """.trimIndent()

        val shifts = ScheduleParser.parseCsv(ByteArrayInputStream(csvData.toByteArray()))

        assertEquals(2, shifts.size)
        assertEquals("17:00", shifts[0].startTime)
        assertEquals("01:00", shifts[0].endTime)

        assertEquals("17:00", shifts[1].startTime)
        assertEquals("01:00", shifts[1].endTime)
    }

    @Test
    fun testPdfMagicBytesThrowsException() {
        val pdfBytes = "%PDF-1.4 sample".toByteArray()
        try {
            ScheduleParser.parseStream(ByteArrayInputStream(pdfBytes))
            assertTrue("Expected exception for PDF bytes", false)
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("PDF") == true)
        }
    }

    @Test
    fun testXlsOldMagicBytesThrowsException() {
        val xlsBytes = byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11.toByte(), 0xE0.toByte(), 0, 0, 0, 0)
        try {
            ScheduleParser.parseStream(ByteArrayInputStream(xlsBytes))
            assertTrue("Expected exception for .xls bytes", false)
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains(".xls") == true)
        }
    }

    @Test
    fun testGoogleSheetsPublishToWebUrlTransform() {
        val pubUrl = "https://docs.google.com/spreadsheets/d/e/2PACX-1vSample/pubhtml"
        val transformed = ScheduleParser.transformToCsvUrl(pubUrl)
        assertEquals("https://docs.google.com/spreadsheets/d/e/2PACX-1vSample/pub?output=csv", transformed)
    }
}
