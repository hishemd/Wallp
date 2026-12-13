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
import com.example.model.AvionicsAccent
import com.example.model.CockpitSettings
import com.example.model.FcuDisplayMode
import com.example.model.LightingMode
import com.example.model.NdRangeMode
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
    val AVIONICS_ACCENT = stringPreferencesKey("avionics_accent")
    val FCU_DISPLAY_MODE = stringPreferencesKey("fcu_display_mode")
    val ND_RANGE_MODE = stringPreferencesKey("nd_range_mode")
    val COMPASS_HEADING_UP = booleanPreferencesKey("compass_heading_up")
    val TEMP_UNIT = stringPreferencesKey("temp_unit")
    val WIND_UNIT = stringPreferencesKey("wind_unit")
    val USE_24H = booleanPreferencesKey("use_24h")
    val SHOW_CLOCK_SECONDS = booleanPreferencesKey("show_clock_seconds")
    val ENABLE_MOTION = booleanPreferencesKey("enable_motion")
    val ENABLE_PARALLAX = booleanPreferencesKey("enable_parallax")
    val PARALLAX_INTENSITY = floatPreferencesKey("parallax_intensity")
    val ENABLE_GLASS_GLARE = booleanPreferencesKey("enable_glass_glare")
    val ENABLE_SCANLINES = booleanPreferencesKey("enable_scanlines")
    val DISPLAY_BRIGHTNESS = floatPreferencesKey("display_brightness")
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
          tailSign = prefs[Keys.TAIL_SIGN] ?: "A320",
          cityName = prefs[Keys.CITY_NAME] ?: "Riyadh",
          latitude = prefs[Keys.LATITUDE] ?: 24.7136,
          longitude = prefs[Keys.LONGITUDE] ?: 46.6753,
          useGps = prefs[Keys.USE_GPS] ?: true,
          lightingMode =
            prefs[Keys.LIGHTING_MODE]?.let { runCatching { LightingMode.valueOf(it) }.getOrNull() }
              ?: LightingMode.AUTO,
          avionicsAccent =
            prefs[Keys.AVIONICS_ACCENT]?.let {
              runCatching { AvionicsAccent.valueOf(it) }.getOrNull()
            } ?: AvionicsAccent.AIRBUS_CLASSIC,
          fcuDisplayMode =
            prefs[Keys.FCU_DISPLAY_MODE]?.let {
              runCatching { FcuDisplayMode.valueOf(it) }.getOrNull()
            } ?: FcuDisplayMode.FLIGHT_WX,
          ndRangeMode =
            prefs[Keys.ND_RANGE_MODE]?.let { runCatching { NdRangeMode.valueOf(it) }.getOrNull() }
              ?: NdRangeMode.NM_80,
          compassHeadingUp = prefs[Keys.COMPASS_HEADING_UP] ?: true,
          tempUnit =
            prefs[Keys.TEMP_UNIT]?.let { runCatching { TempUnit.valueOf(it) }.getOrNull() }
              ?: TempUnit.CELSIUS,
          windUnit =
            prefs[Keys.WIND_UNIT]?.let { runCatching { WindUnit.valueOf(it) }.getOrNull() }
              ?: WindUnit.KTS,
          use24HourClock = prefs[Keys.USE_24H] ?: true,
          showClockSeconds = prefs[Keys.SHOW_CLOCK_SECONDS] ?: true,
          enableMotionSensors = prefs[Keys.ENABLE_MOTION] ?: true,
          enableParallax = prefs[Keys.ENABLE_PARALLAX] ?: true,
          parallaxIntensity = (prefs[Keys.PARALLAX_INTENSITY] ?: 1.0f).coerceIn(0.4f, 2.0f),
          enableGlassGlare = prefs[Keys.ENABLE_GLASS_GLARE] ?: true,
          enableScanlines = prefs[Keys.ENABLE_SCANLINES] ?: true,
          displayBrightness = (prefs[Keys.DISPLAY_BRIGHTNESS] ?: 1.0f).coerceIn(0.6f, 1.3f),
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
    val cleaned = tailSign.trim().uppercase().take(8).ifEmpty { "A320" }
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

  suspend fun updateAvionicsAccent(accent: AvionicsAccent) {
    dataStore.edit { prefs -> prefs[Keys.AVIONICS_ACCENT] = accent.name }
  }

  suspend fun updateFcuDisplayMode(mode: FcuDisplayMode) {
    dataStore.edit { prefs -> prefs[Keys.FCU_DISPLAY_MODE] = mode.name }
  }

  suspend fun updateNdRangeMode(range: NdRangeMode) {
    dataStore.edit { prefs -> prefs[Keys.ND_RANGE_MODE] = range.name }
  }

  suspend fun updateCompassHeadingUp(headingUp: Boolean) {
    dataStore.edit { prefs -> prefs[Keys.COMPASS_HEADING_UP] = headingUp }
  }

  suspend fun updateShowClockSeconds(showSeconds: Boolean) {
    dataStore.edit { prefs -> prefs[Keys.SHOW_CLOCK_SECONDS] = showSeconds }
  }

  suspend fun updateParallaxIntensity(intensity: Float) {
    dataStore.edit { prefs -> prefs[Keys.PARALLAX_INTENSITY] = intensity.coerceIn(0.4f, 2.0f) }
  }

  suspend fun updateGlassGlare(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[Keys.ENABLE_GLASS_GLARE] = enabled }
  }

  suspend fun updateScanlines(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[Keys.ENABLE_SCANLINES] = enabled }
  }

  suspend fun updateDisplayBrightness(brightness: Float) {
    dataStore.edit { prefs -> prefs[Keys.DISPLAY_BRIGHTNESS] = brightness.coerceIn(0.6f, 1.3f) }
  }

  suspend fun toggleChronoDisplayMode() {
    dataStore.edit { prefs ->
      val cur = prefs[Keys.SHOW_SW_ON_CHRONO] ?: false
      prefs[Keys.SHOW_SW_ON_CHRONO] = !cur
    }
  }
}
