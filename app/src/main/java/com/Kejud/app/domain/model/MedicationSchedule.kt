package com.kejud.app.domain.model

/** Satu waktu minum obat. "2 kali sehari" = dua baris dengan nama sama. */
data class MedicationSchedule(
    val id: Long = 0L,
    val medicationName: String,
    /** Mis. "250 mg". */
    val dosage: String,
    /** Mis. "1 tablet" atau "sesudah makan". */
    val instruction: String = "",
    /** Format HH:mm (24 jam). */
    val timeHhmm: String,
    val isEnabled: Boolean = true,
    val createdAt: Long = 0L
) {
    val displayName: String get() = "$medicationName $dosage".trim()

    fun validate(): List<String> = buildList {
        if (medicationName.isBlank()) add("Nama obat wajib diisi.")
        if (!TIME_REGEX.matches(timeHhmm)) add("Jam harus berformat HH:mm.")
    }

    companion object {
        val TIME_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
    }
}
