package com.example.notifications

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dailyReflectionPrefsDataStore by
  preferencesDataStore(name = "daily_reflection_prefs")

data class DailyReflectionNotificationPrefs(
  val enabled: Boolean = false,
  val hour: Int = DEFAULT_HOUR,
  val minute: Int = DEFAULT_MINUTE,
  val lastNotifiedDateKey: String = "",
  val lastReadDateKey: String = "",
  val lastBannerDismissedDateKey: String = "",
) {
  companion object {
    const val DEFAULT_HOUR = 8
    const val DEFAULT_MINUTE = 0
  }
}

class DailyReflectionNotificationStore(context: Context) {
  private val appContext = context.applicationContext

  private object Keys {
    val ENABLED = booleanPreferencesKey("daily_reflection_enabled")
    val HOUR = intPreferencesKey("daily_reflection_hour")
    val MINUTE = intPreferencesKey("daily_reflection_minute")
    val LAST_NOTIFIED_DATE = stringPreferencesKey("daily_reflection_last_notified_date")
    val LAST_READ_DATE = stringPreferencesKey("daily_reflection_last_read_date")
    val LAST_BANNER_DISMISSED_DATE =
      stringPreferencesKey("daily_reflection_last_banner_dismissed_date")
  }

  val prefsFlow: Flow<DailyReflectionNotificationPrefs> =
    appContext.dailyReflectionPrefsDataStore.data.map { prefs ->
      DailyReflectionNotificationPrefs(
        enabled = prefs[Keys.ENABLED] ?: false,
        hour =
          (prefs[Keys.HOUR] ?: DailyReflectionNotificationPrefs.DEFAULT_HOUR).coerceIn(0, 23),
        minute =
          (prefs[Keys.MINUTE] ?: DailyReflectionNotificationPrefs.DEFAULT_MINUTE).coerceIn(0, 59),
        lastNotifiedDateKey = prefs[Keys.LAST_NOTIFIED_DATE].orEmpty(),
        lastReadDateKey = prefs[Keys.LAST_READ_DATE].orEmpty(),
        lastBannerDismissedDateKey = prefs[Keys.LAST_BANNER_DISMISSED_DATE].orEmpty(),
      )
    }

  suspend fun getPrefs(): DailyReflectionNotificationPrefs = prefsFlow.first()

  suspend fun setEnabled(enabled: Boolean): DailyReflectionNotificationPrefs {
    var updated = getPrefs()
    appContext.dailyReflectionPrefsDataStore.edit { prefs ->
      prefs[Keys.ENABLED] = enabled
      if (!prefs.contains(Keys.HOUR)) {
        prefs[Keys.HOUR] = DailyReflectionNotificationPrefs.DEFAULT_HOUR
      }
      if (!prefs.contains(Keys.MINUTE)) {
        prefs[Keys.MINUTE] = DailyReflectionNotificationPrefs.DEFAULT_MINUTE
      }
      updated =
        DailyReflectionNotificationPrefs(
          enabled = enabled,
          hour =
            (prefs[Keys.HOUR] ?: DailyReflectionNotificationPrefs.DEFAULT_HOUR).coerceIn(0, 23),
          minute =
            (prefs[Keys.MINUTE] ?: DailyReflectionNotificationPrefs.DEFAULT_MINUTE).coerceIn(0, 59),
          lastNotifiedDateKey = prefs[Keys.LAST_NOTIFIED_DATE].orEmpty(),
          lastReadDateKey = prefs[Keys.LAST_READ_DATE].orEmpty(),
          lastBannerDismissedDateKey = prefs[Keys.LAST_BANNER_DISMISSED_DATE].orEmpty(),
        )
    }
    return updated
  }

  suspend fun setTime(hour: Int, minute: Int): DailyReflectionNotificationPrefs {
    val safeHour = hour.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    var updated = getPrefs()
    appContext.dailyReflectionPrefsDataStore.edit { prefs ->
      prefs[Keys.HOUR] = safeHour
      prefs[Keys.MINUTE] = safeMinute
      updated =
        DailyReflectionNotificationPrefs(
          enabled = prefs[Keys.ENABLED] ?: false,
          hour = safeHour,
          minute = safeMinute,
          lastNotifiedDateKey = prefs[Keys.LAST_NOTIFIED_DATE].orEmpty(),
          lastReadDateKey = prefs[Keys.LAST_READ_DATE].orEmpty(),
          lastBannerDismissedDateKey = prefs[Keys.LAST_BANNER_DISMISSED_DATE].orEmpty(),
        )
    }
    return updated
  }

  suspend fun markNotifiedToday(dateKey: String = localDateKey()) {
    appContext.dailyReflectionPrefsDataStore.edit { prefs ->
      prefs[Keys.LAST_NOTIFIED_DATE] = dateKey
    }
  }

  suspend fun markReadToday(dateKey: String = localDateKey()) {
    appContext.dailyReflectionPrefsDataStore.edit { prefs ->
      prefs[Keys.LAST_READ_DATE] = dateKey
    }
  }

  suspend fun markBannerDismissedToday(dateKey: String = localDateKey()) {
    appContext.dailyReflectionPrefsDataStore.edit { prefs ->
      prefs[Keys.LAST_BANNER_DISMISSED_DATE] = dateKey
    }
  }

  companion object {
    fun localDateKey(
      nowMillis: Long = System.currentTimeMillis(),
      timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
      val cal =
        Calendar.getInstance(timeZone).apply {
          timeInMillis = nowMillis
        }
      return String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
      )
    }

    fun computeNextTriggerAtMillis(
      hour: Int,
      minute: Int,
      nowMillis: Long = System.currentTimeMillis(),
      lastNotifiedDateKey: String = "",
      timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
      val safeHour = hour.coerceIn(0, 23)
      val safeMinute = minute.coerceIn(0, 59)
      val todayKey = localDateKey(nowMillis, timeZone)
      val candidate =
        Calendar.getInstance(timeZone).apply {
          timeInMillis = nowMillis
          set(Calendar.HOUR_OF_DAY, safeHour)
          set(Calendar.MINUTE, safeMinute)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
      if (candidate.timeInMillis <= nowMillis || lastNotifiedDateKey == todayKey) {
        candidate.add(Calendar.DAY_OF_YEAR, 1)
      }
      return candidate.timeInMillis
    }

    fun isDueTodayAndUnnotified(
      prefs: DailyReflectionNotificationPrefs,
      nowMillis: Long = System.currentTimeMillis(),
      timeZone: TimeZone = TimeZone.getDefault(),
    ): Boolean {
      if (!prefs.enabled) return false
      val todayKey = localDateKey(nowMillis, timeZone)
      if (prefs.lastNotifiedDateKey == todayKey) return false
      val scheduledToday =
        Calendar.getInstance(timeZone).apply {
          timeInMillis = nowMillis
          set(Calendar.HOUR_OF_DAY, prefs.hour.coerceIn(0, 23))
          set(Calendar.MINUTE, prefs.minute.coerceIn(0, 59))
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
      return nowMillis >= scheduledToday.timeInMillis
    }

    fun formatTime12Hour(hour: Int, minute: Int): String {
      val safeHour = hour.coerceIn(0, 23)
      val safeMinute = minute.coerceIn(0, 59)
      val isPm = safeHour >= 12
      val hour12 =
        when (val mod = safeHour % 12) {
          0 -> 12
          else -> mod
        }
      val suffix = if (isPm) "p. m." else "a. m."
      return String.format(Locale.US, "%d:%02d %s", hour12, safeMinute, suffix)
    }
  }
}
