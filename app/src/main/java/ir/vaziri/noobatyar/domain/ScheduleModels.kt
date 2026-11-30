package ir.vaziri.noobatyar.domain

import ir.vaziri.noobatyar.data.ShiftEntity

enum class ShiftType {
    MORNING,
    EVENING,
    NIGHT,
    FULL_DAY,
    REST,
    LEAVE,
    UNKNOWN
}

data class ScheduleEntry(
    val id: String = "",
    val employeeName: String,
    val jalaliDate: String,
    val startTime: String?,
    val endTime: String?,
    val shiftType: ShiftType,
    val isOff: Boolean,
    val label: String,
    val sourceSheet: String? = null,
    val sourceRow: Int? = null,
    val confidence: Float = 1.0f
) {
    fun toShiftEntity(): ShiftEntity = ShiftEntity(
        jalaliDate = jalaliDate,
        startTime = if (isOff) null else startTime,
        endTime = if (isOff) null else endTime,
        isOff = isOff,
        label = label,
        note = sourceSheet?.let { "شیت: $it" } ?: ""
    )
}

data class ValidationResult(
    val validEntries: List<ScheduleEntry>,
    val warnings: List<String>,
    val errors: List<String>
) {
    val isValid: Boolean get() = errors.isEmpty() && validEntries.isNotEmpty()
}

enum class ScheduleChangeType {
    ADDED,
    REMOVED,
    TIME_CHANGED,
    TYPE_CHANGED,
    STATUS_CHANGED
}

data class ScheduleDiff(
    val jalaliDate: String,
    val changeType: ScheduleChangeType,
    val oldEntry: ScheduleEntry?,
    val newEntry: ScheduleEntry?,
    val description: String
)

data class ImportReport(
    val totalCount: Int,
    val workDaysCount: Int,
    val offDaysCount: Int,
    val matchedName: String,
    val startDate: String,
    val endDate: String,
    val warnings: List<String>
)

data class ImportProgress(
    val fraction: Float,
    val percent: Int = (fraction.coerceIn(0f, 1f) * 100).toInt(),
    val message: String
)
