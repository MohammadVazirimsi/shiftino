package ir.vaziri.noobatyar.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import ir.vaziri.noobatyar.domain.LocationFixPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

enum class PermissionStatus { GRANTED, APPROXIMATE, DENIED, LOCATION_OFF }
data class AddressInfo(
    val address: String,
    val city: String,
    val province: String,
    val country: String,
    val postalCode: String = ""
)

data class FixedLocation(
    val lat: Double,
    val lon: Double,
    val accuracyMeters: Float?,
    val fixTimeMillis: Long
)

/** One-shot location only (no background tracking, no background permission). */
class LocationProvider(private val context: Context) {

    fun permissionStatus(): PermissionStatus {
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) return PermissionStatus.DENIED
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val isEnabled = androidx.core.location.LocationManagerCompat.isLocationEnabled(lm)
        if (!isEnabled) return PermissionStatus.LOCATION_OFF
        return if (fineGranted) PermissionStatus.GRANTED else PermissionStatus.APPROXIMATE
    }

    /** A FRESH fix via getCurrentLocation. A cached lastLocation is deliberately never used. Null on timeout/failure. */
    @SuppressLint("MissingPermission")
    suspend fun getFreshLocation(timeoutMs: Long = 15_000L): FixedLocation? {
        val permission = permissionStatus()
        if (permission != PermissionStatus.GRANTED && permission != PermissionStatus.APPROXIMATE) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()
        val priority = if (permission == PermissionStatus.GRANTED) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }
        return try {
            withTimeoutOrNull(timeoutMs) {
                suspendCancellableCoroutine { cont ->
                    cont.invokeOnCancellation { cts.cancel() }
                    client.getCurrentLocation(priority, cts.token)
                        .addOnSuccessListener { loc ->
                        val fix = loc?.let {
                                FixedLocation(it.latitude, it.longitude, if (it.hasAccuracy()) it.accuracy else null, it.time)
                        }?.takeIf {
                            LocationFixPolicy.isUsable(
                                latitude = it.lat,
                                longitude = it.lon,
                                accuracyMeters = it.accuracyMeters,
                                fixTimeMillis = it.fixTimeMillis,
                                nowMillis = System.currentTimeMillis()
                            )
                        }
                        cont.resume(fix)
                        }
                        .addOnFailureListener { cont.resume(null) }
                }
            }
        } finally { cts.cancel() }
    }

    /** Reverse geocoding; extracts state, city, neighborhood/subLocality, thoroughfare (street), subThoroughfare (building number), featureName, and postal code. */
    @Suppress("DEPRECATION")
    suspend fun reverseGeocode(lat: Double, lon: Double): AddressInfo? = withContext(Dispatchers.IO) {
        try {
            if (!Geocoder.isPresent()) return@withContext null
            val a = Geocoder(context, Locale("fa", "IR")).getFromLocation(lat, lon, 1)?.firstOrNull() ?: return@withContext null
            
            val city = (a.locality ?: a.subAdminArea ?: a.adminArea).orEmpty()
            val postal = a.postalCode.orEmpty()

            val parts = mutableListOf<String>()
            if (!a.adminArea.isNullOrBlank()) parts.add("استان ${a.adminArea}")
            if (city.isNotBlank()) parts.add("شهر $city")
            if (!a.subLocality.isNullOrBlank()) parts.add("محله $a.subLocality")
            if (!a.thoroughfare.isNullOrBlank()) parts.add("خیابان ${a.thoroughfare}")
            if (!a.subThoroughfare.isNullOrBlank()) parts.add("پلاک ${a.subThoroughfare}")
            if (!a.featureName.isNullOrBlank() && a.featureName != a.subThoroughfare && a.featureName != a.thoroughfare) {
                parts.add(a.featureName)
            }
            if (postal.isNotBlank()) parts.add("کد پستی $postal")

            val detailedAddress = if (parts.isNotEmpty()) parts.joinToString("، ") else a.getAddressLine(0).orEmpty()

            AddressInfo(
                address = detailedAddress,
                city = city,
                province = a.adminArea.orEmpty(),
                country = a.countryName.orEmpty(),
                postalCode = postal
            )
        } catch (_: Exception) { null }
    }
}
