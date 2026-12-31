package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlin.math.roundToInt
import com.example.model.ChurchContentConfig
import com.example.model.ChurchData
import com.example.model.FeaturedEventConfig
import com.example.model.LocationConfig
import com.example.model.ScheduleCategory
import com.example.model.ScheduleItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.churchDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "casa_de_paz_content")

/**
 * Puerto de sincronización remota preparado para conectar Firebase Firestore en el futuro.
 * Ejemplo de colección sugerida en Firestore: "churches/casa_de_paz_slt"
 */
interface ChurchRemoteSyncPort {
  suspend fun pushContent(config: ChurchContentConfig)
  suspend fun fetchLatestContent(): ChurchContentConfig?
}

/**
 * Adaptador preparado (sin dependencias obligatorias activas) para conectar Firestore
 * cuando se habilite Firebase en el proyecto.
 */
class PreparedFirestoreChurchSync : ChurchRemoteSyncPort {
  override suspend fun pushContent(config: ChurchContentConfig) {
    // Punto de extensión listo para:
    // FirebaseFirestore.getInstance(databaseId).collection("churches").document("casa_de_paz_slt").set(configMap)
  }

  override suspend fun fetchLatestContent(): ChurchContentConfig? {
    // Punto de extensión listo para leer actualizaciones en tiempo real desde Firestore
    return null
  }
}

/**
 * Repositorio persistente local con Jetpack DataStore Preferences y soporte preparado
 * para sincronización en la nube con Firebase Firestore.
 */
