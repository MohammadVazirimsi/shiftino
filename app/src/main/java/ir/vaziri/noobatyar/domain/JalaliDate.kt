package ir.vaziri.noobatyar.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Jalali calendar utilities. Calendar conversion is kept outside the UI and is covered by tests. */
data class JalaliDate(val year: Int, val month: Int, val day: Int) : Comparable<JalaliDate> {
    init {
        require(month in 1..12) { "Jalali month must be 1..12" }
        require(day in 1..monthLength(year, month)) { "Invalid Jalali day" }
    }

    override fun compareTo(other: JalaliDate): Int =
        compareValuesBy(this, other, JalaliDate::year, JalaliDate::month, JalaliDate::day)

    fun key(): String = "%04d/%02d/%02d".format(year, month, day)
    fun toGregorian(): LocalDate = toGregorian(year, month, day)
    fun dayOfWeek(): DayOfWeek = toGregorian().dayOfWeek

    fun plusDays(days: Long): JalaliDate = fromGregorian(toGregorian().plusDays(days))

    companion object {
        private val TEHRAN = ZoneId.of("Asia/Tehran")

        fun nowTehran(): JalaliDate = fromGregorian(Instant.now().atZone(TEHRAN).toLocalDate())

        fun parse(value: String): JalaliDate {
            val parts = value.split('/')
            require(parts.size == 3) { "Date must be yyyy/MM/dd" }
            return JalaliDate(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
        }

        fun monthLength(year: Int, month: Int): Int = when (month) {
            in 1..6 -> 31
            in 7..11 -> 30
            12 -> if (isLeapYear(year)) 30 else 29
            else -> throw IllegalArgumentException("Invalid Jalali month: $month")
        }

        private val BREAKS = intArrayOf(-61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178)

        /** Borkowski/Jalaali leap-year calculation used for the modern Iranian calendar. */
        fun isLeapYear(year: Int): Boolean = jalaliCalendar(year).leap == 0

        fun fromGregorian(date: LocalDate): JalaliDate {
            var jy = date.year - 621
            while (date < toGregorian(jy, 1, 1)) jy--
            while (date >= toGregorian(jy + 1, 1, 1)) jy++
            val dayOfYear = ChronoUnit.DAYS.between(toGregorian(jy, 1, 1), date).toInt()
            return if (dayOfYear < 186) {
                JalaliDate(jy, 1 + dayOfYear / 31, 1 + dayOfYear % 31)
            } else {
                val remaining = dayOfYear - 186
                JalaliDate(jy, 7 + remaining / 30, 1 + remaining % 30)
            }
        }

        fun toGregorian(year: Int, month: Int, day: Int): LocalDate {
            require(month in 1..12 && day in 1..monthLength(year, month))
            val cal = jalaliCalendar(year)
            val firstDay = LocalDate.of(cal.gregorianYear, 3, cal.marchDay)
            val offset = if (month <= 6) (month - 1) * 31 else 186 + (month - 7) * 30
            return firstDay.plusDays((offset + day - 1).toLong())
        }

        private data class JalaliCalendar(val leap: Int, val gregorianYear: Int, val marchDay: Int)

        private fun jalaliCalendar(year: Int): JalaliCalendar {
            require(year >= BREAKS.first() && year < BREAKS.last()) { "Jalali year is outside supported conversion range" }
            val gy = year + 621
            var leapJ = -14
            var jp = BREAKS.first()
            var jump = 0
            for (i in 1 until BREAKS.size) {
                val jm = BREAKS[i]
                jump = jm - jp
                if (year < jm) break
                leapJ += (jump / 33) * 8 + (jump % 33) / 4
                jp = jm
            }
            var n = year - jp
            leapJ += (n / 33) * 8 + ((n % 33) + 3) / 4
            if (jump % 33 == 4 && jump - n == 4) leapJ++
            val leapG = gy / 4 - ((gy / 100 + 1) * 3) / 4 - 150
            val march = 20 + leapJ - leapG
            if (jump - n < 6) n = n - jump + (jump + 4) / 33 * 33
            var leap = Math.floorMod(Math.floorMod(n + 1, 33) - 1, 4)
            if (leap == -1) leap = 4
            return JalaliCalendar(leap, gy, march)
        }

        fun daysBetween(first: JalaliDate, second: JalaliDate): Long =
            ChronoUnit.DAYS.between(first.toGregorian(), second.toGregorian())

        private fun isGregorianLeap(year: Int): Boolean =
            year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
    }
}
