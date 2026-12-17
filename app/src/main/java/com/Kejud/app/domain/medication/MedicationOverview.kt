package com.kejud.app.domain.medication

import com.kejud.app.domain.model.MedicationRecord
import com.kejud.app.domain.model.MedicationSchedule
import java.time.DayOfWeek
import java.time.LocalDate

enum class DayStatus { GOOD, BAD, NONE }

data class MedicationOverview(
    val today: LocalDate,
    val todayDoses: List<DoseInstance>,
    /** Kepatuhan 30 hari, 0..1; null bila belum ada dosis jatuh tempo. */
    val adherence30: Double?,
    /** Dosis terlewat 7 hari terakhir (masukan C3 SAW). */
    val missed7Days: Int,
    /** Senin..Minggu minggu ini. */
    val week: List<DayStatus>
)

object MedicationOverviewBuilder {
    const val TOLERANCE_MINUTES = 60

    fun build(
        schedules: List<MedicationSchedule>,
        logs: List<MedicationRecord>,
        ramadan: RamadanSettings,
        nowMillis: Long,
        calculator: AdherenceCalculator = AdherenceCalculator(TOLERANCE_MINUTES)
    ): MedicationOverview {
        val today = calculator.today(nowMillis)
        val timeFn = { s: MedicationSchedule, d: LocalDate -> RamadanScheduleShifter.effectiveTime(s, ramadan, d) }

        val last30 = calculator.dosesBetween(schedules, logs, today.minusDays(29), today, nowMillis, timeFn)
        val last7 = last30.filter { !it.date.isBefore(today.minusDays(6)) }
        val todayDoses = last30.filter { it.date == today }

        val monday = today.with(DayOfWeek.MONDAY)
        val weekDoses = calculator.dosesBetween(schedules, logs, monday, monday.plusDays(6), nowMillis, timeFn)
        val week = (0..6).map { i ->
            val day = monday.plusDays(i.toLong())
            val doses = weekDoses.filter { it.date == day && it.status != DoseStatus.UPCOMING }
            when {
                day.isAfter(today) || doses.isEmpty() -> DayStatus.NONE
                doses.any { it.status == DoseStatus.MISSED } -> DayStatus.BAD
                else -> DayStatus.GOOD
            }
        }
        return MedicationOverview(
            today = today,
            todayDoses = todayDoses,
            adherence30 = calculator.adherence(last30),
            missed7Days = calculator.missedCount(last7),
            week = week
        )
    }

    fun isOnTime(dose: DoseInstance, nowMillis: Long): Boolean =
        nowMillis <= dose.scheduledMillis + TOLERANCE_MINUTES * 60_000L
}
