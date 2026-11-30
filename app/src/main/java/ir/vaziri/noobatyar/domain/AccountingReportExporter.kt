package ir.vaziri.noobatyar.domain

import ir.vaziri.noobatyar.data.AttendanceEntity
import ir.vaziri.noobatyar.data.AttendanceEventEntity
import ir.vaziri.noobatyar.data.ShiftEntity
import ir.vaziri.noobatyar.data.UserPreferences
import ir.vaziri.noobatyar.ui.formatHoursMinutes
import ir.vaziri.noobatyar.ui.formatTomanFromRial
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object AccountingReportExporter {

    fun generateCsvReport(
        preferences: UserPreferences,
        shifts: List<ShiftEntity>,
        attendance: List<AttendanceEntity>,
        year: Int,
        month: Int,
        attendanceEvents: List<AttendanceEventEntity> = emptyList()
    ): String {
        val monthPattern = "%04d/%02d/".format(year, month)
        val monthShifts = shifts.filter { it.jalaliDate.startsWith(monthPattern) }
        val attendanceMap = attendance.associateBy { it.jalaliDate }
        val eventsMap = attendanceEvents.associateBy { it.jalaliDate }

        val totalOvertimeMins = attendance.sumOf { rec ->
            val shift = monthShifts.find { it.jalaliDate == rec.jalaliDate }
            val manualOt = rec.approvedOvertimeMinutes.toLong()
            if (rec.actualStart.isNotBlank() && rec.actualEnd.isNotBlank() && shift != null && !shift.isOff) {
                val plannedEnd = shift.endTime ?: "16:00"
                val actualEnd = rec.actualEnd
                val extraMins = runCatching { PayrollCalculator.durationMinutes(plannedEnd, actualEnd).toLong() }.getOrDefault(0L)
                maxOf(manualOt, extraMins.coerceAtLeast(0L))
            } else manualOt
        }

        val totalNightMins = if (preferences.nightPremiumEligible) attendance.sumOf {
            if (it.actualStart.isNotBlank() && it.actualEnd.isNotBlank()) {
                PayrollCalculator.nightMinutes(it.actualStart, it.actualEnd).toLong()
            } else 0L
        } else 0L

        val payroll = PayrollCalculator.calculate(
            PayrollInput(
                monthlyOrdinaryWageRial = preferences.monthlyBaseWageRial,
                approvedOvertimeMinutes = totalOvertimeMins,
                eligibleNightMinutes = totalNightMins,
                hourlyDivisor = preferences.hourlyDivisor,
                overtimeMultiplier = java.math.BigDecimal.valueOf(preferences.overtimeMultiplier),
                includeHousingAllowance = preferences.includeHousingAllowance,
                housingAllowanceRial = preferences.housingAllowanceRial,
                includeFoodAllowance = preferences.includeFoodAllowance,
                foodAllowanceRial = preferences.foodAllowanceRial,
                isMarried = preferences.isMarried,
                maritalAllowanceRial = preferences.maritalAllowanceRial,
                hasChildren = preferences.hasChildren,
                childrenCount = preferences.childrenCount,
                childAllowancePerChildRial = preferences.childAllowancePerChildRial,
                dailySeniorityRial = preferences.dailySeniorityRial,
                shiftAllowanceType = preferences.shiftAllowanceType,
                deductInsurance = preferences.deductInsurance,
                deductTax = preferences.deductTax
            )
        )

        val sb = StringBuilder()
        sb.appendLine("گزارش جامع کارکرد و کارکرد مالی واحد حسابداری — شیفتینو")
        sb.appendLine("نام کارمند: ${preferences.displayName}")
        sb.appendLine("دوره گزارش: سال $year ماه $month")
        sb.appendLine("--------------------------------------------------")
        sb.appendLine("تاریخ,شیفت برنامه‌ریزی,ورود واقعی,خروج واقعی,کارکرد خالص,اضافه‌کاری,شهر و آدرس GPS,لینک نقشه گوگل مپ,وضعیت")

        monthShifts.forEach { shift ->
            val record = attendanceMap[shift.jalaliDate]
            val event = eventsMap[shift.jalaliDate]
            val status = if (shift.isOff) "تعطیل/استراحت" else if (record?.actualStart?.isNotBlank() == true) "حضور ثبت‌شده" else "ثبت نشده"
            val planned = if (shift.isOff) "استراحت" else "${shift.startTime ?: "08:00"}-${shift.endTime ?: "16:00"}"
            val actStart = record?.actualStart?.ifBlank { "—" } ?: "—"
            val actEnd = record?.actualEnd?.ifBlank { "—" } ?: "—"

            val plannedNetMins = if (shift.startTime?.isNotBlank() == true && shift.endTime?.isNotBlank() == true) {
                runCatching { PayrollCalculator.durationMinutes(shift.startTime, shift.endTime) }.getOrDefault(480)
            } else 480

            val netMins = if (record?.actualStart?.isNotBlank() == true && record.actualEnd.isNotBlank()) {
                (PayrollCalculator.durationMinutes(record.actualStart, record.actualEnd) - record.breakMinutes).coerceAtLeast(0)
            } else 0

            val manualOt = record?.approvedOvertimeMinutes ?: 0
            val autoOt = if (netMins > plannedNetMins) (netMins - plannedNetMins) else 0
            val finalOt = maxOf(manualOt, autoOt)

            val gpsLoc = if (event?.latitude != null) "${event.cityName} - ${event.address.ifBlank { "ثبت شده با GPS" }}" else "بدون GPS"
            val mapsUrl = event?.googleMapsUrl?.ifBlank { "—" } ?: "—"

            sb.appendLine("${shift.jalaliDate},$planned,$actStart,$actEnd,${formatHoursMinutes(netMins)},${formatHoursMinutes(finalOt)},\"$gpsLoc\",\"$mapsUrl\",$status")
        }

        sb.appendLine("--------------------------------------------------")
        sb.appendLine("خلاصه محاسبات مالی (ریال و تومان):")
        sb.appendLine("حقوق پایه: ${formatTomanFromRial(preferences.monthlyBaseWageRial)}")
        sb.appendLine("حق مسکن: ${formatTomanFromRial(payroll.housingAllowanceRial)}")
        sb.appendLine("بن خواروبار: ${formatTomanFromRial(payroll.foodAllowanceRial)}")
        sb.appendLine("حق همسر (عائله‌مندی): ${formatTomanFromRial(payroll.maritalAllowanceRial)}")
        sb.appendLine("حق اولاد: ${formatTomanFromRial(payroll.childAllowanceRial)}")
        sb.appendLine("اضافه‌کاری (${formatHoursMinutes(totalOvertimeMins.toInt())}): ${formatTomanFromRial(payroll.overtimePayRial)}")
        sb.appendLine("حقوق ناخالص: ${formatTomanFromRial(payroll.grossEstimateRial)}")
        sb.appendLine("کسر بیمه ۷٪: ${formatTomanFromRial(payroll.insuranceDeductionRial)}")
        sb.appendLine("کسر مالیات: ${formatTomanFromRial(payroll.taxDeductionRial)}")
        sb.appendLine("خالص دریافتی نهایی: ${formatTomanFromRial(payroll.netEstimateRial)}")

        return sb.toString()
    }

    fun generateXlsxReportBytes(
        preferences: UserPreferences,
        shifts: List<ShiftEntity>,
        attendance: List<AttendanceEntity>,
        year: Int,
        month: Int,
        attendanceEvents: List<AttendanceEventEntity> = emptyList()
    ): ByteArray {
        val monthPattern = "%04d/%02d/".format(year, month)
        val monthShifts = shifts.filter { it.jalaliDate.startsWith(monthPattern) }
        val attendanceMap = attendance.associateBy { it.jalaliDate }
        val eventsMap = attendanceEvents.associateBy { it.jalaliDate }

        val totalOvertimeMins = attendance.sumOf { rec ->
            val shift = monthShifts.find { it.jalaliDate == rec.jalaliDate }
            val manualOt = rec.approvedOvertimeMinutes.toLong()
            if (rec.actualStart.isNotBlank() && rec.actualEnd.isNotBlank() && shift != null && !shift.isOff) {
                val plannedEnd = shift.endTime ?: "16:00"
                val actualEnd = rec.actualEnd
                val extraMins = runCatching { PayrollCalculator.durationMinutes(plannedEnd, actualEnd).toLong() }.getOrDefault(0L)
                maxOf(manualOt, extraMins.coerceAtLeast(0L))
            } else manualOt
        }

        val totalNightMins = if (preferences.nightPremiumEligible) attendance.sumOf {
            if (it.actualStart.isNotBlank() && it.actualEnd.isNotBlank()) {
                PayrollCalculator.nightMinutes(it.actualStart, it.actualEnd).toLong()
            } else 0L
        } else 0L

        val payroll = PayrollCalculator.calculate(
            PayrollInput(
                monthlyOrdinaryWageRial = preferences.monthlyBaseWageRial,
                approvedOvertimeMinutes = totalOvertimeMins,
                eligibleNightMinutes = totalNightMins,
                hourlyDivisor = preferences.hourlyDivisor,
                overtimeMultiplier = java.math.BigDecimal.valueOf(preferences.overtimeMultiplier),
                includeHousingAllowance = preferences.includeHousingAllowance,
                housingAllowanceRial = preferences.housingAllowanceRial,
                includeFoodAllowance = preferences.includeFoodAllowance,
                foodAllowanceRial = preferences.foodAllowanceRial,
                isMarried = preferences.isMarried,
                maritalAllowanceRial = preferences.maritalAllowanceRial,
                hasChildren = preferences.hasChildren,
                childrenCount = preferences.childrenCount,
                childAllowancePerChildRial = preferences.childAllowancePerChildRial,
                dailySeniorityRial = preferences.dailySeniorityRial,
                shiftAllowanceType = preferences.shiftAllowanceType,
                deductInsurance = preferences.deductInsurance,
                deductTax = preferences.deductTax
            )
        )

        val rows = mutableListOf<List<String>>()
        rows.add(listOf("گزارش جامع کارکرد و کارکرد مالی واحد حسابداری — شیفتینو"))
        rows.add(listOf("نام کارمند: ${preferences.displayName}"))
        rows.add(listOf("دوره گزارش: سال $year ماه $month"))
        rows.add(listOf("--------------------------------------------------"))
        rows.add(listOf("تاریخ", "شیفت برنامه‌ریزی", "ورود واقعی", "خروج واقعی", "کارکرد خالص", "اضافه‌کاری", "شهر و آدرس GPS", "لینک نقشه گوگل مپ", "وضعیت"))

        monthShifts.forEach { shift ->
            val record = attendanceMap[shift.jalaliDate]
            val event = eventsMap[shift.jalaliDate]
            val status = if (shift.isOff) "تعطیل/استراحت" else if (record?.actualStart?.isNotBlank() == true) "حضور ثبت‌شده" else "ثبت نشده"
            val planned = if (shift.isOff) "استراحت" else "${shift.startTime ?: "08:00"}-${shift.endTime ?: "16:00"}"
            val actStart = record?.actualStart?.ifBlank { "—" } ?: "—"
            val actEnd = record?.actualEnd?.ifBlank { "—" } ?: "—"

            val plannedNetMins = if (shift.startTime?.isNotBlank() == true && shift.endTime?.isNotBlank() == true) {
                runCatching { PayrollCalculator.durationMinutes(shift.startTime, shift.endTime) }.getOrDefault(480)
            } else 480

            val netMins = if (record?.actualStart?.isNotBlank() == true && record.actualEnd.isNotBlank()) {
                (PayrollCalculator.durationMinutes(record.actualStart, record.actualEnd) - record.breakMinutes).coerceAtLeast(0)
            } else 0

            val manualOt = record?.approvedOvertimeMinutes ?: 0
            val autoOt = if (netMins > plannedNetMins) (netMins - plannedNetMins) else 0
            val finalOt = maxOf(manualOt, autoOt)

            val gpsLoc = if (event?.latitude != null) "${event.cityName} - ${event.address.ifBlank { "ثبت شده با GPS" }}" else "بدون GPS"
            val mapsUrl = event?.googleMapsUrl?.ifBlank { "—" } ?: "—"

            rows.add(listOf(
                shift.jalaliDate,
                planned,
                actStart,
                actEnd,
                formatHoursMinutes(netMins),
                formatHoursMinutes(finalOt),
                gpsLoc,
                mapsUrl,
                status
            ))
        }

        rows.add(listOf("--------------------------------------------------"))
        rows.add(listOf("خلاصه محاسبات مالی (ریال و تومان):"))
        rows.add(listOf("حقوق پایه: ${formatTomanFromRial(preferences.monthlyBaseWageRial)}"))
        rows.add(listOf("حق مسکن: ${formatTomanFromRial(payroll.housingAllowanceRial)}"))
        rows.add(listOf("بن خواروبار: ${formatTomanFromRial(payroll.foodAllowanceRial)}"))
        rows.add(listOf("حق همسر (عائله‌مندی): ${formatTomanFromRial(payroll.maritalAllowanceRial)}"))
        rows.add(listOf("حق اولاد: ${formatTomanFromRial(payroll.childAllowanceRial)}"))
        rows.add(listOf("اضافه‌کاری (${formatHoursMinutes(totalOvertimeMins.toInt())}): ${formatTomanFromRial(payroll.overtimePayRial)}"))
        rows.add(listOf("حقوق ناخالص: ${formatTomanFromRial(payroll.grossEstimateRial)}"))
        rows.add(listOf("کسر بیمه ۷٪: ${formatTomanFromRial(payroll.insuranceDeductionRial)}"))
        rows.add(listOf("کسر مالیات: ${formatTomanFromRial(payroll.taxDeductionRial)}"))
        rows.add(listOf("خالص دریافتی نهایی: ${formatTomanFromRial(payroll.netEstimateRial)}"))

        val sharedStringsList = mutableListOf<String>()
        val sharedStringsMap = mutableMapOf<String, Int>()

        fun getSharedStringIndex(str: String): Int {
            return sharedStringsMap.getOrPut(str) {
                val idx = sharedStringsList.size
                sharedStringsList.add(str)
                idx
            }
        }

        val sheetXmlBuilder = StringBuilder()
        sheetXmlBuilder.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n")
        sheetXmlBuilder.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">\n<sheetData>\n")

        rows.forEachIndexed { rowIndex, rowTokens ->
            sheetXmlBuilder.append("<row r=\"${rowIndex + 1}\">\n")
            rowTokens.forEachIndexed { colIndex, token ->
                val colLetter = (('A'.code + colIndex).toChar()).toString()
                val cellRef = "$colLetter${rowIndex + 1}"
                val idx = getSharedStringIndex(token)
                sheetXmlBuilder.append("<c r=\"$cellRef\" t=\"s\"><v>$idx</v></c>\n")
            }
            sheetXmlBuilder.append("</row>\n")
        }
        sheetXmlBuilder.append("</sheetData>\n</worksheet>")

        val sharedStringsXmlBuilder = StringBuilder()
        sharedStringsXmlBuilder.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n")
        sharedStringsXmlBuilder.append("<sst xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" count=\"${sharedStringsList.size}\" uniqueCount=\"${sharedStringsList.size}\">\n")
        sharedStringsList.forEach {
            val safeStr = it.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
            sharedStringsXmlBuilder.append("<si><t>$safeStr</t></si>\n")
        }
        sharedStringsXmlBuilder.append("</sst>")

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/sharedStrings.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sharedStrings+xml"/>
</Types>""".trimIndent()

        val relsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""".trimIndent()

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="گزارش حسابداری" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>""".trimIndent()

        val workbookRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/sharedStrings" Target="sharedStrings.xml"/>
</Relationships>""".trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            fun addEntry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            addEntry("[Content_Types].xml", contentTypesXml)
            addEntry("_rels/.rels", relsXml)
            addEntry("xl/workbook.xml", workbookXml)
            addEntry("xl/_rels/workbook.xml.rels", workbookRelsXml)
            addEntry("xl/sharedStrings.xml", sharedStringsXmlBuilder.toString())
            addEntry("xl/worksheets/sheet1.xml", sheetXmlBuilder.toString())
        }

        return baos.toByteArray()
    }
}
