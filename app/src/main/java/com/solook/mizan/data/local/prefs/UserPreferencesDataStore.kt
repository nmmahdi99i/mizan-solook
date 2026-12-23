package com.solook.mizan.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.mizanPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mizan_user_preferences"
)

enum class AppThemeMode(val titleFa: String) {
    SYSTEM("خودکار (سیستم)"),
    LIGHT("روشن (کرم عاجی)"),
    DARK("تاریک (شبانه OLED)")
}

data class UserSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val isDiscreetMode: Boolean = false,
    val isLowEnergyMode: Boolean = false,
    val selectedCityId: String = "tehran",
    val useCustomCoordinates: Boolean = false,
    val customCityName: String = "موقعیت دستی",
    val customLatitude: Double = 35.6892,
    val customLongitude: Double = 51.3890,
    val customTzOffsetHours: Double = 3.5,
    val useFajrAsDayBoundary: Boolean = false,
    val dayBoundaryHour: Int = 4,
    val dayBoundaryMinute: Int = 0,
    val hijriOffsetDays: Int = 0,
    val duaFontSizeSp: Int = 22,
    val duaNightContrast: Boolean = false,
    val isJournalLockEnabled: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val pinHashHex: String = "",
    val pinSaltHex: String = "",
    val tasbihIsZahraMode: Boolean = true,
    val tasbihPhase: Int = 0,
    val tasbihCount: Int = 0,
    val tasbihFreeTarget: Int = 100
)

class UserPreferencesDataStore(context: Context) {

    private val dataStore: DataStore<Preferences> = context.applicationContext.mizanPrefsDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DISCREET_MODE = booleanPreferencesKey("is_discreet_mode")
        val LOW_ENERGY_MODE = booleanPreferencesKey("is_low_energy_mode")
        val SELECTED_CITY_ID = stringPreferencesKey("selected_city_id")
        val USE_CUSTOM_COORDS = booleanPreferencesKey("use_custom_coords")
        val CUSTOM_CITY_NAME = stringPreferencesKey("custom_city_name")
        val CUSTOM_LAT = doublePreferencesKey("custom_lat")
        val CUSTOM_LNG = doublePreferencesKey("custom_lng")
        val CUSTOM_TZ = doublePreferencesKey("custom_tz")
        val USE_FAJR_BOUNDARY = booleanPreferencesKey("use_fajr_boundary")
        val DAY_BOUNDARY_HOUR = intPreferencesKey("day_boundary_hour")
        val DAY_BOUNDARY_MINUTE = intPreferencesKey("day_boundary_minute")
        val HIJRI_OFFSET_DAYS = intPreferencesKey("hijri_offset_days")
        val DUA_FONT_SIZE_SP = intPreferencesKey("dua_font_size_sp")
        val DUA_NIGHT_CONTRAST = booleanPreferencesKey("dua_night_contrast")
        val JOURNAL_LOCK_ENABLED = booleanPreferencesKey("journal_lock_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val PIN_HASH_HEX = stringPreferencesKey("pin_hash_hex")
        val PIN_SALT_HEX = stringPreferencesKey("pin_salt_hex")
        val TASBIH_IS_ZAHRA = booleanPreferencesKey("tasbih_is_zahra")
        val TASBIH_PHASE = intPreferencesKey("tasbih_phase")
        val TASBIH_COUNT = intPreferencesKey("tasbih_count")
        val TASBIH_FREE_TARGET = intPreferencesKey("tasbih_free_target")
    }

