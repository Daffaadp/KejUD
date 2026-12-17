package com.kejud.app.domain.spkk

import com.kejud.app.domain.model.ConditionLevel

data class TreeDecision(
    val level: ConditionLevel,
    /** Simpul daun N1..N6 sesuai dokumen perancangan PAIM. */
    val node: String,
    val reason: String
)

/**
 * Decision Tree klasifikasi kondisi (riwayat 30 hari):
 *  N1 bangkitan memanjang (> 5 menit)            -> Berat
 *  N2 frekuensi >= 4 dan ada cedera               -> Berat
 *  N3 frekuensi >= 4 tanpa cedera                 -> Sedang
 *  N4 frekuensi 2-3, rata-rata durasi >= 2 menit  -> Sedang
 *  N5 frekuensi 2-3, rata-rata durasi < 2 menit   -> Ringan
 *  N6 frekuensi <= 1                              -> Ringan
 * Ambang adalah nilai awal rancangan; perlu divalidasi dokter spesialis saraf.
 */
class DecisionTreeClassifier : DecisionAlgorithm<ClinicalSnapshot, TreeDecision> {

    override fun evaluate(input: ClinicalSnapshot): TreeDecision = with(input) {
        when {
            prolonged30 > 0 ->
                TreeDecision(ConditionLevel.BERAT, "N1", "Ada bangkitan memanjang (> 5 menit)")
            count30 >= 4 && injury30 > 0 ->
                TreeDecision(ConditionLevel.BERAT, "N2", "Frekuensi tinggi disertai cedera")
            count30 >= 4 ->
                TreeDecision(ConditionLevel.SEDANG, "N3", "Frekuensi tinggi tanpa cedera")
            count30 >= 2 && averageDurationMinutes30 >= 2.0 ->
                TreeDecision(ConditionLevel.SEDANG, "N4", "Frekuensi 2-3 dengan durasi rata-rata >= 2 menit")
            count30 >= 2 ->
                TreeDecision(ConditionLevel.RINGAN, "N5", "Frekuensi 2-3 dengan durasi rata-rata < 2 menit")
            else ->
                TreeDecision(ConditionLevel.RINGAN, "N6", "Frekuensi rendah (0-1)")
        }
    }

    fun classify(snapshot: ClinicalSnapshot): ConditionLevel = evaluate(snapshot).level
}
