# Shiftino (NoobatYar) — System Architecture Specification

**Package:** `ir.vaziri.noobatyar`  
**Architecture:** Clean Architecture + Offline-First Event-Sourced WFM Engine  
**Multiplatform Target:** Android (Jetpack Compose) & iOS (KMP / SwiftUI Ready)  

---

## Architectural Layers

```
                             [ Presentation Layer ]
                       Jetpack Compose / SwiftUI (iOS)
                                     │
                                     ▼
                              [ Domain Layer ]
      ┌──────────────────────────────┼──────────────────────────────┐
      ▼                              ▼                              ▼
[ WorkTimeEngine ]          [ PayrollCalculator ]          [ AttendanceStateMachine ]
      │                              │                              │
      └──────────────────────────────┼──────────────────────────────┘
                                     ▼
                               [ Data Layer ]
                    Room Database + DataStore + LocationProvider
```

### 1. Presentation Layer (`ir.vaziri.noobatyar.ui`)
- Built with **Jetpack Compose / Material 3** supporting full RTL layout and Light/Dark themes.
- Screens: `DashboardScreen`, `CalendarScreen`, `AttendanceScreen`, `PayrollScreen`, `SettingsScreen`.
- State Management: Reactive `StateFlow` streams collected safely with `collectAsState()`.

### 2. Domain Layer (`ir.vaziri.noobatyar.domain`)
- **Pure Kotlin** with zero Android framework dependencies, making it 100% reusable in iOS via Kotlin Multiplatform.
- Components:
  - `JalaliDate`: Persian Jalali calendar arithmetic and date keys.
  - `PayrollCalculator`: 1405 Iran Labor Law salary engine.
  - `AttendanceStateMachine`: Attendance transition logic and home button actions.
  - `WorkTimeEngine`: Shift duration, night work overlap, lateness, and overtime.
  - `GeoPolicy`: Geofence evaluation and GPS quality classification.
  - `ShiftCycles`: Anchored shift rotation pattern calculator.
  - `ScheduleParser`: Anti-XXE Excel/CSV/Google Sheets parser.
  - `BackupManager`: JSON/Text backup serialization and parsing.

### 3. Data Layer (`ir.vaziri.noobatyar.data`)
- **Room Database (`NoobatYarDatabase`)**: Local SQLite database with version 6 schema.
- **Append-Only Attendance Event Store (`AttendanceEventEntity`)**: Immutable event log storing UUIDs, timestamps, coordinates, accuracy, geofence status, and verification states.
- **DataStore Preferences (`UserPreferences`)**: Reactive local user preferences.
- **Location Provider (`ir.vaziri.noobatyar.location`)**: One-shot foreground FusedLocationProviderClient client with reverse geocoding; no background location permission or monitoring.
- **Location fix policy**: Rejects invalid or future/stale fixes (older than 30 seconds); work-location capture additionally requires reported accuracy of 50 m or better.
- **Foreground geofence assessment**: At a manual attendance action, configured work locations are checked against the fresh fix and its reported accuracy. Outside or inconclusive results are retained as review evidence, not treated as physical-presence proof.
- **Reminder scheduling**: `ShiftAlarmScheduler` plans local alarms from preferences; a grace-period reminder checks the local clock-in summary/event log only.
- **Reminder reconciliation**: previously scheduled shift dates are tracked locally; removed shifts and disabled reminders cancel stale alarms. Sound and vibration preferences are carried into pending reminders and represented by separate Android notification channels.
- **Alarm access**: exact reminders use `SCHEDULE_EXACT_ALARM` when allowed and fall back to inexact reminders otherwise; the restricted `USE_EXACT_ALARM` permission is not declared. Scheduling failures are logged.
- **Report sharing**: XLSX files are written only under the app cache `exports/` directory and the `FileProvider` exposes only that path. Reminder notifications use private lock-screen visibility.
- **Export failure handling**: report generation and sharing run in the calling Compose scope; asynchronous failures are logged and shown to the user rather than escaping as uncaught coroutine exceptions.
