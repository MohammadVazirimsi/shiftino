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
- **Room Database (`NoobatYarDatabase`)**: Local SQLite database with version 5 schema.
- **Append-Only Attendance Event Store (`AttendanceEventEntity`)**: Immutable event log storing UUIDs, timestamps, coordinates, accuracy, geofence status, and verification states.
- **DataStore Preferences (`UserPreferences`)**: Reactive local user preferences.
- **Location Provider (`ir.vaziri.noobatyar.location`)**: One-shot FusedLocationProviderClient client with reverse geocoding.
