package ir.vaziri.noobatyar.domain

import ir.vaziri.noobatyar.data.ShiftEntity
import ir.vaziri.noobatyar.ui.normalizeTime
import ir.vaziri.noobatyar.ui.toEnglishDigits
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset
import java.time.LocalDate
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

object ScheduleParser {

    fun parseStream(
        inputStream: InputStream,
        userName: String = "",
        fallbackYear: Int = JalaliDate.nowTehran().year,
        fallbackMonth: Int = JalaliDate.nowTehran().month
    ): List<ShiftEntity> {
        return parseStreamWithProgress(inputStream, userName, fallbackYear, fallbackMonth)
    }

    fun parseStreamWithProgress(
        inputStream: InputStream,
        userName: String = "",
        fallbackYear: Int = JalaliDate.nowTehran().year,
        fallbackMonth: Int = JalaliDate.nowTehran().month,
        onProgress: (ImportProgress) -> Unit = {}
    ): List<ShiftEntity> {
        onProgress(ImportProgress(0.05f, message = "در حال خواندن فایل..."))
        val bytes = inputStream.readBytes()
        if (bytes.isEmpty()) return emptyList()

        if (bytes.size >= 4 && bytes[0] == 0x25.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x44.toByte() && bytes[3] == 0x46.toByte()) {
            throw IllegalArgumentException("فایل‌های PDF پشتیبانی نمی‌شوند. لطفاً برنامه کاری را به‌صورت .xlsx یا .csv بارگذاری کنید.")
        }

        if (bytes.size >= 8 && bytes[0] == 0xD0.toByte() && bytes[1] == 0xCF.toByte() && bytes[2] == 0x11.toByte() && bytes[3] == 0xE0.toByte()) {
            throw IllegalArgumentException("فایل‌های قدیمی .xls پشتیبانی نمی‌شوند. لطفاً فایل را به‌صورت اکسل جدید .xlsx یا .csv ذخیره کنید.")
        }

        if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() && bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()) {
            onProgress(ImportProgress(0.2f, message = "در حال تحلیل ساختار اکسل..."))
            val xlsxShifts = parseXlsxWithProgress(ByteArrayInputStream(bytes), userName, fallbackYear, fallbackMonth, onProgress)
            if (xlsxShifts.isNotEmpty()) return xlsxShifts
        }

