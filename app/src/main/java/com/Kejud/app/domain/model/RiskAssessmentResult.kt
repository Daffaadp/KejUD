package com.kejud.app.domain.model

/**
 * Hasil gabungan Decision Tree + SAW.
 * Sengaja TIDAK berisi diagnosis; hanya level urgensi dan rekomendasi konsultasi.
 */
data class RiskAssessmentResult(
    val evaluatedAt: Long,
    val windowDays: Int,
    val conditionLevel: ConditionLevel,
    /** Skor SAW 0–100. */
    val sawScore: Double,
    val urgencyLevel: UrgencyLevel,
    /** Skor tiap kriteria (0–1), kunci = nama kriteria. */
    val criteriaScores: Map<String, Double>,
    val explainableFactors: List<String>,
    val recommendationText: String
)
