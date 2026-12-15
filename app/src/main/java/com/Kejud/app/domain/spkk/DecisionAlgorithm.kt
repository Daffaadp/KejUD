package com.kejud.app.domain.spkk

/**
 * Kontrak seragam untuk mesin pengambilan keputusan SPKK.
 * Implementasi: [DecisionTreeClassifier], [SawUrgencyCalculator], [TopsisHospitalRanker].
 */
interface DecisionAlgorithm<I, O> {
    fun evaluate(input: I): O
}
