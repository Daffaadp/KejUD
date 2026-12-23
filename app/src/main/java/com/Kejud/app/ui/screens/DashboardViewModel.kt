package com.kejud.app.ui.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kejud.app.data.prefs.ReminderSettings
import com.kejud.app.data.prefs.UserPreferences
import com.kejud.app.data.repository.MedicationRepository
import com.kejud.app.data.repository.MedicationScheduleRepository
import com.kejud.app.data.repository.SeizureRepository
import com.kejud.app.domain.medication.DoseInstance
import com.kejud.app.domain.medication.MedicationOverview
import com.kejud.app.domain.medication.MedicationOverviewBuilder
import com.kejud.app.domain.model.RiskAssessmentResult
import com.kejud.app.domain.spkk.CertaintyFactorCalculator
import com.kejud.app.domain.spkk.DecisionAlgorithm
import com.kejud.app.domain.spkk.SawInput
import com.kejud.app.domain.spkk.SawUrgencyCalculator
import com.kejud.app.domain.spkk.TriggerJournalEntry
import com.kejud.app.domain.spkk.TriggerRiskResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

@Immutable
data class DashboardUiState(
    val isLoading: Boolean = true,
    val assessment: RiskAssessmentResult? = null,
    /** Hasil Certainty Factor jurnal pemicu 7 hari (C1 SAW). */
    val triggerRisk: TriggerRiskResult? = null,
    /** false bila jurnal pemicu hari ini belum diisi (banner di Beranda). */
    val journalFilledToday: Boolean = false,
    val totalSeizureRecords: Int = 0,
    val patientName: String = "",
    val medication: MedicationOverview? = null,
    val errorMessage: String? = null
)

/**
 * Beranda dan Evaluasi urgensi memakai satu alur SPK (BPMN Sub-proses SPK):
 * jurnal pemicu -> Certainty Factor -> SAW (C1 = CF gabungan) -> kategori urgensi.
 */
class DashboardViewModel(
    seizureRepository: SeizureRepository,
    medicationRepository: MedicationRepository,
    userPreferences: UserPreferences,
    private val scheduleRepository: MedicationScheduleRepository,
    private val assessor: DecisionAlgorithm<SawInput, RiskAssessmentResult> = SawUrgencyCalculator(),
    private val cfCalculator: CertaintyFactorCalculator = CertaintyFactorCalculator(),
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault()
) : ViewModel() {

    private val ticker = flow { while (true) { emit(clock()); delay(60_000) } }

    private data class Context(
        val name: String,
        val reminder: ReminderSettings,
        val journal: List<TriggerJournalEntry>,
        val now: Long
    )

    /** Repository (Flow) -> SPK (Dispatchers.Default) -> UiState. UI hanya mengoleksi StateFlow ini. */
    val uiState: StateFlow<DashboardUiState> =
        combine(
            combine(
                seizureRepository.observeAll(),
                medicationRepository.observeAll(),
                scheduleRepository.observeSchedules()
            ) { seizures, logs, schedules -> Triple(seizures, logs, schedules) },
            combine(
                userPreferences.profile, userPreferences.reminderSettings, userPreferences.triggerJournal, ticker
            ) { p, r, j, now -> Context(p.name, r, j, now) }
        ) { data, ctx ->
            val (seizures, logs, schedules) = data
            val overview = MedicationOverviewBuilder.build(schedules, logs, ctx.reminder.ramadan, ctx.now)
            val today = Instant.ofEpochMilli(ctx.now).atZone(zone).toLocalDate()
            val triggerRisk = cfCalculator.evaluate(ctx.journal, today)
            val result = assessor.evaluate(
                SawInput(
                    records = seizures,
                    missedDoses7Days = overview.missed7Days,
                    triggerRisk = triggerRisk,
                    nowMillis = ctx.now
                )
            )
            DashboardUiState(
                isLoading = false,
                assessment = result,
                triggerRisk = triggerRisk,
                journalFilledToday = ctx.journal.any { it.date == today },
                totalSeizureRecords = seizures.size,
                patientName = ctx.name,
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
