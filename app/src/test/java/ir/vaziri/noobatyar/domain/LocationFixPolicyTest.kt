package ir.vaziri.noobatyar.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationFixPolicyTest {
    @Test
    fun acceptsRecentValidCoordinatesAndAccuracy() {
        assertTrue(LocationFixPolicy.isUsable(35.7, 51.3, 12f, 90_000L, 100_000L))
        assertTrue(LocationFixPolicy.isUsable(35.7, 51.3, null, 90_000L, 100_000L))
    }

    @Test
    fun rejectsStaleFutureOrInvalidFixes() {
        assertFalse(LocationFixPolicy.isUsable(35.7, 51.3, 12f, 69_999L, 100_000L))
        assertFalse(LocationFixPolicy.isUsable(35.7, 51.3, 12f, 100_001L, 100_000L))
        assertFalse(LocationFixPolicy.isUsable(91.0, 51.3, 12f, 90_000L, 100_000L))
        assertFalse(LocationFixPolicy.isUsable(35.7, 51.3, Float.NaN, 90_000L, 100_000L))
    }
}
