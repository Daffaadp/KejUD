package com.kejud.app.domain.model

/** Hasil klasifikasi Decision Tree. */
enum class ConditionLevel(val label: String) {
    RINGAN("Ringan"),
    SEDANG("Sedang"),
    BERAT("Berat")
}

/** Kategori urgensi konsultasi dokter hasil SAW. */
enum class UrgencyLevel(val label: String) {
    RENDAH("Rendah"),
    SEDANG("Sedang"),
    TINGGI("Tinggi"),
    SANGAT_TINGGI("Sangat tinggi");

    /** Mengembalikan level yang lebih tinggi antara this dan [other]. */
    fun atLeast(other: UrgencyLevel): UrgencyLevel =
        if (this.ordinal >= other.ordinal) this else other
}

/** Aktivitas saat bangkitan (masukan kriteria C4 SAW). */
enum class SeizureActivity(val label: String) {
    SAAT_TIDUR("Saat tidur"),
    SAAT_TERJAGA("Saat terjaga")
}

/** Jenis kejang menurut klasifikasi ILAE 2017. TIDAK_DIKETAHUI dipakai untuk catatan yang belum dilengkapi. */
enum class SeizureType(val label: String) {
    FOKAL_SADAR("Fokal sadar"),
    FOKAL_GANGGUAN_KESADARAN("Fokal dengan gangguan kesadaran"),
    FOKAL_KE_TONIK_KLONIK_BILATERAL("Fokal menjadi tonik-klonik bilateral"),
    TONIK_KLONIK_UMUM("Tonik-klonik umum"),
    LENA("Lena"),
    MIOKLONIK("Mioklonik"),
    TONIK("Tonik"),
    ATONIK("Atonik"),
    KLONIK("Klonik"),
    TIDAK_DIKETAHUI("Tidak diketahui")
}

/** Tingkat kesadaran saat bangkitan (form langkah 1). */
enum class ConsciousnessLevel(val label: String) {
    SADAR_PENUH("Sadar penuh"),
    TERGANGGU("Terganggu"),
    HILANG("Hilang")
}

/** Siapa yang mencatat kejadian: pasien sering tidak menyadari kejangnya sendiri. */
enum class RecordedBy(val label: String) {
    PASIEN_SENDIRI("Pasien sendiri"),
    PENDAMPING("Pendamping")
}

/** Pilihan isian form (teks dari desain Figma). */
object SeizureOptions {
    val TRIGGERS = listOf("Kurang tidur", "Lupa obat", "Kelelahan", "Stres", "Hormonal", "Demam", "Lainnya")
    val SIGNS = listOf("Lidah tergigit", "Inkontinensia", "Otomatisasi")
    val POST_ICTAL = listOf("Bingung", "Langsung sadar", "Nyeri kepala", "Tertidur")
}
