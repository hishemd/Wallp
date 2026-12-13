package com.example.cockpit

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.model.CockpitSettings
import com.example.model.DeviceTelemetry
import com.example.model.TempUnit
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherConditionKind
import com.example.model.WeatherData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class CockpitDialDrawers(
  monoTypeface: Typeface,
  displayTypeface: Typeface,
) {
  private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
  private val textPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = displayTypeface
      textAlign = Paint.Align.CENTER
    }
  private val monoPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = monoTypeface
      textAlign = Paint.Align.CENTER
    }
  private val path = Path()
  private val arcRect = RectF()

  private val oledBg = Color.rgb(4, 7, 11)
  private val efisGreen = Color.rgb(34, 229, 90)
  private val efisCyan = Color.rgb(46, 206, 250)
  private val efisAmber = Color.rgb(250, 204, 21)
  private val efisRed = Color.rgb(244, 67, 54)
  private val efisMagenta = Color.rgb(228, 72, 232)
  private val fcuAmber = Color.rgb(255, 184, 18)

  fun drawFcuDigitWindow(canvas: Canvas, rect: RectF, value: String) {
    fillPaint.shader = null
    fillPaint.color = Color.rgb(8, 10, 14)
    canvas.drawRoundRect(rect, rect.height() * 0.14f, rect.height() * 0.14f, fillPaint)

    // Subtle amber glow behind 7-seg digits
    monoPaint.color = fcuAmber
    monoPaint.isFakeBoldText = true
    monoPaint.textAlign = Paint.Align.CENTER
    monoPaint.textSize = rect.height() * 0.72f
    monoPaint.setShadowLayer(rect.height() * 0.22f, 0f, 0f, Color.argb(120, 255, 175, 0))
    canvas.drawText(value, rect.centerX(), rect.centerY() + monoPaint.textSize * 0.35f, monoPaint)
    monoPaint.clearShadowLayer()
  }

  // 1. Primary Flight Display (PFD)
  fun drawPfdScreen(
    canvas: Canvas,
    rect: RectF,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    settings: CockpitSettings,
    timeMillis: Long,
  ) {
    fillPaint.shader = null
    fillPaint.color = oledBg
    canvas.drawRoundRect(rect, rect.width() * 0.03f, rect.width() * 0.03f, fillPaint)

    val w = rect.width()
    val h = rect.height()

    // Top FMA strip
    val fmaY = rect.top + h * 0.095f
    monoPaint.textAlign = Paint.Align.CENTER
    monoPaint.isFakeBoldText = true
    monoPaint.textSize = h * 0.068f
    monoPaint.color = efisGreen
    canvas.drawText("WIND", rect.left + w * 0.17f, fmaY, monoPaint)
    canvas.drawText("ATT", rect.centerX(), fmaY, monoPaint)
    canvas.drawText("TEMP", rect.left + w * 0.83f, fmaY, monoPaint)

    strokePaint.color = Color.argb(120, 140, 175, 210)
    strokePaint.strokeWidth = 1.5f
    canvas.drawLine(rect.left + w * 0.30f, rect.top + h * 0.03f, rect.left + w * 0.30f, rect.top + h * 0.12f, strokePaint)
    canvas.drawLine(rect.left + w * 0.70f, rect.top + h * 0.03f, rect.left + w * 0.70f, rect.top + h * 0.12f, strokePaint)

    // Left Tape: Wind Speed
    val leftTape = RectF(rect.left + w * 0.04f, rect.top + h * 0.17f, rect.left + w * 0.21f, rect.top + h * 0.85f)
    val windVal = WeatherCodeMapper.convertWindValue(weather?.windSpeedKmh ?: 14.0, settings.windUnit).toFloat()
    drawVerticalTape(
      canvas = canvas,
      tapeRect = leftTape,
      currentValue = windVal,
      stepValue = 10f,
      pixelsPerUnit = leftTape.height() / 45f,
      isLeftTape = true,
      highlightColor = efisGreen,
    )

    // Right Tape: Temperature
    val rightTape = RectF(rect.left + w * 0.79f, rect.top + h * 0.17f, rect.left + w * 0.96f, rect.top + h * 0.85f)
    val tempVal = WeatherCodeMapper.convertTempValue(weather?.temperatureC ?: 24.0, settings.tempUnit).toFloat()
    drawVerticalTape(
      canvas = canvas,
      tapeRect = rightTape,
      currentValue = tempVal,
      stepValue = 5f,
      pixelsPerUnit = rightTape.height() / 22f,
      isLeftTape = false,
      highlightColor = efisCyan,
    )

    // Center Spherical Artificial Horizon
    val cx = rect.centerX()
    val cy = rect.top + h * 0.51f
    val r = w * 0.255f
    val roll =
      if (settings.enableMotionSensors) (telemetry.rollDeg - settings.rollZeroDeg).coerceIn(-45f, 45f)
      else 0f
    val pitch =
      if (settings.enableMotionSensors) (telemetry.pitchDeg - settings.pitchZeroDeg).coerceIn(-30f, 30f)
      else 0f

    val cond = WeatherCodeMapper.classify(weather?.weatherCode ?: 0)
    val isDay = weather?.isDay ?: true

    canvas.save()
    path.reset()
    path.addCircle(cx, cy, r, Path.Direction.CW)
    canvas.clipPath(path)

    canvas.translate(cx, cy)
    canvas.rotate(-roll)
    canvas.translate(0f, (pitch / 35f) * r * 0.6f)

    // Sky & Earth
    fillPaint.color =
      when {
        cond == WeatherConditionKind.THUNDERSTORM -> Color.rgb(28, 52, 92)
        !isDay -> Color.rgb(18, 76, 168)
        else -> Color.rgb(24, 132, 250)
      }
    canvas.drawRect(-r * 1.6f, -r * 1.6f, r * 1.6f, 0f, fillPaint)

    fillPaint.color = Color.rgb(156, 94, 32)
    canvas.drawRect(-r * 1.6f, 0f, r * 1.6f, r * 1.6f, fillPaint)

    // Horizon line & Pitch Ladder
    strokePaint.color = Color.WHITE
    strokePaint.strokeWidth = 2f
    canvas.drawLine(-r * 1.4f, 0f, r * 1.4f, 0f, strokePaint)
    for (p in listOf(-2, -1, 1, 2)) {
      val py = p * r * 0.22f
      val hw = if (p % 2 == 0) r * 0.28f else r * 0.14f
      canvas.drawLine(-hw, py, hw, py, strokePaint)
    }

    // Weather particles inside horizon
    val phase = (timeMillis % 3600L) / 3600f
    if (cond == WeatherConditionKind.RAIN || cond == WeatherConditionKind.THUNDERSTORM) {
      strokePaint.color = Color.argb(180, 180, 230, 255)
      strokePaint.strokeWidth = 1.5f
      for (i in 0 until 8) {
        val rx = -r * 0.65f + i * r * 0.18f
        val ry = (((phase * 2.2f + i * 0.27f) % 1f) - 0.5f) * r * 1.4f
        canvas.drawLine(rx, ry, rx - r * 0.05f, ry + r * 0.15f, strokePaint)
      }
    } else if (cond == WeatherConditionKind.SNOW) {
      fillPaint.color = Color.argb(220, 255, 255, 255)
      for (i in 0 until 10) {
        val sx = -r * 0.65f + i * r * 0.14f
        val sy = (((phase + i * 0.21f) % 1f) - 0.5f) * r * 1.4f
        canvas.drawCircle(sx, sy, r * 0.025f, fillPaint)
      }
    }
    canvas.restore()

    // Horizon outer ring & bank ticks
    strokePaint.color = Color.argb(180, 220, 235, 250)
    strokePaint.strokeWidth = 1.5f
    canvas.drawCircle(cx, cy, r, strokePaint)

    // Fixed yellow/green Airbus Flight Director square & wings
    strokePaint.color = efisAmber
    strokePaint.strokeWidth = (r * 0.08f).coerceAtLeast(2f)
    canvas.drawLine(cx - r * 0.42f, cy, cx - r * 0.14f, cy, strokePaint)
    canvas.drawLine(cx + r * 0.14f, cy, cx + r * 0.42f, cy, strokePaint)
    fillPaint.color = efisAmber
    canvas.drawRect(cx - r * 0.06f, cy - r * 0.06f, cx + r * 0.06f, cy + r * 0.06f, fillPaint)

    // Bottom QNH readout
    val press = (weather?.surfacePressureHpa ?: 1013.2).toInt()
    monoPaint.color = efisAmber
    monoPaint.textSize = h * 0.068f
    monoPaint.textAlign = Paint.Align.CENTER
    canvas.drawText("QNH $press", cx, rect.bottom - h * 0.05f, monoPaint)
  }

  private fun drawVerticalTape(
    canvas: Canvas,
    tapeRect: RectF,
    currentValue: Float,
    stepValue: Float,
    pixelsPerUnit: Float,
    isLeftTape: Boolean,
    highlightColor: Int,
  ) {
    canvas.save()
    canvas.clipRect(tapeRect)
    fillPaint.color = Color.rgb(34, 46, 70)
    canvas.drawRect(tapeRect, fillPaint)

    val centerY = tapeRect.centerY()
    val startVal = ((currentValue - 4 * stepValue) / stepValue).toInt() * stepValue
    val endVal = ((currentValue + 4 * stepValue) / stepValue).toInt() * stepValue

    var v = startVal
    while (v <= endVal + 0.1f) {
      val dy = (currentValue - v) * pixelsPerUnit
      val y = centerY + dy
      if (y in (tapeRect.top - 10f)..(tapeRect.bottom + 10f)) {
        strokePaint.color = Color.WHITE
        strokePaint.strokeWidth = 1.5f
        val xTickStart = if (isLeftTape) tapeRect.right - tapeRect.width() * 0.25f else tapeRect.left
        val xTickEnd = if (isLeftTape) tapeRect.right else tapeRect.left + tapeRect.width() * 0.25f
        canvas.drawLine(xTickStart, y, xTickEnd, y, strokePaint)

        monoPaint.color = Color.WHITE
        monoPaint.textSize = tapeRect.width() * 0.34f
        monoPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("${v.toInt()}", tapeRect.centerX(), y + monoPaint.textSize * 0.35f, monoPaint)
      }
      v += stepValue
    }
    canvas.restore()

    // Center highlighted value window
    val boxH = tapeRect.height() * 0.15f
    val box = RectF(tapeRect.left - 2f, centerY - boxH / 2f, tapeRect.right + 2f, centerY + boxH / 2f)
    fillPaint.color = Color.rgb(6, 10, 16)
    canvas.drawRect(box, fillPaint)
    strokePaint.color = highlightColor
    strokePaint.strokeWidth = 2f
    canvas.drawRect(box, strokePaint)

    monoPaint.color = highlightColor
    monoPaint.textSize = box.height() * 0.65f
    monoPaint.textAlign = Paint.Align.CENTER
    canvas.drawText("${currentValue.toInt()}", box.centerX(), box.centerY() + monoPaint.textSize * 0.35f, monoPaint)
  }

  // 2. Navigation Display (ND) -> Compass Rose + Live Weather Radar
  fun drawNdScreen(
    canvas: Canvas,
    rect: RectF,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    settings: CockpitSettings,
    timeMillis: Long,
  ) {
    fillPaint.shader = null
    fillPaint.color = oledBg
    canvas.drawRoundRect(rect, rect.width() * 0.03f, rect.width() * 0.03f, fillPaint)

    val w = rect.width()
    val h = rect.height()

    // Top data row
    val windVal = WeatherCodeMapper.convertWindValue(weather?.windSpeedKmh ?: 14.0, settings.windUnit).toInt()
    val hdgVal = (if (settings.enableMotionSensors) telemetry.azimuthDeg else 0f).toInt()
    val wDir = weather?.windDirectionDeg ?: 315

    monoPaint.textSize = h * 0.065f
    monoPaint.isFakeBoldText = true
    monoPaint.textAlign = Paint.Align.LEFT
    monoPaint.color = Color.WHITE
    canvas.drawText("WND ${windVal}", rect.left + w * 0.04f, rect.top + h * 0.095f, monoPaint)

    monoPaint.textAlign = Paint.Align.CENTER
    monoPaint.color = efisGreen
    canvas.drawText("HDG ${hdgVal.toString().padStart(3, '0')}", rect.centerX(), rect.top + h * 0.095f, monoPaint)

    monoPaint.textAlign = Paint.Align.RIGHT
    monoPaint.color = efisAmber
    canvas.drawText("${WeatherCodeMapper.cardinalDirection(wDir)} $wDir°", rect.right - w * 0.04f, rect.top + h * 0.095f, monoPaint)

    // Compass arc & radar range rings anchored near bottom center
    val cx = rect.centerX()
    val cy = rect.bottom - h * 0.14f
    val maxR = h * 0.72f

    canvas.save()
    canvas.clipRect(rect)

    // Weather Radar Echoes (driven by real cloudCover & precipProb)
    val precip = weather?.precipProbPercent ?: 15
    val clouds = weather?.cloudCoverPercent ?: 20
    if (precip >= 20 || clouds >= 35) {
      val intensityAlpha = (85 + precip).coerceAtMost(210)
      fillPaint.color = Color.argb(intensityAlpha, 24, 210, 64)
      canvas.drawCircle(cx + maxR * 0.34f, cy - maxR * 0.42f, maxR * 0.19f, fillPaint)
      canvas.drawCircle(cx + maxR * 0.48f, cy - maxR * 0.28f, maxR * 0.15f, fillPaint)
      if (precip >= 55) {
        fillPaint.color = Color.argb(200, 250, 204, 21)
        canvas.drawCircle(cx + maxR * 0.38f, cy - maxR * 0.38f, maxR * 0.09f, fillPaint)
      }
      if (precip >= 80) {
        fillPaint.color = Color.argb(220, 239, 68, 68)
        canvas.drawCircle(cx + maxR * 0.39f, cy - maxR * 0.36f, maxR * 0.045f, fillPaint)
      }
    }

    // Animated Radar Sweep Line
    val sweepPhase = ((timeMillis % 3600L) / 3600f)
    val sweepAngleDeg = -55f + sweepPhase * 110f
    val sRad = Math.toRadians((sweepAngleDeg - 90f).toDouble())
    strokePaint.color = Color.argb(120, 34, 229, 90)
    strokePaint.strokeWidth = 2f
    canvas.drawLine(cx, cy, cx + cos(sRad).toFloat() * maxR, cy + sin(sRad).toFloat() * maxR, strokePaint)

    // Dashed range rings
    strokePaint.color = Color.argb(165, 220, 232, 245)
    strokePaint.strokeWidth = 1.5f
    for (frac in listOf(0.35f, 0.65f, 0.95f)) {
      arcRect.set(cx - maxR * frac, cy - maxR * frac, cx + maxR * frac, cy + maxR * frac)
      canvas.drawArc(arcRect, 205f, 130f, false, strokePaint)
    }

    // Magenta flight track line
    strokePaint.color = efisMagenta
    strokePaint.strokeWidth = 2.5f
    canvas.drawLine(cx, cy, cx, cy - maxR * 0.95f, strokePaint)

    // Wind arrow on ND
    val wRad = Math.toRadians((wDir - hdgVal - 90f).toDouble())
    fillPaint.color = efisAmber
    canvas.drawCircle(cx + cos(wRad).toFloat() * maxR * 0.85f, cy + sin(wRad).toFloat() * maxR * 0.85f, w * 0.025f, fillPaint)

    // Aircraft triangle at bottom
    path.reset()
    path.moveTo(cx, cy - h * 0.055f)
    path.lineTo(cx + w * 0.032f, cy + h * 0.025f)
    path.lineTo(cx, cy + h * 0.010f)
    path.lineTo(cx - w * 0.032f, cy + h * 0.025f)
    path.close()
    strokePaint.color = efisAmber
    strokePaint.strokeWidth = 2f
    canvas.drawPath(path, strokePaint)

    monoPaint.textAlign = Paint.Align.CENTER
    monoPaint.color = Color.WHITE
    monoPaint.textSize = h * 0.062f
    canvas.drawText("40", cx - maxR * 0.50f, cy - maxR * 0.16f, monoPaint)
    canvas.drawText("80", cx - maxR * 0.28f, cy - maxR * 0.06f, monoPaint)

    canvas.restore()
  }

  // 3. Upper ECAM -> Battery, Temps, Humidity, UV
  fun drawEcamEngScreen(
    canvas: Canvas,
    rect: RectF,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    settings: CockpitSettings,
  ) {
    fillPaint.shader = null
    fillPaint.color = oledBg
    canvas.drawRoundRect(rect, rect.width() * 0.03f, rect.width() * 0.03f, fillPaint)

    val w = rect.width()
    val h = rect.height()
    val r = w * 0.135f

    // Row 1: BAT % and CHG/PWR
    val batt = telemetry.batteryPercent
    drawEcamArcGauge(canvas, rect.left + w * 0.23f, rect.top + h * 0.22f, r, batt / 100f, "$batt%", if (batt <= 20) efisRed else efisGreen)
    drawEcamArcGauge(
      canvas,
      rect.left + w * 0.77f,
      rect.top + h * 0.22f,
      r,
      if (telemetry.isCharging) 0.92f else 0.45f,
      if (telemetry.isCharging) "CHG" else "BAT",
      if (telemetry.isCharging) efisGreen else efisAmber,
    )
    monoPaint.color = efisCyan
    monoPaint.textSize = h * 0.085f
    monoPaint.textAlign = Paint.Align.CENTER
    canvas.drawText("BAT", rect.centerX(), rect.top + h * 0.23f, monoPaint)

    // Row 2: TEMP & FEELS LIKE
    val tempC = weather?.temperatureC ?: 24.0
    val feelsC = weather?.apparentTempC ?: 24.0
    drawEcamArcGauge(
      canvas,
      rect.left + w * 0.23f,
      rect.top + h * 0.50f,
      r,
      ((tempC.toFloat() + 10f) / 60f).coerceIn(0f, 1f),
      WeatherCodeMapper.formatTemp(tempC, settings.tempUnit),
      efisAmber,
    )
    drawEcamArcGauge(
      canvas,
      rect.left + w * 0.77f,
      rect.top + h * 0.50f,
      r,
      ((feelsC.toFloat() + 10f) / 60f).coerceIn(0f, 1f),
      WeatherCodeMapper.formatTemp(feelsC, settings.tempUnit),
      efisCyan,
    )
    monoPaint.color = efisCyan
    canvas.drawText("TEMP", rect.centerX(), rect.top + h * 0.51f, monoPaint)

    // Row 3: HUMIDITY & UV
    val hum = weather?.humidityPercent ?: 40
    val uv = weather?.uvIndex ?: 3.0
    monoPaint.color = Color.WHITE
    monoPaint.textSize = h * 0.085f
    canvas.drawText("$hum%", rect.left + w * 0.23f, rect.top + h * 0.75f, monoPaint)
    monoPaint.color = efisCyan
    canvas.drawText("RH/UV", rect.centerX(), rect.top + h * 0.75f, monoPaint)
    monoPaint.color = efisAmber
    canvas.drawText(String.format(Locale.US, "%.1f", uv), rect.left + w * 0.77f, rect.top + h * 0.75f, monoPaint)

    // Bottom green summary line
    val precip = weather?.precipProbPercent ?: 0
    monoPaint.color = efisGreen
    monoPaint.textSize = h * 0.09f
    canvas.drawText("FOB: $batt%  RAIN: $precip%", rect.centerX(), rect.bottom - h * 0.06f, monoPaint)
  }

  private fun drawEcamArcGauge(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    r: Float,
    frac: Float,
    valueText: String,
    valColor: Int,
  ) {
    arcRect.set(cx - r, cy - r, cx + r, cy + r)
    strokePaint.strokeWidth = r * 0.22f
    strokePaint.color = efisGreen
    canvas.drawArc(arcRect, 155f, 185f, false, strokePaint)
    strokePaint.color = efisRed
    canvas.drawArc(arcRect, 340f, 45f, false, strokePaint)

    val angleDeg = 155f + frac.coerceIn(0f, 1f) * 230f
    val rad = Math.toRadians(angleDeg.toDouble())
    strokePaint.color = Color.WHITE
    strokePaint.strokeWidth = r * 0.14f
    canvas.drawLine(cx, cy, cx + cos(rad).toFloat() * r * 0.9f, cy + sin(rad).toFloat() * r * 0.9f, strokePaint)

    monoPaint.color = valColor
    monoPaint.textSize = r * 0.62f
    monoPaint.textAlign = Paint.Align.CENTER
    canvas.drawText(valueText, cx, cy + r * 0.95f, monoPaint)
  }

  // 4. Lower ECAM -> Aircraft Schematic + Cabin Pressure / Sensors
  fun drawEcamSysScreen(
    canvas: Canvas,
    rect: RectF,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    settings: CockpitSettings,
  ) {
    fillPaint.shader = null
    fillPaint.color = oledBg
    canvas.drawRoundRect(rect, rect.width() * 0.03f, rect.width() * 0.03f, fillPaint)

    val w = rect.width()
    val h = rect.height()

    // Left: Crisp white Airbus aircraft schematic
    val ax = rect.left + w * 0.28f
    val ay = rect.centerY()
    strokePaint.color = Color.WHITE
    strokePaint.strokeWidth = 2f
    path.reset()
    path.moveTo(ax, ay - h * 0.36f)
    path.lineTo(ax + w * 0.04f, ay - h * 0.16f)
    path.lineTo(ax + w * 0.22f, ay + h * 0.04f)
    path.lineTo(ax + w * 0.22f, ay + h * 0.12f)
    path.lineTo(ax + w * 0.04f, ay + h * 0.05f)
    path.lineTo(ax + w * 0.04f, ay + h * 0.24f)
    path.lineTo(ax + w * 0.12f, ay + h * 0.33f)
    path.lineTo(ax - w * 0.12f, ay + h * 0.33f)
    path.lineTo(ax - w * 0.04f, ay + h * 0.24f)
    path.lineTo(ax - w * 0.04f, ay + h * 0.05f)
    path.lineTo(ax - w * 0.22f, ay + h * 0.12f)
    path.lineTo(ax - w * 0.22f, ay + h * 0.04f)
    path.lineTo(ax - w * 0.04f, ay - h * 0.16f)
    path.close()
    canvas.drawPath(path, strokePaint)

    // System status markers on wings & gear
    fillPaint.color = if (telemetry.isOnline) efisGreen else efisRed
    canvas.drawRect(ax - w * 0.15f, ay + h * 0.02f, ax - w * 0.10f, ay + h * 0.07f, fillPaint)
    fillPaint.color = if (settings.enableMotionSensors) efisGreen else efisAmber
    canvas.drawRect(ax + w * 0.10f, ay + h * 0.02f, ax + w * 0.15f, ay + h * 0.07f, fillPaint)

    // Right Top: Pressure & Dew Point
    monoPaint.textAlign = Paint.Align.LEFT
    monoPaint.textSize = h * 0.075f
    monoPaint.color = Color.WHITE
    canvas.drawText("ATMOS", rect.left + w * 0.56f, rect.top + h * 0.14f, monoPaint)

    val hpa = (weather?.surfacePressureHpa ?: 1013.2).toInt()
    monoPaint.color = efisCyan
    canvas.drawText("QNH $hpa", rect.left + w * 0.56f, rect.top + h * 0.26f, monoPaint)
    monoPaint.color = efisGreen
    canvas.drawText("CLD ${weather?.cloudCoverPercent ?: 15}%", rect.left + w * 0.56f, rect.top + h * 0.38f, monoPaint)

    // Right Bottom: Systems checklist
    monoPaint.color = Color.WHITE
    canvas.drawText("SYSTEMS", rect.left + w * 0.56f, rect.top + h * 0.57f, monoPaint)
    monoPaint.color = if (settings.enableMotionSensors) efisGreen else efisAmber
    canvas.drawText("GYRO: ${if (settings.enableMotionSensors) "ON" else "OFF"}", rect.left + w * 0.56f, rect.top + h * 0.69f, monoPaint)
    monoPaint.color = if (telemetry.isOnline) efisGreen else efisRed
    canvas.drawText("LINK: ${if (telemetry.isOnline) "OK" else "ERR"}", rect.left + w * 0.56f, rect.top + h * 0.81f, monoPaint)
    monoPaint.textAlign = Paint.Align.CENTER
  }

  // 5. WEATHER Screen
  fun drawWeatherScreen(
    canvas: Canvas,
    rect: RectF,
    weather: WeatherData?,
    settings: CockpitSettings,
    timeMillis: Long,
  ) {
    fillPaint.shader = null
    fillPaint.color = oledBg
    canvas.drawRoundRect(rect, rect.width() * 0.03f, rect.width() * 0.03f, fillPaint)

    val w = rect.width()
    val h = rect.height()

    monoPaint.textAlign = Paint.Align.LEFT
    monoPaint.color = efisGreen
    monoPaint.isFakeBoldText = true
    monoPaint.textSize = h * 0.135f
    canvas.drawText("WEATHER", rect.left + w * 0.05f, rect.top + h * 0.16f, monoPaint)

    monoPaint.textAlign = Paint.Align.RIGHT
    monoPaint.color = efisCyan
    monoPaint.textSize = h * 0.115f
    canvas.drawText((weather?.cityName ?: settings.cityName).uppercase().take(10), rect.right - w * 0.05f, rect.top + h * 0.16f, monoPaint)

    // Left: Weather Icon
    drawWeatherGlyph(
      canvas = canvas,
      cx = rect.left + w * 0.25f,
      cy = rect.top + h * 0.45f,
      r = h * 0.20f,
      weatherCode = weather?.weatherCode ?: 0,
      isDay = weather?.isDay ?: true,
      timeMillis = timeMillis,
    )

    // Right: Temp, Humidity, QNH
    val tempStr = weather?.let { WeatherCodeMapper.formatTemp(it.temperatureC, settings.tempUnit) } ?: "--°"
    val humStr = weather?.let { "${it.humidityPercent}%" } ?: "--%"
    val qnhStr = weather?.let { "${it.surfacePressureHpa.toInt()} hPa" } ?: "1013 hPa"

    monoPaint.textAlign = Paint.Align.LEFT
    monoPaint.color = Color.WHITE
    monoPaint.textSize = h * 0.13f
    canvas.drawText("T°   $tempStr", rect.left + w * 0.48f, rect.top + h * 0.36f, monoPaint)
    canvas.drawText("HUM  $humStr", rect.left + w * 0.48f, rect.top + h * 0.51f, monoPaint)
    canvas.drawText("QNH  $qnhStr", rect.left + w * 0.48f, rect.top + h * 0.66f, monoPaint)

    // Bottom METAR & TAF soft keys
    val btnTop = rect.top + h * 0.75f
    val btnBot = rect.bottom - h * 0.06f
    val btn1 = RectF(rect.left + w * 0.05f, btnTop, rect.left + w * 0.47f, btnBot)
    val btn2 = RectF(rect.left + w * 0.53f, btnTop, rect.right - w * 0.05f, btnBot)
    strokePaint.color = Color.rgb(75, 115, 165)
    strokePaint.strokeWidth = 1.5f
    canvas.drawRoundRect(btn1, 6f, 6f, strokePaint)
    canvas.drawRoundRect(btn2, 6f, 6f, strokePaint)
    monoPaint.textAlign = Paint.Align.CENTER
    monoPaint.color = Color.WHITE
    monoPaint.textSize = h * 0.115f
    canvas.drawText("METAR", btn1.centerX(), btn1.centerY() + monoPaint.textSize * 0.35f, monoPaint)
    canvas.drawText("TAF", btn2.centerX(), btn2.centerY() + monoPaint.textSize * 0.35f, monoPaint)
  }

  // 6. POSITION & LIVE DIGITAL CLOCK Screen
  fun drawPositionClockScreen(
    canvas: Canvas,
    rect: RectF,
    calendar: Calendar,
    weather: WeatherData?,
    settings: CockpitSettings,
  ) {
    fillPaint.shader = null
    fillPaint.color = oledBg
    canvas.drawRoundRect(rect, rect.width() * 0.03f, rect.width() * 0.03f, fillPaint)

    val w = rect.width()
    val h = rect.height()

    monoPaint.textAlign = Paint.Align.LEFT
    monoPaint.color = efisGreen
    monoPaint.isFakeBoldText = true
    monoPaint.textSize = h * 0.135f
    canvas.drawText("POSITION", rect.left + w * 0.05f, rect.top + h * 0.16f, monoPaint)

    val lat = weather?.latitude ?: settings.latitude
    val lon = weather?.longitude ?: settings.longitude
    monoPaint.color = Color.WHITE
    monoPaint.textSize = h * 0.125f
    canvas.drawText(formatCoord(lat, "N", "S"), rect.left + w * 0.05f, rect.top + h * 0.36f, monoPaint)
    canvas.drawText(formatCoord(lon, "E", "W"), rect.left + w * 0.05f, rect.top + h * 0.51f, monoPaint)

    val timeStr =
      if (settings.showStopwatchOnChrono) {
        "FLT  ${WeatherCodeMapper.formatElapsedHms(settings.currentStopwatchMs(calendar.timeInMillis))}"
      } else {
        val pat = if (settings.use24HourClock) "HH:mm:ss" else "hh:mm:ss"
        val t = SimpleDateFormat(pat, Locale.US).format(calendar.time)
        "LOC  $t"
      }
    monoPaint.color = efisCyan
    monoPaint.textSize = h * 0.135f
    canvas.drawText(timeStr, rect.left + w * 0.05f, rect.top + h * 0.72f, monoPaint)

    val dayStr = SimpleDateFormat("EEE", Locale.US).format(calendar.time).uppercase()
    val dateStr = SimpleDateFormat("dd MMM", Locale.US).format(calendar.time).uppercase()
    monoPaint.color = efisGreen
    monoPaint.textSize = h * 0.13f
    canvas.drawText("$dayStr  $dateStr", rect.left + w * 0.05f, rect.top + h * 0.90f, monoPaint)

    // Small green GPS satellite glyph at bottom-right
    val sx = rect.right - w * 0.16f
    val sy = rect.top + h * 0.84f
    strokePaint.color = efisGreen
    strokePaint.strokeWidth = 2f
    canvas.drawCircle(sx, sy, h * 0.055f, strokePaint)
    fillPaint.color = efisGreen
    canvas.drawCircle(sx, sy, h * 0.025f, fillPaint)
    monoPaint.textAlign = Paint.Align.CENTER
  }

  // 7. F-PLN Flight Briefing Screen
  fun drawFplnScreen(
    canvas: Canvas,
    rect: RectF,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    settings: CockpitSettings,
  ) {
    fillPaint.shader = null
    fillPaint.color = oledBg
    canvas.drawRoundRect(rect, rect.width() * 0.03f, rect.width() * 0.03f, fillPaint)

    val w = rect.width()
    val h = rect.height()

    monoPaint.textAlign = Paint.Align.LEFT
    monoPaint.color = Color.WHITE
    monoPaint.isFakeBoldText = true
    monoPaint.textSize = h * 0.11f
    canvas.drawText("F-PLN", rect.left + w * 0.06f, rect.top + h * 0.13f, monoPaint)

    val cityCode = (weather?.cityName ?: settings.cityName).uppercase().take(4)
    monoPaint.color = efisGreen
    monoPaint.textSize = h * 0.115f
    canvas.drawText("${settings.tailSign.take(6)} -> $cityCode", rect.left + w * 0.06f, rect.top + h * 0.28f, monoPaint)

    val sr = weather?.sunriseIso?.substringAfter('T')?.take(5) ?: "06:15"
    val ss = weather?.sunsetIso?.substringAfter('T')?.take(5) ?: "17:45"
    monoPaint.color = Color.WHITE
    monoPaint.textSize = h * 0.105f
    canvas.drawText("SR    $sr", rect.left + w * 0.06f, rect.top + h * 0.43f, monoPaint)
    canvas.drawText("SS    $ss", rect.left + w * 0.06f, rect.top + h * 0.56f, monoPaint)
    canvas.drawText("BAT   ${telemetry.batteryPercent}%", rect.left + w * 0.06f, rect.top + h * 0.69f, monoPaint)

    // Bottom INIT | PERF line
    strokePaint.color = Color.argb(120, 140, 175, 210)
    strokePaint.strokeWidth = 1f
    canvas.drawLine(rect.left + w * 0.05f, rect.top + h * 0.78f, rect.right - w * 0.05f, rect.top + h * 0.78f, strokePaint)
    monoPaint.color = efisGreen
    monoPaint.textSize = h * 0.11f
    canvas.drawText("INIT", rect.left + w * 0.12f, rect.top + h * 0.92f, monoPaint)
    monoPaint.color = efisAmber
    canvas.drawText("PERF", rect.left + w * 0.62f, rect.top + h * 0.92f, monoPaint)
    monoPaint.textAlign = Paint.Align.CENTER
  }

  private fun drawWeatherGlyph(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    r: Float,
    weatherCode: Int,
    isDay: Boolean,
    timeMillis: Long,
  ) {
    val cond = WeatherCodeMapper.classify(weatherCode)
    when (cond) {
      WeatherConditionKind.CLEAR -> {
        if (isDay) {
          fillPaint.color = Color.rgb(255, 210, 64)
          canvas.drawCircle(cx, cy, r * 0.56f, fillPaint)
          strokePaint.color = Color.rgb(255, 224, 110)
          strokePaint.strokeWidth = (r * 0.12f).coerceAtLeast(1.5f)
          for (i in 0 until 8) {
            val a = Math.toRadians((i * 45.0) + ((timeMillis / 80L) % 45L))
            canvas.drawLine(
              cx + cos(a).toFloat() * r * 0.70f,
              cy + sin(a).toFloat() * r * 0.70f,
              cx + cos(a).toFloat() * r * 0.96f,
              cy + sin(a).toFloat() * r * 0.96f,
              strokePaint,
            )
          }
        } else {
          fillPaint.color = Color.rgb(228, 236, 248)
          canvas.drawCircle(cx, cy, r * 0.62f, fillPaint)
          fillPaint.color = oledBg
          canvas.drawCircle(cx + r * 0.28f, cy - r * 0.16f, r * 0.52f, fillPaint)
        }
      }
      WeatherConditionKind.PARTLY_CLOUDY -> {
        fillPaint.color = if (isDay) Color.rgb(255, 210, 64) else Color.rgb(200, 220, 248)
        canvas.drawCircle(cx - r * 0.24f, cy - r * 0.24f, r * 0.40f, fillPaint)
        fillPaint.color = Color.rgb(86, 152, 245)
        canvas.drawCircle(cx + r * 0.05f, cy + r * 0.05f, r * 0.42f, fillPaint)
        canvas.drawCircle(cx - r * 0.28f, cy + r * 0.14f, r * 0.32f, fillPaint)
        canvas.drawCircle(cx + r * 0.34f, cy + r * 0.14f, r * 0.30f, fillPaint)
      }
      WeatherConditionKind.CLOUDY, WeatherConditionKind.FOG -> {
        fillPaint.color = Color.rgb(110, 168, 238)
        canvas.drawCircle(cx, cy - r * 0.06f, r * 0.46f, fillPaint)
        canvas.drawCircle(cx - r * 0.36f, cy + r * 0.12f, r * 0.34f, fillPaint)
        canvas.drawCircle(cx + r * 0.36f, cy + r * 0.12f, r * 0.32f, fillPaint)
      }
      WeatherConditionKind.RAIN, WeatherConditionKind.THUNDERSTORM -> {
        fillPaint.color = Color.rgb(58, 132, 235)
        canvas.drawCircle(cx, cy - r * 0.18f, r * 0.44f, fillPaint)
        canvas.drawCircle(cx - r * 0.34f, cy - r * 0.02f, r * 0.32f, fillPaint)
        canvas.drawCircle(cx + r * 0.34f, cy - r * 0.02f, r * 0.30f, fillPaint)
        strokePaint.color =
          if (cond == WeatherConditionKind.THUNDERSTORM) efisAmber else Color.rgb(86, 198, 255)
        strokePaint.strokeWidth = (r * 0.13f).coerceAtLeast(1.5f)
        canvas.drawLine(cx - r * 0.24f, cy + r * 0.32f, cx - r * 0.36f, cy + r * 0.70f, strokePaint)
        canvas.drawLine(cx + r * 0.04f, cy + r * 0.32f, cx - r * 0.08f, cy + r * 0.70f, strokePaint)
        canvas.drawLine(cx + r * 0.30f, cy + r * 0.32f, cx + r * 0.18f, cy + r * 0.70f, strokePaint)
      }
      WeatherConditionKind.SNOW -> {
        fillPaint.color = Color.rgb(150, 205, 255)
        canvas.drawCircle(cx, cy - r * 0.15f, r * 0.40f, fillPaint)
        fillPaint.color = Color.WHITE
        canvas.drawCircle(cx - r * 0.26f, cy + r * 0.48f, r * 0.13f, fillPaint)
        canvas.drawCircle(cx + r * 0.22f, cy + r * 0.54f, r * 0.13f, fillPaint)
      }
    }
  }

  private fun formatCoord(value: Double, posChar: String, negChar: String): String {
    val hemi = if (value >= 0) posChar else negChar
    val absV = abs(value)
    val deg = absV.toInt()
    val min = (absV - deg) * 60.0
    return String.format(Locale.US, "%s  %02d°%04.1f'", hemi, deg, min)
  }
}
