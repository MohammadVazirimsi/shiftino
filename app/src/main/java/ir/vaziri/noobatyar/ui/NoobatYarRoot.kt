package ir.vaziri.noobatyar.ui

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.vaziri.noobatyar.NoobatYarApp
import ir.vaziri.noobatyar.data.AttendanceEntity
import ir.vaziri.noobatyar.data.PayrollComponentEntity
import ir.vaziri.noobatyar.data.PreferencesRepository
import ir.vaziri.noobatyar.data.ShiftEntity
import ir.vaziri.noobatyar.data.ShiftRepository
import ir.vaziri.noobatyar.data.UserPreferences
import ir.vaziri.noobatyar.data.WorkLocationEntity
import ir.vaziri.noobatyar.domain.AccountingReportExporter
import ir.vaziri.noobatyar.domain.ImageScheduleParser
import ir.vaziri.noobatyar.domain.JalaliDate
import ir.vaziri.noobatyar.domain.PayrollCalculator
import ir.vaziri.noobatyar.domain.PayrollInput
import ir.vaziri.noobatyar.domain.ScheduleDiffEngine
import ir.vaziri.noobatyar.domain.ScheduleParser
import ir.vaziri.noobatyar.notifications.ShiftAlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.time.LocalTime
import java.time.ZoneId

