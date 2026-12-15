package com.kejud.app.domain.spkk

import com.kejud.app.domain.model.ConditionLevel

/**
 * Decision Tree berbasis aturan untuk mengklasifikasikan kondisi (Ringan/Sedang/Berat).
 *
 * Ambang mengacu pada praktik umum (kejang > 5 menit dianggap darurat), namun HANYA
 * dipakai sebagai alat bantu pemantauan, bukan diagnosis.
 */
class DecisionTreeClassifier : DecisionAlgorithm<SeizureStats, ConditionLevel> {

    override fun evaluate(input: SeizureStats): ConditionLevel = classify(input)

    fun classify(stats: SeizureStats): ConditionLevel {
        if (stats.count == 0) return ConditionLevel.RINGAN

        return when {
            // Cabang 1: durasi sangat panjang -> berat
            stats.maxDurationMinutes >= LONG_SEIZURE_MINUTES -> ConditionLevel.BERAT
            // Cabang 2: sering atau disertai cedera + durasi sedang -> berat
            stats.countPer30Days >= SEVERE_FREQUENCY_PER_30D -> ConditionLevel.BERAT
            stats.injuryCount > 0 && stats.maxDurationMinutes >= MEDIUM_SEIZURE_MINUTES -> ConditionLevel.BERAT
            // Cabang 3: sedang
            stats.countPer30Days >= MODERATE_FREQUENCY_PER_30D -> ConditionLevel.SEDANG
            stats.averageDurationMinutes >= MODERATE_AVG_DURATION -> ConditionLevel.SEDANG
            stats.injuryCount > 0 || stats.lostConsciousnessCount > 0 -> ConditionLevel.SEDANG
            // Cabang 4: sisanya ringan
            else -> ConditionLevel.RINGAN
        }
    }

    companion object {
        const val LONG_SEIZURE_MINUTES = 5
        const val MEDIUM_SEIZURE_MINUTES = 3
        const val SEVERE_FREQUENCY_PER_30D = 8.0
        const val MODERATE_FREQUENCY_PER_30D = 4.0
        const val MODERATE_AVG_DURATION = 2.0
    }
}
