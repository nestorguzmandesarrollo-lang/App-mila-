package com.example.bible

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.readingPlansDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "mila_reading_plans")

data class ReadingPlansStoredState(
  val selectedDuration: ReadingPlanDuration = ReadingPlanDuration.ONE_YEAR,
  val completedOneYearDays: Set<Int> = emptySet(),
  val completedSixMonthsDays: Set<Int> = emptySet(),
) {
  fun completedDaysFor(duration: ReadingPlanDuration): Set<Int> =
    when (duration) {
      ReadingPlanDuration.ONE_YEAR -> completedOneYearDays
      ReadingPlanDuration.SIX_MONTHS -> completedSixMonthsDays
    }
}

class ReadingPlanRepository(private val context: Context) {
  private val keySelectedDuration = stringPreferencesKey("reading_plan_selected")
  private val keyCompletedOneYear = stringSetPreferencesKey("reading_plan_completed_one_year")
  private val keyCompletedSixMonths = stringSetPreferencesKey("reading_plan_completed_six_months")

  val storedStateFlow: Flow<ReadingPlansStoredState> =
    context.readingPlansDataStore.data.map { prefs ->
      val selected = ReadingPlanDuration.fromStorageKey(prefs[keySelectedDuration])
      val oneYear = parseDaySet(prefs[keyCompletedOneYear], ReadingPlanDuration.ONE_YEAR.totalDays)
      val sixMonths =
        parseDaySet(prefs[keyCompletedSixMonths], ReadingPlanDuration.SIX_MONTHS.totalDays)
      ReadingPlansStoredState(
        selectedDuration = selected,
        completedOneYearDays = oneYear,
        completedSixMonthsDays = sixMonths,
      )
    }

  suspend fun saveSelectedDuration(duration: ReadingPlanDuration) {
    context.readingPlansDataStore.edit { prefs ->
      prefs[keySelectedDuration] = duration.storageKey
    }
  }

  suspend fun setDayCompleted(
    duration: ReadingPlanDuration,
    dayNumber: Int,
    completed: Boolean,
  ) {
    if (dayNumber !in 1..duration.totalDays) return
    val targetKey = keyFor(duration)
    context.readingPlansDataStore.edit { prefs ->
      val current = prefs[targetKey]?.toMutableSet() ?: mutableSetOf()
      val keyString = dayNumber.toString()
      if (completed) {
        current.add(keyString)
      } else {
        current.remove(keyString)
      }
      prefs[targetKey] = current
    }
  }

  suspend fun resetPlan(duration: ReadingPlanDuration) {
    val targetKey = keyFor(duration)
    context.readingPlansDataStore.edit { prefs ->
      prefs.remove(targetKey)
    }
  }

  private fun keyFor(duration: ReadingPlanDuration): Preferences.Key<Set<String>> =
    when (duration) {
      ReadingPlanDuration.ONE_YEAR -> keyCompletedOneYear
      ReadingPlanDuration.SIX_MONTHS -> keyCompletedSixMonths
    }

  private fun parseDaySet(rawSet: Set<String>?, maxDays: Int): Set<Int> {
    if (rawSet.isNullOrEmpty()) return emptySet()
    return rawSet.mapNotNull { it.toIntOrNull() }.filter { it in 1..maxDays }.toSet()
  }
}
