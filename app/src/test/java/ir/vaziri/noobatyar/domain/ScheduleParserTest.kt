package ir.vaziri.noobatyar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream

class ScheduleParserTest {

    @Test
    fun testParseCsvRowsWithShiftsAndOffDays() {
        val csvData = """
            1405/09/01, 17:00, 01:00, شیفت کاری
            1405/09/02, 09:00, 17:00, شیفت صبح
            1405/09/03, تعطیل
        """.trimIndent()

        val shifts = ScheduleParser.parseCsv(ByteArrayInputStream(csvData.toByteArray()))

        assertEquals(3, shifts.size)
        assertEquals("1405/09/01", shifts[0].jalaliDate)
        assertEquals("17:00", shifts[0].startTime)
        assertEquals("01:00", shifts[0].endTime)
        assertEquals(false, shifts[0].isOff)

        assertEquals("1405/09/02", shifts[1].jalaliDate)
        assertEquals("09:00", shifts[1].startTime)
        assertEquals("17:00", shifts[1].endTime)
        assertEquals(false, shifts[1].isOff)

        assertEquals("1405/09/03", shifts[2].jalaliDate)
        assertTrue(shifts[2].isOff)
    }

    @Test
    fun testMultiColumnSheetNameMatchingWithArabicAndPersianVariants() {
        val csvData = """
            تاریخ, علي رضايي, رضا احمدي
            1405/09/01, صبح, شب
            1405/09/02, تعطیل, صبح
            1405/09/03, عصر, تعطیل
        """.trimIndent()

        val aliShifts = ScheduleParser.parseCsv(ByteArrayInputStream(csvData.toByteArray()), userName = "علی رضایی")
        assertEquals(3, aliShifts.size)
        assertEquals("1405/09/01", aliShifts[0].jalaliDate)
        assertEquals("08:00", aliShifts[0].startTime)
        assertEquals(false, aliShifts[0].isOff)

        assertEquals("1405/09/02", aliShifts[1].jalaliDate)
        assertTrue(aliShifts[1].isOff)

        val rezaShifts = ScheduleParser.parseCsv(ByteArrayInputStream(csvData.toByteArray()), userName = "رضا احمدی")
        assertEquals(3, rezaShifts.size)
        assertEquals("23:00", rezaShifts[0].startTime)
        assertEquals(false, rezaShifts[0].isOff)
    }

    @Test
    fun testGoogleSheetsUrlTransformation() {
        val editUrl = "https://docs.google.com/spreadsheets/d/1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms/edit#gid=12345"
        val csvUrl = ScheduleParser.transformToCsvUrl(editUrl)
        assertEquals("https://docs.google.com/spreadsheets/d/1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms/export?format=csv&gid=12345", csvUrl)

        val pubUrl = "https://docs.google.com/spreadsheets/d/1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms/pubhtml?gid=6789"
        val pubCsvUrl = ScheduleParser.transformToCsvUrl(pubUrl)
        assertEquals("https://docs.google.com/spreadsheets/d/1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms/pub?output=csv&gid=6789", pubCsvUrl)
    }

    @Test
    fun testUserSpecificGoogleSheetUrl() {
        val rawUrl = "https://docs.google.com/spreadsheets/d/10xzr3jBo2YFeqd1n8vgL2VAo7EB3kxp8StfRGum2h-c/edit?gid=1995552940#gid=1995552940"
        val csvUrl = ScheduleParser.transformToCsvUrl(rawUrl)
        assertEquals("https://docs.google.com/spreadsheets/d/10xzr3jBo2YFeqd1n8vgL2VAo7EB3kxp8StfRGum2h-c/export?format=csv&gid=1995552940", csvUrl)

        runCatching {
            val shifts = ScheduleParser.parseFromUrl(rawUrl, userName = "محمد وزیری")
            println("Online Google Sheet fetched shifts count: ${shifts.size}")
        }
    }

    @Test
    fun testParseActualUserExcelFileInDownloads() {
        val file = File("C:/Users/Mohammadvaziri73/Downloads/ساعات کاری شب .xlsx")
        if (file.exists()) {
            println("Testing file: ${file.name}")
            val shifts = ScheduleParser.parseStream(FileInputStream(file), userName = "محمد وزیری")
            println("RESULT shifts count: ${shifts.size}")
            shifts.forEachIndexed { i, s ->
                println("shift[$i]: date=${s.jalaliDate}, off=${s.isOff}, start=${s.startTime}, end=${s.endTime}, label=${s.label}")
            }
        }
    }
}
