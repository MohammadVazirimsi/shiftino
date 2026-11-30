package ir.vaziri.noobatyar.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ir.vaziri.noobatyar.data.NoobatYarDatabase
import ir.vaziri.noobatyar.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val shifts = NoobatYarDatabase.getInstance(appContext).shiftDao().getAllOnce()
                val prefs = PreferencesRepository(appContext).preferences.first()
                ShiftAlarmScheduler.scheduleAll(appContext, shifts, prefs)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
