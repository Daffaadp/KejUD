package com.kejud.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import com.kejud.app.domain.util.OtpAttemptState
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kejud.app.domain.medication.RamadanSettings
import com.kejud.app.domain.spkk.BeliefLevel
import com.kejud.app.domain.spkk.TriggerFactor
import com.kejud.app.domain.spkk.TriggerJournalEntry
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.kejudDataStore: DataStore<Preferences> by preferencesDataStore(name = "kejud_prefs")

data class UserProfile(
    val name: String = "",
    val birthDate: String = "",
    val gender: String = "",
    val emergencyContact: String = "",
    /** Masukan kriteria C7 SAW. */
    val livesAlone: Boolean = false,
    val keepDataLocalOnly: Boolean = true
)

data class ReminderSettings(
    val ramadan: RamadanSettings = RamadanSettings(),
    /** Pengingat kontrol dokter saat urgensi Tinggi atau Sangat tinggi. */
    val doctorReminder: Boolean = true,
    /** Ringkasan mingguan setiap Minggu pukul 20:00. */
    val weeklySummary: Boolean = false
)

/** Preferensi ringan pengguna (DataStore). Data kejang tetap di Room. */
class UserPreferences(private val context: Context) {

    private object Keys {
        val NAME = stringPreferencesKey("patient_name")
        val BIRTH = stringPreferencesKey("birth_date")
        val GENDER = stringPreferencesKey("gender")
        val EMERGENCY = stringPreferencesKey("emergency_contact")
        val LIVES_ALONE = booleanPreferencesKey("lives_alone")
        val LOCAL_ONLY = booleanPreferencesKey("keep_local_only")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val RAMADAN_ON = booleanPreferencesKey("ramadan_on")
        val SAHUR = stringPreferencesKey("ramadan_sahur")
        val IFTAR = stringPreferencesKey("ramadan_iftar")
        val RAMADAN_START = stringPreferencesKey("ramadan_start")
        val RAMADAN_END = stringPreferencesKey("ramadan_end")
        val DOCTOR_REMINDER = booleanPreferencesKey("doctor_reminder")
        val WEEKLY = booleanPreferencesKey("weekly_summary")
        val OTP_FAILURES = intPreferencesKey("otp_failures")
        val OTP_LOCKED_UNTIL = longPreferencesKey("otp_locked_until")
        val LINKED_CODE = stringPreferencesKey("linked_patient_code")
        val LINKED_RELATION = stringPreferencesKey("linked_relation")
        val TRIGGER_JOURNAL = stringPreferencesKey("trigger_journal")
    }

    private val data: Flow<Preferences> = context.kejudDataStore.data.catch { emit(emptyPreferences()) }

    val profile: Flow<UserProfile> = data.map { p ->
        UserProfile(
            name = p[Keys.NAME].orEmpty(),
            birthDate = p[Keys.BIRTH].orEmpty(),
            gender = p[Keys.GENDER].orEmpty(),
            emergencyContact = p[Keys.EMERGENCY].orEmpty(),
            livesAlone = p[Keys.LIVES_ALONE] ?: false,
            keepDataLocalOnly = p[Keys.LOCAL_ONLY] ?: true
        )
    }

    val onboardingDone: Flow<Boolean> = data.map { it[Keys.ONBOARDING_DONE] ?: false }

    suspend fun saveProfile(profile: UserProfile) {
        context.kejudDataStore.edit {
            it[Keys.NAME] = profile.name
            it[Keys.BIRTH] = profile.birthDate
            it[Keys.GENDER] = profile.gender
            it[Keys.EMERGENCY] = profile.emergencyContact
            it[Keys.LIVES_ALONE] = profile.livesAlone
            it[Keys.LOCAL_ONLY] = profile.keepDataLocalOnly
            it[Keys.ONBOARDING_DONE] = true
        }
    }

    val reminderSettings: Flow<ReminderSettings> = data.map { p ->
        ReminderSettings(
            ramadan = RamadanSettings(
                enabled = p[Keys.RAMADAN_ON] ?: false,
                sahurHhmm = p[Keys.SAHUR] ?: "04:10",
                iftarHhmm = p[Keys.IFTAR] ?: "18:40",
                startDate = p[Keys.RAMADAN_START].orEmpty(),
                endDate = p[Keys.RAMADAN_END].orEmpty()
            ),
            doctorReminder = p[Keys.DOCTOR_REMINDER] ?: true,
            weeklySummary = p[Keys.WEEKLY] ?: false
        )
    }

