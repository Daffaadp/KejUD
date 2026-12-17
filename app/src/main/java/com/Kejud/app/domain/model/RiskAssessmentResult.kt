package com.kejud.app.domain.model

/** Satu baris pada daftar alasan "Mengapa skornya N". Jumlah [points] seluruh baris = skor total (dibulatkan). */
data class FactorContribution(
    val code: String,
    val label: String,
    /** Kalimat siap tampil, mis. "3 kejang dalam 14 hari terakhir". */
    val detail: String,
    val points: Int
)

/**
 * Hasil gabungan aturan ambang + Decision Tree + SAW.
 * Sengaja TIDAK berisi diagnosis; hanya tingkat urgensi dan rekomendasi konsultasi.
 */
data class RiskAssessmentResult(
    val evaluatedAt: Long,
    val windowDays: Int,
    val conditionLevel: ConditionLevel,
    /** Simpul Decision Tree yang menghasilkan keputusan (N1..N6). */
    val treeNode: String,
    /** Skor SAW 0–100 (belum dibulatkan). */
    val sawScore: Double,
    val urgencyLevel: UrgencyLevel,
    /** true bila aturan pengaman (>= 2 bangkitan memanjang dalam 7 hari) memaksa kategori Sangat tinggi. */
    val safetyRuleApplied: Boolean,
    /** Nilai crisp r (0–1) tiap kriteria, kunci = kode C1..C7. */
    val criteriaScores: Map<String, Double>,
    /** Kontribusi tidak-nol, diurutkan menurun menurut poin. */
    val contributions: List<FactorContribution>,
    val explainableFactors: List<String>,
    val recommendationText: String,
    /** Jumlah kejang 14 hari terakhir (untuk ringkasan di Beranda). */
    val seizureCount14: Int = 0
)
