package ir.vaziri.noobatyar.domain

import ir.vaziri.noobatyar.data.AttendanceEntity
import ir.vaziri.noobatyar.data.AttendanceEventEntity
import ir.vaziri.noobatyar.data.HourlyLeaveEntity
import ir.vaziri.noobatyar.data.LoanEntity
import ir.vaziri.noobatyar.data.PayrollComponentEntity
import ir.vaziri.noobatyar.data.ShiftEntity
import ir.vaziri.noobatyar.data.UserPreferences
import ir.vaziri.noobatyar.data.WorkLocationEntity

object BackupManager {

    data class CompleteBackupData(
        val version: Int = 2,
        val exportedAtEpochMillis: Long = System.currentTimeMillis(),
        val preferences: UserPreferences,
        val shifts: List<ShiftEntity> = emptyList(),
        val attendance: List<AttendanceEntity> = emptyList(),
        val attendanceEvents: List<AttendanceEventEntity> = emptyList(),
        val payrollComponents: List<PayrollComponentEntity> = emptyList(),
        val loans: List<LoanEntity> = emptyList(),
        val workLocations: List<WorkLocationEntity> = emptyList(),
        val hourlyLeaves: List<HourlyLeaveEntity> = emptyList()
    )

    fun createBackupSummary(shifts: List<ShiftEntity>, attendance: List<AttendanceEntity>): String {
        return "تعداد شیفت‌ها: ${shifts.size} | کارکردهای ثبت‌شده: ${attendance.size}"
    }

    fun createBackupText(
        preferences: UserPreferences,
        shifts: List<ShiftEntity>,
        attendance: List<AttendanceEntity>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("--- SHIFTINO BACKUP V2 ---")
        sb.appendLine("NAME:${preferences.displayName}")
        sb.appendLine("BASE_WAGE_RIAL:${preferences.monthlyBaseWageRial}")
        sb.appendLine("TOTAL_SHIFTS:${shifts.size}")
        sb.appendLine("TOTAL_ATTENDANCE:${attendance.size}")
        sb.appendLine("--- SHIFTS ---")
        shifts.forEach { s ->
            sb.appendLine("${s.jalaliDate},${s.startTime ?: ""},${s.endTime ?: ""},${s.isOff},${s.label}")
        }
        sb.appendLine("--- ATTENDANCE ---")
        attendance.forEach { a ->
            sb.appendLine("${a.jalaliDate},${a.actualStart},${a.actualEnd},${a.breakMinutes},${a.approvedOvertimeMinutes}")
        }
        return sb.toString()
    }

    fun parseBackupText(text: String): Pair<List<ShiftEntity>, List<AttendanceEntity>>? {
        if (!text.contains("--- SHIFTINO BACKUP")) return null
        val shifts = mutableListOf<ShiftEntity>()
        val attendance = mutableListOf<AttendanceEntity>()

        var section = ""
        text.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed == "--- SHIFTS ---") { section = "SHIFTS"; return@forEach }
            if (trimmed == "--- ATTENDANCE ---") { section = "ATTENDANCE"; return@forEach }

            if (section == "SHIFTS" && trimmed.contains(",")) {
                val parts = trimmed.split(',')
                if (parts.size >= 5) {
                    shifts.add(ShiftEntity(parts[0], parts[1].ifBlank { null }, parts[2].ifBlank { null }, parts[3].toBoolean(), parts[4]))
                }
            } else if (section == "ATTENDANCE" && trimmed.contains(",")) {
                val parts = trimmed.split(',')
                if (parts.size >= 5) {
                    attendance.add(AttendanceEntity(parts[0], parts[1], parts[2], parts[3].toIntOrNull() ?: 0, parts[4].toIntOrNull() ?: 0))
                }
            }
        }
        return shifts to attendance
    }
}
