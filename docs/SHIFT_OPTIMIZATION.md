# Shiftino — Shift Optimization Engine Specification (CP-SAT / OR-Tools)

---

## Overview

To assist HR managers and department heads in scheduling complex multi-employee shifts fairly and efficiently, Shiftino incorporates a Constraint Programming (CP-SAT) optimization formulation.

---

## Constraint Specification

### Hard Constraints (Must NEVER be violated)
1. **Demand Coverage:** For every day $d$ and shift $s$, at least $N_{d,s}$ qualified employees must be assigned.
2. **Rest Period:** At least 11 consecutive hours of rest between consecutive shifts for any employee.
3. **Maximum Consecutive Work Days:** An employee cannot work more than 6 consecutive days without a rest day.
4. **Approved Leaves:** No shift assignment on days with approved daily leave.

### Soft Constraints (Penalty in Objective Function)
1. **Unfair Night Shift Distribution:** Minimize variance of night shifts assigned across team members.
2. **Unfair Weekend Assignments:** Minimize variance of Friday shift assignments.
3. **Employee Preferences:** Penalize assigning shifts that conflict with stated employee preferences.
4. **Overtime Minimization:** Minimize planned overtime hours exceeding standard duty.

---

## Formulation Model

$$\min \sum_{e} \left( w_1 \cdot |N_e - \bar{N}| + w_2 \cdot |F_e - \bar{F}| + w_3 \cdot P_{e} + w_4 \cdot OT_e \right)$$

where:
- $N_e$: Number of night shifts assigned to employee $e$
- $F_e$: Number of Friday shifts assigned to employee $e$
- $P_e$: Preference penalty points for employee $e$
- $OT_e$: Planned overtime hours for employee $e$
