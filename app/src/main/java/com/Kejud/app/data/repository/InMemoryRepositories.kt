package com.kejud.app.data.repository

import com.kejud.app.data.local.SeedData
import com.kejud.app.domain.model.MedicationRecord
import com.kejud.app.domain.model.MedicationSchedule
import com.kejud.app.domain.model.RiskAssessmentResult
import com.kejud.app.domain.model.SeizureRecord
import com.kejud.app.domain.model.UrgencyLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update

class InMemorySeizureRepository : SeizureRepository {
    private val _records = MutableStateFlow<List<SeizureRecord>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<SeizureRecord>> = _records.asStateFlow()

    override suspend fun getById(id: Long): SeizureRecord? = _records.value.find { it.id == id }

    override suspend fun save(record: SeizureRecord): Result<Long> {
        val errors = record.validate()
        if (errors.isNotEmpty()) {
            return Result.failure(IllegalArgumentException(errors.joinToString("\n")))
        }
        val id = if (record.id == 0L) nextId++ else record.id
        val newRecord = SeizureRecord(
            id = id,
            timestamp = record.timestamp,
            notes = record.notes,
            attachmentUri = record.attachmentUri,
            durationSeconds = record.durationSeconds,
            recoveryMinutes = record.recoveryMinutes,
            type = record.type,
            activity = record.activity,
            triggers = record.triggers,
            hasInjury = record.hasInjury,
            lostConsciousness = record.lostConsciousness,
            missedMedication = record.missedMedication,
            consciousness = record.consciousness,
            recordedBy = record.recordedBy,
            signs = record.signs,
            postIctalStates = record.postIctalStates,
            videoUri = record.videoUri,
            flaggedForDoctor = record.flaggedForDoctor
        )
        _records.update { current ->
            val index = current.indexOfFirst { it.id == id }
            if (index >= 0) {
                current.toMutableList().also { list -> list[index] = newRecord }
            } else {
                listOf(newRecord) + current
            }
        }
        return Result.success(id)
    }

    override suspend fun delete(id: Long) {
        _records.update { current -> current.filterNot { it.id == id } }
    }
}

class InMemoryMedicationRepository : MedicationRepository {
    private val _records = MutableStateFlow<List<MedicationRecord>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<MedicationRecord>> = _records.asStateFlow()

    override suspend fun save(record: MedicationRecord): Result<Long> {
        val errors = record.validate()
        if (errors.isNotEmpty()) {
            return Result.failure(IllegalArgumentException(errors.joinToString("\n")))
        }
        val id = if (record.id == 0L) nextId++ else record.id
        val newRecord = MedicationRecord(
            id = id,
            timestamp = record.timestamp,
            notes = record.notes,
            attachmentUri = record.attachmentUri,
            medicationName = record.medicationName,
            takenOnTime = record.takenOnTime,
            scheduleId = record.scheduleId,
            scheduledDate = record.scheduledDate
        )
        _records.update { current ->
            val index = current.indexOfFirst { it.id == id }
            if (index >= 0) {
                current.toMutableList().also { list -> list[index] = newRecord }
            } else {
                listOf(newRecord) + current
            }
        }
        return Result.success(id)
    }
}

class InMemoryMedicationScheduleRepository : MedicationScheduleRepository {
    private val _schedules = MutableStateFlow<List<MedicationSchedule>>(emptyList())
    private var nextId = 1L

    override fun observeSchedules(): Flow<List<MedicationSchedule>> = _schedules.asStateFlow()

    override suspend fun getSchedules(): List<MedicationSchedule> = _schedules.value

    override suspend fun save(schedule: MedicationSchedule): Result<Long> {
        val id = if (schedule.id == 0L) nextId++ else schedule.id
        val newSchedule = schedule.copy(id = id)
        _schedules.update { current ->
            val index = current.indexOfFirst { it.id == id }
            if (index >= 0) current.toMutableList().apply { set(index, newSchedule) } else current + newSchedule
        }
        return Result.success(id)
    }

    override suspend fun delete(id: Long) {
        _schedules.update { current -> current.filterNot { it.id == id } }
    }

    override suspend fun markTaken(
        schedule: MedicationSchedule,
        dateIso: String,
        takenAtMillis: Long,
        onTime: Boolean
    ): Result<Long> = Result.success(1L)
}

class InMemoryRiskAssessmentRepository : RiskAssessmentRepository {
    private var latest: UrgencyLevel? = null
    override suspend fun save(result: RiskAssessmentResult) {
        latest = result.urgencyLevel
    }
    override suspend fun latestUrgency(): UrgencyLevel? = latest
}

class InMemoryFirstAidRepository : FirstAidRepository {
    override fun observe(): Flow<FirstAidContent> {
        val source = SeedData.firstAid
        fun section(s: String) = source.filter { it.section == s }.sortedBy { it.stepOrder }.map { it.text }
        return flowOf(
            FirstAidContent(
                doSteps = section(SeedData.DO),
                dontSteps = section(SeedData.DONT),
                myth = section(SeedData.MYTH).firstOrNull(),
                seekHelp = section(SeedData.SEEK_HELP).firstOrNull(),
                bathSafety = section(SeedData.BATH).firstOrNull()
            )
        )
    }
}
