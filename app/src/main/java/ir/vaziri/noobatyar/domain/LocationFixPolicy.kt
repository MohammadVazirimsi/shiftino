package ir.vaziri.noobatyar.domain

object LocationFixPolicy {
    const val MAX_FIX_AGE_MILLIS = 30_000L

    fun isUsable(
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float?,
        fixTimeMillis: Long,
        nowMillis: Long,
        maxAgeMillis: Long = MAX_FIX_AGE_MILLIS
    ): Boolean {
        val age = nowMillis - fixTimeMillis
        return latitude.isFinite() && latitude in -90.0..90.0 &&
            longitude.isFinite() && longitude in -180.0..180.0 &&
            (accuracyMeters == null || accuracyMeters.isFinite() && accuracyMeters >= 0f) &&
            maxAgeMillis >= 0L && age in 0L..maxAgeMillis
    }
}
