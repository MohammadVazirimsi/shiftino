package ir.vaziri.noobatyar.domain

import java.math.BigDecimal
import java.math.RoundingMode

data class PayrollInput(
    val monthlyOrdinaryWageRial: Long,
    val approvedOvertimeMinutes: Long,
    val eligibleNightMinutes: Long,
    val hourlyDivisor: Int = 220,
    val overtimeMultiplier: BigDecimal = BigDecimal("1.40"),
    val nightPremiumRate: BigDecimal = BigDecimal("0.35"),
    val includeHousingAllowance: Boolean = true,
    val housingAllowanceRial: Long = 30_000_000L,
    val includeFoodAllowance: Boolean = true,
    val foodAllowanceRial: Long = 22_000_000L,
    val isMarried: Boolean = false,
    val maritalAllowanceRial: Long = 5_000_000L,
    val hasChildren: Boolean = false,
    val childrenCount: Int = 0,
    val childAllowancePerChildRial: Long = 16_625_550L,
    val dailySeniorityRial: Long = 166_667L,
    val shiftAllowanceType: String = "NONE",
    val deductInsurance: Boolean = true,
    val insuranceRate: BigDecimal = BigDecimal("0.07"),
    val deductTax: Boolean = true,
    val taxExemptionThresholdRial: Long = 400_000_000L,
    val customAdditivesRial: Long = 0L,
    val customDeductionsRial: Long = 0L
)

data class PayrollResult(
    val ordinaryHourlyWageRial: BigDecimal,
    val overtimePayRial: BigDecimal,
    val nightPremiumRial: BigDecimal,
    val shiftAllowanceRial: BigDecimal,
    val housingAllowanceRial: BigDecimal,
    val foodAllowanceRial: BigDecimal,
    val maritalAllowanceRial: BigDecimal,
    val childAllowanceRial: BigDecimal,
    val seniorityPayRial: BigDecimal,
    val customAdditivesRial: BigDecimal,
    val grossEstimateRial: BigDecimal,
    val insuranceDeductionRial: BigDecimal,
    val taxDeductionRial: BigDecimal,
    val customDeductionsRial: BigDecimal,
    val netEstimateRial: BigDecimal
)

object PayrollCalculator {
    fun calculate(input: PayrollInput): PayrollResult {
        require(input.monthlyOrdinaryWageRial >= 0) { "Wage cannot be negative" }
        require(input.approvedOvertimeMinutes >= 0) { "Overtime cannot be negative" }
        require(input.eligibleNightMinutes >= 0) { "Night minutes cannot be negative" }
        require(input.hourlyDivisor > 0) { "Hourly divisor must be positive" }

        val hourly = BigDecimal(input.monthlyOrdinaryWageRial)
            .divide(BigDecimal(input.hourlyDivisor), 8, RoundingMode.HALF_UP)
        val overtime = hourly
            .multiply(input.overtimeMultiplier)
            .multiply(BigDecimal(input.approvedOvertimeMinutes))
            .divide(BigDecimal(60), 0, RoundingMode.HALF_UP)
        val night = hourly
            .multiply(input.nightPremiumRate)
            .multiply(BigDecimal(input.eligibleNightMinutes))
            .divide(BigDecimal(60), 0, RoundingMode.HALF_UP)

        val shiftRate = when (input.shiftAllowanceType) {
            "MORNING_EVENING_10" -> BigDecimal("0.10")
            "THREE_SHIFT_15" -> BigDecimal("0.15")
            "TWO_SHIFT_NIGHT_22_5" -> BigDecimal("0.225")
            else -> BigDecimal.ZERO
        }
        val shiftAllowance = BigDecimal(input.monthlyOrdinaryWageRial).multiply(shiftRate).setScale(0, RoundingMode.HALF_UP)

        val childAllowance = if (input.hasChildren && input.childrenCount > 0) {
            BigDecimal(input.childAllowancePerChildRial).multiply(BigDecimal(input.childrenCount))
        } else BigDecimal.ZERO

        val maritalAllowance = if (input.isMarried) BigDecimal(input.maritalAllowanceRial) else BigDecimal.ZERO
        val housingAllowance = if (input.includeHousingAllowance) BigDecimal(input.housingAllowanceRial) else BigDecimal.ZERO
        val foodAllowance = if (input.includeFoodAllowance) BigDecimal(input.foodAllowanceRial) else BigDecimal.ZERO
        val seniorityPay = BigDecimal(input.dailySeniorityRial).multiply(BigDecimal(30))
        val customAdditives = BigDecimal(input.customAdditivesRial)
        val customDeductions = BigDecimal(input.customDeductionsRial)

        val gross = BigDecimal(input.monthlyOrdinaryWageRial)
            .add(overtime)
            .add(night)
            .add(shiftAllowance)
            .add(housingAllowance)
            .add(foodAllowance)
            .add(maritalAllowance)
            .add(childAllowance)
            .add(seniorityPay)
            .add(customAdditives)

        // Insurance calculation (7% on wage + food + housing + overtime + night + shift + marital + seniority, capped at 7x base wage)
        val maxInsuranceBase = BigDecimal(input.monthlyOrdinaryWageRial).multiply(BigDecimal(7))
        val rawInsuranceBase = BigDecimal(input.monthlyOrdinaryWageRial)
            .add(foodAllowance)
            .add(housingAllowance)
            .add(overtime)
            .add(night)
            .add(shiftAllowance)
            .add(maritalAllowance)
            .add(seniorityPay)

        val insuranceBase = rawInsuranceBase.min(maxInsuranceBase)

        val insurance = if (input.deductInsurance) {
            insuranceBase.multiply(input.insuranceRate).setScale(0, RoundingMode.HALF_UP)
        } else BigDecimal.ZERO

        // Progressive Tax calculation
        val taxableIncome = gross.subtract(insurance)
        val tax = if (input.deductTax) {
            calculateProgressiveTax(taxableIncome, input.taxExemptionThresholdRial)
        } else BigDecimal.ZERO

        val net = gross.subtract(insurance).subtract(tax).subtract(customDeductions).max(BigDecimal.ZERO)

        return PayrollResult(
            ordinaryHourlyWageRial = hourly,
            overtimePayRial = overtime,
            nightPremiumRial = night,
            shiftAllowanceRial = shiftAllowance,
            housingAllowanceRial = housingAllowance,
            foodAllowanceRial = foodAllowance,
            maritalAllowanceRial = maritalAllowance,
            childAllowanceRial = childAllowance,
            seniorityPayRial = seniorityPay,
            customAdditivesRial = customAdditives,
            grossEstimateRial = gross,
            insuranceDeductionRial = insurance,
            taxDeductionRial = tax,
            customDeductionsRial = customDeductions,
            netEstimateRial = net
        )
    }

