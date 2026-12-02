package ir.vaziri.noobatyar.data

import androidx.room.withTransaction
import ir.vaziri.noobatyar.domain.JalaliDate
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

    suspend fun todaysEvents(now: Long = System.currentTimeMillis()): List<AttendanceEventEntity> =
        events.getForDate(jalaliKey(now))

    suspend fun record(
        type: String,
        timeStr: String,
        fix: FixedLocation?,
        address: AddressInfo?,
        permission: PermissionStatus = PermissionStatus.GRANTED,
        note: String = "",
        now: Long = System.currentTimeMillis()
    ): RecordResult = db.withTransaction {
        val todayList = events.getForDate(jalaliKey(now))
        val lastEvent = todayList.lastOrNull()
        if (lastEvent != null) {
            val elapsedMs = now - lastEvent.timestampEpochMillis
            if (elapsedMs < 120_000L) {
                val remainingSecs = ((120_000L - elapsedMs) / 1000L).coerceAtLeast(1)
                return@withTransaction RecordResult.Rejected("لطفاً $remainingSecs ثانیه دیگر تأمل نمایید؛ ثبت تردد تکراری متوالی در کمتر از ۲ دقیقه مجاز نیست.")
            }
        }

        val hasFix = fix != null
        val entity = AttendanceEventEntity(
            eventUuid = UUID.randomUUID().toString(),
            jalaliDate = jalaliKey(now),
            timestampEpochMillis = now,
            eventType = type,
            timeString = timeStr.ifBlank { hhmm(now) },
            source = if (hasFix) "GPS" else "MANUAL",
            latitude = fix?.lat,
            longitude = fix?.lon,
            accuracyMeters = fix?.accuracyMeters,
            address = if (hasFix) address?.address.orEmpty() else "",
            cityName = if (hasFix) address?.city.orEmpty() else "",
            provinceName = if (hasFix) address?.province.orEmpty() else "",
            googleMapsUrl = if (hasFix) "https://maps.google.com/?q=${fix.lat},${fix.lon}" else "",
            note = note
        )
        val id = events.insert(entity)
        if (id == -1L) return@withTransaction RecordResult.Rejected("این تردد قبلاً ثبت شده است.")

        val date = jalaliKey(now)
        val old = db.attendanceDao().get(date)
        val updated = if (type == "CLOCK_IN") {
            old?.copy(actualStart = timeStr.ifBlank { hhmm(now) }) ?: AttendanceEntity(jalaliDate = date, actualStart = timeStr.ifBlank { hhmm(now) })
        } else {
            old?.copy(actualEnd = timeStr.ifBlank { hhmm(now) }) ?: AttendanceEntity(jalaliDate = date, actualEnd = timeStr.ifBlank { hhmm(now) })
        }
        db.attendanceDao().upsert(updated)

        RecordResult.Saved(entity.copy(id = id))
    }
}
