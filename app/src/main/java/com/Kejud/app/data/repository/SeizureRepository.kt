package com.kejud.app.data.repository

import com.kejud.app.data.local.SeizureDao
import com.kejud.app.data.local.toDomain
import com.kejud.app.data.local.toEntity
import com.kejud.app.domain.model.SeizureRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface SeizureRepository {
    fun observeAll(): Flow<List<SeizureRecord>>
    suspend fun getById(id: Long): SeizureRecord?

    /** Menyimpan catatan; mengembalikan galat validasi sebagai Result.failure. */
    suspend fun save(record: SeizureRecord): Result<Long>
    suspend fun delete(id: Long)
}

class RoomSeizureRepository(private val dao: SeizureDao) : SeizureRepository {

    override fun observeAll(): Flow<List<SeizureRecord>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: Long): SeizureRecord? = dao.getById(id)?.toDomain()

    override suspend fun save(record: SeizureRecord): Result<Long> {
        val errors = record.validate()
        if (errors.isNotEmpty()) {
            return Result.failure(IllegalArgumentException(errors.joinToString("\n")))
        }
        return runCatching { dao.upsert(record.toEntity()) }
    }

    override suspend fun delete(id: Long) = dao.deleteById(id)
}
