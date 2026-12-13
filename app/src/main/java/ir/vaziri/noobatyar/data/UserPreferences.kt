package ir.vaziri.noobatyar.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.noobatDataStore by preferencesDataStore(name = "noobatyar_user")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

private object PrefKeys {
    val name = stringPreferencesKey("display_name")
    val monthlyBaseWageRial = longPreferencesKey("monthly_base_wage_rial")
    val hourlyDivisor = intPreferencesKey("hourly_divisor")
    val overtimeMultiplier = doublePreferencesKey("overtime_multiplier")
    val nightPremiumEligible = booleanPreferencesKey("night_premium_eligible")
    val remindersEnabled = booleanPreferencesKey("reminders_enabled")
    val offEveReminder = stringPreferencesKey("off_eve_reminder")
    val offDayReminder = stringPreferencesKey("off_day_reminder")
    val themeMode = stringPreferencesKey("theme_mode")
    val themeColor = stringPreferencesKey("theme_color")
    val shiftReminderBeforeEnabled = booleanPreferencesKey("shift_reminder_before_enabled")
    val shiftReminderBeforeMinutes = intPreferencesKey("shift_reminder_before_minutes")
    val shiftReminderStartEnabled = booleanPreferencesKey("shift_reminder_start_enabled")
    val shiftReminderEndEnabled = booleanPreferencesKey("shift_reminder_end_enabled")
    val shiftReminderEndMinutesAfter = intPreferencesKey("shift_reminder_end_minutes_after")
    val missingClockInReminderEnabled = booleanPreferencesKey("missing_clock_in_reminder_enabled")
    val missingClockInGraceMinutes = intPreferencesKey("missing_clock_in_grace_minutes")
    val isMarried = booleanPreferencesKey("is_married")
    val maritalAllowanceRial = longPreferencesKey("marital_allowance_rial")
    val hasChildren = booleanPreferencesKey("has_children")
    val childrenCount = intPreferencesKey("children_count")
    val childAllowancePerChildRial = longPreferencesKey("child_allowance_per_child_rial")
    val includeHousingAllowance = booleanPreferencesKey("include_housing_allowance")
    val housingAllowanceRial = longPreferencesKey("housing_allowance_rial")
    val includeFoodAllowance = booleanPreferencesKey("include_food_allowance")
    val foodAllowanceRial = longPreferencesKey("food_allowance_rial")
    val dailySeniorityRial = longPreferencesKey("daily_seniority_rial")
    val soundEnabled = booleanPreferencesKey("sound_enabled")
    val soundType = stringPreferencesKey("sound_type")
    val vibrationEnabled = booleanPreferencesKey("vibration_enabled")
    val deductInsurance = booleanPreferencesKey("deduct_insurance")
    val insuranceRate = doublePreferencesKey("insurance_rate")
    val deductTax = booleanPreferencesKey("deduct_tax")
    val taxExemptionThresholdRial = longPreferencesKey("tax_exemption_threshold_rial")
    val shiftAllowanceType = stringPreferencesKey("shift_allowance_type")
    val onlineSheetUrl = stringPreferencesKey("online_sheet_url")

    // Hidden License Keys
    val firstLaunchEpochMillis = longPreferencesKey("first_launch_epoch_millis")
    val licenseExpiryEpochMillis = longPreferencesKey("license_expiry_epoch_millis")
    val licenseLevel = intPreferencesKey("license_level")
}

data class UserPreferences(
    val displayName: String = "",
    val monthlyBaseWageRial: Long = 166_255_500L,
    val hourlyDivisor: Int = 220,
    val overtimeMultiplier: Double = 1.40,
    val nightPremiumEligible: Boolean = false,
    val remindersEnabled: Boolean = true,
    val offEveReminder: String = "21:00",
    val offDayReminder: String = "09:00",
    val themeMode: String = "SYSTEM",
    val themeColor: String = "EMERALD",
    val shiftReminderBeforeEnabled: Boolean = true,
    val shiftReminderBeforeMinutes: Int = 30,
    val shiftReminderStartEnabled: Boolean = true,
    val shiftReminderEndEnabled: Boolean = true,
    val shiftReminderEndMinutesAfter: Int = 0,
    val missingClockInReminderEnabled: Boolean = true,
    val missingClockInGraceMinutes: Int = 15,
    val isMarried: Boolean = false,
    val maritalAllowanceRial: Long = 5_000_000L,
    val hasChildren: Boolean = false,
    val childrenCount: Int = 0,
    val childAllowancePerChildRial: Long = 16_625_550L,
    val includeHousingAllowance: Boolean = true,
    val housingAllowanceRial: Long = 30_000_000L,
    val includeFoodAllowance: Boolean = true,
    val foodAllowanceRial: Long = 22_000_000L,
    val dailySeniorityRial: Long = 166_667L,
    val soundEnabled: Boolean = true,
    val soundType: String = "DEFAULT",
    val vibrationEnabled: Boolean = true,
    val deductInsurance: Boolean = true,
    val insuranceRate: Double = 0.07,
    val deductTax: Boolean = true,
    val taxExemptionThresholdRial: Long = 400_000_000L,
    val shiftAllowanceType: String = "NONE",
    val onlineSheetUrl: String = "",
    val firstLaunchEpochMillis: Long = 0L,
    val licenseExpiryEpochMillis: Long = 0L,
    val licenseLevel: Int = 0
)

