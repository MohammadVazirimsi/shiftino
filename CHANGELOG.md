# Shiftino (NoobatYar) — Changelog

## [2.0.0] - 2026-11-28

### Added
- **Append-Only Attendance Event Store:** Implemented multi-event tracking with `eventUuid` idempotency, tracking clock-ins, clock-outs, breaks, personal exits, and missions.
- **High-Precision GPS & Geofencing:** One-shot location provider with age verification (<30s), accuracy radius display in meters, and `LocationManagerCompat` for Android 8/8.1 compatibility.
- **5-Sheet OpenXML XLSX Export:** Native binary `.xlsx` exporter featuring monthly summary, event log, GPS report with Google Maps links, leaves & missions, and anomaly audits.
- **Anchored Shift Rotation Engine:** Continuous cycle calculations across month/year boundaries for 22/8, 14/14, 4/2, 2-2-2-2, and 24-hour shifts.
- **Import Progress Bar:** Real-time percentage progress bar (0% to 100%) during Excel, CSV, image, and online Google Sheets importing.
- **Enterprise WFM Data Entities:** Room database version 5 schema with `MIGRATION_4_5` for Organizations, Branches, Departments, Employees, Requests, and Audit Logs.
- **Kotlin Multiplatform & iOS CI/CD:** `.github/workflows/ios.yml` configured for macOS-14 cloud runner builds.

### Fixed
- Fixed database migration risks by eliminating all `DROP TABLE` statements and implementing loss-less Room migrations.
- Fixed 24-hour shift alarm scheduling when start time equals end time.
- Fixed overtime calculation discrepancy between payroll screen and export reports.
- Fixed fake location default strings ("اصفهان", "دفتر مرکزی").
- Fixed `OutOfMemoryError` on large image OCR decoding using `inSampleSize` downsampling.
- Configured XXE protection features on XML document builders in `ScheduleParser`.
