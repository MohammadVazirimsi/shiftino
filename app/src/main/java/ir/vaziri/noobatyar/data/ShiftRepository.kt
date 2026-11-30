package ir.vaziri.noobatyar.data

import ir.vaziri.noobatyar.domain.JalaliDate
import java.time.DayOfWeek
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

class ShiftRepository(
    private val shiftDao: ShiftDao,
    private val attendanceDao: AttendanceDao,
    private val payrollComponentDao: PayrollComponentDao,
    private val loanDao: LoanDao,
    private val workLocationDao: WorkLocationDao,
    private val attendanceEventDao: AttendanceEventDao,
    private val hourlyLeaveDao: HourlyLeaveDao
) {
    val shifts: Flow<List<ShiftEntity>> = shiftDao.observeAll().catch { emit(emptyList()) }
    val attendance: Flow<List<AttendanceEntity>> = attendanceDao.observeAll().catch { emit(emptyList()) }
    val payrollComponents: Flow<List<PayrollComponentEntity>> = payrollComponentDao.observeAll().catch { emit(emptyList()) }
    val loans: Flow<List<LoanEntity>> = loanDao.observeAll().catch { emit(emptyList()) }
    val workLocations: Flow<List<WorkLocationEntity>> = workLocationDao.observeAll().catch { emit(emptyList()) }
    val hourlyLeaves: Flow<List<HourlyLeaveEntity>> = hourlyLeaveDao.observeAll().catch { emit(emptyList()) }
    val attendanceEvents: Flow<List<AttendanceEventEntity>> = attendanceEventDao.observeAll().catch { emit(emptyList()) }

    suspend fun saveShift(shift: ShiftEntity) = shiftDao.upsert(shift)
    suspend fun saveShifts(shifts: List<ShiftEntity>) = shiftDao.upsertAll(shifts)
    suspend fun saveImportedShifts(importedShifts: List<ShiftEntity>) {
        if (importedShifts.isEmpty()) return
        val monthPatterns = importedShifts.map { it.jalaliDate.take(7) }.distinct()
        monthPatterns.forEach { pattern ->
            shiftDao.deleteForMonth("$pattern/%")
        }
        shiftDao.upsertAll(importedShifts)
    }
    suspend fun saveAttendance(record: AttendanceEntity) = attendanceDao.upsert(record)
    suspend fun getAttendance(date: String): AttendanceEntity? = attendanceDao.get(date)
    suspend fun getShiftsOnce(): List<ShiftEntity> = shiftDao.getAllOnce()

    suspend fun savePayrollComponent(component: PayrollComponentEntity) = payrollComponentDao.upsert(component)
    suspend fun deletePayrollComponent(id: Long) = payrollComponentDao.delete(id)

    suspend fun saveLoan(loan: LoanEntity) = loanDao.upsert(loan)
    suspend fun deleteLoan(id: Long) = loanDao.delete(id)

    suspend fun saveWorkLocation(location: WorkLocationEntity) = workLocationDao.upsert(location)
    suspend fun deleteWorkLocation(id: Long) = workLocationDao.delete(id)

    suspend fun saveHourlyLeave(leave: HourlyLeaveEntity) = hourlyLeaveDao.insert(leave)
    suspend fun deleteHourlyLeave(id: Long) = hourlyLeaveDao.delete(id)

    suspend fun recordAttendanceEvent(event: AttendanceEventEntity): Long = attendanceEventDao.insert(event)

    suspend fun clearAllShifts() = shiftDao.deleteAll()
    suspend fun clearMonthShifts(year: Int, month: Int) {
        val pattern = "%04d/%02d/%%".format(year, month)
        shiftDao.deleteForMonth(pattern)
    }
    suspend fun clearAllAttendance() {
        attendanceDao.deleteAll()
        attendanceEventDao.deleteAll()
    }

    suspend fun seedInitialDataIfEmpty() {
        if (shiftDao.count() == 0) {
            generateTemplateForMonth(1405, 9)
        }
    }

    suspend fun generateTemplateForMonth(year: Int, month: Int) {
        val daysInMonth = JalaliDate.monthLength(year, month)
        val templateShifts = (1..daysInMonth).map { day ->
            val dateObj = JalaliDate(year, month, day)
            val date = dateObj.key()
            val isFriday = (dateObj.dayOfWeek() == DayOfWeek.FRIDAY)
            if (isFriday) {
                ShiftEntity(date, null, null, true, "استراحت")
            } else {
                ShiftEntity(date, "08:00", "16:00", false, "شیفت کاری")
            }
        }
        shiftDao.upsertAll(templateShifts)
    }

    suspend fun generateRotationPattern(
        year: Int,
        month: Int,
        patternType: String
    ) {
        val daysInMonth = JalaliDate.monthLength(year, month)
        val anchorDate = JalaliDate(year, 1, 1)
        val shiftsList = mutableListOf<ShiftEntity>()

        for (day in 1..daysInMonth) {
            val dateObj = JalaliDate(year, month, day)
            val date = dateObj.key()
            val elapsedDays = JalaliDate.daysBetween(anchorDate, dateObj).toInt()

            when (patternType) {
                "22_8" -> {
                    val isOff = (elapsedDays % 30) >= 22
                    shiftsList.add(
                        if (isOff) ShiftEntity(date, null, null, true, "استراحت")
                        else ShiftEntity(date, "08:00", "16:00", false, "شیفت کاری")
                    )
                }
                "14_14" -> {
                    val isOff = (elapsedDays % 28) >= 14
                    shiftsList.add(
                        if (isOff) ShiftEntity(date, null, null, true, "استراحت")
                        else ShiftEntity(date, "08:00", "16:00", false, "شیفت کاری")
                    )
                }
                "4_2" -> {
                    val cycleDay = elapsedDays % 6
                    val isOff = cycleDay >= 4
                    shiftsList.add(
                        if (isOff) ShiftEntity(date, null, null, true, "استراحت")
                        else ShiftEntity(date, "08:00", "16:00", false, "شیفت کاری")
                    )
                }
                "2_2_2" -> {
                    val cycleDay = elapsedDays % 8
                    when (cycleDay) {
                        0, 1 -> shiftsList.add(ShiftEntity(date, "08:00", "16:00", false, "شیفت صبح"))
                        2, 3 -> shiftsList.add(ShiftEntity(date, "16:00", "00:00", false, "شیفت عصر"))
                        4, 5 -> shiftsList.add(ShiftEntity(date, "23:00", "07:00", false, "شیفت شب"))
                        else -> shiftsList.add(ShiftEntity(date, null, null, true, "استراحت"))
                    }
                }
                "24_48" -> {
                    val isOff = elapsedDays % 3 != 0
                    shiftsList.add(
                        if (isOff) ShiftEntity(date, null, null, true, "استراحت")
                        else ShiftEntity(date, "08:00", "08:00", false, "شیفت ۲۴ ساعته")
                    )
                }
            }
        }
        shiftDao.upsertAll(shiftsList)
    }
}
