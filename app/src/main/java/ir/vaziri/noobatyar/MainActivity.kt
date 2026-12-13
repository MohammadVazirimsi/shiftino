package ir.vaziri.noobatyar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.lifecycleScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import ir.vaziri.noobatyar.data.UserPreferences
import ir.vaziri.noobatyar.notifications.AlarmReconcileWorker
import ir.vaziri.noobatyar.ui.NoobatYarRoot
import ir.vaziri.noobatyar.ui.ShiftinoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as NoobatYarApp
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                val reconcile = PeriodicWorkRequestBuilder<AlarmReconcileWorker>(12, TimeUnit.HOURS).build()
                WorkManager.getInstance(this@MainActivity).enqueueUniquePeriodicWork(
                    "shiftino_alarm_reconcile",
                    ExistingPeriodicWorkPolicy.KEEP,
                    reconcile
                )
            }
        }
        setContent {
            val preferences by app.preferencesRepository.preferences.collectAsState(initial = UserPreferences())
            ShiftinoTheme(themeMode = preferences.themeMode, themeColor = preferences.themeColor) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    NoobatYarRoot(
                        shiftRepository = app.shiftRepository,
                        preferencesRepository = app.preferencesRepository
                    )
                }
            }
        }
    }
}
