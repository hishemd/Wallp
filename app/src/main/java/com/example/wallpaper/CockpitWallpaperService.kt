package com.example.wallpaper

import android.graphics.Canvas
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.WindowInsets
import android.view.WindowManager
import com.example.cockpit.CockpitGeometry
import com.example.cockpit.CockpitLayout
import com.example.cockpit.CockpitRenderer
import com.example.data.CockpitPreferencesRepository
import com.example.data.TelemetryMonitor
import com.example.data.WeatherRepository
import com.example.model.CockpitInstrument
import com.example.model.CockpitSettings
import com.example.model.DeviceTelemetry
import com.example.model.WeatherData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class CockpitWallpaperService : WallpaperService() {

  override fun onCreateEngine(): Engine = CockpitEngine()

  inner class CockpitEngine : Engine() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefsRepo by lazy { CockpitPreferencesRepository(applicationContext) }
    private val weatherRepo by lazy { WeatherRepository(applicationContext, prefsRepo) }
    private val renderer by lazy { CockpitRenderer(applicationContext) }

    private val handler = Handler(Looper.getMainLooper())
    private var visible = false
    private var layout: CockpitLayout? = null
    private var currentSettings = CockpitSettings()
    private var currentWeather: WeatherData? = null
    private var telemetry = DeviceTelemetry()
    private var lastWeatherCheckMs = 0L

    private val telemetryMonitor by lazy {
      TelemetryMonitor(
        context = applicationContext,
        onBatteryUpdate = { pct, charging ->
          telemetry = telemetry.copy(batteryPercent = pct, isCharging = charging)
        },
        onOrientationUpdate = { pitch, roll, azimuth ->
          telemetry = telemetry.copy(pitchDeg = pitch, rollDeg = roll, azimuthDeg = azimuth)
        },
      )
    }

    private val drawRunnable =
      object : Runnable {
        override fun run() {
          drawFrame()
          if (visible) {
            handler.postDelayed(this, currentSettings.wallpaperFpsMode.frameDelayMs)
          }
        }
      }

    override fun onCreate(surfaceHolder: SurfaceHolder?) {
      super.onCreate(surfaceHolder)
      setTouchEventsEnabled(true)

      scope.launch {
        prefsRepo.settingsFlow.collect { settings ->
          val sensorsChanged = settings.enableMotionSensors != currentSettings.enableMotionSensors
          currentSettings = settings
          if (visible && sensorsChanged) {
            if (settings.enableMotionSensors) telemetryMonitor.startSensors()
            else telemetryMonitor.stopSensors()
          }
          if (visible) drawFrame()
        }
      }

      scope.launch {
        prefsRepo.cachedWeatherFlow.collect { weather ->
          currentWeather = weather
          if (visible) drawFrame()
        }
      }
    }

    override fun onSurfaceChanged(
      holder: SurfaceHolder?,
      format: Int,
      width: Int,
      height: Int,
    ) {
      super.onSurfaceChanged(holder, format, width, height)
      val (topInset, bottomInset) = resolveSystemInsets(height)
      layout = CockpitGeometry.compute(width.toFloat(), height.toFloat(), topInset, bottomInset)
      if (visible) drawFrame()
    }

    override fun onVisibilityChanged(visible: Boolean) {
      this.visible = visible
      handler.removeCallbacks(drawRunnable)
      if (visible) {
        telemetry = telemetry.copy(isOnline = telemetryMonitor.isOnline())
        telemetryMonitor.startBatteryAndStatus()
        if (currentSettings.enableMotionSensors) {
          telemetryMonitor.startSensors()
        }
        maybeRefreshWeather(force = false)
        handler.post(drawRunnable)
      } else {
        telemetryMonitor.stopSensors()
        telemetryMonitor.stopBatteryAndStatus()
      }
    }

    override fun onTouchEvent(event: MotionEvent?) {
      if (event?.action == MotionEvent.ACTION_UP) {
        val currentLayout = layout ?: return
        val hit = CockpitGeometry.hitTest(event.x, event.y, currentLayout)
        when (hit) {
          CockpitInstrument.LIGHT_SWITCH -> scope.launch { prefsRepo.togglePanelLightSwitch() }
          CockpitInstrument.GYRO_SWITCH ->
            scope.launch { prefsRepo.updateMotionSensors(!currentSettings.enableMotionSensors) }
          CockpitInstrument.SYNC_KNOB,
          CockpitInstrument.TURN_COORDINATOR,
          CockpitInstrument.RED_PLACARD -> maybeRefreshWeather(force = true)
          CockpitInstrument.QUARTZ_CHRONOMETER -> {
            val isRightHalf = event.x >= currentLayout.positionRect.centerX()
            scope.launch {
              if (isRightHalf && currentSettings.showStopwatchOnChrono) {
                prefsRepo.toggleStopwatchRunPause()
              } else {
                prefsRepo.toggleChronoDisplayMode()
              }
            }
          }
          else -> Unit
        }
      }
      super.onTouchEvent(event)
    }

    override fun onDestroy() {
      visible = false
      handler.removeCallbacks(drawRunnable)
      telemetryMonitor.stopSensors()
      telemetryMonitor.stopBatteryAndStatus()
      scope.cancel()
      super.onDestroy()
    }

    private fun maybeRefreshWeather(force: Boolean) {
      val now = System.currentTimeMillis()
      val cachedAge = now - (currentWeather?.updatedAtMillis ?: 0L)
      val cooldownPassed = now - lastWeatherCheckMs > (if (force) 15_000L else 5 * 60 * 1000L)
      val maxAge = currentSettings.weatherRefreshInterval.intervalMs
      if ((force || currentWeather == null || cachedAge > maxAge) && cooldownPassed) {
        lastWeatherCheckMs = now
        scope.launch {
          val coords =
            if (currentSettings.useGps) weatherRepo.resolveDeviceCoordinates() else null
          if (coords != null) {
            val resolvedCity =
              weatherRepo.reverseGeocodeCity(coords.first, coords.second)
                ?: currentSettings.cityName
            prefsRepo.updateLocation(resolvedCity, coords.first, coords.second, true)
            weatherRepo.fetchAndCacheWeather(resolvedCity, coords.first, coords.second)
          } else {
            weatherRepo.fetchAndCacheWeather(
              currentSettings.cityName,
              currentSettings.latitude,
              currentSettings.longitude,
            )
          }
        }
      }
    }

    private fun drawFrame() {
      val holder = surfaceHolder ?: return
      val currentLayout = layout ?: return
      var canvas: Canvas? = null
      try {
        canvas =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            holder.lockHardwareCanvas()
          } else {
            holder.lockCanvas()
          }
        if (canvas != null) {
          renderer.render(
            canvas = canvas,
            layout = currentLayout,
            settings = currentSettings,
            weather = currentWeather,
            telemetry = telemetry,
            timeMillis = System.currentTimeMillis(),
          )
        }
      } catch (_: IllegalStateException) {
        // Surface was destroyed mid-frame
      } finally {
        if (canvas != null) {
          runCatching { holder.unlockCanvasAndPost(canvas) }
        }
      }
    }

    private fun resolveSystemInsets(height: Int): Pair<Float, Float> {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val wm = getSystemService(WindowManager::class.java)
        val metrics = wm?.currentWindowMetrics
        val insets =
          metrics?.windowInsets?.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars())
        if (insets != null) {
          return insets.top.toFloat() to insets.bottom.toFloat()
        }
      }
      return (height * 0.045f) to (height * 0.04f)
    }
  }
}
