package ir.vaziri.noobatyar.ui

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat

fun String.toEnglishDigits(): String = this
    .replace('۰', '0').replace('۱', '1').replace('۲', '2').replace('۳', '3').replace('۴', '4')
    .replace('۵', '5').replace('۶', '6').replace('۷', '7').replace('۸', '8').replace('۹', '9')
    .replace('٠', '0').replace('١', '1').replace('٢', '2').replace('٣', '3').replace('٤', '4')
    .replace('٥', '5').replace('٦', '6').replace('٧', '7').replace('٨', '8').replace('٩', '9')

fun String.toPersianDigits(): String = replace('0', '۰').replace('1', '۱').replace('2', '۲')
    .replace('3', '۳').replace('4', '۴').replace('5', '۵').replace('6', '۶')
    .replace('7', '۷').replace('8', '۸').replace('9', '۹')

fun Int.toPersianDigits(): String = toString().toPersianDigits()
fun Long.toPersianDigits(): String = toString().toPersianDigits()

fun normalizeTime(input: String): String {
    val trimmed = input.trim().toEnglishDigits()
    if (trimmed.isBlank()) return ""
    val parts = trimmed.split(':')
    if (parts.size == 2) {
        val h = parts[0].padStart(2, '0')
        val m = parts[1].padStart(2, '0')
        return "%s:%s".format(h, m)
    }
    return trimmed
}

fun formatNumber(value: Long): String = DecimalFormat("#,##0").format(value).toPersianDigits()
fun formatTomanFromRial(value: Long): String = formatNumber(value / 10) + " تومان"
fun formatTomanFromRial(value: BigDecimal): String =
    formatNumber(value.divide(BigDecimal.TEN, 0, RoundingMode.HALF_UP).toLong()) + " تومان"

fun formatHoursMinutes(minutes: Int): String = "${minutes / 60} ساعت و ${minutes % 60} دقیقه".toPersianDigits()
