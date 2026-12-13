package com.example

import android.Manifest
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cockpit.CockpitGeometry
import com.example.cockpit.CockpitLayout
import com.example.cockpit.CockpitRenderer
import com.example.model.CockpitInstrument
import com.example.model.WeatherCodeMapper
import com.example.ui.CockpitSettingsSheet
import com.example.ui.CockpitUiState
import com.example.ui.CockpitViewModel
import com.example.ui.InstrumentInspectorSheet
import com.example.ui.WeatherLocationSheet
import com.example.ui.theme.MyApplicationTheme
import com.example.wallpaper.CockpitWallpaperService
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
  private val viewModel: CockpitViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        AeroDeckScreen(uiState = uiState, viewModel = viewModel)
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.onResume()
  }

  override fun onPause() {
    viewModel.onPause()
    super.onPause()
  }
}

@Composable
fun AeroDeckScreen(uiState: CockpitUiState, viewModel: CockpitViewModel) {
  val context = LocalContext.current
  var showWeatherSheet by remember { mutableStateOf(false) }
  var showSettingsSheet by remember { mutableStateOf(false) }
  var zenPreview by remember { mutableStateOf(false) }

  val locationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
      onResult = { granted -> viewModel.onLocationPermissionResult(granted) },
    )

  var frameTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(uiState.settings.wallpaperFpsMode) {
    while (true) {
      frameTickMs = System.currentTimeMillis()
      delay(uiState.settings.wallpaperFpsMode.frameDelayMs)
    }
  }

  val handleCanvasTap: (CockpitInstrument) -> Unit = { inst ->
    when (inst) {
      CockpitInstrument.LIGHT_SWITCH -> viewModel.togglePanelLightSwitch()
      CockpitInstrument.GYRO_SWITCH ->
        viewModel.updateMotionSensors(!uiState.settings.enableMotionSensors)
      CockpitInstrument.SYNC_KNOB -> viewModel.refreshWeather()
      else -> viewModel.selectInstrument(inst)
    }
  }

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWide = maxWidth >= 720.dp

      if (isWide) {
        Row(modifier = Modifier.fillMaxSize()) {
          Box(modifier = Modifier.weight(1.35f).fillMaxHeight()) {
            CockpitPreviewCanvas(
              uiState = uiState,
              frameTickMs = frameTickMs,
              onInstrumentTap = handleCanvasTap,
              modifier = Modifier.fillMaxSize(),
            )
            androidx.compose.animation.AnimatedVisibility(
              visible = !zenPreview,
              enter = fadeIn(),
              exit = fadeOut(),
              modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp),
            ) {
              TopCompassHudPill(
                uiState = uiState,
                onClick = { viewModel.selectInstrument(CockpitInstrument.HEADING_COMPASS) },
              )
            }
            ZenToggleButton(
              zenPreview = zenPreview,
              onToggle = { zenPreview = !zenPreview },
              modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp),
            )
          }
          AnimatedVisibility(visible = !zenPreview) {
            Column(
              modifier =
                Modifier.width(340.dp)
                  .fillMaxHeight()
                  .background(MaterialTheme.colorScheme.surface)
                  .navigationBarsPadding()
                  .padding(20.dp),
              verticalArrangement = Arrangement.Center,
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              CockpitControlDock(
                uiState = uiState,
                onSetWallpaper = { launchLiveWallpaperPicker(context) },
                onOpenWeather = { showWeatherSheet = true },
                onCycleLighting = { viewModel.cycleLightingMode() },
                onOpenSettings = { showSettingsSheet = true },
              )
            }
          }
        }
      } else {
        Box(modifier = Modifier.fillMaxSize()) {
          Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
              CockpitPreviewCanvas(
                uiState = uiState,
                frameTickMs = frameTickMs,
                onInstrumentTap = handleCanvasTap,
                modifier = Modifier.fillMaxSize(),
              )
              androidx.compose.animation.AnimatedVisibility(
                visible = !zenPreview,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(10.dp),
              ) {
                TopCompassHudPill(
                  uiState = uiState,
                  onClick = { viewModel.selectInstrument(CockpitInstrument.HEADING_COMPASS) },
                )
              }
              ZenToggleButton(
                zenPreview = zenPreview,
                onToggle = { zenPreview = !zenPreview },
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(10.dp),
              )
            }

            AnimatedVisibility(
              visible = !zenPreview,
              enter = fadeIn() + slideInVertically { it },
              exit = fadeOut() + slideOutVertically { it },
            ) {
              CockpitControlDock(
                uiState = uiState,
                onSetWallpaper = { launchLiveWallpaperPicker(context) },
                onOpenWeather = { showWeatherSheet = true },
                onCycleLighting = { viewModel.cycleLightingMode() },
                onOpenSettings = { showSettingsSheet = true },
                modifier =
                  Modifier.fillMaxWidth()
                    .background(
                      Brush.verticalGradient(
                        listOf(
                          MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                          MaterialTheme.colorScheme.background,
                        )
                      )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
              )
            }
          }
        }
      }
    }
  }

  uiState.selectedInstrument?.let { selected ->
    InstrumentInspectorSheet(
      instrument = selected,
      uiState = uiState,
      frameTickMs = frameTickMs,
      onDismiss = { viewModel.selectInstrument(null) },
      onSyncWeather = { viewModel.refreshWeather() },
      onOpenWeatherSheet = {
        viewModel.selectInstrument(null)
        showWeatherSheet = true
      },
      onCompassHeadingUpChange = { viewModel.updateCompassHeadingUp(it) },
      onNdRangeChange = { viewModel.updateNdRangeMode(it) },
      onToggleStopwatch = { viewModel.toggleStopwatchRunPause() },
      onResetStopwatch = { viewModel.resetStopwatch() },
      onToggleChronoMode = { viewModel.toggleChronoDisplayMode() },
      onCalibrateHorizon = { viewModel.calibrateHorizonLevel() },
      onResetHorizon = { viewModel.resetHorizonCalibration() },
    )
  }

  if (showWeatherSheet) {
    WeatherLocationSheet(
      uiState = uiState,
      onDismiss = { showWeatherSheet = false },
      onUseCurrentLocation = {
        if (uiState.hasLocationPermission) {
          viewModel.useDeviceLocation()
        } else {
          locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
      },
      onSearchQueryChange = { viewModel.searchCities(it) },
      onSelectCity = { city ->
        viewModel.selectCity(city)
        showWeatherSheet = false
      },
      onSyncNow = { viewModel.refreshWeather() },
    )
  }

  if (showSettingsSheet) {
    CockpitSettingsSheet(
      uiState = uiState,
      onDismiss = { showSettingsSheet = false },
      onTailSignSave = { viewModel.updateTailSign(it) },
      onApplyPreset = { viewModel.applyPreset(it) },
      onLightingChange = { viewModel.updateLightingMode(it) },
      onAvionicsAccentChange = { viewModel.updateAvionicsAccent(it) },
      onFcuDisplayModeChange = { viewModel.updateFcuDisplayMode(it) },
      onFplnBottomModeChange = { viewModel.updateFplnBottomMode(it) },
      onNdRangeChange = { viewModel.updateNdRangeMode(it) },
      onCompassHeadingUpChange = { viewModel.updateCompassHeadingUp(it) },
      onRadarSweepSpeedChange = { viewModel.updateRadarSweepSpeed(it) },
      onTempUnitChange = { viewModel.updateTempUnit(it) },
      onWindUnitChange = { viewModel.updateWindUnit(it) },
      onPressureUnitChange = { viewModel.updatePressureUnit(it) },
      onCoordFormatChange = { viewModel.updateCoordFormat(it) },
      onClockFormatChange = { viewModel.updateUse24Hour(it) },
      onShowClockSecondsChange = { viewModel.updateShowClockSeconds(it) },
      onMotionSensorsChange = { viewModel.updateMotionSensors(it) },
      onParallaxChange = { viewModel.updateParallax(it) },
      onParallaxIntensityChange = { viewModel.updateParallaxIntensity(it) },
      onGlassGlareChange = { viewModel.updateGlassGlare(it) },
      onScanlinesChange = { viewModel.updateScanlines(it) },
      onWeatherEffectsChange = { viewModel.updateWeatherEffects(it) },
      onHardwareLedsChange = { viewModel.updateHardwareLeds(it) },
      onVignetteStrengthChange = { viewModel.updateVignetteStrength(it) },
      onDisplayBrightnessChange = { viewModel.updateDisplayBrightness(it) },
      onWallpaperFpsModeChange = { viewModel.updateWallpaperFpsMode(it) },
      onWeatherRefreshIntervalChange = { viewModel.updateWeatherRefreshInterval(it) },
      onCalibrateHorizon = { viewModel.calibrateHorizonLevel() },
      onResetHorizon = { viewModel.resetHorizonCalibration() },
      onResetAllDefaults = { viewModel.resetVisualDefaults() },
    )
  }
}

