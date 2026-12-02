# Shiftino (NoobatYar) — Database Design Specification

**Database Engine:** SQLite / Room Database  
**Current Schema Version:** 5  
**Export Schema Enabled:** `true`  

---

## Entity Schema & Tables

### 1. `shifts` Table
Stores planned shifts per Jalali date key (`YYYY/MM/DD`).
- `jalaliDate` (TEXT PRIMARY KEY)
- `startTime` (TEXT, HH:mm)
- `endTime` (TEXT, HH:mm)
- `isOff` (INTEGER / BOOLEAN)
- `label` (TEXT)
- `note` (TEXT)

### 2. `attendance` Table
Legacy summary table maintained for backward compatibility.
- `jalaliDate` (TEXT PRIMARY KEY)
- `actualStart` (TEXT, HH:mm)
- `actualEnd` (TEXT, HH:mm)
- `breakMinutes` (INTEGER)
- `approvedOvertimeMinutes` (INTEGER)
- `updatedAtEpochMillis` (INTEGER)

### 3. `attendance_events` Table (Append-Only Event Store)
Immutable log of all clock actions with unique idempotency key (`eventUuid`).
- `id` (INTEGER PRIMARY KEY AUTOINCREMENT)
- `eventUuid` (TEXT, UNIQUE INDEX)
- `profileId` (INTEGER)
- `jalaliDate` (TEXT, INDEX)
- `timestampEpochMillis` (INTEGER, INDEX)
- `eventType` (TEXT): `CLOCK_IN`, `CLOCK_OUT`, `BREAK_START`, `BREAK_END`, `PERSONAL_EXIT`, `PERSONAL_RETURN`, `MISSION_START`, `MISSION_ARRIVAL`, `MISSION_END`, `MISSION_RETURN`, `ATTENDANCE_CORRECTION`
- `exitReason` (TEXT)
- `verificationStatus` (TEXT): `APPROVED`, `NEEDS_REVIEW`, `PENDING_APPROVAL`, `LEGACY`
- `timeString` (TEXT, HH:mm)
- `source` (TEXT): `MANUAL`, `GPS`, `QR`, `NFC`, `WIFI`
- `latitude` (REAL)
- `longitude` (REAL)
- `accuracyMeters` (REAL)
- `locationTimestamp` (INTEGER)
- `address` (TEXT)
- `cityName` (TEXT)
- `provinceName` (TEXT)
- `countryName` (TEXT)
- `workLocationId` (INTEGER)
- `workLocationName` (TEXT)
- `distanceFromWorkplaceMeters` (REAL)
- `isWithinGeofence` (INTEGER)
- `locationSource` (TEXT)
- `permissionStatus` (TEXT)
- `locationQualityStatus` (TEXT): `GOOD`, `LOW_ACCURACY`, `STALE`, `UNAVAILABLE`
- `googleMapsUrl` (TEXT)
- `note` (TEXT)
- `syncState` (TEXT): `PENDING`, `SYNCED`
- `createdAtEpochMillis` (INTEGER)

### 4. `payroll_components` Table
Custom additive (+) or deductive (-) salary line items.
- `id` (INTEGER PRIMARY KEY AUTOINCREMENT)
- `title` (TEXT)
- `type` (TEXT): `ADDITIVE`, `DEDUCTIVE`
- `amountRial` (INTEGER)
- `isActive` (INTEGER)

### 5. `work_locations` Table
Geofenced company workplace locations.
- `id` (INTEGER PRIMARY KEY AUTOINCREMENT)
- `title` (TEXT)
- `latitude` (REAL)
- `longitude` (REAL)
- `allowedRadiusMeters` (REAL)
- `wifiSsid` (TEXT)

---

## Room Migrations
- `MIGRATION_1_2`: Creates `attendance_events`, `payroll_components`, `loans`, `work_locations`.
- `MIGRATION_2_3`: Preserves `attendance_events` without dropping tables.
- `MIGRATION_3_4`: Creates `hourly_leaves`.
- `MIGRATION_4_5`: Upgrades `attendance_events` schema to full event log with `eventUuid` unique index and timestamp indices.
