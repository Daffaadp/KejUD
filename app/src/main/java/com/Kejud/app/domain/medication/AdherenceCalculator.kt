package com.kejud.app.domain.medication

import com.kejud.app.domain.model.MedicationRecord
import com.kejud.app.domain.model.MedicationSchedule
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class DoseStatus { TAKEN_ON_TIME, TAKEN_LATE, MISSED, UPCOMING }

data class DoseInstance(
    val schedule: MedicationSchedule,
    val date: LocalDate,
    val scheduledMillis: Long,
    val status: DoseStatus,
    val takenAtMillis: Long?
)

/**
 * Menghitung status tiap dosis terjadwal.
 * - Dosis sebelum jadwal dibuat tidak dihitung.
 * - Dosis yang belum lewat (jam + toleransi) berstatus UPCOMING dan tidak masuk penyebut kepatuhan.
 * - Dosis tanpa log setelah toleransi lewat = MISSED.
 */
class AdherenceCalculator(
    private val toleranceMinutes: Int = 60,
    private val zone: ZoneId = ZoneId.systemDefault()
) {
    fun dosesBetween(
        schedules: List<MedicationSchedule>,
        logs: List<MedicationRecord>,
        fromDate: LocalDate,
        toDate: LocalDate,
        nowMillis: Long,
        timeOverride: (MedicationSchedule, LocalDate) -> String = { s, _ -> s.timeHhmm }
    ): List<DoseInstance> {
        val logByKey = logs.filter { it.scheduleId != null && it.scheduledDate != null }
            .associateBy { it.scheduleId to it.scheduledDate }
        val tolMillis = toleranceMinutes * 60_000L
        val result = mutableListOf<DoseInstance>()
        var day = fromDate
        while (!day.isAfter(toDate)) {
            for (s in schedules.filter { it.isEnabled }) {
                val time = runCatching { LocalTime.parse(timeOverride(s, day)) }.getOrNull() ?: continue
                val scheduled = day.atTime(time).atZone(zone).toInstant().toEpochMilli()
                if (scheduled < s.createdAt) continue
                val log = logByKey[s.id to day.toString()]
                val status = when {
                    log != null -> if (log.timestamp <= scheduled + tolMillis) DoseStatus.TAKEN_ON_TIME else DoseStatus.TAKEN_LATE
                    nowMillis <= scheduled + tolMillis -> DoseStatus.UPCOMING
                    else -> DoseStatus.MISSED
                }
                result += DoseInstance(s, day, scheduled, status, log?.timestamp)
            }
            day = day.plusDays(1)
        }
        return result.sortedBy { it.scheduledMillis }
    }

    /** Kepatuhan 0..1 = dosis tepat waktu / dosis jatuh tempo. Tanpa dosis jatuh tempo: null. */
    fun adherence(doses: List<DoseInstance>): Double? {
        val due = doses.filter { it.status != DoseStatus.UPCOMING }
        if (due.isEmpty()) return null
        return due.count { it.status == DoseStatus.TAKEN_ON_TIME }.toDouble() / due.size
    }

    fun missedCount(doses: List<DoseInstance>): Int = doses.count { it.status == DoseStatus.MISSED }

    fun today(nowMillis: Long): LocalDate = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
}
