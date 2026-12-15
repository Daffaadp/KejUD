package com.kejud.app.data.repository

import com.kejud.app.domain.model.Hospital
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Repositori tiruan untuk unit test dan fallback data. */
class FakeHospitalRepository(
    initial: List<Hospital> = SAMPLE
) : HospitalRepository {

    private val _hospitals = MutableStateFlow(initial)

    override fun observeHospitals(): Flow<List<Hospital>> = _hospitals.asStateFlow()

    override suspend fun refresh(): Result<Unit> = Result.success(Unit)

    companion object {
        val SAMPLE = listOf(
            Hospital("rs-1", "RS Sardjito", "Jl. Kesehatan No.1, Yogyakarta", -7.7685, 110.3730, true, true, 4.5, true, "0274587333"),
            Hospital("rs-2", "RS Bethesda", "Jl. Jend. Sudirman No.70, Yogyakarta", -7.7829, 110.3773, true, true, 4.3, true, "0274586688"),
            Hospital("rs-3", "RS Panti Rapih", "Jl. Cik Di Tiro No.30, Yogyakarta", -7.7829, 110.3752, true, false, 4.4, true, "0274514014"),
            Hospital("rs-4", "RS Umum Daerah Contoh", "Jl. Contoh No.5, Sleman", -7.7000, 110.4000, false, true, 3.9, false, null)
        )
    }
}
