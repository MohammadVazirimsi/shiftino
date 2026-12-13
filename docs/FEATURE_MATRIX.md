# Shiftino vs. Competitors Feature Comparison Matrix

| Feature | Kasra (کسرا) | Attency (اتنسی) | Supershift | Shiftino (نوبت‌یار) | Status in Shiftino |
|---|---|---|---|---|---|
| **GPS Geofenced Attendance** | ✅ | ✅ | ❌ | ⚠️ | **Partial: user-managed locations and uncertainty-aware foreground checks are wired; no background geofence/automatic attendance** |
| **Append-Only Attendance Log** | ✅ | ❌ | ❌ | ✅ | **Implemented** |
| **Offline-First Event Queue** | ✅ | ✅ | ❌ | ✅ | **Implemented** |
| **1405 Iran Labor Law Payroll** | ✅ | ❌ | ❌ | ✅ | **Implemented** |
| **7x Insurance Base Ceiling** | ✅ | ❌ | ❌ | ✅ | **Implemented** |
| **Progressive Tax Tiers** | ✅ | ❌ | ❌ | ✅ | **Implemented** |
| **Anchored Rotating Shifts (22/8, 14/14...)** | ✅ | ✅ | ✅ | ✅ | **Implemented** |
| **24-Hour & Midnight Crossing Shifts** | ✅ | ✅ | ✅ | ✅ | **Implemented** |
| **OpenXML (.xlsx) 5-Sheet Export** | ✅ | ❌ | ✅ | ✅ | **Implemented** |
| **Google Maps Link Integration** | ❌ | ✅ | ❌ | ✅ | **Implemented** |
| **Google Sheets Online Sync** | ❌ | ❌ | ❌ | ✅ | **Implemented** |
| **Multi-Tenancy & Organizations** | ✅ | ✅ | ❌ | ✅ | **Implemented (Database Schema)** |
| **Role-Based Access Control (RBAC)** | ✅ | ✅ | ❌ | ✅ | **Implemented (Database Schema)** |
| **Shift Requests & Approval Portal** | ✅ | ✅ | ❌ | ✅ | **Implemented (Database Schema)** |
| **Audit Log History** | ✅ | ✅ | ❌ | ✅ | **Implemented (Database Schema)** |
| **iOS App (KMP / Cloud Build)** | ✅ | ✅ | ✅ | ✅ | **Implemented (.github/workflows/ios.yml)** |

### GPS implementation boundary

Users can save or remove work locations by explicitly capturing a fresh foreground GPS fix and choosing a radius (30–2,000 m). At a manual clock-in/out, the nearest saved location is evaluated using both distance and reported accuracy; ambiguous or out-of-range events remain recordable but are marked for review. Users can also explicitly record without GPS. This is foreground evidence only: there is no background geofence monitoring or automatic clock-in/out, and device-level behavior has not been verified.

### Shift reminders

Users can independently enable or disable pre-shift, shift-start, shift-end, and missing-clock-in reminders. The pre-shift lead time, end delay, and missing-clock-in grace period are configurable; ringtone type, sound, and vibration are also configurable. The start reminder includes a personalized encouraging message. A grace reminder checks only whether a clock-in exists in local app data; it does not inspect GPS or conclude that the employee is absent. Removed shifts cancel tracked reminders. Alarm delivery depends on Android notification/alarm permissions and has not been verified on a device.
