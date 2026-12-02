# Shiftino — 1405 Iran Labor Law Payroll Engine Specification

**Module:** `ir.vaziri.noobatyar.domain.PayrollCalculator`  
**Precision:** High-precision `BigDecimal` calculations  

---

## Payroll Constants & Allowances (1405 Iran Labor Law)

| Component | Default Value | Notes |
|---|---|---|
| **Base Monthly Wage** | 16,625,550 Toman (166,255,500 Rial) | Standard 30-day base wage |
| **Housing Allowance (حق مسکن)** | 3,000,000 Toman (30,000,000 Rial) | Government approved housing allowance |
| **Food & Worker Subsidy (بن خواروبار)** | 2,200,000 Toman (22,000,000 Rial) | Worker allowance |
| **Marital Allowance (حق عائله‌مندی)** | 500,000 Toman (5,000,000 Rial) | For married employees |
| **Child Allowance (حق اولاد)** | 1,662,555 Toman per child | 3x daily base wage per child |
| **Daily Seniority (پایه سنوات)** | 16,666.7 Toman/day | 500,000 Toman/month |
| **Overtime Multiplier** | 1.40 (140%) | Hourly wage * 1.40 * overtime hours |
| **Night Premium Rate** | 0.35 (35%) | Hourly wage * 0.35 * night hours (22:00–06:00) |
| **Worker Insurance Rate** | 7.0% | Deducted from insurance base |
| **Insurance Ceiling** | 7x Base Monthly Wage | Insurance base capped at 7x base wage |

---

## Calculation Pipeline

1. **Hourly Wage Calculation:**
   $$\text{Hourly Wage} = \frac{\text{Monthly Base Wage}}{220}$$

2. **Overtime Pay:**
   $$\text{Overtime Pay} = \text{Hourly Wage} \times 1.40 \times \frac{\text{Overtime Minutes}}{60}$$

3. **Night Premium Pay:**
   $$\text{Night Pay} = \text{Hourly Wage} \times 0.35 \times \frac{\text{Night Minutes}}{60}$$

4. **Shift Allowance:**
   - Morning / Evening (10%): `Base Wage * 0.10`
   - Three Shift Morning/Evening/Night (15%): `Base Wage * 0.15`
   - Two Shift Night (22.5%): `Base Wage * 0.225`

5. **Insurance Base & Ceiling:**
   $$\text{Raw Base} = \text{Wage} + \text{Food} + \text{Housing} + \text{Overtime} + \text{Night} + \text{Shift Allowance} + \text{Marital} + \text{Seniority}$$
   $$\text{Insurance Base} = \min(\text{Raw Base}, 7 \times \text{Base Wage})$$
   $$\text{Insurance Deduction} = \text{Insurance Base} \times 0.07$$

6. **Progressive Income Tax Tiers (1405 Rates):**
   - **Exemption:** Up to 40,000,000 Toman/month (400,000,000 Rial) -> **0% Tax**
   - **Tier 1:** 40M to 80M Toman -> **10%**
   - **Tier 2:** 80M to 100M Toman -> **15%**
   - **Tier 3:** 100M to 120M Toman -> **20%**
   - **Tier 4:** 120M to 140M Toman -> **25%**
   - **Tier 5:** Above 140M Toman -> **30%**

7. **Net Payable Salary:**
   $$\text{Net Salary} = \text{Gross Earnings} - \text{Insurance} - \text{Tax} - \text{Custom Deductions}$$
