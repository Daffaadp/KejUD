package com.kejud.app.ui.preview

import com.kejud.app.domain.medication.DoseInstance
import com.kejud.app.domain.medication.DoseStatus
import com.kejud.app.domain.medication.MedicationOverview
import com.kejud.app.domain.model.MedicationSchedule
import com.kejud.app.domain.model.RecordedBy
import com.kejud.app.domain.model.SeizureActivity
import com.kejud.app.domain.model.SeizureRecord
import com.kejud.app.domain.model.SeizureType
import com.kejud.app.domain.spkk.BeliefLevel
import com.kejud.app.domain.spkk.CertaintyFactorCalculator
import com.kejud.app.domain.spkk.SawInput
import com.kejud.app.domain.spkk.SawUrgencyCalculator
import com.kejud.app.domain.spkk.TriggerFactor
import com.kejud.app.domain.spkk.TriggerJournalEntry
import com.kejud.app.ui.screens.DashboardUiState
import java.time.LocalDate
import java.time.ZoneId

/**
 * Data contoh untuk @Preview. Angkanya mereproduksi contoh di Figma dan BPMN:
 * CF 0,8 × 0,6 dan 0,6 × 0,4 -> 60 % (Sedang); SAW 20 + 19 + 18 + 11 + 5 = 73 (Tinggi).
 */
internal object PreviewSamples {
    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")
    val today: LocalDate = LocalDate.of(2025, 12, 9)
    private val now: Long = today.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
    private const val DAY = 24L * 60 * 60 * 1000

    val journal: List<TriggerJournalEntry> = listOf(
        TriggerJournalEntry(today.minusDays(1), mapOf(TriggerFactor.SLEEP_DEPRIVATION to BeliefLevel.MODERATE)),
        TriggerJournalEntry(today.minusDays(3), mapOf(TriggerFactor.STRESS to BeliefLevel.SLIGHT)),
        TriggerJournalEntry(today.minusDays(4), emptyMap()),
        TriggerJournalEntry(today.minusDays(5), emptyMap()),
        TriggerJournalEntry(today.minusDays(6), emptyMap())
    )

    val seizures: List<SeizureRecord> = listOf(
        SeizureRecord(
            id = 1, timestamp = now - 2 * DAY, durationSeconds = 312, type = SeizureType.TONIK_KLONIK_UMUM,
            activity = SeizureActivity.SAAT_TIDUR, triggers = listOf("Lupa obat"), hasInjury = true,
            recordedBy = RecordedBy.PENDAMPING
        ),
        SeizureRecord(
            id = 2, timestamp = now - 5 * DAY, durationSeconds = 65, type = SeizureType.FOKAL_GANGGUAN_KESADARAN,
            activity = SeizureActivity.SAAT_TERJAGA, triggers = listOf("Stres")
        ),
        SeizureRecord(
            id = 3, timestamp = now - 8 * DAY, durationSeconds = 22, type = SeizureType.MIOKLONIK,
            activity = SeizureActivity.SAAT_TERJAGA, triggers = listOf("Kurang tidur")
        ),
        SeizureRecord(
            id = 4, timestamp = now - 21 * DAY, durationSeconds = 160, type = SeizureType.TONIK_KLONIK_UMUM,
            activity = SeizureActivity.SAAT_TIDUR, triggers = listOf("Kelelahan"), recordedBy = RecordedBy.PENDAMPING
        )
    )

    private val morning = MedicationSchedule(1, "Asam valproat", "250 mg", timeHhmm = "07:00")
    private val evening = MedicationSchedule(2, "Asam valproat", "250 mg", timeHhmm = "19:00")

    val medication = MedicationOverview(
        today = today,
        todayDoses = listOf(
            DoseInstance(morning, today, today.atTime(7, 0).atZone(zone).toInstant().toEpochMilli(), DoseStatus.TAKEN_ON_TIME, now),
            DoseInstance(evening, today, today.atTime(19, 0).atZone(zone).toInstant().toEpochMilli(), DoseStatus.UPCOMING, null)
        ),
        adherence30 = 0.9,
        missed7Days = 2,
        week = emptyList()
    )

    val triggerRisk = CertaintyFactorCalculator().evaluate(journal, today)

    val assessment = SawUrgencyCalculator().evaluate(
        SawInput(records = seizures, missedDoses7Days = 2, triggerRisk = triggerRisk, nowMillis = now)
    )

    val dashboard = DashboardUiState(
        isLoading = false,
        assessment = assessment,
        triggerRisk = triggerRisk,
        journalFilledToday = false,
        totalSeizureRecords = seizures.size,
        patientName = "Rina",
        medication = medication
    )
}
