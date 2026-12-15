package com.kejud.app.domain.spkk

import com.kejud.app.domain.model.ConditionLevel
import com.kejud.app.domain.model.RiskAssessmentResult
import com.kejud.app.domain.model.SeizureRecord
import com.kejud.app.domain.model.UrgencyLevel

/** Input SAW: riwayat kejang + tingkat kepatuhan obat pada jendela waktu tertentu. */
data class SawInput(
    val records: List<SeizureRecord>,
    val medicationAdherence: Double,
    val windowDays: Int = 30,
    val nowMillis: Long = System.currentTimeMillis()
)

/**
 * Simple Additive Weighting: skor urgensi 0–100 dari 5 kriteria berbobot
 * (Frekuensi 35%, Durasi 25%, Recovery 15%, Cedera 15%, Kepatuhan Obat 10%).
 * Semua kriteria bertipe benefit terhadap urgensi (nilai tinggi = lebih mendesak).
 */
class SawUrgencyCalculator(
    private val classifier: DecisionAlgorithm<SeizureStats, ConditionLevel> = DecisionTreeClassifier()
) : DecisionAlgorithm<SawInput, RiskAssessmentResult> {

    override fun evaluate(input: SawInput): RiskAssessmentResult {
        val stats = SeizureStats.from(input.records, input.windowDays, input.nowMillis)
        val condition = classifier.evaluate(stats)
        val adherence = input.medicationAdherence.coerceIn(0.0, 1.0)

        val criteria: Map<String, Double> = mapOf(
            FREQUENCY to (stats.countPer30Days / FREQUENCY_CAP).coerceIn(0.0, 1.0),
            DURATION to (stats.averageDurationMinutes / DURATION_CAP_MINUTES).coerceIn(0.0, 1.0),
            RECOVERY to (stats.averageRecoveryMinutes / RECOVERY_CAP_MINUTES).coerceIn(0.0, 1.0),
            INJURY to stats.injuryRatio.coerceIn(0.0, 1.0),
            ADHERENCE to (1.0 - adherence)
        )

        val score = WEIGHTS.entries.sumOf { (name, weight) -> weight * (criteria[name] ?: 0.0) } * 100.0

        val baseUrgency = urgencyFor(score)
        // Kondisi berat tidak boleh berurgensi di bawah Tinggi.
        val urgency = if (condition == ConditionLevel.BERAT) baseUrgency.atLeast(UrgencyLevel.TINGGI) else baseUrgency

        return RiskAssessmentResult(
            evaluatedAt = input.nowMillis,
            windowDays = input.windowDays,
            conditionLevel = condition,
            sawScore = score,
            urgencyLevel = urgency,
            criteriaScores = criteria,
            explainableFactors = explain(stats, criteria, adherence),
            recommendationText = recommend(urgency)
        )
    }

    private fun urgencyFor(score: Double): UrgencyLevel = when {
        score < 25.0 -> UrgencyLevel.RENDAH
        score < 50.0 -> UrgencyLevel.SEDANG
        score < 75.0 -> UrgencyLevel.TINGGI
        else -> UrgencyLevel.SANGAT_TINGGI
    }

    private fun explain(stats: SeizureStats, criteria: Map<String, Double>, adherence: Double): List<String> {
        if (stats.count == 0) {
            return listOf("Tidak ada kejang tercatat dalam ${stats.windowDays} hari terakhir.")
        }
        return buildList {
            if ((criteria[FREQUENCY] ?: 0.0) >= FACTOR_THRESHOLD) {
                add("Frekuensi kejang tinggi: ${stats.count} kejadian dalam ${stats.windowDays} hari.")
            }
            if ((criteria[DURATION] ?: 0.0) >= FACTOR_THRESHOLD) {
                add("Durasi rata-rata cukup panjang: %.1f menit.".format(stats.averageDurationMinutes))
            }
            if ((criteria[RECOVERY] ?: 0.0) >= FACTOR_THRESHOLD) {
                add("Waktu pemulihan rata-rata lama: %.0f menit.".format(stats.averageRecoveryMinutes))
            }
            if (stats.injuryCount > 0) {
                add("${stats.injuryCount} kejang disertai cedera.")
            }
            if ((criteria[ADHERENCE] ?: 0.0) >= FACTOR_THRESHOLD) {
                add("Kepatuhan minum obat rendah: %.0f%%.".format(adherence * 100))
            }
            if (isEmpty()) add("Tidak ada faktor risiko menonjol pada periode ini.")
        }
    }

    private fun recommend(urgency: UrgencyLevel): String = when (urgency) {
        UrgencyLevel.RENDAH -> "Lanjutkan pencatatan rutin dan jadwal obat. Bahas catatan pada kontrol berkala."
        UrgencyLevel.SEDANG -> "Pertimbangkan membahas catatan ini pada jadwal kontrol dokter berikutnya."
        UrgencyLevel.TINGGI -> "Disarankan evaluasi medis lebih lanjut. Hubungi dokter atau fasilitas kesehatan rujukan."
        UrgencyLevel.SANGAT_TINGGI -> "Segera konsultasi dengan dokter / RS rujukan. Pada keadaan gawat darurat, hubungi layanan medis."
    }

    companion object {
        const val FREQUENCY = "Frekuensi"
        const val DURATION = "Durasi"
        const val RECOVERY = "Recovery Time"
        const val INJURY = "Cedera"
        const val ADHERENCE = "Kepatuhan Obat"

        /** Bobot kriteria; total = 1.0. */
        val WEIGHTS: Map<String, Double> = linkedMapOf(
            FREQUENCY to 0.35,
            DURATION to 0.25,
            RECOVERY to 0.15,
            INJURY to 0.15,
            ADHERENCE to 0.10
        )

        const val FREQUENCY_CAP = 15.0          // kejang / 30 hari
        const val DURATION_CAP_MINUTES = 5.0
        const val RECOVERY_CAP_MINUTES = 60.0
        private const val FACTOR_THRESHOLD = 0.5
    }
}
