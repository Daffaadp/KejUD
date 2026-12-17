package com.kejud.app.domain.medication

import com.kejud.app.domain.model.MedicationSchedule
import java.time.LocalDate

data class RamadanSettings(
    val enabled: Boolean = false,
    val sahurHhmm: String = "04:10",
    val iftarHhmm: String = "18:40",
    /** yyyy-MM-dd, diisi pengguna (tanggal Ramadan tidak di-hardcode). Kosong = tanpa batas. */
    val startDate: String = "",
    val endDate: String = ""
)

/**
 * Memindahkan jadwal ke waktu sahur/berbuka selama Ramadan aktif.
 * Dosis sebelum 12:00 -> sahur; selainnya -> setelah berbuka. Setelah tanggal selesai, jam asli berlaku lagi.
 */
object RamadanScheduleShifter {

    fun isActive(settings: RamadanSettings, date: LocalDate): Boolean {
        if (!settings.enabled) return false
        val start = runCatching { LocalDate.parse(settings.startDate) }.getOrNull()
        val end = runCatching { LocalDate.parse(settings.endDate) }.getOrNull()
        if (start != null && date.isBefore(start)) return false
        if (end != null && date.isAfter(end)) return false
        return true
    }

    fun effectiveTime(schedule: MedicationSchedule, settings: RamadanSettings, date: LocalDate): String {
        if (!isActive(settings, date)) return schedule.timeHhmm
        val hour = schedule.timeHhmm.substringBefore(':').toIntOrNull() ?: return schedule.timeHhmm
        return if (hour < 12) settings.sahurHhmm else settings.iftarHhmm
    }
}
