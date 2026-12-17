package com.kejud.app.ui.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kejud.app.data.prefs.UserPreferences
import com.kejud.app.data.repository.MedicationRepository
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
    val errorMessage: String? = null
)

class DashboardViewModel(
    seizureRepository: SeizureRepository,
    medicationRepository: MedicationRepository,
    userPreferences: UserPreferences,
    private val assessor: DecisionAlgorithm<SawInput, RiskAssessmentResult> = SawUrgencyCalculator(),
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {

    /** Room (Flow) -> SPKK (Dispatchers.Default) -> UiState. UI hanya mengoleksi StateFlow ini. */
    val uiState: StateFlow<DashboardUiState> =
        combine(
            seizureRepository.observeAll(),
            medicationRepository.observeAll(),
            userPreferences.profile
        ) { seizures, medications, profile ->
            val now = clock()
            val result = assessor.evaluate(
                SawInput(
                    records = seizures,
                    // TODO(Fase 6): ganti dengan AdherenceCalculator berbasis jadwal.
                    missedDoses7Days = medications.count { !it.takenOnTime && it.timestamp >= now - 7 * ClinicalSnapshot.DAY_MILLIS },
                    profile = PatientProfile(livesAlone = profile.livesAlone),
                    nowMillis = now
                )
            )
            DashboardUiState(
                isLoading = false,
                assessment = result,
                totalSeizureRecords = seizures.size,
                patientName = profile.name
            )
        }
            .flowOn(Dispatchers.Default)
            .catch { e ->
                emit(DashboardUiState(isLoading = false, errorMessage = e.message ?: "Gagal memuat data."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())
}
