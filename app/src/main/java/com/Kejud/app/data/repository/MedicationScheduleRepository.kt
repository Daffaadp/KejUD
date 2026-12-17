package com.kejud.app.data.repository

import com.kejud.app.data.local.MedicationDao
import com.kejud.app.data.local.MedicationScheduleDao
import com.kejud.app.data.local.toDomain
import com.kejud.app.data.local.toEntity
import com.kejud.app.domain.model.MedicationRecord
import com.kejud.app.domain.model.MedicationSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface MedicationScheduleRepository {
    fun observeSchedules(): Flow<List<MedicationSchedule>>
    suspend fun getSchedules(): List<MedicationSchedule>
    suspend fun save(schedule: MedicationSchedule): Result<Long>
    suspend fun delete(id: Long)

    /** Menandai satu dosis terjadwal sebagai sudah diminum (idempoten per jadwal + tanggal). */
    suspend fun markTaken(schedule: MedicationSchedule, dateIso: String, takenAtMillis: Long, onTime: Boolean): Result<Long>
}

class RoomMedicationScheduleRepository(
    private val scheduleDao: MedicationScheduleDao,
    private val logDao: MedicationDao,
    private val clock: () -> Long = System::currentTimeMillis
) : MedicationScheduleRepository {

    override fun observeSchedules(): Flow<List<MedicationSchedule>> =
        scheduleDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getSchedules(): List<MedicationSchedule> =
        scheduleDao.getAll().map { it.toDomain() }

    override suspend fun save(schedule: MedicationSchedule): Result<Long> {
        val errors = schedule.validate()
        if (errors.isNotEmpty()) return Result.failure(IllegalArgumentException(errors.joinToString("\n")))
        val toSave = if (schedule.createdAt == 0L) schedule.copy(createdAt = clock()) else schedule
        return runCatching { scheduleDao.upsert(toSave.toEntity()) }
    }

    override suspend fun delete(id: Long) {
        scheduleDao.deleteLogsOf(id)
        scheduleDao.deleteById(id)
    }

    override suspend fun markTaken(
        schedule: MedicationSchedule,
        dateIso: String,
        takenAtMillis: Long,
        onTime: Boolean
    ): Result<Long> = runCatching {
        // Hindari log ganda untuk dosis yang sama.
        val existing = logDao.getAll().firstOrNull { it.scheduleId == schedule.id && it.scheduledDate == dateIso }
        val record = MedicationRecord(
            id = existing?.id ?: 0L,
            timestamp = takenAtMillis,
            medicationName = schedule.displayName,
            takenOnTime = onTime,
            scheduleId = schedule.id,
            scheduledDate = dateIso
        )
        logDao.upsert(record.toEntity())
    }
}
