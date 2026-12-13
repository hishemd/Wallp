package com.example.ui

import android.app.Application
import android.app.WallpaperManager
import android.content.ComponentName
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CockpitPreferencesRepository
import com.example.data.TelemetryMonitor
import com.example.data.WeatherRepository
import com.example.model.AvionicsAccent
import com.example.model.CitySearchResult
import com.example.model.CockpitInstrument
import com.example.model.CockpitPreset
import com.example.model.CockpitSettings
import com.example.model.CoordFormat
import com.example.model.DeviceTelemetry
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
import com.example.wallpaper.CockpitWallpaperService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CockpitUiState(
  val settings: CockpitSettings = CockpitSettings(),
  val weather: WeatherData? = null,
  val telemetry: DeviceTelemetry = DeviceTelemetry(),
  val isSyncing: Boolean = false,
  val weatherError: String? = null,
  val searchResults: List<CitySearchResult> = emptyList(),
  val isSearchingCities: Boolean = false,
  val hasSearchedCities: Boolean = false,
  val selectedInstrument: CockpitInstrument? = null,
  val isWallpaperActive: Boolean = false,
  val hasLocationPermission: Boolean = false,
)

class CockpitViewModel(application: Application) : AndroidViewModel(application) {
  private val prefsRepo = CockpitPreferencesRepository(application)
  private val weatherRepo = WeatherRepository(application, prefsRepo)

  private val _uiState = MutableStateFlow(CockpitUiState())
  val uiState: StateFlow<CockpitUiState> = _uiState.asStateFlow()

  private val telemetryMonitor =
    TelemetryMonitor(
      context = application,
      onBatteryUpdate = { pct, charging ->
        _uiState.update { state ->
          state.copy(telemetry = state.telemetry.copy(batteryPercent = pct, isCharging = charging))
        }
      },
      onOrientationUpdate = { pitch, roll, azimuth ->
        _uiState.update { state ->
          state.copy(
            telemetry =
              state.telemetry.copy(pitchDeg = pitch, rollDeg = roll, azimuthDeg = azimuth)
          )
        }
      },
    )

  init {
    refreshWallpaperActiveState()
    _uiState.update {
      it.copy(
        hasLocationPermission = weatherRepo.hasCoarseLocationPermission(),
        telemetry = it.telemetry.copy(isOnline = telemetryMonitor.isOnline()),
      )
    }

    viewModelScope.launch {
      prefsRepo.settingsFlow.collect { settings ->
        val motionChanged = settings.enableMotionSensors != _uiState.value.settings.enableMotionSensors
        _uiState.update { it.copy(settings = settings) }
        if (motionChanged) {
          if (settings.enableMotionSensors) telemetryMonitor.startSensors()
          else telemetryMonitor.stopSensors()
        }
      }
    }

    viewModelScope.launch {
      prefsRepo.cachedWeatherFlow.collect { cached ->
        _uiState.update { it.copy(weather = cached) }
      }
    }

    viewModelScope.launch {
      val initialSettings = prefsRepo.settingsFlow.first()
      val cached = prefsRepo.cachedWeatherFlow.first()
      val stale =
        cached == null || (System.currentTimeMillis() - cached.updatedAtMillis > 15 * 60 * 1000L)
      if (stale) {
        syncWeatherInternal(initialSettings)
      }
    }
  }

  fun onResume() {
    refreshWallpaperActiveState()
    telemetryMonitor.startBatteryAndStatus()
    if (_uiState.value.settings.enableMotionSensors) {
      telemetryMonitor.startSensors()
    }
    _uiState.update {
      it.copy(
        hasLocationPermission = weatherRepo.hasCoarseLocationPermission(),
        telemetry = it.telemetry.copy(isOnline = telemetryMonitor.isOnline()),
      )
    }
  }

  fun onPause() {
    telemetryMonitor.stopSensors()
    telemetryMonitor.stopBatteryAndStatus()
  }

  fun refreshWallpaperActiveState() {
    val wm = WallpaperManager.getInstance(getApplication())
    val expected = ComponentName(getApplication(), CockpitWallpaperService::class.java)
    val active = wm.wallpaperInfo?.component == expected
    _uiState.update { it.copy(isWallpaperActive = active) }
  }

