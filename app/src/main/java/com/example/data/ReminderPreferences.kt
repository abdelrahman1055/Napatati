package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nabatati_prefs")

class ReminderPreferences(private val context: Context) {

    private val reminderEnabledKey = booleanPreferencesKey("daily_reminder_enabled")
    private val seasonModeKey = stringPreferencesKey("season_mode")
    private val weatherConditionKey = stringPreferencesKey("weather_condition")
    private val autoAdjustScheduleKey = booleanPreferencesKey("auto_adjust_schedule")

    val isDailyReminderEnabled: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[reminderEnabledKey] ?: true }

    val climateSettings: Flow<ClimateSettings> = context.dataStore.data
        .map { prefs ->
            val seasonMode = prefs[seasonModeKey]?.let { raw ->
                runCatching { SeasonSelectionMode.valueOf(raw) }.getOrNull()
            } ?: SeasonSelectionMode.AUTO

            val weather = prefs[weatherConditionKey]?.let { raw ->
                runCatching { WeatherCondition.valueOf(raw) }.getOrNull()
            } ?: WeatherCondition.MILD

            val autoAdjust = prefs[autoAdjustScheduleKey] ?: true

            ClimateSettings(
                seasonMode = seasonMode,
                weatherCondition = weather,
                autoAdjustSchedule = autoAdjust
            )
        }

    suspend fun isEnabledOnce(): Boolean {
        return isDailyReminderEnabled.first()
    }

    suspend fun getClimateSettingsOnce(): ClimateSettings {
        return climateSettings.first()
    }

    suspend fun setDailyReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[reminderEnabledKey] = enabled
        }
    }

    suspend fun updateClimateSettings(settings: ClimateSettings) {
        context.dataStore.edit { prefs ->
            prefs[seasonModeKey] = settings.seasonMode.name
            prefs[weatherConditionKey] = settings.weatherCondition.name
            prefs[autoAdjustScheduleKey] = settings.autoAdjustSchedule
        }
    }
}
