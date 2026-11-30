package ir.vaziri.noobatyar

import android.app.Application
import ir.vaziri.noobatyar.data.AttendanceRecorder
import ir.vaziri.noobatyar.data.NoobatYarDatabase
import ir.vaziri.noobatyar.data.PreferencesRepository
import ir.vaziri.noobatyar.data.ShiftRepository
import ir.vaziri.noobatyar.location.LocationProvider

class NoobatYarApp : Application() {
    lateinit var database: NoobatYarDatabase
        private set
    lateinit var shiftRepository: ShiftRepository
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var attendanceRecorder: AttendanceRecorder
        private set
    lateinit var locationProvider: LocationProvider
        private set

    override fun onCreate() {
        super.onCreate()
        database = NoobatYarDatabase.getInstance(this)
        shiftRepository = ShiftRepository(
            database.shiftDao(),
            database.attendanceDao(),
            database.payrollComponentDao(),
            database.loanDao(),
            database.workLocationDao(),
            database.attendanceEventDao(),
            database.hourlyLeaveDao()
        )
        preferencesRepository = PreferencesRepository(this)
        attendanceRecorder = AttendanceRecorder(database)
        locationProvider = LocationProvider(this)
    }
}
