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
import com.example.model.CockpitPreset
import com.example.model.CockpitSettings
import com.example.model.CoordFormat
import com.example.model.FcuDisplayMode
import com.example.model.FplnBottomMode
import com.example.model.LightingMode
import com.example.model.NdRangeMode
import com.example.model.PressureUnit
import com.example.model.RadarSweepSpeed
import com.example.model.TempUnit
import com.example.model.WallpaperFpsMode
import com.example.model.WeatherData
import com.example.model.WeatherRefreshInterval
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
    val PRESSURE_UNIT = stringPreferencesKey("pressure_unit")
    val COORD_FORMAT = stringPreferencesKey("coord_format")
    val RADAR_SWEEP_SPEED = stringPreferencesKey("radar_sweep_speed")
    val WALLPAPER_FPS_MODE = stringPreferencesKey("wallpaper_fps_mode")
    val WEATHER_REFRESH_INTERVAL = stringPreferencesKey("weather_refresh_interval")
    val FPLN_BOTTOM_MODE = stringPreferencesKey("fpln_bottom_mode")
    val USE_24H = booleanPreferencesKey("use_24h")
    val SHOW_CLOCK_SECONDS = booleanPreferencesKey("show_clock_seconds")
    val ENABLE_MOTION = booleanPreferencesKey("enable_motion")
    val ENABLE_PARALLAX = booleanPreferencesKey("enable_parallax")
    val PARALLAX_INTENSITY = floatPreferencesKey("parallax_intensity")
    val ENABLE_GLASS_GLARE = booleanPreferencesKey("enable_glass_glare")
    val ENABLE_SCANLINES = booleanPreferencesKey("enable_scanlines")
    val ENABLE_WEATHER_EFFECTS = booleanPreferencesKey("enable_weather_effects")
    val ENABLE_HARDWARE_LEDS = booleanPreferencesKey("enable_hardware_leds")
    val VIGNETTE_STRENGTH = floatPreferencesKey("vignette_strength")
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
          pressureUnit =
            prefs[Keys.PRESSURE_UNIT]?.let { runCatching { PressureUnit.valueOf(it) }.getOrNull() }
              ?: PressureUnit.HPA,
          coordFormat =
            prefs[Keys.COORD_FORMAT]?.let { runCatching { CoordFormat.valueOf(it) }.getOrNull() }
              ?: CoordFormat.DMS,
          radarSweepSpeed =
            prefs[Keys.RADAR_SWEEP_SPEED]?.let {
              runCatching { RadarSweepSpeed.valueOf(it) }.getOrNull()
            } ?: RadarSweepSpeed.NORMAL,
          wallpaperFpsMode =
            prefs[Keys.WALLPAPER_FPS_MODE]?.let {
              runCatching { WallpaperFpsMode.valueOf(it) }.getOrNull()
            } ?: WallpaperFpsMode.SMOOTH_20,
          weatherRefreshInterval =
            prefs[Keys.WEATHER_REFRESH_INTERVAL]?.let {
              runCatching { WeatherRefreshInterval.valueOf(it) }.getOrNull()
            } ?: WeatherRefreshInterval.MIN_30,
          fplnBottomMode =
            prefs[Keys.FPLN_BOTTOM_MODE]?.let {
              runCatching { FplnBottomMode.valueOf(it) }.getOrNull()
            } ?: FplnBottomMode.SUN_BATTERY,
          use24HourClock = prefs[Keys.USE_24H] ?: true,
          showClockSeconds = prefs[Keys.SHOW_CLOCK_SECONDS] ?: true,
          enableMotionSensors = prefs[Keys.ENABLE_MOTION] ?: true,
          enableParallax = prefs[Keys.ENABLE_PARALLAX] ?: true,
          parallaxIntensity = (prefs[Keys.PARALLAX_INTENSITY] ?: 1.0f).coerceIn(0.4f, 2.0f),
          enableGlassGlare = prefs[Keys.ENABLE_GLASS_GLARE] ?: true,
          enableScanlines = prefs[Keys.ENABLE_SCANLINES] ?: true,
          enableWeatherEffects = prefs[Keys.ENABLE_WEATHER_EFFECTS] ?: true,
          enableHardwareLeds = prefs[Keys.ENABLE_HARDWARE_LEDS] ?: true,
          vignetteStrength = (prefs[Keys.VIGNETTE_STRENGTH] ?: 0.55f).coerceIn(0f, 1.0f),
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

  suspend fun updatePressureUnit(unit: PressureUnit) {
    dataStore.edit { prefs -> prefs[Keys.PRESSURE_UNIT] = unit.name }
  }

  suspend fun updateCoordFormat(format: CoordFormat) {
    dataStore.edit { prefs -> prefs[Keys.COORD_FORMAT] = format.name }
  }

  suspend fun updateRadarSweepSpeed(speed: RadarSweepSpeed) {
    dataStore.edit { prefs -> prefs[Keys.RADAR_SWEEP_SPEED] = speed.name }
  }

  suspend fun updateWallpaperFpsMode(mode: WallpaperFpsMode) {
    dataStore.edit { prefs -> prefs[Keys.WALLPAPER_FPS_MODE] = mode.name }
  }

  suspend fun updateWeatherRefreshInterval(interval: WeatherRefreshInterval) {
    dataStore.edit { prefs -> prefs[Keys.WEATHER_REFRESH_INTERVAL] = interval.name }
  }

  suspend fun updateFplnBottomMode(mode: FplnBottomMode) {
    dataStore.edit { prefs -> prefs[Keys.FPLN_BOTTOM_MODE] = mode.name }
  }

  suspend fun updateWeatherEffects(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[Keys.ENABLE_WEATHER_EFFECTS] = enabled }
  }

  suspend fun updateHardwareLeds(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[Keys.ENABLE_HARDWARE_LEDS] = enabled }
  }

  suspend fun updateVignetteStrength(strength: Float) {
    dataStore.edit { prefs -> prefs[Keys.VIGNETTE_STRENGTH] = strength.coerceIn(0f, 1.0f) }
  }

  suspend fun applyPreset(preset: CockpitPreset) {
    dataStore.edit { prefs ->
      when (preset) {
        CockpitPreset.AIRBUS_DAY -> {
          prefs[Keys.AVIONICS_ACCENT] = AvionicsAccent.AIRBUS_CLASSIC.name
          prefs[Keys.LIGHTING_MODE] = LightingMode.DAY.name
          prefs[Keys.PANEL_LIGHT_ON] = false
          prefs[Keys.DISPLAY_BRIGHTNESS] = 1.08f
          prefs[Keys.ENABLE_GLASS_GLARE] = true
          prefs[Keys.ENABLE_SCANLINES] = false
          prefs[Keys.VIGNETTE_STRENGTH] = 0.35f
        }
        CockpitPreset.NVG_STEALTH -> {
          prefs[Keys.AVIONICS_ACCENT] = AvionicsAccent.EMERALD_HUD.name
          prefs[Keys.LIGHTING_MODE] = LightingMode.NIGHT_GREEN.name
          prefs[Keys.PANEL_LIGHT_ON] = true
          prefs[Keys.DISPLAY_BRIGHTNESS] = 0.90f
          prefs[Keys.ENABLE_GLASS_GLARE] = false
          prefs[Keys.ENABLE_SCANLINES] = true
          prefs[Keys.VIGNETTE_STRENGTH] = 0.78f
        }
        CockpitPreset.AMBER_NIGHT -> {
          prefs[Keys.AVIONICS_ACCENT] = AvionicsAccent.SOLAR_AMBER.name
          prefs[Keys.LIGHTING_MODE] = LightingMode.NIGHT_AMBER.name
          prefs[Keys.PANEL_LIGHT_ON] = true
          prefs[Keys.DISPLAY_BRIGHTNESS] = 1.05f
          prefs[Keys.ENABLE_GLASS_GLARE] = true
          prefs[Keys.ENABLE_SCANLINES] = true
          prefs[Keys.VIGNETTE_STRENGTH] = 0.65f
        }
        CockpitPreset.CYBER_RADAR -> {
          prefs[Keys.AVIONICS_ACCENT] = AvionicsAccent.CYBER_CYAN.name
          prefs[Keys.LIGHTING_MODE] = LightingMode.NIGHT_BLUE.name
          prefs[Keys.PANEL_LIGHT_ON] = true
          prefs[Keys.DISPLAY_BRIGHTNESS] = 1.15f
          prefs[Keys.RADAR_SWEEP_SPEED] = RadarSweepSpeed.FAST.name
          prefs[Keys.ENABLE_GLASS_GLARE] = true
          prefs[Keys.ENABLE_SCANLINES] = true
          prefs[Keys.VIGNETTE_STRENGTH] = 0.60f
        }
      }
    }
  }

  suspend fun resetVisualDefaults() {
    dataStore.edit { prefs ->
      prefs[Keys.AVIONICS_ACCENT] = AvionicsAccent.AIRBUS_CLASSIC.name
      prefs[Keys.LIGHTING_MODE] = LightingMode.AUTO.name
      prefs[Keys.FCU_DISPLAY_MODE] = FcuDisplayMode.FLIGHT_WX.name
      prefs[Keys.ND_RANGE_MODE] = NdRangeMode.NM_80.name
      prefs[Keys.COMPASS_HEADING_UP] = true
      prefs[Keys.PRESSURE_UNIT] = PressureUnit.HPA.name
      prefs[Keys.COORD_FORMAT] = CoordFormat.DMS.name
      prefs[Keys.RADAR_SWEEP_SPEED] = RadarSweepSpeed.NORMAL.name
      prefs[Keys.WALLPAPER_FPS_MODE] = WallpaperFpsMode.SMOOTH_20.name
      prefs[Keys.WEATHER_REFRESH_INTERVAL] = WeatherRefreshInterval.MIN_30.name
      prefs[Keys.FPLN_BOTTOM_MODE] = FplnBottomMode.SUN_BATTERY.name
      prefs[Keys.USE_24H] = true
      prefs[Keys.SHOW_CLOCK_SECONDS] = true
      prefs[Keys.ENABLE_MOTION] = true
      prefs[Keys.ENABLE_PARALLAX] = true
      prefs[Keys.PARALLAX_INTENSITY] = 1.0f
      prefs[Keys.ENABLE_GLASS_GLARE] = true
      prefs[Keys.ENABLE_SCANLINES] = true
      prefs[Keys.ENABLE_WEATHER_EFFECTS] = true
      prefs[Keys.ENABLE_HARDWARE_LEDS] = true
      prefs[Keys.VIGNETTE_STRENGTH] = 0.55f
      prefs[Keys.DISPLAY_BRIGHTNESS] = 1.0f
      prefs[Keys.PANEL_LIGHT_ON] = false
      prefs[Keys.PITCH_ZERO] = 0f
      prefs[Keys.ROLL_ZERO] = 0f
    }
  }

  suspend fun toggleChronoDisplayMode() {
    dataStore.edit { prefs ->
      val cur = prefs[Keys.SHOW_SW_ON_CHRONO] ?: false
      prefs[Keys.SHOW_SW_ON_CHRONO] = !cur
    }
  }
}
