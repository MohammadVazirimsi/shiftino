package ir.vaziri.noobatyar.domain

object AttendanceTransitionPolicy {
    fun rejectionMessage(requestedType: String, latestClockType: String?): String? =
        when (requestedType) {
            "CLOCK_IN" -> if (latestClockType == "CLOCK_IN") {
                "برای این کارکرد هنوز خروج ثبت نشده است."
            } else {
                null
            }
            "CLOCK_OUT" -> if (latestClockType != "CLOCK_IN") {
                "برای ثبت خروج، ابتدا باید ورود ثبت شود."
            } else {
                null
            }
            else -> "نوع تردد معتبر نیست."
        }
}
