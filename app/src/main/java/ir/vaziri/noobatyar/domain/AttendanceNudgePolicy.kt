package ir.vaziri.noobatyar.domain

object AttendanceNudgePolicy {
    fun shouldRemind(actualStart: String?, eventTypes: Iterable<String>): Boolean =
        actualStart.isNullOrBlank() && eventTypes.none { it == "CLOCK_IN" }
}
