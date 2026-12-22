package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "better_life_prefs")

enum class ThemeMode {
    LIGHT,
    DARK,
}

data class UserPreferences(
    val userName: String = "",
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val waterTargetMl: Int = 2500,
    val pomodoroFocusMinutes: Int = 25,
    val pomodoroShortBreakMinutes: Int = 5,
    val pomodoroLongBreakMinutes: Int = 15,
    val notificationsEnabled: Boolean = true,
    val prayerNotificationsEnabled: Boolean = false,
    val prayerMethod: String = "KARACHI",
    val prayerMadhab: String = "HANAFI",
    val prayerUseGps: Boolean = false,
    val prayerCityName: String = "Karachi, Pakistan",
    val prayerLatitude: Double = 24.8607,
    val prayerLongitude: Double = 67.0011,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WATER_TARGET_ML = intPreferencesKey("water_target_ml")
        val POMODORO_FOCUS = intPreferencesKey("pomodoro_focus_minutes")
        val POMODORO_SHORT_BREAK = intPreferencesKey("pomodoro_short_break_minutes")
        val POMODORO_LONG_BREAK = intPreferencesKey("pomodoro_long_break_minutes")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val PRAYER_NOTIFICATIONS_ENABLED = booleanPreferencesKey("prayer_notifications_enabled")
        val PRAYER_METHOD = stringPreferencesKey("prayer_method")
        val PRAYER_MADHAB = stringPreferencesKey("prayer_madhab")
        val PRAYER_USE_GPS = booleanPreferencesKey("prayer_use_gps")
        val PRAYER_CITY_NAME = stringPreferencesKey("prayer_city_name")
        val PRAYER_LATITUDE = doublePreferencesKey("prayer_latitude")
        val PRAYER_LONGITUDE = doublePreferencesKey("prayer_longitude")
    }

    val userPreferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            userName = prefs[Keys.USER_NAME] ?: "",
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                runCatching { ThemeMode.valueOf(name) }.getOrNull()
            } ?: ThemeMode.LIGHT,
            waterTargetMl = prefs[Keys.WATER_TARGET_ML] ?: 2500,
            pomodoroFocusMinutes = prefs[Keys.POMODORO_FOCUS] ?: 25,
            pomodoroShortBreakMinutes = prefs[Keys.POMODORO_SHORT_BREAK] ?: 5,
            pomodoroLongBreakMinutes = prefs[Keys.POMODORO_LONG_BREAK] ?: 15,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            prayerNotificationsEnabled = prefs[Keys.PRAYER_NOTIFICATIONS_ENABLED] ?: false,
            prayerMethod = prefs[Keys.PRAYER_METHOD] ?: "KARACHI",
            prayerMadhab = prefs[Keys.PRAYER_MADHAB] ?: "HANAFI",
            prayerUseGps = prefs[Keys.PRAYER_USE_GPS] ?: false,
            prayerCityName = prefs[Keys.PRAYER_CITY_NAME] ?: "Karachi, Pakistan",
            prayerLatitude = prefs[Keys.PRAYER_LATITUDE] ?: 24.8607,
            prayerLongitude = prefs[Keys.PRAYER_LONGITUDE] ?: 67.0011,
        )
    }

    suspend fun setUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun toggleTheme() {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
            prefs[Keys.THEME_MODE] = if (current == ThemeMode.DARK.name) {
                ThemeMode.LIGHT.name
            } else {
                ThemeMode.DARK.name
            }
        }
    }

    suspend fun setWaterTargetMl(targetMl: Int) {
        context.dataStore.edit { it[Keys.WATER_TARGET_ML] = targetMl.coerceIn(500, 10000) }
    }

    suspend fun setPomodoroDurations(focus: Int, shortBreak: Int, longBreak: Int) {
        context.dataStore.edit {
            it[Keys.POMODORO_FOCUS] = focus.coerceIn(1, 180)
            it[Keys.POMODORO_SHORT_BREAK] = shortBreak.coerceIn(1, 60)
            it[Keys.POMODORO_LONG_BREAK] = longBreak.coerceIn(1, 90)
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setPrayerNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRAYER_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setPrayerMethod(method: String) {
        context.dataStore.edit { it[Keys.PRAYER_METHOD] = method }
    }

    suspend fun setPrayerMadhab(madhab: String) {
        context.dataStore.edit { it[Keys.PRAYER_MADHAB] = madhab }
    }

    suspend fun setPrayerLocation(useGps: Boolean, cityName: String, lat: Double, lon: Double) {
        context.dataStore.edit {
            it[Keys.PRAYER_USE_GPS] = useGps
            it[Keys.PRAYER_CITY_NAME] = cityName
            it[Keys.PRAYER_LATITUDE] = lat
            it[Keys.PRAYER_LONGITUDE] = lon
        }
    }

    suspend fun resetAllPreferences() {
        context.dataStore.edit { it.clear() }
    }
}