private object DeviceLicense {
    fun getOrInitFirstLaunch(context: Context): Long {
        val sp = context.getSharedPreferences("shiftino_device_sec", Context.MODE_PRIVATE)
        var ts = sp.getLong("device_first_launch", 0L)
        if (ts == 0L) {
            ts = System.currentTimeMillis()
            sp.edit().putLong("device_first_launch", ts).apply()
        }
        return ts
    }
}

class PreferencesRepository(private val context: Context) {
    val preferences: Flow<UserPreferences> = context.noobatDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { p ->
            val rawHousing = p[PrefKeys.housingAllowanceRial]
            val rawFood = p[PrefKeys.foodAllowanceRial]

            val finalHousing = if (rawHousing == null || rawHousing == 90_000_000L) 30_000_000L else rawHousing
            val finalFood = if (rawFood == null || rawFood == 140_000_000L) 22_000_000L else rawFood

            val firstLaunch = p[PrefKeys.firstLaunchEpochMillis] ?: DeviceLicense.getOrInitFirstLaunch(context)
            val initialExpiry = p[PrefKeys.licenseExpiryEpochMillis] ?: (firstLaunch + 30L * 24 * 60 * 60 * 1000L)

            UserPreferences(
                displayName = p[PrefKeys.name] ?: "",
                monthlyBaseWageRial = p[PrefKeys.monthlyBaseWageRial] ?: 166_255_500L,
                hourlyDivisor = p[PrefKeys.hourlyDivisor] ?: 220,
                overtimeMultiplier = p[PrefKeys.overtimeMultiplier] ?: 1.40,
                nightPremiumEligible = p[PrefKeys.nightPremiumEligible] ?: false,
                remindersEnabled = p[PrefKeys.remindersEnabled] ?: true,
                offEveReminder = p[PrefKeys.offEveReminder] ?: "21:00",
                offDayReminder = p[PrefKeys.offDayReminder] ?: "09:00",
                themeMode = p[PrefKeys.themeMode] ?: "SYSTEM",
                themeColor = p[PrefKeys.themeColor] ?: "EMERALD",
                shiftReminderBeforeEnabled = p[PrefKeys.shiftReminderBeforeEnabled] ?: true,
                shiftReminderBeforeMinutes = (p[PrefKeys.shiftReminderBeforeMinutes] ?: 30).coerceIn(5, 180),
                shiftReminderStartEnabled = p[PrefKeys.shiftReminderStartEnabled] ?: true,
                shiftReminderEndEnabled = p[PrefKeys.shiftReminderEndEnabled] ?: true,
                shiftReminderEndMinutesAfter = (p[PrefKeys.shiftReminderEndMinutesAfter] ?: 0).coerceIn(0, 180),
                missingClockInReminderEnabled = p[PrefKeys.missingClockInReminderEnabled] ?: true,
                missingClockInGraceMinutes = (p[PrefKeys.missingClockInGraceMinutes] ?: 15).coerceIn(5, 180),
                isMarried = p[PrefKeys.isMarried] ?: false,
                maritalAllowanceRial = p[PrefKeys.maritalAllowanceRial] ?: 5_000_000L,
                hasChildren = p[PrefKeys.hasChildren] ?: false,
                childrenCount = p[PrefKeys.childrenCount] ?: 0,
                childAllowancePerChildRial = p[PrefKeys.childAllowancePerChildRial] ?: 16_625_550L,
                includeHousingAllowance = p[PrefKeys.includeHousingAllowance] ?: true,
                housingAllowanceRial = finalHousing,
                includeFoodAllowance = p[PrefKeys.includeFoodAllowance] ?: true,
                foodAllowanceRial = finalFood,
                dailySeniorityRial = p[PrefKeys.dailySeniorityRial] ?: 166_667L,
                soundEnabled = p[PrefKeys.soundEnabled] ?: true,
                soundType = p[PrefKeys.soundType] ?: "DEFAULT",
                vibrationEnabled = p[PrefKeys.vibrationEnabled] ?: true,
                deductInsurance = p[PrefKeys.deductInsurance] ?: true,
                insuranceRate = p[PrefKeys.insuranceRate] ?: 0.07,
                deductTax = p[PrefKeys.deductTax] ?: true,
                taxExemptionThresholdRial = p[PrefKeys.taxExemptionThresholdRial] ?: 400_000_000L,
                shiftAllowanceType = p[PrefKeys.shiftAllowanceType] ?: "NONE",
                onlineSheetUrl = p[PrefKeys.onlineSheetUrl] ?: "",
                firstLaunchEpochMillis = firstLaunch,
                licenseExpiryEpochMillis = initialExpiry,
                licenseLevel = p[PrefKeys.licenseLevel] ?: 0
            )
        }

