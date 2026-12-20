package com.kejud.app.domain.spkk

import com.kejud.app.domain.model.SeizureRecord

/**
 * Ringkasan riwayat kejang pada beberapa jendela waktu (7/14/30 hari) yang dipakai
 * Decision Tree dan SAW. Dihitung sekali agar kedua metode memakai angka yang sama.
 */
data class ClinicalSnapshot(
    val nowMillis: Long,
    val count30: Int,
    val prolonged30: Int,
    val prolonged7: Int,
    val count14: Int,
    val sleep14: Int,
    val injury30: Int,
    /** Rata-rata durasi (menit) kejang 30 hari; 0.0 bila tidak ada kejang. */
    val averageDurationMinutes30: Double,
    /** Ada kejang 30 hari dengan pemulihan > 30 menit (kriteria C6). */
    val hasLongRecovery30: Boolean
) {
    companion object {
        const val DAY_MILLIS = 24L * 60 * 60 * 1000
        const val LONG_RECOVERY_MINUTES = 30

        fun from(records: List<SeizureRecord>, nowMillis: Long): ClinicalSnapshot {
            fun within(days: Int) = records.filter {
                it.timestamp in (nowMillis - days * DAY_MILLIS)..nowMillis
            }
            val d30 = within(30)
            val d14 = within(14)
            val d7 = within(7)
            return ClinicalSnapshot(
                nowMillis = nowMillis,
                count30 = d30.size,
                prolonged30 = d30.count { it.isProlonged },
                prolonged7 = d7.count { it.isProlonged },
                count14 = d14.size,
                sleep14 = d14.count { it.occurredDuringSleep },
                injury30 = d30.count { it.hasInjury },
                averageDurationMinutes30 =
                    if (d30.isEmpty()) 0.0 else d30.sumOf { it.durationSeconds }.toDouble() / d30.size / 60.0,
                hasLongRecovery30 = d30.any { it.recoveryMinutes > LONG_RECOVERY_MINUTES }
            )
        }
    }
}
