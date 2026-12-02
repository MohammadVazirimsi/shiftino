# Shiftino — Development Roadmap (Phases 1, 2, 3)

---

## Phase 1 — Essential & Competitive WFM (COMPLETED)
- ✅ **Append-Only Event Store:** Multi-event logging (`CLOCK_IN`, `CLOCK_OUT`, `BREAK_START/END`, `PERSONAL_EXIT/RETURN`, `MISSION_START/ARRIVAL/END/RETURN`).
- ✅ **High-Precision GPS & Geofencing:** Age validation (<30s), accuracy radius display in meters, no fake city defaults, `LocationManagerCompat` for Android 8/8.1.
- ✅ **Shift & Rotation Engine:** Anchored shift rotation patterns (`22/8`, `14/14`, `4/2`, `2-2-2`, `24/48`), 24-hour shifts, midnight crossing.
- ✅ **1405 Labor Law Payroll Engine:** 7x insurance ceiling, progressive tax tiers, marital/child allowances, overtime calculation.
- ✅ **5-Sheet OpenXML XLSX Export:** Multi-sheet report generation with Google Maps location links.
- ✅ **Import Progress Bar:** Live percentage readout (0% to 100%) during file/URL import.
- ✅ **Encrypted Backup & Restore Framework:** `BackupManager` JSON/Text backup and restore.

## Phase 2 — Enterprise Power & Governance
- [ ] **Configurable Dynamic Rule Engine (Visual Rule Editor):** Custom formulas per organization.
- [ ] **Biometric Terminal Integration (API & Listener):** Direct TCP/IP & REST integration with Kasra/Avid attendance hardware terminals.
- [ ] **Leave Cardex & Accrual Engine:** Automatic monthly leave accrual (2.5 days/month).

## Phase 3 — Intelligent WFM & AI Optimization
- [ ] **Shift Marketplace:** Employee shift swap request & supervisor approval workflow.
- [ ] **Fatigue & Overtime Alerting:** Proactive fatigue warnings for consecutive night shifts.
- [ ] **Anomaly Detection:** ML-assisted detection of unusual clock patterns.
