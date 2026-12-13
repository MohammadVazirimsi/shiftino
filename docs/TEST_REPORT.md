# Shiftino — Test Suite & Quality Report

**Date:** 2026-12-13
**Execution Command:** `.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleRelease`
**Status:** **49 unit tests passed, 0 failed, 0 skipped; lint and debug/release assembly succeeded locally after the approximate-location permission changes**
**Current branch CI:** On commit `5a91468`, the [push-triggered Android CI](https://github.com/MohammadVazirimsi/shiftino/actions/runs/49089322449) and [combined Android/iOS workflow](https://github.com/MohammadVazirimsi/shiftino/actions/runs/49089326161) succeeded. The [PR-triggered Android CI](https://github.com/MohammadVazirimsi/shiftino/actions/runs/49089326201) failed with exit code 1; GitHub exposed no actionable log details, so the failure is unresolved.

---

## Unit Test Coverage Breakdown

| Test Class | Category | Passed | Result |
|---|---|---|---|
| `AccountingReportExporterTest` | CSV/XLSX export content | 1 | PASS |
| `AttendanceNudgePolicyTest` | Avoiding false missing-clock-in reminders | 2 | PASS |
| `AttendanceTransitionPolicyTest` | Clock-in/out transition validation | 3 | PASS |
| `AttendanceVerificationServiceTest` | GPS radius/accuracy assessment and verification policy | 6 | PASS |
| `DatabaseMigrationTest` | Migration compatibility and data preservation | 2 | PASS |
| `JalaliDateTest` | Calendar conversion and leap-year cases | 3 | PASS |
| `LicenseValidationTest` | License activation/extension | 1 | PASS |
| `LocationFixPolicyTest` | Freshness, coordinate validity and GPS accuracy | 2 | PASS |
| `PayrollCalculatorTest` | Overtime, night work, payroll, tax and insurance | 7 | PASS |
| `ScheduleDiffEngineTest` | Schedule change detection | 1 | PASS |
| `ScheduleParserImportFixesTest` | CSV encodings, names, date/time parsing and invalid files | 9 | PASS |
| `ScheduleParserTest` | CSV/Excel and Google Sheets parsing | 5 | PASS |
| `ShiftAlarmSchedulerTest` | Reminder preferences, offsets, stale alarm dates and overnight shifts | 4 | PASS |
| `WorkTimeCalculatorTest` | Work session duration | 1 | PASS |
| `ExampleUnitTest` | Existing template tests | 2 | PASS |

---

## Coverage verified in the current suite

- Valid and invalid attendance transition sequences.
- Foreground geofence calculations account for location accuracy; boundary uncertainty and unavailable accuracy are not reported as confirmed presence.
- GPS fixes older than 30 seconds, future-dated fixes, invalid coordinates, and invalid accuracy values are rejected by the location-fix policy.
- Approximate location permission is accepted for foreground attendance and workplace capture; it requests balanced-power location rather than high accuracy. The actual reported accuracy is retained so uncertain/out-of-radius events can be marked for review. This path was compile/build checked, but has no dedicated permission-flow unit or device test.
- Reminder planning supports independent pre-start/start/end toggles, adjustable offsets, clock-in grace reminders, and overnight shifts.
- Payroll unit tests cover overtime, night-work overlap, and configured deductions.
- Export and parser tests cover CSV/XLSX and representative malformed inputs.
- After the latest code changes, the full command above passed locally: 49 tests, 0 failures/errors/skips; lint and both APK assemblies succeeded.

## Additional static fixes in this pass

- XLSX export work is scoped to the Compose lifecycle; asynchronous errors are logged and shown in the UI instead of escaping the outer synchronous `try/catch`.
- Shared reports are restricted to `cache/exports/` in `FileProvider`; broad external-storage exposure was removed.
- Reminder notification content is private on the lock screen. `USE_EXACT_ALARM` was removed; exact alarms continue to depend on user-granted `SCHEDULE_EXACT_ALARM`, with an inexact fallback.
- Alarm schedule/cancel errors are now logged, including failures of the inexact scheduling fallback.
- Sound/vibration preferences now travel with scheduled alarms into distinct Android channels. Removed dates are reconciled and stale pending reminders canceled.
- Attendance events recorded without a usable GPS fix are marked for review whenever work locations are configured; policy cases have unit-test coverage.
- Fine and approximate location permissions are both requested by attendance and workplace settings. Coarse-only access remains explicitly approximate and uses balanced-power location requests.
- The app no longer locks itself to portrait orientation, and wide-screen content is centered with a maximum width.
- Boot-receiver actions are validated and asynchronous receiver/worker failures are logged rather than escaping as uncaught coroutine exceptions.

## Verification limits

- These results are local JVM unit tests, Android lint, and debug/release APK assembly. No Android device or emulator was connected, so UI instrumentation, real GPS behavior, background execution, and install/runtime startup were not tested.
- Reminder planning unit tests cover configurable pre-shift/start/end alarms, clock-in grace reminders, offset validation, and a shift crossing midnight. The nudge policy is tested against saved clock-in summaries/events; actual alarm delivery and personalized notification rendering remain device/OS dependent.
- CI outcomes conflict for the exact same commit: push-triggered Android and combined Android/iOS workflows passed, while PR-triggered Android failed with a generic exit-code annotation. The failure is unresolved, so PR checks are not fully green even though the same Android workflow passed for the push event.
- No Android device or emulator was available, so approximate/fine permission flows, real GPS, background execution, alarm delivery, and runtime UI behavior remain unverified on hardware.
