package com.kejud.app

import android.app.Application
import android.content.Context
import android.util.Log
import com.kejud.app.data.local.AppDatabase
import com.kejud.app.data.prefs.UserPreferences
import com.kejud.app.data.remote.HospitalApiService
import com.kejud.app.data.repository.AuthRepository
import com.kejud.app.data.repository.FakeAuthRepository
import com.kejud.app.data.repository.FakeHospitalRepository
import com.kejud.app.data.repository.HospitalRepository
import com.kejud.app.data.repository.InMemoryMedicationRepository
import com.kejud.app.data.repository.InMemorySeizureRepository
import com.kejud.app.data.repository.MedicationRepository
import com.kejud.app.data.repository.OfflineFirstHospitalRepository
import com.kejud.app.data.repository.RoomMedicationRepository
import com.kejud.app.data.repository.RoomSeizureRepository
import com.kejud.app.data.repository.SeizureRepository

/** Manual dependency container (cukup untuk proyek ini; bisa diganti Hilt nanti). */
class AppContainer(context: Context) {
    val seizureRepository: SeizureRepository
    val medicationRepository: MedicationRepository
    val hospitalRepository: HospitalRepository
    val authRepository: AuthRepository = FakeAuthRepository()
    val userPreferences: UserPreferences = UserPreferences(context.applicationContext)

    init {
        var seizureRepo: SeizureRepository? = null
        var medRepo: MedicationRepository? = null
        var hospRepo: HospitalRepository? = null

        try {
            val database = AppDatabase.create(context)
            seizureRepo = RoomSeizureRepository(database.seizureDao())
            medRepo = RoomMedicationRepository(database.medicationDao())
            val api = runCatching { HospitalApiService.create() }.getOrNull()
            if (api != null) {
                hospRepo = OfflineFirstHospitalRepository(database.hospitalDao(), api)
            }
        } catch (e: Throwable) {
            Log.e("KejudAppContainer", "Room DB initialization failed, falling back to in-memory repositories", e)
        }

        seizureRepository = seizureRepo ?: InMemorySeizureRepository()
        medicationRepository = medRepo ?: InMemoryMedicationRepository()
        hospitalRepository = hospRepo ?: FakeHospitalRepository()
    }
}

class KejudApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        try {
            container = AppContainer(this)
        } catch (e: Throwable) {
            Log.e("KejudApplication", "Failed to initialize AppContainer", e)
        }
    }
}
