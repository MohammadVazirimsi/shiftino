package ir.vaziri.noobatyar.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import ir.vaziri.noobatyar.data.ShiftEntity
import ir.vaziri.noobatyar.data.UserPreferences
import ir.vaziri.noobatyar.domain.JalaliDate
import ir.vaziri.noobatyar.domain.ShiftReminderPlanner
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object ShiftAlarmScheduler {
    private val tehran = ZoneId.of("Asia/Tehran")
    private const val SCHEDULER_STATE = "shift_alarm_scheduler"
    private const val TRACKED_SHIFT_DATES = "tracked_shift_dates"

    @Synchronized
    fun scheduleAll(context: Context, shifts: List<ShiftEntity>, preferences: UserPreferences) {
        val state = context.getSharedPreferences(SCHEDULER_STATE, Context.MODE_PRIVATE)
        val previouslyScheduled = state.getStringSet(TRACKED_SHIFT_DATES, emptySet()).orEmpty().toSet()
        if (!preferences.remindersEnabled) {
            (previouslyScheduled + shifts.map { it.jalaliDate }).forEach { cancelDay(context, it) }
            state.edit().remove(TRACKED_SHIFT_DATES).apply()
            return
        }

        val today = LocalDate.now(tehran)
        val fromDate = today.minusDays(1)
        val toDate = today.plusDays(35) // Schedule a bounded rolling horizon; per-day alarms depend on enabled reminders.

        val upcomingShifts = shifts.filter { shift ->
            val dt = runCatching { JalaliDate.parse(shift.jalaliDate).toGregorian() }.getOrNull()
            dt != null && !dt.isBefore(fromDate) && !dt.isAfter(toDate)
        }
        val currentDates = upcomingShifts.mapTo(mutableSetOf()) { it.jalaliDate }
        ShiftReminderPlanner.datesToCancel(previouslyScheduled, currentDates)
            .forEach { cancelDay(context, it) }

        upcomingShifts.forEach { shift ->
            runCatching {
                cancelDay(context, shift.jalaliDate)
                if (shift.isOff) scheduleOffDay(context, shift.jalaliDate, preferences)
                else if (!shift.startTime.isNullOrBlank()) scheduleShift(context, shift.jalaliDate, shift.startTime, shift.endTime, preferences)
            }.onFailure { error ->
                Log.e("ShiftAlarmScheduler", "Unable to schedule reminders for ${shift.jalaliDate}", error)
            }
        }
        state.edit().putStringSet(TRACKED_SHIFT_DATES, currentDates).apply()
    }

    fun scheduleOffDay(context: Context, jalaliDate: String, preferences: UserPreferences) {
        if (!preferences.remindersEnabled) return
        val parsed = runCatching { JalaliDate.parse(jalaliDate) }.getOrNull() ?: return
        val day = parsed.toGregorian()
        val eveTime = parseTime(preferences.offEveReminder)
        val dayTime = parseTime(preferences.offDayReminder)
        schedule(
            context, day.minusDays(1).atTime(eveTime), jalaliDate, "eve",
            soundType = preferences.soundType,
            displayName = preferences.displayName,
            soundEnabled = preferences.soundEnabled,
            vibrationEnabled = preferences.vibrationEnabled
        )
        schedule(
            context, day.atTime(dayTime), jalaliDate, "today",
            soundType = preferences.soundType,
            displayName = preferences.displayName,
            soundEnabled = preferences.soundEnabled,
            vibrationEnabled = preferences.vibrationEnabled
        )
    }

    fun scheduleShift(
        context: Context,
        jalaliDate: String,
        startTime: String,
        endTime: String? = null,
        preferences: UserPreferences
    ) {
        if (!preferences.remindersEnabled) return
        val parsed = runCatching { JalaliDate.parse(jalaliDate) }.getOrNull() ?: return
        val date = parsed.toGregorian()
        ShiftReminderPlanner.plan(
            date = date,
            startTime = startTime,
            endTime = endTime,
            remindersEnabled = preferences.remindersEnabled,
            beforeEnabled = preferences.shiftReminderBeforeEnabled,
            beforeMinutes = preferences.shiftReminderBeforeMinutes,
            startEnabled = preferences.shiftReminderStartEnabled,
            endEnabled = preferences.shiftReminderEndEnabled,
            endMinutesAfter = preferences.shiftReminderEndMinutesAfter,
            missingClockInReminderEnabled = preferences.missingClockInReminderEnabled,
            missingClockInGraceMinutes = preferences.missingClockInGraceMinutes
        ).forEach { reminder ->
            schedule(
                context,
                reminder.scheduledAt,
                jalaliDate,
                reminder.kind,
                reminder.shiftStart,
                preferences.soundType,
                preferences.displayName,
                preferences.soundEnabled,
                preferences.vibrationEnabled
            )
        }
    }

    fun cancelOffDay(context: Context, jalaliDate: String) = cancelDay(context, jalaliDate)

    fun cancelDay(context: Context, jalaliDate: String) {
        runCatching {
            cancel(context, jalaliDate, "eve")
            cancel(context, jalaliDate, "today")
            cancel(context, jalaliDate, "shift")
            cancel(context, jalaliDate, "shift_before")
            cancel(context, jalaliDate, "shift_start")
            cancel(context, jalaliDate, "clock_in_nudge")
            cancel(context, jalaliDate, "shift_end")
        }.onFailure { error ->
            Log.e("ShiftAlarmScheduler", "Unable to cancel reminders for $jalaliDate", error)
        }
    }

    private fun schedule(
        context: Context,
        dateTime: LocalDateTime,
        date: String,
        kind: String,
        startTime: String? = null,
        soundType: String = "DEFAULT",
        displayName: String = "",
        soundEnabled: Boolean = true,
        vibrationEnabled: Boolean = true
    ) {
        val triggerAt = dateTime.atZone(tehran).toInstant().toEpochMilli()
        if (triggerAt <= System.currentTimeMillis()) return
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = pendingIntent(context, date, kind, startTime, soundType, displayName, soundEnabled, vibrationEnabled)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, pending), pending)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                }
            } else {
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, pending), pending)
            }
        } catch (error: Exception) {
            Log.w("ShiftAlarmScheduler", "Exact reminder scheduling failed; trying an inexact alarm", error)
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } catch (fallbackError: Exception) {
                Log.e("ShiftAlarmScheduler", "Unable to schedule reminder $kind for $date", fallbackError)
            }
        }
    }

    private fun cancel(context: Context, date: String, kind: String) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        try {
            alarmManager.cancel(pendingIntent(context, date, kind))
        } catch (error: Exception) {
            Log.e("ShiftAlarmScheduler", "Unable to cancel $kind reminder for $date", error)
        }
    }

    private fun pendingIntent(
        context: Context,
        date: String,
        kind: String,
        startTime: String? = null,
        soundType: String = "DEFAULT",
        displayName: String = "",
        soundEnabled: Boolean = true,
        vibrationEnabled: Boolean = true
    ): PendingIntent {
        val intent = Intent(context, ShiftAlarmReceiver::class.java).apply {
            action = "ir.vaziri.noobatyar.LOCAL_REMINDER_${date}_${kind}"
            putExtra(ShiftAlarmReceiver.EXTRA_DATE, date)
            putExtra(ShiftAlarmReceiver.EXTRA_KIND, kind)
            putExtra(ShiftAlarmReceiver.EXTRA_SHIFT_START, startTime)
            putExtra(ShiftAlarmReceiver.EXTRA_SOUND_TYPE, soundType)
            putExtra(ShiftAlarmReceiver.EXTRA_DISPLAY_NAME, displayName)
            putExtra(ShiftAlarmReceiver.EXTRA_SOUND_ENABLED, soundEnabled)
            putExtra(ShiftAlarmReceiver.EXTRA_VIBRATION_ENABLED, vibrationEnabled)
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
