package com.example.cockpit

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.CockpitSettings
import com.example.model.DeviceTelemetry
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherConditionKind
import com.example.model.WeatherData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

class CockpitRenderer(context: Context) {
  private val monoTypeface: Typeface =
    runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
      ?: Typeface.MONOSPACE
  private val displayTypeface: Typeface =
    runCatching { ResourcesCompat.getFont(context, R.font.space_grotesk) }.getOrNull()
      ?: Typeface.SANS_SERIF

  private val drawers = CockpitDialDrawers(monoTypeface, displayTypeface)
  private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
  private val labelPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = displayTypeface
      textAlign = Paint.Align.CENTER
    }
  private val monoPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = monoTypeface
      textAlign = Paint.Align.CENTER
    }

  fun render(
    canvas: Canvas,
    layout: CockpitLayout,
    settings: CockpitSettings,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    timeMillis: Long = System.currentTimeMillis(),
  ) {
    val palette = CockpitThemePalettes.resolve(settings, weather)
    val calendar = Calendar.getInstance().apply { timeInMillis = timeMillis }

    // 1. Deep outer backdrop
    fillPaint.shader = null
    fillPaint.color = palette.outerVoid
    canvas.drawRect(0f, 0f, layout.width, layout.height, fillPaint)

    // 2. Top & Bottom HUD Framing Banners (for crisp lockscreen/homescreen glanceability)
    drawTopBriefingBanner(canvas, layout.topBannerRect, calendar, settings, weather, palette)
    drawBottomTelemetryBanner(canvas, layout.bottomBannerRect, settings, weather, telemetry, palette)

    // 3. Main Cockpit Panel Chassis (Brushed Aluminum / Night Gunmetal)
    val pRect = layout.panelRect
    val cornerR = pRect.width() * 0.055f
    fillPaint.shader =
      LinearGradient(
        pRect.left,
        pRect.top,
        pRect.right,
        pRect.bottom,
        palette.panelTop,
        palette.panelBottom,
        Shader.TileMode.CLAMP,
      )
    canvas.drawRoundRect(pRect, cornerR, cornerR, fillPaint)
    fillPaint.shader = null

    strokePaint.color = palette.panelBorder
    strokePaint.strokeWidth = pRect.width() * 0.014f
    canvas.drawRoundRect(pRect, cornerR, cornerR, strokePaint)

    // 4. Header Row: Tail Sign, Warning LEDs, Dimmers, Annunciator Lamps
    drawHeaderRow(canvas, layout, settings, weather, telemetry, palette, timeMillis)

    // 5. Eight Primary Flight Instruments
    for (dial in layout.primaryDials) {
      when (dial.instrument) {
        com.example.model.CockpitInstrument.MANIFOLD_PRESSURE ->
          drawers.drawPressureDial(canvas, dial, weather, palette)
        com.example.model.CockpitInstrument.AIRSPEED_WIND ->
          drawers.drawWindDial(canvas, dial, weather, settings, palette)
        com.example.model.CockpitInstrument.ATTITUDE_HORIZON ->
          drawers.drawAttitudeHorizon(canvas, dial, weather, telemetry, settings, palette, timeMillis)
        com.example.model.CockpitInstrument.ALTIMETER_TEMP ->
          drawers.drawAltimeterTemp(canvas, dial, weather, settings, palette)
        com.example.model.CockpitInstrument.ROTOR_RPM ->
          drawers.drawRpmClockDial(canvas, dial, calendar, palette)
        com.example.model.CockpitInstrument.TURN_COORDINATOR ->
          drawers.drawTurnCoordinator(canvas, dial, weather, telemetry, settings, palette)
        com.example.model.CockpitInstrument.HEADING_COMPASS ->
          drawers.drawHeadingCompass(canvas, dial, weather, telemetry, settings, palette)
        com.example.model.CockpitInstrument.VSI_HUMIDITY ->
          drawers.drawVsiHumidity(canvas, dial, weather, palette)
        else -> Unit
      }
    }

    // 6. Six Rectangular Engine / Environment Gauges
    val batt = telemetry.batteryPercent
    val precip = weather?.precipProbPercent ?: 0
    val feels = weather?.apparentTempC ?: 24.0
    val gusts = weather?.windGustsKmh ?: 18.0
    val uv = weather?.uvIndex ?: 3.0
    val ampFrac = if (telemetry.isCharging) 0.78f else 0.34f
    val ampLabel = if (telemetry.isCharging) "+CHG" else "-BAT"

    for (g in layout.engineGauges) {
      when (g.instrument) {
        com.example.model.CockpitInstrument.FUEL_BATTERY ->
          drawers.drawMiniEngineGauge(
            canvas,
            g.rect,
            "FUEL/BAT",
            "$batt%",
            batt / 100f,
            batt <= 20,
            palette,
          )
        com.example.model.CockpitInstrument.FUEL_PRESS_PRECIP ->
          drawers.drawMiniEngineGauge(
            canvas,
            g.rect,
            "PRECIP",
            "$precip%",
            precip / 100f,
            precip >= 70,
            palette,
          )
        com.example.model.CockpitInstrument.CYL_TEMP_FEELS ->
          drawers.drawMiniEngineGauge(
            canvas,
            g.rect,
            "FEELS",
            WeatherCodeMapper.formatTemp(feels, settings.tempUnit),
            ((feels.toFloat() + 10f) / 60f).coerceIn(0f, 1f),
            feels >= 40.0,
            palette,
          )
        com.example.model.CockpitInstrument.OIL_PRESS_GUSTS ->
          drawers.drawMiniEngineGauge(
            canvas,
            g.rect,
            "GUSTS",
            WeatherCodeMapper.formatWind(gusts, settings.windUnit),
            (gusts.toFloat() / 80f).coerceIn(0f, 1f),
            gusts >= 50.0,
            palette,
          )
        com.example.model.CockpitInstrument.OIL_TEMP_UV ->
          drawers.drawMiniEngineGauge(
            canvas,
            g.rect,
            "UV / CLD",
            String.format(Locale.US, "%.1f", uv),
            (uv.toFloat() / 11f).coerceIn(0f, 1f),
            uv >= 8.0,
            palette,
          )
        com.example.model.CockpitInstrument.AMP_CHARGING ->
          drawers.drawMiniEngineGauge(
            canvas,
            g.rect,
            "AMP",
            ampLabel,
            ampFrac,
            batt <= 15 && !telemetry.isCharging,
            palette,
          )
        else -> Unit
      }
    }

    // 7. Red Operational Placard + VOR + Quartz Chronometer + Hobbs + Console Switches
    drawers.drawRedPlacard(canvas, layout.placardRect.rect, weather, settings, palette)
    drawers.drawVorDial(canvas, layout.vorDial, weather, palette)
    drawers.drawQuartzChronometer(canvas, layout.chronoDial, calendar, settings, telemetry, palette)
    drawers.drawHobbsMeter(canvas, layout.hobbsRect.rect, calendar, palette)
    drawBottomConsole(canvas, layout, settings, telemetry, palette)
  }

  private fun drawTopBriefingBanner(
    canvas: Canvas,
    rect: RectF,
    calendar: Calendar,
    settings: CockpitSettings,
    weather: WeatherData?,
    palette: CockpitPalette,
  ) {
    if (rect.height() < 18f) return
    fillPaint.shader = null
    fillPaint.color = if (palette.isNight) Color.rgb(18, 22, 26) else Color.rgb(22, 27, 33)
    canvas.drawRoundRect(rect, rect.height() * 0.24f, rect.height() * 0.24f, fillPaint)
    strokePaint.color = if (palette.isNight) palette.accentText else Color.rgb(66, 78, 92)
    strokePaint.strokeWidth = 2f
    canvas.drawRoundRect(rect, rect.height() * 0.24f, rect.height() * 0.24f, strokePaint)

    val timePattern = if (settings.use24HourClock) "HH:mm" else "hh:mm a"
    val timeStr = SimpleDateFormat(timePattern, Locale.US).format(calendar.time)
    val dateStr = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(calendar.time)
    val city = weather?.cityName ?: settings.cityName
    val tempStr = weather?.let { WeatherCodeMapper.formatTemp(it.temperatureC, settings.tempUnit) } ?: "--°"
    val condStr = weather?.let { WeatherCodeMapper.aviationTag(it.weatherCode) } ?: "SYNCING"

    monoPaint.color = palette.accentText
    monoPaint.textAlign = Paint.Align.LEFT
    monoPaint.isFakeBoldText = true
    monoPaint.textSize = (rect.height() * 0.42f).coerceAtMost(38f)
    canvas.drawText(timeStr, rect.left + rect.width() * 0.04f, rect.centerY() + monoPaint.textSize * 0.10f, monoPaint)

    labelPaint.color = Color.argb(200, 220, 230, 240)
    labelPaint.textAlign = Paint.Align.LEFT
    labelPaint.isFakeBoldText = false
    labelPaint.textSize = (rect.height() * 0.24f).coerceAtMost(22f)
    canvas.drawText(dateStr, rect.left + rect.width() * 0.04f, rect.bottom - rect.height() * 0.14f, labelPaint)

    monoPaint.textAlign = Paint.Align.RIGHT
    monoPaint.color = Color.WHITE
    monoPaint.textSize = (rect.height() * 0.36f).coerceAtMost(34f)
    canvas.drawText("$city  $tempStr", rect.right - rect.width() * 0.04f, rect.centerY() + monoPaint.textSize * 0.06f, monoPaint)

    labelPaint.textAlign = Paint.Align.RIGHT
    labelPaint.color = palette.accentText
    labelPaint.textSize = (rect.height() * 0.23f).coerceAtMost(21f)
    canvas.drawText(condStr, rect.right - rect.width() * 0.04f, rect.bottom - rect.height() * 0.14f, labelPaint)

    // Restore default center alignment
    monoPaint.textAlign = Paint.Align.CENTER
    labelPaint.textAlign = Paint.Align.CENTER
  }

  private fun drawBottomTelemetryBanner(
    canvas: Canvas,
    rect: RectF,
    settings: CockpitSettings,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    palette: CockpitPalette,
  ) {
    if (rect.height() < 18f) return
    fillPaint.shader = null
    fillPaint.color = if (palette.isNight) Color.rgb(18, 22, 26) else Color.rgb(22, 27, 33)
    canvas.drawRoundRect(rect, rect.height() * 0.24f, rect.height() * 0.24f, fillPaint)
    strokePaint.color = Color.rgb(55, 65, 76)
    strokePaint.strokeWidth = 1.5f
    canvas.drawRoundRect(rect, rect.height() * 0.24f, rect.height() * 0.24f, strokePaint)

    val windStr =
      weather?.let { WeatherCodeMapper.formatWind(it.windSpeedKmh, settings.windUnit) } ?: "--"
    val pressStr = weather?.let { "${it.surfacePressureHpa.toInt()} hPa" } ?: "---- hPa"
    val humStr = weather?.let { "${it.humidityPercent}% RH" } ?: "--%"
    val battStr = if (telemetry.isCharging) "CHG ${telemetry.batteryPercent}%" else "BAT ${telemetry.batteryPercent}%"

    monoPaint.color = Color.rgb(220, 232, 240)
    monoPaint.textSize = (rect.height() * 0.30f).coerceAtMost(25f)
    monoPaint.isFakeBoldText = true
    canvas.drawText(
      "WIND $windStr   •   $pressStr   •   $humStr   •   $battStr",
      rect.centerX(),
      rect.centerY() + monoPaint.textSize * 0.34f,
      monoPaint,
    )
  }

  private fun drawHeaderRow(
    canvas: Canvas,
    layout: CockpitLayout,
    settings: CockpitSettings,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    palette: CockpitPalette,
    timeMillis: Long,
  ) {
    // Tail Sign Plate (N300CK)
    val tp = layout.tailPlateRect
    fillPaint.shader = null
    fillPaint.color = Color.rgb(20, 24, 28)
    canvas.drawRoundRect(tp, tp.height() * 0.14f, tp.height() * 0.14f, fillPaint)
    strokePaint.color = Color.rgb(185, 192, 200)
    strokePaint.strokeWidth = 2f
    canvas.drawRoundRect(tp, tp.height() * 0.14f, tp.height() * 0.14f, strokePaint)

    monoPaint.color = if (palette.isNight) palette.accentText else Color.WHITE
    monoPaint.textSize = tp.height() * 0.56f
    monoPaint.isFakeBoldText = true
    canvas.drawText(settings.tailSign, tp.centerX(), tp.centerY() + monoPaint.textSize * 0.35f, monoPaint)

    // Left Red Warning LED (blinks on low battery or storm)
    val alertPulse = ((timeMillis / 500L) % 2L == 0L)
    val lowVolt = telemetry.batteryPercent <= 20 && !telemetry.isCharging
    val storm =
      weather != null &&
        WeatherCodeMapper.classify(weather.weatherCode) == WeatherConditionKind.THUNDERSTORM
    val leftActive = (lowVolt || storm) && alertPulse
    drawIndicatorLamp(
      canvas,
      layout.warningLedLeft.x,
      layout.warningLedLeft.y,
      layout.ledRadius * 0.85f,
      if (leftActive) Color.rgb(255, 55, 45) else Color.rgb(120, 28, 26),
      leftActive,
    )

    // Two Dimmer Knobs (AVIONICS / PANEL LT)
    drawDimmerKnob(
      canvas,
      layout.dimmerLeft.x,
      layout.dimmerLeft.y,
      layout.ledRadius * 1.15f,
      if (palette.isNight) 35f else -45f,
      "AVN LT",
      palette,
    )
    drawDimmerKnob(
      canvas,
      layout.dimmerRight.x,
      layout.dimmerRight.y,
      layout.ledRadius * 1.15f,
      if (settings.panelLightSwitchOn || palette.isNight) 55f else -35f,
      "PNL LT",
      palette,
    )

    // 5 Amber Annunciators
    val precipActive = (weather?.precipProbPercent ?: 0) >= 50
    val highTempActive = (weather?.temperatureC ?: 20.0) >= 35.0
    val windActive = (weather?.windSpeedKmh ?: 0.0) >= 30.0
    val syncedActive = weather != null && telemetry.isOnline

    val states =
      listOf(
        lowVolt to "VOLT",
        precipActive to "RAIN",
        highTempActive to "HEAT",
        windActive to "WIND",
        syncedActive to "SYNC",
      )
    layout.annunciators.forEachIndexed { idx, pt ->
      val (lit, lbl) = states[idx]
      val color = if (idx == 4 && lit) Color.rgb(52, 211, 153) else if (lit) Color.rgb(255, 165, 25) else Color.rgb(112, 74, 24)
      drawIndicatorLamp(canvas, pt.x, pt.y, layout.ledRadius, color, lit)
      labelPaint.color = palette.labelDark
      labelPaint.textSize = layout.ledRadius * 0.72f
      labelPaint.isFakeBoldText = true
      canvas.drawText(lbl, pt.x, pt.y + layout.ledRadius * 1.95f, labelPaint)
    }

    // Right Red Horn/Test LED
    drawIndicatorLamp(
      canvas,
      layout.warningLedRight.x,
      layout.warningLedRight.y,
      layout.ledRadius * 0.85f,
      if (!telemetry.isOnline) Color.rgb(255, 65, 50) else Color.rgb(120, 28, 26),
      !telemetry.isOnline,
    )
  }

  private fun drawIndicatorLamp(
    canvas: Canvas,
    x: Float,
    y: Float,
    r: Float,
    color: Int,
    glow: Boolean,
  ) {
    fillPaint.shader = null
    fillPaint.color = Color.rgb(34, 38, 42)
    canvas.drawCircle(x, y, r * 1.15f, fillPaint)
    if (glow) {
      fillPaint.color = Color.argb(95, Color.red(color), Color.green(color), Color.blue(color))
      canvas.drawCircle(x, y, r * 1.65f, fillPaint)
    }
    fillPaint.color = color
    canvas.drawCircle(x, y, r * 0.88f, fillPaint)
    fillPaint.color = Color.argb(110, 255, 255, 255)
    canvas.drawCircle(x - r * 0.25f, y - r * 0.25f, r * 0.25f, fillPaint)
  }

  private fun drawDimmerKnob(
    canvas: Canvas,
    x: Float,
    y: Float,
    r: Float,
    angleDeg: Float,
    label: String,
    palette: CockpitPalette,
  ) {
    fillPaint.shader = null
    fillPaint.color = Color.rgb(26, 30, 35)
    canvas.drawCircle(x, y, r, fillPaint)
    strokePaint.color = Color.rgb(130, 140, 150)
    strokePaint.strokeWidth = 2f
    canvas.drawCircle(x, y, r, strokePaint)

    val rad = Math.toRadians((angleDeg - 90f).toDouble())
    strokePaint.color = Color.WHITE
    strokePaint.strokeWidth = r * 0.22f
    canvas.drawLine(x, y, x + cos(rad).toFloat() * r * 0.82f, y + sin(rad).toFloat() * r * 0.82f, strokePaint)

    labelPaint.color = palette.labelDark
    labelPaint.textSize = r * 0.62f
    labelPaint.isFakeBoldText = true
    canvas.drawText(label, x, y + r * 1.72f, labelPaint)
  }

  private fun drawBottomConsole(
    canvas: Canvas,
    layout: CockpitLayout,
    settings: CockpitSettings,
    telemetry: DeviceTelemetry,
    palette: CockpitPalette,
  ) {
    val pRect = layout.panelRect
    val pW = pRect.width()
    val pH = pRect.height()

    // Left: Interactive Panel Lights Switch Box
    val swRect = layout.lightSwitchRect.rect
    fillPaint.shader = null
    fillPaint.color = Color.rgb(22, 26, 30)
    canvas.drawRoundRect(swRect, swRect.height() * 0.12f, swRect.height() * 0.12f, fillPaint)
    strokePaint.color = Color.rgb(160, 168, 176)
    strokePaint.strokeWidth = 2f
    canvas.drawRoundRect(swRect, swRect.height() * 0.12f, swRect.height() * 0.12f, strokePaint)

    // 3 indicator dots + toggle lever
    val lightOn = palette.isNight || settings.panelLightSwitchOn
    fillPaint.color = if (lightOn) palette.arcGreen else Color.rgb(80, 90, 96)
    canvas.drawCircle(swRect.left + swRect.width() * 0.22f, swRect.centerY(), swRect.height() * 0.14f, fillPaint)
    fillPaint.color = if (telemetry.isOnline) Color.rgb(240, 244, 248) else palette.arcRed
    canvas.drawCircle(swRect.centerX(), swRect.centerY(), swRect.height() * 0.14f, fillPaint)
    fillPaint.color = if (settings.enableMotionSensors) palette.arcAmber else Color.rgb(80, 90, 96)
    canvas.drawCircle(swRect.right - swRect.width() * 0.22f, swRect.centerY(), swRect.height() * 0.14f, fillPaint)

    labelPaint.color = Color.WHITE
    labelPaint.textSize = swRect.height() * 0.24f
    labelPaint.isFakeBoldText = true
    canvas.drawText(
      if (lightOn) "NIGHT LT: ON" else "PANEL LIGHT",
      swRect.centerX(),
      swRect.top + swRect.height() * 0.26f,
      labelPaint,
    )

    // Circuit Breaker Buttons Row (bottom left/center)
    val breakerSpecs = listOf("5", "3", "1", "5", "20", "3")
    val brY = pRect.top + pH * 0.946f
    val brR = pW * 0.022f
    breakerSpecs.forEachIndexed { idx, num ->
      val bx = pRect.left + pW * (0.09f + idx * 0.068f)
      fillPaint.color = Color.rgb(24, 28, 32)
      canvas.drawCircle(bx, brY, brR, fillPaint)
      strokePaint.color = Color.rgb(175, 182, 190)
      strokePaint.strokeWidth = 1.5f
      canvas.drawCircle(bx, brY, brR, strokePaint)
      monoPaint.color = Color.WHITE
      monoPaint.textSize = brR * 0.95f
      canvas.drawText(num, bx, brY + monoPaint.textSize * 0.35f, monoPaint)
    }

    // Center Red Master Ring + Guarded Switch
    val masterX = pRect.left + pW * 0.55f
    val masterY = pRect.top + pH * 0.938f
    fillPaint.color = palette.arcRed
    canvas.drawCircle(masterX, masterY, pW * 0.036f, fillPaint)
    fillPaint.color = Color.rgb(24, 28, 32)
    canvas.drawCircle(masterX, masterY, pW * 0.024f, fillPaint)

    // Guarded red switch next to master ring
    val guardRect = RectF(pRect.left + pW * 0.62f, pRect.top + pH * 0.905f, pRect.left + pW * 0.675f, pRect.top + pH * 0.968f)
    fillPaint.color = palette.arcRed
    canvas.drawRoundRect(guardRect, 4f, 4f, fillPaint)
    fillPaint.color = Color.rgb(210, 215, 220)
    canvas.drawCircle(guardRect.centerX(), guardRect.centerY(), guardRect.width() * 0.28f, fillPaint)

    // Ignition Rotary Switch (OFF / R / L / BOTH)
    val igX = layout.ignitionCenter.x
    val igY = layout.ignitionCenter.y
    val igR = pW * 0.038f
    fillPaint.color = Color.rgb(168, 175, 182)
    canvas.drawCircle(igX, igY, igR, fillPaint)
    strokePaint.color = Color.rgb(44, 50, 56)
    strokePaint.strokeWidth = 2f
    canvas.drawCircle(igX, igY, igR, strokePaint)
    strokePaint.strokeWidth = igR * 0.28f
    canvas.drawLine(igX - igR * 0.4f, igY + igR * 0.4f, igX + igR * 0.5f, igY - igR * 0.5f, strokePaint)
    labelPaint.color = palette.labelDark
    labelPaint.textSize = igR * 0.52f
    canvas.drawText("BOTH", igX, igY - igR * 1.15f, labelPaint)

    // Red Pull Fuel / Sync Knob (bottom right)
    val fkX = layout.fuelKnobCenter.x
    val fkY = layout.fuelKnobCenter.y
    val fkR = pW * 0.038f
    fillPaint.color = palette.arcRed
    canvas.drawCircle(fkX, fkY, fkR, fillPaint)
    strokePaint.color = Color.WHITE
    strokePaint.strokeWidth = 2f
    canvas.drawCircle(fkX, fkY, fkR * 0.85f, strokePaint)
    labelPaint.color = Color.WHITE
    labelPaint.textSize = fkR * 0.42f
    canvas.drawText("FUEL", fkX, fkY + labelPaint.textSize * 0.35f, labelPaint)
  }
}
