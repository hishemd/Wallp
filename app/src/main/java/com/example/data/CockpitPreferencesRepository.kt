package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CockpitSettings
import com.example.model.LightingMode
import com.example.model.TempUnit
import com.example.model.WeatherData
import com.example.model.WindUnit
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.cockpitDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "aerodeck_cockpit_prefs")

class CockpitPreferencesRepository(context: Context) {
  private val dataStore = context.applicationContext.cockpitDataStore

  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val weatherAdapter = moshi.adapter(WeatherData::class.java)

  private object Keys {
    val TAIL_SIGN = stringPreferencesKey("tail_sign")
    val CITY_NAME = stringPreferencesKey("city_name")
    val LATITUDE = doublePreferencesKey("latitude")
    val LONGITUDE = doublePreferencesKey("longitude")
    val USE_GPS = booleanPreferencesKey("use_gps")
    val LIGHTING_MODE = stringPreferencesKey("lighting_mode")
    val TEMP_UNIT = stringPreferencesKey("temp_unit")
    val WIND_UNIT = stringPreferencesKey("wind_unit")
    val USE_24H = booleanPreferencesKey("use_24h")
    val ENABLE_MOTION = booleanPreferencesKey("enable_motion")
    val ENABLE_PARALLAX = booleanPreferencesKey("enable_parallax")
    val PANEL_LIGHT_ON = booleanPreferencesKey("panel_light_on")
    val PITCH_ZERO = floatPreferencesKey("pitch_zero")
    val ROLL_ZERO = floatPreferencesKey("roll_zero")
    val SW_RUNNING = booleanPreferencesKey("sw_running")
    val SW_START_MS = longPreferencesKey("sw_start_ms")
    val SW_ACCUM_MS = longPreferencesKey("sw_accum_ms")
    val SHOW_SW_ON_CHRONO = booleanPreferencesKey("show_sw_on_chrono")
    val CACHED_WEATHER_JSON = stringPreferencesKey("cached_weather_json")
  }

  val settingsFlow: Flow<CockpitSettings> =
    dataStore.data
      .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
      .map { prefs ->
        CockpitSettings(
          tailSign = prefs[Keys.TAIL_SIGN] ?: "N300CK",
          cityName = prefs[Keys.CITY_NAME] ?: "Riyadh",
          latitude = prefs[Keys.LATITUDE] ?: 24.7136,
          longitude = prefs[Keys.LONGITUDE] ?: 46.6753,
          useGps = prefs[Keys.USE_GPS] ?: true,
          lightingMode =
            prefs[Keys.LIGHTING_MODE]?.let { runCatching { LightingMode.valueOf(it) }.getOrNull() }
              ?: LightingMode.AUTO,
          tempUnit =
            prefs[Keys.TEMP_UNIT]?.let { runCatching { TempUnit.valueOf(it) }.getOrNull() }
              ?: TempUnit.CELSIUS,
          windUnit =
            prefs[Keys.WIND_UNIT]?.let { runCatching { WindUnit.valueOf(it) }.getOrNull() }
              ?: WindUnit.KTS,
          use24HourClock = prefs[Keys.USE_24H] ?: true,
          enableMotionSensors = prefs[Keys.ENABLE_MOTION] ?: true,
          enableParallax = prefs[Keys.ENABLE_PARALLAX] ?: true,
          panelLightSwitchOn = prefs[Keys.PANEL_LIGHT_ON] ?: false,
          pitchZeroDeg = prefs[Keys.PITCH_ZERO] ?: 0f,
          rollZeroDeg = prefs[Keys.ROLL_ZERO] ?: 0f,
          stopwatchRunning = prefs[Keys.SW_RUNNING] ?: false,
          stopwatchStartEpochMs = prefs[Keys.SW_START_MS] ?: 0L,
          stopwatchAccumulatedMs = prefs[Keys.SW_ACCUM_MS] ?: 0L,
          showStopwatchOnChrono = prefs[Keys.SHOW_SW_ON_CHRONO] ?: false,
        )
      }

  val cachedWeatherFlow: Flow<WeatherData?> =
    dataStore.data
      .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
      .map { prefs ->
        prefs[Keys.CACHED_WEATHER_JSON]?.let { json ->
          runCatching { weatherAdapter.fromJson(json) }.getOrNull()
        }
      }

