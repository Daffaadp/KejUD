package com.kejud.app.domain.spkk

import com.kejud.app.domain.model.ConditionLevel
import com.kejud.app.domain.model.FactorContribution
import com.kejud.app.domain.model.PatientProfile
import com.kejud.app.domain.model.RiskAssessmentResult
import com.kejud.app.domain.model.SeizureRecord
import com.kejud.app.domain.model.UrgencyLevel
import kotlin.math.roundToInt

data class SawInput(
    val records: List<SeizureRecord>,
    /** Jumlah dosis obat terlewat dalam 7 hari terakhir (C3). */
    val missedDoses7Days: Int,
    val profile: PatientProfile = PatientProfile(),
    val nowMillis: Long = System.currentTimeMillis()
)

/** Tujuh kriteria SAW (semuanya benefit). Total bobot = 1,00. */
enum class SawCriterion(val code: String, val label: String, val weight: Double) {
    C1("C1", "Bangkitan memanjang", 0.28),
    C2("C2", "Frekuensi kejang", 0.24),
    C3("C3", "Dosis obat terlewat", 0.16),
    C4("C4", "Kejang saat tidur", 0.09),
    C5("C5", "Cedera", 0.08),
    C6("C6", "Pemulihan lambat", 0.08),
    C7("C7", "Profil risiko", 0.07)
}

/**
 * SAW: Skor = 100 x Σ(w_j x r_j). Nilai r_j memakai skala crisp dari dokumen PAIM.
 * Aturan pengaman: >= 2 bangkitan memanjang dalam 7 hari -> Sangat tinggi apa pun skornya.
 * Keluaran bukan diagnosis, hanya urgensi konsultasi.
 */
class SawUrgencyCalculator(
    private val tree: DecisionTreeClassifier = DecisionTreeClassifier()
) : DecisionAlgorithm<SawInput, RiskAssessmentResult> {

    override fun evaluate(input: SawInput): RiskAssessmentResult {
        val s = ClinicalSnapshot.from(input.records, input.nowMillis)
        val decision = tree.evaluate(s)

        val r: Map<SawCriterion, Double> = mapOf(
            SawCriterion.C1 to c1(s.prolonged30),
            SawCriterion.C2 to c2(s.count14),
            SawCriterion.C3 to c3(input.missedDoses7Days),
            SawCriterion.C4 to c4(s.sleep14, s.count14),
            SawCriterion.C5 to c5(s.injury30),
            SawCriterion.C6 to if (s.hasLongRecovery30) 1.0 else 0.0,
            SawCriterion.C7 to c7(input.profile)
        )

        val rawPoints = SawCriterion.entries.map { 100.0 * it.weight * r.getValue(it) }
        val score = rawPoints.sum()
        val rounded = score.roundToInt()
        val intPoints = largestRemainder(rawPoints, rounded)

        val safety = s.prolonged7 >= 2
        var urgency = categorize(rounded)
        if (safety) urgency = UrgencyLevel.SANGAT_TINGGI

        val details = mapOf(
            SawCriterion.C1 to "${s.prolonged30} bangkitan melebihi 5 menit",
            SawCriterion.C2 to "${s.count14} kejang dalam 14 hari terakhir",
            SawCriterion.C3 to "${input.missedDoses7Days} dosis obat terlewat minggu ini",
            SawCriterion.C4 to "${s.sleep14} dari ${s.count14} kejang terjadi saat tidur",
            SawCriterion.C5 to "${s.injury30} kejadian cedera tercatat",
            SawCriterion.C6 to "Pemulihan pasca-bangkitan lebih dari 30 menit",
            SawCriterion.C7 to profileDetail(input.profile)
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
        fun c1(prolonged30: Int) = if (prolonged30 >= 1) 1.0 else 0.0

        fun c2(count14: Int) = when {
            count14 <= 0 -> 0.0
            count14 == 1 -> 0.25
            count14 == 2 -> 0.5
            count14 == 3 -> 0.75
            else -> 1.0
        }

        fun c3(missed7: Int) = when {
            missed7 <= 0 -> 0.0
            missed7 == 1 -> 0.5
            missed7 == 2 -> 0.75
            else -> 1.0
        }

        /** Proporsi kejang saat tidur: 0 -> 0; <= 1/3 -> 0,33; <= 2/3 -> 0,67; > 2/3 -> 1. */
        fun c4(sleep: Int, total: Int) = when {
            total <= 0 || sleep <= 0 -> 0.0
            sleep * 3 <= total -> 0.33
            sleep * 3 <= total * 2 -> 0.67
            else -> 1.0
        }

        fun c5(injury30: Int) = when {
            injury30 <= 0 -> 0.0
            injury30 == 1 -> 0.5
            else -> 1.0
        }

        /** 0,5 untuk tiap kondisi: tinggal sendiri; >= 3 jenis OAE. */
        fun c7(p: PatientProfile): Double =
            (if (p.livesAlone) 0.5 else 0.0) + (if (p.medicationTypeCount >= 3) 0.5 else 0.0)

        fun categorize(roundedScore: Int) = when {
            roundedScore < 25 -> UrgencyLevel.RENDAH
            roundedScore < 50 -> UrgencyLevel.SEDANG
            roundedScore < 75 -> UrgencyLevel.TINGGI
            else -> UrgencyLevel.SANGAT_TINGGI
        }

        private fun profileDetail(p: PatientProfile) = buildList {
            if (p.livesAlone) add("tinggal sendiri")
            if (p.medicationTypeCount >= 3) add("${p.medicationTypeCount} jenis obat antiepilepsi atau lebih")
        }.joinToString(", ").ifEmpty { "Tidak ada faktor profil risiko" }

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
