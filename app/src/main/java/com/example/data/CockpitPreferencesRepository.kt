package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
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
    val PANEL_LIGHT_ON = booleanPreferencesKey("panel_light_on")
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
          panelLightSwitchOn = prefs[Keys.PANEL_LIGHT_ON] ?: false,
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
      prefs[Keys.PANEL_LIGHT_ON] = mode == LightingMode.NIGHT_GREEN || mode == LightingMode.NIGHT_AMBER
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
}