    suspend fun saveReminderSettings(s: ReminderSettings) {
        context.kejudDataStore.edit {
            it[Keys.RAMADAN_ON] = s.ramadan.enabled
            it[Keys.SAHUR] = s.ramadan.sahurHhmm
            it[Keys.IFTAR] = s.ramadan.iftarHhmm
            it[Keys.RAMADAN_START] = s.ramadan.startDate
            it[Keys.RAMADAN_END] = s.ramadan.endDate
            it[Keys.DOCTOR_REMINDER] = s.doctorReminder
            it[Keys.WEEKLY] = s.weeklySummary
        }
    }

    /** Percobaan OTP disimpan agar kunci 15 menit bertahan setelah aplikasi ditutup. */
    val otpState: Flow<OtpAttemptState> = data.map {
        OtpAttemptState(it[Keys.OTP_FAILURES] ?: 0, it[Keys.OTP_LOCKED_UNTIL] ?: 0L)
    }

    suspend fun saveOtpState(state: OtpAttemptState) {
        context.kejudDataStore.edit {
            it[Keys.OTP_FAILURES] = state.failures
            it[Keys.OTP_LOCKED_UNTIL] = state.lockedUntilMillis
        }
    }

    /** Kode pasien yang ditautkan pendamping (fitur Hubungkan pasien; tanpa server hanya disimpan lokal). */
    val linkedPatientCode: Flow<String> = data.map { it[Keys.LINKED_CODE].orEmpty() }

    suspend fun saveLinkedPatient(code: String, relation: String) {
        context.kejudDataStore.edit {
            it[Keys.LINKED_CODE] = code
            it[Keys.LINKED_RELATION] = relation
        }
    }

    /** Jurnal pemicu harian (masukan Certainty Factor). Disimpan ringkas, maksimal [JOURNAL_KEEP_DAYS] hari. */
    val triggerJournal: Flow<List<TriggerJournalEntry>> = data.map { decodeJournal(it[Keys.TRIGGER_JOURNAL].orEmpty()) }

    /** Menyimpan (atau mengganti) isian jurnal untuk tanggal [entry]. */
    suspend fun saveTriggerJournal(entry: TriggerJournalEntry) {
        context.kejudDataStore.edit { prefs ->
            val oldest = entry.date.minusDays(JOURNAL_KEEP_DAYS)
            val kept = decodeJournal(prefs[Keys.TRIGGER_JOURNAL].orEmpty())
                .filter { it.date != entry.date && it.date.isAfter(oldest) }
            prefs[Keys.TRIGGER_JOURNAL] = encodeJournal(kept + entry)
        }
    }

    suspend fun markOnboardingDone() {
        context.kejudDataStore.edit { it[Keys.ONBOARDING_DONE] = true }
    }

    /**
     * Keluar akun: hanya menghapus tanda sesi, jadi saat aplikasi dibuka lagi pengguna kembali ke halaman awal.
     * Catatan kejang dan obat (Room) serta profil tidak dihapus.
     */
    suspend fun logout() {
        context.kejudDataStore.edit { it[Keys.ONBOARDING_DONE] = false }
    }

    companion object {
        const val JOURNAL_KEEP_DAYS = 60L

        /** Format per baris: "2026-12-22|SLEEP_DEPRIVATION=MODERATE,STRESS=SLIGHT". */
        internal fun encodeJournal(entries: List<TriggerJournalEntry>): String =
            entries.sortedBy { it.date }.joinToString("\n") { e ->
                e.date.toString() + "|" + e.levels.filterValues { it != BeliefLevel.NONE }
                    .entries.joinToString(",") { "${it.key.name}=${it.value.name}" }
            }

        internal fun decodeJournal(raw: String): List<TriggerJournalEntry> =
            raw.lineSequence().filter { it.isNotBlank() }.mapNotNull { line ->
                val date = runCatching { LocalDate.parse(line.substringBefore('|')) }.getOrNull() ?: return@mapNotNull null
                val levels = line.substringAfter('|', "").split(',').filter { it.contains('=') }.mapNotNull { pair ->
                    val f = runCatching { TriggerFactor.valueOf(pair.substringBefore('=')) }.getOrNull()
                    val b = runCatching { BeliefLevel.valueOf(pair.substringAfter('=')) }.getOrNull()
                    if (f != null && b != null) f to b else null
                }.toMap()
                TriggerJournalEntry(date, levels)
            }.toList()
    }
}
