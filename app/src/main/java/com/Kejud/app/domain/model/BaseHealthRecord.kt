package com.kejud.app.domain.model

/**
 * Base class untuk semua catatan kesehatan (kejang, obat).
 *
 * Alasan hierarki: properti umum (id, timestamp, notes, attachmentUri) dan perilaku
 * polimorfik ([toSummaryText], [validate]) dipakai bersama sehingga layar riwayat bisa
 * menampilkan `List<BaseHealthRecord>` tanpa duplikasi kode.
 */
abstract class BaseHealthRecord(
    val id: Long,
    val timestamp: Long,
    val notes: String?,
    val attachmentUri: String?
) {
    /** Ringkasan satu baris untuk ditampilkan di timeline. */
    abstract fun toSummaryText(): String

    /** Daftar pesan galat validasi; kosong berarti valid. */
    open fun validate(): List<String> {
        val errors = mutableListOf<String>()
        if (timestamp <= 0L) errors += "Waktu kejadian tidak valid."
        return errors
    }

    val isValid: Boolean get() = validate().isEmpty()
}
