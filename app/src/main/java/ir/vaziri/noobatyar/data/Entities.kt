package ir.vaziri.noobatyar.data

import androidx.room.Entity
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

@Entity(tableName = "attendance_events")
data class AttendanceEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jalaliDate: String,
    val timestampEpochMillis: Long = System.currentTimeMillis(),
    val eventType: String, // CLOCK_IN, CLOCK_OUT, BREAK_START, BREAK_END, PERSONAL_EXIT, PERSONAL_RETURN, MISSION_START, MISSION_ARRIVAL, MISSION_END, MISSION_RETURN, ATTENDANCE_CORRECTION
    val timeString: String = "", // HH:mm
    val source: String = "MANUAL", // MANUAL, GPS, QR, NFC, WIFI
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Float? = null,
    val cityName: String = "اصفهان",
    val provinceName: String = "اصفهان",
    val address: String = "دفتر مرکزی",
    val isWithinGeofence: Boolean = true,
    val distanceFromWorkplaceMeters: Float = 0f,
    val googleMapsUrl: String = "",
    val note: String = ""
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
    val latitude: Double = 32.6546, // Isfahan
    val longitude: Double = 51.6680,
    val allowedRadiusMeters: Float = 150f,
    val wifiSsid: String = ""
)
