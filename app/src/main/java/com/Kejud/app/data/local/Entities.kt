package com.kejud.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.kejud.app.domain.model.Hospital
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
    val notes: String?
)

@Entity(tableName = "medication_logs")
data class MedicationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val medicationName: String,
    val timestamp: Long,
    val takenOnTime: Boolean,
    val photoUri: String?,
    val notes: String?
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
    missedMedication = missedMedication
)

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
    notes = notes
)

fun MedicationLogEntity.toDomain(): MedicationRecord = MedicationRecord(
    id = id,
    timestamp = timestamp,
    notes = notes,
    attachmentUri = photoUri,
    medicationName = medicationName,
    takenOnTime = takenOnTime
)

fun MedicationRecord.toEntity(): MedicationLogEntity = MedicationLogEntity(
    id = id,
    medicationName = medicationName,
    timestamp = timestamp,
    takenOnTime = takenOnTime,
    photoUri = attachmentUri,
    notes = notes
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