    val settingsFlow: Flow<UserSettings> = dataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            val themeName = prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.name
            val theme = runCatching { AppThemeMode.valueOf(themeName) }.getOrDefault(AppThemeMode.SYSTEM)
            UserSettings(
                themeMode = theme,
                isDiscreetMode = prefs[Keys.DISCREET_MODE] ?: false,
                isLowEnergyMode = prefs[Keys.LOW_ENERGY_MODE] ?: false,
                selectedCityId = prefs[Keys.SELECTED_CITY_ID] ?: "tehran",
                useCustomCoordinates = prefs[Keys.USE_CUSTOM_COORDS] ?: false,
                customCityName = prefs[Keys.CUSTOM_CITY_NAME] ?: "موقعیت دستی",
                customLatitude = prefs[Keys.CUSTOM_LAT] ?: 35.6892,
                customLongitude = prefs[Keys.CUSTOM_LNG] ?: 51.3890,
                customTzOffsetHours = prefs[Keys.CUSTOM_TZ] ?: 3.5,
                useFajrAsDayBoundary = prefs[Keys.USE_FAJR_BOUNDARY] ?: false,
                dayBoundaryHour = (prefs[Keys.DAY_BOUNDARY_HOUR] ?: 4).coerceIn(0, 6),
                dayBoundaryMinute = (prefs[Keys.DAY_BOUNDARY_MINUTE] ?: 0).coerceIn(0, 59),
                hijriOffsetDays = (prefs[Keys.HIJRI_OFFSET_DAYS] ?: 0).coerceIn(-1, 1),
                duaFontSizeSp = (prefs[Keys.DUA_FONT_SIZE_SP] ?: 22).coerceIn(18, 34),
                duaNightContrast = prefs[Keys.DUA_NIGHT_CONTRAST] ?: false,
                isJournalLockEnabled = prefs[Keys.JOURNAL_LOCK_ENABLED] ?: false,
                isBiometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
                pinHashHex = prefs[Keys.PIN_HASH_HEX] ?: "",
                pinSaltHex = prefs[Keys.PIN_SALT_HEX] ?: "",
                tasbihIsZahraMode = prefs[Keys.TASBIH_IS_ZAHRA] ?: true,
                tasbihPhase = (prefs[Keys.TASBIH_PHASE] ?: 0).coerceIn(0, 2),
                tasbihCount = (prefs[Keys.TASBIH_COUNT] ?: 0).coerceAtLeast(0),
                tasbihFreeTarget = (prefs[Keys.TASBIH_FREE_TARGET] ?: 100).coerceIn(10, 1000)
            )
        }

    suspend fun getCurrentSettings(): UserSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDiscreetMode(enabled: Boolean) {
        dataStore.edit { it[Keys.DISCREET_MODE] = enabled }
    }

    suspend fun setLowEnergyMode(enabled: Boolean) {
        dataStore.edit { it[Keys.LOW_ENERGY_MODE] = enabled }
    }

    suspend fun selectCity(cityId: String) {
        dataStore.edit {
            it[Keys.SELECTED_CITY_ID] = cityId
            it[Keys.USE_CUSTOM_COORDS] = false
        }
    }

    suspend fun saveCustomCoordinates(
        name: String,
        latitude: Double,
        longitude: Double,
        tzOffsetHours: Double
    ) {
        dataStore.edit {
            it[Keys.USE_CUSTOM_COORDS] = true
            it[Keys.CUSTOM_CITY_NAME] = name.ifBlank { "موقعیت دستی" }
            it[Keys.CUSTOM_LAT] = latitude.coerceIn(-65.0, 65.0)
            it[Keys.CUSTOM_LNG] = longitude.coerceIn(-180.0, 180.0)
            it[Keys.CUSTOM_TZ] = tzOffsetHours.coerceIn(-12.0, 14.0)
        }
    }

    suspend fun setDayBoundary(useFajr: Boolean, hour: Int, minute: Int) {
        dataStore.edit {
            it[Keys.USE_FAJR_BOUNDARY] = useFajr
            it[Keys.DAY_BOUNDARY_HOUR] = hour.coerceIn(0, 6)
            it[Keys.DAY_BOUNDARY_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setHijriOffset(offsetDays: Int) {
        dataStore.edit { it[Keys.HIJRI_OFFSET_DAYS] = offsetDays.coerceIn(-1, 1) }
    }

    suspend fun setDuaFontSize(sizeSp: Int) {
        dataStore.edit { it[Keys.DUA_FONT_SIZE_SP] = sizeSp.coerceIn(18, 34) }
    }

    suspend fun setDuaNightContrast(enabled: Boolean) {
        dataStore.edit { it[Keys.DUA_NIGHT_CONTRAST] = enabled }
    }

    suspend fun saveJournalLock(pinHashHex: String, pinSaltHex: String, enableBiometric: Boolean) {
        dataStore.edit {
            it[Keys.JOURNAL_LOCK_ENABLED] = true
            it[Keys.PIN_HASH_HEX] = pinHashHex
            it[Keys.PIN_SALT_HEX] = pinSaltHex
            it[Keys.BIOMETRIC_ENABLED] = enableBiometric
        }
    }

    suspend fun disableJournalLock() {
        dataStore.edit {
            it[Keys.JOURNAL_LOCK_ENABLED] = false
            it[Keys.BIOMETRIC_ENABLED] = false
            it[Keys.PIN_HASH_HEX] = ""
            it[Keys.PIN_SALT_HEX] = ""
        }
    }

    suspend fun saveTasbihState(
        isZahraMode: Boolean,
        phase: Int,
        count: Int,
        freeTarget: Int
    ) {
        dataStore.edit {
            it[Keys.TASBIH_IS_ZAHRA] = isZahraMode
            it[Keys.TASBIH_PHASE] = phase.coerceIn(0, 2)
            it[Keys.TASBIH_COUNT] = count.coerceAtLeast(0)
            it[Keys.TASBIH_FREE_TARGET] = freeTarget.coerceIn(10, 1000)
        }
    }

    /**
     * Restores all non-security user preferences from an imported JSON backup.
     * PIN hash & salt are intentionally never restored across backups per SPEC.md Section 3.5.
     */
    suspend fun restoreNonSecuritySettings(
        themeMode: AppThemeMode,
        isDiscreetMode: Boolean,
        isLowEnergyMode: Boolean,
        selectedCityId: String,
        useCustomCoordinates: Boolean,
        customCityName: String,
        customLatitude: Double,
        customLongitude: Double,
        customTzOffsetHours: Double,
        useFajrAsDayBoundary: Boolean,
        dayBoundaryHour: Int,
        dayBoundaryMinute: Int,
        hijriOffsetDays: Int,
        duaFontSizeSp: Int,
        duaNightContrast: Boolean
    ) {
        dataStore.edit {
            it[Keys.THEME_MODE] = themeMode.name
            it[Keys.DISCREET_MODE] = isDiscreetMode
            it[Keys.LOW_ENERGY_MODE] = isLowEnergyMode
            it[Keys.SELECTED_CITY_ID] = selectedCityId
            it[Keys.USE_CUSTOM_COORDS] = useCustomCoordinates
            it[Keys.CUSTOM_CITY_NAME] = customCityName
            it[Keys.CUSTOM_LAT] = customLatitude
            it[Keys.CUSTOM_LNG] = customLongitude
            it[Keys.CUSTOM_TZ] = customTzOffsetHours
            it[Keys.USE_FAJR_BOUNDARY] = useFajrAsDayBoundary
            it[Keys.DAY_BOUNDARY_HOUR] = dayBoundaryHour.coerceIn(0, 6)
            it[Keys.DAY_BOUNDARY_MINUTE] = dayBoundaryMinute.coerceIn(0, 59)
            it[Keys.HIJRI_OFFSET_DAYS] = hijriOffsetDays.coerceIn(-1, 1)
            it[Keys.DUA_FONT_SIZE_SP] = duaFontSizeSp.coerceIn(18, 34)
            it[Keys.DUA_NIGHT_CONTRAST] = duaNightContrast
        }
    }
}
