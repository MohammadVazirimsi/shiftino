package ir.vaziri.noobatyar.ui

import android.content.Intent
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.vaziri.noobatyar.NoobatYarApp
import ir.vaziri.noobatyar.data.AttendanceEventEntity
import ir.vaziri.noobatyar.data.RecordResult
import ir.vaziri.noobatyar.data.WorkLocationEntity
import ir.vaziri.noobatyar.domain.JalaliDate
import ir.vaziri.noobatyar.location.PermissionStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

private val MONTHS = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")

@Composable
fun AttendanceHomeCard(workLocations: List<WorkLocationEntity>) {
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
    var attendanceLoadError by remember { mutableStateOf<String?>(null) }

    val currentTime = { LocalTime.now(tehran).toString().take(5) }

    suspend fun refresh() {
        now = System.currentTimeMillis()
        todayEvents = recorder.todaysEvents(now)
    }

    suspend fun refreshSafely() {
        try {
            refresh()
            attendanceLoadError = null
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("AttendanceHomeCard", "Unable to refresh attendance events", error)
            attendanceLoadError = "بازیابی وضعیت تردد انجام نشد؛ برای به‌روزرسانی دوباره صفحه را باز کنید."
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                scope.launch { refreshSafely() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        refreshSafely()
        while (true) {
            delay(30_000)
            refreshSafely()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val permission = locationProvider.permissionStatus()
        if (permission == PermissionStatus.DENIED) {
            gpsProblem = PermissionStatus.DENIED
        } else if (permission == PermissionStatus.LOCATION_OFF) {
            gpsProblem = PermissionStatus.LOCATION_OFF
        }
    }

    fun recordClock(type: String) {
        scope.launch {
            busy = true
            try {
                val perm = locationProvider.permissionStatus()
                val timeNow = currentTime()

                if (useGps) {
                    if (perm == PermissionStatus.DENIED) {
                        gpsProblem = PermissionStatus.DENIED
                        return@launch
                    } else if (perm == PermissionStatus.LOCATION_OFF) {
                        gpsProblem = PermissionStatus.LOCATION_OFF
                        return@launch
                    }
                }

                val fix = if (useGps) locationProvider.getFreshLocation() else null
                if (useGps && fix == null) {
                    Log.w("AttendanceHomeCard", "No fresh location fix; attendance event was not recorded")
                    Toast.makeText(context, "موقعیت GPS دریافت نشد؛ تردد ثبت نشد. دوباره تلاش کنید یا ثبت بدون GPS را انتخاب کنید.", Toast.LENGTH_LONG).show()
                    return@launch
                }
                val addr = if (fix != null) locationProvider.reverseGeocode(fix.lat, fix.lon) else null

                val result = recorder.record(
                    type = type,
                    timeStr = timeNow,
                    fix = fix,
                    address = addr,
                    permission = perm,
                    now = System.currentTimeMillis(),
                    workLocations = workLocations
                )

                when (result) {
                    is RecordResult.Saved -> {
                        val label = if (type == "CLOCK_IN") "ورود" else "خروج"
                        val city = addr?.city.orEmpty()
                        val locInfo = if (fix != null) (if (city.isNotBlank()) " (موقعیت: $city)" else " (موقعیت GPS ثبت شد)") else ""
                        Toast.makeText(context, "$label شما در ساعت ${timeNow.toPersianDigits()} ثبت شد$locInfo", Toast.LENGTH_LONG).show()
                        refreshSafely()
                    }
                    is RecordResult.Rejected -> {
                        Toast.makeText(context, result.messageFa, Toast.LENGTH_LONG).show()
                    }
                }
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("AttendanceHomeCard", "Unable to record $type attendance event", error)
                Toast.makeText(context, "ثبت تردد انجام نشد؛ اتصال و مجوزهای موقعیت را بررسی کنید.", Toast.LENGTH_LONG).show()
            } finally {
                busy = false
            }
        }
    }

    val z = Instant.ofEpochMilli(now).atZone(tehran)
    val j = JalaliDate.fromGregorian(z.toLocalDate())
    val latestClockEvent = todayEvents.lastOrNull { it.eventType == "CLOCK_IN" || it.eventType == "CLOCK_OUT" }
    val hasOpenShift = latestClockEvent?.eventType == "CLOCK_IN"
    val clockEvents = todayEvents.filter { it.eventType == "CLOCK_IN" || it.eventType == "CLOCK_OUT" }
    val lastCompletedStart = if (!hasOpenShift && latestClockEvent?.eventType == "CLOCK_OUT") {
        clockEvents.lastOrNull { it.eventType == "CLOCK_IN" && it.id < latestClockEvent.id }
    } else null
    val elapsedMinutes = when {
        hasOpenShift ->
            ((now - latestClockEvent.timestampEpochMillis).coerceAtLeast(0L) / 60_000L).toInt()
        lastCompletedStart != null && latestClockEvent != null ->
            ((latestClockEvent.timestampEpochMillis - lastCompletedStart.timestampEpochMillis).coerceAtLeast(0L) / 60_000L).toInt()
        else -> 0
    }

    val statusText = when {
        hasOpenShift -> "در حال کار"
        latestClockEvent?.eventType == "CLOCK_OUT" -> "پایان شیفت"
        else -> "هنوز ثبت نشده"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${j.day} ${MONTHS[j.month - 1]} ${j.year}".toPersianDigits(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(
                    statusText,
                    color = if (hasOpenShift) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (hasOpenShift) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
            Text("ساعت ${"%02d:%02d".format(z.hour, z.minute)}".toPersianDigits(), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            if (clockEvents.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(if (hasOpenShift) "زمان از آخرین ورود" else "مدت آخرین شیفت", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatHoursMinutes(elapsedMinutes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("ورود", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            lastCompletedStart?.timeString?.toPersianDigits()
                                ?: clockEvents.lastOrNull { it.eventType == "CLOCK_IN" }?.timeString?.toPersianDigits()
                                ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("خروج", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (hasOpenShift) "در انتظار" else clockEvents.lastOrNull { it.eventType == "CLOCK_OUT" }?.timeString?.toPersianDigits() ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            attendanceLoadError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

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
                    enabled = !busy && !hasOpenShift,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f).height(56.dp)
                ) {
                    Text("ثبت ورود", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { recordClock("CLOCK_OUT") },
                    enabled = !busy && hasOpenShift,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).height(56.dp)
                ) {
                    Text("ثبت خروج", color = Color.White, fontWeight = FontWeight.Bold)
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
                    val typeName = when (e.eventType) {
                        "CLOCK_IN" -> "ورود"
                        "CLOCK_OUT" -> "خروج"
                        "BREAK_START" -> "شروع استراحت"
                        "BREAK_END" -> "پایان استراحت"
                        else -> e.eventType
                    }
                    val locationState = when (e.isWithinGeofence) {
                        true -> "داخل محدوده ${e.workLocationName}"
                        false -> "خارج محدوده ${e.workLocationName} · نیازمند بررسی"
                        null -> if (e.latitude != null && e.workLocationName.isNotBlank()) "محدوده نامشخص · نیازمند بررسی" else null
                    }
                    val locDetail = if (e.latitude != null) {
                        val gpsAccuracy = e.accuracyMeters?.let { "دقت GPS حدود ${it.toInt()} متر" }
                        listOfNotNull(e.cityName.ifBlank { null }, e.address.ifBlank { null }, gpsAccuracy, locationState)
                            .joinToString(" · ").takeIf { it.isNotBlank() }?.let { " ($it)" } ?: " (موقعیت GPS ثبت شد)"
                    } else " (بدون GPS)"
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
                        permissionLauncher.launch(
                            arrayOf(
                                android.Manifest.permission.ACCESS_FINE_LOCATION,
                                android.Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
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
