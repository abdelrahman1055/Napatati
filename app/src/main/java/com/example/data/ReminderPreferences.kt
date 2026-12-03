package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppColorPalette
import com.example.i18n.AppLanguage
import com.example.i18n.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nabatati_prefs")

class ReminderPreferences(private val context: Context) {

    private val reminderEnabledKey = booleanPreferencesKey("daily_reminder_enabled")
    private val weeklyCalendarReminderKey = booleanPreferencesKey("weekly_calendar_reminder_enabled")
    private val seasonModeKey = stringPreferencesKey("season_mode")
    private val weatherConditionKey = stringPreferencesKey("weather_condition")
    private val autoAdjustScheduleKey = booleanPreferencesKey("auto_adjust_schedule")
    private val appLanguageKey = stringPreferencesKey("app_language")
    private val appThemeModeKey = stringPreferencesKey("app_theme_mode")
    private val appColorPaletteKey = stringPreferencesKey("app_color_palette")
    private val dynamicPlantThemeKey = booleanPreferencesKey("dynamic_plant_theme")
    private val lastBackupMillisKey = longPreferencesKey("last_backup_millis")
    private val firstLaunchMillisKey = longPreferencesKey("first_launch_millis")
    private val backupReminderDismissedAtKey = longPreferencesKey("backup_reminder_dismissed_at")

    val isDailyReminderEnabled: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[reminderEnabledKey] ?: true }

    val isWeeklyCalendarReminderEnabled: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[weeklyCalendarReminderKey] ?: true }

    val appLanguage: Flow<AppLanguage> = context.dataStore.data
        .map { prefs ->
            prefs[appLanguageKey]?.let { raw ->
                runCatching { AppLanguage.valueOf(raw) }.getOrNull()
            } ?: AppLanguage.EGYPTIAN_ARABIC
        }

    val appThemeMode: Flow<AppThemeMode> = context.dataStore.data
        .map { prefs ->
            prefs[appThemeModeKey]?.let { raw ->
                runCatching { AppThemeMode.valueOf(raw) }.getOrNull()
            } ?: AppThemeMode.SYSTEM
        }

    val appColorPalette: Flow<AppColorPalette> = context.dataStore.data
        .map { prefs ->
            prefs[appColorPaletteKey]?.let { raw ->
                runCatching { AppColorPalette.valueOf(raw) }.getOrNull()
            } ?: AppColorPalette.NATURE_GREEN
        }

    val dynamicPlantTheme: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[dynamicPlantThemeKey] ?: false }

    val lastBackupMillis: Flow<Long> = context.dataStore.data
        .map { prefs -> prefs[lastBackupMillisKey] ?: 0L }

    val firstLaunchMillis: Flow<Long> = context.dataStore.data
        .map { prefs -> prefs[firstLaunchMillisKey] ?: 0L }

    val backupReminderDismissedAt: Flow<Long> = context.dataStore.data
        .map { prefs -> prefs[backupReminderDismissedAtKey] ?: 0L }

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

    suspend fun isEnabledOnce(): Boolean = isDailyReminderEnabled.first()

    suspend fun isWeeklyCalendarReminderEnabledOnce(): Boolean =
        isWeeklyCalendarReminderEnabled.first()

    suspend fun getAppLanguageOnce(): AppLanguage = appLanguage.first()

    suspend fun getAppThemeModeOnce(): AppThemeMode = appThemeMode.first()

    suspend fun getAppColorPaletteOnce(): AppColorPalette = appColorPalette.first()

    suspend fun isDynamicPlantThemeOnce(): Boolean = dynamicPlantTheme.first()

    suspend fun getClimateSettingsOnce(): ClimateSettings = climateSettings.first()

    suspend fun ensureFirstLaunchRecorded() {
        context.dataStore.edit { prefs ->
            if ((prefs[firstLaunchMillisKey] ?: 0L) == 0L) {
                prefs[firstLaunchMillisKey] = System.currentTimeMillis()
            }
        }
    }

    suspend fun setDailyReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[reminderEnabledKey] = enabled
        }
    }

    suspend fun setWeeklyCalendarReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[weeklyCalendarReminderKey] = enabled
        }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[appLanguageKey] = language.name
        }
    }

    suspend fun setAppThemeMode(themeMode: AppThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[appThemeModeKey] = themeMode.name
        }
    }

    suspend fun setAppColorPalette(palette: AppColorPalette) {
        context.dataStore.edit { prefs ->
            prefs[appColorPaletteKey] = palette.name
        }
    }

    suspend fun setDynamicPlantTheme(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[dynamicPlantThemeKey] = enabled
        }
    }

    suspend fun setLastBackupMillis(millis: Long) {
        context.dataStore.edit { prefs ->
            prefs[lastBackupMillisKey] = millis
        }
    }

    suspend fun dismissBackupReminderNow() {
        context.dataStore.edit { prefs ->
            prefs[backupReminderDismissedAtKey] = System.currentTimeMillis()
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