        onProgress(ImportProgress(0.4f, message = "در حال پردازش داده‌های CSV..."))
        val csvShifts = parseCsv(ByteArrayInputStream(bytes), userName, fallbackYear, fallbackMonth)
        onProgress(ImportProgress(1.0f, message = "تکمیل استخراج داده‌ها"))
        return csvShifts
    }

    fun parseCsv(
        inputStream: InputStream,
        userName: String = "",
        fallbackYear: Int = JalaliDate.nowTehran().year,
        fallbackMonth: Int = JalaliDate.nowTehran().month
    ): List<ShiftEntity> {
        val bytes = inputStream.readBytes()
        if (bytes.isEmpty()) return emptyList()

        var text = try {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
            decoder.decode(java.nio.ByteBuffer.wrap(bytes)).toString()
        } catch (_: Exception) {
            ""
        }

        if (text.isBlank() || isLikelyGarbage(text)) {
            text = try {
                String(bytes, Charset.forName("windows-1256"))
            } catch (_: Exception) {
                String(bytes, Charsets.UTF_16)
            }
        }

        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val delimiter = detectCsvDelimiter(lines.first())
        val matrix = lines.map { parseDelimitedLine(it, delimiter) }
        return parseMatrix(matrix, userName, fallbackYear, fallbackMonth)
    }

    private fun detectCsvDelimiter(line: String): Char {
        val candidates = listOf(',', ';', '\t', '|')
        return candidates.maxByOrNull { delimiter ->
            var quoted = false
            var count = 0
            line.forEach { ch ->
                if (ch == '"') quoted = !quoted
                else if (!quoted && ch == delimiter) count++
            }
            count
        } ?: ','
    }

    private fun parseDelimitedLine(line: String, delimiter: Char): List<String> {
        val values = mutableListOf<String>()
        val current = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            val ch = line[index]
            when {
                ch == '"' && quoted && index + 1 < line.length && line[index + 1] == '"' -> {
                    current.append('"')
                    index++
                }
                ch == '"' -> quoted = !quoted
                ch == delimiter && !quoted -> {
                    values.add(current.toString().trim())
                    current.setLength(0)
                }
                else -> current.append(ch)
            }
            index++
        }
        values.add(current.toString().trim())
        return values
    }

    fun parseXlsx(
        inputStream: InputStream,
        userName: String = "",
        fallbackYear: Int = JalaliDate.nowTehran().year,
        fallbackMonth: Int = JalaliDate.nowTehran().month
    ): List<ShiftEntity> {
        return parseXlsxWithProgress(inputStream, userName, fallbackYear, fallbackMonth)
    }

    fun parseXlsxWithProgress(
        inputStream: InputStream,
        userName: String = "",
        fallbackYear: Int = JalaliDate.nowTehran().year,
        fallbackMonth: Int = JalaliDate.nowTehran().month,
        onProgress: (ImportProgress) -> Unit = {}
    ): List<ShiftEntity> {
        val entriesMap = mutableMapOf<String, ByteArray>()
        try {
            ZipInputStream(inputStream).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && (entry.name == "xl/workbook.xml" || entry.name == "xl/sharedStrings.xml" || entry.name.startsWith("xl/worksheets/sheet"))) {
                        entriesMap[entry.name] = zip.readBytes()
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        } catch (e: Exception) {
            throw IllegalArgumentException("ساختار فایل اکسل معتبر نیست یا فایل ناقص بارگذاری شده است.", e)
        }

        if (entriesMap["xl/workbook.xml"] == null) {
            throw IllegalArgumentException("فایل انتخاب‌شده اکسل استاندارد (.xlsx) نیست.")
        }

        val sharedStrings = entriesMap["xl/sharedStrings.xml"]?.let {
            parseSharedStrings(ByteArrayInputStream(it))
        } ?: emptyList()

        val sheetEntries = entriesMap.keys
            .filter { it.matches(Regex("xl/worksheets/sheet\\d+\\.xml")) }
            .sortedBy { it.substringAfter("sheet").substringBefore(".xml").toIntOrNull() ?: Int.MAX_VALUE }

        if (sheetEntries.isEmpty()) {
            throw IllegalArgumentException("هیچ جدول قابل‌خواندنی در فایل اکسل پیدا نشد.")
        }

        val sheetData = sheetEntries.mapIndexed { index, sheetName ->
            val fraction = 0.2f + (0.5f * (index + 1) / sheetEntries.size)
            onProgress(ImportProgress(fraction, message = "در حال خواندن برگه ${index + 1} از ${sheetEntries.size}..."))
            val rows = entriesMap[sheetName]?.let {
                parseSheetXml(ByteArrayInputStream(it), sharedStrings)
            } ?: emptyList()
            sheetName to rows
        }
        val workbookHasNamedSchedules = sheetData.any { (_, rows) -> rows.any { isScheduleHeaderRow(it) } }

        val allShifts = mutableListOf<ShiftEntity>()
        val allNames = linkedSetOf<String>()
        var anyRows = false
        var lastParseError: IllegalArgumentException? = null

        for ((sheetIndex, pair) in sheetData.withIndex()) {
            val (_, sheetRows) = pair
            val fraction = 0.7f + (0.25f * (sheetIndex + 1) / sheetData.size)
            onProgress(ImportProgress(fraction, message = "در حال استخراج شیفت‌ها (${sheetIndex + 1} از ${sheetData.size})..."))

            if (sheetRows.isNotEmpty()) anyRows = true
            allNames.addAll(extractHeaderNames(sheetRows))

            if (workbookHasNamedSchedules) {
                val hasUserHeader = sheetRows.any { row ->
                    isScheduleHeaderRow(row) && row.any { nameMatchScore(it, userName.normalizePersian()) >= 70 }
                }
                if (!hasUserHeader) continue
            }

            try {
                allShifts.addAll(parseMatrix(sheetRows, userName, fallbackYear, fallbackMonth))
            } catch (e: IllegalArgumentException) {
                lastParseError = e
            }
        }

        onProgress(ImportProgress(1.0f, message = "تکمیل استخراج شیفت‌ها"))

        if (!anyRows) throw IllegalArgumentException("برگه‌های اکسل خالی هستند یا محتوای آن‌ها قابل‌خواندن نیست.")
        if (workbookHasNamedSchedules && userName.isBlank()) {
            throw IllegalArgumentException("این فایل شامل برنامه چند نفر است. نام و نام خانوادگی خود را در تنظیمات وارد کنید. اسامی موجود: ${allNames.take(12).joinToString("، ")}")
        }
        if (allShifts.isEmpty() && lastParseError != null) throw lastParseError!!
        if (allShifts.isEmpty() && userName.isNotBlank() && allNames.isNotEmpty()) {
            throw IllegalArgumentException(
                "نام «$userName» در ستون‌های برنامه کاری پیدا نشد. نام‌های موجود: ${allNames.take(12).joinToString("، ")}"
            )
        }

        if (allShifts.isEmpty()) {
            throw IllegalArgumentException("هیچ شیفتی از فایل اکسل استخراج نشد. وجود ستون تاریخ، ردیف نام و ستون ساعت کاری را بررسی کنید.")
        }

        return allShifts.distinctBy { it.jalaliDate }.sortedBy { it.jalaliDate }
    }

    fun parseFromUrl(
        rawUrl: String,
        userName: String = "",
        fallbackYear: Int = JalaliDate.nowTehran().year,
        fallbackMonth: Int = JalaliDate.nowTehran().month
    ): List<ShiftEntity> {
        return parseFromUrlWithProgress(rawUrl, userName, fallbackYear, fallbackMonth)
    }

    fun parseFromUrlWithProgress(
        rawUrl: String,
        userName: String = "",
        fallbackYear: Int = JalaliDate.nowTehran().year,
        fallbackMonth: Int = JalaliDate.nowTehran().month,
        onProgress: (ImportProgress) -> Unit = {}
    ): List<ShiftEntity> {
        onProgress(ImportProgress(0.1f, message = "در حال اتصال به لینک گوگل شیت..."))
        val formattedUrl = transformToCsvUrl(rawUrl)
        onProgress(ImportProgress(0.3f, message = "در حال دریافت اطلاعات..."))
        val bytes = fetchUrlBytes(formattedUrl)

        val sampleText = String(bytes.take(200).toByteArray(), Charsets.UTF_8).lowercase()
        if (sampleText.contains("<!doctype html") || sampleText.contains("<html")) {
            throw IllegalArgumentException("این شیت خصوصی است. لطفاً در گوگل شیت دسترسی لینک را روی 'Anyone with the link' (عمومی) قرار دهید.")
        }

        return parseStreamWithProgress(ByteArrayInputStream(bytes), userName, fallbackYear, fallbackMonth, onProgress)
    }

    private fun fetchUrlBytes(urlString: String): ByteArray {
        var currentUrl = cleanUrl(urlString)
        var redirects = 0
        while (redirects < 5) {
            val url = URL(currentUrl)
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            conn.requestMethod = "GET"
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
            conn.setRequestProperty("Accept", "*/*")

            val status = conn.responseCode
            if (status in listOf(301, 302, 303, 307, 308)) {
                var newUrl = conn.getHeaderField("Location")
                if (!newUrl.isNullOrBlank()) {
                    if (newUrl.startsWith("/")) {
                        newUrl = "${url.protocol}://${url.host}$newUrl"
                    }
                    currentUrl = newUrl
                    redirects++
                    continue
                }
            }

            if (status in 200..299) {
                return conn.inputStream.use { it.readBytes() }
            } else {
                throw Exception("پاسخ سرور HTTP $status")
            }
        }
        throw Exception("تغییر مسیرهای متوالی سرور (Redirect Overflow)")
    }

    private fun cleanUrl(input: String): String {
        var cleaned = input.trim().replace("\u200E", "").replace("\u200F", "")
        if (!cleaned.startsWith("http://") && !cleaned.startsWith("https://")) {
            cleaned = "https://$cleaned"
        }
        return cleaned
    }

    fun transformToCsvUrl(input: String): String {
        val cleaned = cleanUrl(input)
        if (cleaned.contains("docs.google.com/spreadsheets")) {
            val gid = Regex("[?&#]gid=(\\d+)").find(cleaned)?.groupValues?.get(1)
            if (cleaned.contains("/pubhtml") || cleaned.contains("/pub")) {
                val baseUrl = cleaned.substringBefore("/pub")
                return "$baseUrl/pub?output=csv" + (gid?.let { "&gid=$it" } ?: "")
            }

            val docId = Regex("/d/([a-zA-Z0-9-_]+)").find(cleaned)?.groupValues?.get(1)
            if (docId != null) {
                return "https://docs.google.com/spreadsheets/d/$docId/export?format=csv" +
                    (gid?.let { "&gid=$it" } ?: "")
            }
        }

        if (cleaned.contains("drive.google.com") && !cleaned.contains("/uc?")) {
            val fileId = Regex("/file/d/([a-zA-Z0-9_-]+)").find(cleaned)?.groupValues?.get(1)
                ?: Regex("[?&]id=([a-zA-Z0-9_-]+)").find(cleaned)?.groupValues?.get(1)
            if (fileId != null) return "https://drive.google.com/uc?export=download&id=$fileId"
        }
        return cleaned
    }

    private fun parseMatrix(
        matrix: List<List<String>>,
        userName: String,
        fallbackYear: Int,
        fallbackMonth: Int
    ): List<ShiftEntity> {
        if (matrix.isEmpty()) return emptyList()

        val normalizedUser = userName.normalizePersian()
        val headerRows = matrix.indices.filter { isScheduleHeaderRow(matrix[it]) }

        if (headerRows.isNotEmpty()) {
            if (normalizedUser.isBlank()) {
                val names = headerRows.flatMap { rowIndex ->
                    matrix[rowIndex].filter { isPlausiblePersonName(it) }
                }.distinct()
                throw IllegalArgumentException(
                    "این فایل شامل برنامه چند نفر است. ابتدا نام و نام خانوادگی خود را در تنظیمات وارد کنید. اسامی نمونه: ${names.take(8).joinToString("، ")}"
                )
            }

            val sections = mutableListOf<Triple<Int, Int, Int>>() // header row, name column, date column
            val availableNames = linkedSetOf<String>()

            for (headerIndex in headerRows) {
                val header = matrix[headerIndex]
                val dateColumn = header.indexOfFirst {
                    val n = it.normalizePersian()
                    n.contains("تاریخ") || n == "date"
                }.takeIf { it >= 0 } ?: 0

                val rowMatches = mutableListOf<Pair<Int, String>>()
                for (column in header.indices) {
                    val cell = header[column]
                    if (isPlausiblePersonName(cell)) availableNames.add(cell.trim())
                    val score = nameMatchScore(cell, normalizedUser)
                    if (score > 0) rowMatches.add(column to cell)
                }
                if (rowMatches.isNotEmpty()) {
                    val bestScore = rowMatches.maxOf { nameMatchScore(it.second, normalizedUser) }
                    val bestMatches = rowMatches.filter { nameMatchScore(it.second, normalizedUser) == bestScore }
                    if (bestMatches.map { it.second.normalizePersian() }.distinct().size > 1) {
                        throw IllegalArgumentException(
                            "چند نام مشابه با «$userName» پیدا شد (${bestMatches.joinToString("، ") { it.second.trim() }}). لطفاً نام و نام خانوادگی کامل را وارد کنید."
                        )
                    }
                    bestMatches.forEach { (column, _) ->
                        if (bestScore >= 70) sections.add(Triple(headerIndex, column, dateColumn))
                    }
                }
            }

            if (sections.isEmpty()) {
                val names = availableNames.take(14).joinToString("، ").ifBlank { "نامشخص" }
                throw IllegalArgumentException("نام «$userName» در فایل پیدا نشد. اسامی موجود در جدول‌ها: $names")
            }

            val results = linkedMapOf<String, ShiftEntity>()
            for ((headerIndex, nameColumn, dateColumn) in sections) {
                val nextHeader = headerRows.firstOrNull { it > headerIndex } ?: matrix.size
                for (rowIndex in (headerIndex + 1) until nextHeader) {
                    val row = matrix[rowIndex]
                    if (dateColumn !in row.indices || nameColumn !in row.indices) continue
                    val date = extractDate(row[dateColumn], fallbackYear, fallbackMonth) ?: continue
                    val shiftText = row[nameColumn]
                    val shift = createShiftEntity(date, shiftText) ?: continue
                    results[date] = shift
                }
            }

            if (results.isEmpty()) {
                throw IllegalArgumentException("نام شما پیدا شد، اما برای آن تاریخ و ساعت شیفت معتبری استخراج نشد. قالب تاریخ و ساعت‌های فایل را بررسی کنید.")
            }
            return results.values.sortedBy { it.jalaliDate }
        }

        return matrix.mapNotNull { parseRow(it, fallbackYear, fallbackMonth) }
            .distinctBy { it.jalaliDate }
            .sortedBy { it.jalaliDate }
    }

    private fun isScheduleHeaderRow(row: List<String>): Boolean {
        val hasDateLabel = row.any {
            val n = it.normalizePersian()
            n.contains("تاریخ") || n == "date"
        }
        if (!hasDateLabel) return false
        return row.count { isPlausiblePersonName(it) } >= 1
    }

    private fun isPlausiblePersonName(value: String): Boolean = NameMatcher.isPlausiblePersonName(value)

    private fun extractHeaderNames(matrix: List<List<String>>): List<String> =
        matrix.filter { isScheduleHeaderRow(it) }
            .flatMap { row -> row.filter { isPlausiblePersonName(it) }.map { it.trim() } }
            .distinct()

    private fun isLikelyGarbage(str: String): Boolean {
        for (ch in str) {
            val code = ch.code
            if (code == 0xFFFD) return true
            if (code > 127 && (code < 0x0600 || code > 0x06FF) && code != 0x200C && code != 0x200D) {
                return true
            }
        }
        return false
    }

    fun String.normalizePersian(): String = NameMatcher.normalizePersian(this)

    private fun nameMatchScore(cellText: String, normUser: String): Int = NameMatcher.calculateScore(cellText, normUser)

    private fun extractDate(token: String, fallbackYear: Int, fallbackMonth: Int): String? {
        val eng = token.trim().toEnglishDigits()
        if (eng.isBlank()) return null

        val dateMatch = Regex("(\\d{4})[-/.](\\d{1,2})[-/.](\\d{1,2})").find(eng)
        if (dateMatch != null) {
            val y = dateMatch.groupValues[1].toInt()
            val m = dateMatch.groupValues[2].toInt()
            val d = dateMatch.groupValues[3].toInt()
            if (y in 2020..2035) {
                return runCatching { JalaliDate.fromGregorian(LocalDate.of(y, m, d)).key() }.getOrNull()
            }
            if (y in 1390..1420 && m in 1..12 && d in 1..JalaliDate.monthLength(y, m)) {
                return "%04d/%02d/%02d".format(y, m, d)
            }
        }

        val serial = eng.toDoubleOrNull()
        if (serial != null && serial >= 30000.0 && serial <= 80000.0) {
            val gregorian = LocalDate.of(1899, 12, 30).plusDays(serial.toLong())
            return JalaliDate.fromGregorian(gregorian).key()
        }

        val shortDateMatch = Regex("^(\\d{2})[-/.](\\d{1,2})[-/.](\\d{1,2})$").find(eng)
        if (shortDateMatch != null) {
            val y = ("14" + shortDateMatch.groupValues[1]).toInt()
            val m = shortDateMatch.groupValues[2].toInt()
            val d = shortDateMatch.groupValues[3].toInt()
            if (m in 1..12 && d in 1..JalaliDate.monthLength(y, m)) {
                return "%04d/%02d/%02d".format(y, m, d)
            }
        }

        val dayOnlyMatch = Regex("^(?:روز\\s*)?(\\d{1,2})$").find(eng)
        if (dayOnlyMatch != null) {
            val d = dayOnlyMatch.groupValues[1].toInt()
            if (d in 1..JalaliDate.monthLength(fallbackYear, fallbackMonth)) {
                return "%04d/%02d/%02d".format(fallbackYear, fallbackMonth, d)
            }
        }
        return null
    }

    private fun createShiftEntity(dateStr: String, text: String): ShiftEntity? {
        val eng = text.trim().toEnglishDigits()
        if (eng.isBlank()) return null

        val norm = eng.normalizePersian()
        val isOff = norm.contains("تعطیل") || norm.contains("تعطل") || norm.contains("تعط") ||
            norm.contains("استراحت") || norm.contains("استراح") || norm.contains("مرخصی") || norm.contains("مرخص") ||
            norm == "اف" || norm == "off" || norm.startsWith("اف ") || norm.endsWith(" اف") || norm.contains(" اف ") || norm.contains("off ")

        if (isOff) return ShiftEntity(dateStr, null, null, true, "استراحت")

        val normalizedRange = eng
            .replace(">>>", "-")
            .replace(">>", "-")
            .replace("الی", "-")
            .replace("تا", "-")
            .replace("—", "-")
            .replace("–", "-")
        val timeRangeMatch = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(?:-|\\s+)\\s*(\\d{1,2})(?::(\\d{2}))?")
            .find(normalizedRange)

        if (timeRangeMatch != null) {
            val h1 = timeRangeMatch.groupValues[1].padStart(2, '0')
            val m1 = timeRangeMatch.groupValues[2].ifBlank { "00" }.padStart(2, '0')
            val h2 = timeRangeMatch.groupValues[3].padStart(2, '0')
            val m2 = timeRangeMatch.groupValues[4].ifBlank { "00" }.padStart(2, '0')
            val start = normalizeImportedTime(h1, m1)
            val end = normalizeImportedTime(h2, m2)
            if (start != null && end != null) {
                return ShiftEntity(dateStr, start, end, false, "شیفت کاری")
            }
        }

        return when {
            norm.contains("صبح") -> ShiftEntity(dateStr, "08:00", "16:00", false, "شیفت صبح")
            norm.contains("عصر") -> ShiftEntity(dateStr, "16:00", "00:00", false, "شیفت عصر")
            norm.contains("شب") -> ShiftEntity(dateStr, "23:00", "07:00", false, "شیفت شب")
            else -> null
        }
    }

    private fun normalizeImportedTime(hourText: String, minuteText: String): String? {
        val hour = hourText.toIntOrNull() ?: return null
        val minute = minuteText.toIntOrNull() ?: return null
        if (hour !in 0..24 || minute !in 0..59) return null
        return "%02d:%02d".format(if (hour == 24) 0 else hour, minute)
    }

    private fun parseRow(tokens: List<String>, fallbackYear: Int, fallbackMonth: Int): ShiftEntity? {
        if (tokens.isEmpty()) return null

        var date: String? = null
        var isOff = false
        var label = "شیفت کاری"
        val nonDateTokens = mutableListOf<String>()

        for (token in tokens) {
            val norm = token.normalizePersian()

            if (norm.contains("تعطیل") || norm.contains("تعطل") || norm.contains("تعط") ||
                norm.contains("استراحت") || norm.contains("استراح") || norm.contains("مرخصی") || norm.contains("مرخص") ||
                norm == "اف" || norm == "off" || norm.startsWith("اف ") || norm.endsWith(" اف") || norm.contains(" اف ") || norm.contains("off ")) {
                isOff = true
            }

            if (norm.contains("صبح")) label = "شیفت صبح"
            if (norm.contains("عصر")) label = "شیفت عصر"
            if (norm.contains("شب")) label = "شیفت شب"

            val dateMatch = extractDate(token, fallbackYear, fallbackMonth)
            if (dateMatch != null && date == null) {
                date = dateMatch
                val englishToken = token.toEnglishDigits()
                val embeddedDate = Regex("\\d{4}[-/.]\\d{1,2}[-/.]\\d{1,2}").find(englishToken)
                val remainder = if (embeddedDate != null) {
                    englishToken.replace(embeddedDate.value, "").trim()
                } else ""
                if (remainder.isNotBlank()) nonDateTokens.add(remainder)
            } else {
                nonDateTokens.add(token)
            }
        }

        if (date == null) return null

        if (isOff) {
            return ShiftEntity(date, null, null, true, "استراحت")
        }

        val shiftFromText = createShiftEntity(date, nonDateTokens.joinToString(" "))
        if (shiftFromText != null) return shiftFromText

        val start = when {
            label.contains("عصر") -> "16:00"
            label.contains("شب") -> "23:00"
            else -> "08:00"
        }
        val end = when {
            label.contains("عصر") -> "00:00"
            label.contains("شب") -> "07:00"
            else -> "16:00"
        }
        return ShiftEntity(date, start, end, false, label)
    }

    private fun createSecureDocumentBuilderFactory(): DocumentBuilderFactory {
        val dbf = DocumentBuilderFactory.newInstance()
        try {
            dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            dbf.setFeature("http://xml.org/sax/features/external-general-entities", false)
            dbf.setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            dbf.setFeature("http://javax.xml.XMLConstants/feature/secure-processing", true)
        } catch (_: Exception) { }
        return dbf
    }

    private fun parseSharedStrings(stream: InputStream): List<String> {
        val strings = mutableListOf<String>()
        try {
            val dbFactory = createSecureDocumentBuilderFactory()
            val dBuilder = dbFactory.newDocumentBuilder()
            val doc = dBuilder.parse(stream)
            doc.documentElement.normalize()

            val siList = doc.getElementsByTagName("si")
            for (i in 0 until siList.length) {
                val node = siList.item(i)
                strings.add(node.textContent.orEmpty())
            }
        } catch (_: Exception) { }
        return strings
    }

    private fun parseSheetXml(stream: InputStream, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        try {
            val dbFactory = createSecureDocumentBuilderFactory()
            val dBuilder = dbFactory.newDocumentBuilder()
            val doc = dBuilder.parse(stream)
            doc.documentElement.normalize()

            val rowList = doc.getElementsByTagName("row")
            for (i in 0 until rowList.length) {
                val rowNode = rowList.item(i) as? Element ?: continue
                val cellList = rowNode.getElementsByTagName("c")
                val currentRowMap = mutableMapOf<Int, String>()

                for (j in 0 until cellList.length) {
                    val cellNode = cellList.item(j) as? Element ?: continue
                    val cellRef = cellNode.getAttribute("r")
                    val cellType = cellNode.getAttribute("t")

                    val valNodes = cellNode.getElementsByTagName("v")
                    val rawVal = if (valNodes.length > 0) valNodes.item(0).textContent.trim() else ""

                    val text = if (cellType == "s") {
                        val index = rawVal.toIntOrNull()
                        if (index != null && index in sharedStrings.indices) sharedStrings[index] else rawVal
                    } else if (cellType == "inlineStr") {
                        cellNode.getElementsByTagName("t").item(0)?.textContent?.trim() ?: rawVal
                    } else {
                        rawVal
                    }

                    val colIdx = extractColumnIndex(cellRef)
                    if (colIdx != null) {
                        currentRowMap[colIdx] = text
                    }
                }

                if (currentRowMap.isNotEmpty()) {
                    val maxCol = currentRowMap.keys.maxOrNull() ?: 0
                    val rowData = (0..maxCol).map { col -> currentRowMap[col] ?: "" }
                    rows.add(rowData)
                }
            }
        } catch (_: Exception) { }
        return rows
    }

    private fun extractColumnIndex(cellRef: String): Int? {
        if (cellRef.isBlank()) return null
        val colLetters = cellRef.takeWhile { it.isLetter() }.uppercase()
        if (colLetters.isBlank()) return null
        var col = 0
        for (ch in colLetters) {
            col = col * 26 + (ch - 'A' + 1)
        }
        return col - 1
    }
}
