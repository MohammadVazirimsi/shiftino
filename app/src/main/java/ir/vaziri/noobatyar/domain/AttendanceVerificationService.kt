package ir.vaziri.noobatyar.domain

import ir.vaziri.noobatyar.data.WorkLocationEntity
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object AttendanceVerificationService {

    enum class GeofenceStatus { WITHIN, OUTSIDE, UNCERTAIN }

    data class VerificationResult(
        val isVerified: Boolean,
        val method: String,
        val distanceMeters: Float? = null,
        val message: String
    )

    data class GeofenceAssessment(
        val status: GeofenceStatus,
        val distanceMeters: Float,
        val message: String
    )

    fun calculateDistanceMeters(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Float {
        val earthRadius = 6371000.0 // meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (earthRadius * c).toFloat()
    }

    fun verifyGpsLocation(
        userLat: Double,
        userLon: Double,
        targetLocation: WorkLocationEntity
    ): VerificationResult {
        val dist = calculateDistanceMeters(userLat, userLon, targetLocation.latitude, targetLocation.longitude)
        val isWithin = dist <= targetLocation.allowedRadiusMeters
        return if (isWithin) {
            VerificationResult(
                isVerified = true,
                method = "GPS",
                distanceMeters = dist,
                message = "موقعیت مکانی تایید شد (فاصله: %.1f متر)".format(dist)
            )
        } else {
            VerificationResult(
                isVerified = false,
                method = "GPS",
                distanceMeters = dist,
                message = "خارج از محدوده مجاز (فاصله: %.1f متر، حداکثر مجاز: %.0f متر)".format(dist, targetLocation.allowedRadiusMeters)
            )
        }
    }

    fun assessGpsLocation(
        userLat: Double,
        userLon: Double,
        accuracyMeters: Float?,
        targetLocation: WorkLocationEntity
    ): GeofenceAssessment? {
        if (!userLat.isFinite() || userLat !in -90.0..90.0 ||
            !userLon.isFinite() || userLon !in -180.0..180.0 ||
            !targetLocation.latitude.isFinite() || targetLocation.latitude !in -90.0..90.0 ||
            !targetLocation.longitude.isFinite() || targetLocation.longitude !in -180.0..180.0 ||
            !targetLocation.allowedRadiusMeters.isFinite() || targetLocation.allowedRadiusMeters <= 0f ||
            accuracyMeters == null || !accuracyMeters.isFinite() || accuracyMeters < 0f
        ) return null

        val distance = calculateDistanceMeters(userLat, userLon, targetLocation.latitude, targetLocation.longitude)
        if (!distance.isFinite()) return null
        val uncertainty = accuracyMeters
        val status = when {
            distance + uncertainty <= targetLocation.allowedRadiusMeters -> GeofenceStatus.WITHIN
            distance - uncertainty > targetLocation.allowedRadiusMeters -> GeofenceStatus.OUTSIDE
            else -> GeofenceStatus.UNCERTAIN
        }
        val message = when (status) {
            GeofenceStatus.WITHIN -> "موقعیت با درنظرگرفتن دقت GPS داخل محدوده است."
            GeofenceStatus.OUTSIDE -> "موقعیت با درنظرگرفتن دقت GPS خارج از محدوده است."
            GeofenceStatus.UNCERTAIN -> "به‌دلیل دقت GPS، حضور در محدوده قابل تشخیص قطعی نیست."
        }
        return GeofenceAssessment(status, distance, message)
    }

    fun attendanceVerificationStatus(
        assessment: GeofenceAssessment?,
        hasConfiguredWorkLocations: Boolean
    ): String = when (assessment?.status) {
        GeofenceStatus.WITHIN -> "APPROVED"
        GeofenceStatus.OUTSIDE, GeofenceStatus.UNCERTAIN -> "NEEDS_REVIEW"
        null -> if (hasConfiguredWorkLocations) "NEEDS_REVIEW" else "APPROVED"
    }

    fun verifyWifiSsid(
        currentSsid: String,
        targetLocation: WorkLocationEntity
    ): VerificationResult {
        val normCurrent = currentSsid.trim().trim('"')
        val normTarget = targetLocation.wifiSsid.trim().trim('"')
        val isMatch = normCurrent.equals(normTarget, ignoreCase = true)
        return if (isMatch) {
            VerificationResult(true, "WIFI", message = "شبکه وای‌فای محل کار تایید شد ($normTarget)")
        } else {
            VerificationResult(false, "WIFI", message = "عدم اتصال به شبکه وای‌فای مجاز ($normTarget)")
        }
    }

    fun verifyQrCode(
        scannedPayload: String,
        expectedCode: String
    ): VerificationResult {
        val isMatch = scannedPayload.trim() == expectedCode.trim()
        return if (isMatch) {
            VerificationResult(true, "QR", message = "کد QR محل کار تایید گردید")
        } else {
            VerificationResult(false, "QR", message = "کد QR نامعتبر است")
        }
    }

    fun verifyNfcTag(
        tagId: String,
        expectedTagId: String
    ): VerificationResult {
        val isMatch = tagId.trim().equals(expectedTagId.trim(), ignoreCase = true)
        return if (isMatch) {
            VerificationResult(true, "NFC", message = "تگ NFC محل کار تایید شد")
        } else {
            VerificationResult(false, "NFC", message = "تگ NFC نامعتبر است")
        }
    }
}
