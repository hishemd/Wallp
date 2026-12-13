package com.example.cockpit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.CockpitSettings
import com.example.model.DeviceTelemetry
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
    overlayPaint.color = Color.rgb(7, 10, 15)
    canvas.drawRect(0f, 0f, layout.width, layout.height, overlayPaint)

    // Subtle 3D parallax offset if enabled
    val px =
      if (settings.enableParallax && settings.enableMotionSensors) {
        ((telemetry.rollDeg - settings.rollZeroDeg) * 0.24f).coerceIn(-10f, 10f)
      } else 0f
    val py =
      if (settings.enableParallax && settings.enableMotionSensors) {
        ((telemetry.pitchDeg - settings.pitchZeroDeg) * 0.18f).coerceIn(-8f, 8f)
      } else 0f

    canvas.save()
    canvas.translate(px, py)

    // 2. Photorealistic Airbus Cockpit Chassis Wallpaper Image
    cockpitBgBitmap?.let { bmp ->
      canvas.drawBitmap(bmp, null, layout.imageRect, bgPaint)
    }

    // 3. Top FCU Amber Digital Windows (Wind, Heading, Pressure, Temp)
    val windVal =
      WeatherCodeMapper.convertWindValue(weather?.windSpeedKmh ?: 14.0, settings.windUnit)
        .roundToInt()
        .toString()
        .padStart(3, '0')
    val hdgVal =
      (if (settings.enableMotionSensors) telemetry.azimuthDeg else 270f)
        .roundToInt()
        .toString()
        .padStart(3, '0')
    val pressVal = (weather?.surfacePressureHpa ?: 1013.2).roundToInt().toString()
    val tempVal =
      WeatherCodeMapper.convertTempValue(weather?.temperatureC ?: 24.0, settings.tempUnit)
        .roundToInt()
        .let { if (it >= 0) "$it°" else "${it}°" }

    drawers.drawFcuDigitWindow(canvas, layout.fcuSpdRect, windVal)
    drawers.drawFcuDigitWindow(canvas, layout.fcuHdgRect, hdgVal)
    drawers.drawFcuDigitWindow(canvas, layout.fcuAltRect, pressVal)
    drawers.drawFcuDigitWindow(canvas, layout.fcuVsRect, tempVal)

    // 4. Live EFIS & ECAM OLED Displays inside the exact cockpit bezels
    drawers.drawPfdScreen(canvas, layout.pfdRect, weather, telemetry, settings, timeMillis)
    drawers.drawNdScreen(canvas, layout.ndRect, weather, telemetry, settings, timeMillis)
    drawers.drawEcamEngScreen(canvas, layout.ecamEngRect, weather, telemetry, settings)
    drawers.drawEcamSysScreen(canvas, layout.ecamSysRect, weather, telemetry, settings)
    drawers.drawWeatherScreen(canvas, layout.weatherRect, weather, settings, timeMillis)
    drawers.drawPositionClockScreen(canvas, layout.positionRect, calendar, weather, settings)
    drawers.drawFplnScreen(canvas, layout.fplnRect, weather, telemetry, settings)

    // 5. Optional Lighting Mode atmospheric tint over cockpit
    val tintColor =
      when (settings.lightingMode) {
        LightingMode.NIGHT_GREEN -> Color.argb(42, 16, 185, 80)
        LightingMode.NIGHT_AMBER -> Color.argb(42, 245, 158, 11)
        LightingMode.NIGHT_BLUE -> Color.argb(26, 30, 144, 255)
        LightingMode.DAY -> Color.argb(14, 255, 255, 255)
        LightingMode.AUTO ->
          if (settings.panelLightSwitchOn) Color.argb(40, 245, 158, 11) else Color.TRANSPARENT
      }
    if (tintColor != Color.TRANSPARENT) {
      overlayPaint.color = tintColor
      canvas.drawRect(layout.imageRect, overlayPaint)
    }

    canvas.restore()
  }
}