  suspend fun saveWeather(weather: WeatherData) {
    val json = weatherAdapter.toJson(weather)
    dataStore.edit { prefs -> prefs[Keys.CACHED_WEATHER_JSON] = json }
  }

  suspend fun updateLocation(
    cityName: String,
    latitude: Double,
    longitude: Double,
    useGps: Boolean,
  ) {
    dataStore.edit { prefs ->
      prefs[Keys.CITY_NAME] = cityName
      prefs[Keys.LATITUDE] = latitude
      prefs[Keys.LONGITUDE] = longitude
      prefs[Keys.USE_GPS] = useGps
    }
  }

  suspend fun updateTailSign(tailSign: String) {
    val cleaned = tailSign.trim().uppercase().take(8).ifEmpty { "N300CK" }
    dataStore.edit { prefs -> prefs[Keys.TAIL_SIGN] = cleaned }
  }

  suspend fun updateLightingMode(mode: LightingMode) {
    dataStore.edit { prefs ->
      prefs[Keys.LIGHTING_MODE] = mode.name
      prefs[Keys.PANEL_LIGHT_ON] =
        mode == LightingMode.NIGHT_GREEN ||
          mode == LightingMode.NIGHT_AMBER ||
          mode == LightingMode.NIGHT_BLUE
    }
  }

  suspend fun togglePanelLightSwitch() {
    dataStore.edit { prefs ->
      val current = prefs[Keys.PANEL_LIGHT_ON] ?: false
      val next = !current
      prefs[Keys.PANEL_LIGHT_ON] = next
      prefs[Keys.LIGHTING_MODE] = if (next) LightingMode.NIGHT_AMBER.name else LightingMode.AUTO.name
    }
  }

  suspend fun updateTempUnit(unit: TempUnit) {
    dataStore.edit { prefs -> prefs[Keys.TEMP_UNIT] = unit.name }
  }

  suspend fun updateWindUnit(unit: WindUnit) {
    dataStore.edit { prefs -> prefs[Keys.WIND_UNIT] = unit.name }
  }

  suspend fun updateUse24Hour(use24h: Boolean) {
    dataStore.edit { prefs -> prefs[Keys.USE_24H] = use24h }
  }

  suspend fun updateMotionSensors(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[Keys.ENABLE_MOTION] = enabled }
  }

  suspend fun updateParallax(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[Keys.ENABLE_PARALLAX] = enabled }
  }

  suspend fun calibrateHorizon(pitchZero: Float, rollZero: Float) {
    dataStore.edit { prefs ->
      prefs[Keys.PITCH_ZERO] = pitchZero
      prefs[Keys.ROLL_ZERO] = rollZero
    }
  }

  suspend fun toggleStopwatchRunPause() {
    val now = System.currentTimeMillis()
    dataStore.edit { prefs ->
      val running = prefs[Keys.SW_RUNNING] ?: false
      val start = prefs[Keys.SW_START_MS] ?: 0L
      val accum = prefs[Keys.SW_ACCUM_MS] ?: 0L
      if (running) {
        val delta = if (start > 0L) (now - start).coerceAtLeast(0L) else 0L
        prefs[Keys.SW_ACCUM_MS] = accum + delta
        prefs[Keys.SW_RUNNING] = false
        prefs[Keys.SW_START_MS] = 0L
      } else {
        prefs[Keys.SW_RUNNING] = true
        prefs[Keys.SW_START_MS] = now
        prefs[Keys.SHOW_SW_ON_CHRONO] = true
      }
    }
  }

  suspend fun resetStopwatch() {
    dataStore.edit { prefs ->
      prefs[Keys.SW_RUNNING] = false
      prefs[Keys.SW_START_MS] = 0L
      prefs[Keys.SW_ACCUM_MS] = 0L
    }
  }

  suspend fun toggleChronoDisplayMode() {
    dataStore.edit { prefs ->
      val cur = prefs[Keys.SHOW_SW_ON_CHRONO] ?: false
      prefs[Keys.SHOW_SW_ON_CHRONO] = !cur
    }
  }
}
