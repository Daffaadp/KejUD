package com.kejud.app.data.repository

import com.kejud.app.data.local.MedicationDao
import com.kejud.app.data.local.toDomain
import com.kejud.app.data.local.toEntity
import com.kejud.app.domain.model.MedicationRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface MedicationRepository {
    fun observeAll(): Flow<List<MedicationRecord>>
    suspend fun save(record: MedicationRecord): Result<Long>
}

class RoomMedicationRepository(private val dao: MedicationDao) : MedicationRepository {

    override fun observeAll(): Flow<List<MedicationRecord>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun save(record: MedicationRecord): Result<Long> {
        val errors = record.validate()
        if (errors.isNotEmpty()) {
            return Result.failure(IllegalArgumentException(errors.joinToString("\n")))
        }
        return runCatching { dao.upsert(record.toEntity()) }
    }
}
