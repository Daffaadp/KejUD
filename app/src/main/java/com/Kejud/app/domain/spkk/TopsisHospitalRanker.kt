package com.kejud.app.domain.spkk

import com.kejud.app.domain.model.Hospital
import com.kejud.app.domain.model.HospitalRankedItem
import com.kejud.app.domain.util.HaversineCalculator
import kotlin.math.sqrt

/** Lokasi null = GPS tidak tersedia; jarak dikeluarkan dari perhitungan. */
data class TopsisInput(
    val hospitals: List<Hospital>,
    val userLatitude: Double?,
    val userLongitude: Double?
)

data class TopsisWeights(
    val distance: Double,
    val neurology: Double,
    val bpjs: Double,
    val emergency24h: Double,
    val rating: Double
) {
    fun sum() = distance + neurology + bpjs + emergency24h + rating

    /** Bobot jarak dibuang, sisanya dinormalkan proporsional (jumlah tetap 1). */
    fun withoutDistance(): TopsisWeights {
        val rest = sum() - distance
        return TopsisWeights(0.0, neurology / rest, bpjs / rest, emergency24h / rest, rating / rest)
    }

    companion object {
        val DEFAULT = TopsisWeights(0.30, 0.25, 0.20, 0.15, 0.10)
    }
}

/**
 * TOPSIS peringkat RS rujukan. Kolom: [jarak (cost), poli saraf, BPJS, IGD 24 jam, rating] (benefit).
 */
class TopsisHospitalRanker(
    private val defaultWeights: TopsisWeights = TopsisWeights.DEFAULT
) : DecisionAlgorithm<TopsisInput, List<HospitalRankedItem>> {

    override fun evaluate(input: TopsisInput): List<HospitalRankedItem> {
        val hospitals = input.hospitals
        if (hospitals.isEmpty()) return emptyList()

        val lat = input.userLatitude
        val lon = input.userLongitude
        val hasLocation = lat != null && lon != null

        val distances: List<Double?> = hospitals.map {
            if (hasLocation) HaversineCalculator.distanceKm(lat!!, lon!!, it.latitude, it.longitude) else null
        }
        val w = if (hasLocation) defaultWeights else defaultWeights.withoutDistance()
        val weights = doubleArrayOf(w.distance, w.neurology, w.bpjs, w.emergency24h, w.rating)

        val matrix = hospitals.mapIndexed { i, h ->
            doubleArrayOf(
                distances[i] ?: 0.0,
                if (h.hasNeurologyClinic) 1.0 else 0.0,
                if (h.acceptsBpjs) 1.0 else 0.0,
                if (h.is24Hours) 1.0 else 0.0,
                h.rating
            )
        }

        val cols = weights.size
        val norms = DoubleArray(cols) { c -> sqrt(matrix.sumOf { it[c] * it[c] }) }
        val weighted = matrix.map { row ->
            DoubleArray(cols) { c -> if (norms[c] == 0.0) 0.0 else row[c] / norms[c] * weights[c] }
        }
        val best = DoubleArray(cols) { c ->
            val col = weighted.map { it[c] }
            if (IS_BENEFIT[c]) col.max() else col.min()
        }
        val worst = DoubleArray(cols) { c ->
            val col = weighted.map { it[c] }
            if (IS_BENEFIT[c]) col.min() else col.max()
        }
        val scores = weighted.map { row ->
            val dPlus = euclidean(row, best)
            val dMinus = euclidean(row, worst)
            val sum = dPlus + dMinus
            if (sum == 0.0) 0.5 else dMinus / sum
        }

        return hospitals.indices
            .sortedByDescending { scores[it] }
            .mapIndexed { rank, i -> HospitalRankedItem(hospitals[i], distances[i], scores[i], rank + 1) }
    }

    private fun euclidean(a: DoubleArray, b: DoubleArray): Double =
        sqrt(a.indices.sumOf { (a[it] - b[it]) * (a[it] - b[it]) })

    companion object {
        val IS_BENEFIT = booleanArrayOf(false, true, true, true, true)
    }
}
