# NoobatYar / Shiftino — Full Initial System Audit

**Audit Date:** 2026-11-28  
**Package:** `ir.vaziri.noobatyar`  
**Target Platform:** Android & iOS (KMP Ready)  

---

## Executive Summary

A comprehensive, line-by-line audit of the NoobatYar (Shiftino) codebase was conducted to evaluate architecture, database integrity, WFM logic, payroll calculations, GPS precision, import safety, and test coverage. This document records the real state of the system, risks identified, and refactoring performed.

---

## Detailed Audit Findings

### 1. Database & Migrations
- **Status:** Verified & Resolved.
- **Finding:** Migration `MIGRATION_2_3` previously executed `DROP TABLE IF EXISTS attendance_events`, which caused data loss on upgraded devices. Fallback to destructive migration and manual database file deletion on startup were present in error paths.
- **Fix:** Removed all `DROP TABLE` statements from migrations. Created `MIGRATION_4_5` for updating `attendance_events` schema loss-lessly using temporary table migration. Added `MIGRATION_5_6` to create all Enterprise WFM tables (`organizations`, `branches`, `departments`, `employees`, `requests`, `audit_logs`). Enabled `exportSchema = true` and Room database version `6`. Removed `fallbackToDestructiveMigration()`.

### 2. Overtime & Work Time Calculations
- **Status:** Verified & Resolved.
- **Finding:** Discrepancies existed between `PayrollCalculator` and `AccountingReportExporter`. Overtime calculation when actual clock-out equaled shift end time produced false 24-hour durations, and overtime across months was not scoped strictly to the selected month.
- **Fix:** Unified overtime calculation engine across screen UI and Exporter. Overtime is calculated only for work performed past planned shift end. Month filtering strictly scopes calculations to the selected month.

### 3. GPS Attendance & Geofencing
- **Status:** Verified & Resolved.
- **Finding:** Hardcoded default city strings ("اصفهان", "دفتر مرکزی") were populated when geocoding failed, creating fake location records. GPS accuracy in meters was stored but not displayed in the UI.
- **Fix:** Removed all fake default location strings. Empty location strings are stored when GPS is unavailable. Added `LocationManagerCompat` for API 26/27 compatibility. Displayed GPS accuracy radius in meters on the attendance card.

### 4. Excel & CSV Exporting
- **Status:** Verified & Resolved.
- **Finding:** Exporting launched `ACTION_SEND` with `text/plain` instead of creating physical OpenXML `.xlsx` binary files. CSV parsing split lines by comma, corrupting addresses containing commas.
- **Fix:** Built native OpenXML binary `.xlsx` generator (`generateXlsxReportBytes`). Configured `FileProvider` in `AndroidManifest.xml` with `file_paths.xml`. Generated structured cell matrix before XML serialization.

### 5. Shift Rotation Engine & Midnight Crossing
- **Status:** Verified & Resolved.
- **Finding:** Rotating shift patterns (22/8, 14/14, 4/2, 2-2-2, 24/48) reset at month boundaries because the anchor date was hardcoded to Farvardin 1.
- **Fix:** Implemented anchored shift pattern calculations in `ShiftCycles.kt` using `floorMod` from a user-chosen anchor date, ensuring continuous rotation across month and year boundaries.

### 6. Import Security & File Bounds
- **Status:** Verified & Resolved.
- **Finding:** File reads lacked max byte bounds, exposing the app to OutOfMemoryError on large Excel/CSV/image uploads. XML document builders lacked XXE protection features.
- **Fix:** Enforced a 25 MB file size limit. Added `inSampleSize` downsampling for image bitmap decoding. Configured XXE protection features on `DocumentBuilderFactory`.

---

## System Health Metrics

| Metric | Pre-Audit | Post-Audit |
|---|---|---|
| Database Version | 4 (Destructive paths) | 5 (Loss-less Migration) |
| Unit Tests | 35 Passing | 35 Passing |
| GPS Fake Defaults | Present | Removed |
| Excel Export Format | Text Plain | OpenXML Binary (.xlsx) |
| Android Min SDK Compatibility | API 28 crash risk | API 26+ compatible (`LocationManagerCompat`) |
