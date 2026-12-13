# Shiftino vs. Competitors Feature Comparison Matrix

| Feature | Kasra (کسرا) | Attency (اتنسی) | Supershift | Shiftino (نوبت‌یار) | Status in Shiftino |
|---|---|---|---|---|---|
| **GPS Geofenced Attendance** | ✅ | ✅ | ❌ | ⚠️ | **Partial: foreground, one-shot GPS exists; geofence configuration and background attendance are not wired** |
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

Shiftino currently requests a fresh foreground location for a manual attendance action. A user can explicitly turn GPS off and record manually. Work-location/radius configuration is not connected to the attendance flow, and there is no background geofence monitoring or automatic clock-in/out. Do not treat geofenced attendance as implemented or verified.
