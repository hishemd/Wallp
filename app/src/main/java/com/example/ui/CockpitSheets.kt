package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import com.example.model.AvionicsAccent
import com.example.model.CitySearchResult
import com.example.model.CockpitInstrument
import com.example.model.CockpitPreset
import com.example.model.CoordFormat
import com.example.model.FcuDisplayMode
import com.example.model.FplnBottomMode
import com.example.model.LightingMode
import com.example.model.NdRangeMode
import com.example.model.PressureUnit
import com.example.model.RadarSweepSpeed
import com.example.model.TempUnit
import com.example.model.WallpaperFpsMode
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherRefreshInterval
import com.example.model.WindUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val QUICK_HUBS =
  listOf(
    CitySearchResult("Riyadh", "Saudi Arabia", null, 24.7136, 46.6753),
    CitySearchResult("Dubai", "UAE", null, 25.2048, 55.2708),
    CitySearchResult("Cairo", "Egypt", null, 30.0444, 31.2357),
    CitySearchResult("London", "UK", null, 51.5074, -0.1278),
    CitySearchResult("Tokyo", "Japan", null, 35.6762, 139.6503),
    CitySearchResult("New York", "USA", null, 40.7128, -74.0060),
  )

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InstrumentInspectorSheet(
  instrument: CockpitInstrument,
  uiState: CockpitUiState,
  frameTickMs: Long,
  onDismiss: () -> Unit,
  onSyncWeather: () -> Unit,
  onOpenWeatherSheet: () -> Unit,
  onCompassHeadingUpChange: (Boolean) -> Unit,
  onNdRangeChange: (NdRangeMode) -> Unit,
  onToggleStopwatch: () -> Unit,
  onResetStopwatch: () -> Unit,
  onToggleChronoMode: () -> Unit,
  onCalibrateHorizon: () -> Unit,
  onResetHorizon: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isArabic = Locale.getDefault().language == "ar"
  val weather = uiState.weather
  val settings = uiState.settings
  val telemetry = uiState.telemetry

  val (title, primaryReadout, subtitle, icon) =
    remember(instrument, weather, settings, telemetry, isArabic, frameTickMs) {
      buildInstrumentDetail(instrument, uiState, frameTickMs, isArabic)
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 24.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(32.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onSyncWeather,
          modifier = Modifier.testTag("inspector_sync_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = stringResource(R.string.sync_weather_now),
            tint = MaterialTheme.colorScheme.secondary,
          )
        }
      }

      Card(
        colors =
          CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = primaryReadout,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(16.dp),
        )
      }

      if (
        instrument == CockpitInstrument.QUARTZ_CHRONOMETER ||
          instrument == CockpitInstrument.ROTOR_RPM ||
          instrument == CockpitInstrument.HOBBS_METER
      ) {
        Card(
          colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text =
                "FLT TIMER: ${WeatherCodeMapper.formatElapsedHms(settings.currentStopwatchMs(frameTickMs))}",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.tertiary,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = onToggleStopwatch,
                modifier = Modifier.weight(1f).testTag("stopwatch_toggle_button"),
              ) {
                Icon(
                  imageVector =
                    if (settings.stopwatchRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text =
                    if (settings.stopwatchRunning) stringResource(R.string.stopwatch_pause)
                    else stringResource(R.string.stopwatch_start)
                )
              }
              OutlinedButton(
                onClick = onResetStopwatch,
                modifier = Modifier.testTag("stopwatch_reset_button"),
              ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.stopwatch_reset))
              }
            }
            OutlinedButton(
              onClick = onToggleChronoMode,
              modifier = Modifier.fillMaxWidth().testTag("chrono_mode_button"),
            ) {
              Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.chrono_mode_toggle))
            }
          }
        }
      }

      if (instrument == CockpitInstrument.HEADING_COMPASS) {
        LiveCompassCard(
          azimuthDeg = if (settings.enableMotionSensors) telemetry.azimuthDeg else 0f,
          windDirectionDeg = weather?.windDirectionDeg ?: 315,
          headingUp = settings.compassHeadingUp,
          ndRange = settings.ndRangeMode,
          onHeadingUpChange = onCompassHeadingUpChange,
          onNdRangeChange = onNdRangeChange,
        )
      }

      if (instrument == CockpitInstrument.ATTITUDE_HORIZON) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onCalibrateHorizon,
            modifier = Modifier.weight(1f).testTag("calibrate_horizon_button"),
          ) {
            Text(stringResource(R.string.calibrate_horizon))
          }
          OutlinedButton(
            onClick = onResetHorizon,
            modifier = Modifier.testTag("reset_horizon_button"),
          ) {
            Text(stringResource(R.string.reset_calibration))
          }
        }
      }

      if (
        instrument == CockpitInstrument.TURN_COORDINATOR ||
          instrument == CockpitInstrument.VOR_FORECAST
      ) {
        Button(
          onClick = onOpenWeatherSheet,
          modifier = Modifier.fillMaxWidth().testTag("inspector_open_weather_button"),
        ) {
          Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.open_weather_forecast))
        }
      }

      if (weather != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          MetricMiniCard(
            label = stringResource(R.string.feels_like),
            value = WeatherCodeMapper.formatTemp(weather.apparentTempC, settings.tempUnit),
            modifier = Modifier.weight(1f),
          )
          Spacer(modifier = Modifier.width(8.dp))
          MetricMiniCard(
            label = stringResource(R.string.wind),
            value = WeatherCodeMapper.formatWind(weather.windSpeedKmh, settings.windUnit),
            modifier = Modifier.weight(1f),
          )
          Spacer(modifier = Modifier.width(8.dp))
          MetricMiniCard(
            label = stringResource(R.string.humidity),
            value = "${weather.humidityPercent}%",
            modifier = Modifier.weight(1f),
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherLocationSheet(
  uiState: CockpitUiState,
  onDismiss: () -> Unit,
  onUseCurrentLocation: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSelectCity: (CitySearchResult) -> Unit,
  onSyncNow: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }
  val isArabic = Locale.getDefault().language == "ar"
  val weather = uiState.weather
  val settings = uiState.settings

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = weather?.cityName ?: settings.cityName,
            style = MaterialTheme.typography.headlineSmall,
          )
        }
        Button(
          onClick = onUseCurrentLocation,
          modifier = Modifier.testTag("use_gps_button"),
        ) {
          Icon(
            imageVector = Icons.Default.MyLocation,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = stringResource(R.string.use_current_location))
        }
      }

      if (uiState.weatherError != null) {
        Text(
          text = stringResource(R.string.weather_error_offline),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
        )
      }

      if (weather != null) {
        Card(
          colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = WeatherCodeMapper.formatTemp(weather.temperatureC, settings.tempUnit),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = WeatherCodeMapper.readableLabel(weather.weatherCode, isArabic),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary,
              )
            }

            // METAR aviation decoder pill
            Text(
              text = WeatherCodeMapper.buildMetarString(weather),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.tertiary,
            )

            // Sunrise & Sunset daylight arc progress
            val sr = weather.sunriseIso.substringAfter('T').take(5).ifEmpty { "06:15" }
            val ss = weather.sunsetIso.substringAfter('T').take(5).ifEmpty { "17:45" }
            val dayProgress = computeDaylightFraction(sr, ss)
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.WbTwilight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(text = sr, style = MaterialTheme.typography.labelSmall)
              LinearProgressIndicator(
                progress = { dayProgress },
                modifier = Modifier.weight(1f).height(6.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outline,
              )
              Text(text = ss, style = MaterialTheme.typography.labelSmall)
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "${stringResource(R.string.pressure)}: ${weather.surfacePressureHpa.toInt()} hPa",
                style = MaterialTheme.typography.labelSmall,
              )
              Text(
                text = "${stringResource(R.string.wind)}: ${WeatherCodeMapper.formatWind(weather.windSpeedKmh, settings.windUnit)}",
                style = MaterialTheme.typography.labelSmall,
              )
              Text(
                text = "${stringResource(R.string.humidity)}: ${weather.humidityPercent}%",
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }

        if (weather.hourly.isNotEmpty()) {
          Text(
            text = stringResource(R.string.hourly_forecast),
            style = MaterialTheme.typography.titleMedium,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(weather.hourly) { item ->
              val hourLabel = item.timeIso.substringAfter('T').take(5)
              Card(
                colors =
                  CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                  ),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(text = hourLabel, style = MaterialTheme.typography.labelSmall)
                  Text(
                    text = WeatherCodeMapper.formatTemp(item.tempC, settings.tempUnit),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text = "${item.precipProb}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                  )
                }
              }
            }
          }
        }
      }

      Text(
        text = stringResource(R.string.quick_cities),
        style = MaterialTheme.typography.titleMedium,
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(QUICK_HUBS) { hub ->
          AssistChip(
            onClick = { onSelectCity(hub) },
            label = { Text(hub.name) },
            modifier = Modifier.testTag("quick_city_${hub.name.lowercase()}"),
          )
        }
      }

      OutlinedTextField(
        value = query,
        onValueChange = {
          query = it
          onSearchQueryChange(it)
        },
        placeholder = { Text(stringResource(R.string.search_city_hint)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
          if (uiState.isSearchingCities) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
          }
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("city_search_input"),
      )

      if (uiState.searchResults.isNotEmpty()) {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(160.dp),
          contentPadding = PaddingValues(vertical = 4.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(uiState.searchResults) { city ->
            Card(
              onClick = { onSelectCity(city) },
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
              modifier = Modifier.fillMaxWidth().testTag("city_result_card"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(text = city.displayName, style = MaterialTheme.typography.bodyLarge)
                Icon(
                  imageVector = Icons.Default.Check,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      } else if (uiState.hasSearchedCities && !uiState.isSearchingCities && query.length >= 2) {
        Text(
          text = stringResource(R.string.no_cities_found),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      OutlinedButton(
        onClick = onSyncNow,
        enabled = !uiState.isSyncing,
        modifier = Modifier.fillMaxWidth().testTag("sync_weather_button"),
      ) {
        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text =
            if (uiState.isSyncing) stringResource(R.string.syncing)
            else stringResource(R.string.sync_weather_now)
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CockpitSettingsSheet(
  uiState: CockpitUiState,
  onDismiss: () -> Unit,
  onTailSignSave: (String) -> Unit,
  onApplyPreset: (CockpitPreset) -> Unit,
  onLightingChange: (LightingMode) -> Unit,
  onAvionicsAccentChange: (AvionicsAccent) -> Unit,
  onFcuDisplayModeChange: (FcuDisplayMode) -> Unit,
  onFplnBottomModeChange: (FplnBottomMode) -> Unit,
  onNdRangeChange: (NdRangeMode) -> Unit,
  onCompassHeadingUpChange: (Boolean) -> Unit,
  onRadarSweepSpeedChange: (RadarSweepSpeed) -> Unit,
  onTempUnitChange: (TempUnit) -> Unit,
  onWindUnitChange: (WindUnit) -> Unit,
  onPressureUnitChange: (PressureUnit) -> Unit,
  onCoordFormatChange: (CoordFormat) -> Unit,
  onClockFormatChange: (Boolean) -> Unit,
  onShowClockSecondsChange: (Boolean) -> Unit,
  onMotionSensorsChange: (Boolean) -> Unit,
  onParallaxChange: (Boolean) -> Unit,
  onParallaxIntensityChange: (Float) -> Unit,
  onGlassGlareChange: (Boolean) -> Unit,
  onScanlinesChange: (Boolean) -> Unit,
  onWeatherEffectsChange: (Boolean) -> Unit,
  onHardwareLedsChange: (Boolean) -> Unit,
  onVignetteStrengthChange: (Float) -> Unit,
  onDisplayBrightnessChange: (Float) -> Unit,
  onWallpaperFpsModeChange: (WallpaperFpsMode) -> Unit,
  onWeatherRefreshIntervalChange: (WeatherRefreshInterval) -> Unit,
  onCalibrateHorizon: () -> Unit,
  onResetHorizon: () -> Unit,
  onResetAllDefaults: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val settings = uiState.settings
  var tailInput by remember(settings.tailSign) { mutableStateOf(settings.tailSign) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = stringResource(R.string.cockpit_settings),
        style = MaterialTheme.typography.headlineSmall,
      )

      // 0. Instant Flight Presets
      Text(
        text = stringResource(R.string.presets_label),
        style = MaterialTheme.typography.titleMedium,
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val presets =
          listOf(
            CockpitPreset.AIRBUS_DAY to R.string.preset_airbus_day,
            CockpitPreset.NVG_STEALTH to R.string.preset_nvg_stealth,
            CockpitPreset.AMBER_NIGHT to R.string.preset_amber_night,
            CockpitPreset.CYBER_RADAR to R.string.preset_cyber_radar,
          )
        items(presets) { (preset, labelRes) ->
          AssistChip(
            onClick = { onApplyPreset(preset) },
            label = { Text(stringResource(labelRes)) },
            modifier = Modifier.testTag("preset_chip_${preset.name.lowercase()}"),
          )
        }
      }

      // 1. Aircraft Callsign
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = tailInput,
          onValueChange = { tailInput = it.uppercase().take(8) },
          label = { Text(stringResource(R.string.tail_sign_label)) },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("tail_sign_input"),
        )
        Button(
          onClick = { onTailSignSave(tailInput) },
          modifier = Modifier.testTag("tail_sign_save_button"),
        ) {
          Icon(Icons.Default.Check, contentDescription = stringResource(R.string.tail_sign_label))
        }
      }

      // 2. Avionics OLED Theme
      Text(
        text = stringResource(R.string.avionics_accent_label),
        style = MaterialTheme.typography.titleMedium,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val accents =
          listOf(
            Triple(AvionicsAccent.AIRBUS_CLASSIC, R.string.accent_airbus, Color(0xFF22E562)),
            Triple(AvionicsAccent.EMERALD_HUD, R.string.accent_emerald, Color(0xFF34F884)),
            Triple(AvionicsAccent.SOLAR_AMBER, R.string.accent_amber, Color(0xFFFFBA30)),
            Triple(AvionicsAccent.CYBER_CYAN, R.string.accent_cyan, Color(0xFF30E0FF)),
            Triple(AvionicsAccent.CRIMSON_TAC, R.string.accent_crimson, Color(0xFFFF5C5C)),
          )
        accents.forEach { (accent, labelRes, dotColor) ->
          FilterChip(
            selected = settings.avionicsAccent == accent,
            onClick = { onAvionicsAccentChange(accent) },
            leadingIcon = {
              Spacer(
                modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor)
              )
            },
            label = { Text(stringResource(labelRes)) },
            modifier = Modifier.testTag("accent_chip_${accent.name.lowercase()}"),
          )
        }
      }

      // 3. Lighting Mode
      Text(
        text = stringResource(R.string.lighting_mode),
        style = MaterialTheme.typography.titleMedium,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val modes =
          listOf(
            LightingMode.AUTO to R.string.lighting_auto,
            LightingMode.DAY to R.string.lighting_day,
            LightingMode.NIGHT_GREEN to R.string.lighting_night_green,
            LightingMode.NIGHT_AMBER to R.string.lighting_night_amber,
            LightingMode.NIGHT_BLUE to R.string.lighting_night_blue,
          )
        modes.forEach { (mode, labelRes) ->
          FilterChip(
            selected = settings.lightingMode == mode,
            onClick = { onLightingChange(mode) },
            label = { Text(stringResource(labelRes)) },
            modifier = Modifier.testTag("lighting_chip_${mode.name.lowercase()}"),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // 4. Compass, Radar & FCU Windows
      Text(
        text = stringResource(R.string.compass_radar_section),
        style = MaterialTheme.typography.titleMedium,
      )
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.compass_mode_label),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = settings.compassHeadingUp,
            onClick = { onCompassHeadingUpChange(true) },
            label = { Text(stringResource(R.string.compass_heading_up)) },
            modifier = Modifier.testTag("compass_heading_up_chip"),
          )
          FilterChip(
            selected = !settings.compassHeadingUp,
            onClick = { onCompassHeadingUpChange(false) },
            label = { Text(stringResource(R.string.compass_north_up)) },
            modifier = Modifier.testTag("compass_north_up_chip"),
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.radar_range_label),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NdRangeMode.entries.forEach { range ->
            FilterChip(
              selected = settings.ndRangeMode == range,
              onClick = { onNdRangeChange(range) },
              label = { Text("${range.outerLabel} NM") },
              modifier = Modifier.testTag("radar_range_${range.outerLabel}"),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.radar_sweep_label),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val sweeps =
            listOf(
              RadarSweepSpeed.OFF to R.string.sweep_off,
              RadarSweepSpeed.SLOW to R.string.sweep_slow,
              RadarSweepSpeed.NORMAL to R.string.sweep_normal,
              RadarSweepSpeed.FAST to R.string.sweep_fast,
            )
          sweeps.forEach { (speed, labelRes) ->
            FilterChip(
              selected = settings.radarSweepSpeed == speed,
              onClick = { onRadarSweepSpeedChange(speed) },
              label = { Text(stringResource(labelRes)) },
              modifier = Modifier.testTag("radar_sweep_${speed.name.lowercase()}"),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.fcu_mode_label),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val fcuModes =
            listOf(
              FcuDisplayMode.FLIGHT_WX to R.string.fcu_flight_wx,
              FcuDisplayMode.COMPASS_ENV to R.string.fcu_compass_env,
              FcuDisplayMode.TELEMETRY to R.string.fcu_telemetry,
            )
          fcuModes.forEach { (mode, labelRes) ->
            FilterChip(
              selected = settings.fcuDisplayMode == mode,
              onClick = { onFcuDisplayModeChange(mode) },
              label = { Text(stringResource(labelRes)) },
              modifier = Modifier.testTag("fcu_mode_${mode.name.lowercase()}"),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.fpln_mode_label),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val fplnModes =
            listOf(
              FplnBottomMode.SUN_BATTERY to R.string.fpln_sun_battery,
              FplnBottomMode.WIND_DEWPOINT to R.string.fpln_wind_dew,
              FplnBottomMode.AIRSPACE_METAR to R.string.fpln_airspace,
            )
          fplnModes.forEach { (mode, labelRes) ->
            FilterChip(
              selected = settings.fplnBottomMode == mode,
              onClick = { onFplnBottomModeChange(mode) },
              label = { Text(stringResource(labelRes)) },
              modifier = Modifier.testTag("fpln_mode_${mode.name.lowercase()}"),
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // 5. OLED Glass & Realism
      Text(
        text = stringResource(R.string.oled_realism_section),
        style = MaterialTheme.typography.titleMedium,
      )
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.display_brightness_label),
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            text = "${(settings.displayBrightness * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Slider(
          value = settings.displayBrightness,
          onValueChange = onDisplayBrightnessChange,
          valueRange = 0.65f..1.30f,
          modifier = Modifier.testTag("brightness_slider"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = stringResource(R.string.glass_glare_label),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.glass_glare_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = settings.enableGlassGlare,
          onCheckedChange = onGlassGlareChange,
          modifier = Modifier.testTag("glass_glare_switch"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = stringResource(R.string.scanlines_label),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.scanlines_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = settings.enableScanlines,
          onCheckedChange = onScanlinesChange,
          modifier = Modifier.testTag("scanlines_switch"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = stringResource(R.string.weather_effects_label),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.weather_effects_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = settings.enableWeatherEffects,
          onCheckedChange = onWeatherEffectsChange,
          modifier = Modifier.testTag("weather_effects_switch"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = stringResource(R.string.hardware_leds_label),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.hardware_leds_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = settings.enableHardwareLeds,
          onCheckedChange = onHardwareLedsChange,
          modifier = Modifier.testTag("hardware_leds_switch"),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.vignette_label),
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            text = "${(settings.vignetteStrength * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Slider(
          value = settings.vignetteStrength,
          onValueChange = onVignetteStrengthChange,
          valueRange = 0f..1f,
          modifier = Modifier.testTag("vignette_slider"),
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // 6. Units & Clock
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.temp_unit_label),
            style = MaterialTheme.typography.bodyMedium,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = settings.tempUnit == TempUnit.CELSIUS,
              onClick = { onTempUnitChange(TempUnit.CELSIUS) },
              label = { Text("°C") },
              modifier = Modifier.testTag("temp_c_chip"),
            )
            FilterChip(
              selected = settings.tempUnit == TempUnit.FAHRENHEIT,
              onClick = { onTempUnitChange(TempUnit.FAHRENHEIT) },
              label = { Text("°F") },
              modifier = Modifier.testTag("temp_f_chip"),
            )
          }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.clock_format_label),
            style = MaterialTheme.typography.bodyMedium,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = settings.use24HourClock,
              onClick = { onClockFormatChange(true) },
              label = { Text("24H") },
              modifier = Modifier.testTag("clock_24h_chip"),
            )
            FilterChip(
              selected = !settings.use24HourClock,
              onClick = { onClockFormatChange(false) },
              label = { Text("12H") },
              modifier = Modifier.testTag("clock_12h_chip"),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = stringResource(R.string.show_seconds_label),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.show_seconds_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = settings.showClockSeconds,
          onCheckedChange = onShowClockSecondsChange,
          modifier = Modifier.testTag("show_seconds_switch"),
        )
      }

      Text(
        text = stringResource(R.string.wind_unit_label),
        style = MaterialTheme.typography.bodyMedium,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(WindUnit.KTS to "KTS", WindUnit.KMH to "KM/H", WindUnit.MPH to "MPH").forEach {
          (unit, label) ->
          FilterChip(
            selected = settings.windUnit == unit,
            onClick = { onWindUnitChange(unit) },
            label = { Text(label) },
            modifier = Modifier.testTag("wind_${unit.name.lowercase()}_chip"),
          )
        }
      }

      Text(
        text = stringResource(R.string.pressure_unit_label),
        style = MaterialTheme.typography.bodyMedium,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(PressureUnit.HPA to "hPa (QNH)", PressureUnit.INHG to "inHg").forEach {
          (unit, label) ->
          FilterChip(
            selected = settings.pressureUnit == unit,
            onClick = { onPressureUnitChange(unit) },
            label = { Text(label) },
            modifier = Modifier.testTag("pressure_${unit.name.lowercase()}_chip"),
          )
        }
      }

      Text(
        text = stringResource(R.string.coord_format_label),
        style = MaterialTheme.typography.bodyMedium,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val coordOptions =
          listOf(
            CoordFormat.DMS to R.string.coord_dms,
            CoordFormat.DECIMAL to R.string.coord_decimal,
            CoordFormat.AVIATION_FIX to R.string.coord_aviation,
          )
        coordOptions.forEach { (fmt, labelRes) ->
          FilterChip(
            selected = settings.coordFormat == fmt,
            onClick = { onCoordFormatChange(fmt) },
            label = { Text(stringResource(labelRes)) },
            modifier = Modifier.testTag("coord_${fmt.name.lowercase()}_chip"),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // 7. Motion Sensors & 3D Parallax
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = stringResource(R.string.motion_sensors_label),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.motion_sensors_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = settings.enableMotionSensors,
          onCheckedChange = onMotionSensorsChange,
          modifier = Modifier.testTag("motion_sensors_switch"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = stringResource(R.string.parallax_label),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.parallax_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = settings.enableParallax,
          onCheckedChange = onParallaxChange,
          modifier = Modifier.testTag("parallax_switch"),
        )
      }

      if (settings.enableParallax) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.parallax_intensity_label),
              style = MaterialTheme.typography.bodyMedium,
            )
            Text(
              text = "${String.format(Locale.US, "%.1f", settings.parallaxIntensity)}x",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
          Slider(
            value = settings.parallaxIntensity,
            onValueChange = onParallaxIntensityChange,
            valueRange = 0.4f..2.0f,
            modifier = Modifier.testTag("parallax_slider"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onCalibrateHorizon,
          modifier = Modifier.weight(1f).testTag("settings_calibrate_horizon"),
        ) {
          Text(stringResource(R.string.calibrate_horizon))
        }
        OutlinedButton(
          onClick = onResetHorizon,
          modifier = Modifier.testTag("settings_reset_horizon"),
        ) {
          Text(stringResource(R.string.reset_calibration))
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // 8. Performance & Weather Sync
      Text(
        text = stringResource(R.string.performance_sync_section),
        style = MaterialTheme.typography.titleMedium,
      )
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.fps_mode_label),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val fpsList =
            listOf(
              WallpaperFpsMode.ECO_10 to R.string.fps_eco,
              WallpaperFpsMode.SMOOTH_20 to R.string.fps_smooth,
              WallpaperFpsMode.ULTRA_30 to R.string.fps_ultra,
            )
          fpsList.forEach { (fps, labelRes) ->
            FilterChip(
              selected = settings.wallpaperFpsMode == fps,
              onClick = { onWallpaperFpsModeChange(fps) },
              label = { Text(stringResource(labelRes)) },
              modifier = Modifier.testTag("fps_${fps.name.lowercase()}_chip"),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.weather_interval_label),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val intervals =
            listOf(
              WeatherRefreshInterval.MIN_15 to R.string.interval_15m,
              WeatherRefreshInterval.MIN_30 to R.string.interval_30m,
              WeatherRefreshInterval.HOUR_1 to R.string.interval_1h,
              WeatherRefreshInterval.HOUR_3 to R.string.interval_3h,
            )
          intervals.forEach { (interval, labelRes) ->
            FilterChip(
              selected = settings.weatherRefreshInterval == interval,
              onClick = { onWeatherRefreshIntervalChange(interval) },
              label = { Text(stringResource(labelRes)) },
              modifier = Modifier.testTag("interval_${interval.name.lowercase()}_chip"),
            )
          }
        }
      }

      OutlinedButton(
        onClick = onResetAllDefaults,
        modifier = Modifier.fillMaxWidth().testTag("reset_all_settings_button"),
      ) {
        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.reset_all_settings))
      }

      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun LiveCompassCard(
  azimuthDeg: Float,
  windDirectionDeg: Int,
  headingUp: Boolean,
  ndRange: NdRangeMode,
  onHeadingUpChange: (Boolean) -> Unit,
  onNdRangeChange: (NdRangeMode) -> Unit,
) {
  val normDeg = ((azimuthDeg % 360f) + 360f) % 360f
  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val tertiaryColor = MaterialTheme.colorScheme.tertiary
  val errorColor = MaterialTheme.colorScheme.error

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Canvas(modifier = Modifier.size(144.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.42f

        drawCircle(
          color = Color(0xFF070C14),
          radius = r,
          center = Offset(cx, cy),
        )
        drawCircle(
          color = secondaryColor.copy(alpha = 0.4f),
          radius = r * 0.65f,
          center = Offset(cx, cy),
          style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f),
        )

        val roseAngle = if (headingUp) -normDeg else 0f
        rotate(degrees = roseAngle, pivot = Offset(cx, cy)) {
          for (deg in 0 until 360 step 10) {
            val isMajor = deg % 30 == 0
            val tickLen = if (isMajor) r * 0.16f else r * 0.09f
            rotate(degrees = deg.toFloat(), pivot = Offset(cx, cy)) {
              drawLine(
                color = if (deg == 0) errorColor else Color.White.copy(alpha = if (isMajor) 0.9f else 0.5f),
                start = Offset(cx, cy - r),
                end = Offset(cx, cy - r + tickLen),
                strokeWidth = if (isMajor) 3f else 1.5f,
              )
            }
          }
          // North marker dot
          drawCircle(
            color = errorColor,
            radius = 5f,
            center = Offset(cx, cy - r - 10f),
          )
          // Wind direction marker
          rotate(degrees = windDirectionDeg.toFloat(), pivot = Offset(cx, cy)) {
            drawCircle(
              color = secondaryColor,
              radius = 5f,
              center = Offset(cx, cy - r * 0.78f),
            )
          }
        }

        // Heading pointer needle
        val needleAngle = if (headingUp) 0f else normDeg
        rotate(degrees = needleAngle, pivot = Offset(cx, cy)) {
          drawLine(
            color = primaryColor,
            start = Offset(cx, cy + r * 0.35f),
            end = Offset(cx, cy - r * 0.78f),
            strokeWidth = 4f,
          )
          drawCircle(color = tertiaryColor, radius = 6f, center = Offset(cx, cy))
        }

        drawContext.canvas.nativeCanvas.apply {
          val p =
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
              color = android.graphics.Color.WHITE
              textSize = r * 0.28f
              textAlign = android.graphics.Paint.Align.CENTER
              isFakeBoldText = true
            }
          drawText("${normDeg.roundToInt()}°", cx, cy + r * 0.42f, p)
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = headingUp,
          onClick = { onHeadingUpChange(true) },
          label = { Text(stringResource(R.string.compass_heading_up)) },
        )
        FilterChip(
          selected = !headingUp,
          onClick = { onHeadingUpChange(false) },
          label = { Text(stringResource(R.string.compass_north_up)) },
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        NdRangeMode.entries.forEach { range ->
          FilterChip(
            selected = ndRange == range,
            onClick = { onNdRangeChange(range) },
            label = { Text("${range.outerLabel}NM") },
          )
        }
      }
    }
  }
}

@Composable
private fun MetricMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

private fun computeDaylightFraction(sunriseHm: String, sunsetHm: String): Float {
  fun toMinutes(hm: String): Int? {
    val parts = hm.split(":")
    if (parts.size < 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    return h * 60 + m
  }
  val sr = toMinutes(sunriseHm) ?: 375
  val ss = toMinutes(sunsetHm) ?: 1065
  val cal = java.util.Calendar.getInstance()
  val nowMin = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
  if (ss <= sr) return 0.5f
  return ((nowMin - sr).toFloat() / (ss - sr).toFloat()).coerceIn(0f, 1f)
}

private data class InstrumentDetailTuple(
  val title: String,
  val primary: String,
  val subtitle: String,
  val icon: ImageVector,
)

private fun buildInstrumentDetail(
  instrument: CockpitInstrument,
  uiState: CockpitUiState,
  frameTickMs: Long,
  isArabic: Boolean,
): InstrumentDetailTuple {
  val w = uiState.weather
  val s = uiState.settings
  val t = uiState.telemetry
  val now = Date(frameTickMs)
  val timeStr =
    SimpleDateFormat(if (s.use24HourClock) "HH:mm:ss" else "hh:mm:ss a", Locale.US).format(now)
  val dateStr = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault()).format(now)

  return when (instrument) {
    CockpitInstrument.MANIFOLD_PRESSURE ->
      InstrumentDetailTuple(
        title = if (isArabic) "شاشة الأنظمة والضغط الجوي (ECAM)" else "ECAM Systems & Atmosphere",
        primary =
          w?.let {
            "QNH ${it.surfacePressureHpa.toInt()} hPa • ${it.cloudCoverPercent}% Clouds"
          } ?: "QNH 1013 hPa",
        subtitle =
          if (isArabic) "الجيروسكوب والاتصال والضغط السطحي"
          else "Surface Pressure, Cloud Cover & Sensors",
        icon = Icons.Default.Speed,
      )
    CockpitInstrument.AIRSPEED_WIND ->
      InstrumentDetailTuple(
        title = if (isArabic) "نافذة FCU — سرعة الرياح" else "FCU SPD — Live Wind Speed",
        primary =
          w?.let {
            "${WeatherCodeMapper.formatWind(it.windSpeedKmh, s.windUnit)} (Gusts ${WeatherCodeMapper.formatWind(it.windGustsKmh, s.windUnit)})"
          } ?: "--",
        subtitle = if (isArabic) "سرعة الرياح والهبات المباشرة" else "Real-time Wind & Gust Velocity",
        icon = Icons.Default.Air,
      )
    CockpitInstrument.ATTITUDE_HORIZON ->
      InstrumentDetailTuple(
        title = if (isArabic) "شاشة الطيران الأساسية (PFD)" else "PFD — Primary Flight Display",
        primary =
          w?.let { WeatherCodeMapper.readableLabel(it.weatherCode, isArabic) }
            ?: (if (isArabic) "أفق تفاعلي" else "Interactive Horizon"),
        subtitle =
          if (isArabic)
            "الميل: ${(t.pitchDeg - s.pitchZeroDeg).toInt()}° | الانحراف: ${(t.rollDeg - s.rollZeroDeg).toInt()}°"
          else
            "Pitch ${(t.pitchDeg - s.pitchZeroDeg).toInt()}° • Roll ${(t.rollDeg - s.rollZeroDeg).toInt()}°",
        icon = Icons.Default.WbSunny,
      )
    CockpitInstrument.ALTIMETER_TEMP ->
      InstrumentDetailTuple(
        title = if (isArabic) "نافذة FCU — الضغط الجوي" else "FCU ALT — Barometric QNH",
        primary =
          w?.let {
            "${it.surfacePressureHpa.toInt()} hPa (${String.format(Locale.US, "%.2f", WeatherCodeMapper.hpaToInHg(it.surfacePressureHpa))} inHg)"
          } ?: "1013 hPa",
        subtitle = if (isArabic) "الضغط الجوي السطحي" else "Live Atmospheric Pressure",
        icon = Icons.Default.Speed,
      )
    CockpitInstrument.ROTOR_RPM,
    CockpitInstrument.QUARTZ_CHRONOMETER,
    CockpitInstrument.HOBBS_METER ->
      InstrumentDetailTuple(
        title = if (isArabic) "شاشة الموقع والساعة الرقمية" else "POSITION & Digital Chronometer",
        primary = timeStr,
        subtitle = dateStr,
        icon = Icons.Default.Schedule,
      )
    CockpitInstrument.HEADING_COMPASS ->
      InstrumentDetailTuple(
        title = if (isArabic) "شاشة الملاحة ورادار الطقس (ND)" else "ND — Navigation & Weather Radar",
        primary = "${t.azimuthDeg.toInt()}° HDG",
        subtitle =
          w?.let {
            val dir = WeatherCodeMapper.cardinalDirection(it.windDirectionDeg)
            if (isArabic) "اتجاه الرياح: $dir (${it.windDirectionDeg}°) • فرصة مطر ${it.precipProbPercent}%"
            else "Wind bearing: $dir (${it.windDirectionDeg}°) • Rain ${it.precipProbPercent}%"
          } ?: "",
        icon = Icons.Default.Explore,
      )
    CockpitInstrument.VSI_HUMIDITY ->
      InstrumentDetailTuple(
        title = if (isArabic) "نافذة FCU — درجة الحرارة" else "FCU V/S — Air Temperature",
        primary = w?.let { WeatherCodeMapper.formatTemp(it.temperatureC, s.tempUnit) } ?: "--°",
        subtitle =
          w?.let {
            if (isArabic) "المحسوسة ${WeatherCodeMapper.formatTemp(it.apparentTempC, s.tempUnit)}"
            else "Feels like ${WeatherCodeMapper.formatTemp(it.apparentTempC, s.tempUnit)}"
          } ?: "",
        icon = Icons.Default.Thermostat,
      )
    CockpitInstrument.FUEL_PRESS_PRECIP ->
      InstrumentDetailTuple(
        title = if (isArabic) "الرطوبة وفرصة الأمطار" else "Humidity & Precipitation",
        primary = w?.let { "${it.humidityPercent}% RH • ${it.precipProbPercent}% Rain" } ?: "--%",
        subtitle = if (isArabic) "قياسات الرطوبة والهطول" else "Atmospheric Moisture",
        icon = Icons.Default.WaterDrop,
      )
    CockpitInstrument.FUEL_BATTERY,
    CockpitInstrument.AMP_CHARGING ->
      InstrumentDetailTuple(
        title = if (isArabic) "شاشة المحرك والطاقة (ECAM)" else "ECAM Engine — Battery & Thermal",
        primary = "${t.batteryPercent}%",
        subtitle =
          if (t.isCharging) (if (isArabic) "قيد الشحن الآن" else "Charging active")
          else (if (isArabic) "يعمل على البطارية" else "Running on battery"),
        icon = if (t.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
      )
    CockpitInstrument.TURN_COORDINATOR,
    CockpitInstrument.VOR_FORECAST,
    CockpitInstrument.RED_PLACARD,
    CockpitInstrument.CYL_TEMP_FEELS,
    CockpitInstrument.OIL_PRESS_GUSTS,
    CockpitInstrument.OIL_TEMP_UV,
    CockpitInstrument.SYNC_KNOB ->
      InstrumentDetailTuple(
        title =
          when (instrument) {
            CockpitInstrument.VOR_FORECAST ->
              if (isArabic) "خطة الرحلة والشروق والغروب (F-PLN)"
              else "F-PLN — Route, Sunrise & Sunset"
            else -> w?.cityName ?: s.cityName
          },
        primary =
          w?.let {
            "${WeatherCodeMapper.formatTemp(it.temperatureC, s.tempUnit)} • ${WeatherCodeMapper.readableLabel(it.weatherCode, isArabic)}"
          } ?: "--",
        subtitle = w?.let { WeatherCodeMapper.buildMetarString(it) } ?: "",
        icon = Icons.Default.Sensors,
      )
    CockpitInstrument.LIGHT_SWITCH,
    CockpitInstrument.GYRO_SWITCH ->
      InstrumentDetailTuple(
        title = if (isArabic) "أنظمة القمرة والإضاءة" else "Cockpit Systems & Lighting",
        primary = s.lightingMode.name,
        subtitle = if (isArabic) "الإضاءة والحساسات التفاعلية" else "Backlighting & Motion Gyro",
        icon = Icons.Default.WbSunny,
      )
  }
}