    private fun calculateProgressiveTax(incomeRial: BigDecimal, exemptionRial: Long): BigDecimal {
        val exemption = BigDecimal(exemptionRial)
        if (incomeRial <= exemption) return BigDecimal.ZERO

        var remaining = incomeRial.subtract(exemption)
        var totalTax = BigDecimal.ZERO

        // Tier 1: Next 40M Toman (400M Rial) @ 10%
        val tier1 = BigDecimal("400000000")
        val amountInTier1 = remaining.min(tier1)
        totalTax = totalTax.add(amountInTier1.multiply(BigDecimal("0.10")))
        remaining = remaining.subtract(amountInTier1)

        // Tier 2: Next 20M Toman (200M Rial) @ 15%
        if (remaining > BigDecimal.ZERO) {
            val tier2 = BigDecimal("200000000")
            val amountInTier2 = remaining.min(tier2)
            totalTax = totalTax.add(amountInTier2.multiply(BigDecimal("0.15")))
            remaining = remaining.subtract(amountInTier2)
        }

        // Tier 3: Next 20M Toman (200M Rial) @ 20%
        if (remaining > BigDecimal.ZERO) {
            val tier3 = BigDecimal("200000000")
            val amountInTier3 = remaining.min(tier3)
            totalTax = totalTax.add(amountInTier3.multiply(BigDecimal("0.20")))
            remaining = remaining.subtract(amountInTier3)
        }

        // Tier 4: Next 20M Toman (200M Rial) @ 25%
        if (remaining > BigDecimal.ZERO) {
            val tier4 = BigDecimal("200000000")
            val amountInTier4 = remaining.min(tier4)
            totalTax = totalTax.add(amountInTier4.multiply(BigDecimal("0.25")))
            remaining = remaining.subtract(amountInTier4)
        }

        // Tier 5: Above 140M Toman @ 30%
        if (remaining > BigDecimal.ZERO) {
            totalTax = totalTax.add(remaining.multiply(BigDecimal("0.30")))
        }

        return totalTax.setScale(0, RoundingMode.HALF_UP)
    }

    /** Minutes inside 22:00–06:00 for one attendance interval; end <= start means the next day. */
    fun nightMinutes(start: String, end: String): Int {
        val startMin = parseTime(start)
        var endMin = parseTime(end)
        if (endMin <= startMin) endMin += 24 * 60
        var total = 0
        val windows = listOf(0 to 360, 1320 to 1800, 2760 to 3240)
        for ((windowStart, windowEnd) in windows) {
            val overlap = minOf(endMin, windowEnd) - maxOf(startMin, windowStart)
            if (overlap > 0) total += overlap
        }
        return total
    }

    fun durationMinutes(start: String, end: String): Int {
        val startMin = parseTime(start)
        var endMin = parseTime(end)
        if (endMin <= startMin) endMin += 24 * 60
        return endMin - startMin
    }

    private fun parseTime(value: String): Int {
        val match = Regex("^(\\d{1,2}):(\\d{2})$").matchEntire(value.trim())
            ?: throw IllegalArgumentException("Time must use HH:mm")
        val h = match.groupValues[1].toInt()
        val m = match.groupValues[2].toInt()
        require(h in 0..23 && m in 0..59) { "Invalid time" }
        return h * 60 + m
    }
}
