package com.example.cockpit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.CockpitSettings
import com.example.model.DeviceTelemetry
import com.example.model.FcuDisplayMode
import com.example.model.LightingMode
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherData
import java.util.Calendar
import kotlin.math.roundToInt

class CockpitRenderer(context: Context) {
  private val monoTypeface: Typeface =
    runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
      ?: Typeface.MONOSPACE
  private val displayTypeface: Typeface =
    runCatching { ResourcesCompat.getFont(context, R.font.space_grotesk) }.getOrNull()
      ?: Typeface.SANS_SERIF

  private val cockpitBgBitmap: Bitmap? =
    runCatching {
      BitmapFactory.decodeResource(context.resources, R.drawable.airbus_cockpit_bg)
    }.getOrNull()

  private val drawers = CockpitDialDrawers(monoTypeface, displayTypeface)
  private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
  private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val ledGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

  fun render(
    canvas: Canvas,
    layout: CockpitLayout,
    settings: CockpitSettings,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    timeMillis: Long = System.currentTimeMillis(),
  ) {
    val calendar = Calendar.getInstance().apply { timeInMillis = timeMillis }

    // 1. Deep cockpit obsidian backdrop
    overlayPaint.shader = null
    overlayPaint.color = Color.rgb(5, 8, 12)
    canvas.drawRect(0f, 0f, layout.width, layout.height, overlayPaint)

    // 3D parallax offset scaled by user parallaxIntensity setting
    val strength = settings.parallaxIntensity.coerceIn(0.4f, 2.0f)
    val px =
      if (settings.enableParallax && settings.enableMotionSensors) {
        ((telemetry.rollDeg - settings.rollZeroDeg) * 0.28f * strength).coerceIn(-20f, 20f)
      } else 0f
    val py =
      if (settings.enableParallax && settings.enableMotionSensors) {
        ((telemetry.pitchDeg - settings.pitchZeroDeg) * 0.22f * strength).coerceIn(-16f, 16f)
      } else 0f

    canvas.save()
    canvas.translate(px, py)

    // 2. Photorealistic Airbus Cockpit Chassis Wallpaper Image
    cockpitBgBitmap?.let { bmp ->
      canvas.drawBitmap(bmp, null, layout.imageRect, bgPaint)
    }

    // 3. Top FCU LED Windows according to selected FcuDisplayMode
    val windVal =
      WeatherCodeMapper.convertWindValue(weather?.windSpeedKmh ?: 14.0, settings.windUnit)
        .roundToInt()
        .toString()
        .padStart(3, '0')
    val hdgVal =
      (if (settings.enableMotionSensors) ((telemetry.azimuthDeg % 360f) + 360f) % 360f else 270f)
        .roundToInt()
        .rem(360)
        .toString()
        .padStart(3, '0')
    val pressVal =
      WeatherCodeMapper.formatPressureShort(weather?.surfacePressureHpa ?: 1013.2, settings.pressureUnit)
    val tempVal =
      WeatherCodeMapper.convertTempValue(weather?.temperatureC ?: 24.0, settings.tempUnit)
        .roundToInt()
        .let { "$it°" }
    val feelsVal =
      WeatherCodeMapper.convertTempValue(weather?.apparentTempC ?: 24.0, settings.tempUnit)
        .roundToInt()
        .let { "$it°" }
    val humVal = "${weather?.humidityPercent ?: 40}%"
    val uvVal = String.format(java.util.Locale.US, "%.1f", weather?.uvIndex ?: 3.2)
    val battVal = "${telemetry.batteryPercent}%"

    val (w1, w2, w3, w4) =
      when (settings.fcuDisplayMode) {
        FcuDisplayMode.FLIGHT_WX -> listOf(windVal, hdgVal, pressVal, tempVal)
        FcuDisplayMode.COMPASS_ENV -> listOf(hdgVal, windVal, humVal, uvVal)
        FcuDisplayMode.TELEMETRY -> listOf(battVal, hdgVal, pressVal, feelsVal)
      }

    drawers.drawFcuDigitWindow(canvas, layout.fcuSpdRect, w1, "888", settings, showManagedDot = true)
    drawers.drawFcuDigitWindow(canvas, layout.fcuHdgRect, w2, "888", settings, showManagedDot = true)
    drawers.drawFcuDigitWindow(canvas, layout.fcuAltRect, w3, "8888", settings, showManagedDot = false)
    drawers.drawFcuDigitWindow(canvas, layout.fcuVsRect, w4, "+88", settings, showManagedDot = false)

    // 4. Live EFIS & ECAM OLED Displays inside exact cockpit bezels
    drawers.drawPfdScreen(canvas, layout.pfdRect, weather, telemetry, settings, timeMillis)
    drawers.drawNdScreen(canvas, layout.ndRect, weather, telemetry, settings, timeMillis)
    drawers.drawEcamEngScreen(canvas, layout.ecamEngRect, weather, telemetry, settings)
    drawers.drawEcamSysScreen(canvas, layout.ecamSysRect, weather, telemetry, settings)
    drawers.drawWeatherScreen(canvas, layout.weatherRect, weather, settings, timeMillis)
    drawers.drawPositionClockScreen(canvas, layout.positionRect, calendar, weather, settings)
    drawers.drawFplnScreen(canvas, layout.fplnRect, weather, telemetry, settings)

    // 5. Hardware Status Button LEDs (AP Gyro indicator & FD Night indicator)
    if (settings.enableHardwareLeds) {
      ledGlowPaint.strokeWidth = 2.5f
      ledGlowPaint.color =
        if (settings.enableMotionSensors) Color.argb(110, 34, 229, 98)
        else Color.argb(80, 250, 175, 24)
      canvas.drawRoundRect(layout.apButtonsRect, 8f, 8f, ledGlowPaint)

      if (settings.panelLightSwitchOn || settings.lightingMode != LightingMode.DAY) {
        ledGlowPaint.color = Color.argb(95, 46, 210, 255)
        canvas.drawRoundRect(layout.fdButtonRect, 8f, 8f, ledGlowPaint)
      }
    }

    // 6. Optional Lighting Mode atmospheric tint + configurable cockpit vignette
    val tintColor =
      when (settings.lightingMode) {
        LightingMode.NIGHT_GREEN -> Color.argb(40, 16, 185, 80)
        LightingMode.NIGHT_AMBER -> Color.argb(40, 245, 158, 11)
        LightingMode.NIGHT_BLUE -> Color.argb(24, 30, 144, 255)
        LightingMode.DAY -> Color.argb(12, 255, 255, 255)
        LightingMode.AUTO ->
          if (settings.panelLightSwitchOn) Color.argb(38, 245, 158, 11) else Color.TRANSPARENT
      }
    if (tintColor != Color.TRANSPARENT) {
      overlayPaint.shader = null
      overlayPaint.color = tintColor
      canvas.drawRect(layout.imageRect, overlayPaint)
    }

    // Subtle edge vignette around the full panel for theater depth
    val vigAlpha = (settings.vignetteStrength.coerceIn(0f, 1f) * 130f).roundToInt()
    if (vigAlpha > 2) {
      overlayPaint.shader =
        RadialGradient(
          layout.imageRect.centerX(),
          layout.imageRect.centerY(),
          layout.imageRect.height() * 0.65f,
          intArrayOf(Color.TRANSPARENT, Color.argb(vigAlpha, 0, 2, 6)),
          floatArrayOf(0.58f, 1f),
          Shader.TileMode.CLAMP,
        )
      canvas.drawRect(layout.imageRect, overlayPaint)
      overlayPaint.shader = null
    }

    canvas.restore()
  }
}