  fun refreshWeather() {
    viewModelScope.launch { syncWeatherInternal(_uiState.value.settings) }
  }

  fun onLocationPermissionResult(granted: Boolean) {
    _uiState.update { it.copy(hasLocationPermission = granted) }
    if (granted) {
      useDeviceLocation()
    }
  }

  fun useDeviceLocation() {
    viewModelScope.launch {
      _uiState.update { it.copy(isSyncing = true, weatherError = null) }
      val coords = weatherRepo.resolveDeviceCoordinates()
      if (coords != null) {
        val city =
          weatherRepo.reverseGeocodeCity(coords.first, coords.second)
            ?: _uiState.value.settings.cityName
        prefsRepo.updateLocation(city, coords.first, coords.second, useGps = true)
        val result = weatherRepo.fetchAndCacheWeather(city, coords.first, coords.second)
        _uiState.update {
          it.copy(
            isSyncing = false,
            weatherError = if (result.isFailure) "offline" else null,
          )
        }
      } else {
        syncWeatherInternal(_uiState.value.settings.copy(useGps = false))
      }
    }
  }

  fun searchCities(query: String) {
    if (query.trim().length < 2) {
      _uiState.update { it.copy(searchResults = emptyList(), hasSearchedCities = false) }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isSearchingCities = true) }
      val res = weatherRepo.searchCities(query)
      _uiState.update {
        it.copy(
          isSearchingCities = false,
          hasSearchedCities = true,
          searchResults = res.getOrDefault(emptyList()),
        )
      }
    }
  }

  fun selectCity(city: CitySearchResult) {
    viewModelScope.launch {
      prefsRepo.updateLocation(city.name, city.latitude, city.longitude, useGps = false)
      _uiState.update { it.copy(searchResults = emptyList(), hasSearchedCities = false) }
      syncWeatherInternal(
        _uiState.value.settings.copy(
          cityName = city.name,
          latitude = city.latitude,
          longitude = city.longitude,
          useGps = false,
        )
      )
    }
  }

  private suspend fun syncWeatherInternal(settings: CockpitSettings) {
    _uiState.update { it.copy(isSyncing = true, weatherError = null) }
    var targetCity = settings.cityName
    var lat = settings.latitude
    var lon = settings.longitude

    if (settings.useGps && weatherRepo.hasCoarseLocationPermission()) {
      val coords = weatherRepo.resolveDeviceCoordinates()
      if (coords != null) {
        lat = coords.first
        lon = coords.second
        targetCity = weatherRepo.reverseGeocodeCity(lat, lon) ?: targetCity
        prefsRepo.updateLocation(targetCity, lat, lon, true)
      }
    }

    val result = weatherRepo.fetchAndCacheWeather(targetCity, lat, lon)
    _uiState.update {
      it.copy(
        isSyncing = false,
        weatherError = if (result.isFailure) "offline" else null,
        telemetry = it.telemetry.copy(isOnline = telemetryMonitor.isOnline()),
      )
    }
  }

  fun cycleLightingMode() {
    val next =
      when (_uiState.value.settings.lightingMode) {
        LightingMode.AUTO -> LightingMode.DAY
        LightingMode.DAY -> LightingMode.NIGHT_GREEN
        LightingMode.NIGHT_GREEN -> LightingMode.NIGHT_AMBER
        LightingMode.NIGHT_AMBER -> LightingMode.NIGHT_BLUE
        LightingMode.NIGHT_BLUE -> LightingMode.AUTO
      }
    updateLightingMode(next)
  }

  fun updateLightingMode(mode: LightingMode) {
    viewModelScope.launch { prefsRepo.updateLightingMode(mode) }
  }

  fun togglePanelLightSwitch() {
    viewModelScope.launch { prefsRepo.togglePanelLightSwitch() }
  }

  fun updateTailSign(tailSign: String) {
    viewModelScope.launch { prefsRepo.updateTailSign(tailSign) }
  }

  fun updateTempUnit(unit: TempUnit) {
    viewModelScope.launch { prefsRepo.updateTempUnit(unit) }
  }

  fun updateWindUnit(unit: WindUnit) {
    viewModelScope.launch { prefsRepo.updateWindUnit(unit) }
  }

  fun updateUse24Hour(use24h: Boolean) {
    viewModelScope.launch { prefsRepo.updateUse24Hour(use24h) }
  }

  fun updateMotionSensors(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.updateMotionSensors(enabled) }
  }

  fun updateParallax(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.updateParallax(enabled) }
  }

  fun calibrateHorizonLevel() {
    val t = _uiState.value.telemetry
    viewModelScope.launch { prefsRepo.calibrateHorizon(t.pitchDeg, t.rollDeg) }
  }

  fun resetHorizonCalibration() {
    viewModelScope.launch { prefsRepo.calibrateHorizon(0f, 0f) }
  }

  fun toggleStopwatchRunPause() {
    viewModelScope.launch { prefsRepo.toggleStopwatchRunPause() }
  }

  fun resetStopwatch() {
    viewModelScope.launch { prefsRepo.resetStopwatch() }
  }

  fun toggleChronoDisplayMode() {
    viewModelScope.launch { prefsRepo.toggleChronoDisplayMode() }
  }

  fun updateAvionicsAccent(accent: AvionicsAccent) {
    viewModelScope.launch { prefsRepo.updateAvionicsAccent(accent) }
  }

  fun updateFcuDisplayMode(mode: FcuDisplayMode) {
    viewModelScope.launch { prefsRepo.updateFcuDisplayMode(mode) }
  }

  fun updateNdRangeMode(range: NdRangeMode) {
    viewModelScope.launch { prefsRepo.updateNdRangeMode(range) }
  }

  fun updateCompassHeadingUp(headingUp: Boolean) {
    viewModelScope.launch { prefsRepo.updateCompassHeadingUp(headingUp) }
  }

  fun updateShowClockSeconds(showSeconds: Boolean) {
    viewModelScope.launch { prefsRepo.updateShowClockSeconds(showSeconds) }
  }

  fun updateParallaxIntensity(intensity: Float) {
    viewModelScope.launch { prefsRepo.updateParallaxIntensity(intensity) }
  }

  fun updateGlassGlare(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.updateGlassGlare(enabled) }
  }

  fun updateScanlines(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.updateScanlines(enabled) }
  }

  fun updateDisplayBrightness(brightness: Float) {
    viewModelScope.launch { prefsRepo.updateDisplayBrightness(brightness) }
  }

  fun updatePressureUnit(unit: PressureUnit) {
    viewModelScope.launch { prefsRepo.updatePressureUnit(unit) }
  }

  fun updateCoordFormat(format: CoordFormat) {
    viewModelScope.launch { prefsRepo.updateCoordFormat(format) }
  }

  fun updateRadarSweepSpeed(speed: RadarSweepSpeed) {
    viewModelScope.launch { prefsRepo.updateRadarSweepSpeed(speed) }
  }

  fun updateWallpaperFpsMode(mode: WallpaperFpsMode) {
    viewModelScope.launch { prefsRepo.updateWallpaperFpsMode(mode) }
  }

  fun updateWeatherRefreshInterval(interval: WeatherRefreshInterval) {
    viewModelScope.launch { prefsRepo.updateWeatherRefreshInterval(interval) }
  }

  fun updateFplnBottomMode(mode: FplnBottomMode) {
    viewModelScope.launch { prefsRepo.updateFplnBottomMode(mode) }
  }

  fun updateWeatherEffects(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.updateWeatherEffects(enabled) }
  }

  fun updateHardwareLeds(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.updateHardwareLeds(enabled) }
  }

  fun updateVignetteStrength(strength: Float) {
    viewModelScope.launch { prefsRepo.updateVignetteStrength(strength) }
  }

  fun applyPreset(preset: CockpitPreset) {
    viewModelScope.launch { prefsRepo.applyPreset(preset) }
  }

  fun resetVisualDefaults() {
    viewModelScope.launch { prefsRepo.resetVisualDefaults() }
  }

  fun selectInstrument(instrument: CockpitInstrument?) {
    _uiState.update { it.copy(selectedInstrument = instrument) }
  }

  override fun onCleared() {
    telemetryMonitor.stopSensors()
    telemetryMonitor.stopBatteryAndStatus()
    super.onCleared()
  }
}
