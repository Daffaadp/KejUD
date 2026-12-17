package com.kejud.app.domain.spkk

import com.kejud.app.domain.model.SeizureRecord

/** Agregat kejang pada satu jendela waktu; input untuk Decision Tree dan SAW. */
data class SeizureStats(
    val windowDays: Int,
    val count: Int,
    val averageDurationMinutes: Double,
    val maxDurationMinutes: Double,
    val averageRecoveryMinutes: Double,
    val injuryCount: Int,
    val lostConsciousnessCount: Int
) {
    val injuryRatio: Double get() = if (count == 0) 0.0 else injuryCount.toDouble() / count

    /** Frekuensi dinormalkan ke per 30 hari agar jendela 7 dan 30 hari sebanding. */
    val countPer30Days: Double get() = if (windowDays <= 0) 0.0 else count * 30.0 / windowDays

    companion object {
        const val DAY_MILLIS = 24L * 60 * 60 * 1000

        fun from(records: List<SeizureRecord>, windowDays: Int, nowMillis: Long): SeizureStats {
            val from = nowMillis - windowDays * DAY_MILLIS
            val inWindow = records.filter { it.timestamp in from..nowMillis }
            if (inWindow.isEmpty()) {
                return SeizureStats(windowDays, 0, 0.0, 0.0, 0.0, 0, 0)
            }
            return SeizureStats(
                windowDays = windowDays,
                count = inWindow.size,
                averageDurationMinutes = inWindow.map { it.durationMinutes }.average(),
                maxDurationMinutes = inWindow.maxOf { it.durationMinutes },
                averageRecoveryMinutes = inWindow.map { it.recoveryMinutes.toDouble() }.average(),
                injuryCount = inWindow.count { it.hasInjury },
                lostConsciousnessCount = inWindow.count { it.lostConsciousness }
            )
        }
    }
}
