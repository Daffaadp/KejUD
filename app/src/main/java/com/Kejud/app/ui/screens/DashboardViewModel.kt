package com.kejud.app.ui.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kejud.app.data.prefs.UserPreferences
import com.kejud.app.data.repository.MedicationRepository
import com.kejud.app.data.repository.MedicationScheduleRepository
import com.kejud.app.domain.medication.DoseInstance
import com.kejud.app.domain.medication.MedicationOverview
import com.kejud.app.domain.medication.MedicationOverviewBuilder
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import com.kejud.app.data.repository.SeizureRepository
import com.kejud.app.domain.model.PatientProfile
import com.kejud.app.domain.model.RiskAssessmentResult
import com.kejud.app.domain.spkk.ClinicalSnapshot
import com.kejud.app.domain.spkk.DecisionAlgorithm
import com.kejud.app.domain.spkk.SawInput
import com.kejud.app.domain.spkk.SawUrgencyCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

@Immutable
data class DashboardUiState(
    val isLoading: Boolean = true,
    val assessment: RiskAssessmentResult? = null,
    val totalSeizureRecords: Int = 0,
    val patientName: String = "",
    val medication: MedicationOverview? = null,
    val errorMessage: String? = null
)

class DashboardViewModel(
    seizureRepository: SeizureRepository,
    medicationRepository: MedicationRepository,
    userPreferences: UserPreferences,
    private val scheduleRepository: MedicationScheduleRepository,
    private val assessor: DecisionAlgorithm<SawInput, RiskAssessmentResult> = SawUrgencyCalculator(),
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val ticker = flow { while (true) { emit(clock()); delay(60_000) } }

    /** Room (Flow) -> SPKK (Dispatchers.Default) -> UiState. UI hanya mengoleksi StateFlow ini. */
    val uiState: StateFlow<DashboardUiState> =
        combine(
            combine(
                seizureRepository.observeAll(),
                medicationRepository.observeAll(),
                scheduleRepository.observeSchedules()
            ) { seizures, logs, schedules -> Triple(seizures, logs, schedules) },
            combine(userPreferences.profile, userPreferences.reminderSettings, ticker) { p, r, now -> Triple(p, r, now) }
        ) { data, ctx ->
            val (seizures, logs, schedules) = data
            val (profile, reminder, now) = ctx
            val overview = MedicationOverviewBuilder.build(schedules, logs, reminder.ramadan, now)
            val result = assessor.evaluate(
                SawInput(
                    records = seizures,
                    missedDoses7Days = overview.missed7Days,
                    profile = PatientProfile(livesAlone = profile.livesAlone),
                    nowMillis = now
                )
            )
            DashboardUiState(
                isLoading = false,
                assessment = result,
                totalSeizureRecords = seizures.size,
                patientName = profile.name,
                medication = overview
            )
        }
            .flowOn(Dispatchers.Default)
            .catch { e ->
                emit(DashboardUiState(isLoading = false, errorMessage = e.message ?: "Gagal memuat data."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    fun markTaken(dose: DoseInstance) {
        viewModelScope.launch {
            val now = clock()
            scheduleRepository.markTaken(dose.schedule, dose.date.toString(), now, MedicationOverviewBuilder.isOnTime(dose, now))
        }
    }
}
