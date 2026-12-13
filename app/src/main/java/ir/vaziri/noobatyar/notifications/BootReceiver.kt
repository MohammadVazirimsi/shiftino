package ir.vaziri.noobatyar.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import ir.vaziri.noobatyar.data.NoobatYarDatabase
import ir.vaziri.noobatyar.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action !in setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
            )
        ) {
            Log.w("BootReceiver", "Ignoring unsupported receiver action: $action")
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val shifts = NoobatYarDatabase.getInstance(appContext).shiftDao().getAllOnce()
                val prefs = PreferencesRepository(appContext).preferences.first()
                ShiftAlarmScheduler.scheduleAll(appContext, shifts, prefs)
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("BootReceiver", "Unable to restore scheduled shift reminders", error)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
