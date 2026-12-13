package ir.vaziri.noobatyar.notifications

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import ir.vaziri.noobatyar.data.NoobatYarDatabase
import ir.vaziri.noobatyar.data.PreferencesRepository
import ir.vaziri.noobatyar.domain.ScheduleParser
import kotlinx.coroutines.flow.first

/** Periodic reconciliation and online Google Sheet auto-sync worker. */
class AlarmReconcileWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        return try {
            val db = NoobatYarDatabase.getInstance(applicationContext)
            val prefs = PreferencesRepository(applicationContext).preferences.first()

            if (prefs.onlineSheetUrl.isNotBlank()) {
                val imported = ScheduleParser.parseFromUrl(prefs.onlineSheetUrl, prefs.displayName)
                if (imported.isNotEmpty()) {
                    db.shiftDao().upsertAll(imported)
                }
            }

            val shifts = db.shiftDao().getAllOnce()
            ShiftAlarmScheduler.scheduleAll(applicationContext, shifts, prefs)
            Result.success()
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("AlarmReconcileWorker", "Unable to reconcile shift reminders and online schedule", error)
            Result.retry()
        }
    }
}
