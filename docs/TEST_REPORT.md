# Shiftino — Test Suite & Quality Report

**Date:** 2026-12-13
**Execution Command:** `.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleRelease`
**Status:** **38 unit tests passed, 0 failed, 0 skipped; lint and debug/release assembly succeeded**

---

## Unit Test Coverage Breakdown

| Test Class | Category | Passed | Result |
|---|---|---|---|
| `AttendanceEngineTest` | Attendance State Machine, Night Overlap, Lateness, Geofence, Shift Cycles | 20 | PASS |
| `AttendanceTransitionPolicyTest` | Clock-in/out transition validation | 3 | PASS |
| `ExcelExporterTest` | OpenXML XLSX Binary Generation & ZIP Structure | 1 | PASS |
| `PayrollCalculatorTest` | 1405 Labor Law, Overtime, Insurance Cap, Tax Tiers | 4 | PASS |
| `ScheduleParserTest` | Excel, CSV, Google Sheets URL, Name Normalization | 4 | PASS |
| `ScheduleDiffEngineTest` | Schedule Shift Diff Analysis | 1 | PASS |
| `JalaliDateTest` | Persian Date Parsing, Conversions, Leap Years | 2 | PASS |
| `DatabaseMigrationTest` | Room Version Schema Verification | 1 | PASS |
| `ShiftAlarmSchedulerTest` | Alarm Horizon & Time Parsing | 1 | PASS |
| `WorkTimeCalculatorTest` | Work Duration Calculations | 1 | PASS |

---

## Verified Scenarios

1. **Worked Example Verification:**
   - Planned Duty: 08:00–16:00
   - Break: 10:30–10:45 (15 mins)
   - Personal Exit: 12:00–13:00 (60 mins)
   - Mission: 14:00–15:30 (90 mins)
   - Clock Out: 16:00
   - **Result:** Office Work: 5h 15m | Mission: 1h 30m | Payable: 6h 45m | Unpaid Exit: 1h 00m | Deficit: 1h 15m. (PASS)

2. **Night Shift Across Midnight:**
   - Clock In: 23:00 on 1405/09/30 -> Clock Out: 07:00 on 1405/10/01
   - **Result:** Shift belongs to start date (1405/09/30). Night overlap: 7 hours. (PASS)

3. **Geofence Policy Unit Tests (domain only; not wired into foreground attendance):**
   - Within radius: `ALLOW`
   - Outside radius (WARNING mode): `ALLOW_WITH_WARNING`
   - Outside radius (STRICT mode): `BLOCK_NEEDS_EXCEPTION`
   - Stale / Unavailable fix: `NEEDS_REVIEW` (PASS)

4. **OpenXML (.xlsx) File Integrity:**
   - Valid ZIP header `PK\x03\x04`, `xl/workbook.xml`, `xl/styles.xml`, `xl/worksheets/sheet1.xml` through `sheet5.xml` verified. (PASS)

## Verification limits

- These results are local JVM unit tests, Android lint, and debug/release APK assembly. No Android device or emulator was connected, so UI instrumentation, real GPS behavior, background execution, and install/runtime startup were not tested.
- Geofence policy tests do not establish that geofenced attendance is integrated into the product. See `FEATURE_MATRIX.md`.
