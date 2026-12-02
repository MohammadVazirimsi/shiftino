# Shiftino — Workforce Rule Engine Specification

**Module:** `ir.vaziri.noobatyar.domain.attendance.WorkTimeEngine`  

---

## Attendance State Machine & Event Transitions

```
                    ┌──────────────┐
                    │ NOT_STARTED  │
                    └──────┬───────┘
                           │ CLOCK_IN
                           ▼
                    ┌──────────────┐
                    │   WORKING    │
                    └──────┬───────┘
         ┌─────────────────┼─────────────────┐
         │ BREAK_START     │ PERSONAL_EXIT   │ MISSION_START
         ▼                 ▼                 ▼
   ┌───────────┐    ┌─────────────┐   ┌────────────┐
   │ ON_BREAK  │    │OUT_PERSONAL │   │ ON_MISSION │
   └─────┬─────┘    └──────┬──────┘   └─────┬──────┘
         │ BREAK_END       │ PERS_RETURN    │ MISSION_ARRIVAL
         └─────────────────┼────────────────┘
                           │ MISSION_END -> MISSION_FINISHED -> MISSION_RETURN
                           │
                           │ CLOCK_OUT
                           ▼
                    ┌──────────────┐
                    │ SHIFT_ENDED  │
                    └──────────────┘
```

## State Machine Rules

1. **CLOCK_IN:** Allowed from `NOT_STARTED` or `SHIFT_ENDED` (after 30-minute minimum shift gap).
2. **CLOCK_OUT:** Allowed from `WORKING` or `MISSION_FINISHED`. Rejected if user is `ON_BREAK` or `OUT_PERSONAL` without returning first.
3. **BREAK_START:** Transitions `WORKING` -> `ON_BREAK`.
4. **BREAK_END:** Transitions `ON_BREAK` -> `WORKING`.
5. **PERSONAL_EXIT:** Transitions `WORKING` -> `OUT_PERSONAL` with `ExitReason` (`PERSONAL`, `HOURLY_LEAVE_PAID`, `HOURLY_LEAVE_UNPAID`).
6. **PERSONAL_RETURN:** Transitions `OUT_PERSONAL` -> `WORKING`.
7. **MISSION_START:** Transitions `WORKING` -> `ON_MISSION`.
8. **MISSION_ARRIVAL:** Transitions `ON_MISSION` -> `AT_MISSION_DESTINATION`.
9. **MISSION_END:** Transitions `AT_MISSION_DESTINATION` or `ON_MISSION` -> `MISSION_FINISHED`.
10. **MISSION_RETURN:** Transitions `MISSION_FINISHED` -> `WORKING`.
