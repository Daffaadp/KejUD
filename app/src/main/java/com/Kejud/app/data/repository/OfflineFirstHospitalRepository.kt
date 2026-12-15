package com.kejud.app.data.repository

import com.kejud.app.data.local.HospitalDao
import com.kejud.app.data.local.toDomain
import com.kejud.app.data.local.toEntity
import com.kejud.app.data.remote.HospitalApiService
import com.kejud.app.domain.model.Hospital
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Room = Single Source of Truth; Retrofit hanya menyegarkan cache. */
class OfflineFirstHospitalRepository(
    private val dao: HospitalDao,
    private val api: HospitalApiService,
    private val clock: () -> Long = System::currentTimeMillis
) : HospitalRepository {

    override fun observeHospitals(): Flow<List<Hospital>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun refresh(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val now = clock()
            val items = api.getHospitals().map { it.toDomain().toEntity(now) }
            dao.replaceAll(items)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Offline / server galat: cache lama tetap dipakai.
            Result.failure(e)
        }
    }
}
