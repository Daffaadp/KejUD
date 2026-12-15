package com.kejud.app.domain.model

/** Hasil klasifikasi Decision Tree. */
enum class ConditionLevel(val label: String) {
    RINGAN("Ringan"),
    SEDANG("Sedang"),
    BERAT("Berat")
}

/** Level urgensi konsultasi dokter hasil SAW. */
enum class UrgencyLevel(val label: String) {
    RENDAH("Rendah"),
    SEDANG("Sedang"),
    TINGGI("Tinggi"),
    SANGAT_TINGGI("Sangat Tinggi");

    /** Mengembalikan level yang lebih tinggi antara this dan [other]. */
    fun atLeast(other: UrgencyLevel): UrgencyLevel =
        if (this.ordinal >= other.ordinal) this else other
}

enum class SeizureType(val label: String) {
    TONIK_KLONIK("Tonik-klonik"),
    FOKAL("Fokal"),
    ABSANS("Absans"),
    MIOKLONIK("Mioklonik"),
    LAINNYA("Lainnya")
}
