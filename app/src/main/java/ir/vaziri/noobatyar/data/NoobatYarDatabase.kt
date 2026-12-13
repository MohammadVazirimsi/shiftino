package ir.vaziri.noobatyar.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface ShiftDao {
    @Query("SELECT * FROM shifts ORDER BY jalaliDate ASC")
    fun observeAll(): Flow<List<ShiftEntity>>

    @Query("SELECT * FROM shifts ORDER BY jalaliDate ASC")
    suspend fun getAllOnce(): List<ShiftEntity>

    @Query("SELECT COUNT(*) FROM shifts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shift: ShiftEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(shifts: List<ShiftEntity>)

    @Query("DELETE FROM shifts")
    suspend fun deleteAll()

    @Query("DELETE FROM shifts WHERE jalaliDate LIKE :pattern")
    suspend fun deleteForMonth(pattern: String)
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance ORDER BY jalaliDate ASC")
    fun observeAll(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE jalaliDate = :date LIMIT 1")
    suspend fun get(date: String): AttendanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: AttendanceEntity)

    @Query("DELETE FROM attendance")
    suspend fun deleteAll()
}

@Dao
interface AttendanceEventDao {
    @Query("SELECT * FROM attendance_events ORDER BY timestampEpochMillis ASC")
    fun observeAll(): Flow<List<AttendanceEventEntity>>

    @Query("SELECT * FROM attendance_events ORDER BY timestampEpochMillis ASC")
    suspend fun getAllOnce(): List<AttendanceEventEntity>

    @Query("SELECT * FROM attendance_events WHERE jalaliDate = :date ORDER BY timestampEpochMillis ASC, id ASC")
    suspend fun getForDate(date: String): List<AttendanceEventEntity>

    @Query("SELECT * FROM attendance_events WHERE eventType IN ('CLOCK_IN', 'CLOCK_OUT') ORDER BY id DESC LIMIT 1")
    suspend fun getLatestClockEvent(): AttendanceEventEntity?

    @Query("SELECT * FROM attendance_events WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AttendanceEventEntity?

    @Query("SELECT * FROM attendance_events WHERE timestampEpochMillis >= :fromMillis AND timestampEpochMillis < :toMillis ORDER BY timestampEpochMillis ASC")
    suspend fun getBetween(fromMillis: Long, toMillis: Long): List<AttendanceEventEntity>

    @Query("SELECT * FROM attendance_events WHERE timestampEpochMillis >= :fromMillis ORDER BY timestampEpochMillis ASC")
    suspend fun getSince(fromMillis: Long): List<AttendanceEventEntity>

    @Query("SELECT * FROM attendance_events WHERE latitude IS NOT NULL AND longitude IS NOT NULL AND address = '' AND cityName = ''")
    suspend fun getMissingAddress(): List<AttendanceEventEntity>

    @Query("UPDATE attendance_events SET address = :address, cityName = :city, provinceName = :province, countryName = :country WHERE id = :id")
    suspend fun updateAddress(id: Long, address: String, city: String, province: String, country: String)

    @Query("SELECT * FROM attendance_events WHERE syncState = 'PENDING' ORDER BY timestampEpochMillis ASC")
    suspend fun getPending(): List<AttendanceEventEntity>

    /** IGNORE (returns -1) so re-inserting the same eventUuid never creates a duplicate. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(event: AttendanceEventEntity): Long

    @Query("DELETE FROM attendance_events")
    suspend fun deleteAll()
}

@Dao
interface HourlyLeaveDao {
    @Query("SELECT * FROM hourly_leaves ORDER BY id DESC")
    fun observeAll(): Flow<List<HourlyLeaveEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(leave: HourlyLeaveEntity): Long

    @Query("DELETE FROM hourly_leaves WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface PayrollComponentDao {
    @Query("SELECT * FROM payroll_components ORDER BY id ASC")
    fun observeAll(): Flow<List<PayrollComponentEntity>>

    @Query("SELECT * FROM payroll_components WHERE isActive = 1")
    suspend fun getActiveOnce(): List<PayrollComponentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(component: PayrollComponentEntity)

    @Query("DELETE FROM payroll_components WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface LoanDao {
    @Query("SELECT * FROM loans ORDER BY id ASC")
    fun observeAll(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans WHERE status = 'ACTIVE'")
    suspend fun getActiveOnce(): List<LoanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(loan: LoanEntity)

    @Query("DELETE FROM loans WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface WorkLocationDao {
    @Query("SELECT * FROM work_locations ORDER BY id ASC")
    fun observeAll(): Flow<List<WorkLocationEntity>>

    @Query("SELECT * FROM work_locations ORDER BY id ASC")
    suspend fun getAllOnce(): List<WorkLocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(location: WorkLocationEntity)

    @Query("DELETE FROM work_locations WHERE id = :id")
    suspend fun delete(id: Long)
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `attendance_events` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `jalaliDate` TEXT NOT NULL,
                `timestampEpochMillis` INTEGER NOT NULL,
                `eventType` TEXT NOT NULL,
                `timeString` TEXT NOT NULL,
                `source` TEXT NOT NULL,
                `latitude` REAL,
                `longitude` REAL,
                `accuracyMeters` REAL,
                `cityName` TEXT NOT NULL,
                `provinceName` TEXT NOT NULL,
                `address` TEXT NOT NULL,
                `isWithinGeofence` INTEGER NOT NULL,
                `distanceFromWorkplaceMeters` REAL NOT NULL,
                `googleMapsUrl` TEXT NOT NULL,
                `note` TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `payroll_components` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `type` TEXT NOT NULL,
                `calculationType` TEXT NOT NULL,
                `amountRial` INTEGER NOT NULL,
                `percentage` REAL NOT NULL,
                `isTaxable` INTEGER NOT NULL,
                `isInsurable` INTEGER NOT NULL,
                `isActive` INTEGER NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `loans` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `totalAmountRial` INTEGER NOT NULL,
                `installmentsCount` INTEGER NOT NULL,
                `installmentAmountRial` INTEGER NOT NULL,
                `paidAmountRial` INTEGER NOT NULL,
                `startDate` TEXT NOT NULL,
                `status` TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `work_locations` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `latitude` REAL NOT NULL,
                `longitude` REAL NOT NULL,
                `allowedRadiusMeters` REAL NOT NULL,
                `wifiSsid` TEXT NOT NULL
            )
        """.trimIndent())
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `attendance_events` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `jalaliDate` TEXT NOT NULL,
                `timestampEpochMillis` INTEGER NOT NULL,
                `eventType` TEXT NOT NULL,
                `timeString` TEXT NOT NULL,
                `source` TEXT NOT NULL,
                `latitude` REAL,
                `longitude` REAL,
                `accuracyMeters` REAL,
                `cityName` TEXT NOT NULL,
                `provinceName` TEXT NOT NULL,
                `address` TEXT NOT NULL,
                `isWithinGeofence` INTEGER NOT NULL,
                `distanceFromWorkplaceMeters` REAL NOT NULL,
                `googleMapsUrl` TEXT NOT NULL,
                `note` TEXT NOT NULL
            )
        """.trimIndent())
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `hourly_leaves` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `jalaliDate` TEXT NOT NULL,
                `startTime` TEXT NOT NULL,
                `endTime` TEXT NOT NULL,
                `durationMinutes` INTEGER NOT NULL,
                `isPaid` INTEGER NOT NULL,
                `reason` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                `status` TEXT NOT NULL
            )
        """.trimIndent())
    }
}

internal const val EVENTS_V5_CREATE = """
CREATE TABLE IF NOT EXISTS `attendance_events_v5` (
    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    `eventUuid` TEXT NOT NULL,
    `profileId` INTEGER NOT NULL,
    `jalaliDate` TEXT NOT NULL,
    `timestampEpochMillis` INTEGER NOT NULL,
    `eventType` TEXT NOT NULL,
    `exitReason` TEXT NOT NULL,
    `verificationStatus` TEXT NOT NULL,
    `timeString` TEXT NOT NULL,
    `source` TEXT NOT NULL,
    `latitude` REAL,
    `longitude` REAL,
    `accuracyMeters` REAL,
    `locationTimestamp` INTEGER,
    `address` TEXT NOT NULL,
    `cityName` TEXT NOT NULL,
    `provinceName` TEXT NOT NULL,
    `countryName` TEXT NOT NULL,
    `workLocationId` INTEGER,
    `workLocationName` TEXT NOT NULL,
    `distanceFromWorkplaceMeters` REAL,
    `isWithinGeofence` INTEGER,
    `locationSource` TEXT NOT NULL,
    `permissionStatus` TEXT NOT NULL,
    `locationQualityStatus` TEXT NOT NULL,
    `googleMapsUrl` TEXT NOT NULL,
    `note` TEXT NOT NULL,
    `syncState` TEXT NOT NULL,
    `relatedEventId` INTEGER,
    `createdAtEpochMillis` INTEGER NOT NULL
)
"""

internal const val EVENTS_V5_COPY_FROM_FRESH = """
INSERT INTO `attendance_events_v5` (
    `id`,`eventUuid`,`profileId`,`jalaliDate`,`timestampEpochMillis`,`eventType`,`exitReason`,`verificationStatus`,
    `timeString`,`source`,`latitude`,`longitude`,`accuracyMeters`,`locationTimestamp`,`address`,`cityName`,`provinceName`,
    `countryName`,`workLocationId`,`workLocationName`,`distanceFromWorkplaceMeters`,`isWithinGeofence`,`locationSource`,
    `permissionStatus`,`locationQualityStatus`,`googleMapsUrl`,`note`,`syncState`,`relatedEventId`,`createdAtEpochMillis`)
SELECT
    `id`, lower(hex(randomblob(16))), 1, `jalaliDate`, `timestampEpochMillis`, `eventType`, 'PERSONAL', 'LEGACY',
    `timeString`, `source`, `latitude`, `longitude`, `accuracyMeters`, NULL,
    CASE WHEN `latitude` IS NULL THEN '' ELSE `address` END,
    CASE WHEN `latitude` IS NULL THEN '' ELSE `cityName` END,
    CASE WHEN `latitude` IS NULL THEN '' ELSE `provinceName` END,
    '', NULL, '',
    CASE WHEN `latitude` IS NULL THEN NULL ELSE `distanceFromWorkplaceMeters` END,
    CASE WHEN `latitude` IS NULL THEN NULL ELSE `isWithinGeofence` END,
    'NONE', 'UNKNOWN',
    CASE WHEN `latitude` IS NULL THEN 'UNAVAILABLE' ELSE 'LEGACY_UNVERIFIED' END,
    `googleMapsUrl`, `note`, 'PENDING', NULL, `timestampEpochMillis`
FROM `attendance_events`
"""

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(EVENTS_V5_CREATE.trimIndent())
        db.execSQL(EVENTS_V5_COPY_FROM_FRESH.trimIndent())
        db.execSQL("DROP TABLE `attendance_events`")
        db.execSQL("ALTER TABLE `attendance_events_v5` RENAME TO `attendance_events`")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_attendance_events_eventUuid` ON `attendance_events` (`eventUuid`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_events_jalaliDate` ON `attendance_events` (`jalaliDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_events_timestampEpochMillis` ON `attendance_events` (`timestampEpochMillis`)")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `organizations` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `registrationCode` TEXT NOT NULL,
                `active` INTEGER NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `branches` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `organizationId` INTEGER NOT NULL,
                `name` TEXT NOT NULL,
                `city` TEXT NOT NULL,
                `address` TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `departments` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `branchId` INTEGER NOT NULL,
                `name` TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `employees` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `departmentId` INTEGER NOT NULL,
                `fullName` TEXT NOT NULL,
                `nationalId` TEXT NOT NULL,
                `personnelNumber` TEXT NOT NULL,
                `role` TEXT NOT NULL,
                `isActive` INTEGER NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `requests` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `employeeId` INTEGER NOT NULL,
                `requestType` TEXT NOT NULL,
                `jalaliDate` TEXT NOT NULL,
                `startTime` TEXT NOT NULL,
                `endTime` TEXT NOT NULL,
                `reason` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `approvedBy` TEXT NOT NULL,
                `createdAtEpochMillis` INTEGER NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `audit_logs` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `actionType` TEXT NOT NULL,
                `entityName` TEXT NOT NULL,
                `entityId` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `performedBy` TEXT NOT NULL,
                `timestampEpochMillis` INTEGER NOT NULL
            )
        """.trimIndent())
    }
}

@Database(
    entities = [
        ShiftEntity::class,
        AttendanceEntity::class,
        AttendanceEventEntity::class,
        HourlyLeaveEntity::class,
        PayrollComponentEntity::class,
        LoanEntity::class,
        WorkLocationEntity::class,
        OrganizationEntity::class,
        BranchEntity::class,
        DepartmentEntity::class,
        EmployeeEntity::class,
        RequestEntity::class,
        AuditLogEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class NoobatYarDatabase : RoomDatabase() {
    abstract fun shiftDao(): ShiftDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun attendanceEventDao(): AttendanceEventDao
    abstract fun hourlyLeaveDao(): HourlyLeaveDao
    abstract fun payrollComponentDao(): PayrollComponentDao
    abstract fun loanDao(): LoanDao
    abstract fun workLocationDao(): WorkLocationDao

    companion object {
        @Volatile private var INSTANCE: NoobatYarDatabase? = null

        fun getInstance(context: Context): NoobatYarDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                NoobatYarDatabase::class.java,
                "noobatyar.db"
            )
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
            .build().also { INSTANCE = it }
        }
    }
}
