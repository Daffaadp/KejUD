package com.kejud.app.ui.summary

import com.kejud.app.domain.medication.MedicationOverviewBuilder
import com.kejud.app.domain.model.MedicationSchedule
import com.kejud.app.domain.model.SeizureRecord
import com.kejud.app.domain.spkk.ClinicalSnapshot

data class ClinicalSummary(
    val fromMillis: Long,
    val toMillis: Long,
    val patientName: String,
    val total: Int,
    /** Jumlah kejang per minggu, Mg 1 (terlama) sampai Mg 4 (terbaru), 4 x 7 hari terakhir. */
    val weekly: List<Int>,
    val adherencePercent: Int?,
    val prolonged: Int,
    val topType: String?,
    val topTrigger: Pair<String, Int>?,
    val nocturnal: Int,
    val averageSeconds: Int,
    val injuries: Int,
    val medications: List<String>,
    val flaggedCount: Int
) {
    val nocturnalPercent: Int get() = if (total == 0) 0 else Math.round(nocturnal * 100f / total)

    /** Baris teks untuk ekspor PDF. */
    fun toPdfLines(dateText: (Long) -> String, durationText: (Int) -> String): List<String> = buildList {
        add("Ringkasan untuk dokter")
        add("${dateText(fromMillis)} - ${dateText(toMillis)}" + if (patientName.isNotBlank()) " | $patientName" else "")
        add("")
        add("Total kejang: $total")
        add("Kejang per minggu (Mg 1-4): ${weekly.joinToString(", ")}")
        add("Kepatuhan obat: ${adherencePercent?.let { "$it%" } ?: "-"}")
        add("Bangkitan lewat 5 menit: $prolonged")
        add("Jenis kejang terbanyak: ${topType ?: "-"}")
        add("Pemicu dominan: ${topTrigger?.let { "${it.first} (${it.second}x)" } ?: "-"}")
        add("Kejang saat tidur: $nocturnal dari $total ($nocturnalPercent%)")
        add("Durasi rata-rata: ${durationText(averageSeconds)}")
        add("Kejadian cedera: $injuries kali")
        add("Kejadian ditandai untuk dokter: $flaggedCount")
        add("")
        add("Obat saat ini:")
        if (medications.isEmpty()) add("- (belum ada jadwal obat)") else medications.forEach { add("- $it") }
        add("")
        add("Ringkasan ini adalah alat bantu pemantauan, bukan diagnosis, dan tidak menggantikan penilaian dokter.")
    }

    companion object {
        fun build(
            records: List<SeizureRecord>,
            schedules: List<MedicationSchedule>,
            adherencePercent: Int?,
            patientName: String,
            nowMillis: Long
        ): ClinicalSummary {
            val day = ClinicalSnapshot.DAY_MILLIS
            val from = nowMillis - 30 * day
            val list = records.filter { it.timestamp in from..nowMillis }
            val weekly = (0 until 4).map { i ->
                // i = 0 -> 28..21 hari lalu (Mg 1), i = 3 -> 7..0 hari lalu (Mg 4)
                val end = nowMillis - (3 - i) * 7 * day
                val start = end - 7 * day
                records.count { it.timestamp > start && it.timestamp <= end }
            }
            val triggerCounts = list.flatMap { it.triggers }.groupingBy { it }.eachCount()
            val top = triggerCounts.maxByOrNull { it.value }
            return ClinicalSummary(
                fromMillis = from,
                toMillis = nowMillis,
                patientName = patientName,
                total = list.size,
                weekly = weekly,
                adherencePercent = adherencePercent,
                prolonged = list.count { it.isProlonged },
                topType = list.groupingBy { it.type }.eachCount().maxByOrNull { it.value }?.key?.label,
                topTrigger = top?.let { it.key to it.value },
                nocturnal = list.count { it.occurredDuringSleep },
                averageSeconds = if (list.isEmpty()) 0 else list.sumOf { it.durationSeconds } / list.size,
                injuries = list.count { it.hasInjury },
                medications = schedules.groupBy { it.medicationName to it.dosage }.map { (k, v) ->
                    "${k.first} ${k.second}, ${v.size}x sehari".replace("  ", " ")
                },
                flaggedCount = list.count { it.flaggedForDoctor }
            )
        }
    }
}
