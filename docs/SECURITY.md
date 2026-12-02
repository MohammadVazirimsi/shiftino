# Shiftino — Security & Privacy Architecture

---

## Security Directives

### 1. File Upload & XML XXE Prevention
- All uploaded streams enforce a maximum file size cap of 25 MB before processing.
- `DocumentBuilderFactory` in `ScheduleParser` is configured with strict XXE protection features:
  - `http://apache.org/xml/features/disallow-doctype-decl = true`
  - `http://xml.org/sax/features/external-general-entities = false`
  - `http://xml.org/sax/features/external-parameter-entities = false`
  - `http://javax.xml.XMLConstants/feature/secure-processing = true`

### 2. Anti-OOM Bitmap Downsampling
- Photos uploaded for OCR processing in `ImageScheduleParser` are inspected using `inJustDecodeBounds = true` and downsampled with `inSampleSize` (max dimension 2048px).
- Bitmaps are explicitly recycled immediately after input image creation.

### 3. Role-Based Access Control (RBAC)
- Roles: `ADMIN`, `HR_MANAGER`, `SUPERVISOR`, `ACCOUNTANT`, `EMPLOYEE`.
- Organization multi-tenancy ensures data separation between different company workspaces.

### 4. Event Idempotency & Replay Protection
- Every attendance event generated client-side carries a unique `eventUuid`.
- Re-transmitting or syncing the same event cannot produce duplicate records in Room database (`OnConflictStrategy.IGNORE`).
