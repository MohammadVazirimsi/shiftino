package ir.vaziri.noobatyar.domain

import ir.vaziri.noobatyar.data.WorkLocationEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AttendanceVerificationServiceTest {

    @Test
    fun testHaversineGpsDistanceAndGeofencing() {
        // Tehran Azadi Square coordinates: 35.6997, 51.3380
        val target = WorkLocationEntity(
            title = "دفتر مرکزی",
            latitude = 35.6997,
            longitude = 51.3380,
            allowedRadiusMeters = 100f
        )

        // Same location -> Distance ~ 0 meters
        val distExact = AttendanceVerificationService.calculateDistanceMeters(35.6997, 51.3380, 35.6997, 51.3380)
        assertTrue(distExact < 1.0f)

        val resInside = AttendanceVerificationService.verifyGpsLocation(35.6998, 51.3381, target)
        assertTrue(resInside.isVerified)

        // Far location (~5 km away)
        val resFar = AttendanceVerificationService.verifyGpsLocation(35.7500, 51.4000, target)
        assertFalse(resFar.isVerified)
    }

    @Test
    fun testWifiAndQrAndNfcVerification() {
        val target = WorkLocationEntity(
            title = "دفتر",
            latitude = 35.0,
            longitude = 51.0,
            wifiSsid = "Company_Office_WiFi"
        )

        val wifiSuccess = AttendanceVerificationService.verifyWifiSsid("Company_Office_WiFi", target)
        assertTrue(wifiSuccess.isVerified)

        val wifiFail = AttendanceVerificationService.verifyWifiSsid("Home_WiFi", target)
        assertFalse(wifiFail.isVerified)

        val qrSuccess = AttendanceVerificationService.verifyQrCode("SHIFTINO_LOC_123", "SHIFTINO_LOC_123")
        assertTrue(qrSuccess.isVerified)

        val nfcSuccess = AttendanceVerificationService.verifyNfcTag("NFC_TAG_ABC", "NFC_TAG_ABC")
        assertTrue(nfcSuccess.isVerified)
    }

    @Test
    fun gpsAssessmentAccountsForAccuracyBeforeClassifyingGeofence() {
        val target = WorkLocationEntity(
            title = "دفتر",
            latitude = 0.0,
            longitude = 0.0,
            allowedRadiusMeters = 100f
        )

        assertTrue(
            AttendanceVerificationService.assessGpsLocation(0.0, 0.0, 10f, target)?.status ==
                AttendanceVerificationService.GeofenceStatus.WITHIN
        )
        assertTrue(
            AttendanceVerificationService.assessGpsLocation(0.01, 0.01, 10f, target)?.status ==
                AttendanceVerificationService.GeofenceStatus.OUTSIDE
        )

        val nearBoundaryLongitude = 100.0 / 111_195.0
        assertTrue(
            AttendanceVerificationService.assessGpsLocation(0.0, nearBoundaryLongitude, 20f, target)?.status ==
                AttendanceVerificationService.GeofenceStatus.UNCERTAIN
        )
    }

    @Test
    fun gpsAssessmentDoesNotClaimVerificationWithoutReliableAccuracyOrValidCoordinates() {
        val target = WorkLocationEntity(
            title = "دفتر",
            latitude = 0.0,
            longitude = 0.0,
            allowedRadiusMeters = 100f
        )
        assertNull(AttendanceVerificationService.assessGpsLocation(0.0, 0.0, null, target))
        assertNull(AttendanceVerificationService.assessGpsLocation(91.0, 0.0, 5f, target))
        assertNull(
            AttendanceVerificationService.assessGpsLocation(
                0.0,
                0.0,
                5f,
                target.copy(allowedRadiusMeters = 0f)
            )
        )
    }

    @Test
    fun missingGpsEvidenceRequiresReviewWhenWorkLocationsAreConfigured() {
        assertEquals(
            "NEEDS_REVIEW",
            AttendanceVerificationService.attendanceVerificationStatus(
                assessment = null,
                hasConfiguredWorkLocations = true
            )
        )
        assertEquals(
            "APPROVED",
            AttendanceVerificationService.attendanceVerificationStatus(
                assessment = null,
                hasConfiguredWorkLocations = false
            )
        )
    }

    @Test
    fun onlyConfidentlyInsideGpsEvidenceIsApprovedForConfiguredWorkLocation() {
        val inside = AttendanceVerificationService.GeofenceAssessment(
            AttendanceVerificationService.GeofenceStatus.WITHIN,
            distanceMeters = 20f,
            message = ""
        )
        val outside = AttendanceVerificationService.GeofenceAssessment(
            AttendanceVerificationService.GeofenceStatus.OUTSIDE,
            distanceMeters = 200f,
            message = ""
        )
        assertEquals("APPROVED", AttendanceVerificationService.attendanceVerificationStatus(inside, true))
        assertEquals("NEEDS_REVIEW", AttendanceVerificationService.attendanceVerificationStatus(outside, true))
    }
}
