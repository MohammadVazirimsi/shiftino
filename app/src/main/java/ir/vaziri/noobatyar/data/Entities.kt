package ir.vaziri.noobatyar.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "shifts")
data class ShiftEntity(
    @PrimaryKey val jalaliDate: String,
    val startTime: String?,
    val endTime: String?,
    val isOff: Boolean,
    val label: String = "شیفت اصلی",
    val note: String = ""
)

@Entity(tableName = "attendance")
data class AttendanceEntity(
    @PrimaryKey val jalaliDate: String,
    val actualStart: String = "",
    val actualEnd: String = "",
    val breakMinutes: Int = 0,
    val approvedOvertimeMinutes: Int = 0,
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
)

/**
 * Append-Only Attendance Event Store (WFM Enterprise Event Log).
 * `eventUuid` is the idempotency key used for offline sync de-duplication.
 * City, address, and coordinates stay null/blank when no real GPS fix exists,
 * and `locationQualityStatus` indicates the status (GOOD, LOW_ACCURACY, STALE, UNAVAILABLE).
 */
@Entity(
    tableName = "attendance_events",
    indices = [
        Index(value = ["eventUuid"], unique = true),
        Index(value = ["jalaliDate"]),
        Index(value = ["timestampEpochMillis"])
    ]
)
data class AttendanceEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventUuid: String = java.util.UUID.randomUUID().toString(),
    val profileId: Long = 1,
    val jalaliDate: String,
    val timestampEpochMillis: Long = System.currentTimeMillis(),
    val eventType: String,                             // EventType.code (CLOCK_IN, CLOCK_OUT, BREAK_START...)
    val exitReason: String = "PERSONAL",               // ExitReason.code
    val verificationStatus: String = "APPROVED",       // APPROVED, NEEDS_REVIEW, PENDING_APPROVAL, LEGACY
    val timeString: String = "",                       // HH:mm for display
    val source: String = "MANUAL",                     // MANUAL, GPS, QR, NFC, WIFI
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Float? = null,
    val locationTimestamp: Long? = null,
    val address: String = "",
    val cityName: String = "",
    val provinceName: String = "",
    val countryName: String = "",
    val workLocationId: Long? = null,
    val workLocationName: String = "",
    val distanceFromWorkplaceMeters: Float? = null,
    val isWithinGeofence: Boolean? = null,             // null = unknown / unverified
    val locationSource: String = "NONE",               // FUSED_CURRENT, NONE
    val permissionStatus: String = "UNKNOWN",          // GRANTED, DENIED, LOCATION_OFF, UNKNOWN
    val locationQualityStatus: String = "UNAVAILABLE",    // GOOD, LOW_ACCURACY, STALE, UNAVAILABLE, LEGACY_UNVERIFIED
    val googleMapsUrl: String = "",
    val note: String = "",
    val syncState: String = "PENDING",                 // PENDING, SYNCED
    val relatedEventId: Long? = null,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "hourly_leaves")
data class HourlyLeaveEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jalaliDate: String,
    val startTime: String,
    val endTime: String,
    val durationMinutes: Int,
    val isPaid: Boolean = false,
    val reason: String = "",
    val note: String = "",
    val status: String = "APPROVED" // PENDING, APPROVED, REJECTED
)

@Entity(tableName = "payroll_components")
data class PayrollComponentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String, // ADDITIVE, DEDUCTIVE
    val calculationType: String = "FIXED_AMOUNT", // FIXED_AMOUNT, PERCENTAGE, HOURLY, DAILY
    val amountRial: Long = 0L,
    val percentage: Double = 0.0,
    val isTaxable: Boolean = false,
    val isInsurable: Boolean = false,
    val isActive: Boolean = true
)

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val totalAmountRial: Long,
    val installmentsCount: Int,
    val installmentAmountRial: Long,
    val paidAmountRial: Long = 0L,
    val startDate: String,
    val status: String = "ACTIVE" // ACTIVE, PAUSED, SETTLED
)

@Entity(tableName = "work_locations")
data class WorkLocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val latitude: Double = 32.6546,
    val longitude: Double = 51.6680,
    val allowedRadiusMeters: Float = 150f,
    val wifiSsid: String = ""
)

@Entity(tableName = "organizations")
data class OrganizationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val registrationCode: String = "",
    val active: Boolean = true
)

@Entity(tableName = "branches")
data class BranchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val organizationId: Long,
    val name: String,
    val city: String = "",
    val address: String = ""
)

@Entity(tableName = "departments")
data class DepartmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val branchId: Long,
    val name: String
)

@Entity(tableName = "employees")
data class EmployeeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val departmentId: Long = 1,
    val fullName: String,
    val nationalId: String = "",
    val personnelNumber: String = "",
    val role: String = "EMPLOYEE", // ADMIN, HR_MANAGER, SUPERVISOR, EMPLOYEE, ACCOUNTANT
    val isActive: Boolean = true
)

@Entity(tableName = "requests")
data class RequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeId: Long = 1,
    val requestType: String,   // LEAVE_HOURLY, LEAVE_DAILY, MISSION, OVERTIME, CLOCK_CORRECTION
    val jalaliDate: String,
    val startTime: String = "",
    val endTime: String = "",
    val reason: String = "",
    val note: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val approvedBy: String = "",
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actionType: String,    // INSERT, UPDATE, DELETE, IMPORT, EXPORT, RECORD_CLOCK
    val entityName: String,
    val entityId: String,
    val description: String,
    val performedBy: String = "USER",
    val timestampEpochMillis: Long = System.currentTimeMillis()
)
