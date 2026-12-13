package com.example.cockpit

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import com.example.model.AvionicsAccent
import com.example.model.CockpitSettings
import com.example.model.CoordFormat
import com.example.model.DeviceTelemetry
import com.example.model.FplnBottomMode
import com.example.model.RadarSweepSpeed
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherConditionKind
import com.example.model.WeatherData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private data class AvionicsThemeColors(
  val primary: Int,
  val secondary: Int,
  val accent: Int,
  val alert: Int,
  val magenta: Int,
  val fcuDigit: Int,
)

class CockpitDialDrawers(
  monoTypeface: Typeface,
  displayTypeface: Typeface,
) {
  private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
  private val dashedPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
    }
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
  private val tempRect = RectF()

  private val oledBg = Color.rgb(3, 6, 10)
  private val oledVignetteEdge = Color.rgb(1, 3, 6)
  private val oledCenterGlow = Color.rgb(9, 16, 26)

  private fun resolveColors(settings: CockpitSettings): AvionicsThemeColors {
    val base =
      when (settings.avionicsAccent) {
        AvionicsAccent.AIRBUS_CLASSIC ->
          AvionicsThemeColors(
            primary = Color.rgb(34, 229, 98),
            secondary = Color.rgb(46, 210, 255),
            accent = Color.rgb(255, 204, 24),
            alert = Color.rgb(244, 67, 54),
            magenta = Color.rgb(232, 82, 236),
            fcuDigit = Color.rgb(255, 184, 18),
          )
        AvionicsAccent.EMERALD_HUD ->
          AvionicsThemeColors(
            primary = Color.rgb(52, 248, 132),
            secondary = Color.rgb(138, 255, 198),
            accent = Color.rgb(245, 224, 66),
            alert = Color.rgb(255, 84, 84),
            magenta = Color.rgb(110, 245, 210),
            fcuDigit = Color.rgb(74, 248, 140),
          )
        AvionicsAccent.SOLAR_AMBER ->
          AvionicsThemeColors(
            primary = Color.rgb(255, 186, 48),
            secondary = Color.rgb(255, 224, 130),
            accent = Color.rgb(66, 212, 255),
            alert = Color.rgb(255, 78, 60),
            magenta = Color.rgb(255, 130, 68),
            fcuDigit = Color.rgb(255, 174, 10),
          )
        AvionicsAccent.CYBER_CYAN ->
          AvionicsThemeColors(
            primary = Color.rgb(48, 224, 255),
            secondary = Color.rgb(160, 190, 255),
            accent = Color.rgb(72, 248, 170),
            alert = Color.rgb(255, 86, 118),
            magenta = Color.rgb(212, 112, 255),
            fcuDigit = Color.rgb(56, 224, 255),
          )
        AvionicsAccent.CRIMSON_TAC ->
          AvionicsThemeColors(
            primary = Color.rgb(255, 92, 92),
            secondary = Color.rgb(255, 184, 96),
            accent = Color.rgb(72, 220, 255),
            alert = Color.rgb(255, 48, 48),
            magenta = Color.rgb(255, 110, 180),
            fcuDigit = Color.rgb(255, 88, 72),
          )
      }
    val b = settings.displayBrightness.coerceIn(0.6f, 1.3f)
    if (abs(b - 1.0f) < 0.02f) return base
    return AvionicsThemeColors(
      primary = scaleBrightness(base.primary, b),
      secondary = scaleBrightness(base.secondary, b),
      accent = scaleBrightness(base.accent, b),
      alert = scaleBrightness(base.alert, b),
      magenta = scaleBrightness(base.magenta, b),
      fcuDigit = scaleBrightness(base.fcuDigit, b),
    )
  }

  private fun scaleBrightness(color: Int, factor: Float): Int {
    val r = (Color.red(color) * factor).roundToInt().coerceIn(0, 255)
    val g = (Color.green(color) * factor).roundToInt().coerceIn(0, 255)
    val b = (Color.blue(color) * factor).roundToInt().coerceIn(0, 255)
    return Color.argb(Color.alpha(color), r, g, b)
  }

  private fun drawOledBackdrop(canvas: Canvas, rect: RectF, c: AvionicsThemeColors) {
    val corner = rect.width() * 0.032f
    fillPaint.shader =
      RadialGradient(
        rect.centerX(),
        rect.centerY(),
        maxOf(rect.width(), rect.height()) * 0.72f,
        oledCenterGlow,
        oledVignetteEdge,
        Shader.TileMode.CLAMP,
      )
    canvas.drawRoundRect(rect, corner, corner, fillPaint)
    fillPaint.shader = null

    // Inner recessed bezel frame
    strokePaint.shader = null
    strokePaint.color = Color.argb(140, 42, 64, 92)
    strokePaint.strokeWidth = 1.6f
    canvas.drawRoundRect(rect, corner, corner, strokePaint)

    tempRect.set(rect.left + 2f, rect.top + 2f, rect.right - 2f, rect.bottom - 2f)
    strokePaint.color = Color.argb(45, Color.red(c.secondary), Color.green(c.secondary), Color.blue(c.secondary))
    strokePaint.strokeWidth = 1f
    canvas.drawRoundRect(tempRect, corner, corner, strokePaint)
  }

  private fun drawOledGlassOverlay(canvas: Canvas, rect: RectF, settings: CockpitSettings) {
    val corner = rect.width() * 0.032f
    canvas.save()
    path.reset()
    path.addRoundRect(rect, corner, corner, Path.Direction.CW)
    canvas.clipPath(path)

    if (settings.enableScanlines) {
      strokePaint.shader = null
      strokePaint.color = Color.argb(20, 0, 0, 0)
      strokePaint.strokeWidth = 1.4f
      var y = rect.top + 3f
      while (y < rect.bottom) {
        canvas.drawLine(rect.left, y, rect.right, y, strokePaint)
        y += 4.5f
      }
    }

    if (settings.enableGlassGlare) {
      fillPaint.shader =
        LinearGradient(
          rect.left,
          rect.top,
          rect.left + rect.width() * 0.65f,
          rect.top + rect.height() * 0.65f,
          intArrayOf(
            Color.argb(24, 210, 235, 255),
            Color.argb(8, 180, 220, 255),
            Color.TRANSPARENT,
          ),
          floatArrayOf(0f, 0.35f, 1f),
          Shader.TileMode.CLAMP,
        )
      canvas.drawRect(rect, fillPaint)
      fillPaint.shader = null
    }

    canvas.restore()
  }

  fun drawFcuDigitWindow(
    canvas: Canvas,
    rect: RectF,
    value: String,
    ghostMask: String,
    settings: CockpitSettings,
    showManagedDot: Boolean = false,
  ) {
    val c = resolveColors(settings)
    fillPaint.shader = null
    fillPaint.color = Color.rgb(6, 9, 13)
    val radius = rect.height() * 0.16f
    canvas.drawRoundRect(rect, radius, radius, fillPaint)

    strokePaint.color = Color.argb(120, 48, 64, 84)
    strokePaint.strokeWidth = 1.2f
    canvas.drawRoundRect(rect, radius, radius, strokePaint)

    monoPaint.isFakeBoldText = true
    monoPaint.textAlign = Paint.Align.CENTER
    monoPaint.textSize = rect.height() * 0.68f
    val baseline = rect.centerY() + monoPaint.textSize * 0.35f
    val textX = if (showManagedDot) rect.centerX() - rect.width() * 0.07f else rect.centerX()

    // Unlit ghost LED segments for authentic hardware depth
    monoPaint.clearShadowLayer()
    monoPaint.color = Color.argb(28, Color.red(c.fcuDigit), Color.green(c.fcuDigit), Color.blue(c.fcuDigit))
    canvas.drawText(ghostMask, textX, baseline, monoPaint)

    // Illuminated LED digits
    monoPaint.color = c.fcuDigit
    monoPaint.setShadowLayer(
      rect.height() * 0.24f,
      0f,
      0f,
      Color.argb(150, Color.red(c.fcuDigit), Color.green(c.fcuDigit), Color.blue(c.fcuDigit)),
    )
    canvas.drawText(value, textX, baseline, monoPaint)
    monoPaint.clearShadowLayer()

    if (showManagedDot) {
      fillPaint.color = c.fcuDigit
      canvas.drawCircle(
        rect.right - rect.width() * 0.12f,
        rect.centerY(),
        rect.height() * 0.12f,
        fillPaint,
      )
    }
  }

  // 1. Primary Flight Display (PFD) -> Attitude + Weather Sky + Wind/Temp Tapes + Bottom Compass Tape
  fun drawPfdScreen(
    canvas: Canvas,
    rect: RectF,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    settings: CockpitSettings,
    timeMillis: Long,
  ) {
    val c = resolveColors(settings)
    drawOledBackdrop(canvas, rect, c)

    val w = rect.width()
    val h = rect.height()

    // Top FMA strip
    val fmaY = rect.top + h * 0.088f
    monoPaint.textAlign = Paint.Align.CENTER
    monoPaint.isFakeBoldText = true
    monoPaint.textSize = h * 0.062f
    monoPaint.color = c.primary
    canvas.drawText("WIND", rect.left + w * 0.17f, fmaY, monoPaint)
    monoPaint.color = c.secondary
    canvas.drawText("ATT", rect.centerX(), fmaY, monoPaint)
    monoPaint.color = c.primary
    canvas.drawText("TEMP", rect.left + w * 0.83f, fmaY, monoPaint)

    strokePaint.color = Color.argb(135, 140, 180, 220)
    strokePaint.strokeWidth = 1.4f
    canvas.drawLine(rect.left + w * 0.30f, rect.top + h * 0.025f, rect.left + w * 0.30f, rect.top + h * 0.115f, strokePaint)
    canvas.drawLine(rect.left + w * 0.70f, rect.top + h * 0.025f, rect.left + w * 0.70f, rect.top + h * 0.115f, strokePaint)
    canvas.drawLine(rect.left + w * 0.03f, rect.top + h * 0.115f, rect.right - w * 0.03f, rect.top + h * 0.115f, strokePaint)

    // Left Tape: Wind Speed
    val leftTape = RectF(rect.left + w * 0.04f, rect.top + h * 0.15f, rect.left + w * 0.21f, rect.top + h * 0.73f)
    val windVal = WeatherCodeMapper.convertWindValue(weather?.windSpeedKmh ?: 14.0, settings.windUnit).toFloat()
    drawVerticalTape(
      canvas = canvas,
      tapeRect = leftTape,
      currentValue = windVal,
      stepValue = 10f,
      pixelsPerUnit = leftTape.height() / 45f,
      isLeftTape = true,
      highlightColor = c.primary,
    )

    // Right Tape: Temperature
    val rightTape = RectF(rect.left + w * 0.79f, rect.top + h * 0.15f, rect.left + w * 0.96f, rect.top + h * 0.73f)
    val tempVal = WeatherCodeMapper.convertTempValue(weather?.temperatureC ?: 24.0, settings.tempUnit).toFloat()
    drawVerticalTape(
      canvas = canvas,
      tapeRect = rightTape,
      currentValue = tempVal,
      stepValue = 5f,
      pixelsPerUnit = rightTape.height() / 22f,
      isLeftTape = false,
      highlightColor = c.secondary,
    )

    // Center Spherical Artificial Horizon
    val cx = rect.centerX()
    val cy = rect.top + h * 0.44f
    val r = w * 0.242f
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

    // Dynamic Sky Gradient
    val skyTop =
      when {
        cond == WeatherConditionKind.THUNDERSTORM -> Color.rgb(18, 32, 66)
        !isDay -> Color.rgb(8, 22, 58)
        else -> Color.rgb(14, 98, 218)
      }
    val skyHorizon =
      when {
        cond == WeatherConditionKind.THUNDERSTORM -> Color.rgb(46, 68, 108)
        !isDay -> Color.rgb(26, 68, 146)
        else -> Color.rgb(72, 174, 255)
      }
    fillPaint.shader = LinearGradient(0f, -r * 1.4f, 0f, 0f, skyTop, skyHorizon, Shader.TileMode.CLAMP)
    canvas.drawRect(-r * 1.6f, -r * 1.6f, r * 1.6f, 0f, fillPaint)

    // Dynamic Earth Gradient
    fillPaint.shader =
      LinearGradient(
        0f,
        0f,
        0f,
        r * 1.4f,
        Color.rgb(174, 104, 34),
        Color.rgb(92, 48, 14),
        Shader.TileMode.CLAMP,
      )
    canvas.drawRect(-r * 1.6f, 0f, r * 1.6f, r * 1.6f, fillPaint)
    fillPaint.shader = null

    // Night stars inside PFD sky
    if (!isDay && cond == WeatherConditionKind.CLEAR) {
      fillPaint.color = Color.argb(200, 235, 245, 255)
      for (i in 0 until 7) {
        val sx = -r * 0.72f + i * r * 0.24f
        val sy = -r * (0.28f + ((i * 19) % 5) * 0.12f)
        canvas.drawCircle(sx, sy, 1.4f, fillPaint)
      }
    }

    // Horizon line & Pitch Ladder
    strokePaint.color = Color.WHITE
    strokePaint.strokeWidth = 2.2f
    canvas.drawLine(-r * 1.5f, 0f, r * 1.5f, 0f, strokePaint)
    strokePaint.strokeWidth = 1.6f
    for (p in listOf(-2, -1, 1, 2)) {
      val py = p * r * 0.22f
      val hw = if (p % 2 == 0) r * 0.30f else r * 0.14f
      canvas.drawLine(-hw, py, hw, py, strokePaint)
    }

    // Weather particles inside horizon
    if (settings.enableWeatherEffects) {
      val phase = (timeMillis % 3600L) / 3600f
      if (cond == WeatherConditionKind.RAIN || cond == WeatherConditionKind.THUNDERSTORM) {
        strokePaint.color = Color.argb(190, 180, 232, 255)
        strokePaint.strokeWidth = 1.6f
        for (i in 0 until 8) {
          val rx = -r * 0.65f + i * r * 0.18f
          val ry = (((phase * 2.2f + i * 0.27f) % 1f) - 0.5f) * r * 1.4f
          canvas.drawLine(rx, ry, rx - r * 0.05f, ry + r * 0.15f, strokePaint)
        }
      } else if (cond == WeatherConditionKind.SNOW) {
        fillPaint.color = Color.argb(230, 255, 255, 255)
        for (i in 0 until 10) {
          val sx = -r * 0.65f + i * r * 0.14f
          val sy = (((phase + i * 0.21f) % 1f) - 0.5f) * r * 1.4f
          canvas.drawCircle(sx, sy, r * 0.028f, fillPaint)
        }
      }
    }
    canvas.restore()

    // Bank angle arc & moving roll pointer triangle
    strokePaint.color = Color.argb(200, 225, 238, 252)
    strokePaint.strokeWidth = 1.6f
    canvas.drawCircle(cx, cy, r, strokePaint)
    for (deg in listOf(-45, -30, -20, -10, 10, 20, 30, 45)) {
      val a = Math.toRadians((deg - 90).toDouble())
      val tickLen = if (abs(deg) == 30) r * 0.11f else r * 0.07f
      canvas.drawLine(
        cx + cos(a).toFloat() * r,
        cy + sin(a).toFloat() * r,
        cx + cos(a).toFloat() * (r + tickLen),
        cy + sin(a).toFloat() * (r + tickLen),
        strokePaint,
      )
    }

    // Rotating slip-skid roll triangle
    canvas.save()
    canvas.translate(cx, cy)
    canvas.rotate(-roll)
    path.reset()
    path.moveTo(0f, -r + 2f)
    path.lineTo(-r * 0.08f, -r + r * 0.13f)
    path.lineTo(r * 0.08f, -r + r * 0.13f)
    path.close()
    fillPaint.color = c.accent
    canvas.drawPath(path, fillPaint)
    canvas.restore()

    // Fixed Airbus Flight Director square & wings
    strokePaint.color = c.accent
    strokePaint.strokeWidth = (r * 0.085f).coerceAtLeast(2f)
    canvas.drawLine(cx - r * 0.44f, cy, cx - r * 0.15f, cy, strokePaint)
    canvas.drawLine(cx + r * 0.15f, cy, cx + r * 0.44f, cy, strokePaint)
    fillPaint.color = c.accent
    canvas.drawRect(cx - r * 0.065f, cy - r * 0.065f, cx + r * 0.065f, cy + r * 0.065f, fillPaint)

    // Bottom PFD Sliding Heading Compass Ribbon
    val compassRibbon = RectF(rect.left + w * 0.22f, rect.top + h * 0.745f, rect.left + w * 0.78f, rect.top + h * 0.885f)
    val hdg = if (settings.enableMotionSensors) telemetry.azimuthDeg else 0f
    drawPfdCompassRibbon(canvas, compassRibbon, hdg, c)

    // Bottom QNH readout
    val pressStr = WeatherCodeMapper.formatPressureShort(weather?.surfacePressureHpa ?: 1013.2, settings.pressureUnit)
    monoPaint.color = c.accent
    monoPaint.textSize = h * 0.064f
    monoPaint.textAlign = Paint.Align.CENTER
    canvas.drawText("QNH $pressStr", cx, rect.bottom - h * 0.032f, monoPaint)

    drawOledGlassOverlay(canvas, rect, settings)
  }

  private fun drawPfdCompassRibbon(
    canvas: Canvas,
    ribbon: RectF,
    headingDeg: Float,
    c: AvionicsThemeColors,
  ) {
    fillPaint.color = Color.rgb(20, 29, 44)
    canvas.drawRect(ribbon, fillPaint)
    strokePaint.color = Color.argb(170, 190, 212, 238)
    strokePaint.strokeWidth = 1.4f
    canvas.drawLine(ribbon.left, ribbon.top, ribbon.right, ribbon.top, strokePaint)

    canvas.save()
    canvas.clipRect(ribbon)
    val pxPerDeg = ribbon.width() / 74f
    val centerX = ribbon.centerX()

    val baseFive = ((headingDeg - 45f) / 5f).toInt() * 5
    var d = baseFive
    while (d <= headingDeg + 45f) {
      val x = centerX + (d - headingDeg) * pxPerDeg
      val norm = ((d % 360) + 360) % 360
      val isMajor = norm % 10 == 0
      strokePaint.color = Color.WHITE
      strokePaint.strokeWidth = if (isMajor) 1.6f else 1f
      val tickBottom = if (isMajor) ribbon.top + ribbon.height() * 0.34f else ribbon.top + ribbon.height() * 0.22f
      canvas.drawLine(x, ribbon.top, x, tickBottom, strokePaint)

      if (norm % 30 == 0) {
        val label =
          when (norm) {
            0 -> "N"
            90 -> "E"
            180 -> "S"
            270 -> "W"
            else -> (norm / 10).toString()
          }
        monoPaint.color = if (norm == 0) c.alert else Color.WHITE
        monoPaint.textSize = ribbon.height() * 0.42f
        monoPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(label, x, ribbon.bottom - ribbon.height() * 0.16f, monoPaint)
      }
      d += 5
    }
    canvas.restore()

    // Fixed yellow lubber tick at top center
    strokePaint.color = c.accent
    strokePaint.strokeWidth = 2.4f
    canvas.drawLine(centerX, ribbon.top - 4f, centerX, ribbon.top + ribbon.height() * 0.42f, strokePaint)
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
    fillPaint.color = Color.rgb(28, 39, 60)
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

    val boxH = tapeRect.height() * 0.16f
    val box = RectF(tapeRect.left - 2f, centerY - boxH / 2f, tapeRect.right + 2f, centerY + boxH / 2f)
    fillPaint.color = Color.rgb(4, 8, 14)
    canvas.drawRect(box, fillPaint)
    strokePaint.color = highlightColor
    strokePaint.strokeWidth = 2f
    canvas.drawRect(box, strokePaint)

    monoPaint.color = highlightColor
    monoPaint.textSize = box.height() * 0.64f
    monoPaint.textAlign = Paint.Align.CENTER
    canvas.drawText("${currentValue.roundToInt()}", box.centerX(), box.centerY() + monoPaint.textSize * 0.35f, monoPaint)
  }

  // 2. Navigation Display (ND) -> Full 360° Airbus Rotating Compass Rose + Live Weather Radar
  fun drawNdScreen(
    canvas: Canvas,
    rect: RectF,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    settings: CockpitSettings,
    timeMillis: Long,
  ) {
    val c = resolveColors(settings)
    drawOledBackdrop(canvas, rect, c)

    val w = rect.width()
    val h = rect.height()

    val windVal = WeatherCodeMapper.convertWindValue(weather?.windSpeedKmh ?: 14.0, settings.windUnit).roundToInt()
    val hdgDeg = if (settings.enableMotionSensors) ((telemetry.azimuthDeg % 360f) + 360f) % 360f else 0f
    val hdgInt = hdgDeg.roundToInt() % 360
    val wDir = weather?.windDirectionDeg ?: 315
    val cardinal = WeatherCodeMapper.cardinalDirection(hdgInt)

    // Top 3-column ND header
    monoPaint.textSize = h * 0.062f
    monoPaint.isFakeBoldText = true
    monoPaint.textAlign = Paint.Align.LEFT
    monoPaint.color = Color.WHITE
    canvas.drawText("WND $windVal", rect.left + w * 0.04f, rect.top + h * 0.088f, monoPaint)
    monoPaint.color = c.secondary
    monoPaint.textSize = h * 0.052f
    canvas.drawText("${WeatherCodeMapper.cardinalDirection(wDir)} $wDir°", rect.left + w * 0.04f, rect.top + h * 0.148f, monoPaint)

    // Center digital boxed heading readout
    val hdgBox = RectF(rect.centerX() - w * 0.21f, rect.top + h * 0.025f, rect.centerX() + w * 0.21f, rect.top + h * 0.125f)
    fillPaint.color = Color.rgb(6, 12, 20)
    canvas.drawRoundRect(hdgBox, 4f, 4f, fillPaint)
    strokePaint.color = c.accent
    strokePaint.strokeWidth = 1.6f
    canvas.drawRoundRect(hdgBox, 4f, 4f, strokePaint)
    monoPaint.textAlign = Paint.Align.CENTER
    monoPaint.color = c.primary
    monoPaint.textSize = h * 0.064f
    canvas.drawText("${hdgInt.toString().padStart(3, '0')}° $cardinal", hdgBox.centerX(), hdgBox.centerY() + monoPaint.textSize * 0.35f, monoPaint)

    monoPaint.textAlign = Paint.Align.RIGHT
    monoPaint.color = c.accent
    monoPaint.textSize = h * 0.058f
    canvas.drawText("RNG ${settings.ndRangeMode.outerLabel}", rect.right - w * 0.04f, rect.top + h * 0.088f, monoPaint)
    monoPaint.color = c.secondary
    monoPaint.textSize = h * 0.050f
    canvas.drawText(if (settings.compassHeadingUp) "HDG-UP" else "N-UP", rect.right - w * 0.04f, rect.top + h * 0.148f, monoPaint)

    // Full 360° Compass Rose centered inside ND
    val cx = rect.centerX()
    val cy = rect.top + h * 0.56f
    val roseR = min(w * 0.365f, h * 0.365f)
    val roseRotation = if (settings.compassHeadingUp) -hdgDeg else 0f

    canvas.save()
    canvas.clipRect(rect.left + 2f, rect.top + h * 0.15f, rect.right - 2f, rect.bottom - 2f)

    // Clip radar & inner rings inside compass rose
    canvas.save()
    path.reset()
    path.addCircle(cx, cy, roseR, Path.Direction.CW)
    canvas.clipPath(path)

    // Radar Weather Echoes (anchored to real-world wind direction relative to rose)
    canvas.save()
    canvas.translate(cx, cy)
    canvas.rotate(roseRotation)

    val precip = weather?.precipProbPercent ?: 15
    val clouds = weather?.cloudCoverPercent ?: 20
    if (precip >= 15 || clouds >= 30) {
      val eRad = Math.toRadians((wDir - 90).toDouble())
      val ex = cos(eRad).toFloat() * roseR * 0.50f
      val ey = sin(eRad).toFloat() * roseR * 0.50f
      val alpha = (80 + precip).coerceAtMost(200)
      fillPaint.color = Color.argb(alpha, 24, 210, 74)
      canvas.drawCircle(ex, ey, roseR * 0.28f, fillPaint)
      canvas.drawCircle(ex + roseR * 0.16f, ey - roseR * 0.12f, roseR * 0.19f, fillPaint)
      if (precip >= 50) {
        fillPaint.color = Color.argb(200, 250, 204, 24)
        canvas.drawCircle(ex + roseR * 0.04f, ey - roseR * 0.03f, roseR * 0.13f, fillPaint)
      }
      if (precip >= 78) {
        fillPaint.color = Color.argb(220, 244, 67, 54)
        canvas.drawCircle(ex + roseR * 0.05f, ey - roseR * 0.02f, roseR * 0.06f, fillPaint)
      }
    }
    canvas.restore()

    // Glowing 360° Sweep Radar Phosphor Sector (configurable speed or OFF)
    val cycleMs = settings.radarSweepSpeed.cycleMs
    if (settings.radarSweepSpeed != RadarSweepSpeed.OFF && cycleMs > 0L) {
      val sweepAngle = ((timeMillis % cycleMs) / cycleMs.toFloat()) * 360f
      fillPaint.shader =
        SweepGradient(
          cx,
          cy,
          intArrayOf(
            Color.TRANSPARENT,
            Color.TRANSPARENT,
            Color.argb(18, Color.red(c.primary), Color.green(c.primary), Color.blue(c.primary)),
            Color.argb(95, Color.red(c.primary), Color.green(c.primary), Color.blue(c.primary)),
          ),
          floatArrayOf(0f, 0.80f, 0.94f, 1f),
        )
      canvas.save()
      canvas.rotate(sweepAngle - 90f, cx, cy)
      canvas.drawCircle(cx, cy, roseR, fillPaint)
      fillPaint.shader = null
      strokePaint.color = Color.argb(165, Color.red(c.primary), Color.green(c.primary), Color.blue(c.primary))
      strokePaint.strokeWidth = 2f
      canvas.drawLine(cx, cy, cx + roseR, cy, strokePaint)
      canvas.restore()
    }

    // Inner dashed range rings
    dashedPaint.color = Color.argb(130, 200, 224, 248)
    dashedPaint.strokeWidth = 1.2f
    canvas.drawCircle(cx, cy, roseR * 0.35f, dashedPaint)
    canvas.drawCircle(cx, cy, roseR * 0.68f, dashedPaint)

    // Crosshairs
    strokePaint.color = Color.argb(65, 180, 205, 235)
    strokePaint.strokeWidth = 1f
    canvas.drawLine(cx - roseR, cy, cx + roseR, cy, strokePaint)
    canvas.drawLine(cx, cy - roseR, cx, cy + roseR, strokePaint)

    // Range labels
    monoPaint.color = Color.argb(190, 220, 236, 250)
    monoPaint.textSize = h * 0.048f
    monoPaint.textAlign = Paint.Align.CENTER
    canvas.drawText(settings.ndRangeMode.innerLabel, cx - roseR * 0.32f, cy + roseR * 0.25f, monoPaint)
    canvas.drawText(settings.ndRangeMode.outerLabel, cx - roseR * 0.56f, cy + roseR * 0.48f, monoPaint)

    canvas.restore() // end inner radar clip

    // Compass Outer Ring & Rotating Degree Ticks + Cardinals (N, E, S, W, 3, 6, ...)
    strokePaint.color = Color.argb(190, 210, 230, 250)
    strokePaint.strokeWidth = 1.8f
    canvas.drawCircle(cx, cy, roseR, strokePaint)

    canvas.save()
    canvas.translate(cx, cy)
    canvas.rotate(roseRotation)

    for (deg in 0 until 360 step 5) {
      val isMajor30 = deg % 30 == 0
      val isMed10 = deg % 10 == 0
      val tickLen =
        when {
          isMajor30 -> roseR * 0.13f
          isMed10 -> roseR * 0.085f
          else -> roseR * 0.045f
        }
      strokePaint.color =
        when {
          deg == 0 -> c.alert
          isMajor30 -> Color.WHITE
          else -> Color.argb(175, 195, 218, 240)
        }
      strokePaint.strokeWidth = if (isMajor30) 2.1f else 1.1f
      canvas.drawLine(0f, -roseR, 0f, -roseR + tickLen, strokePaint)

      if (isMajor30) {
        val label =
          when (deg) {
            0 -> "N"
            90 -> "E"
            180 -> "S"
            270 -> "W"
            else -> (deg / 10).toString()
          }
        monoPaint.textSize = if (deg % 90 == 0) roseR * 0.17f else roseR * 0.135f
        monoPaint.textAlign = Paint.Align.CENTER
        monoPaint.color =
          when (deg) {
            0 -> c.alert
            90, 180, 270 -> c.secondary
            else -> Color.WHITE
          }
        canvas.drawText(label, 0f, -roseR - roseR * 0.055f, monoPaint)
      }
      canvas.rotate(5f)
    }

    // Wind Bearing Triangle Bug on Outer Compass Ring
    canvas.save()
    canvas.rotate(wDir.toFloat())
    fillPaint.color = c.secondary
    path.reset()
    path.moveTo(0f, -roseR + 1f)
    path.lineTo(-roseR * 0.055f, -roseR - roseR * 0.09f)
    path.lineTo(roseR * 0.055f, -roseR - roseR * 0.09f)
    path.close()
    canvas.drawPath(path, fillPaint)
    canvas.restore()

    // In North-Up mode, rotate magenta track + aircraft to current heading
    if (!settings.compassHeadingUp) {
      canvas.rotate(hdgDeg)
    }

    // Track line & center aircraft symbol
    strokePaint.color = c.magenta
    strokePaint.strokeWidth = 2.2f
    canvas.drawLine(0f, 0f, 0f, -roseR * 0.92f, strokePaint)

    // Aircraft crisp yellow icon at center
    path.reset()
    path.moveTo(0f, -roseR * 0.16f)
    path.lineTo(roseR * 0.04f, -roseR * 0.03f)
    path.lineTo(roseR * 0.16f, roseR * 0.04f)
    path.lineTo(roseR * 0.16f, roseR * 0.09f)
    path.lineTo(roseR * 0.04f, roseR * 0.05f)
    path.lineTo(roseR * 0.04f, roseR * 0.14f)
    path.lineTo(roseR * 0.09f, roseR * 0.18f)
    path.lineTo(-roseR * 0.09f, roseR * 0.18f)
    path.lineTo(-roseR * 0.04f, roseR * 0.14f)
    path.lineTo(-roseR * 0.04f, roseR * 0.05f)
    path.lineTo(-roseR * 0.16f, roseR * 0.09f)
    path.lineTo(-roseR * 0.16f, roseR * 0.04f)
    path.lineTo(-roseR * 0.04f, -roseR * 0.03f)
    path.close()
    fillPaint.color = c.accent
    canvas.drawPath(path, fillPaint)

    canvas.restore() // end roseRotation

    // Fixed yellow lubber triangle at top of Compass Rose (Heading-Up reference)
    if (settings.compassHeadingUp) {
      fillPaint.color = c.accent
      path.reset()
      path.moveTo(cx, cy - roseR + 1f)
      path.lineTo(cx - roseR * 0.07f, cy - roseR - roseR * 0.10f)
      path.lineTo(cx + roseR * 0.07f, cy - roseR - roseR * 0.10f)
      path.close()
      canvas.drawPath(path, fillPaint)
    }

    canvas.restore() // end ND clip
    drawOledGlassOverlay(canvas, rect, settings)
  }

  // 3. Upper ECAM -> Battery, Power Bus, Temps, Humidity, UV Risk Bar
  fun drawEcamEngScreen(
    canvas: Canvas,
    rect: RectF,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    settings: CockpitSettings,
  ) {
    val c = resolveColors(settings)
    drawOledBackdrop(canvas, rect, c)

    val w = rect.width()
    val h = rect.height()
    val r = w * 0.135f

    // Row 1: BAT % and CHG/PWR
    val batt = telemetry.batteryPercent
    drawEcamArcGauge(
      canvas = canvas,
      cx = rect.left + w * 0.23f,
      cy = rect.top + h * 0.22f,
      r = r,
      frac = batt / 100f,
      valueText = "$batt%",
      valColor = if (batt <= 20) c.alert else c.primary,
      c = c,
    )
    drawEcamArcGauge(
      canvas = canvas,
      cx = rect.left + w * 0.77f,
      cy = rect.top + h * 0.22f,
      r = r,
      frac = if (telemetry.isCharging) 0.94f else 0.42f,
      valueText = if (telemetry.isCharging) "CHG" else "BAT",
      valColor = if (telemetry.isCharging) c.primary else c.accent,
      c = c,
    )
    monoPaint.color = c.secondary
    monoPaint.textSize = h * 0.082f
    monoPaint.textAlign = Paint.Align.CENTER
    canvas.drawText("PWR", rect.centerX(), rect.top + h * 0.23f, monoPaint)

    // Row 2: TEMP & FEELS LIKE
    val tempC = weather?.temperatureC ?: 24.0
    val feelsC = weather?.apparentTempC ?: 24.0
    drawEcamArcGauge(
      canvas = canvas,
      cx = rect.left + w * 0.23f,
      cy = rect.top + h * 0.51f,
      r = r,
      frac = ((tempC.toFloat() + 10f) / 60f).coerceIn(0f, 1f),
      valueText = WeatherCodeMapper.formatTemp(tempC, settings.tempUnit),
      valColor = c.accent,
      c = c,
    )
    drawEcamArcGauge(
      canvas = canvas,
      cx = rect.left + w * 0.77f,
      cy = rect.top + h * 0.51f,
      r = r,
      frac = ((feelsC.toFloat() + 10f) / 60f).coerceIn(0f, 1f),
      valueText = WeatherCodeMapper.formatTemp(feelsC, settings.tempUnit),
      valColor = c.secondary,
      c = c,
    )
    monoPaint.color = c.secondary
    canvas.drawText("TEMP", rect.centerX(), rect.top + h * 0.52f, monoPaint)

    // Row 3: HUMIDITY & UV Index Bar
    val hum = weather?.humidityPercent ?: 40
    val uv = weather?.uvIndex ?: 3.0
    val precip = weather?.precipProbPercent ?: 0

    monoPaint.textSize = h * 0.075f
    monoPaint.color = Color.WHITE
    canvas.drawText("RH $hum%", rect.left + w * 0.23f, rect.top + h * 0.77f, monoPaint)
    monoPaint.color = c.secondary
    canvas.drawText("UV", rect.centerX(), rect.top + h * 0.77f, monoPaint)
    monoPaint.color = if (uv >= 7.0) c.alert else c.accent
    canvas.drawText(String.format(Locale.US, "%.1f", uv), rect.left + w * 0.77f, rect.top + h * 0.77f, monoPaint)

    // UV progress bar
    val uvBar = RectF(rect.left + w * 0.08f, rect.top + h * 0.815f, rect.right - w * 0.08f, rect.top + h * 0.845f)
    fillPaint.color = Color.rgb(24, 34, 48)
    canvas.drawRoundRect(uvBar, 3f, 3f, fillPaint)
    val uvFrac = (uv.toFloat() / 11f).coerceIn(0.06f, 1f)
    fillPaint.color =
      when {
        uv >= 8.0 -> c.alert
        uv >= 5.0 -> c.accent
        else -> c.primary
      }
    tempRect.set(uvBar.left, uvBar.top, uvBar.left + uvBar.width() * uvFrac, uvBar.bottom)
    canvas.drawRoundRect(tempRect, 3f, 3f, fillPaint)

    // Bottom green summary line
    monoPaint.color = c.primary
    monoPaint.textSize = h * 0.084f
    canvas.drawText("FOB: $batt%  RAIN: $precip%", rect.centerX(), rect.bottom - h * 0.045f, monoPaint)

    drawOledGlassOverlay(canvas, rect, settings)
  }

  private fun drawEcamArcGauge(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    r: Float,
    frac: Float,
    valueText: String,
    valColor: Int,
    c: AvionicsThemeColors,
  ) {
    arcRect.set(cx - r, cy - r, cx + r, cy + r)
    strokePaint.strokeWidth = r * 0.22f
    strokePaint.color = Color.argb(65, 90, 120, 150)
    canvas.drawArc(arcRect, 155f, 230f, false, strokePaint)

    strokePaint.color = c.primary
    canvas.drawArc(arcRect, 155f, 185f, false, strokePaint)
    strokePaint.color = c.alert
    canvas.drawArc(arcRect, 340f, 45f, false, strokePaint)

    val angleDeg = 155f + frac.coerceIn(0f, 1f) * 230f
    val rad = Math.toRadians(angleDeg.toDouble())
    strokePaint.color = Color.WHITE
    strokePaint.strokeWidth = r * 0.15f
    canvas.drawLine(cx, cy, cx + cos(rad).toFloat() * r * 0.92f, cy + sin(rad).toFloat() * r * 0.92f, strokePaint)
    fillPaint.color = Color.WHITE
    canvas.drawCircle(cx, cy, r * 0.11f, fillPaint)

    monoPaint.color = valColor
    monoPaint.textSize = r * 0.62f
    monoPaint.textAlign = Paint.Align.CENTER
    canvas.drawText(valueText, cx, cy + r * 0.95f, monoPaint)
  }

  // 4. Lower ECAM -> Aircraft Schematic + Cabin/Atmosphere + Live Attitude + Systems
  fun drawEcamSysScreen(
    canvas: Canvas,
    rect: RectF,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    settings: CockpitSettings,
  ) {
    val c = resolveColors(settings)
    drawOledBackdrop(canvas, rect, c)

    val w = rect.width()
    val h = rect.height()

    // Left: Crisp white Airbus aircraft schematic with engines & gear greens
    val ax = rect.left + w * 0.27f
    val ay = rect.centerY()
    strokePaint.color = Color.WHITE
    strokePaint.strokeWidth = 2f
    path.reset()
    path.moveTo(ax, ay - h * 0.36f)
    path.lineTo(ax + w * 0.042f, ay - h * 0.16f)
    path.lineTo(ax + w * 0.22f, ay + h * 0.04f)
    path.lineTo(ax + w * 0.22f, ay + h * 0.12f)
    path.lineTo(ax + w * 0.042f, ay + h * 0.05f)
    path.lineTo(ax + w * 0.042f, ay + h * 0.24f)
    path.lineTo(ax + w * 0.12f, ay + h * 0.33f)
    path.lineTo(ax - w * 0.12f, ay + h * 0.33f)
    path.lineTo(ax - w * 0.042f, ay + h * 0.24f)
    path.lineTo(ax - w * 0.042f, ay + h * 0.05f)
    path.lineTo(ax - w * 0.22f, ay + h * 0.12f)
    path.lineTo(ax - w * 0.22f, ay + h * 0.04f)
    path.lineTo(ax - w * 0.042f, ay - h * 0.16f)
    path.close()
    canvas.drawPath(path, strokePaint)

    // System status markers on wings & nose
    fillPaint.color = if (telemetry.isOnline) c.primary else c.alert
    canvas.drawRect(ax - w * 0.15f, ay + h * 0.02f, ax - w * 0.095f, ay + h * 0.07f, fillPaint)
    fillPaint.color = if (settings.enableMotionSensors) c.primary else c.accent
    canvas.drawRect(ax + w * 0.095f, ay + h * 0.02f, ax + w * 0.15f, ay + h * 0.07f, fillPaint)
    fillPaint.color = if (settings.useGps) c.primary else c.secondary
    canvas.drawCircle(ax, ay - h * 0.24f, w * 0.022f, fillPaint)

    // Right Top: ATMOS
    monoPaint.textAlign = Paint.Align.LEFT
    monoPaint.textSize = h * 0.072f
    monoPaint.color = Color.WHITE
    canvas.drawText("ATMOS", rect.left + w * 0.54f, rect.top + h * 0.13f, monoPaint)

    val pressShort = WeatherCodeMapper.formatPressureShort(weather?.surfacePressureHpa ?: 1013.2, settings.pressureUnit)
    monoPaint.color = c.secondary
    canvas.drawText("QNH $pressShort", rect.left + w * 0.54f, rect.top + h * 0.25f, monoPaint)
    monoPaint.color = c.primary
    canvas.drawText("CLD ${weather?.cloudCoverPercent ?: 15}%", rect.left + w * 0.54f, rect.top + h * 0.37f, monoPaint)

    // Right Bottom: GYRO / ATTITUDE / LINK
    val pitch = (telemetry.pitchDeg - settings.pitchZeroDeg).roundToInt()
    val roll = (telemetry.rollDeg - settings.rollZeroDeg).roundToInt()
    monoPaint.color = Color.WHITE
    canvas.drawText("ATTITUDE", rect.left + w * 0.54f, rect.top + h * 0.55f, monoPaint)
    monoPaint.color = c.accent
    canvas.drawText("P:${pitch}° R:${roll}°", rect.left + w * 0.54f, rect.top + h * 0.67f, monoPaint)
    monoPaint.color = if (settings.enableMotionSensors) c.primary else c.accent
    canvas.drawText("GYRO: ${if (settings.enableMotionSensors) "ON" else "OFF"}", rect.left + w * 0.54f, rect.top + h * 0.79f, monoPaint)
    monoPaint.color = if (telemetry.isOnline) c.primary else c.alert
    canvas.drawText("LINK: ${if (telemetry.isOnline) "LIVE" else "OFF"}", rect.left + w * 0.54f, rect.top + h * 0.91f, monoPaint)
    monoPaint.textAlign = Paint.Align.CENTER

    drawOledGlassOverlay(canvas, rect, settings)
  }

  // 5. WEATHER Screen
  fun drawWeatherScreen(
    canvas: Canvas,
    rect: RectF,
    weather: WeatherData?,
    settings: CockpitSettings,
    timeMillis: Long,
  ) {
    val c = resolveColors(settings)
    drawOledBackdrop(canvas, rect, c)

    val w = rect.width()
    val h = rect.height()

    monoPaint.textAlign = Paint.Align.LEFT
    monoPaint.color = c.primary
    monoPaint.isFakeBoldText = true
    monoPaint.textSize = h * 0.132f
    canvas.drawText("WEATHER", rect.left + w * 0.05f, rect.top + h * 0.16f, monoPaint)

    monoPaint.textAlign = Paint.Align.RIGHT
    monoPaint.color = c.secondary
    monoPaint.textSize = h * 0.112f
    canvas.drawText((weather?.cityName ?: settings.cityName).uppercase().take(10), rect.right - w * 0.05f, rect.top + h * 0.16f, monoPaint)

    drawWeatherGlyph(
      canvas = canvas,
      cx = rect.left + w * 0.25f,
      cy = rect.top + h * 0.45f,
      r = h * 0.20f,
      weatherCode = weather?.weatherCode ?: 0,
      isDay = weather?.isDay ?: true,
      timeMillis = timeMillis,
      c = c,
    )

    val tempStr = weather?.let { WeatherCodeMapper.formatTemp(it.temperatureC, settings.tempUnit) } ?: "--°"
    val humStr = weather?.let { "${it.humidityPercent}%" } ?: "--%"
    val qnhStr = weather?.let { WeatherCodeMapper.formatPressure(it.surfacePressureHpa, settings.pressureUnit) }
      ?: WeatherCodeMapper.formatPressure(1013.2, settings.pressureUnit)

    monoPaint.textAlign = Paint.Align.LEFT
    monoPaint.color = Color.WHITE
    monoPaint.textSize = h * 0.128f
    canvas.drawText("T°   $tempStr", rect.left + w * 0.48f, rect.top + h * 0.36f, monoPaint)
    canvas.drawText("HUM  $humStr", rect.left + w * 0.48f, rect.top + h * 0.51f, monoPaint)
    canvas.drawText("QNH  $qnhStr", rect.left + w * 0.48f, rect.top + h * 0.66f, monoPaint)

    // Bottom METAR & TAF soft keys
    val btnTop = rect.top + h * 0.75f
    val btnBot = rect.bottom - h * 0.06f
    val btn1 = RectF(rect.left + w * 0.05f, btnTop, rect.left + w * 0.47f, btnBot)
    val btn2 = RectF(rect.left + w * 0.53f, btnTop, rect.right - w * 0.05f, btnBot)
    strokePaint.color = Color.argb(170, Color.red(c.secondary), Color.green(c.secondary), Color.blue(c.secondary))
    strokePaint.strokeWidth = 1.5f
    canvas.drawRoundRect(btn1, 6f, 6f, strokePaint)
    canvas.drawRoundRect(btn2, 6f, 6f, strokePaint)
    monoPaint.textAlign = Paint.Align.CENTER
    monoPaint.color = Color.WHITE
    monoPaint.textSize = h * 0.112f
    canvas.drawText("METAR", btn1.centerX(), btn1.centerY() + monoPaint.textSize * 0.35f, monoPaint)
    canvas.drawText("TAF", btn2.centerX(), btn2.centerY() + monoPaint.textSize * 0.35f, monoPaint)

    drawOledGlassOverlay(canvas, rect, settings)
  }

  // 6. POSITION & LIVE DIGITAL CLOCK Screen
  fun drawPositionClockScreen(
    canvas: Canvas,
    rect: RectF,
    calendar: Calendar,
    weather: WeatherData?,
    settings: CockpitSettings,
  ) {
    val c = resolveColors(settings)
    drawOledBackdrop(canvas, rect, c)

    val w = rect.width()
    val h = rect.height()

    monoPaint.textAlign = Paint.Align.LEFT
    monoPaint.color = c.primary
    monoPaint.isFakeBoldText = true
    monoPaint.textSize = h * 0.132f
    canvas.drawText("POSITION", rect.left + w * 0.05f, rect.top + h * 0.16f, monoPaint)

    val lat = weather?.latitude ?: settings.latitude
    val lon = weather?.longitude ?: settings.longitude
    monoPaint.color = Color.WHITE
    monoPaint.textSize = h * 0.122f
    canvas.drawText(formatCoord(lat, "N", "S", settings.coordFormat), rect.left + w * 0.05f, rect.top + h * 0.355f, monoPaint)
    canvas.drawText(formatCoord(lon, "E", "W", settings.coordFormat), rect.left + w * 0.05f, rect.top + h * 0.505f, monoPaint)

    val timeStr =
      if (settings.showStopwatchOnChrono) {
        "FLT  ${WeatherCodeMapper.formatElapsedHms(settings.currentStopwatchMs(calendar.timeInMillis))}"
      } else {
        val pat =
          when {
            settings.use24HourClock && settings.showClockSeconds -> "HH:mm:ss"
            settings.use24HourClock -> "HH:mm"
            settings.showClockSeconds -> "hh:mm:ss"
            else -> "hh:mm a"
          }
        val t = SimpleDateFormat(pat, Locale.US).format(calendar.time)
        "LOC  $t"
      }
    monoPaint.color = c.secondary
    monoPaint.textSize = h * 0.132f
    canvas.drawText(timeStr, rect.left + w * 0.05f, rect.top + h * 0.715f, monoPaint)

    val dayStr = SimpleDateFormat("EEE", Locale.US).format(calendar.time).uppercase()
    val dateStr = SimpleDateFormat("dd MMM", Locale.US).format(calendar.time).uppercase()
    monoPaint.color = c.primary
    monoPaint.textSize = h * 0.128f
    canvas.drawText("$dayStr  $dateStr", rect.left + w * 0.05f, rect.top + h * 0.90f, monoPaint)

    // Pulsing GPS Satellite Beacon
    val pulse = 0.55f + 0.45f * sin((calendar.timeInMillis % 2000L) / 2000.0 * Math.PI * 2.0).toFloat()
    val sx = rect.right - w * 0.15f
    val sy = rect.top + h * 0.84f
    strokePaint.color = Color.argb((120 + 115 * pulse).roundToInt(), Color.red(c.primary), Color.green(c.primary), Color.blue(c.primary))
    strokePaint.strokeWidth = 2f
    canvas.drawCircle(sx, sy, h * 0.056f, strokePaint)
    fillPaint.color = c.primary
    canvas.drawCircle(sx, sy, h * 0.026f, fillPaint)
    monoPaint.textAlign = Paint.Align.CENTER

    drawOledGlassOverlay(canvas, rect, settings)
  }

  // 7. F-PLN Flight Briefing Screen
  fun drawFplnScreen(
    canvas: Canvas,
    rect: RectF,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    settings: CockpitSettings,
  ) {
    val c = resolveColors(settings)
    drawOledBackdrop(canvas, rect, c)

    val w = rect.width()
    val h = rect.height()

    monoPaint.textAlign = Paint.Align.LEFT
    monoPaint.color = Color.WHITE
    monoPaint.isFakeBoldText = true
    monoPaint.textSize = h * 0.105f
    canvas.drawText("F-PLN", rect.left + w * 0.06f, rect.top + h * 0.13f, monoPaint)

    val cityCode = (weather?.cityName ?: settings.cityName).uppercase().take(4)
    monoPaint.color = c.primary
    monoPaint.textSize = h * 0.112f
    canvas.drawText("${settings.tailSign.take(6)} -> $cityCode", rect.left + w * 0.06f, rect.top + h * 0.275f, monoPaint)

    monoPaint.color = Color.WHITE
    monoPaint.textSize = h * 0.100f
    when (settings.fplnBottomMode) {
      FplnBottomMode.SUN_BATTERY -> {
        val sr = weather?.sunriseIso?.substringAfter('T')?.take(5) ?: "06:15"
        val ss = weather?.sunsetIso?.substringAfter('T')?.take(5) ?: "17:45"
        canvas.drawText("SR    $sr", rect.left + w * 0.06f, rect.top + h * 0.42f, monoPaint)
        canvas.drawText("SS    $ss", rect.left + w * 0.06f, rect.top + h * 0.545f, monoPaint)
        canvas.drawText("BAT   ${telemetry.batteryPercent}%", rect.left + w * 0.06f, rect.top + h * 0.67f, monoPaint)
      }
      FplnBottomMode.WIND_DEWPOINT -> {
        val wStr = WeatherCodeMapper.formatWind(weather?.windSpeedKmh ?: 14.0, settings.windUnit)
        val gStr = WeatherCodeMapper.formatWind(weather?.windGustsKmh ?: 20.0, settings.windUnit)
        val dewC = (weather?.temperatureC ?: 24.0) - ((100 - (weather?.humidityPercent ?: 40)) / 5.0)
        val dStr = WeatherCodeMapper.formatTemp(dewC, settings.tempUnit)
        canvas.drawText("WND  $wStr", rect.left + w * 0.06f, rect.top + h * 0.42f, monoPaint)
        canvas.drawText("GST  $gStr", rect.left + w * 0.06f, rect.top + h * 0.545f, monoPaint)
        canvas.drawText("DEW  $dStr", rect.left + w * 0.06f, rect.top + h * 0.67f, monoPaint)
      }
      FplnBottomMode.AIRSPACE_METAR -> {
        val qnhS = WeatherCodeMapper.formatPressureShort(weather?.surfacePressureHpa ?: 1013.2, settings.pressureUnit)
        val cld = weather?.cloudCoverPercent ?: 15
        val rain = weather?.precipProbPercent ?: 0
        canvas.drawText("QNH   $qnhS", rect.left + w * 0.06f, rect.top + h * 0.42f, monoPaint)
        canvas.drawText("CLD   $cld%", rect.left + w * 0.06f, rect.top + h * 0.545f, monoPaint)
        canvas.drawText("RAIN  $rain%", rect.left + w * 0.06f, rect.top + h * 0.67f, monoPaint)
      }
    }

    // Daylight progress bar
    val dayBar = RectF(rect.left + w * 0.06f, rect.top + h * 0.715f, rect.right - w * 0.06f, rect.top + h * 0.745f)
    fillPaint.color = Color.rgb(24, 34, 48)
    canvas.drawRoundRect(dayBar, 2f, 2f, fillPaint)
    fillPaint.color = c.accent
    tempRect.set(dayBar.left, dayBar.top, dayBar.left + dayBar.width() * 0.58f, dayBar.bottom)
    canvas.drawRoundRect(tempRect, 2f, 2f, fillPaint)

    // Bottom INIT | PERF line
    strokePaint.color = Color.argb(120, 140, 175, 210)
    strokePaint.strokeWidth = 1f
    canvas.drawLine(rect.left + w * 0.05f, rect.top + h * 0.79f, rect.right - w * 0.05f, rect.top + h * 0.79f, strokePaint)
    monoPaint.color = c.primary
    monoPaint.textSize = h * 0.108f
    canvas.drawText("INIT", rect.left + w * 0.12f, rect.top + h * 0.92f, monoPaint)
    monoPaint.color = c.accent
    canvas.drawText("PERF", rect.left + w * 0.62f, rect.top + h * 0.92f, monoPaint)
    monoPaint.textAlign = Paint.Align.CENTER

    drawOledGlassOverlay(canvas, rect, settings)
  }

  private fun drawWeatherGlyph(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    r: Float,
    weatherCode: Int,
    isDay: Boolean,
    timeMillis: Long,
    c: AvionicsThemeColors,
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
        strokePaint.color = if (cond == WeatherConditionKind.THUNDERSTORM) c.accent else c.secondary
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

  private fun formatCoord(
    value: Double,
    posChar: String,
    negChar: String,
    format: CoordFormat,
  ): String {
    val hemi = if (value >= 0) posChar else negChar
    val absV = abs(value)
    return when (format) {
      CoordFormat.DMS -> {
        val deg = absV.toInt()
        val min = (absV - deg) * 60.0
        String.format(Locale.US, "%s  %02d°%04.1f'", hemi, deg, min)
      }
      CoordFormat.DECIMAL -> String.format(Locale.US, "%s  %07.4f°", hemi, absV)
      CoordFormat.AVIATION_FIX -> {
        val deg = absV.toInt()
        val min = ((absV - deg) * 60.0).roundToInt().coerceIn(0, 59)
        String.format(Locale.US, "%03d%02d%s", deg, min, hemi)
      }
    }
  }
}
