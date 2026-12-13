package ir.vaziri.noobatyar.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import ir.vaziri.noobatyar.MainActivity
import ir.vaziri.noobatyar.NoobatYarApp
import ir.vaziri.noobatyar.domain.AttendanceNudgePolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

class ShiftAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val date = intent.getStringExtra(EXTRA_DATE) ?: ""
        val kind = intent.getStringExtra(EXTRA_KIND) ?: "today"
        val shiftStart = intent.getStringExtra(EXTRA_SHIFT_START).orEmpty()
        val soundType = intent.getStringExtra(EXTRA_SOUND_TYPE) ?: "DEFAULT"
        val displayName = intent.getStringExtra(EXTRA_DISPLAY_NAME)?.trim().orEmpty()
        val soundEnabled = intent.getBooleanExtra(EXTRA_SOUND_ENABLED, true)
        val vibrationEnabled = intent.getBooleanExtra(EXTRA_VIBRATION_ENABLED, true)

        if (kind == "clock_in_nudge") {
            val pendingResult = goAsync()
            val app = context.applicationContext as? NoobatYarApp
            if (app == null) {
                Log.e("ShiftAlarmReceiver", "Application is not configured; cannot verify clock-in reminder")
                pendingResult.finish()
                return
            }
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val hasClockIn = withTimeout(8_000L) {
                        val summary = app.database.attendanceDao().get(date)
                        val events = app.database.attendanceEventDao().getForDate(date)
                        !AttendanceNudgePolicy.shouldRemind(summary?.actualStart, events.map { it.eventType })
                    }
                    if (!hasClockIn) {
                        postReminder(context, date, kind, shiftStart, soundType, displayName, soundEnabled, vibrationEnabled)
                    }
                } catch (error: Exception) {
                    Log.e("ShiftAlarmReceiver", "Unable to check clock-in state for reminder date $date", error)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        postReminder(context, date, kind, shiftStart, soundType, displayName, soundEnabled, vibrationEnabled)
    }

    private fun postReminder(
        context: Context,
        date: String,
        kind: String,
        shiftStart: String,
        soundType: String,
        displayName: String,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean
    ) {
        val soundUri = when (soundType) {
            "ALARM" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            "NOTIFICATION" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val channelId = "shiftino_reminders_${soundType}_sound_${soundEnabled}_vibration_${vibrationEnabled}"
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audioAttributes = android.media.AudioAttributes.Builder()
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(
                    if (soundType == "ALARM") android.media.AudioAttributes.USAGE_ALARM
                    else android.media.AudioAttributes.USAGE_NOTIFICATION_RINGTONE
                )
                .build()

            val baseChannelName = when (soundType) {
                "ALARM" -> "آلارم‌های شیفتینو"
                "NOTIFICATION" -> "اعلان‌های شیفتینو"
                else -> "یادآورهای شیفتینو"
            }
            val channelName = buildString {
                append(baseChannelName)
                if (!soundEnabled) append(" بدون صدا")
                if (!vibrationEnabled) append(" بدون لرزش")
            }

            val channel = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH).apply {
                description = "یادآوری روزهای استراحت و برنامه کاری شیفتینو"
                setSound(if (soundEnabled) soundUri else null, if (soundEnabled) audioAttributes else null)
                enableVibration(vibrationEnabled)
                vibrationPattern = if (vibrationEnabled) longArrayOf(0, 500, 200, 500) else longArrayOf(0)
            }
            manager?.createNotificationChannel(channel)
        }

        val title = when (kind) {
            "eve" -> "یادآوری: فردا روز استراحت شماست 🌿"
            "shift_before" -> "یادآوری: نزدیک‌شدن زمان شیفت ⏰"
            "shift_start" -> if (displayName.isBlank()) "شروع شیفت؛ روزی پربار داشته باشید 🌟" else "$displayName عزیز، شروع یک روز کاری پربار 🌟"
            "clock_in_nudge" -> "هنوز ورود شیفت ثبت نشده"
            "shift_end" -> "پایان شیفت کاری امروز ⏱"
            else -> "یادآوری: امروز روز استراحت شماست 🌿"
        }
        val body = when (kind) {
            "eve" -> "برای فردا شیفت کاری ثبت نشده؛ فردا می‌توانید استراحت کنید."
            "shift_before" -> "شیفت شما ساعت $shiftStart آغاز می‌شود؛ با انرژی و تمرکز آماده شوید."
            "shift_start" -> if (displayName.isBlank()) "با انرژی شروع کن؛ قدم‌های کوچک امروز، پیشرفت‌های بزرگ می‌سازند." else "$displayName، با انرژی شروع کن؛ قدم‌های کوچک امروز، پیشرفت‌های بزرگ می‌سازند."
            "clock_in_nudge" -> if (displayName.isBlank()) "تا ساعت $shiftStart ورودی در برنامه ثبت نشده؛ اگر دیرتر شروع کردی، پس از رسیدن ورودت را ثبت کن." else "$displayName، تا ساعت $shiftStart ورودی ثبت نشده؛ اگر دیرتر شروع کردی، پس از رسیدن ورودت را ثبت کن."
            "shift_end" -> "شیفت کاری امروز به پایان رسید. برای محاسبه دقیق حقوق، ساعت ورود و خروج واقعی خود را در شیفتینو ثبت کنید."
            else -> "امروز در برنامه شما روز استراحت ثبت شده است. روز خوبی داشته باشید!"
        }
        val openApp = PendingIntent.getActivity(
            context,
            9001,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$body\nتاریخ: $date"))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setSound(if (soundEnabled) soundUri else null)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setDefaults(
                (if (vibrationEnabled) NotificationCompat.DEFAULT_VIBRATE else 0) or
                    NotificationCompat.DEFAULT_LIGHTS
            )

        try {
            NotificationManagerCompat.from(context).notify(("$date-$kind").hashCode(), builder.build())
        } catch (error: SecurityException) {
            Log.i("ShiftAlarmReceiver", "Notification permission is unavailable for reminder $kind on $date", error)
        }
    }

    companion object {
        const val EXTRA_DATE = "jalali_date"
        const val EXTRA_KIND = "reminder_kind"
        const val EXTRA_SHIFT_START = "shift_start"
        const val EXTRA_SOUND_TYPE = "sound_type"
        const val EXTRA_DISPLAY_NAME = "display_name"
        const val EXTRA_SOUND_ENABLED = "sound_enabled"
        const val EXTRA_VIBRATION_ENABLED = "vibration_enabled"
        const val CHANNEL_ID = "shiftino_reminders"
    }
}
