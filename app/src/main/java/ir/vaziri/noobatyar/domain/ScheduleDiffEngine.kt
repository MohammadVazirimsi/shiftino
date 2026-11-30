package ir.vaziri.noobatyar.domain

import ir.vaziri.noobatyar.data.ShiftEntity

object ScheduleDiffEngine {

    fun compareSchedules(
        existingShifts: List<ShiftEntity>,
        newShifts: List<ShiftEntity>
    ): List<ScheduleDiff> {
        val existingMap = existingShifts.associateBy { it.jalaliDate }
        val newMap = newShifts.associateBy { it.jalaliDate }

        val diffs = mutableListOf<ScheduleDiff>()
        val allDates = (existingMap.keys + newMap.keys).sorted()

        for (date in allDates) {
            val oldShift = existingMap[date]
            val newShift = newMap[date]

            val oldEntry = oldShift?.let { toScheduleEntry(it) }
            val newEntry = newShift?.let { toScheduleEntry(it) }

            when {
                oldShift == null && newShift != null -> {
                    diffs.add(
                        ScheduleDiff(
                            jalaliDate = date,
                            changeType = ScheduleChangeType.ADDED,
                            oldEntry = null,
                            newEntry = newEntry,
                            description = "شیفت جدید برای تاریخ $date اضافه شد (${formatShiftSummary(newShift)})"
                        )
                    )
                }
                oldShift != null && newShift == null -> {
                    diffs.add(
                        ScheduleDiff(
                            jalaliDate = date,
                            changeType = ScheduleChangeType.REMOVED,
                            oldEntry = oldEntry,
                            newEntry = null,
                            description = "شیفت تاریخ $date از برنامه جدید حذف شد"
                        )
                    )
                }
                oldShift != null && newShift != null -> {
                    if (oldShift.isOff != newShift.isOff) {
                        val desc = if (newShift.isOff) "تاریخ $date از کاری به استراحت تغییر یافت"
                        else "تاریخ $date از استراحت به کاری (${newShift.startTime} تا ${newShift.endTime}) تغییر یافت"

                        diffs.add(
                            ScheduleDiff(
                                jalaliDate = date,
                                changeType = ScheduleChangeType.STATUS_CHANGED,
                                oldEntry = oldEntry,
                                newEntry = newEntry,
                                description = desc
                            )
                        )
                    } else if (!newShift.isOff && (oldShift.startTime != newShift.startTime || oldShift.endTime != newShift.endTime)) {
                        diffs.add(
                            ScheduleDiff(
                                jalaliDate = date,
                                changeType = ScheduleChangeType.TIME_CHANGED,
                                oldEntry = oldEntry,
                                newEntry = newEntry,
                                description = "ساعت کاری تاریخ $date از ${oldShift.startTime}-${oldShift.endTime} به ${newShift.startTime}-${newShift.endTime} تغییر یافت"
                            )
                        )
                    }
                }
            }
        }
        return diffs
    }

    private fun toScheduleEntry(shift: ShiftEntity): ScheduleEntry = ScheduleEntry(
        employeeName = "",
        jalaliDate = shift.jalaliDate,
        startTime = shift.startTime,
        endTime = shift.endTime,
        shiftType = when {
            shift.isOff -> ShiftType.REST
            shift.label.contains("صبح") -> ShiftType.MORNING
            shift.label.contains("عصر") -> ShiftType.EVENING
            shift.label.contains("شب") -> ShiftType.NIGHT
            else -> ShiftType.FULL_DAY
        },
        isOff = shift.isOff,
        label = shift.label
    )

    private fun formatShiftSummary(shift: ShiftEntity): String = if (shift.isOff) "استراحت"
    else "${shift.startTime} تا ${shift.endTime}"
}
