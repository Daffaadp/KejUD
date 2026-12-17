package com.kejud.app.domain.model

class MedicationRecord(
    id: Long = 0L,
    timestamp: Long,
    notes: String? = null,
    attachmentUri: String? = null,
    val medicationName: String,
    val takenOnTime: Boolean,
    /** Jadwal yang dikonfirmasi (null = catatan manual lama). */
    val scheduleId: Long? = null,
    /** Tanggal dosis terjadwal, format yyyy-MM-dd. */
    val scheduledDate: String? = null
) : BaseHealthRecord(id, timestamp, notes, attachmentUri) {

    override fun toSummaryText(): String {
        val status = if (takenOnTime) "diminum tepat waktu" else "terlambat/terlewat"
        return "Obat $medicationName $status"
    }

    override fun validate(): List<String> {
        val errors = super.validate().toMutableList()
        if (medicationName.isBlank()) errors += "Nama obat wajib diisi."
        return errors
    }
}

/** Tingkat kepatuhan minum obat 0.0–1.0. Tanpa catatan dianggap patuh penuh (1.0). */
fun List<MedicationRecord>.adherenceRate(): Double =
    if (isEmpty()) 1.0 else count { it.takenOnTime }.toDouble() / size
