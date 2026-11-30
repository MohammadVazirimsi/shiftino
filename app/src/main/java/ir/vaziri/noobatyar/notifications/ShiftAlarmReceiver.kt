package ir.vaziri.noobatyar.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import ir.vaziri.noobatyar.MainActivity

class ShiftAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val date = intent.getStringExtra(EXTRA_DATE) ?: ""
        val kind = intent.getStringExtra(EXTRA_KIND) ?: "today"
        val shiftStart = intent.getStringExtra(EXTRA_SHIFT_START).orEmpty()
        val soundType = intent.getStringExtra(EXTRA_SOUND_TYPE) ?: "DEFAULT"

        val soundUri = when (soundType) {
            "ALARM" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            "NOTIFICATION" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val channelId = "shiftino_reminders_$soundType"
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audioAttributes = android.media.AudioAttributes.Builder()
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(
                    if (soundType == "ALARM") android.media.AudioAttributes.USAGE_ALARM
                    else android.media.AudioAttributes.USAGE_NOTIFICATION_RINGTONE
                )
                .build()

            val channelName = when (soundType) {
                "ALARM" -> "آلارم‌های شیفتینو"
                "NOTIFICATION" -> "اعلان‌های شیفتینو"
                else -> "یادآورهای شیفتینو"
            }

            val channel = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH).apply {
                description = "یادآوری روزهای استراحت و برنامه کاری شیفتینو"
                setSound(soundUri, audioAttributes)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
            }
            manager?.createNotificationChannel(channel)
        }

        val title = when (kind) {
            "eve" -> "یادآوری: فردا روز استراحت شماست 🌿"
            "shift" -> "یادآوری: ۳۰ دقیقه تا شروع شیفت ⏰"
            "shift_end" -> "پایان شیفت کاری امروز ⏱"
            else -> "یادآوری: امروز روز استراحت شماست 🌿"
        }
        val body = when (kind) {
            "eve" -> "برای فردا شیفت کاری ثبت نشده؛ فردا می‌توانید استراحت کنید."
            "shift" -> "شیفت کاری امروز شما ساعت $shiftStart شروع می‌شود."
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
            .setSound(soundUri)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)

        try {
            NotificationManagerCompat.from(context).notify(("$date-$kind").hashCode(), builder.build())
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS is user-controlled on Android 13+.
        }
    }

    companion object {
        const val EXTRA_DATE = "jalali_date"
        const val EXTRA_KIND = "reminder_kind"
        const val EXTRA_SHIFT_START = "shift_start"
        const val EXTRA_SOUND_TYPE = "sound_type"
        const val CHANNEL_ID = "shiftino_reminders"
    }
}
