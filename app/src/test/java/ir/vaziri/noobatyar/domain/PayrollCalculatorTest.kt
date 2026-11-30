package ir.vaziri.noobatyar.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class PayrollCalculatorTest {
    @Test fun overnightShiftLastingEightHoursIsCalculatedCorrectly() {
        assertEquals(480, PayrollCalculator.durationMinutes("17:00", "01:00"))
    }

    @Test fun mixedShiftCountsOnlyThreeNightHours() {
        assertEquals(180, PayrollCalculator.nightMinutes("17:00", "01:00"))
    }

    @Test fun earlyMorningWorkIsNightWorkWindow() {
        assertEquals(180, PayrollCalculator.nightMinutes("02:00", "05:00"))
    }

    @Test fun overtimeUsesOnePointFourMultiplier() {
        val result = PayrollCalculator.calculate(
            PayrollInput(
                monthlyOrdinaryWageRial = 220_000_000,
                approvedOvertimeMinutes = 60,
                eligibleNightMinutes = 0,
                hourlyDivisor = 220,
                overtimeMultiplier = BigDecimal("1.40"),
                deductInsurance = false,
                deductTax = false
            )
        )
        assertEquals(BigDecimal("1400000"), result.overtimePayRial)
    }

    @Test fun nightPremiumIsSeparateFromOvertime() {
        val result = PayrollCalculator.calculate(
            PayrollInput(
                monthlyOrdinaryWageRial = 220_000_000,
                approvedOvertimeMinutes = 0,
                eligibleNightMinutes = 180,
                hourlyDivisor = 220,
                overtimeMultiplier = BigDecimal("1.40"),
                nightPremiumRate = BigDecimal("0.35"),
                includeHousingAllowance = false,
                includeFoodAllowance = false,
                dailySeniorityRial = 0,
                deductInsurance = false,
                deductTax = false
            )
        )
        assertEquals(BigDecimal("1050000"), result.nightPremiumRial)
        assertEquals(BigDecimal("221050000"), result.grossEstimateRial)
    }

    @Test fun verifyOfficial1405WorkerGrossSalaryProfiles() {
        val baseWage = 166_255_500L // 16,625,550 Toman
        val housing = 30_000_000L    // 3,000,000 Toman
        val food = 22_000_000L       // 2,200,000 Toman
        val marital = 5_000_000L     // 500,000 Toman
        val child = 16_625_550L      // 1,662,555 Toman per child
        val dailySeniority = 166_667L // 16,666.7 Toman/day -> 500,001 Toman/month

        // 1. Single no seniority -> 21,825,550 Toman
        val p1 = PayrollCalculator.calculate(
            PayrollInput(
                monthlyOrdinaryWageRial = baseWage, approvedOvertimeMinutes = 0, eligibleNightMinutes = 0,
                includeHousingAllowance = true, housingAllowanceRial = housing,
                includeFoodAllowance = true, foodAllowanceRial = food,
                dailySeniorityRial = 0, deductInsurance = false, deductTax = false
            )
        )
        assertEquals(BigDecimal("218255500"), p1.grossEstimateRial)

        // 2. Single with seniority -> 22,325,551 Toman
        val p2 = PayrollCalculator.calculate(
            PayrollInput(
                monthlyOrdinaryWageRial = baseWage, approvedOvertimeMinutes = 0, eligibleNightMinutes = 0,
                includeHousingAllowance = true, housingAllowanceRial = housing,
                includeFoodAllowance = true, foodAllowanceRial = food,
                dailySeniorityRial = dailySeniority, deductInsurance = false, deductTax = false
            )
        )
        assertEquals(BigDecimal("223255510"), p2.grossEstimateRial)

        // 3. Married no children -> 22,325,550 Toman
        val p3 = PayrollCalculator.calculate(
            PayrollInput(
                monthlyOrdinaryWageRial = baseWage, approvedOvertimeMinutes = 0, eligibleNightMinutes = 0,
                includeHousingAllowance = true, housingAllowanceRial = housing,
                includeFoodAllowance = true, foodAllowanceRial = food,
                isMarried = true, maritalAllowanceRial = marital,
                dailySeniorityRial = 0, deductInsurance = false, deductTax = false
            )
        )
        assertEquals(BigDecimal("223255500"), p3.grossEstimateRial)

        // 4. Married with 1 child -> 23,988,105 Toman
        val p4 = PayrollCalculator.calculate(
            PayrollInput(
                monthlyOrdinaryWageRial = baseWage, approvedOvertimeMinutes = 0, eligibleNightMinutes = 0,
                includeHousingAllowance = true, housingAllowanceRial = housing,
                includeFoodAllowance = true, foodAllowanceRial = food,
                isMarried = true, maritalAllowanceRial = marital,
                hasChildren = true, childrenCount = 1, childAllowancePerChildRial = child,
                dailySeniorityRial = 0, deductInsurance = false, deductTax = false
            )
        )
        assertEquals(BigDecimal("239881050"), p4.grossEstimateRial)

        // 5. Married with 2 children -> 25,650,660 Toman
        val p5 = PayrollCalculator.calculate(
            PayrollInput(
                monthlyOrdinaryWageRial = baseWage, approvedOvertimeMinutes = 0, eligibleNightMinutes = 0,
                includeHousingAllowance = true, housingAllowanceRial = housing,
                includeFoodAllowance = true, foodAllowanceRial = food,
                isMarried = true, maritalAllowanceRial = marital,
                hasChildren = true, childrenCount = 2, childAllowancePerChildRial = child,
                dailySeniorityRial = 0, deductInsurance = false, deductTax = false
            )
        )
        assertEquals(BigDecimal("256506600"), p5.grossEstimateRial)

        // 6. Married with 3 children -> 27,313,215 Toman
        val p6 = PayrollCalculator.calculate(
            PayrollInput(
                monthlyOrdinaryWageRial = baseWage, approvedOvertimeMinutes = 0, eligibleNightMinutes = 0,
                includeHousingAllowance = true, housingAllowanceRial = housing,
                includeFoodAllowance = true, foodAllowanceRial = food,
                isMarried = true, maritalAllowanceRial = marital,
                hasChildren = true, childrenCount = 3, childAllowancePerChildRial = child,
                dailySeniorityRial = 0, deductInsurance = false, deductTax = false
            )
        )
        assertEquals(BigDecimal("273132150"), p6.grossEstimateRial)

        // 7. Married with 1 child + seniority -> 24,488,106 Toman
        val p7 = PayrollCalculator.calculate(
            PayrollInput(
                monthlyOrdinaryWageRial = baseWage, approvedOvertimeMinutes = 0, eligibleNightMinutes = 0,
                includeHousingAllowance = true, housingAllowanceRial = housing,
                includeFoodAllowance = true, foodAllowanceRial = food,
                isMarried = true, maritalAllowanceRial = marital,
                hasChildren = true, childrenCount = 1, childAllowancePerChildRial = child,
                dailySeniorityRial = dailySeniority, deductInsurance = false, deductTax = false
            )
        )
        assertEquals(BigDecimal("244881060"), p7.grossEstimateRial)

        // 8. Married with 3 children + seniority -> 27,813,216 Toman
        val p8 = PayrollCalculator.calculate(
            PayrollInput(
                monthlyOrdinaryWageRial = baseWage, approvedOvertimeMinutes = 0, eligibleNightMinutes = 0,
                includeHousingAllowance = true, housingAllowanceRial = housing,
                includeFoodAllowance = true, foodAllowanceRial = food,
                isMarried = true, maritalAllowanceRial = marital,
                hasChildren = true, childrenCount = 3, childAllowancePerChildRial = child,
                dailySeniorityRial = dailySeniority, deductInsurance = false, deductTax = false
            )
        )
        assertEquals(BigDecimal("278132160"), p8.grossEstimateRial)
    }

    @Test fun insuranceAndTaxDeductionsAreCalculated() {
        val input = PayrollInput(
            monthlyOrdinaryWageRial = 166_255_500, // Minimum wage 1405
            approvedOvertimeMinutes = 0,
            eligibleNightMinutes = 0,
            includeHousingAllowance = true,
            housingAllowanceRial = 30_000_000, // 3M Toman
            includeFoodAllowance = true,
            foodAllowanceRial = 22_000_000, // 2.2M Toman
            dailySeniorityRial = 0,
            deductInsurance = true,
            deductTax = true
        )
        val result = PayrollCalculator.calculate(input)
        assertEquals(BigDecimal("15277885"), result.insuranceDeductionRial)
        assertEquals(BigDecimal.ZERO, result.taxDeductionRial)
        assertEquals(BigDecimal("202977615"), result.netEstimateRial)
    }
}