@Composable
private fun TopCompassHudPill(
  uiState: CockpitUiState,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val hdg =
    if (uiState.settings.enableMotionSensors)
      ((uiState.telemetry.azimuthDeg % 360f) + 360f) % 360f
    else 0f
  val hdgInt = hdg.roundToInt() % 360
  val card = WeatherCodeMapper.cardinalDirection(hdgInt)
  val temp =
    uiState.weather?.let {
      WeatherCodeMapper.formatTemp(it.temperatureC, uiState.settings.tempUnit)
    } ?: "--°"
  val city = (uiState.weather?.cityName ?: uiState.settings.cityName).uppercase().take(10)

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
    modifier = modifier.height(48.dp).testTag("top_compass_hud_pill"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Default.Explore,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.size(18.dp).rotate(-hdg),
      )
      Text(
        text = "${hdgInt.toString().padStart(3, '0')}° $card",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = "• $temp • $city",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ZenToggleButton(
  zenPreview: Boolean,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FilledTonalIconButton(
    onClick = onToggle,
    colors =
      IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        contentColor = MaterialTheme.colorScheme.onSurface,
      ),
    modifier = modifier.size(48.dp).testTag("zen_preview_button"),
  ) {
    Icon(
      imageVector = if (zenPreview) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
      contentDescription =
        if (zenPreview) stringResource(R.string.zen_preview_exit)
        else stringResource(R.string.zen_preview_enter),
    )
  }
}

@Composable
private fun CockpitPreviewCanvas(
  uiState: CockpitUiState,
  frameTickMs: Long,
  onInstrumentTap: (CockpitInstrument) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val statusTopPx = WindowInsets.statusBars.getTop(density).toFloat()
  val renderer = remember(context) { CockpitRenderer(context) }
  var latestLayout by remember { mutableStateOf<CockpitLayout?>(null) }

  Box(modifier = modifier) {
    Canvas(
      modifier =
        Modifier.fillMaxSize()
          .testTag("cockpit_live_canvas")
          .pointerInput(Unit) {
            detectTapGestures { offset ->
              latestLayout?.let { layout ->
                CockpitGeometry.hitTest(offset.x, offset.y, layout)?.let(onInstrumentTap)
              }
            }
          }
    ) {
      val layout =
        CockpitGeometry.compute(
          width = size.width,
          height = size.height,
          topInset = statusTopPx,
          bottomInset = 8f,
        )
      latestLayout = layout
      drawIntoCanvas { canvas ->
        renderer.render(
          canvas = canvas.nativeCanvas,
          layout = layout,
          settings = uiState.settings,
          weather = uiState.weather,
          telemetry = uiState.telemetry,
          timeMillis = frameTickMs,
        )
      }
    }
  }
}

@Composable
private fun CockpitControlDock(
  uiState: CockpitUiState,
  onSetWallpaper: () -> Unit,
  onOpenWeather: () -> Unit,
  onCycleLighting: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.widthIn(max = 560.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = stringResource(R.string.tap_gauge_hint),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Button(
        onClick = onSetWallpaper,
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor =
              if (uiState.isWallpaperActive) MaterialTheme.colorScheme.tertiary
              else MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier = Modifier.weight(1f).height(50.dp).testTag("set_wallpaper_button"),
      ) {
        Icon(
          imageVector =
            if (uiState.isWallpaperActive) Icons.Default.CheckCircle else Icons.Default.Wallpaper,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text =
            if (uiState.isWallpaperActive) stringResource(R.string.wallpaper_active_badge)
            else stringResource(R.string.set_live_wallpaper),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      IconButton(
        onClick = onOpenWeather,
        colors =
          IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.secondary,
          ),
        modifier = Modifier.size(50.dp).testTag("open_weather_button"),
      ) {
        Icon(
          imageVector = Icons.Default.LocationOn,
          contentDescription = stringResource(R.string.weather_location),
        )
      }

      IconButton(
        onClick = onCycleLighting,
        colors =
          IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.size(50.dp).testTag("cycle_lighting_button"),
      ) {
        Icon(
          imageVector = Icons.Default.Brightness6,
          contentDescription = stringResource(R.string.lighting_mode),
        )
      }

      IconButton(
        onClick = onOpenSettings,
        colors =
          IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
          ),
        modifier = Modifier.size(50.dp).testTag("open_settings_button"),
      ) {
        Icon(
          imageVector = Icons.Default.Tune,
          contentDescription = stringResource(R.string.cockpit_settings),
        )
      }
    }
  }
}

private fun launchLiveWallpaperPicker(context: Context) {
  val component = ComponentName(context, CockpitWallpaperService::class.java)
  val directIntent =
    Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
      putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  runCatching { context.startActivity(directIntent) }
    .onFailure {
      val fallbackIntent =
        Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      runCatching { context.startActivity(fallbackIntent) }
    }
}
