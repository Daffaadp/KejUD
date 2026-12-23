package com.kejud.app.domain.spkk

import com.kejud.app.domain.model.ConditionLevel
import com.kejud.app.domain.model.FactorContribution
import com.kejud.app.domain.model.RiskAssessmentResult
import com.kejud.app.domain.model.SeizureRecord
import com.kejud.app.domain.model.UrgencyLevel
import kotlin.math.roundToInt

data class SawInput(
    val records: List<SeizureRecord>,
    /** Jumlah dosis obat terlewat dalam 7 hari terakhir (C4). */
    val missedDoses7Days: Int,
    /** Hasil Certainty Factor dari jurnal pemicu 7 hari (C1). null = belum ada jurnal. */
    val triggerRisk: TriggerRiskResult? = null,
    val nowMillis: Long = System.currentTimeMillis()
)

/**
 * Lima kriteria SAW (BPMN Sub-proses SPK, panel D). Semuanya benefit; total bobot = 1,00.
 * Bobot adalah usulan awal yang ditetapkan pakar.
 */
enum class SawCriterion(val code: String, val label: String, val weight: Double) {
    C1("C1", "Risiko pemicu (hasil CF)", 0.30),
    C2("C2", "Frekuensi kejang, 14 hari", 0.25),
    C3("C3", "Bangkitan > 5 menit, 30 hari", 0.20),
    C4("C4", "Dosis obat terlewat, 7 hari", 0.15),
    C5("C5", "Kejadian cedera, 30 hari", 0.10)
}

/**
 * SAW: V = 100 × Σ(w_j × r_j). r_C1 = CF gabungan; kriteria lain memakai tabel konversi pakar (0–1).
 * Aturan pengaman: >= 2 bangkitan > 5 menit dalam 7 hari -> Sangat tinggi apa pun skornya.
 * Keluaran bukan diagnosis, hanya urgensi konsultasi.
 */
class SawUrgencyCalculator(
    private val tree: DecisionTreeClassifier = DecisionTreeClassifier()
) : DecisionAlgorithm<SawInput, RiskAssessmentResult> {

    override fun evaluate(input: SawInput): RiskAssessmentResult {
        val s = ClinicalSnapshot.from(input.records, input.nowMillis)
        val decision = tree.evaluate(s)

        val cf = input.triggerRisk
        val r: Map<SawCriterion, Double> = mapOf(
            SawCriterion.C1 to (cf?.combinedCf ?: 0.0).coerceIn(0.0, 1.0),
            SawCriterion.C2 to frequency(s.count14),
            SawCriterion.C3 to prolonged(s.prolonged30),
            SawCriterion.C4 to missedDoses(input.missedDoses7Days),
            SawCriterion.C5 to injury(s.injury30)
        )

        val rawPoints = SawCriterion.entries.map { 100.0 * it.weight * r.getValue(it) }
        val score = rawPoints.sum()
        val rounded = score.roundToInt()
        val intPoints = largestRemainder(rawPoints, rounded)

        val safety = s.prolonged7 >= 2
        var urgency = categorize(rounded)
        if (safety) urgency = UrgencyLevel.SANGAT_TINGGI

        val details = mapOf(
            SawCriterion.C1 to "Risiko pemicu ${cf?.percent ?: 0}% (analisis CF)",
            SawCriterion.C2 to "${s.count14} kejang dalam 14 hari terakhir",
            SawCriterion.C3 to "${s.prolonged30} bangkitan melebihi 5 menit",
            SawCriterion.C4 to "${input.missedDoses7Days} dosis obat terlewat minggu ini",
            SawCriterion.C5 to "${s.injury30} kejadian cedera tercatat"
        )

        val contributions = SawCriterion.entries
            .mapIndexed { i, c -> FactorContribution(c.code, c.label, details.getValue(c), intPoints[i]) }
            .filter { it.points > 0 }
            .sortedByDescending { it.points }

        return RiskAssessmentResult(
            evaluatedAt = input.nowMillis,
            windowDays = 30,
            conditionLevel = decision.level,
            treeNode = decision.node,
            sawScore = score,
            urgencyLevel = urgency,
            safetyRuleApplied = safety,
            criteriaScores = r.mapKeys { it.key.code },
            contributions = contributions,
            explainableFactors = contributions.map { "${it.detail} (+${it.points})" },
            recommendationText = recommendation(urgency),
            seizureCount14 = s.count14
        )
    }

    companion object {
        /** C3: ada bangkitan > 5 menit dalam 30 hari. */
        fun prolonged(prolonged30: Int) = if (prolonged30 >= 1) 1.0 else 0.0

        /** C2: frekuensi kejang 14 hari. */
        fun frequency(count14: Int) = when {
            count14 <= 0 -> 0.0
            count14 == 1 -> 0.25
            count14 == 2 -> 0.5
            count14 == 3 -> 0.75
            else -> 1.0
        }

        /** C4: dosis terlewat 7 hari. */
        fun missedDoses(missed7: Int) = when {
            missed7 <= 0 -> 0.0
            missed7 == 1 -> 0.5
            missed7 == 2 -> 0.75
            else -> 1.0
        }

        /** C5: kejadian cedera 30 hari. */
        fun injury(injury30: Int) = when {
            injury30 <= 0 -> 0.0
            injury30 == 1 -> 0.5
            else -> 1.0
        }

        fun categorize(roundedScore: Int) = when {
            roundedScore < 25 -> UrgencyLevel.RENDAH
            roundedScore < 50 -> UrgencyLevel.SEDANG
            roundedScore < 75 -> UrgencyLevel.TINGGI
            else -> UrgencyLevel.SANGAT_TINGGI
        }

        /** Pembulatan poin ke bilangan bulat dengan jumlah tepat = [target]. */
        internal fun largestRemainder(raw: List<Double>, target: Int): List<Int> {
            val floors = raw.map { Math.floor(it + 1e-9).toInt() }.toMutableList()
            var missing = target - floors.sum()
            val order = raw.indices.sortedByDescending { raw[it] - floors[it] }
            var i = 0
            while (missing > 0 && order.isNotEmpty()) {
                floors[order[i % order.size]]++; missing--; i++
            }
            return floors
        }

        // TODO(review klinis): teks selain "Tinggi" adalah rancangan sementara.
        fun recommendation(u: UrgencyLevel) = when (u) {
            UrgencyLevel.RENDAH -> "Lanjutkan pencatatan rutin dan minum obat sesuai jadwal."
            UrgencyLevel.SEDANG -> "Pantau gejala dan pertimbangkan konsultasi pada kontrol terjadwal berikutnya."
            UrgencyLevel.TINGGI -> "Disarankan menghubungi dokter dalam 7 hari ke depan. Bawa ringkasan 30 hari saat konsultasi."
            UrgencyLevel.SANGAT_TINGGI -> "Segera hubungi dokter atau fasilitas kesehatan. Bila kejang berlangsung lebih dari 5 menit, hubungi layanan gawat darurat."
        }
    }
}
