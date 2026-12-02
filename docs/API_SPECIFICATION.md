# Shiftino — Multi-Tenant API Specification (OpenAPI / REST)

**Version:** v1  
**Content-Type:** `application/json`  
**Authentication:** `Bearer <JWT_TOKEN>`  

---

## Endpoint Summary

### 1. Attendance Events (`/api/v1/attendance/events`)
- `POST /api/v1/attendance/events`
  - **Headers:** `X-Idempotency-Key: <UUID>`
  - **Body:**
    ```json
    {
      "eventUuid": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
      "jalaliDate": "1405/09/05",
      "timestampEpochMillis": 1795500000000,
      "eventType": "CLOCK_IN",
      "exitReason": "PERSONAL",
      "source": "GPS",
      "latitude": 32.6546,
      "longitude": 51.6680,
      "accuracyMeters": 12.5,
      "locationQualityStatus": "GOOD"
    }
    ```
  - **Response:** `201 Created` / `200 OK` (idempotent duplicate)

- `GET /api/v1/attendance/events?jalaliDate=1405/09/05`
  - **Response:** `200 OK` (list of events for date)

### 2. Shift Schedules (`/api/v1/shifts`)
- `GET /api/v1/shifts?year=1405&month=9`
- `POST /api/v1/shifts/import` (Uploads Excel/CSV schedule stream)

### 3. Requests & Approvals (`/api/v1/requests`)
- `POST /api/v1/requests` (Submit leave / mission / overtime request)
- `GET /api/v1/requests/pending` (HR/Supervisor approval list)
- `POST /api/v1/requests/{id}/approve`
- `POST /api/v1/requests/{id}/reject`

### 4. Payroll & Payslips (`/api/v1/payroll`)
- `GET /api/v1/payroll/payslip?year=1405&month=9`
- `GET /api/v1/payroll/export/xlsx?year=1405&month=9` (Downloads 5-sheet OpenXML `.xlsx` file)
