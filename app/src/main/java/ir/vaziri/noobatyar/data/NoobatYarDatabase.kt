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

    @Query("SELECT * FROM attendance_events WHERE jalaliDate = :date ORDER BY timestampEpochMillis ASC")
    suspend fun getForDate(date: String): List<AttendanceEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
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

@Database(
    entities = [
        ShiftEntity::class,
        AttendanceEntity::class,
        AttendanceEventEntity::class,
        HourlyLeaveEntity::class,
        PayrollComponentEntity::class,
        LoanEntity::class,
        WorkLocationEntity::class
    ],
    version = 4,
    exportSchema = false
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
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .build().also { INSTANCE = it }
        }
    }
}
