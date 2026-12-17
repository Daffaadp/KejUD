package com.kejud.app.domain.model

class SeizureRecord(
    id: Long = 0L,
    timestamp: Long,
    notes: String? = null,
    attachmentUri: String? = null,
    val durationSeconds: Int = 0,
    val durationMinutes: Int = if (durationSeconds > 0) (durationSeconds + 59) / 60 else 0,
    val recoveryMinutes: Int = 0,
    val type: SeizureType = SeizureType.LAINNYA,
    val activity: SeizureActivity? = null,
    val triggers: List<String> = emptyList(),
    val hasInjury: Boolean = false,
    val lostConsciousness: Boolean = false,
    val missedMedication: Boolean = false
) : BaseHealthRecord(id, timestamp, notes, attachmentUri) {

    override fun toSummaryText(): String {
        val flags = buildList {
            if (hasInjury) add("cedera")
            if (lostConsciousness) add("hilang kesadaran")
            if (missedMedication) add("lupa obat")
        }
        val flagText = if (flags.isEmpty()) "" else " (${flags.joinToString(", ")})"
        return "Kejang ${type.label} · ${if (durationSeconds > 0) "$durationSeconds detik" else "$durationMinutes menit"}$flagText"
    }

    override fun validate(): List<String> {
        val errors = super.validate().toMutableList()
        if (durationSeconds <= 0 && durationMinutes <= 0) errors += "Durasi kejang harus lebih dari 0."
        if (durationMinutes > MAX_DURATION_MINUTES) errors += "Durasi tidak wajar (> $MAX_DURATION_MINUTES menit)."
        if (recoveryMinutes < 0) errors += "Waktu pemulihan tidak boleh negatif."
        return errors
    }

    companion object {
        const val MAX_DURATION_MINUTES = 180
    }
}
