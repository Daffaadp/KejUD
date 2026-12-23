package com.kejud.app

import com.kejud.app.data.prefs.UserPreferences
import com.kejud.app.domain.model.SeizureRecord
import com.kejud.app.domain.model.UrgencyLevel
import com.kejud.app.domain.spkk.BeliefLevel
import com.kejud.app.domain.spkk.CertaintyFactorCalculator
import com.kejud.app.domain.spkk.SawCriterion
import com.kejud.app.domain.spkk.SawInput
import com.kejud.app.domain.spkk.SawUrgencyCalculator
import com.kejud.app.domain.spkk.TriggerFactor
import com.kejud.app.domain.spkk.TriggerJournalEntry
import com.kejud.app.domain.spkk.TriggerRiskCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Mengunci contoh perhitungan di BPMN Sub-proses SPK (panel C) dan layar Figma HasilEvaluasi. */
class SpkCertaintyFactorSawTest {

    private val today = LocalDate.of(2025, 12, 9)
    private val day = 24L * 60 * 60 * 1000
    private val now = 1_765_000_000_000L

    @Test
    fun `contoh panel C - kurang tidur cukup dan stres sedikit menghasilkan 60 persen sedang`() {
        val journal = listOf(
            TriggerJournalEntry(today, mapOf(TriggerFactor.SLEEP_DEPRIVATION to BeliefLevel.MODERATE)),
            TriggerJournalEntry(today.minusDays(2), mapOf(TriggerFactor.STRESS to BeliefLevel.SLIGHT))
        )
        val r = CertaintyFactorCalculator().evaluate(journal, today)

        assertEquals(0.48, r.contributions[0].cf, 1e-9)
        assertEquals(0.24, r.contributions[1].cf, 1e-9)
        assertEquals(0.6048, r.combinedCf, 1e-9) // 0,48 + 0,24 × (1 − 0,48)
        assertEquals(60, r.percent)
        assertEquals(TriggerRiskCategory.SEDANG, r.category)
        assertEquals(TriggerFactor.SLEEP_DEPRIVATION, r.dominant)
        assertEquals(2, r.daysRecorded)
    }

    @Test
    fun `jurnal di luar jendela 7 hari diabaikan dan tingkat tertinggi dipakai`() {
        val journal = listOf(
            TriggerJournalEntry(today.minusDays(7), mapOf(TriggerFactor.ALCOHOL to BeliefLevel.VERY_SEVERE)),
            TriggerJournalEntry(today.minusDays(1), mapOf(TriggerFactor.FEVER to BeliefLevel.SLIGHT)),
            TriggerJournalEntry(today.minusDays(3), mapOf(TriggerFactor.FEVER to BeliefLevel.SEVERE))
        )
        val r = CertaintyFactorCalculator().evaluate(journal, today)
        assertEquals(listOf(TriggerFactor.FEVER), r.contributions.map { it.factor })
        assertEquals(BeliefLevel.SEVERE, r.contributions.single().belief)
    }

    @Test
    fun `penggabungan CF tidak bergantung urutan`() {
        val a = CertaintyFactorCalculator.combine(listOf(0.48, 0.24, 0.3))
        val b = CertaintyFactorCalculator.combine(listOf(0.3, 0.48, 0.24))
        assertEquals(a, b, 1e-12)
    }

    @Test
    fun `kategori risiko pemicu mengikuti batas 40 dan 70`() {
        assertEquals(TriggerRiskCategory.RENDAH, TriggerRiskCategory.of(39))
        assertEquals(TriggerRiskCategory.SEDANG, TriggerRiskCategory.of(40))
        assertEquals(TriggerRiskCategory.SEDANG, TriggerRiskCategory.of(69))
        assertEquals(TriggerRiskCategory.TINGGI, TriggerRiskCategory.of(70))
    }

    @Test
    fun `bobot SAW lima kriteria berjumlah satu`() {
        assertEquals(1.0, SawCriterion.entries.sumOf { it.weight }, 1e-9)
        assertEquals(5, SawCriterion.entries.size)
    }

    @Test
    fun `contoh Figma HasilEvaluasi menghasilkan skor 73 kategori tinggi`() {
        val cf = CertaintyFactorCalculator().evaluate(
            listOf(
                TriggerJournalEntry(today, mapOf(TriggerFactor.SLEEP_DEPRIVATION to BeliefLevel.MODERATE)),
                TriggerJournalEntry(today.minusDays(1), mapOf(TriggerFactor.STRESS to BeliefLevel.SLIGHT))
            ),
            today
        )
        val records = listOf(
            SeizureRecord(id = 1, timestamp = now - 2 * day, durationSeconds = 312, hasInjury = true),
            SeizureRecord(id = 2, timestamp = now - 5 * day, durationSeconds = 65),
            SeizureRecord(id = 3, timestamp = now - 8 * day, durationSeconds = 22)
        )
        val r = SawUrgencyCalculator().evaluate(SawInput(records, missedDoses7Days = 2, triggerRisk = cf, nowMillis = now))

        assertEquals(73, Math.round(r.sawScore).toInt())
        assertEquals(UrgencyLevel.TINGGI, r.urgencyLevel)
        assertFalse(r.safetyRuleApplied)
        // Poin per kriteria seperti di Figma: +20, +19, +18, +11, +5.
        assertEquals(listOf(20, 19, 18, 11, 5), r.contributions.map { it.points })
        assertEquals(listOf("C3", "C2", "C1", "C4", "C5"), r.contributions.map { it.code })
    }

    @Test
    fun `aturan pengaman dua bangkitan lebih dari 5 menit dalam 7 hari memaksa sangat tinggi`() {
        val records = listOf(
            SeizureRecord(id = 1, timestamp = now - 1 * day, durationSeconds = 400),
            SeizureRecord(id = 2, timestamp = now - 3 * day, durationSeconds = 360)
        )
        val r = SawUrgencyCalculator().evaluate(SawInput(records, missedDoses7Days = 0, nowMillis = now))
        assertTrue(r.safetyRuleApplied)
        assertEquals(UrgencyLevel.SANGAT_TINGGI, r.urgencyLevel)
    }

    @Test
    fun `jurnal pemicu tersimpan dan terbaca ulang tanpa kehilangan isi`() {
        val entries = listOf(
            TriggerJournalEntry(today, mapOf(TriggerFactor.STRESS to BeliefLevel.SEVERE, TriggerFactor.FEVER to BeliefLevel.SLIGHT)),
            TriggerJournalEntry(today.minusDays(1), emptyMap())
        )
        val decoded = UserPreferences.decodeJournal(UserPreferences.encodeJournal(entries))
        assertEquals(entries.sortedBy { it.date }, decoded)
        assertTrue(UserPreferences.decodeJournal("rusak|X=Y\n2025-12-01|STRESS=TIDAK_ADA").single().levels.isEmpty())
    }
}