    suspend fun save(value: UserPreferences) {
        context.noobatDataStore.edit { p ->
            val now = System.currentTimeMillis()
            val firstLaunch = if (value.firstLaunchEpochMillis > 0L) value.firstLaunchEpochMillis else (p[PrefKeys.firstLaunchEpochMillis] ?: now)
            val expiry = if (value.licenseExpiryEpochMillis > 0L) value.licenseExpiryEpochMillis else (p[PrefKeys.licenseExpiryEpochMillis] ?: (firstLaunch + 30L * 24 * 60 * 60 * 1000L))

            p[PrefKeys.name] = value.displayName.trim()
            p[PrefKeys.monthlyBaseWageRial] = value.monthlyBaseWageRial
            p[PrefKeys.hourlyDivisor] = value.hourlyDivisor
            p[PrefKeys.overtimeMultiplier] = value.overtimeMultiplier
            p[PrefKeys.nightPremiumEligible] = value.nightPremiumEligible
            p[PrefKeys.remindersEnabled] = value.remindersEnabled
            p[PrefKeys.offEveReminder] = value.offEveReminder
            p[PrefKeys.offDayReminder] = value.offDayReminder
            p[PrefKeys.themeMode] = value.themeMode
            p[PrefKeys.themeColor] = value.themeColor
            p[PrefKeys.shiftReminderBeforeEnabled] = value.shiftReminderBeforeEnabled
            p[PrefKeys.shiftReminderBeforeMinutes] = value.shiftReminderBeforeMinutes.coerceIn(5, 180)
            p[PrefKeys.shiftReminderStartEnabled] = value.shiftReminderStartEnabled
            p[PrefKeys.shiftReminderEndEnabled] = value.shiftReminderEndEnabled
            p[PrefKeys.shiftReminderEndMinutesAfter] = value.shiftReminderEndMinutesAfter.coerceIn(0, 180)
            p[PrefKeys.missingClockInReminderEnabled] = value.missingClockInReminderEnabled
            p[PrefKeys.missingClockInGraceMinutes] = value.missingClockInGraceMinutes.coerceIn(5, 180)
            p[PrefKeys.isMarried] = value.isMarried
            p[PrefKeys.maritalAllowanceRial] = value.maritalAllowanceRial
            p[PrefKeys.hasChildren] = value.hasChildren
            p[PrefKeys.childrenCount] = value.childrenCount
            p[PrefKeys.childAllowancePerChildRial] = value.childAllowancePerChildRial
            p[PrefKeys.includeHousingAllowance] = value.includeHousingAllowance
            p[PrefKeys.housingAllowanceRial] = value.housingAllowanceRial
            p[PrefKeys.includeFoodAllowance] = value.includeFoodAllowance
            p[PrefKeys.foodAllowanceRial] = value.foodAllowanceRial
            p[PrefKeys.dailySeniorityRial] = value.dailySeniorityRial
            p[PrefKeys.soundEnabled] = value.soundEnabled
            p[PrefKeys.soundType] = value.soundType
            p[PrefKeys.vibrationEnabled] = value.vibrationEnabled
            p[PrefKeys.deductInsurance] = value.deductInsurance
            p[PrefKeys.insuranceRate] = value.insuranceRate
            p[PrefKeys.deductTax] = value.deductTax
            p[PrefKeys.taxExemptionThresholdRial] = value.taxExemptionThresholdRial
            p[PrefKeys.shiftAllowanceType] = value.shiftAllowanceType
            p[PrefKeys.onlineSheetUrl] = value.onlineSheetUrl
            p[PrefKeys.firstLaunchEpochMillis] = firstLaunch
            p[PrefKeys.licenseExpiryEpochMillis] = expiry
            p[PrefKeys.licenseLevel] = value.licenseLevel
        }
    }
}
