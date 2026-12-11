package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.UserPreferencesEntity
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPreferencesState
import com.example.domain.model.WeekStartDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "celebrate_prefs")

class UserPreferencesDataStore(private val context: Context) {

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val DEFAULT_NOTIFY_HOUR = intPreferencesKey("default_notify_hour")
    val DEFAULT_NOTIFY_MINUTE = intPreferencesKey("default_notify_minute")
    val DEFAULT_NOTIFY_ON_DAY = booleanPreferencesKey("default_notify_on_day")
    val DEFAULT_NOTIFY_1D = booleanPreferencesKey("default_notify_1d")
    val DEFAULT_NOTIFY_3D = booleanPreferencesKey("default_notify_3d")
    val DEFAULT_NOTIFY_7D = booleanPreferencesKey("default_notify_7d")
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
    val FIRST_DAY_OF_WEEK = stringPreferencesKey("first_day_of_week")
    val DEMO_MODE_ENABLED = booleanPreferencesKey("demo_mode_enabled")
  }

  val preferencesFlow: Flow<UserPreferencesState> = context.dataStore.data.map { prefs ->
    UserPreferencesState(
      themeMode = runCatching {
        ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
      }.getOrDefault(ThemeMode.SYSTEM),
      defaultNotifyHour = prefs[Keys.DEFAULT_NOTIFY_HOUR] ?: 9,
      defaultNotifyMinute = prefs[Keys.DEFAULT_NOTIFY_MINUTE] ?: 0,
      defaultNotifyOnDay = prefs[Keys.DEFAULT_NOTIFY_ON_DAY] ?: true,
      defaultNotifyOneDayBefore = prefs[Keys.DEFAULT_NOTIFY_1D] ?: true,
      defaultNotifyThreeDaysBefore = prefs[Keys.DEFAULT_NOTIFY_3D] ?: false,
      defaultNotifySevenDaysBefore = prefs[Keys.DEFAULT_NOTIFY_7D] ?: false,
      soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
      vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
      firstDayOfWeek = runCatching {
        WeekStartDay.valueOf(prefs[Keys.FIRST_DAY_OF_WEEK] ?: WeekStartDay.MONDAY.name)
      }.getOrDefault(WeekStartDay.MONDAY),
      demoModeEnabled = prefs[Keys.DEMO_MODE_ENABLED] ?: false,
    )
  }

  suspend fun getCurrent(): UserPreferencesState = preferencesFlow.first()

  suspend fun update(transform: (UserPreferencesState) -> UserPreferencesState): UserPreferencesState {
    var updated = getCurrent()
    context.dataStore.edit { prefs ->
      val next = transform(
        UserPreferencesState(
          themeMode = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
          }.getOrDefault(ThemeMode.SYSTEM),
          defaultNotifyHour = prefs[Keys.DEFAULT_NOTIFY_HOUR] ?: 9,
          defaultNotifyMinute = prefs[Keys.DEFAULT_NOTIFY_MINUTE] ?: 0,
          defaultNotifyOnDay = prefs[Keys.DEFAULT_NOTIFY_ON_DAY] ?: true,
          defaultNotifyOneDayBefore = prefs[Keys.DEFAULT_NOTIFY_1D] ?: true,
          defaultNotifyThreeDaysBefore = prefs[Keys.DEFAULT_NOTIFY_3D] ?: false,
          defaultNotifySevenDaysBefore = prefs[Keys.DEFAULT_NOTIFY_7D] ?: false,
          soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
          vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
          firstDayOfWeek = runCatching {
            WeekStartDay.valueOf(prefs[Keys.FIRST_DAY_OF_WEEK] ?: WeekStartDay.MONDAY.name)
          }.getOrDefault(WeekStartDay.MONDAY),
          demoModeEnabled = prefs[Keys.DEMO_MODE_ENABLED] ?: false,
        )
      )
      updated = next
      prefs[Keys.THEME_MODE] = next.themeMode.name
      prefs[Keys.DEFAULT_NOTIFY_HOUR] = next.defaultNotifyHour
      prefs[Keys.DEFAULT_NOTIFY_MINUTE] = next.defaultNotifyMinute
      prefs[Keys.DEFAULT_NOTIFY_ON_DAY] = next.defaultNotifyOnDay
      prefs[Keys.DEFAULT_NOTIFY_1D] = next.defaultNotifyOneDayBefore
      prefs[Keys.DEFAULT_NOTIFY_3D] = next.defaultNotifyThreeDaysBefore
      prefs[Keys.DEFAULT_NOTIFY_7D] = next.defaultNotifySevenDaysBefore
      prefs[Keys.SOUND_ENABLED] = next.soundEnabled
      prefs[Keys.VIBRATION_ENABLED] = next.vibrationEnabled
      prefs[Keys.FIRST_DAY_OF_WEEK] = next.firstDayOfWeek.name
      prefs[Keys.DEMO_MODE_ENABLED] = next.demoModeEnabled
    }
    return updated
  }
}

fun UserPreferencesState.toEntity(): UserPreferencesEntity = UserPreferencesEntity(
  id = 1,
  themeMode = themeMode,
  defaultNotifyHour = defaultNotifyHour,
  defaultNotifyMinute = defaultNotifyMinute,
  defaultNotifyOnDay = defaultNotifyOnDay,
  defaultNotifyOneDayBefore = defaultNotifyOneDayBefore,
  defaultNotifyThreeDaysBefore = defaultNotifyThreeDaysBefore,
  defaultNotifySevenDaysBefore = defaultNotifySevenDaysBefore,
  soundEnabled = soundEnabled,
  vibrationEnabled = vibrationEnabled,
  firstDayOfWeek = firstDayOfWeek,
  demoModeEnabled = demoModeEnabled,
)
