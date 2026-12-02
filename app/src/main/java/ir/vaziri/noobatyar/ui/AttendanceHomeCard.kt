package ir.vaziri.noobatyar.ui

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.vaziri.noobatyar.NoobatYarApp
import ir.vaziri.noobatyar.data.AttendanceEventEntity
import ir.vaziri.noobatyar.data.RecordResult
import ir.vaziri.noobatyar.domain.JalaliDate
import ir.vaziri.noobatyar.location.PermissionStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

private val MONTHS = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")

@Composable
fun AttendanceHomeCard() {
    val context = LocalContext.current
    val app = context.applicationContext as NoobatYarApp
    val recorder = app.attendanceRecorder
    val locationProvider = app.locationProvider
    val scope = rememberCoroutineScope()
    val tehran = remember { ZoneId.of("Asia/Tehran") }

    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    var todayEvents by remember { mutableStateOf(emptyList<AttendanceEventEntity>()) }
    var busy by remember { mutableStateOf(false) }
    var gpsProblem by remember { mutableStateOf<PermissionStatus?>(null) }
    var useGps by remember { mutableStateOf(true) }

    val currentTime = { LocalTime.now(tehran).toString().take(5) }

    suspend fun refresh() {
        now = System.currentTimeMillis()
        todayEvents = recorder.todaysEvents(now)
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                scope.launch { refresh() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        refresh()
        while (true) {
            delay(30_000)
            refresh()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            gpsProblem = PermissionStatus.DENIED
        }
    }

    fun recordClock(type: String) {
        scope.launch {
            busy = true
            val perm = locationProvider.permissionStatus()
            val timeNow = currentTime()

            if (useGps) {
                if (perm == PermissionStatus.DENIED) {
                    gpsProblem = PermissionStatus.DENIED
                    busy = false
                    return@launch
                } else if (perm == PermissionStatus.LOCATION_OFF) {
                    gpsProblem = PermissionStatus.LOCATION_OFF
                    busy = false
                    return@launch
                }
            }

            val fix = if (useGps) locationProvider.getFreshLocation() else null
            val safeFix = fix
            val addr = if (safeFix != null) locationProvider.reverseGeocode(safeFix.lat, safeFix.lon) else null

            val result = recorder.record(type, timeNow, fix, addr, perm, now = System.currentTimeMillis())
            busy = false

            when (result) {
                is RecordResult.Saved -> {
                    val label = if (type == "CLOCK_IN") "ورود" else "خروج"
                    val city = addr?.city.orEmpty()
                    val locInfo = if (fix != null) (if (city.isNotBlank()) " (موقعیت: $city)" else " (موقعیت GPS ثبت شد)") else ""
                    Toast.makeText(context, "$label شما در ساعت ${timeNow.toPersianDigits()} ثبت شد$locInfo", Toast.LENGTH_LONG).show()
                    refresh()
                }
                is RecordResult.Rejected -> {
                    Toast.makeText(context, result.messageFa, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val z = Instant.ofEpochMilli(now).atZone(tehran)
    val j = JalaliDate.fromGregorian(z.toLocalDate())
    val hasClockedIn = todayEvents.any { it.eventType == "CLOCK_IN" }
    val hasClockedOut = todayEvents.any { it.eventType == "CLOCK_OUT" }

    val statusText = when {
        hasClockedIn && !hasClockedOut -> "🟢 در حال کار"
        hasClockedIn && hasClockedOut -> "🔴 پایان شیفت"
        else -> "⚪ هنوز وارد نشده‌اید"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${j.day} ${MONTHS[j.month - 1]} ${j.year}".toPersianDigits(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(statusText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            }
            Text("ساعت ${"%02d:%02d".format(z.hour, z.minute)}".toPersianDigits(), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("📍 ثبت با موقعیت GPS", fontWeight = FontWeight.Bold)
                Switch(checked = useGps, onCheckedChange = { useGps = it })
            }
            if (!useGps) {
                Text("با خاموش بودن این گزینه، تردد بدون ثبت موقعیت جغرافیایی ثبت خواهد شد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { recordClock("CLOCK_IN") },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    modifier = Modifier.weight(1f).height(56.dp)
                ) {
                    Text("🟢 ثبت ورود (Clock In)", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { recordClock("CLOCK_OUT") },
                    enabled = !busy && hasClockedIn,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                    modifier = Modifier.weight(1f).height(56.dp)
                ) {
                    Text("🔴 ثبت خروج (Clock Out)", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            if (busy) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(Modifier.padding(4.dp))
                    Text("در حال دریافت موقعیت GPS زنده...")
                }
            }

            if (todayEvents.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text("ترددهای ثبت‌شده امروز:", fontWeight = FontWeight.Bold)
                todayEvents.forEach { e ->
                    val typeName = if (e.eventType == "CLOCK_IN") "ورود" else "خروج"
                    val locDetail = if (e.latitude != null) " (موقعیت: ${e.cityName} - ${e.address})" else " (بدون GPS)"
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("• $typeName ساعت ${e.timeString.toPersianDigits()}$locDetail", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        if (e.latitude != null && e.longitude != null) {
                            TextButton(onClick = {
                                val mapUrl = e.googleMapsUrl.ifBlank { "https://maps.google.com/?q=${e.latitude},${e.longitude}" }
                                val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(mapUrl))
                                context.startActivity(intent)
                            }) {
                                Text("نقشه 🗺️", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    gpsProblem?.let { problem ->
        AlertDialog(
            onDismissRequest = { gpsProblem = null },
            title = { Text(if (problem == PermissionStatus.LOCATION_OFF) "موقعیت مکانی (GPS) خاموش است" else "مجوز موقعیت مکانی داده نشده") },
            text = { Text("برای ثبت معتبر تردد همراه با موقعیت جغرافیایی، لطفاً Location گوشی را روشن کرده و مجوز دسترسی را فعال نمایید.") },
            confirmButton = {
                TextButton(onClick = {
                    gpsProblem = null
                    if (problem == PermissionStatus.LOCATION_OFF) {
                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    } else {
                        permissionLauncher.launch(android.Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                }) {
                    Text(if (problem == PermissionStatus.LOCATION_OFF) "رفتن به تنظیمات" else "درخواست مجوز")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    gpsProblem = null
                    useGps = false
                }) {
                    Text("ثبت بدون GPS")
                }
            }
        )
    }
}
