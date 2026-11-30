package ir.vaziri.noobatyar.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import ir.vaziri.noobatyar.data.ShiftEntity
import ir.vaziri.noobatyar.data.UserPreferences
import ir.vaziri.noobatyar.domain.JalaliDate
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object ShiftAlarmScheduler {
    private val tehran = ZoneId.of("Asia/Tehran")

    fun scheduleAll(context: Context, shifts: List<ShiftEntity>, preferences: UserPreferences) {
        if (!preferences.remindersEnabled) {
            shifts.forEach { runCatching { cancelDay(context, it.jalaliDate) } }
            return
        }

        val today = LocalDate.now(tehran)
        val fromDate = today.minusDays(1)
        val toDate = today.plusDays(35) // Horizon: only schedule alarms for next 35 days (max ~70 alarms)

        val upcomingShifts = shifts.filter { shift ->
            val dt = runCatching { JalaliDate.parse(shift.jalaliDate).toGregorian() }.getOrNull()
            dt != null && !dt.isBefore(fromDate) && !dt.isAfter(toDate)
        }

        upcomingShifts.forEach { shift ->
            runCatching {
                cancelDay(context, shift.jalaliDate)
                if (shift.isOff) scheduleOffDay(context, shift.jalaliDate, preferences)
                else if (!shift.startTime.isNullOrBlank()) scheduleShift(context, shift.jalaliDate, shift.startTime, shift.endTime, preferences.soundType)
            }
        }
    }

    fun scheduleOffDay(context: Context, jalaliDate: String, preferences: UserPreferences) {
        if (!preferences.remindersEnabled) return
        val parsed = runCatching { JalaliDate.parse(jalaliDate) }.getOrNull() ?: return
        val day = parsed.toGregorian()
        val eveTime = parseTime(preferences.offEveReminder)
        val dayTime = parseTime(preferences.offDayReminder)
        schedule(context, day.minusDays(1).atTime(eveTime), jalaliDate, "eve", soundType = preferences.soundType)
        schedule(context, day.atTime(dayTime), jalaliDate, "today", soundType = preferences.soundType)
    }

    fun scheduleShift(
        context: Context,
        jalaliDate: String,
        startTime: String,
        endTime: String? = null,
        soundType: String = "DEFAULT"
    ) {
        val parsed = runCatching { JalaliDate.parse(jalaliDate) }.getOrNull() ?: return
        val date = parsed.toGregorian()
        val start = try { LocalTime.parse(startTime) } catch (_: Exception) { null }
        if (start != null) {
            schedule(context, date.atTime(start).minusMinutes(30), jalaliDate, "shift", startTime, soundType)
        }

        val end = try { LocalTime.parse(endTime ?: "") } catch (_: Exception) { null }
        if (end != null) {
            val endDateTime = if (start != null && (end.isBefore(start) || end == start)) date.plusDays(1).atTime(end) else date.atTime(end)
            schedule(context, endDateTime.plusMinutes(15), jalaliDate, "shift_end", endTime, soundType)
        }
    }

    fun cancelOffDay(context: Context, jalaliDate: String) = cancelDay(context, jalaliDate)

    fun cancelDay(context: Context, jalaliDate: String) {
        runCatching {
            cancel(context, jalaliDate, "eve")
            cancel(context, jalaliDate, "today")
            cancel(context, jalaliDate, "shift")
            cancel(context, jalaliDate, "shift_end")
        }
    }

    private fun schedule(
        context: Context,
        dateTime: LocalDateTime,
        date: String,
        kind: String,
        startTime: String? = null,
        soundType: String = "DEFAULT"
    ) {
        val triggerAt = dateTime.atZone(tehran).toInstant().toEpochMilli()
        if (triggerAt <= System.currentTimeMillis()) return
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = pendingIntent(context, date, kind, startTime, soundType)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAt, pending)
                    alarmManager.setAlarmClock(alarmClockInfo, pending)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                }
            } else {
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAt, pending)
                alarmManager.setAlarmClock(alarmClockInfo, pending)
            }
        } catch (_: Exception) {
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } catch (_: Exception) {}
        }
    }

    private fun cancel(context: Context, date: String, kind: String) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(pendingIntent(context, date, kind))
    }

    private fun pendingIntent(
        context: Context,
        date: String,
        kind: String,
        startTime: String? = null,
        soundType: String = "DEFAULT"
    ): PendingIntent {
        val intent = Intent(context, ShiftAlarmReceiver::class.java).apply {
            action = "ir.vaziri.noobatyar.LOCAL_REMINDER_${date}_${kind}"
            putExtra(ShiftAlarmReceiver.EXTRA_DATE, date)
            putExtra(ShiftAlarmReceiver.EXTRA_KIND, kind)
            putExtra(ShiftAlarmReceiver.EXTRA_SHIFT_START, startTime)
            putExtra(ShiftAlarmReceiver.EXTRA_SOUND_TYPE, soundType)
        }
        val requestCode = ("$date-$kind").hashCode() and 0x7fffffff
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun parseTime(value: String): LocalTime = try {
        LocalTime.parse(value)
    } catch (_: Exception) {
        LocalTime.of(9, 0)
    }
}
