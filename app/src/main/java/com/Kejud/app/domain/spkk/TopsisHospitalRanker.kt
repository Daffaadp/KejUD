package com.kejud.app.domain.spkk

import com.kejud.app.domain.model.Hospital
import com.kejud.app.domain.model.HospitalRankedItem
import com.kejud.app.domain.util.HaversineCalculator
import kotlin.math.sqrt

data class TopsisInput(
    val hospitals: List<Hospital>,
    val userLatitude: Double,
    val userLongitude: Double
)

/**
 * TOPSIS untuk meranking RS rujukan.
 * Kriteria: Jarak [Cost], Poli Saraf [Benefit], BPJS [Benefit], Rating [Benefit], Buka 24 jam [Benefit].
 */
class TopsisHospitalRanker : DecisionAlgorithm<TopsisInput, List<HospitalRankedItem>> {

    override fun evaluate(input: TopsisInput): List<HospitalRankedItem> {
        val hospitals = input.hospitals
        if (hospitals.isEmpty()) return emptyList()

        val distances = hospitals.map {
            HaversineCalculator.distanceKm(input.userLatitude, input.userLongitude, it.latitude, it.longitude)
        }

        // Matriks keputusan: baris = RS, kolom = kriteria (urutan sama dengan WEIGHTS/IS_BENEFIT).
        val matrix: List<DoubleArray> = hospitals.mapIndexed { i, h ->
            doubleArrayOf(
                distances[i],
                if (h.hasNeurologyClinic) 1.0 else 0.0,
                if (h.acceptsBpjs) 1.0 else 0.0,
                h.rating,
                if (h.is24Hours) 1.0 else 0.0
            )
        }

        val cols = WEIGHTS.size
        // 1. Normalisasi vektor
        val norms = DoubleArray(cols) { c -> sqrt(matrix.sumOf { it[c] * it[c] }) }
        // 2. Normalisasi terbobot
        val weighted: List<DoubleArray> = matrix.map { row ->
            DoubleArray(cols) { c -> if (norms[c] == 0.0) 0.0 else row[c] / norms[c] * WEIGHTS[c] }
        }
        // 3. Solusi ideal positif/negatif
        val idealBest = DoubleArray(cols) { c ->
            val column = weighted.map { it[c] }
            if (IS_BENEFIT[c]) column.max() else column.min()
        }
        val idealWorst = DoubleArray(cols) { c ->
            val column = weighted.map { it[c] }
            if (IS_BENEFIT[c]) column.min() else column.max()
        }
        // 4. Jarak ke solusi ideal dan skor preferensi
        val scores = weighted.map { row ->
            val dPlus = euclidean(row, idealBest)
            val dMinus = euclidean(row, idealWorst)
            val sum = dPlus + dMinus
            if (sum == 0.0) 0.5 else dMinus / sum
        }

        return hospitals.indices
            .map { i -> Triple(hospitals[i], distances[i], scores[i]) }
            .sortedByDescending { it.third }
            .mapIndexed { index, (hospital, distance, score) ->
                HospitalRankedItem(hospital, distance, score, rank = index + 1)
            }
    }

    private fun euclidean(a: DoubleArray, b: DoubleArray): Double =
        sqrt(a.indices.sumOf { (a[it] - b[it]) * (a[it] - b[it]) })

    companion object {
        /** Urutan: Jarak, Poli Saraf, BPJS, Rating, 24 Jam. Total = 1.0. */
        val WEIGHTS = doubleArrayOf(0.30, 0.25, 0.15, 0.15, 0.15)
        val IS_BENEFIT = booleanArrayOf(false, true, true, true, true)
    }
}
