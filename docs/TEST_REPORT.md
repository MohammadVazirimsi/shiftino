# Shiftino — Test Suite & Quality Report

**Date:** 2026-12-13
**Execution Command:** `.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleRelease`
**Status:** **46 unit tests passed, 0 failed, 0 skipped; lint and debug/release assembly succeeded**
**GitHub Actions:** [Android CI run 49078099091](https://github.com/MohammadVazirimsi/shiftino/actions/runs/49078099091) — Linux unit tests, lint, debug assembly, and unsigned release assembly succeeded.

---

## Unit Test Coverage Breakdown

| Test Class | Category | Passed | Result |
|---|---|---|---|
| `AccountingReportExporterTest` | CSV/XLSX export content | 1 | PASS |
| `AttendanceNudgePolicyTest` | Avoiding false missing-clock-in reminders | 2 | PASS |
| `AttendanceTransitionPolicyTest` | Clock-in/out transition validation | 3 | PASS |
| `AttendanceVerificationServiceTest` | GPS radius/accuracy assessment and verification policy | 4 | PASS |
| `DatabaseMigrationTest` | Migration compatibility and data preservation | 2 | PASS |
| `JalaliDateTest` | Calendar conversion and leap-year cases | 3 | PASS |
| `LicenseValidationTest` | License activation/extension | 1 | PASS |
| `LocationFixPolicyTest` | Freshness, coordinate validity and GPS accuracy | 2 | PASS |
| `PayrollCalculatorTest` | Overtime, night work, payroll, tax and insurance | 7 | PASS |
| `ScheduleDiffEngineTest` | Schedule change detection | 1 | PASS |
| `ScheduleParserImportFixesTest` | CSV encodings, names, date/time parsing and invalid files | 9 | PASS |
| `ScheduleParserTest` | CSV/Excel and Google Sheets parsing | 5 | PASS |
| `ShiftAlarmSchedulerTest` | Reminder preferences, offsets and overnight shifts | 3 | PASS |
| `WorkTimeCalculatorTest` | Work session duration | 1 | PASS |
| `ExampleUnitTest` | Existing template tests | 2 | PASS |

---

## Coverage verified in the current suite

- Valid and invalid attendance transition sequences.
- Foreground geofence calculations account for location accuracy; boundary uncertainty and unavailable accuracy are not reported as confirmed presence.
- GPS fixes older than 30 seconds, future-dated fixes, invalid coordinates, and invalid accuracy values are rejected by the location-fix policy.
- Reminder planning supports independent pre-start/start/end toggles, adjustable offsets, clock-in grace reminders, and overnight shifts.
- Payroll unit tests cover overtime, night-work overlap, and configured deductions.
- Export and parser tests cover CSV/XLSX and representative malformed inputs.

## Verification limits

- These results are local JVM unit tests, Android lint, and debug/release APK assembly. No Android device or emulator was connected, so UI instrumentation, real GPS behavior, background execution, and install/runtime startup were not tested.
- Reminder planning unit tests cover configurable pre-shift/start/end alarms, clock-in grace reminders, offset validation, and a shift crossing midnight. The nudge policy is tested against saved clock-in summaries/events; actual alarm delivery and personalized notification rendering remain device/OS dependent.
- The GitHub Actions run verifies the same JVM test, lint, and assembly tasks on Linux; it does not replace device instrumentation or runtime testing.