private enum class MainTab(val title: String) {
    HOME("خانه"), CALENDAR("تقویم"), ATTENDANCE("کارکرد"), PAYROLL("حقوق"), SETTINGS("تنظیمات")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoobatYarRoot(
    shiftRepository: ShiftRepository,
    preferencesRepository: PreferencesRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shifts by shiftRepository.shifts.collectAsState(initial = emptyList())
    val attendance by shiftRepository.attendance.collectAsState(initial = emptyList())
    val preferences by preferencesRepository.preferences.collectAsState(initial = UserPreferences())
    val payrollComponents by shiftRepository.payrollComponents.collectAsState(initial = emptyList())
    val workLocations by shiftRepository.workLocations.collectAsState(initial = emptyList())
    var selectedTab by remember { mutableStateOf(MainTab.HOME) }

    LaunchedEffect(shifts, preferences) {
        try {
            withContext(Dispatchers.Default) {
                ShiftAlarmScheduler.scheduleAll(context, shifts, preferences)
            }
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            android.util.Log.e("NoobatYarRoot", "Unable to reconcile shift reminders", error)
        }
    }

    val now = System.currentTimeMillis()
    val isLicenseExpired = preferences.licenseLevel < 3 && preferences.licenseExpiryEpochMillis > 0L && now >= preferences.licenseExpiryEpochMillis

    if (isLicenseExpired) {
        LicenseExpiredScreen(
            onUnlock = { key ->
                val trimmedKey = key.trim()
                val thirtyDays = 30L * 24 * 60 * 60 * 1000L
                val currentBase = maxOf(now, preferences.licenseExpiryEpochMillis)

                when (trimmedKey) {
                    "Mvaziri1234@" -> {
                        val extendedExpiry = currentBase + thirtyDays
                        scope.launch {
                            preferencesRepository.save(
                                preferences.copy(
                                    licenseLevel = maxOf(preferences.licenseLevel, 1),
                                    licenseExpiryEpochMillis = extendedExpiry
                                )
                            )
                            Toast.makeText(context, "کد فعال‌سازی دوره اول تایید گردید. ۳۰ روز تمدید شد.", Toast.LENGTH_LONG).show()
                        }
                        true
                    }
                    "Mvaziri1234" -> {
                        val extendedExpiry = currentBase + thirtyDays
                        scope.launch {
                            preferencesRepository.save(
                                preferences.copy(
                                    licenseLevel = maxOf(preferences.licenseLevel, 2),
                                    licenseExpiryEpochMillis = extendedExpiry
                                )
                            )
                            Toast.makeText(context, "کد فعال‌سازی دوره دوم تایید گردید. ۳۰ روز تمدید شد.", Toast.LENGTH_LONG).show()
                        }
                        true
                    }
                    "1271767317" -> {
                        scope.launch {
                            preferencesRepository.save(
                                preferences.copy(
                                    licenseLevel = 3,
                                    licenseExpiryEpochMillis = Long.MAX_VALUE
                                )
                            )
                            Toast.makeText(context, "برنامه با موفقیت به‌صورت دائمی فعال‌سازی گردید.", Toast.LENGTH_LONG).show()
                        }
                        true
                    }
                    else -> {
                        Toast.makeText(context, "رمز لایسنس واردشده نامعتبر است. لطفاً رمز صحیح را وارد کنید.", Toast.LENGTH_LONG).show()
                        false
                    }
                }
            }
        )
        return
    }

    if (preferences.displayName.isBlank()) {
        OnboardingScreen(onSave = { name, monthlyToman ->
            scope.launch {
                preferencesRepository.save(
                    preferences.copy(
                        displayName = name,
                        monthlyBaseWageRial = monthlyToman.coerceAtLeast(0) * 10L
                    )
                )
            }
        })
        return
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("شیفتینو", fontWeight = FontWeight.Bold)
                        Text("مدیریت هوشمند شیفت و حقوق", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val nextMode = when (preferences.themeMode) {
                            "LIGHT" -> "DARK"
                            "DARK" -> "LIGHT"
                            else -> "DARK"
                        }
                        scope.launch { preferencesRepository.save(preferences.copy(themeMode = nextMode)) }
                    }) {
                        Icon(
                            imageVector = if (preferences.themeMode == "DARK") Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "تغییر پوسته"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        MainTab.HOME -> Icons.Default.Home
                        MainTab.CALENDAR -> Icons.Default.CalendarMonth
                        MainTab.ATTENDANCE -> Icons.Default.Timer
                        MainTab.PAYROLL -> Icons.Default.Payments
                        MainTab.SETTINGS -> Icons.Default.Settings
                    }
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(icon, contentDescription = tab.title) },
                        label = { Text(tab.title, fontSize = 10.sp) }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(Modifier.fillMaxSize().widthIn(max = 720.dp)) {
                when (selectedTab) {
                MainTab.HOME -> DashboardScreen(
                    name = preferences.displayName,
                    shifts = shifts,
                    attendance = attendance,
                    workLocations = workLocations,
                    onSaveAttendance = { scope.launch { shiftRepository.saveAttendance(it) } },
                    onGoCalendar = { selectedTab = MainTab.CALENDAR },
                    onGoAttendance = { selectedTab = MainTab.ATTENDANCE },
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= 33) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                )
                MainTab.CALENDAR -> CalendarScreen(
                    shifts = shifts,
                    userPreferences = preferences,
                    onSave = { newShift ->
                        scope.launch {
                            shiftRepository.saveShift(newShift)
                            ShiftAlarmScheduler.cancelDay(context, newShift.jalaliDate)
                            if (newShift.isOff) ShiftAlarmScheduler.scheduleOffDay(context, newShift.jalaliDate, preferences)
                            else if (!newShift.startTime.isNullOrBlank()) ShiftAlarmScheduler.scheduleShift(context, newShift.jalaliDate, newShift.startTime, newShift.endTime, preferences)
                        }
                    },
                    onImportShifts = { importedList ->
                        scope.launch {
                            shiftRepository.saveImportedShifts(importedList)
                            val updated = shiftRepository.getShiftsOnce()
                            ShiftAlarmScheduler.scheduleAll(context, updated, preferences)
                            Toast.makeText(context, "${importedList.size} شیفت با موفقیت وارد شد", Toast.LENGTH_LONG).show()
                        }
                    },
                    onGenerateMonthTemplate = { year, month ->
                        scope.launch {
                            shiftRepository.generateTemplateForMonth(year, month)
                            val updated = shiftRepository.getShiftsOnce()
                            ShiftAlarmScheduler.scheduleAll(context, updated, preferences)
                            Toast.makeText(context, "الگوی شیفت‌های این ماه ایجاد شد", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onGenerateRotationPattern = { year, month, pattern ->
                        scope.launch {
                            shiftRepository.generateRotationPattern(year, month, pattern)
                            val updated = shiftRepository.getShiftsOnce()
                            ShiftAlarmScheduler.scheduleAll(context, updated, preferences)
                            Toast.makeText(context, "الگوی چرخشی با موفقیت اعمال شد", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onClearMonthShifts = { year, month ->
                        scope.launch {
                            shiftRepository.clearMonthShifts(year, month)
                            val updated = shiftRepository.getShiftsOnce()
                            ShiftAlarmScheduler.scheduleAll(context, updated, preferences)
                            Toast.makeText(context, "شیفت‌های این ماه پاک‌سازی شدند", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                MainTab.ATTENDANCE -> AttendanceScreen(
                    shifts = shifts,
                    attendance = attendance,
                    preferences = preferences,
                    onSave = { scope.launch { shiftRepository.saveAttendance(it) } },
                    onClearAllAttendance = {
                        scope.launch {
                            shiftRepository.clearAllAttendance()
                            Toast.makeText(context, "تمامی اطلاعات کارکرد پاک‌سازی شدند", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                MainTab.PAYROLL -> PayrollScreen(
                    preferences = preferences,
                    shifts = shifts,
                    attendance = attendance,
                    onSavePreferences = { scope.launch { preferencesRepository.save(it) } }
                )
                MainTab.SETTINGS -> SettingsScreen(
                    preferences = preferences,
                    shifts = shifts,
                    attendance = attendance,
                    workLocations = workLocations,
                    payrollComponents = payrollComponents,
                    onSaveWorkLocation = { shiftRepository.saveWorkLocation(it) },
                    onDeleteWorkLocation = { id -> scope.launch { shiftRepository.deleteWorkLocation(id) } },
                    onSavePayrollComponent = { scope.launch { shiftRepository.savePayrollComponent(it) } },
                    onDeletePayrollComponent = { scope.launch { shiftRepository.deletePayrollComponent(it) } },
                    onSave = { value ->
                        scope.launch {
                            preferencesRepository.save(value)
                            ShiftAlarmScheduler.scheduleAll(context, shifts, value)
                        }
                    },
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= 33) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    onRequestExactAlarms = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            context.startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
                        }
                    }
                )
                }
            }
        }
    }
}

@Composable
private fun DeveloperFooter() {}

@Composable
private fun LicenseExpiredScreen(onUnlock: (String) -> Boolean) {
    var keyInput by remember { mutableStateOf("") }
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🔒 پایان مهلت استفاده ۳۰ روزه", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(12.dp))
                Text(
                    "مهلت استفاده ۳۰ روزه شما از نرم‌افزار شیفتینو به پایان رسیده است. برای تمدید یا فعال‌سازی برنامه، لطفاً رمز لایسنس خود را وارد نمایید.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    label = { Text("رمز لایسنس / فعال‌سازی") },
                    placeholder = { Text("رمز ورود را وارد کنید") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = {
                        if (onUnlock(keyInput)) {
                            keyInput = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = keyInput.isNotBlank()
                ) {
                    Text("تایید و فعال‌سازی")
                }
            }
        }
    }
}

@Composable
private fun OnboardingScreen(onSave: (String, Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    var wage by remember { mutableStateOf("۱۶٬۶۲۵٬۵۵۰") }
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("به شیفتینو خوش آمدید 🚀", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(10.dp))
        Text("برنامه کاری، روزهای استراحت، ورود و خروج و حقوق ماهانه متعهدشده با شرکت را مدیریت کنید.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(26.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("نام و نام خانوادگی خود را وارد کنید") },
            placeholder = { Text("مثال: علی رضایی") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = wage,
            onValueChange = { wage = it.filter { c -> c.isDigit() || c in '۰'..'۹' || c == ',' || c == '٬' } },
            label = { Text("حقوق ماهانه متعهدشده/قراردادی با شرکت (تومان)") },
            supportingText = { Text("پیش‌فرض: حداقل مزد پایه ۱۴۰۵ (۱۶٬۶۲۵٬۵۵۰ تومان)؛ قابل ویرایش") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(26.dp))
        Button(
            onClick = {
                val parsed = wage.toEnglishDigits().replace(",", "").replace("٬", "").toLongOrNull() ?: 16_625_550L
                if (name.trim().isNotBlank()) onSave(name.trim(), parsed)
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = name.trim().isNotBlank()
        ) { Text("ذخیره و شروع استفاده") }
        Spacer(Modifier.height(12.dp))
        Text("اطلاعات به‌صورت آفلاین و محلی ذخیره شده و نیازی به اینترنت نیست.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        DeveloperFooter()
    }
}

@Composable
private fun QuickAttendanceCard(
    todayDate: String,
    attendance: List<AttendanceEntity>,
    onSaveAttendance: (AttendanceEntity) -> Unit
) {
    val record = attendance.find { it.jalaliDate == todayDate }
    val currentTime = { LocalTime.now(ZoneId.of("Asia/Tehran")).toString().take(5) }
    val context = LocalContext.current

    val hasClockedIn = record?.actualStart?.isNotBlank() == true
    val hasClockedOut = record?.actualEnd?.isNotBlank() == true

    val statusText = when {
        hasClockedIn && !hasClockedOut -> "🟢 در حال کار"
        hasClockedIn && hasClockedOut -> "🔴 پایان کار"
        else -> "⚪ هنوز وارد نشده‌اید"
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (hasClockedIn && !hasClockedOut) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ثبت سریع تردد امروز (${todayDate.toPersianDigits()})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(statusText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("ساعت ورود: ${record?.actualStart?.ifBlank { "ثبت نشده" } ?: "ثبت نشده"}", style = MaterialTheme.typography.bodyMedium)
                Text("ساعت خروج: ${record?.actualEnd?.ifBlank { "ثبت نشده" } ?: "ثبت نشده"}", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val timeNow = currentTime()
                        val updated = record?.copy(actualStart = timeNow) ?: AttendanceEntity(jalaliDate = todayDate, actualStart = timeNow)
                        onSaveAttendance(updated)
                        Toast.makeText(context, "ورود شما در ساعت $timeNow ثبت گردید 🟢", Toast.LENGTH_LONG).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("🟢 ثبت ورود (Clock In)", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        if (!hasClockedIn) {
                            Toast.makeText(context, "لطفاً ابتدا ثبت ورود کنید!", Toast.LENGTH_SHORT).show()
                        } else {
                            val timeNow = currentTime()
                            val updated = record.copy(actualEnd = timeNow)
                            onSaveAttendance(updated)
                            Toast.makeText(context, "خروج شما در ساعت $timeNow ثبت گردید 🔴", Toast.LENGTH_LONG).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("🔴 ثبت خروج (Clock Out)", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DashboardScreen(
    name: String,
    shifts: List<ShiftEntity>,
    attendance: List<AttendanceEntity>,
    workLocations: List<WorkLocationEntity>,
    onSaveAttendance: (AttendanceEntity) -> Unit,
    onGoCalendar: () -> Unit,
    onGoAttendance: () -> Unit,
    onRequestNotifications: () -> Unit
) {
    var today by remember { mutableStateOf(JalaliDate.nowTehran()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            today = JalaliDate.nowTehran()
        }
    }
    val upcoming = shifts.filter {
        val dt = runCatching { JalaliDate.parse(it.jalaliDate) }.getOrNull()
        dt != null && dt >= today
    }.minByOrNull { it.jalaliDate }
    val todayShift = shifts.firstOrNull { it.jalaliDate == today.key() }

    val nextOff = shifts.filter {
        val dt = runCatching { JalaliDate.parse(it.jalaliDate) }.getOrNull()
        it.isOff && dt != null && dt >= today
    }.minByOrNull { it.jalaliDate }

    val offCountdown = nextOff?.let {
        val dt = runCatching { JalaliDate.parse(it.jalaliDate) }.getOrNull()
        if (dt != null) JalaliDate.daysBetween(today, dt).coerceAtLeast(0) else null
    }

    val currentMonthShifts = shifts.filter {
        val dt = runCatching { JalaliDate.parse(it.jalaliDate) }.getOrNull()
        dt != null && dt.year == today.year && dt.month == today.month
    }
    val attendanceMinutes = attendance.filter { record ->
        val dt = runCatching { JalaliDate.parse(record.jalaliDate) }.getOrNull()
        dt != null && dt.year == today.year && dt.month == today.month
    }.sumOf {
        if (it.actualStart.isNotBlank() && it.actualEnd.isNotBlank()) {
            runCatching { (PayrollCalculator.durationMinutes(it.actualStart, it.actualEnd) - it.breakMinutes).coerceAtLeast(0) }.getOrDefault(0)
        } else 0
    }
    val totalWorkDays = currentMonthShifts.count { !it.isOff }
    val totalOffDays = currentMonthShifts.count { it.isOff }
    val monthProgress = (today.day.toFloat() / JalaliDate.monthLength(today.year, today.month).toFloat()).coerceIn(0f, 1f)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var notificationDenied by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationDenied = Build.VERSION.SDK_INT >= 33 &&
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp)) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 10.dp, bottom = 18.dp)) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("سلام $name 👋", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                            Text(
                                "${today.day.toPersianDigits()} ${persianMonth(today.month)} ${today.year.toPersianDigits()}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                            )
                            Text(
                                when {
                                    todayShift == null -> "برای امروز شیفتی ثبت نشده"
                                    todayShift.isOff -> "امروز روز استراحت شماست"
                                    else -> "شیفت امروز: ${todayShift.startTime} تا ${todayShift.endTime}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
            item {
                AttendanceHomeCard(workLocations)
            }
            if (notificationDenied) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("اعلان‌ها هنوز فعال نیستند", fontWeight = FontWeight.SemiBold)
                                Text("برای دریافت یادآور روزهای استراحت، اجازه اعلان را فعال کن.", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = onRequestNotifications) { Text("فعال‌سازی") }
                        }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary), shape = RoundedCornerShape(24.dp)) {
                    Column(Modifier.fillMaxWidth().padding(20.dp)) {
                        Text("شیفت بعدی", color = Color.White.copy(alpha = .8f))
                        Spacer(Modifier.height(8.dp))
                        if (upcoming != null) {
                            val nextDate = runCatching { JalaliDate.parse(upcoming.jalaliDate) }.getOrNull()
                            if (nextDate != null) {
                                Text("${nextDate.day.toPersianDigits()} ${persianMonth(nextDate.month)} ${nextDate.year.toPersianDigits()}", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(if (upcoming.isOff) "روز استراحت 🌿" else "${upcoming.startTime} تا ${upcoming.endTime}", color = Color.White, style = MaterialTheme.typography.titleLarge)
                        } else {
                            Text("شیفتی برای روزهای آینده ثبت نشده است", color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text("از بخش تقویم می‌توانید فایل اکسل برنامه کاری را بارگذاری کنید یا دستی شیفت اضافه کنید.", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onGoCalendar, border = BorderStroke(1.dp, Color.White.copy(alpha = .7f))) { Text("مشاهده تقویم", color = Color.White) }
                            OutlinedButton(onClick = onGoAttendance, border = BorderStroke(1.dp, Color.White.copy(alpha = .7f))) { Text("ثبت کارکرد", color = Color.White) }
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryCard("تا استراحت بعدی", offCountdown?.let { "$it روز" } ?: "ثبت نشده", "🌿", Modifier.weight(1f))
                    SummaryCard("کارکرد این ماه", formatHoursMinutes(attendanceMinutes), "⏱", Modifier.weight(1f))
                }
            }
            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("خلاصه وضعیت ${persianMonth(today.month)}", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("روزهای کاری: ${totalWorkDays.toPersianDigits()} روز", style = MaterialTheme.typography.bodyMedium)
                            Text("روزهای استراحت: ${totalOffDays.toPersianDigits()} روز", style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("پیشرفت ماه: ${today.day.toPersianDigits()} از ${JalaliDate.monthLength(today.year, today.month).toPersianDigits()} روز گذشت", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { monthProgress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("روزهای استراحت ${persianMonth(today.month)}", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        val currentMonthOffs = shifts.filter {
                            val dt = runCatching { JalaliDate.parse(it.jalaliDate) }.getOrNull()
                            it.isOff && dt != null && dt.year == today.year && dt.month == today.month
                        }
                        if (currentMonthOffs.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                currentMonthOffs.forEach { day ->
                                    val dt = runCatching { JalaliDate.parse(day.jalaliDate) }.getOrNull()
                                    if (dt != null) {
                                        Box(Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                            Text(dt.day.toPersianDigits(), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        } else {
                            Text("روز استراحتی در این ماه ثبت نشده است", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("یادآوری شب قبل و صبح روز استراحت طبق تنظیمات اعلان ارسال خواهد شد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { DeveloperFooter() }
        }
    }
}

@Composable
private fun SummaryCard(title: String, value: String, emoji: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(emoji, fontSize = 20.sp)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarScreen(
    shifts: List<ShiftEntity>,
    userPreferences: UserPreferences,
    onSave: (ShiftEntity) -> Unit,
    onImportShifts: (List<ShiftEntity>) -> Unit,
    onGenerateMonthTemplate: (year: Int, month: Int) -> Unit,
    onGenerateRotationPattern: (year: Int, month: Int, pattern: String) -> Unit,
    onClearMonthShifts: (year: Int, month: Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { JalaliDate.nowTehran() }
    var year by remember { mutableStateOf(today.year) }
    var month by remember { mutableStateOf(today.month) }
    var editShift by remember { mutableStateOf<ShiftEntity?>(null) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var showRotationDialog by remember { mutableStateOf(false) }
    var urlInputText by remember { mutableStateOf("") }
    var isLoadingOnline by remember { mutableStateOf(false) }
    var importProgress by remember { mutableStateOf<Float?>(null) }
    var importStatusText by remember { mutableStateOf("") }

    val currentMonthPattern = "%04d/%02d/".format(year, month)
    val hasMonthShifts = shifts.any { it.jalaliDate.startsWith(currentMonthPattern) }
    val shiftMap = shifts.associateBy { it.jalaliDate }
    val firstDay = JalaliDate(year, month, 1)
    val firstColumn = (firstDay.dayOfWeek().value + 1) % 7 // Saturday = 0

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    val mimeType = context.contentResolver.getType(uri)?.lowercase().orEmpty()
                    val path = uri.path?.lowercase().orEmpty()
                    val isImage = mimeType.startsWith("image/") || path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".jpeg")

                    val progressHandler: (ir.vaziri.noobatyar.domain.ImportProgress) -> Unit = { prog ->
                        importProgress = prog.fraction
                        importStatusText = prog.message
                    }

                    val imported = if (isImage) {
                        ImageScheduleParser.parseImage(context, uri, userPreferences.displayName, onProgress = progressHandler)
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            ScheduleParser.parseStreamWithProgress(stream, userPreferences.displayName, onProgress = progressHandler)
                        } ?: emptyList()
                    }

                    withContext(Dispatchers.Main) {
                        if (imported.isNotEmpty()) {
                            val diffs = ScheduleDiffEngine.compareSchedules(shifts, imported)
                            onImportShifts(imported)
                            val firstDate = runCatching { JalaliDate.parse(imported.first().jalaliDate) }.getOrNull()
                            if (firstDate != null) {
                                year = firstDate.year
                                month = firstDate.month
                            }
                            val targetName = userPreferences.displayName.ifBlank { "شما" }
                            val changeSummary = if (diffs.isNotEmpty()) " (${diffs.size} تغییر نسبت به قبل)" else ""
                            Toast.makeText(context, "${imported.size} شیفت برای «$targetName» با موفقیت استخراج و همگام شد$changeSummary", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "شیفت معتبری یافت نشد. اطمینان حاصل کنید فایل یا عکس حاوی تاریخ و شیفت کاری است.", Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "خطا در خواندن فایل یا تصویر: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                } finally {
                    withContext(Dispatchers.Main) {
                        importProgress = null
                        importStatusText = ""
                    }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${persianMonth(month)} ${year.toPersianDigits()}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row {
                TextButton(onClick = { if (month == 1) { month = 12; year-- } else month-- }) { Text("ماه قبل") }
                TextButton(onClick = { if (month == 12) { month = 1; year++ } else month++ }) { Text("بعد") }
            }
        }

        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = { filePicker.launch("*/*") },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("بارگذاری عکس / اکسل / CSV", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { showUrlDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Text("لینک شیت آنلاین 🌐", fontSize = 11.sp)
            }
        }

        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = { showRotationDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Text("الگوی چرخشی (۲۲/۸، ۴/۲...)", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = {
                    val currentMonthShifts = shifts.filter { it.jalaliDate.startsWith(currentMonthPattern) }
                    val text = buildString {
                        appendLine("📅 برنامه کاری ${persianMonth(month)} ${year.toPersianDigits()} (${userPreferences.displayName})")
                        if (currentMonthShifts.isEmpty()) appendLine("شیفتی در این ماه ثبت نشده است.")
                        else {
                            currentMonthShifts.forEach {
                                if (it.isOff) appendLine("• ${it.jalaliDate.toPersianDigits()}: تعطیل / استراحت")
                                else appendLine("• ${it.jalaliDate.toPersianDigits()}: ${it.startTime ?: "08:00"} تا ${it.endTime ?: "16:00"} (${it.label})")
                            }
                        }
                    }
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, text)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری برنامه کاری"))
                }
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            if (hasMonthShifts) {
                OutlinedButton(onClick = { showClearConfirmDialog = true }) {
                    Text("پاک‌سازی ماه", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }
            }
            IconButton(onClick = { showGuideDialog = true }) {
                Icon(Icons.Default.Info, contentDescription = "راهنما")
            }
        }

        importProgress?.let { progress ->
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(
                    text = "$importStatusText (${(progress * 100).toInt().toPersianDigits()}٪)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
            }
        }

        if (shifts.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("هنوز شیفتی ثبت نشده است", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("عکس شیفت، فایل اکسل، لینک گوگل‌شیت قرار دهید یا الگوی چرخشی بسازید.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { onGenerateMonthTemplate(year, month) }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("الگوی نمونه", fontSize = 11.sp)
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("ش", "ی", "د", "س", "چ", "پ", "ج").forEach { Text(it, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Spacer(Modifier.height(8.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            items(firstColumn) { Spacer(Modifier.height(66.dp)) }
            items(JalaliDate.monthLength(year, month)) { index ->
                val day = index + 1
                val key = "%04d/%02d/%02d".format(year, month, day)
                val shift = shiftMap[key]
                val isToday = (today.year == year && today.month == month && today.day == day)
                CalendarDayCell(day, shift, isToday = isToday) { editShift = shift ?: ShiftEntity(key, "08:00", "16:00", false) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            LegendDot(Color(0xFF2E8B67), "روز کاری")
            LegendDot(Color(0xFFD39A55), "استراحت / تعطیل")
        }
    }
    editShift?.let { current ->
        ShiftEditDialog(current, onDismiss = { editShift = null }, onSave = {
            onSave(it)
            editShift = null
        })
    }
    if (showUrlDialog) {
        AlertDialog(
            onDismissRequest = { if (!isLoadingOnline) showUrlDialog = false },
            title = { Text("دریافت از لینک شیت آنلاین (گوگل شیت / CSV)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("آدرس لینک گوگل‌شیت یا فایل CSV آنلاین را وارد کنید:")
                    OutlinedTextField(
                        value = urlInputText,
                        onValueChange = { urlInputText = it },
                        label = { Text("آدرس URL شیت (گوگل شیت / CSV)") },
                        placeholder = { Text("https://docs.google.com/spreadsheets/d/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        if (userPreferences.displayName.isNotBlank())
                            "برنامه به‌صورت خودکار بر اساس نام شما («${userPreferences.displayName}») ستون یا سطر مربوطه را استخراج خواهد نمود."
                        else
                            "برنامه به‌صورت خودکار ستون یا سطر مربوطه شیفت کاری شما را استخراج خواهد نمود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (urlInputText.trim().isNotBlank()) {
                            isLoadingOnline = true
                            scope.launch(Dispatchers.IO) {
                                try {
                                    val progressHandler: (ir.vaziri.noobatyar.domain.ImportProgress) -> Unit = { prog ->
                                        importProgress = prog.fraction
                                        importStatusText = prog.message
                                    }
                                    val imported = ScheduleParser.parseFromUrlWithProgress(urlInputText, userPreferences.displayName, onProgress = progressHandler)
                                    withContext(Dispatchers.Main) {
                                        isLoadingOnline = false
                                        if (imported.isNotEmpty()) {
                                            onImportShifts(imported)
                                            val firstDate = runCatching { JalaliDate.parse(imported.first().jalaliDate) }.getOrNull()
                                            if (firstDate != null) {
                                                year = firstDate.year
                                                month = firstDate.month
                                            }
                                            Toast.makeText(context, "${imported.size} شیفت با موفقیت همگام گردید", Toast.LENGTH_LONG).show()
                                            showUrlDialog = false
                                        } else {
                                            Toast.makeText(context, "شیفتی استخراج نشد. بررسی کنید دسترسی لینک عمومی (Public) باشد.", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                } catch (e: Exception) {
                                    withContext(Dispatchers.Main) {
                                        isLoadingOnline = false
                                        Toast.makeText(context, "خطا در دریافت شیت آنلاین: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                    }
                                } finally {
                                    withContext(Dispatchers.Main) {
                                        importProgress = null
                                        importStatusText = ""
                                    }
                                }
                            }
                        }
                    },
                    enabled = !isLoadingOnline && urlInputText.trim().isNotBlank()
                ) {
                    Text(if (isLoadingOnline) "در حال دریافت..." else "دریافت و همگام‌سازی")
                }
            },
            dismissButton = { TextButton(onClick = { showUrlDialog = false }, enabled = !isLoadingOnline) { Text("انصراف") } }
        )
    }
    if (showRotationDialog) {
        AlertDialog(
            onDismissRequest = { showRotationDialog = false },
            title = { Text("انتخاب الگوی چرخشی شیفت") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("یکی از الگوهای چرخشی رایج زیر را انتخاب کنید:")
                    OutlinedButton(onClick = { onGenerateRotationPattern(year, month, "22_8"); showRotationDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("۲۲ روز کار / ۸ روز استراحت (۲۲/۸)") }
                    OutlinedButton(onClick = { onGenerateRotationPattern(year, month, "14_14"); showRotationDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("۱۴ روز کار / ۱۴ روز استراحت (۱۴/۱۴)") }
                    OutlinedButton(onClick = { onGenerateRotationPattern(year, month, "4_2"); showRotationDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("۴ روز کار / ۲ روز استراحت (۴/۲)") }
                    OutlinedButton(onClick = { onGenerateRotationPattern(year, month, "2_2_2"); showRotationDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("۲-۲-۲ (۲ صبح، ۲ عصر، ۲ شب، ۲ استراحت)") }
                    OutlinedButton(onClick = { onGenerateRotationPattern(year, month, "24_48"); showRotationDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("۲۴ ساعت کار / ۴۸ ساعت استراحت (۲۴/۴۸)") }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showRotationDialog = false }) { Text("انصراف") } }
        )
    }
    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("پاک‌سازی شیفت‌های ${persianMonth(month)}") },
            text = { Text("آیا اطمینان دارید که می‌خواهید تمام شیفت‌های ثبت‌شده برای این ماه را پاک کنید؟") },
            confirmButton = {
                TextButton(onClick = {
                    onClearMonthShifts(year, month)
                    showClearConfirmDialog = false
                }) { Text("بله، پاک شود", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showClearConfirmDialog = false }) { Text("انصراف") } }
        )
    }
    if (showGuideDialog) {
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            title = { Text("راهنمای کامل ورود شیفت و برنامه کاری") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📷 **بارگذاری عکس برنامه کاری:**", fontWeight = FontWeight.Bold)
                    Text("می‌توانید از جدول برنامه کاری پرینت‌شده یا عکس گوشی تصویر بگیرید تا متن و تاریخ‌ها هوشمندانه خوانده شوند.")
                    Spacer(Modifier.height(4.dp))
                    Text("📊 **بارگذاری اکسل / CSV / جستجو بر اساس نام:**", fontWeight = FontWeight.Bold)
                    Text("در شیت‌های چندنفره شرکتی، سیستم بر اساس نام شما («${userPreferences.displayName}») ستون یا سطر مربوطه شما را پیدا کرده و وارد می‌کند.")
                    Spacer(Modifier.height(4.dp))
                    Text("🌐 **لینک گوگل شیت آنلاین:**", fontWeight = FontWeight.Bold)
                    Text("لینک گوگل‌شیت شرکت را وارد کنید تا برنامه کاری شما همیشه زنده و آفلاین همگام شود.")
                }
            },
            confirmButton = { TextButton(onClick = { showGuideDialog = false }) { Text("متوجه شدم") } }
        )
    }
}

@Composable
private fun CalendarDayCell(
    day: Int,
    shift: ShiftEntity?,
    isToday: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        shift?.isOff == true -> MaterialTheme.colorScheme.secondaryContainer
        shift != null -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val border = if (isToday) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null

    Column(
        Modifier.fillMaxWidth().height(66.dp)
            .then(if (border != null) Modifier.border(border, RoundedCornerShape(12.dp)) else Modifier)
            .clip(RoundedCornerShape(12.dp)).background(bg)
            .clickable(onClick = onClick).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isToday) {
            Text("امروز", fontSize = 8.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        Text(
            day.toPersianDigits(),
            fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold,
            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        Text(
            when {
                shift == null -> "—"
                shift.isOff -> "تعطیل"
                shift.startTime.isNullOrBlank() -> "کاری"
                !shift.endTime.isNullOrBlank() -> "${shift.startTime} - ${shift.endTime}".toPersianDigits()
                else -> shift.startTime.toPersianDigits()
            },
            fontSize = 9.sp,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ShiftEditDialog(
    shift: ShiftEntity,
    onDismiss: () -> Unit,
    onSave: (ShiftEntity) -> Unit
) {
    var isOff by remember(shift) { mutableStateOf(shift.isOff) }
    var start by remember(shift) { mutableStateOf(shift.startTime ?: "08:00") }
    var end by remember(shift) { mutableStateOf(shift.endTime ?: "16:00") }
    var note by remember(shift) { mutableStateOf(shift.note) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ویرایش شیفت ${shift.jalaliDate.toPersianDigits()}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isOff, onCheckedChange = { isOff = it })
                    Text("این روز، روز استراحت است")
                }
                if (!isOff) {
                    OutlinedTextField(value = start, onValueChange = { start = it.toEnglishDigits() }, label = { Text("ساعت ورود برنامه‌ای") }, singleLine = true)
                    OutlinedTextField(value = end, onValueChange = { end = it.toEnglishDigits() }, label = { Text("ساعت خروج برنامه‌ای") }, singleLine = true)
                    Text("برای شیفت عبوری از نیمه‌شب، ساعت پایان مانند 01:00 وارد شود.", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("یادداشت (اختیاری)") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val normStart = normalizeTime(start)
                val normEnd = normalizeTime(end)
                val validTimes = isOff || (runCatching { LocalTime.parse(normStart); LocalTime.parse(normEnd) }.isSuccess)
                if (validTimes) onSave(shift.copy(startTime = if (isOff) null else normStart, endTime = if (isOff) null else normEnd, isOff = isOff, note = note))
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun AttendanceScreen(
    shifts: List<ShiftEntity>,
    attendance: List<AttendanceEntity>,
    preferences: UserPreferences,
    onSave: (AttendanceEntity) -> Unit,
    onClearAllAttendance: () -> Unit
) {
    val exportScope = rememberCoroutineScope()
    val records = attendance.associateBy { it.jalaliDate }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val todayKey = remember { JalaliDate.nowTehran().key() }
    val context = LocalContext.current
    val workShifts = shifts.filter { !it.isOff }
    val sortedWorkShifts = remember(workShifts, todayKey) {
        workShifts.sortedWith(compareByDescending<ShiftEntity> { it.jalaliDate == todayKey }.thenBy { it.jalaliDate })
    }
    val recordedCount = attendance.count { it.actualStart.isNotBlank() || it.actualEnd.isNotBlank() }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("ثبت ورود و خروج", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (recordedCount > 0) {
                OutlinedButton(onClick = { showClearConfirm = true }) {
                    Text("پاک‌سازی همه کارکردها", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }
        Text("روی هر روز کاری بزنید و ساعت واقعی ورود، خروج، مرخصی ساعتی و اضافه‌کاری را ثبت کنید.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("دریافت خروجی کارکردها و GPS", fontWeight = FontWeight.Bold)
                    Text("فایل اکسل / CSV شامل ورود، خروج، آدرس محله و لینک گوگل مپ", style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        val today = JalaliDate.nowTehran()
                        exportAndShareXlsxReport(exportScope, context, preferences, shifts, attendance, today.year, today.month)
                    }
                ) {
                    Text("دانلود اکسل (.xlsx)")
                }
            }
        }

        if (recordedCount == 0 && sortedWorkShifts.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                Text(
                    "شما هنوز هیچ کارکرد واقعی (ورود و خروج) ثبت نکرده‌اید. برای ثبت، روی یکی از روزهای کاری زیر بزنید.",
                    modifier = Modifier.padding(12.dp),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        if (sortedWorkShifts.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("کارکردی برای نمایش وجود ندارد", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("ابتدا شیفت‌های کاری خود را در تب «تقویم» ثبت یا از اکسل وارد کنید تا بتوانید ورود و خروج ثبت کنید.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)) {
                lazyItems(sortedWorkShifts) { shift ->
                    val record = records[shift.jalaliDate]
                    val isToday = (shift.jalaliDate == todayKey)
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { selectedDate = shift.jalaliDate },
                        border = if (isToday) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (isToday) {
                                        Text("🟢 امروز", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                                    }
                                    Text(shift.jalaliDate.toPersianDigits(), fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(2.dp))
                                Text("برنامه: ${shift.startTime ?: "—"} تا ${shift.endTime ?: "—"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    if (record == null || (record.actualStart.isBlank() && record.actualEnd.isBlank())) "ورود و خروج ثبت نشده"
                                    else "واقعی: ${record.actualStart.ifBlank { "—" }} تا ${record.actualEnd.ifBlank { "—" }} (استراحت/مرخصی: ${record.breakMinutes} د)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(if (record?.actualEnd?.isNotBlank() == true) "ثبت‌شده ✓" else "ثبت کارکرد", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
    selectedDate?.let { date ->
        AttendanceEditDialog(date, records[date], onDismiss = { selectedDate = null }, onSave = {
            onSave(it)
            selectedDate = null
        })
    }
    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("پاک‌سازی همه کارکردها") },
            text = { Text("آیا اطمینان دارید که می‌خواهید تمامی ورود و خروج‌های ثبت‌شده را پاک‌سازی کنید؟") },
            confirmButton = {
                TextButton(onClick = {
                    onClearAllAttendance()
                    showClearConfirm = false
                }) { Text("بله، پاک شود", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun AttendanceEditDialog(
    date: String,
    current: AttendanceEntity?,
    onDismiss: () -> Unit,
    onSave: (AttendanceEntity) -> Unit
) {
    val currentTime = { LocalTime.now(ZoneId.of("Asia/Tehran")).toString().take(5) }
    var start by remember(date) { mutableStateOf(current?.actualStart ?: "") }
    var end by remember(date) { mutableStateOf(current?.actualEnd ?: "") }
    var breakText by remember(date) { mutableStateOf((current?.breakMinutes ?: 0).toString()) }
    var overtimeText by remember(date) { mutableStateOf((current?.approvedOvertimeMinutes ?: 0).toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("کارکرد ${date.toPersianDigits()}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = start, onValueChange = { start = it.toEnglishDigits() }, label = { Text("ورود واقعی (HH:mm)") }, singleLine = true)
                TextButton(onClick = { start = currentTime() }) { Text("ثبت ورود با ساعت فعلی") }
                OutlinedTextField(value = end, onValueChange = { end = it.toEnglishDigits() }, label = { Text("خروج واقعی (HH:mm)") }, singleLine = true)
                TextButton(onClick = { end = currentTime() }) { Text("ثبت خروج با ساعت فعلی") }
                OutlinedTextField(value = breakText, onValueChange = { breakText = it.filter(Char::isDigit) }, label = { Text("استراحت بدون حقوق (دقیقه)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = overtimeText, onValueChange = { overtimeText = it.filter(Char::isDigit) }, label = { Text("اضافه‌کاری تأییدشده (دقیقه)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val normStart = normalizeTime(start)
                val normEnd = normalizeTime(end)
                val valid = (normStart.isBlank() || runCatching { LocalTime.parse(normStart) }.isSuccess) && (normEnd.isBlank() || runCatching { LocalTime.parse(normEnd) }.isSuccess)
                if (valid) onSave(
                    AttendanceEntity(
                        jalaliDate = date,
                        actualStart = normStart,
                        actualEnd = normEnd,
                        breakMinutes = breakText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                        approvedOvertimeMinutes = overtimeText.toIntOrNull()?.coerceAtLeast(0) ?: 0
                    )
                )
            }) { Text("ذخیره کارکرد") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun PayrollScreen(
    preferences: UserPreferences,
    shifts: List<ShiftEntity>,
    attendance: List<AttendanceEntity>,
    onSavePreferences: (UserPreferences) -> Unit
) {
    val exportScope = rememberCoroutineScope()
    val context = LocalContext.current
    var wageText by remember(preferences.monthlyBaseWageRial) {
        mutableStateOf((preferences.monthlyBaseWageRial / 10).toString().toPersianDigits())
    }
    val today = JalaliDate.nowTehran()
    val monthPattern = "%04d/%02d/".format(today.year, today.month)
    val monthAttendance = attendance.filter { it.jalaliDate.startsWith(monthPattern) }

    val overtimeMinutes = monthAttendance.sumOf { it.approvedOvertimeMinutes.toLong() }
    val nightMinutes = if (preferences.nightPremiumEligible) monthAttendance.sumOf {
        if (it.actualStart.isNotBlank() && it.actualEnd.isNotBlank()) {
            val grossNight = runCatching { PayrollCalculator.nightMinutes(it.actualStart, it.actualEnd).toLong() }.getOrDefault(0L)
            (grossNight - it.breakMinutes).coerceAtLeast(0L)
        } else 0L
    } else 0L

    val result = runCatching {
        PayrollCalculator.calculate(
            PayrollInput(
                monthlyOrdinaryWageRial = preferences.monthlyBaseWageRial,
                approvedOvertimeMinutes = overtimeMinutes,
                eligibleNightMinutes = nightMinutes,
                hourlyDivisor = preferences.hourlyDivisor,
                overtimeMultiplier = BigDecimal.valueOf(preferences.overtimeMultiplier),
                includeHousingAllowance = preferences.includeHousingAllowance,
                housingAllowanceRial = preferences.housingAllowanceRial,
                includeFoodAllowance = preferences.includeFoodAllowance,
                foodAllowanceRial = preferences.foodAllowanceRial,
                isMarried = preferences.isMarried,
                maritalAllowanceRial = preferences.maritalAllowanceRial,
                hasChildren = preferences.hasChildren,
                childrenCount = preferences.childrenCount,
                childAllowancePerChildRial = preferences.childAllowancePerChildRial,
                dailySeniorityRial = preferences.dailySeniorityRial,
                shiftAllowanceType = preferences.shiftAllowanceType,
                deductInsurance = preferences.deductInsurance,
                insuranceRate = BigDecimal.valueOf(preferences.insuranceRate),
                deductTax = preferences.deductTax,
                taxExemptionThresholdRial = preferences.taxExemptionThresholdRial
            )
        )
    }.getOrNull()

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 14.dp)) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 12.dp, bottom = 18.dp)) {
            item {
                Text("برآورد حقوق قانون کار ۱۴۰۵", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("محاسبه حقوق، حق مسکن (۳ م.ت)، بن (۲.۲ م.ت)، عائله‌مندی (۵۰۰ ک.ت)، حق اولاد و کسورات بیمه و مالیات.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Text("خالص دریافتی برآوردی (نهایی)", color = Color.White.copy(alpha = .8f))
                        Text(result?.let { formatTomanFromRial(it.netEstimateRial) } ?: "—", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("پس از کسر بیمه تامین اجتماعی و مالیات", color = Color.White.copy(alpha = .8f), style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(4.dp))
                        Text("جمع ناخالص: ${result?.let { formatTomanFromRial(it.grossEstimateRial) } ?: "—"}", color = Color.White.copy(alpha = .9f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val text = buildString {
                                        appendLine("📊 برآورد فیش حقوقی ۱۴۰۵ شیفتینو (${preferences.displayName})")
                                        appendLine("• حقوق پایه مبنا: ${formatTomanFromRial(preferences.monthlyBaseWageRial)}")
                                        if (preferences.isMarried) appendLine("• حق همسر / عائله‌مندی: ${result?.let { formatTomanFromRial(it.maritalAllowanceRial) }}")
                                        if (preferences.hasChildren && preferences.childrenCount > 0) appendLine("• حق اولاد (${preferences.childrenCount} فرزند): ${result?.let { formatTomanFromRial(it.childAllowanceRial) }}")
                                        if (preferences.includeHousingAllowance) appendLine("• حق مسکن: ${result?.let { formatTomanFromRial(it.housingAllowanceRial) }}")
                                        if (preferences.includeFoodAllowance) appendLine("• بن خواروبار / کارگری: ${result?.let { formatTomanFromRial(it.foodAllowanceRial) }}")
                                        if (preferences.dailySeniorityRial > 0) appendLine("• پایه سنوات: ${result?.let { formatTomanFromRial(it.seniorityPayRial) }}")
                                        if (overtimeMinutes > 0) appendLine("• اضافه‌کاری (${formatHoursMinutes(overtimeMinutes.toInt())}): ${result?.let { formatTomanFromRial(it.overtimePayRial) }}")
                                        if (preferences.nightPremiumEligible) appendLine("• فوق‌العاده شب‌کاری: ${result?.let { formatTomanFromRial(it.nightPremiumRial) }}")
                                        if (preferences.shiftAllowanceType != "NONE") appendLine("• فوق‌العاده نوبت‌کاری: ${result?.let { formatTomanFromRial(it.shiftAllowanceRial) }}")
                                        appendLine("------------------------------")
                                        appendLine("💰 جمع ناخالص: ${result?.let { formatTomanFromRial(it.grossEstimateRial) }}")
                                        if (preferences.deductInsurance) appendLine("➖ بیمه ۷٪ سهم کارگر: ${result?.let { formatTomanFromRial(it.insuranceDeductionRial) }}")
                                        if (preferences.deductTax) appendLine("➖ مالیات حقوق: ${result?.let { formatTomanFromRial(it.taxDeductionRial) }}")
                                        appendLine("==============================")
                                        appendLine("💵 خالص دریافتی قابل پرداخت: ${result?.let { formatTomanFromRial(it.netEstimateRial) }}")
                                    }
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, text)
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری فیش حقوقی"))
                                },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = .7f))
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("فیش حقوقی", color = Color.White)
                            }

                            OutlinedButton(
                                onClick = {
                                    val today = JalaliDate.nowTehran()
                                    exportAndShareXlsxReport(exportScope, context, preferences, shifts, attendance, today.year, today.month)
                                },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = .7f))
                            ) {
                                Text("دانلود اکسل (.xlsx)", color = Color.White)
                            }
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = wageText,
                    onValueChange = { wageText = it.filter { c -> c.isDigit() || c in '۰'..'۹' || c == ',' || c == '٬' } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("حقوق پایه ماهانه ۳۰ روزه (تومان)") },
                    supportingText = { Text("پیش‌فرض بخشنامه مزد ۱۴۰۵: ۱۶٬۶۲۵٬۵۵۰ تومان") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Spacer(Modifier.height(6.dp))
                Button(onClick = {
                    val toman = wageText.toEnglishDigits().replace(",", "").replace("٬", "").toLongOrNull()
                    if (toman != null && toman >= 0) onSavePreferences(preferences.copy(monthlyBaseWageRial = toman * 10L))
                }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره حقوق پایه") }
            }
            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("ریز فیش حقوقی سال ۱۴۰۵", fontWeight = FontWeight.Bold)
                        PayRow("حقوق مبنای ماهانه", formatTomanFromRial(preferences.monthlyBaseWageRial))
                        if (preferences.isMarried) {
                            PayRow("حق عائله‌مندی (همسر)", result?.let { formatTomanFromRial(it.maritalAllowanceRial) } ?: "—")
                        }
                        if (preferences.hasChildren && preferences.childrenCount > 0) {
                            PayRow("حق اولاد (${preferences.childrenCount.toPersianDigits()} فرزند)", result?.let { formatTomanFromRial(it.childAllowanceRial) } ?: "—")
                        }
                        if (preferences.includeHousingAllowance) {
                            PayRow("حق مسکن (مصوب هیئت وزیران)", result?.let { formatTomanFromRial(it.housingAllowanceRial) } ?: "—")
                        }
                        if (preferences.includeFoodAllowance) {
                            PayRow("بن کارگری / خواروبار", result?.let { formatTomanFromRial(it.foodAllowanceRial) } ?: "—")
                        }
                        if (preferences.dailySeniorityRial > 0) {
                            PayRow("پایه سنوات ماهانه", result?.let { formatTomanFromRial(it.seniorityPayRial) } ?: "—")
                        }
                        if (overtimeMinutes > 0) {
                            PayRow("اضافه‌کاری (${formatHoursMinutes(overtimeMinutes.toInt())})", result?.let { formatTomanFromRial(it.overtimePayRial) } ?: "—")
                        }
                        if (preferences.nightPremiumEligible && nightMinutes > 0) {
                            PayRow("فوق‌العاده شب‌کاری (۳۵٪)", result?.let { formatTomanFromRial(it.nightPremiumRial) } ?: "—")
                        }
                        if (preferences.shiftAllowanceType != "NONE") {
                            PayRow("فوق‌العاده نوبت‌کاری", result?.let { formatTomanFromRial(it.shiftAllowanceRial) } ?: "—")
                        }
                        HorizontalDivider()
                        PayRow("جمع کل ناخالص", result?.let { formatTomanFromRial(it.grossEstimateRial) } ?: "—", bold = true)
                        if (preferences.deductInsurance) {
                            PayRow("کسر بیمه ۷٪ سهم کارگر", "- " + (result?.let { formatTomanFromRial(it.insuranceDeductionRial) } ?: "—"))
                        }
                        if (preferences.deductTax) {
                            PayRow("کسر مالیات حقوق (معافیت ۴۰ م.ت)", "- " + (result?.let { formatTomanFromRial(it.taxDeductionRial) } ?: "—"))
                        }
                        HorizontalDivider()
                        PayRow("خالص دریافتی نهایی", result?.let { formatTomanFromRial(it.netEstimateRial) } ?: "—", bold = true)
                    }
                }
            }
            item { DeveloperFooter() }
        }
    }
}

@Composable
private fun PayRow(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(value, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.End)
    }
}

@Composable
private fun SettingsScreen(
    preferences: UserPreferences,
    shifts: List<ShiftEntity>,
    attendance: List<AttendanceEntity>,
    workLocations: List<WorkLocationEntity>,
    payrollComponents: List<PayrollComponentEntity>,
    onSaveWorkLocation: suspend (WorkLocationEntity) -> Unit,
    onDeleteWorkLocation: (Long) -> Unit,
    onSavePayrollComponent: (PayrollComponentEntity) -> Unit,
    onDeletePayrollComponent: (Long) -> Unit,
    onSave: (UserPreferences) -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestExactAlarms: () -> Unit
) {
    var name by remember(preferences.displayName) { mutableStateOf(preferences.displayName) }
    var themeMode by remember(preferences.themeMode) { mutableStateOf(preferences.themeMode) }
    var themeColor by remember(preferences.themeColor) { mutableStateOf(preferences.themeColor) }

    var isMarried by remember(preferences.isMarried) { mutableStateOf(preferences.isMarried) }
    var maritalText by remember(preferences.maritalAllowanceRial) { mutableStateOf((preferences.maritalAllowanceRial / 10).toString()) }

    var hasChildren by remember(preferences.hasChildren) { mutableStateOf(preferences.hasChildren) }
    var childrenCount by remember(preferences.childrenCount) { mutableStateOf(if (preferences.childrenCount == 0) 1 else preferences.childrenCount) }
    var childText by remember(preferences.childAllowancePerChildRial) { mutableStateOf((preferences.childAllowancePerChildRial / 10).toString()) }

    var includeHousing by remember(preferences.includeHousingAllowance) { mutableStateOf(preferences.includeHousingAllowance) }
    var housingText by remember(preferences.housingAllowanceRial) { mutableStateOf((preferences.housingAllowanceRial / 10).toString()) }

    var includeFood by remember(preferences.includeFoodAllowance) { mutableStateOf(preferences.includeFoodAllowance) }
    var foodText by remember(preferences.foodAllowanceRial) { mutableStateOf((preferences.foodAllowanceRial / 10).toString()) }

    var seniorityText by remember(preferences.dailySeniorityRial) { mutableStateOf((preferences.dailySeniorityRial / 10).toString()) }

    var shiftAllowanceType by remember(preferences.shiftAllowanceType) { mutableStateOf(preferences.shiftAllowanceType) }
    var deductInsurance by remember(preferences.deductInsurance) { mutableStateOf(preferences.deductInsurance) }
    var deductTax by remember(preferences.deductTax) { mutableStateOf(preferences.deductTax) }

    var nightEligible by remember(preferences.nightPremiumEligible) { mutableStateOf(preferences.nightPremiumEligible) }
    var remindersEnabled by remember(preferences.remindersEnabled) { mutableStateOf(preferences.remindersEnabled) }
    var beforeShiftReminderEnabled by remember(preferences.shiftReminderBeforeEnabled) { mutableStateOf(preferences.shiftReminderBeforeEnabled) }
    var beforeShiftMinutes by remember(preferences.shiftReminderBeforeMinutes) { mutableStateOf(preferences.shiftReminderBeforeMinutes.toString()) }
    var startShiftReminderEnabled by remember(preferences.shiftReminderStartEnabled) { mutableStateOf(preferences.shiftReminderStartEnabled) }
    var endShiftReminderEnabled by remember(preferences.shiftReminderEndEnabled) { mutableStateOf(preferences.shiftReminderEndEnabled) }
    var endShiftMinutesAfter by remember(preferences.shiftReminderEndMinutesAfter) { mutableStateOf(preferences.shiftReminderEndMinutesAfter.toString()) }
    var missingClockInReminderEnabled by remember(preferences.missingClockInReminderEnabled) { mutableStateOf(preferences.missingClockInReminderEnabled) }
    var missingClockInGrace by remember(preferences.missingClockInGraceMinutes) { mutableStateOf(preferences.missingClockInGraceMinutes.toString()) }
    var soundType by remember(preferences.soundType) { mutableStateOf(preferences.soundType) }
    var reminderSoundEnabled by remember(preferences.soundEnabled) { mutableStateOf(preferences.soundEnabled) }
    var reminderVibrationEnabled by remember(preferences.vibrationEnabled) { mutableStateOf(preferences.vibrationEnabled) }
    var eveTime by remember(preferences.offEveReminder) { mutableStateOf(preferences.offEveReminder) }
    var offTime by remember(preferences.offDayReminder) { mutableStateOf(preferences.offDayReminder) }
    var divisorText by remember(preferences.hourlyDivisor) { mutableStateOf(preferences.hourlyDivisor.toString()) }
    var overtimeMultiplierValue by remember(preferences.overtimeMultiplier) { mutableStateOf(preferences.overtimeMultiplier.toFloat()) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val app = context.applicationContext as NoobatYarApp
    var workLocationTitle by remember { mutableStateOf("") }
    var workLocationRadius by remember { mutableStateOf("150") }
    var workLocationMessage by remember { mutableStateOf<String?>(null) }
    fun captureAndSaveWorkLocation() {
        val title = workLocationTitle.trim()
        val radius = workLocationRadius.toFloatOrNull()
        if (title.isBlank() || radius == null || radius !in 30f..2000f) {
            workLocationMessage = "نام محل و شعاع معتبر بین ۳۰ تا ۲۰۰۰ متر وارد کنید."
            return
        }
        scope.launch {
            try {
                val fix = app.locationProvider.getFreshLocation()
                if (fix == null) {
                    workLocationMessage = "موقعیت فعلی دریافت نشد؛ GPS و مجوز مکان را بررسی کنید."
                    return@launch
                }
                val accuracy = fix.accuracyMeters
                if (accuracy == null || accuracy > 50f) {
                    workLocationMessage = "دقت GPS برای ثبت محل کافی نیست${accuracy?.let { " (خطا حدود ${it.toInt()} متر)" }.orEmpty()}؛ در فضای باز دوباره تلاش کنید."
                    return@launch
                }
                onSaveWorkLocation(
                    WorkLocationEntity(
                        title = title,
                        latitude = fix.lat,
                        longitude = fix.lon,
                        allowedRadiusMeters = radius
                    )
                )
                workLocationTitle = ""
                workLocationMessage = "محل کار از GPS فعلی ذخیره شد؛ بررسی محدوده هنگام ثبت دستی تردد انجام می‌شود."
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                android.util.Log.e("SettingsScreen", "Unable to capture work location", error)
                workLocationMessage = "ذخیره محل کار انجام نشد؛ دوباره تلاش کنید."
            }
        }
    }
    val workLocationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        when (app.locationProvider.permissionStatus()) {
            ir.vaziri.noobatyar.location.PermissionStatus.GRANTED,
            ir.vaziri.noobatyar.location.PermissionStatus.APPROXIMATE -> captureAndSaveWorkLocation()
            ir.vaziri.noobatyar.location.PermissionStatus.LOCATION_OFF ->
                workLocationMessage = "موقعیت مکانی خاموش است؛ ابتدا GPS را روشن کنید."
            ir.vaziri.noobatyar.location.PermissionStatus.DENIED ->
                workLocationMessage = "مجوز مکان داده نشد؛ محل کار ذخیره نشد."
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var exactAllowed by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
            } else true
        )
    }
    var notificationAllowed by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                exactAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
                } else true
                notificationAllowed = Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 14.dp)) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 12.dp, bottom = 20.dp)) {
            item { Text("تنظیمات شیفتینو", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }

            item {
                Card {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("محل‌های کار و محدوده GPS", fontWeight = FontWeight.Bold)
                        Text(
                            "مختصات فقط با اقدام شما از GPS فعلی ذخیره می‌شود. در زمان ثبت دستی ورود/خروج، فاصله و دقت GPS بررسی می‌شود؛ محدوده به‌تنهایی مانع ثبت تردد نیست و پایش پس‌زمینه فعال نمی‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = workLocationTitle,
                            onValueChange = { workLocationTitle = it },
                            label = { Text("نام محل کار") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = workLocationRadius,
                            onValueChange = { workLocationRadius = it.filter(Char::isDigit) },
                            label = { Text("شعاع مجاز (متر، ۳۰ تا ۲۰۰۰)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                when (app.locationProvider.permissionStatus()) {
                                    ir.vaziri.noobatyar.location.PermissionStatus.GRANTED,
                                    ir.vaziri.noobatyar.location.PermissionStatus.APPROXIMATE -> captureAndSaveWorkLocation()
                                    ir.vaziri.noobatyar.location.PermissionStatus.DENIED ->
                                        workLocationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    ir.vaziri.noobatyar.location.PermissionStatus.LOCATION_OFF ->
                                        context.startActivity(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("ثبت محل با GPS فعلی") }
                        workLocationMessage?.let {
                            Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        if (workLocations.isEmpty()) {
                            Text("هنوز محلی ذخیره نشده است.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            workLocations.forEach { location ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(location.title, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "شعاع ${location.allowedRadiusMeters.toInt().toPersianDigits()} متر · ${"%.5f".format(location.latitude)}, ${"%.5f".format(location.longitude)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = { onDeleteWorkLocation(location.id) }) { Text("حذف") }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }

            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("پروفایل کاربر", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("نام و نام خانوادگی") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Button(onClick = { onSave(preferences.copy(displayName = name.trim())) }, modifier = Modifier.fillMaxWidth(), enabled = name.isNotBlank()) { Text("ذخیره نام") }
                    }
                }
            }

            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("پوسته برنامه (ظاهر)", fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = themeMode == "SYSTEM", onClick = { themeMode = "SYSTEM"; onSave(preferences.copy(themeMode = "SYSTEM")) })
                                Text("خودکار سیستم")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = themeMode == "LIGHT", onClick = { themeMode = "LIGHT"; onSave(preferences.copy(themeMode = "LIGHT")) })
                                Text("روشن ☀️")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = themeMode == "DARK", onClick = { themeMode = "DARK"; onSave(preferences.copy(themeMode = "DARK")) })
                                Text("تاریک 🌙")
                            }
                        }
                        Text("رنگ‌بندی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        val palettes = listOf(
                            "EMERALD" to "زمردی",
                            "OCEAN" to "اقیانوسی",
                            "VIOLET" to "بنفش",
                            "CORAL" to "مرجانی",
                            "SYSTEM" to "رنگ دستگاه"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            palettes.chunked(3).forEach { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    row.forEach { (key, label) ->
                                        val selectPalette = {
                                            themeColor = key
                                            onSave(preferences.copy(themeColor = key))
                                        }
                                        if (themeColor == key) {
                                            Button(onClick = selectPalette, modifier = Modifier.weight(1f)) { Text(label) }
                                        } else {
                                            OutlinedButton(onClick = selectPalette, modifier = Modifier.weight(1f)) { Text(label) }
                                        }
                                    }
                                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                        Text(
                            "هم‌رنگ با عکس‌زمینهٔ گوشی یا یکی از چهار پالت اختصاصی شیفتینو.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("مزایای قانونی کار (مصوب ۱۴۰۵ - قابل ویرایش)", fontWeight = FontWeight.Bold)

                        // Marital
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("متاهل / دارای همسر (حق عائله‌مندی)", modifier = Modifier.weight(1f))
                            Switch(checked = isMarried, onCheckedChange = { isMarried = it; onSave(preferences.copy(isMarried = it)) })
                        }
                        if (isMarried) {
                            OutlinedTextField(
                                value = maritalText,
                                onValueChange = { maritalText = it.filter(Char::isDigit) },
                                label = { Text("مبلغ حق همسر (تومان)") },
                                supportingText = { Text("مصوب ۱۴۰۵: ۵۰۰٬۰۰۰ تومان") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        HorizontalDivider()

                        // Children
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("دارای فرزند (حق اولاد)", modifier = Modifier.weight(1f))
                            Switch(checked = hasChildren, onCheckedChange = {
                                hasChildren = it
                                onSave(preferences.copy(hasChildren = it, childrenCount = if (it) childrenCount else 0))
                            })
                        }
                        if (hasChildren) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("تعداد فرزندان")
                                    Text("محدودیت تعداد فرزند لغو شده است", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(onClick = {
                                        if (childrenCount > 1) {
                                            childrenCount--
                                            onSave(preferences.copy(hasChildren = true, childrenCount = childrenCount))
                                        }
                                    }) { Text("-") }
                                    Text(childrenCount.toPersianDigits(), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp))
                                    OutlinedButton(onClick = {
                                        childrenCount++
                                        onSave(preferences.copy(hasChildren = true, childrenCount = childrenCount))
                                    }) { Text("+") }
                                }
                            }
                            OutlinedTextField(
                                value = childText,
                                onValueChange = { childText = it.filter(Char::isDigit) },
                                label = { Text("حق اولاد هر فرزند (تومان)") },
                                supportingText = { Text("مصوب ۱۴۰۵ (۳ برابر حداقل مزد روزانه): ۱٬۶۶۲٬۵۵۵ تومان") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        HorizontalDivider()

                        // Housing
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("حق مسکن کارگری", modifier = Modifier.weight(1f))
                            Switch(checked = includeHousing, onCheckedChange = { includeHousing = it; onSave(preferences.copy(includeHousingAllowance = it)) })
                        }
                        if (includeHousing) {
                            OutlinedTextField(
                                value = housingText,
                                onValueChange = { housingText = it.filter(Char::isDigit) },
                                label = { Text("مبلغ حق مسکن (تومان)") },
                                supportingText = { Text("مصوب هیئت وزیران ۱۴۰۵: ۳٬۰۰۰٬۰۰۰ تومان") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        HorizontalDivider()

                        // Food
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("بن کارگری / حق خواروبار", modifier = Modifier.weight(1f))
                            Switch(checked = includeFood, onCheckedChange = { includeFood = it; onSave(preferences.copy(includeFoodAllowance = it)) })
                        }
                        if (includeFood) {
                            OutlinedTextField(
                                value = foodText,
                                onValueChange = { foodText = it.filter(Char::isDigit) },
                                label = { Text("مبلغ بن خواروبار (تومان)") },
                                supportingText = { Text("مصوب شورای عالی کار ۱۴۰۵: ۲٬۲۰۰٬۰۰۰ تومان") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        HorizontalDivider()

                        // Seniority
                        OutlinedTextField(
                            value = seniorityText,
                            onValueChange = { seniorityText = it.filter(Char::isDigit) },
                            label = { Text("پایه سنوات روزانه (تومان)") },
                            supportingText = { Text("مصوب ۱۴۰۵: ۱۶٬۶۶۶٫۷ تومان (ماهانه ۳۰ روزه ۵۰۰٬۰۰۱ تومان)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(onClick = {
                            val marToman = maritalText.toEnglishDigits().toLongOrNull() ?: 500_000L
                            val childToman = childText.toEnglishDigits().toLongOrNull() ?: 1_662_555L
                            val houToman = housingText.toEnglishDigits().toLongOrNull() ?: 3_000_000L
                            val fooToman = foodText.toEnglishDigits().toLongOrNull() ?: 2_200_000L
                            val senToman = seniorityText.toEnglishDigits().toLongOrNull() ?: 16_667L

                            onSave(
                                preferences.copy(
                                    isMarried = isMarried,
                                    maritalAllowanceRial = marToman * 10L,
                                    hasChildren = hasChildren,
                                    childrenCount = if (hasChildren) childrenCount else 0,
                                    childAllowancePerChildRial = childToman * 10L,
                                    includeHousingAllowance = includeHousing,
                                    housingAllowanceRial = houToman * 10L,
                                    includeFoodAllowance = includeFood,
                                    foodAllowanceRial = fooToman * 10L,
                                    dailySeniorityRial = senToman * 10L
                                )
                            )
                            Toast.makeText(context, "تنظیمات مزایای کار با موفقیت ذخیره شد", Toast.LENGTH_SHORT).show()
                        }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره مقادیر مزایای قانون کار") }
                    }
                }
            }

            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("مدیریت آیتم‌های سفارشی حقوق (مزایا و کسورات)", fontWeight = FontWeight.Bold)
                        Text("افزودن پاداش، بیمه تکمیلی، مساعده و سایر موارد افزاینده یا کاهنده حقوق", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        var showAddDialog by remember { mutableStateOf(false) }
                        var titleInput by remember { mutableStateOf("") }
                        var typeInput by remember { mutableStateOf("ADDITIVE") }
                        var amountInput by remember { mutableStateOf("") }

                        if (payrollComponents.isNotEmpty()) {
                            payrollComponents.forEach { comp ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(comp.title, fontWeight = FontWeight.SemiBold)
                                        Text(if (comp.type == "ADDITIVE") "افزاینده (+)" else "کاهنده (-)", fontSize = 11.sp, color = if (comp.type == "ADDITIVE") Color(0xFF2E7D32) else Color(0xFFC62828))
                                    }
                                    Text(formatTomanFromRial(comp.amountRial), fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { onDeletePayrollComponent(comp.id) }) {
                                        Icon(Icons.Default.Code, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                HorizontalDivider()
                            }
                        } else {
                            Text("هنوز هیچ آیتم سفارشی اضافه نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Button(onClick = { showAddDialog = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("+ افزودن آیتم جدید (پاداش / بیمه تکمیلی / مساعده)")
                        }

                        if (showAddDialog) {
                            AlertDialog(
                                onDismissRequest = { showAddDialog = false },
                                title = { Text("افزودن آیتم حقوق جدید") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = titleInput,
                                            onValueChange = { titleInput = it },
                                            label = { Text("عنوان آیتم (مثال: پاداش / بیمه تکمیلی)") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            RadioButton(selected = typeInput == "ADDITIVE", onClick = { typeInput = "ADDITIVE" })
                                            Text("افزاینده (+)", modifier = Modifier.padding(end = 12.dp))
                                            RadioButton(selected = typeInput == "DEDUCTIVE", onClick = { typeInput = "DEDUCTIVE" })
                                            Text("کاهنده (-)")
                                        }
                                        OutlinedTextField(
                                            value = amountInput,
                                            onValueChange = { amountInput = it.filter(Char::isDigit) },
                                            label = { Text("مبلغ ماهانه (تومان)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = {
                                        val toman = amountInput.toLongOrNull() ?: 0L
                                        if (titleInput.isNotBlank() && toman > 0) {
                                            onSavePayrollComponent(
                                                PayrollComponentEntity(
                                                    title = titleInput.trim(),
                                                    type = typeInput,
                                                    amountRial = toman * 10L
                                                )
                                            )
                                            titleInput = ""
                                            amountInput = ""
                                            showAddDialog = false
                                        }
                                    }) { Text("ذخیره آیتم") }
                                },
                                dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("انصراف") } }
                            )
                        }
                    }
                }
            }

            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("نوبت‌کاری، شب‌کاری و کسورات قانونی", fontWeight = FontWeight.Bold)

                        Text("فوق‌العاده نوبت‌کاری (ماده ۵۶ قانون کار):", style = MaterialTheme.typography.bodyMedium)
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = shiftAllowanceType == "NONE", onClick = { shiftAllowanceType = "NONE"; onSave(preferences.copy(shiftAllowanceType = "NONE")) })
                                Text("بدون نوبت‌کاری (۰٪)")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = shiftAllowanceType == "MORNING_EVENING_10", onClick = { shiftAllowanceType = "MORNING_EVENING_10"; onSave(preferences.copy(shiftAllowanceType = "MORNING_EVENING_10")) })
                                Text("صبح و عصر (۱۰٪ مزد پایه)")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = shiftAllowanceType == "THREE_SHIFT_15", onClick = { shiftAllowanceType = "THREE_SHIFT_15"; onSave(preferences.copy(shiftAllowanceType = "THREE_SHIFT_15")) })
                                Text("۳ شیفت صبح، عصر، شب (۱۵٪ مزد پایه)")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = shiftAllowanceType == "TWO_SHIFT_NIGHT_22_5", onClick = { shiftAllowanceType = "TWO_SHIFT_NIGHT_22_5"; onSave(preferences.copy(shiftAllowanceType = "TWO_SHIFT_NIGHT_22_5")) })
                                Text("صبح و شب یا عصر و شب (۲۲٫۵٪ مزد پایه)")
                            }
                        }

                        HorizontalDivider()

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("مشمول فوق‌العاده شب‌کاری (۳۵٪)")
                                Text("غیرنوبتی (ماده ۵۸ قانون کار)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = nightEligible, onCheckedChange = { nightEligible = it; onSave(preferences.copy(nightPremiumEligible = it)) })
                        }

                        HorizontalDivider()

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("کسر بیمه تأمین اجتماعی سهم کارگر (۷٪)", modifier = Modifier.weight(1f))
                            Switch(checked = deductInsurance, onCheckedChange = { deductInsurance = it; onSave(preferences.copy(deductInsurance = it)) })
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("کسر مالیات حقوق پلکانی سال ۱۴۰۵")
                                Text("معافیت تا ۴۰ میلیون تومان در ماه", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = deductTax, onCheckedChange = { deductTax = it; onSave(preferences.copy(deductTax = it)) })
                        }

                        HorizontalDivider()

                        Text("ضریب اضافه‌کاری: ${"%.2f".format(overtimeMultiplierValue).toPersianDigits()}", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = overtimeMultiplierValue,
                            onValueChange = { overtimeMultiplierValue = it },
                            valueRange = 1.0f..2.0f,
                            steps = 19
                        )
                        OutlinedButton(onClick = {
                            onSave(preferences.copy(overtimeMultiplier = (kotlin.math.round(overtimeMultiplierValue * 100) / 100.0)))
                        }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره ضریب اضافه‌کاری") }
                    }
                }
            }

            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("یادآورها و تنظیمات آلارم", fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("فعال بودن یادآورهای شیفت", modifier = Modifier.weight(1f))
                            Switch(checked = remindersEnabled, onCheckedChange = { remindersEnabled = it; onSave(preferences.copy(remindersEnabled = it)) })
                        }
                        Text("نوع صدای یادآوری:", style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("پخش صدا", modifier = Modifier.weight(1f))
                            Switch(
                                checked = reminderSoundEnabled,
                                onCheckedChange = {
                                    reminderSoundEnabled = it
                                    onSave(preferences.copy(soundEnabled = it))
                                }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("لرزش هنگام یادآوری", modifier = Modifier.weight(1f))
                            Switch(
                                checked = reminderVibrationEnabled,
                                onCheckedChange = {
                                    reminderVibrationEnabled = it
                                    onSave(preferences.copy(vibrationEnabled = it))
                                }
                            )
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = soundType == "DEFAULT", onClick = { soundType = "DEFAULT"; onSave(preferences.copy(soundType = "DEFAULT")) })
                                Text("زنگ گوشی (Ringtone)")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = soundType == "ALARM", onClick = { soundType = "ALARM"; onSave(preferences.copy(soundType = "ALARM")) })
                                Text("صدای آلارم (Alarm)")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = soundType == "NOTIFICATION", onClick = { soundType = "NOTIFICATION"; onSave(preferences.copy(soundType = "NOTIFICATION")) })
                                Text("صدای اعلان (Notification)")
                            }
                        }
                        HorizontalDivider()
                        Text("هشدارهای روز کاری", fontWeight = FontWeight.SemiBold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("یادآوری پیش از شروع شیفت", modifier = Modifier.weight(1f))
                            Switch(checked = beforeShiftReminderEnabled, onCheckedChange = { beforeShiftReminderEnabled = it })
                        }
                        if (beforeShiftReminderEnabled) {
                            OutlinedTextField(
                                value = beforeShiftMinutes,
                                onValueChange = { beforeShiftMinutes = it.filter(Char::isDigit) },
                                label = { Text("چند دقیقه قبل (۵ تا ۱۸۰)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("اعلان شروع شیفت و پیام انرژی‌بخش شخصی")
                                Text("در زمان شروع شیفت؛ با نام ثبت‌شده در پروفایل", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = startShiftReminderEnabled, onCheckedChange = { startShiftReminderEnabled = it })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("یادآوری پایان شیفت", modifier = Modifier.weight(1f))
                            Switch(checked = endShiftReminderEnabled, onCheckedChange = { endShiftReminderEnabled = it })
                        }
                        if (endShiftReminderEnabled) {
                            OutlinedTextField(
                                value = endShiftMinutesAfter,
                                onValueChange = { endShiftMinutesAfter = it.filter(Char::isDigit) },
                                label = { Text("چند دقیقه پس از پایان (۰ تا ۱۸۰)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("یادآوری ثبت‌نشدن ورود")
                                Text(
                                    "فقط ثبت محلی ورود را بررسی می‌کند؛ از روی GPS تشخیص نمی‌دهد که سر کار هستی یا نه.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = missingClockInReminderEnabled, onCheckedChange = { missingClockInReminderEnabled = it })
                        }
                        if (missingClockInReminderEnabled) {
                            OutlinedTextField(
                                value = missingClockInGrace,
                                onValueChange = { missingClockInGrace = it.filter(Char::isDigit) },
                                label = { Text("مهلت پس از شروع شیفت (۵ تا ۱۸۰ دقیقه)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (!reminderSoundEnabled) {
                                    Toast.makeText(context, "صدای یادآوری غیرفعال است.", Toast.LENGTH_SHORT).show()
                                } else try {
                                    val soundUri = when (soundType) {
                                        "ALARM" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                                        "NOTIFICATION" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                                        else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                                    }
                                    val ringtone = RingtoneManager.getRingtone(context, soundUri)
                                    if (ringtone == null) {
                                        Toast.makeText(context, "صدای انتخاب‌شده در دستگاه در دسترس نیست.", Toast.LENGTH_SHORT).show()
                                    } else {
                                        ringtone.play()
                                        Toast.makeText(context, "پخش صدای یادآوری...", Toast.LENGTH_SHORT).show()
                                    }
                                } catch (error: Exception) {
                                    android.util.Log.e("SettingsScreen", "Unable to preview reminder sound", error)
                                    Toast.makeText(context, "پخش صدای یادآوری ممکن نشد.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تست صدای یادآور")
                        }
                        OutlinedTextField(value = eveTime, onValueChange = { eveTime = it.toEnglishDigits() }, label = { Text("ساعت یادآوری شب قبل (HH:mm)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = offTime, onValueChange = { offTime = it.toEnglishDigits() }, label = { Text("ساعت یادآوری روز استراحت (HH:mm)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedButton(onClick = {
                            val normEve = normalizeTime(eveTime)
                            val normOff = normalizeTime(offTime)
                            val beforeMinutes = beforeShiftMinutes.toIntOrNull()
                            val endMinutes = endShiftMinutesAfter.toIntOrNull()
                            val clockInGraceMinutes = missingClockInGrace.toIntOrNull()
                            val valid = runCatching { LocalTime.parse(normEve); LocalTime.parse(normOff) }.isSuccess &&
                                (!beforeShiftReminderEnabled || beforeMinutes in 5..180) &&
                                (!endShiftReminderEnabled || endMinutes in 0..180) &&
                                (!missingClockInReminderEnabled || clockInGraceMinutes in 5..180)
                            if (valid) onSave(
                                preferences.copy(
                                    offEveReminder = normEve,
                                    offDayReminder = normOff,
                                    remindersEnabled = remindersEnabled,
                                    soundEnabled = reminderSoundEnabled,
                                    vibrationEnabled = reminderVibrationEnabled,
                                    shiftReminderBeforeEnabled = beforeShiftReminderEnabled,
                                    shiftReminderBeforeMinutes = beforeMinutes ?: preferences.shiftReminderBeforeMinutes,
                                    shiftReminderStartEnabled = startShiftReminderEnabled,
                                    shiftReminderEndEnabled = endShiftReminderEnabled,
                                    shiftReminderEndMinutesAfter = endMinutes ?: preferences.shiftReminderEndMinutesAfter,
                                    missingClockInReminderEnabled = missingClockInReminderEnabled,
                                    missingClockInGraceMinutes = clockInGraceMinutes ?: preferences.missingClockInGraceMinutes
                                )
                            ) else Toast.makeText(context, "زمان و فاصله هشدارها را بررسی کنید.", Toast.LENGTH_SHORT).show()
                        }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره زمان یادآورها") }
                        OutlinedButton(onClick = onRequestNotifications, modifier = Modifier.fillMaxWidth()) { Text(if (notificationAllowed) "اجازه اعلان فعال است ✓" else "فعال‌کردن اجازه اعلان") }
                        OutlinedButton(onClick = onRequestExactAlarms, modifier = Modifier.fillMaxWidth()) { Text(if (exactAllowed) "اجازه آلارم دقیق فعال است ✓" else "تنظیم اجازه آلارم دقیق") }
                    }
                }
            }

            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("پشتیبان‌گیری و بازیابی داده‌ها 💾", fontWeight = FontWeight.Bold)
                        Text("ایجاد فایل پشتیبان امن از تمام شیفت‌ها، کارکردها و تنظیمات و امکان اشتراک‌گذاری.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(
                            onClick = {
                                val backupText = ir.vaziri.noobatyar.domain.BackupManager.createBackupText(preferences, shifts, attendance)
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, backupText)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری فایل پشتیبان شیفتینو"))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("تهیه فایل پشتیبان (Export Backup)")
                        }
                    }
                }
            }

            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("درباره شیفتینو", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(5.dp))
                        Text("نسخه ۱.۰.۰ • شیفتینو • همگام‌سازی خودکار با تاریخ و ساعت دستگاه • مطابق بخشنامه مزد ۱۴۰۵ و ابلاغیه هیئت وزیران", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item { DeveloperFooter() }
        }
    }
}

private fun persianMonth(month: Int): String = when (month) {
    1 -> "فروردین"; 2 -> "اردیبهشت"; 3 -> "خرداد"; 4 -> "تیر"; 5 -> "مرداد"; 6 -> "شهریور"
    7 -> "مهر"; 8 -> "آبان"; 9 -> "آذر"; 10 -> "دی"; 11 -> "بهمن"; else -> "اسفند"
}

private fun exportAndShareXlsxReport(
    scope: kotlinx.coroutines.CoroutineScope,
    context: Context,
    preferences: UserPreferences,
    shifts: List<ShiftEntity>,
    attendance: List<AttendanceEntity>,
    year: Int,
    month: Int
) {
    val app = context.applicationContext as? ir.vaziri.noobatyar.NoobatYarApp
    if (app == null) {
        Toast.makeText(context, "برنامه برای تولید گزارش آماده نیست.", Toast.LENGTH_LONG).show()
        return
    }

    scope.launch(Dispatchers.IO) {
        try {
            val events = app.database.attendanceEventDao().getAllOnce()
            val xlsxBytes = AccountingReportExporter.generateXlsxReportBytes(
                preferences = preferences,
                shifts = shifts,
                attendance = attendance,
                year = year,
                month = month,
                attendanceEvents = events
            )

            val fileName = "NoobatYar_Report_${year}_${"%02d".format(month)}.xlsx"
            val exportDirectory = java.io.File(context.cacheDir, "exports")
            if (!exportDirectory.exists() && !exportDirectory.mkdirs()) {
                error("Unable to create report export directory")
            }
            val file = java.io.File(exportDirectory, fileName)
            file.writeBytes(xlsxBytes)

            withContext(Dispatchers.Main) {
                val contentUri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.provider", file)

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_SUBJECT, "گزارش کارکرد و GPS شیفتینو")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                context.startActivity(Intent.createChooser(shareIntent, "دانلود و اشتراک‌گذاری فایل اکسل (.xlsx)"))
            }
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            android.util.Log.e("ReportExport", "Unable to generate or share XLSX report", error)
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "خطا در تولید فایل اکسل: ${error.localizedMessage ?: "خطای نامشخص"}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