class ChurchContentRepository(
  private val context: Context,
  private val remoteSyncPort: ChurchRemoteSyncPort = PreparedFirestoreChurchSync(),
) {
  companion object {
    const val DEFAULT_FONT_SCALE: Float = 1.0f
    const val MIN_FONT_SCALE: Float = 0.85f
    const val MAX_FONT_SCALE: Float = 1.35f
    const val FONT_SCALE_STEP: Float = 0.1f

    fun normalizeFontScale(raw: Float): Float {
      val clamped = raw.coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE)
      return (clamped * 100f).roundToInt() / 100f
    }

    fun stepFontScale(current: Float, delta: Float): Float {
      val raw = current + delta
      return normalizeFontScale(raw)
    }
  }

  private val keyFeaturedEvent = stringPreferencesKey("featured_event_json")
  private val keyWeeklySchedule = stringPreferencesKey("weekly_schedule_json")
  private val keyLocation = stringPreferencesKey("location_json")
  private val keyDarkMode = booleanPreferencesKey("dark_mode_enabled")
  private val keyGlobalFontScale = floatPreferencesKey("global_font_scale")

  val isDarkModeFlow: Flow<Boolean> =
    context.churchDataStore.data.map { prefs -> prefs[keyDarkMode] ?: false }

  val globalFontScaleFlow: Flow<Float> =
    context.churchDataStore.data.map { prefs ->
      normalizeFontScale(prefs[keyGlobalFontScale] ?: DEFAULT_FONT_SCALE)
    }

  suspend fun setDarkMode(enabled: Boolean) {
    context.churchDataStore.edit { prefs ->
      prefs[keyDarkMode] = enabled
    }
  }

  suspend fun setGlobalFontScale(scale: Float) {
    val normalized = normalizeFontScale(scale)
    context.churchDataStore.edit { prefs ->
      prefs[keyGlobalFontScale] = normalized
    }
  }

  val contentFlow: Flow<ChurchContentConfig> =
    context.churchDataStore.data.map { prefs ->
      val featured =
        prefs[keyFeaturedEvent]?.let(::decodeFeaturedEvent) ?: FeaturedEventConfig()
      val schedule =
        prefs[keyWeeklySchedule]?.let(::decodeScheduleList) ?: ChurchData.weeklySchedule
      val location =
        prefs[keyLocation]?.let(::decodeLocation) ?: LocationConfig()
      ChurchContentConfig(
        featuredEvent = featured,
        weeklySchedule = schedule,
        location = location,
      )
    }

  suspend fun saveContent(config: ChurchContentConfig) {
    context.churchDataStore.edit { prefs ->
      prefs[keyFeaturedEvent] = encodeFeaturedEvent(config.featuredEvent)
      prefs[keyWeeklySchedule] = encodeScheduleList(config.weeklySchedule)
      prefs[keyLocation] = encodeLocation(config.location)
    }
    runCatching { remoteSyncPort.pushContent(config) }
  }

  suspend fun resetDefaults() {
    context.churchDataStore.edit { prefs ->
      prefs.remove(keyFeaturedEvent)
      prefs.remove(keyWeeklySchedule)
      prefs.remove(keyLocation)
    }
  }

  private fun encodeFeaturedEvent(event: FeaturedEventConfig): String =
    JSONObject()
      .put("useAutoTodaySchedule", event.useAutoTodaySchedule)
      .put("dayLabel", event.dayLabel)
      .put("timeLabel", event.timeLabel)
      .put("title", event.title)
      .put("subtitleAndLocation", event.subtitleAndLocation)
      .toString()

  private fun decodeFeaturedEvent(raw: String): FeaturedEventConfig? =
    runCatching {
      val obj = JSONObject(raw)
      FeaturedEventConfig(
        useAutoTodaySchedule = obj.optBoolean("useAutoTodaySchedule", true),
        dayLabel = obj.optString("dayLabel", ""),
        timeLabel = obj.optString("timeLabel", ""),
        title = obj.optString("title", ""),
        subtitleAndLocation = obj.optString("subtitleAndLocation", ""),
      )
    }.getOrNull()

  private fun encodeScheduleList(items: List<ScheduleItem>): String {
    val array = JSONArray()
    items.forEach { item ->
      val timesArray = JSONArray()
      item.times.forEach { timesArray.put(it) }
      array.put(
        JSONObject()
          .put("id", item.id)
          .put("dayOfWeekCalendar", item.dayOfWeekCalendar)
          .put("dayName", item.dayName)
          .put("dayShort", item.dayShort)
          .put("times", timesArray)
          .put("title", item.title)
          .put("subtitle", item.subtitle)
          .put("location", item.location)
          .put("category", item.category.name)
          .put("description", item.description)
      )
    }
    return array.toString()
  }

  private fun decodeScheduleList(raw: String): List<ScheduleItem>? =
    runCatching {
      val array = JSONArray(raw)
      val list = ArrayList<ScheduleItem>(array.length())
      for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        val timesArray = obj.optJSONArray("times") ?: JSONArray()
        val times = (0 until timesArray.length()).map { timesArray.getString(it) }
        val categoryName = obj.optString("category", ScheduleCategory.SERVICIO.name)
        val category =
          ScheduleCategory.entries.firstOrNull { it.name == categoryName }
            ?: ScheduleCategory.SERVICIO
        list.add(
          ScheduleItem(
            id = obj.getString("id"),
            dayOfWeekCalendar = obj.getInt("dayOfWeekCalendar"),
            dayName = obj.getString("dayName"),
            dayShort = obj.getString("dayShort"),
            times = times,
            title = obj.getString("title"),
            subtitle = obj.getString("subtitle"),
            location = obj.getString("location"),
            category = category,
            description = obj.getString("description"),
          )
        )
      }
      list
    }.getOrNull()

  private fun encodeLocation(location: LocationConfig): String =
    JSONObject()
      .put("addressLine", location.addressLine)
      .put("neighborhood", location.neighborhood)
      .put("cityState", location.cityState)
      .put("mapsLinkOrQuery", location.mapsLinkOrQuery)
      .toString()

  private fun decodeLocation(raw: String): LocationConfig? =
    runCatching {
      val obj = JSONObject(raw)
      val savedAddress = obj.optString("addressLine", ChurchData.ADDRESS_DISPLAY)
      val savedQuery = obj.optString("mapsLinkOrQuery", ChurchData.MAPS_QUERY)
      if (savedAddress.contains("Independencia No. 76", ignoreCase = true) ||
        savedQuery.contains("Independencia 76", ignoreCase = true)
      ) {
        return@runCatching LocationConfig()
      }
      LocationConfig(
        addressLine = savedAddress,
        neighborhood = obj.optString("neighborhood", ChurchData.NEIGHBORHOOD_DISPLAY),
        cityState = obj.optString("cityState", ChurchData.CITY_STATE_DISPLAY),
        mapsLinkOrQuery = savedQuery,
      )
    }.getOrNull()
}
