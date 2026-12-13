package ir.vaziri.noobatyar.data

import androidx.room.withTransaction
import ir.vaziri.noobatyar.domain.JalaliDate
import ir.vaziri.noobatyar.domain.AttendanceTransitionPolicy
import ir.vaziri.noobatyar.domain.AttendanceVerificationService
import ir.vaziri.noobatyar.location.AddressInfo
import ir.vaziri.noobatyar.location.FixedLocation
import ir.vaziri.noobatyar.location.PermissionStatus
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

sealed class RecordResult {
    data class Saved(val entity: AttendanceEventEntity) : RecordResult()
    data class Rejected(val messageFa: String) : RecordResult()
}

class AttendanceRecorder(private val db: NoobatYarDatabase) {
    private val tehran = ZoneId.of("Asia/Tehran")
    private val events = db.attendanceEventDao()

    private fun jalaliKey(ms: Long) = JalaliDate.fromGregorian(Instant.ofEpochMilli(ms).atZone(tehran).toLocalDate()).key()
    private fun hhmm(ms: Long) = Instant.ofEpochMilli(ms).atZone(tehran).toLocalTime().let { "%02d:%02d".format(it.hour, it.minute) }

    suspend fun todaysEvents(now: Long = System.currentTimeMillis()): List<AttendanceEventEntity> {
        val date = jalaliKey(now)
        val todayEvents = events.getForDate(date).toMutableList()
        val latestClockEvent = events.getLatestClockEvent()
        val relatedEvent = when {
            latestClockEvent?.eventType == "CLOCK_IN" && latestClockEvent.jalaliDate != date ->
                latestClockEvent
            latestClockEvent?.eventType == "CLOCK_OUT" &&
                latestClockEvent.jalaliDate == date &&
                latestClockEvent.relatedEventId != null ->
                events.getById(latestClockEvent.relatedEventId)
            else -> null
        }
        relatedEvent?.let { event ->
            if (todayEvents.none { it.id == event.id }) todayEvents += event
        }
        return todayEvents.sortedBy { it.id }
    }

    suspend fun record(
        type: String,
        timeStr: String,
        fix: FixedLocation?,
        address: AddressInfo?,
        permission: PermissionStatus = PermissionStatus.GRANTED,
        note: String = "",
        now: Long = System.currentTimeMillis(),
        workLocations: List<WorkLocationEntity> = emptyList()
    ): RecordResult = db.withTransaction {
        val latestClockEvent = events.getLatestClockEvent()
        val rejection = AttendanceTransitionPolicy.rejectionMessage(type, latestClockEvent?.eventType)
        if (rejection != null) return@withTransaction RecordResult.Rejected(rejection)

        val hasFix = fix != null
        val date = jalaliKey(now)
        val nearestAssessment = fix?.let { currentFix ->
            workLocations.mapNotNull { location ->
                val distance = AttendanceVerificationService.calculateDistanceMeters(
                    currentFix.lat,
                    currentFix.lon,
                    location.latitude,
                    location.longitude
                )
                if (!distance.isFinite()) return@mapNotNull null
                Triple(
                    location,
                    distance,
                    AttendanceVerificationService.assessGpsLocation(
                        currentFix.lat,
                        currentFix.lon,
                        currentFix.accuracyMeters,
                        location
                    )
                )
            }.minByOrNull { (_, distance, _) -> distance }
        }
        val selectedLocation = nearestAssessment?.first
        val distanceFromWorkplace = nearestAssessment?.second
        val assessment = nearestAssessment?.third
        val entity = AttendanceEventEntity(
            eventUuid = UUID.randomUUID().toString(),
            jalaliDate = date,
            timestampEpochMillis = now,
            eventType = type,
            timeString = timeStr.ifBlank { hhmm(now) },
            source = if (hasFix) "GPS" else "MANUAL",
            latitude = fix?.lat,
            longitude = fix?.lon,
            accuracyMeters = fix?.accuracyMeters,
            locationTimestamp = fix?.fixTimeMillis,
            address = if (hasFix) address?.address.orEmpty() else "",
            cityName = if (hasFix) address?.city.orEmpty() else "",
            provinceName = if (hasFix) address?.province.orEmpty() else "",
            workLocationId = selectedLocation?.id,
            workLocationName = selectedLocation?.title.orEmpty(),
            distanceFromWorkplaceMeters = distanceFromWorkplace,
            isWithinGeofence = when (assessment?.status) {
                AttendanceVerificationService.GeofenceStatus.WITHIN -> true
                AttendanceVerificationService.GeofenceStatus.OUTSIDE -> false
                AttendanceVerificationService.GeofenceStatus.UNCERTAIN, null -> null
            },
            locationSource = if (hasFix) "FUSED_CURRENT" else "NONE",
            permissionStatus = permission.name,
            locationQualityStatus = when {
                fix?.accuracyMeters == null -> "UNAVAILABLE"
                fix.accuracyMeters <= 50f -> "GOOD"
                else -> "LOW_ACCURACY"
            },
            verificationStatus = when (assessment?.status) {
                AttendanceVerificationService.GeofenceStatus.OUTSIDE,
                AttendanceVerificationService.GeofenceStatus.UNCERTAIN -> "NEEDS_REVIEW"
                AttendanceVerificationService.GeofenceStatus.WITHIN -> "APPROVED"
                null -> if (selectedLocation != null) "NEEDS_REVIEW" else "APPROVED"
            },
            googleMapsUrl = if (hasFix) "https://maps.google.com/?q=${fix.lat},${fix.lon}" else "",
            relatedEventId = if (type == "CLOCK_OUT") latestClockEvent?.id else null,
            note = note
        )
        val id = events.insert(entity)
        if (id == -1L) return@withTransaction RecordResult.Rejected("این تردد قبلاً ثبت شده است.")

        val summaryDate = if (type == "CLOCK_OUT") latestClockEvent?.jalaliDate ?: date else date
        val old = db.attendanceDao().get(summaryDate)
        val updated = if (type == "CLOCK_IN") {
            old?.copy(actualStart = timeStr.ifBlank { hhmm(now) }) ?: AttendanceEntity(jalaliDate = summaryDate, actualStart = timeStr.ifBlank { hhmm(now) })
        } else {
            old?.copy(actualEnd = timeStr.ifBlank { hhmm(now) }) ?: AttendanceEntity(jalaliDate = summaryDate, actualEnd = timeStr.ifBlank { hhmm(now) })
        }
        db.attendanceDao().upsert(updated)

        RecordResult.Saved(entity.copy(id = id))
    }
}
