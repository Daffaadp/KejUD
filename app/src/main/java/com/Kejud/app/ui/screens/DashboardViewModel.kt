package com.kejud.app.ui.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kejud.app.data.repository.MedicationRepository
import com.kejud.app.data.repository.SeizureRepository
import com.kejud.app.domain.model.RiskAssessmentResult
import com.kejud.app.domain.model.adherenceRate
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
    val errorMessage: String? = null
)

class DashboardViewModel(
    seizureRepository: SeizureRepository,
    medicationRepository: MedicationRepository,
    private val assessor: DecisionAlgorithm<SawInput, RiskAssessmentResult> = SawUrgencyCalculator(),
    private val windowDays: Int = 30,
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {

    /** Room (Flow) -> SPKK (Dispatchers.Default) -> UiState. UI hanya mengoleksi StateFlow ini. */
    val uiState: StateFlow<DashboardUiState> =
        combine(
            seizureRepository.observeAll(),
            medicationRepository.observeAll()
        ) { seizures, medications ->
            val result = assessor.evaluate(
                SawInput(
                    records = seizures,
                    medicationAdherence = medications.adherenceRate(),
                    windowDays = windowDays,
                    nowMillis = clock()
                )
            )
            DashboardUiState(
                isLoading = false,
                assessment = result,
                totalSeizureRecords = seizures.size
            )
        }
            .flowOn(Dispatchers.Default)
            .catch { e ->
                emit(DashboardUiState(isLoading = false, errorMessage = e.message ?: "Gagal memuat data."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())
}
