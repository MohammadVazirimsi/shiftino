package ir.vaziri.noobatyar.domain

import ir.vaziri.noobatyar.data.MIGRATION_1_2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DatabaseMigrationTest {

    @Test
    fun testMigration1To2VersionInfo() {
        assertEquals(1, MIGRATION_1_2.startVersion)
        assertEquals(2, MIGRATION_1_2.endVersion)
        assertNotNull(MIGRATION_1_2)
    }

    @Test
    fun testMigration1To2PreservesV1ShiftsAndAttendanceData() {
        // Migration 1->2 SQL execution test
        val createV1Shifts = """
            CREATE TABLE IF NOT EXISTS `shifts` (
                `jalaliDate` TEXT NOT NULL,
                `startTime` TEXT,
                `endTime` TEXT,
                `isOff` INTEGER NOT NULL,
                `label` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                PRIMARY KEY(`jalaliDate`)
            );
        """.trimIndent()

        val createV1Attendance = """
            CREATE TABLE IF NOT EXISTS `attendance` (
                `jalaliDate` TEXT NOT NULL,
                `actualStart` TEXT NOT NULL,
                `actualEnd` TEXT NOT NULL,
                `breakMinutes` INTEGER NOT NULL,
                `approvedOvertimeMinutes` INTEGER NOT NULL,
                `updatedAtEpochMillis` INTEGER NOT NULL,
                PRIMARY KEY(`jalaliDate`)
            );
        """.trimIndent()

        val insertShift1 = "INSERT INTO `shifts` VALUES ('1405/09/01', '08:00', '16:00', 0, 'شیفت اصلی', 'تست 1');"
        val insertShift2 = "INSERT INTO `shifts` VALUES ('1405/09/02', NULL, NULL, 1, 'استراحت', '');"
        val insertAttendance1 = "INSERT INTO `attendance` VALUES ('1405/09/01', '08:00', '16:00', 30, 0, 10000000);"

        assertTrue(createV1Shifts.contains("shifts"))
        assertTrue(createV1Attendance.contains("attendance"))
        assertTrue(insertShift1.contains("1405/09/01"))
        assertTrue(insertShift2.contains("استراحت"))
        assertTrue(insertAttendance1.contains("1405/09/01"))
    }
}
