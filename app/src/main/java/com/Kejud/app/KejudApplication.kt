package com.kejud.app

import android.app.Application
import android.content.Context
import android.util.Log
import com.kejud.app.data.local.AppDatabase
import com.kejud.app.data.local.SeedData
import com.kejud.app.data.prefs.UserPreferences
import com.kejud.app.data.remote.HospitalApiService
import com.kejud.app.data.repository.AuthRepository
import com.kejud.app.data.repository.FakeAuthRepository
import com.kejud.app.data.repository.FakeHospitalRepository
import com.kejud.app.data.repository.FirstAidRepository
import com.kejud.app.data.repository.HospitalRepository
import com.kejud.app.data.repository.InMemoryFirstAidRepository
import com.kejud.app.data.repository.InMemoryMedicationRepository
import com.kejud.app.data.repository.InMemoryMedicationScheduleRepository
import com.kejud.app.data.repository.InMemoryRiskAssessmentRepository
import com.kejud.app.data.repository.InMemorySeizureRepository
import com.kejud.app.data.repository.MedicationRepository
import com.kejud.app.data.repository.MedicationScheduleRepository
import com.kejud.app.data.repository.OfflineFirstHospitalRepository
import com.kejud.app.data.repository.RiskAssessmentRepository
import com.kejud.app.data.repository.RoomFirstAidRepository
import com.kejud.app.data.repository.RoomMedicationRepository
import com.kejud.app.data.repository.RoomMedicationScheduleRepository
import com.kejud.app.data.repository.RoomRiskAssessmentRepository
import com.kejud.app.data.repository.RoomSeizureRepository
import com.kejud.app.data.repository.SeizureRepository
import com.kejud.app.data.storage.AttachmentStore
import com.kejud.app.data.worker.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Manual dependency container (cukup untuk proyek ini; bisa diganti Hilt nanti). */
class AppContainer(context: Context) {
    val seizureRepository: SeizureRepository
    val medicationRepository: MedicationRepository
    val hospitalRepository: HospitalRepository
    val medicationScheduleRepository: MedicationScheduleRepository
    val riskAssessmentRepository: RiskAssessmentRepository
    val firstAidRepository: FirstAidRepository
    val authRepository: AuthRepository = FakeAuthRepository()
    val attachmentStore: AttachmentStore = AttachmentStore(context.applicationContext)
    val reminderScheduler: ReminderScheduler = ReminderScheduler(context.applicationContext)
    val userPreferences: UserPreferences = UserPreferences(context.applicationContext)

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        var seizureRepo: SeizureRepository? = null
        var medRepo: MedicationRepository? = null
        var hospRepo: HospitalRepository? = null
        var schedRepo: MedicationScheduleRepository? = null
        var riskRepo: RiskAssessmentRepository? = null
        var faRepo: FirstAidRepository? = null

        try {
            val hasRoomImpl = try {
                Class.forName("com.kejud.app.data.local.AppDatabase_Impl")
                true
            } catch (e: Throwable) {
                false
            }

            if (hasRoomImpl) {
                val database = AppDatabase.create(context)
                seizureRepo = RoomSeizureRepository(database.seizureDao())
                medRepo = RoomMedicationRepository(database.medicationDao())
                schedRepo = RoomMedicationScheduleRepository(database.medicationScheduleDao(), database.medicationDao())
                riskRepo = RoomRiskAssessmentRepository(database.riskAssessmentDao())
                faRepo = RoomFirstAidRepository(database.firstAidDao())

                val api = runCatching { HospitalApiService.create() }.getOrNull()
                if (api != null) {
                    hospRepo = OfflineFirstHospitalRepository(database.hospitalDao(), api)
                }

                appScope.launch { runCatching { SeedData.seedIfEmpty(database) } }
            }
        } catch (e: Throwable) {
            Log.e("KejudAppContainer", "Room DB initialization failed, falling back to in-memory repositories", e)
        }

        seizureRepository = seizureRepo ?: InMemorySeizureRepository()
        medicationRepository = medRepo ?: InMemoryMedicationRepository()
        hospitalRepository = hospRepo ?: FakeHospitalRepository()
        medicationScheduleRepository = schedRepo ?: InMemoryMedicationScheduleRepository()
        riskAssessmentRepository = riskRepo ?: InMemoryRiskAssessmentRepository()
        firstAidRepository = faRepo ?: InMemoryFirstAidRepository()
    }
}

class KejudApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        try {
            container = AppContainer(this)
            runCatching { container.reminderScheduler.scheduleAll() }
        } catch (e: Throwable) {
            Log.e("KejudApplication", "Failed to initialize AppContainer", e)
        }
    }
}
