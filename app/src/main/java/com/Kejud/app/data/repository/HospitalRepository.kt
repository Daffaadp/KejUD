package com.kejud.app.data.repository

import com.kejud.app.domain.model.Hospital
import kotlinx.coroutines.flow.Flow

/** Abstraksi sumber data RS: ViewModel tidak tahu apakah dari Room/Retrofit/tiruan. */
interface HospitalRepository {
    fun observeHospitals(): Flow<List<Hospital>>

    /** Sinkronisasi dari server. Gagal (offline) tidak merusak cache lokal. */
    suspend fun refresh(): Result<Unit>
}
