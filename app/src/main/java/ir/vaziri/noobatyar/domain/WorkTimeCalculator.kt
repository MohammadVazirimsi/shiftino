package ir.vaziri.noobatyar.domain

import java.time.LocalTime
import kotlin.math.max

object WorkTimeCalculator {

    data class CalculationResult(
        val netWorkMinutes: Int,
        val dutyMinutes: Int,
        val overtimeMinutes: Int,
        val latenessMinutes: Int,
        val earlyDepartureMinutes: Int,
        val nightWorkMinutes: Int
    )

    fun calculateWorkSession(
        plannedStart: String?,
        plannedEnd: String?,
        actualStart: String?,
        actualEnd: String?,
        breakMinutes: Int = 0,
        gracePeriodMinutes: Int = 10
    ): CalculationResult {
        if (actualStart.isNullOrBlank() || actualEnd.isNullOrBlank()) {
            val dutyMins = if (!plannedStart.isNullOrBlank() && !plannedEnd.isNullOrBlank()) {
                PayrollCalculator.durationMinutes(plannedStart, plannedEnd)
            } else 0
            return CalculationResult(0, dutyMins, 0, 0, 0, 0)
        }

        val actStartMins = timeToMinutes(actualStart)
        val actEndMins = timeToMinutes(actualEnd)

        val grossPresenceMins = if (actEndMins >= actStartMins) {
            actEndMins - actStartMins
        } else {
            (1440 - actStartMins) + actEndMins
        }

        val netWorkMins = max(0, grossPresenceMins - breakMinutes)

        var dutyMins = 0
        var latenessMins = 0
        var earlyDepMins = 0

        if (!plannedStart.isNullOrBlank() && !plannedEnd.isNullOrBlank()) {
            val planStartMins = timeToMinutes(plannedStart)
            val planEndMins = timeToMinutes(plannedEnd)
            dutyMins = PayrollCalculator.durationMinutes(plannedStart, plannedEnd)

            if (actStartMins > planStartMins + gracePeriodMinutes) {
                latenessMins = actStartMins - planStartMins
            }

            if (actEndMins < planEndMins && actStartMins <= planStartMins + gracePeriodMinutes) {
                earlyDepMins = planEndMins - actEndMins
            }
        }

        val overtimeMins = max(0, netWorkMins - dutyMins)
        val nightMins = PayrollCalculator.nightMinutes(actualStart, actualEnd)

        return CalculationResult(
            netWorkMinutes = netWorkMins,
            dutyMinutes = dutyMins,
            overtimeMinutes = overtimeMins,
            latenessMinutes = latenessMins,
            earlyDepartureMinutes = earlyDepMins,
            nightWorkMinutes = nightMins
        )
    }

    private fun timeToMinutes(timeStr: String): Int = try {
        val time = LocalTime.parse(timeStr)
        time.hour * 60 + time.minute
    } catch (_: Exception) {
        0
    }
}
