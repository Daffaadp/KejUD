package com.kejud.app.domain.model

class SeizureRecord(
    id: Long = 0L,
    timestamp: Long,
    notes: String? = null,
    attachmentUri: String? = null,
    /** Durasi hasil pengukuran pewaktu, dalam detik (desain menampilkan mis. 5 menit 12 detik). */
    val durationSeconds: Int,
    /** Lama pemulihan pasca-bangkitan dalam menit (masukan kriteria C6 SAW). */
    val recoveryMinutes: Int = 0,
    val type: SeizureType = SeizureType.TIDAK_DIKETAHUI,
    /** null = belum diisi; dianggap bukan kejang saat tidur pada perhitungan C4. */
    val activity: SeizureActivity? = null,
    val triggers: List<String> = emptyList(),
    val hasInjury: Boolean = false,
    val lostConsciousness: Boolean = false,
    val missedMedication: Boolean = false,
    val consciousness: ConsciousnessLevel? = null,
    val recordedBy: RecordedBy = RecordedBy.PASIEN_SENDIRI,
    /** Tanda penyerta: lidah tergigit, inkontinensia, otomatisasi. */
    val signs: List<String> = emptyList(),
    /** Kondisi pasca-bangkitan (boleh lebih dari satu). */
    val postIctalStates: List<String> = emptyList(),
    val videoUri: String? = null,
    /** Ditandai untuk masuk ringkasan dokter. */
    val flaggedForDoctor: Boolean = false
) : BaseHealthRecord(id, timestamp, notes, attachmentUri) {

    /** Bangkitan memanjang: lebih dari 5 menit (aturan ambang darurat). */
    val isProlonged: Boolean get() = durationSeconds > PROLONGED_SECONDS

    val occurredDuringSleep: Boolean get() = activity == SeizureActivity.SAAT_TIDUR

    val durationMinutes: Double get() = durationSeconds / 60.0

    override fun toSummaryText(): String {
        val flags = buildList {
            if (isProlonged) add("memanjang")
            if (hasInjury) add("cedera")
            if (lostConsciousness) add("hilang kesadaran")
            if (missedMedication) add("lupa obat")
        }
        val flagText = if (flags.isEmpty()) "" else " (${flags.joinToString(", ")})"
        return "Kejang ${type.label} · ${durationText()}$flagText"
    }

    /** Mis. "5 menit 12 detik". */
    fun durationText(): String {
        val m = durationSeconds / 60
        val s = durationSeconds % 60
        return when {
            m == 0 -> "$s detik"
            s == 0 -> "$m menit"
            else -> "$m menit $s detik"
        }
    }

    override fun validate(): List<String> {
        val errors = super.validate().toMutableList()
        if (durationSeconds <= 0) errors += "Durasi kejang harus lebih dari 0 detik."
        if (durationSeconds > MAX_DURATION_SECONDS) errors += "Durasi tidak wajar (> ${MAX_DURATION_SECONDS / 60} menit)."
        if (recoveryMinutes < 0) errors += "Waktu pemulihan tidak boleh negatif."
        return errors
    }

    companion object {
        /** Ambang darurat 5 menit (kejang dianggap memanjang bila durasinya LEBIH dari ini). */
        const val PROLONGED_SECONDS = 300
        const val MAX_DURATION_SECONDS = 180 * 60
    }
}
