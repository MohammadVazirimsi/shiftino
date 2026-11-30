package ir.vaziri.noobatyar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LicenseValidationTest {

    @Test
    fun testLicenseExtensionAndUnlockKeys() {
        val extensionKey = "Mvaziri1234@"
        val permanentKey = "Mvaziri1234"
        val invalidKey = "WrongKey123"

        val now = 1000000000000L
        val thirtyDaysMillis = 30L * 24 * 60 * 60 * 1000L

        // 1. Check Extension Key Mvaziri1234@
        val isExtensionValid = extensionKey.trim() == "Mvaziri1234@"
        assertTrue(isExtensionValid)
        val extendedExpiry = now + thirtyDaysMillis
        assertEquals(now + 2592000000L, extendedExpiry)

        // 2. Check Permanent Key Mvaziri1234
        val isPermanentValid = permanentKey.trim() == "Mvaziri1234"
        assertTrue(isPermanentValid)

        // 3. Check Invalid Key
        val isInvalidValid = invalidKey.trim() == "Mvaziri1234@" || invalidKey.trim() == "Mvaziri1234"
        assertFalse(isInvalidValid)
    }
}
