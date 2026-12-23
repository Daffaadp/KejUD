package com.kejud.app.domain.spkk

import java.time.LocalDate

/**
 * Faktor pemicu kejang dengan nilai CF pakar (BPMN Sub-proses SPK, panel A).
 * Nilai CF dan saran pencegahan adalah USULAN AWAL; pakar (dokter saraf) yang menetapkan nilai akhirnya.
 * Urutan enum = urutan tampil di layar Jurnal pemicu (Figma).
 */
enum class TriggerFactor(
    val label: String,
    val hint: String,
    val expertCf: Double,
    val prevention: String
) {
    SLEEP_DEPRIVATION("Kurang tidur", "tidur < 6 jam", 0.8,
        "Tidur 7–8 jam dengan jam tidur yang sama setiap hari, termasuk akhir pekan."),
    STRESS("Stres", "beban pikiran", 0.6,
        "Sisihkan 10 menit sehari untuk relaksasi napas, dan ceritakan beban pada orang terdekat."),
    MISSED_MEDICATION("Lupa minum obat", "dosis terlewat", 0.9,
        "Aktifkan pengingat obat dan simpan obat di tempat yang selalu terlihat."),
    FATIGUE("Kelelahan", "aktivitas berat", 0.5,
        "Selingi aktivitas berat dengan istirahat dan cukupi minum air."),
    FEVER("Demam", "suhu > 38 °C", 0.6,
        "Pantau suhu tubuh dan hubungi dokter bila demam tidak turun."),
    LATE_MEAL("Telat makan", "lewat jam makan", 0.3,
        "Makan teratur tiga kali sehari dan bawa camilan saat bepergian."),
    MENSTRUATION("Menstruasi", "sedang haid", 0.4,
        "Catat siklus haid dan diskusikan pola kejang menjelang haid dengan dokter."),
    ALCOHOL("Alkohol", "minuman keras", 0.7,
        "Hindari minuman beralkohol, terutama bersamaan dengan obat antiepilepsi."),
    FLASHING_LIGHT("Cahaya berkedip", "layar, lampu", 0.5,
        "Kurangi kecerahan layar, beri jarak pandang, dan hindari lampu yang berkedip cepat.")
}

/** Skala keyakinan pengguna (panel B). Label pendek dipakai di segmented control. */
enum class BeliefLevel(val label: String, val shortLabel: String, val cf: Double) {
    NONE("Tidak dialami", "Tidak", 0.0),
    SLIGHT("Sedikit", "Sedikit", 0.4),
    MODERATE("Cukup", "Cukup", 0.6),
    SEVERE("Berat", "Berat", 0.8),
    VERY_SEVERE("Sangat berat", "Sangat", 1.0)
}

/** Kategori risiko pemicu (panel B bawah): < 40 % Rendah, 40–69 % Sedang, ≥ 70 % Tinggi. */
enum class TriggerRiskCategory(val label: String) {
    RENDAH("Rendah"), SEDANG("Sedang"), TINGGI("Tinggi");

    companion object {
        fun of(percent: Int) = when {
            percent < 40 -> RENDAH
            percent < 70 -> SEDANG
            else -> TINGGI
        }
    }
}

/** Isian jurnal pemicu untuk satu hari. Pemicu yang tidak ada di [levels] dianggap [BeliefLevel.NONE]. */
data class TriggerJournalEntry(
    val date: LocalDate,
    val levels: Map<TriggerFactor, BeliefLevel>
) {
    fun level(f: TriggerFactor): BeliefLevel = levels[f] ?: BeliefLevel.NONE
}

data class TriggerContribution(
    val factor: TriggerFactor,
    val belief: BeliefLevel,
    /** CF_i = CF pakar × CF pengguna. */
    val cf: Double
)

data class TriggerRiskResult(
    /** CF gabungan 0..1 (masukan C1 SAW). */
    val combinedCf: Double,
    val percent: Int,
    val category: TriggerRiskCategory,
    /** Diurutkan menurun menurut [TriggerContribution.cf]; hanya yang > 0. */
    val contributions: List<TriggerContribution>,
    val daysRecorded: Int,
    val windowStart: LocalDate,
    val windowEnd: LocalDate
) {
    val dominant: TriggerFactor? get() = contributions.firstOrNull()?.factor
    val hasData: Boolean get() = daysRecorded > 0
}

/**
 * Certainty Factor (BPMN Sub-proses SPK, jalur "Mesin SPK"):
 *  1. CF_i = CF pakar × CF pengguna, untuk tiap pemicu.
 *  2. Gabungkan satu per satu: CF gab = CF gab + CF_i × (1 − CF gab).
 *  3. Risiko = CF gab × 100 %; pemicu dominan = CF_i terbesar.
 *
 * Jurnal 7 hari diringkas per pemicu memakai tingkat keyakinan TERTINGGI dalam jendela itu
 * (pilihan konservatif: satu hari berat tidak "diencerkan" oleh hari tanpa pemicu).
 */
class CertaintyFactorCalculator(private val windowDays: Int = WINDOW_DAYS) {

    fun evaluate(journal: List<TriggerJournalEntry>, today: LocalDate): TriggerRiskResult {
        val start = today.minusDays((windowDays - 1).toLong())
        val inWindow = journal.filter { !it.date.isBefore(start) && !it.date.isAfter(today) }

        val contributions = TriggerFactor.entries.mapNotNull { f ->
            val belief = inWindow.maxByOrNull { it.level(f).cf }?.level(f) ?: BeliefLevel.NONE
            val cf = f.expertCf * belief.cf
            if (cf > 0.0) TriggerContribution(f, belief, cf) else null
        }.sortedByDescending { it.cf }

        val combined = combine(contributions.map { it.cf })
        val percent = Math.round(combined * 100).toInt()
        return TriggerRiskResult(
            combinedCf = combined,
            percent = percent,
            category = TriggerRiskCategory.of(percent),
            contributions = contributions,
            daysRecorded = inWindow.map { it.date }.distinct().size,
            windowStart = start,
            windowEnd = today
        )
    }

    companion object {
        const val WINDOW_DAYS = 7

        /** Penggabungan CF berurutan untuk bukti positif. Hasil tidak bergantung urutan. */
        fun combine(values: List<Double>): Double =
            values.fold(0.0) { acc, cf -> acc + cf * (1 - acc) }
    }
}
