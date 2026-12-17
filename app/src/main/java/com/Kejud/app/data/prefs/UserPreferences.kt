package com.kejud.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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

    suspend fun markOnboardingDone() {
        context.kejudDataStore.edit { it[Keys.ONBOARDING_DONE] = true }
    }
}
