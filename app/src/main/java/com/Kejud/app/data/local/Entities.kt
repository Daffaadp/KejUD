package com.kejud.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.kejud.app.domain.model.ConsciousnessLevel
import com.kejud.app.domain.model.Hospital
import com.kejud.app.domain.model.MedicationSchedule
import com.kejud.app.domain.model.RecordedBy
import com.kejud.app.domain.model.MedicationRecord
import com.kejud.app.domain.model.SeizureActivity
import com.kejud.app.domain.model.SeizureRecord
import com.kejud.app.domain.model.SeizureType

@Entity(tableName = "seizure_logs")
data class SeizureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestamp: Long,
    val durationSeconds: Int,
    val recoveryMinutes: Int,
    val seizureType: String,
    val activity: String?,
    val triggersCsv: String,
    val hasInjury: Boolean,
    val lostConsciousness: Boolean,
    val missedMedication: Boolean,
    val photoUri: String?,
    val notes: String?,
    val consciousness: String? = null,
    val recordedBy: String = "PASIEN_SENDIRI",
    val signsCsv: String = "",
    val postIctalCsv: String = "",
    val videoUri: String? = null,
    val flaggedForDoctor: Boolean = false
)

@Entity(tableName = "medication_logs")
data class MedicationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val medicationName: String,
    val timestamp: Long,
    val takenOnTime: Boolean,
    val photoUri: String?,
    val notes: String?,
    val scheduleId: Long? = null,
    val scheduledDate: String? = null
)

@Entity(tableName = "medication_schedules")
data class MedicationScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val medicationName: String,
    val dosage: String,
    val instruction: String,
    val timeHhmm: String,
    val isEnabled: Boolean,
    val createdAt: Long
)

/** Riwayat hasil evaluasi SPKK (satu baris per perhitungan yang disimpan). */
@Entity(tableName = "risk_assessments")
data class RiskAssessmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val evaluatedAt: Long,
    val windowDays: Int,
    val conditionLevel: String,
    val treeNode: String,
    val sawScore: Double,
    val urgencyLevel: String,
    val safetyRuleApplied: Boolean,
    val explainableFactors: String,
    val recommendationText: String
)

/** Isi panduan pertolongan pertama (di-seed dari desain; tersedia luring). */
@Entity(tableName = "first_aid_steps")
data class FirstAidStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** DO, DONT, MYTH, SEEK_HELP, BATH */
    val section: String,
    val stepOrder: Int,
    val text: String
)

@Entity(tableName = "hospitals")
data class HospitalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val hasNeurologyClinic: Boolean,
    val acceptsBpjs: Boolean,
    val rating: Double,
    val is24Hours: Boolean,
    val phoneNumber: String?,
    val lastSyncedAt: Long
)

// ---------- Mapper entity <-> domain ----------

fun SeizureEntity.toDomain(): SeizureRecord = SeizureRecord(
    id = id,
    timestamp = timestamp,
    notes = notes,
    attachmentUri = photoUri,
    durationSeconds = durationSeconds,
    recoveryMinutes = recoveryMinutes,
    // valueOf aman: nilai tak dikenal jatuh ke TIDAK_DIKETAHUI / null
    type = runCatching { SeizureType.valueOf(seizureType) }.getOrDefault(SeizureType.TIDAK_DIKETAHUI),
    activity = activity?.let { runCatching { SeizureActivity.valueOf(it) }.getOrNull() },
    triggers = triggersCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() },
    hasInjury = hasInjury,
    lostConsciousness = lostConsciousness,
    missedMedication = missedMedication,
    consciousness = consciousness?.let { runCatching { ConsciousnessLevel.valueOf(it) }.getOrNull() },
    recordedBy = runCatching { RecordedBy.valueOf(recordedBy) }.getOrDefault(RecordedBy.PASIEN_SENDIRI),
    signs = signsCsv.csvToList(),
    postIctalStates = postIctalCsv.csvToList(),
    videoUri = videoUri,
    flaggedForDoctor = flaggedForDoctor
)

private fun String.csvToList(): List<String> = split(',').map { it.trim() }.filter { it.isNotEmpty() }

fun SeizureRecord.toEntity(): SeizureEntity = SeizureEntity(
    id = id,
    timestamp = timestamp,
    durationSeconds = durationSeconds,
    recoveryMinutes = recoveryMinutes,
    seizureType = type.name,
    activity = activity?.name,
    triggersCsv = triggers.joinToString(","),
    hasInjury = hasInjury,
    lostConsciousness = lostConsciousness,
    missedMedication = missedMedication,
    photoUri = attachmentUri,
    notes = notes,
    consciousness = consciousness?.name,
    recordedBy = recordedBy.name,
    signsCsv = signs.joinToString(","),
    postIctalCsv = postIctalStates.joinToString(","),
    videoUri = videoUri,
    flaggedForDoctor = flaggedForDoctor
)

fun MedicationLogEntity.toDomain(): MedicationRecord = MedicationRecord(
    id = id,
    timestamp = timestamp,
    notes = notes,
    attachmentUri = photoUri,
    medicationName = medicationName,
    takenOnTime = takenOnTime,
    scheduleId = scheduleId,
    scheduledDate = scheduledDate
)

fun MedicationRecord.toEntity(): MedicationLogEntity = MedicationLogEntity(
    id = id,
    medicationName = medicationName,
    timestamp = timestamp,
    takenOnTime = takenOnTime,
    photoUri = attachmentUri,
    notes = notes,
    scheduleId = scheduleId,
    scheduledDate = scheduledDate
)

fun HospitalEntity.toDomain(): Hospital = Hospital(
    id = id, name = name, address = address, latitude = latitude, longitude = longitude,
    hasNeurologyClinic = hasNeurologyClinic, acceptsBpjs = acceptsBpjs, rating = rating,
    is24Hours = is24Hours, phoneNumber = phoneNumber
)

fun Hospital.toEntity(syncedAt: Long): HospitalEntity = HospitalEntity(
    id = id, name = name, address = address, latitude = latitude, longitude = longitude,
    hasNeurologyClinic = hasNeurologyClinic, acceptsBpjs = acceptsBpjs, rating = rating,
    is24Hours = is24Hours, phoneNumber = phoneNumber, lastSyncedAt = syncedAt
)

fun MedicationScheduleEntity.toDomain() = MedicationSchedule(
    id, medicationName, dosage, instruction, timeHhmm, isEnabled, createdAt
)

fun MedicationSchedule.toEntity() = MedicationScheduleEntity(
    id, medicationName, dosage, instruction, timeHhmm, isEnabled, createdAt
)
