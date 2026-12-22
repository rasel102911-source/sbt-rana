package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.config.RiyaPersona
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.riyaPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "riya_preferences",
)

data class RiyaPreferences(
    val hasCompletedOnboarding: Boolean = false,
    val autoPromptAfterBoot: Boolean = true,
    val batteryDutyCycleEnabled: Boolean = true,
    val voicePitch: Float = RiyaPersona.DEFAULT_FEMALE_PITCH,
    val speechRate: Float = RiyaPersona.DEFAULT_FEMALE_RATE,
    val preferredVoiceName: String? = null,
    val morningRoutineEnabled: Boolean = false,
    val morningRoutineHour: Int = 8,
    val nightRoutineEnabled: Boolean = false,
    val nightRoutineHour: Int = 22,
    val hydrationNudgeEnabled: Boolean = false,
)

/**
 * Local DataStore repository for onboarding, female voice tuning, and daily routines.
 */
@Singleton
class RiyaPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val AUTO_PROMPT_AFTER_BOOT = booleanPreferencesKey("auto_prompt_after_boot")
        val BATTERY_DUTY_CYCLE_ENABLED = booleanPreferencesKey("battery_duty_cycle_enabled")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val PREFERRED_VOICE_NAME = stringPreferencesKey("preferred_voice_name")
        val MORNING_ROUTINE_ENABLED = booleanPreferencesKey("morning_routine_enabled")
        val MORNING_ROUTINE_HOUR = intPreferencesKey("morning_routine_hour")
        val NIGHT_ROUTINE_ENABLED = booleanPreferencesKey("night_routine_enabled")
        val NIGHT_ROUTINE_HOUR = intPreferencesKey("night_routine_hour")
        val HYDRATION_NUDGE_ENABLED = booleanPreferencesKey("hydration_nudge_enabled")
    }

    val preferences: Flow<RiyaPreferences> = context.riyaPreferencesDataStore.data.map { prefs ->
        RiyaPreferences(
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            autoPromptAfterBoot = prefs[Keys.AUTO_PROMPT_AFTER_BOOT] ?: true,
            batteryDutyCycleEnabled = prefs[Keys.BATTERY_DUTY_CYCLE_ENABLED] ?: true,
            voicePitch = (prefs[Keys.VOICE_PITCH] ?: RiyaPersona.DEFAULT_FEMALE_PITCH).coerceIn(0.85f, 1.45f),
            speechRate = (prefs[Keys.SPEECH_RATE] ?: RiyaPersona.DEFAULT_FEMALE_RATE).coerceIn(0.70f, 1.25f),
            preferredVoiceName = prefs[Keys.PREFERRED_VOICE_NAME],
            morningRoutineEnabled = prefs[Keys.MORNING_ROUTINE_ENABLED] ?: false,
            morningRoutineHour = (prefs[Keys.MORNING_ROUTINE_HOUR] ?: 8).coerceIn(5, 11),
            nightRoutineEnabled = prefs[Keys.NIGHT_ROUTINE_ENABLED] ?: false,
            nightRoutineHour = (prefs[Keys.NIGHT_ROUTINE_HOUR] ?: 22).coerceIn(20, 23),
            hydrationNudgeEnabled = prefs[Keys.HYDRATION_NUDGE_ENABLED] ?: false,
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.riyaPreferencesDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = completed
        }
    }

    suspend fun setAutoPromptAfterBoot(enabled: Boolean) {
        context.riyaPreferencesDataStore.edit { prefs ->
            prefs[Keys.AUTO_PROMPT_AFTER_BOOT] = enabled
        }
    }

    suspend fun setBatteryDutyCycleEnabled(enabled: Boolean) {
        context.riyaPreferencesDataStore.edit { prefs ->
            prefs[Keys.BATTERY_DUTY_CYCLE_ENABLED] = enabled
        }
    }

    suspend fun setVoicePitch(pitch: Float) {
        context.riyaPreferencesDataStore.edit { prefs ->
            prefs[Keys.VOICE_PITCH] = pitch.coerceIn(0.85f, 1.45f)
        }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.riyaPreferencesDataStore.edit { prefs ->
            prefs[Keys.SPEECH_RATE] = rate.coerceIn(0.70f, 1.25f)
        }
    }

    suspend fun setPreferredVoiceName(voiceName: String?) {
        context.riyaPreferencesDataStore.edit { prefs ->
            if (voiceName.isNullOrBlank()) {
                prefs.remove(Keys.PREFERRED_VOICE_NAME)
            } else {
                prefs[Keys.PREFERRED_VOICE_NAME] = voiceName
            }
        }
    }

    suspend fun setMorningRoutine(enabled: Boolean, hour: Int) {
        context.riyaPreferencesDataStore.edit { prefs ->
            prefs[Keys.MORNING_ROUTINE_ENABLED] = enabled
            prefs[Keys.MORNING_ROUTINE_HOUR] = hour.coerceIn(5, 11)
        }
    }

    suspend fun setNightRoutine(enabled: Boolean, hour: Int) {
        context.riyaPreferencesDataStore.edit { prefs ->
            prefs[Keys.NIGHT_ROUTINE_ENABLED] = enabled
            prefs[Keys.NIGHT_ROUTINE_HOUR] = hour.coerceIn(20, 23)
        }
    }

    suspend fun setHydrationNudgeEnabled(enabled: Boolean) {
        context.riyaPreferencesDataStore.edit { prefs ->
            prefs[Keys.HYDRATION_NUDGE_ENABLED] = enabled
        }
    }
}
