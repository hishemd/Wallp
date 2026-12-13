package com.example.cockpit

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.model.CockpitSettings
import com.example.model.DeviceTelemetry
import com.example.model.TempUnit
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherConditionKind
import com.example.model.WeatherData
import com.example.model.WindUnit
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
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

  fun drawScrew(canvas: Canvas, x: Float, y: Float, r: Float, palette: CockpitPalette) {
    fillPaint.shader =
      LinearGradient(
        x - r,
        y - r,
        x + r,
        y + r,
        palette.screwFill,
        palette.screwSlot,
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(x, y, r, fillPaint)
    fillPaint.shader = null
    strokePaint.color = palette.screwSlot
    strokePaint.strokeWidth = (r * 0.32f).coerceAtLeast(1f)
    canvas.drawLine(x - r * 0.55f, y - r * 0.25f, x + r * 0.55f, y + r * 0.25f, strokePaint)
    canvas.drawLine(x + r * 0.25f, y - r * 0.55f, x - r * 0.25f, y + r * 0.55f, strokePaint)
  }

  fun drawBezelAndFace(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    r: Float,
    palette: CockpitPalette,
    withCornerScrews: Boolean = true,
  ) {
    // Soft ambient shadow
    fillPaint.shader = null
    fillPaint.color = Color.argb(105, 0, 0, 0)
    canvas.drawCircle(cx + r * 0.035f, cy + r * 0.055f, r * 1.04f, fillPaint)

    if (withCornerScrews) {
      val sr = r * 0.105f
      val offset = r * 0.87f
      drawScrew(canvas, cx - offset, cy - offset, sr, palette)
      drawScrew(canvas, cx + offset, cy - offset, sr, palette)
      drawScrew(canvas, cx - offset, cy + offset, sr, palette)
      drawScrew(canvas, cx + offset, cy + offset, sr, palette)
    }

    // Machined metallic outer bezel
    fillPaint.shader =
      LinearGradient(
        cx - r,
        cy - r,
        cx + r,
        cy + r,
        palette.bezelHighlight,
        palette.bezelOuter,
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, r, fillPaint)
    fillPaint.shader = null

    // Inner step ring
    strokePaint.color = palette.bezelInner
    strokePaint.strokeWidth = r * 0.065f
    canvas.drawCircle(cx, cy, r * 0.91f, strokePaint)

    // Deep recessed dial face
    fillPaint.color = palette.dialFace
    canvas.drawCircle(cx, cy, r * 0.87f, fillPaint)

    // Subtle inner shadow ring under glass
    strokePaint.color = Color.argb(130, 0, 0, 0)
    strokePaint.strokeWidth = r * 0.045f
    canvas.drawCircle(cx, cy, r * 0.845f, strokePaint)

    // Night illumination glow
    if (palette.isNight) {
      fillPaint.shader =
        RadialGradient(
          cx,
          cy,
          r * 0.87f,
          palette.dialGlowTint,
          Color.TRANSPARENT,
          Shader.TileMode.CLAMP,
        )
      canvas.drawCircle(cx, cy, r * 0.87f, fillPaint)
      fillPaint.shader = null
    }
  }

  fun drawGlassReflection(canvas: Canvas, cx: Float, cy: Float, r: Float) {
    val faceR = r * 0.86f
    fillPaint.shader =
      LinearGradient(
        cx - faceR,
        cy - faceR,
        cx + faceR * 0.25f,
        cy + faceR * 0.25f,
        Color.argb(38, 255, 255, 255),
        Color.TRANSPARENT,
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, faceR, fillPaint)
    fillPaint.shader = null
  }

  fun drawNeedle(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    angleDegFromTop: Float,
    length: Float,
    tailLength: Float,
    width: Float,
    color: Int,
    glow: Boolean = false,
  ) {
    val rad = Math.toRadians((angleDegFromTop - 90f).toDouble())
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()
    val perpX = -sinA
    val perpY = cosA

    if (glow) {
      fillPaint.shader = null
      fillPaint.color = Color.argb(65, Color.red(color), Color.green(color), Color.blue(color))
      canvas.drawCircle(cx + cosA * length * 0.82f, cy + sinA * length * 0.82f, width * 1.4f, fillPaint)
    }

    path.reset()
    path.moveTo(cx + cosA * length, cy + sinA * length)
    path.lineTo(cx + perpX * width * 0.5f, cy + perpY * width * 0.5f)
    path.lineTo(
      cx - cosA * tailLength + perpX * width * 0.35f,
      cy - sinA * tailLength + perpY * width * 0.35f,
    )
    path.lineTo(
      cx - cosA * tailLength - perpX * width * 0.35f,
      cy - sinA * tailLength - perpY * width * 0.35f,
    )
    path.lineTo(cx - perpX * width * 0.5f, cy - perpY * width * 0.5f)
    path.close()

    fillPaint.shader = null
    fillPaint.color = color
    canvas.drawPath(path, fillPaint)
  }

  fun drawCenterCap(canvas: Canvas, cx: Float, cy: Float, r: Float, palette: CockpitPalette) {
    fillPaint.shader = null
    fillPaint.color = palette.bezelInner
    canvas.drawCircle(cx, cy, r * 0.115f, fillPaint)
    fillPaint.color = palette.screwFill
    canvas.drawCircle(cx, cy, r * 0.055f, fillPaint)
  }

  fun drawRadialArc(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    r: Float,
    startDegFromTop: Float,
    sweepDeg: Float,
    strokeW: Float,
    color: Int,
  ) {
    arcRect.set(cx - r, cy - r, cx + r, cy + r)
    strokePaint.color = color
    strokePaint.strokeWidth = strokeW
    strokePaint.strokeCap = Paint.Cap.BUTT
    canvas.drawArc(arcRect, startDegFromTop - 90f, sweepDeg, false, strokePaint)
  }

  fun drawTicksAndNumbers(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    r: Float,
    startDeg: Float,
    sweepDeg: Float,
    minVal: Float,
    maxVal: Float,
    majorStep: Float,
    minorDivisions: Int,
    palette: CockpitPalette,
    formatNum: (Float) -> String = { it.toInt().toString() },
    skipZero: Boolean = false,
  ) {
    val totalSteps = ((maxVal - minVal) / majorStep).toInt().coerceAtLeast(1)
    val totalMinor = totalSteps * minorDivisions
    val tickOuter = r * 0.80f
    for (i in 0..totalMinor) {
      val frac = i.toFloat() / totalMinor.toFloat()
      val angleDeg = startDeg + frac * sweepDeg
      val rad = Math.toRadians((angleDeg - 90f).toDouble())
      val isMajor = i % minorDivisions == 0
      val tickInner = if (isMajor) r * 0.67f else r * 0.73f
      strokePaint.color = palette.tickColor
      strokePaint.strokeWidth = if (isMajor) r * 0.032f else r * 0.016f
      canvas.drawLine(
        cx + cos(rad).toFloat() * tickInner,
        cy + sin(rad).toFloat() * tickInner,
        cx + cos(rad).toFloat() * tickOuter,
        cy + sin(rad).toFloat() * tickOuter,
        strokePaint,
      )
      if (isMajor) {
        val value = minVal + (i / minorDivisions) * majorStep
        if (!(skipZero && value == 0f)) {
          val labelR = r * 0.52f
          textPaint.color = palette.tickColor
          textPaint.textSize = r * 0.175f
          textPaint.isFakeBoldText = true
          canvas.drawText(
            formatNum(value),
            cx + cos(rad).toFloat() * labelR,
            cy + sin(rad).toFloat() * labelR + textPaint.textSize * 0.36f,
            textPaint,
          )
        }
      }
    }
  }

  fun drawPressureDial(
    canvas: Canvas,
    spot: DialSpot,
    weather: WeatherData?,
    palette: CockpitPalette,
  ) {
    val (cx, cy, r) = Triple(spot.cx, spot.cy, spot.radius)
    drawBezelAndFace(canvas, cx, cy, r, palette)
    drawRadialArc(canvas, cx, cy, r * 0.77f, 225f, 165f, r * 0.06f, palette.arcGreen)
    drawRadialArc(canvas, cx, cy, r * 0.77f, 30f, 65f, r * 0.06f, palette.arcAmber)
    drawTicksAndNumbers(
      canvas = canvas,
      cx = cx,
      cy = cy,
      r = r,
      startDeg = 225f,
      sweepDeg = 270f,
      minVal = 970f,
      maxVal = 1040f,
      majorStep = 10f,
      minorDivisions = 2,
      palette = palette,
      formatNum = { (it.toInt() % 100).toString().padStart(2, '0') },
    )

    textPaint.color = palette.tickColor
    textPaint.textSize = r * 0.135f
    textPaint.isFakeBoldText = false
    canvas.drawText("BARO", cx, cy - r * 0.22f, textPaint)
    canvas.drawText("hPa", cx, cy + r * 0.34f, textPaint)

    val pressure = (weather?.surfacePressureHpa ?: 1013.2).toFloat().coerceIn(970f, 1040f)
    monoPaint.color = palette.accentText
    monoPaint.textSize = r * 0.17f
    monoPaint.isFakeBoldText = true
    canvas.drawText("${pressure.toInt()}", cx, cy + r * 0.56f, monoPaint)

    val frac = (pressure - 970f) / 70f
    drawNeedle(
      canvas,
      cx,
      cy,
      225f + frac * 270f,
      r * 0.71f,
      r * 0.18f,
      r * 0.06f,
      palette.needlePrimary,
      glow = palette.isNight,
    )
    drawCenterCap(canvas, cx, cy, r, palette)
    drawGlassReflection(canvas, cx, cy, r)
  }

  fun drawWindDial(
    canvas: Canvas,
    spot: DialSpot,
    weather: WeatherData?,
    settings: CockpitSettings,
    palette: CockpitPalette,
  ) {
    val (cx, cy, r) = Triple(spot.cx, spot.cy, spot.radius)
    drawBezelAndFace(canvas, cx, cy, r, palette)
    drawRadialArc(canvas, cx, cy, r * 0.77f, 25f, 140f, r * 0.065f, palette.arcGreen)
    drawRadialArc(canvas, cx, cy, r * 0.77f, 165f, 95f, r * 0.065f, palette.arcAmber)
    drawRadialArc(canvas, cx, cy, r * 0.77f, 260f, 50f, r * 0.065f, palette.arcRed)

    val maxScale = if (settings.windUnit == WindUnit.KMH) 100f else 60f
    val step = if (settings.windUnit == WindUnit.KMH) 20f else 10f
    drawTicksAndNumbers(
      canvas = canvas,
      cx = cx,
      cy = cy,
      r = r,
      startDeg = 20f,
      sweepDeg = 300f,
      minVal = 0f,
      maxVal = maxScale,
      majorStep = step,
      minorDivisions = 2,
      palette = palette,
    )

    val unitLabel =
      when (settings.windUnit) {
        WindUnit.KMH -> "KM/H"
        WindUnit.KTS -> "KTS"
        WindUnit.MPH -> "MPH"
      }
    textPaint.color = palette.tickColor
    textPaint.textSize = r * 0.135f
    textPaint.isFakeBoldText = false
    canvas.drawText("WIND", cx, cy - r * 0.22f, textPaint)
    canvas.drawText(unitLabel, cx, cy + r * 0.28f, textPaint)

    val windVal =
      WeatherCodeMapper.convertWindValue(weather?.windSpeedKmh ?: 14.0, settings.windUnit).toFloat()
    val gustVal =
      WeatherCodeMapper.convertWindValue(weather?.windGustsKmh ?: 20.0, settings.windUnit).toFloat()

    monoPaint.color = palette.accentText
    monoPaint.textSize = r * 0.18f
    monoPaint.isFakeBoldText = true
    canvas.drawText("${windVal.toInt()}", cx, cy + r * 0.50f, monoPaint)

    val gustFrac = (gustVal / maxScale).coerceIn(0f, 1f)
    drawNeedle(
      canvas,
      cx,
      cy,
      20f + gustFrac * 300f,
      r * 0.64f,
      r * 0.10f,
      r * 0.035f,
      palette.needleSecondary,
    )
    val windFrac = (windVal / maxScale).coerceIn(0f, 1f)
    drawNeedle(
      canvas,
      cx,
      cy,
      20f + windFrac * 300f,
      r * 0.72f,
      r * 0.18f,
      r * 0.06f,
      palette.needlePrimary,
      glow = palette.isNight,
    )
    drawCenterCap(canvas, cx, cy, r, palette)
    drawGlassReflection(canvas, cx, cy, r)
  }

  fun drawAttitudeHorizon(
    canvas: Canvas,
    spot: DialSpot,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    settings: CockpitSettings,
    palette: CockpitPalette,
    timeMillis: Long,
  ) {
    val (cx, cy, r) = Triple(spot.cx, spot.cy, spot.radius)
    drawBezelAndFace(canvas, cx, cy, r, palette)

    val faceR = r * 0.84f
    val cond = WeatherCodeMapper.classify(weather?.weatherCode ?: 0)
    val isDay = weather?.isDay ?: !palette.isNight

    val roll =
      if (settings.enableMotionSensors) (telemetry.rollDeg - settings.rollZeroDeg).coerceIn(-45f, 45f)
      else 0f
    val pitch =
      if (settings.enableMotionSensors) (telemetry.pitchDeg - settings.pitchZeroDeg).coerceIn(-35f, 35f)
      else 0f

    canvas.save()
    path.reset()
    path.addCircle(cx, cy, faceR, Path.Direction.CW)
    canvas.clipPath(path)

    canvas.translate(cx, cy)
    canvas.rotate(-roll)
    val pitchShift = (pitch / 45f) * faceR * 0.65f
    canvas.translate(0f, pitchShift)

    val (skyTop, skyBot) =
      when {
        cond == WeatherConditionKind.THUNDERSTORM ->
          Color.rgb(22, 30, 44) to Color.rgb(54, 68, 86)
        cond == WeatherConditionKind.RAIN || cond == WeatherConditionKind.FOG ->
          if (isDay) Color.rgb(74, 96, 118) to Color.rgb(120, 142, 160)
          else Color.rgb(18, 28, 44) to Color.rgb(38, 52, 72)
        cond == WeatherConditionKind.CLOUDY ->
          if (isDay) Color.rgb(86, 134, 178) to Color.rgb(142, 174, 200)
          else Color.rgb(16, 30, 54) to Color.rgb(34, 56, 86)
        !isDay -> Color.rgb(10, 22, 46) to Color.rgb(28, 52, 92)
        else -> Color.rgb(18, 122, 212) to Color.rgb(102, 186, 246)
      }

    fillPaint.shader =
      LinearGradient(0f, -faceR * 1.5f, 0f, 0f, skyTop, skyBot, Shader.TileMode.CLAMP)
    canvas.drawRect(-faceR * 1.8f, -faceR * 1.8f, faceR * 1.8f, 0f, fillPaint)

    val earthTop = if (isDay) Color.rgb(146, 98, 52) else Color.rgb(82, 54, 30)
    val earthBot = if (isDay) Color.rgb(88, 56, 28) else Color.rgb(42, 28, 16)
    fillPaint.shader =
      LinearGradient(0f, 0f, 0f, faceR * 1.5f, earthTop, earthBot, Shader.TileMode.CLAMP)
    canvas.drawRect(-faceR * 1.8f, 0f, faceR * 1.8f, faceR * 1.8f, fillPaint)
    fillPaint.shader = null

    if (cond == WeatherConditionKind.CLEAR || cond == WeatherConditionKind.PARTLY_CLOUDY) {
      if (isDay) {
        val sunX = faceR * 0.38f
        val sunY = -faceR * 0.42f
        fillPaint.color = Color.argb(95, 255, 236, 140)
        canvas.drawCircle(sunX, sunY, faceR * 0.21f, fillPaint)
        fillPaint.color = Color.rgb(255, 224, 90)
        canvas.drawCircle(sunX, sunY, faceR * 0.11f, fillPaint)
      } else {
        val moonX = faceR * 0.36f
        val moonY = -faceR * 0.42f
        fillPaint.color = Color.rgb(240, 244, 215)
        canvas.drawCircle(moonX, moonY, faceR * 0.095f, fillPaint)
        fillPaint.color = skyTop
        canvas.drawCircle(moonX + faceR * 0.04f, moonY - faceR * 0.02f, faceR * 0.085f, fillPaint)
        // Twinkling stars at night
        fillPaint.color = Color.argb(190, 255, 255, 255)
        canvas.drawCircle(-faceR * 0.42f, -faceR * 0.55f, r * 0.018f, fillPaint)
        canvas.drawCircle(-faceR * 0.16f, -faceR * 0.32f, r * 0.015f, fillPaint)
        canvas.drawCircle(faceR * 0.08f, -faceR * 0.62f, r * 0.018f, fillPaint)
      }
    }

    // Ground perspective rays
    strokePaint.color = Color.argb(75, 255, 230, 190)
    strokePaint.strokeWidth = r * 0.015f
    canvas.drawLine(0f, 0f, -faceR * 0.9f, faceR * 1.3f, strokePaint)
    canvas.drawLine(0f, 0f, faceR * 0.9f, faceR * 1.3f, strokePaint)

    // Horizon line & pitch ladder
    strokePaint.color = Color.WHITE
    strokePaint.strokeWidth = r * 0.032f
    canvas.drawLine(-faceR * 1.6f, 0f, faceR * 1.6f, 0f, strokePaint)

    strokePaint.strokeWidth = r * 0.02f
    for (step in listOf(-2, -1, 1, 2)) {
      val py = step * faceR * 0.22f
      val halfW = if (step % 2 == 0) faceR * 0.28f else faceR * 0.16f
      canvas.drawLine(-halfW, py, halfW, py, strokePaint)
    }

    val animPhase = (timeMillis % 4000L) / 4000f
    if (cond == WeatherConditionKind.PARTLY_CLOUDY || cond == WeatherConditionKind.CLOUDY) {
      fillPaint.color = Color.argb(170, 238, 244, 250)
      val drift = (animPhase - 0.5f) * faceR * 0.4f
      canvas.drawCircle(-faceR * 0.28f + drift, -faceR * 0.32f, faceR * 0.16f, fillPaint)
      canvas.drawCircle(-faceR * 0.10f + drift, -faceR * 0.36f, faceR * 0.20f, fillPaint)
      canvas.drawCircle(faceR * 0.10f + drift, -faceR * 0.30f, faceR * 0.15f, fillPaint)
    }
    if (cond == WeatherConditionKind.RAIN || cond == WeatherConditionKind.THUNDERSTORM) {
      strokePaint.color = Color.argb(180, 175, 225, 255)
      strokePaint.strokeWidth = r * 0.018f
      for (i in 0 until 10) {
        val rx = -faceR * 0.7f + (i * 0.15f) * faceR
        val ry = (((animPhase * 2.2f + i * 0.23f) % 1f) - 0.5f) * faceR * 1.4f
        canvas.drawLine(rx, ry, rx - faceR * 0.05f, ry + faceR * 0.14f, strokePaint)
      }
      if (cond == WeatherConditionKind.THUNDERSTORM && (timeMillis % 3200L) < 160L) {
        fillPaint.color = Color.argb(95, 255, 255, 220)
        canvas.drawRect(-faceR, -faceR, faceR, faceR, fillPaint)
      }
    } else if (cond == WeatherConditionKind.SNOW) {
      fillPaint.color = Color.argb(220, 255, 255, 255)
      for (i in 0 until 12) {
        val sx = -faceR * 0.7f + (i * 0.13f) * faceR
        val sy = (((animPhase + i * 0.19f) % 1f) - 0.5f) * faceR * 1.4f
        canvas.drawCircle(sx, sy, r * 0.025f, fillPaint)
      }
    }

    canvas.restore()

    for (deg in listOf(-60f, -30f, -20f, -10f, 0f, 10f, 20f, 30f, 60f)) {
      val rad = Math.toRadians((deg - 90f).toDouble())
      val rIn = if (deg == 0f || deg % 30f == 0f) faceR * 0.84f else faceR * 0.90f
      strokePaint.color = Color.WHITE
      strokePaint.strokeWidth = if (deg == 0f) r * 0.035f else r * 0.02f
      canvas.drawLine(
        cx + cos(rad).toFloat() * rIn,
        cy + sin(rad).toFloat() * rIn,
        cx + cos(rad).toFloat() * faceR,
        cy + sin(rad).toFloat() * faceR,
        strokePaint,
      )
    }

    strokePaint.color = Color.rgb(255, 194, 52)
    strokePaint.strokeWidth = r * 0.055f
    strokePaint.strokeCap = Paint.Cap.ROUND
    canvas.drawLine(cx - faceR * 0.36f, cy, cx - faceR * 0.12f, cy, strokePaint)
    canvas.drawLine(cx + faceR * 0.12f, cy, cx + faceR * 0.36f, cy, strokePaint)
    canvas.drawCircle(cx, cy, r * 0.045f, strokePaint)

    drawGlassReflection(canvas, cx, cy, r)
  }

  fun drawAltimeterTemp(
    canvas: Canvas,
    spot: DialSpot,
    weather: WeatherData?,
    settings: CockpitSettings,
    palette: CockpitPalette,
  ) {
    val (cx, cy, r) = Triple(spot.cx, spot.cy, spot.radius)
    drawBezelAndFace(canvas, cx, cy, r, palette)

    val isC = settings.tempUnit == TempUnit.CELSIUS
    val minT = if (isC) -10f else 0f
    val maxT = if (isC) 50f else 120f
    val stepT = if (isC) 10f else 20f
    drawTicksAndNumbers(
      canvas = canvas,
      cx = cx,
      cy = cy,
      r = r,
      startDeg = 210f,
      sweepDeg = 300f,
      minVal = minT,
      maxVal = maxT,
      majorStep = stepT,
      minorDivisions = 2,
      palette = palette,
    )

    val winRect = RectF(cx + r * 0.24f, cy - r * 0.13f, cx + r * 0.66f, cy + r * 0.13f)
    fillPaint.shader = null
    fillPaint.color = Color.rgb(28, 34, 40)
    canvas.drawRoundRect(winRect, r * 0.04f, r * 0.04f, fillPaint)
    strokePaint.color = palette.tickColor
    strokePaint.strokeWidth = r * 0.018f
    canvas.drawRoundRect(winRect, r * 0.04f, r * 0.04f, strokePaint)

    val inHg = WeatherCodeMapper.hpaToInHg(weather?.surfacePressureHpa ?: 1013.2)
    monoPaint.color = palette.tickColor
    monoPaint.textSize = r * 0.125f
    monoPaint.isFakeBoldText = true
    canvas.drawText(
      String.format(Locale.US, "%.2f", inHg),
      winRect.centerX(),
      winRect.centerY() + monoPaint.textSize * 0.35f,
      monoPaint,
    )

    textPaint.color = palette.tickColor
    textPaint.textSize = r * 0.14f
    textPaint.isFakeBoldText = true
    canvas.drawText("TEMP", cx, cy - r * 0.23f, textPaint)

    val tempVal =
      WeatherCodeMapper.convertTempValue(weather?.temperatureC ?: 24.0, settings.tempUnit).toFloat()
    monoPaint.color = palette.accentText
    monoPaint.textSize = r * 0.22f
    canvas.drawText(
      WeatherCodeMapper.formatTemp(weather?.temperatureC ?: 24.0, settings.tempUnit),
      cx,
      cy + r * 0.56f,
      monoPaint,
    )

    val frac = ((tempVal - minT) / (maxT - minT)).coerceIn(0f, 1f)
    drawNeedle(
      canvas,
      cx,
      cy,
      210f + frac * 300f,
      r * 0.72f,
      r * 0.18f,
      r * 0.06f,
      palette.needlePrimary,
      glow = palette.isNight,
    )
    drawCenterCap(canvas, cx, cy, r, palette)
    drawGlassReflection(canvas, cx, cy, r)
  }

  fun drawRpmClockDial(
    canvas: Canvas,
    spot: DialSpot,
    calendar: Calendar,
    palette: CockpitPalette,
  ) {
    val (cx, cy, r) = Triple(spot.cx, spot.cy, spot.radius)
    drawBezelAndFace(canvas, cx, cy, r, palette)
    drawRadialArc(canvas, cx, cy, r * 0.77f, 30f, 210f, r * 0.06f, palette.arcGreen)
    drawRadialArc(canvas, cx, cy, r * 0.77f, 240f, 60f, r * 0.06f, palette.arcAmber)

    drawTicksAndNumbers(
      canvas = canvas,
      cx = cx,
      cy = cy,
      r = r,
      startDeg = 0f,
      sweepDeg = 360f,
      minVal = 0f,
      maxVal = 60f,
      majorStep = 5f,
      minorDivisions = 1,
      palette = palette,
      skipZero = true,
    )
    textPaint.color = palette.tickColor
    textPaint.textSize = r * 0.175f
    textPaint.isFakeBoldText = true
    canvas.drawText("60", cx, cy - r * 0.52f + textPaint.textSize * 0.36f, textPaint)

    textPaint.textSize = r * 0.13f
    canvas.drawText("RPM / SEC", cx, cy - r * 0.22f, textPaint)

    val sec = calendar.get(Calendar.SECOND)
    val ms = calendar.get(Calendar.MILLISECOND)
    val min = calendar.get(Calendar.MINUTE)
    val secAngle = ((sec + ms / 1000f) / 60f) * 360f
    val minAngle = ((min + sec / 60f) / 60f) * 360f

    monoPaint.color = palette.accentText
    monoPaint.textSize = r * 0.16f
    canvas.drawText(String.format(Locale.US, ":%02d", sec), cx, cy + r * 0.38f, monoPaint)

    drawNeedle(
      canvas,
      cx,
      cy,
      minAngle,
      r * 0.56f,
      r * 0.14f,
      r * 0.065f,
      palette.needlePrimary,
      glow = palette.isNight,
    )
    drawNeedle(
      canvas,
      cx,
      cy,
      secAngle,
      r * 0.73f,
      r * 0.20f,
      r * 0.032f,
      palette.needleSecondary,
    )
    drawCenterCap(canvas, cx, cy, r, palette)
    drawGlassReflection(canvas, cx, cy, r)
  }

  fun drawTurnCoordinator(
    canvas: Canvas,
    spot: DialSpot,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    settings: CockpitSettings,
    palette: CockpitPalette,
  ) {
    val (cx, cy, r) = Triple(spot.cx, spot.cy, spot.radius)
    drawBezelAndFace(canvas, cx, cy, r, palette)

    textPaint.color = palette.tickColor
    textPaint.textSize = r * 0.16f
    textPaint.isFakeBoldText = true
    canvas.drawText("L", cx - r * 0.58f, cy + r * 0.16f, textPaint)
    canvas.drawText("R", cx + r * 0.58f, cy + r * 0.16f, textPaint)

    val tag = WeatherCodeMapper.aviationTag(weather?.weatherCode ?: 0)
    monoPaint.color = palette.accentText
    monoPaint.textSize = r * 0.135f
    canvas.drawText(tag, cx, cy - r * 0.36f, monoPaint)

    val bank =
      if (settings.enableMotionSensors) (telemetry.rollDeg - settings.rollZeroDeg).coerceIn(-35f, 35f)
      else 0f
    canvas.save()
    canvas.translate(cx, cy - r * 0.02f)
    canvas.rotate(bank)
    strokePaint.color = palette.needlePrimary
    strokePaint.strokeWidth = r * 0.055f
    strokePaint.strokeCap = Paint.Cap.ROUND
    canvas.drawLine(-r * 0.45f, 0f, r * 0.45f, 0f, strokePaint)
    canvas.drawLine(0f, 0f, 0f, -r * 0.16f, strokePaint)
    canvas.drawLine(-r * 0.12f, -r * 0.14f, r * 0.12f, -r * 0.14f, strokePaint)
    fillPaint.shader = null
    fillPaint.color = palette.needlePrimary
    canvas.drawCircle(0f, 0f, r * 0.09f, fillPaint)
    canvas.restore()

    val tubeRect = RectF(cx - r * 0.44f, cy + r * 0.34f, cx + r * 0.44f, cy + r * 0.52f)
    fillPaint.color = Color.rgb(228, 236, 224)
    canvas.drawRoundRect(tubeRect, r * 0.09f, r * 0.09f, fillPaint)
    strokePaint.color = palette.bezelInner
    strokePaint.strokeWidth = r * 0.02f
    canvas.drawRoundRect(tubeRect, r * 0.09f, r * 0.09f, strokePaint)
    canvas.drawLine(cx - r * 0.08f, tubeRect.top, cx - r * 0.08f, tubeRect.bottom, strokePaint)
    canvas.drawLine(cx + r * 0.08f, tubeRect.top, cx + r * 0.08f, tubeRect.bottom, strokePaint)
    val ballOffset = (bank / 35f) * r * 0.30f
    fillPaint.color = Color.rgb(24, 28, 32)
    canvas.drawCircle(cx + ballOffset, tubeRect.centerY(), r * 0.075f, fillPaint)

    textPaint.color = palette.tickColor
    textPaint.textSize = r * 0.11f
    textPaint.isFakeBoldText = false
    canvas.drawText("WX / TURN", cx, cy + r * 0.69f, textPaint)
    drawGlassReflection(canvas, cx, cy, r)
  }

  fun drawHeadingCompass(
    canvas: Canvas,
    spot: DialSpot,
    weather: WeatherData?,
    telemetry: DeviceTelemetry,
    settings: CockpitSettings,
    palette: CockpitPalette,
  ) {
    val (cx, cy, r) = Triple(spot.cx, spot.cy, spot.radius)
    drawBezelAndFace(canvas, cx, cy, r, palette)

    val heading = if (settings.enableMotionSensors) telemetry.azimuthDeg else 0f

    canvas.save()
    canvas.translate(cx, cy)
    canvas.rotate(-heading)

    val labels =
      mapOf(
        0 to "N",
        30 to "3",
        60 to "6",
        90 to "E",
        120 to "12",
        150 to "15",
        180 to "S",
        210 to "21",
        240 to "24",
        270 to "W",
        300 to "30",
        330 to "33",
      )
    for (deg in 0 until 360 step 10) {
      val rad = Math.toRadians((deg - 90f).toDouble())
      val isMajor = deg % 30 == 0
      val tIn = if (isMajor) r * 0.68f else r * 0.74f
      val tOut = r * 0.82f
      strokePaint.color = if (deg == 0) palette.arcRed else palette.tickColor
      strokePaint.strokeWidth = if (isMajor) r * 0.03f else r * 0.015f
      canvas.drawLine(
        cos(rad).toFloat() * tIn,
        sin(rad).toFloat() * tIn,
        cos(rad).toFloat() * tOut,
        sin(rad).toFloat() * tOut,
        strokePaint,
      )
      labels[deg]?.let { lbl ->
        textPaint.color = if (deg == 0) palette.arcRed else palette.tickColor
        textPaint.textSize = if (lbl.length == 1) r * 0.17f else r * 0.145f
        textPaint.isFakeBoldText = true
        val lr = r * 0.54f
        canvas.drawText(
          lbl,
          cos(rad).toFloat() * lr,
          sin(rad).toFloat() * lr + textPaint.textSize * 0.35f,
          textPaint,
        )
      }
    }

    val windDir = (weather?.windDirectionDeg ?: 315).toFloat()
    val wRad = Math.toRadians((windDir - 90f).toDouble())
    fillPaint.shader = null
    fillPaint.color = palette.needleSecondary
    canvas.drawCircle(
      cos(wRad).toFloat() * r * 0.78f,
      sin(wRad).toFloat() * r * 0.78f,
      r * 0.065f,
      fillPaint,
    )
    canvas.restore()

    strokePaint.color = palette.tickColor
    strokePaint.strokeWidth = r * 0.03f
    path.reset()
    path.moveTo(cx, cy - r * 0.32f)
    path.lineTo(cx + r * 0.06f, cy - r * 0.08f)
    path.lineTo(cx + r * 0.34f, cy + r * 0.04f)
    path.lineTo(cx + r * 0.34f, cy + r * 0.13f)
    path.lineTo(cx + r * 0.06f, cy + r * 0.06f)
    path.lineTo(cx + r * 0.05f, cy + r * 0.24f)
    path.lineTo(cx + r * 0.16f, cy + r * 0.32f)
    path.lineTo(cx - r * 0.16f, cy + r * 0.32f)
    path.lineTo(cx - r * 0.05f, cy + r * 0.24f)
    path.lineTo(cx - r * 0.06f, cy + r * 0.06f)
    path.lineTo(cx - r * 0.34f, cy + r * 0.13f)
    path.lineTo(cx - r * 0.34f, cy + r * 0.04f)
    path.lineTo(cx - r * 0.06f, cy - r * 0.08f)
    path.close()
    canvas.drawPath(path, strokePaint)

    fillPaint.color = palette.needleSecondary
    canvas.drawCircle(cx, cy - r * 0.84f, r * 0.04f, fillPaint)
    drawGlassReflection(canvas, cx, cy, r)
  }

  fun drawVsiHumidity(
    canvas: Canvas,
    spot: DialSpot,
    weather: WeatherData?,
    palette: CockpitPalette,
  ) {
    val (cx, cy, r) = Triple(spot.cx, spot.cy, spot.radius)
    drawBezelAndFace(canvas, cx, cy, r, palette)

    drawRadialArc(canvas, cx, cy, r * 0.77f, 220f, 110f, r * 0.055f, palette.arcAmber)
    drawRadialArc(canvas, cx, cy, r * 0.77f, 330f, 110f, r * 0.055f, palette.arcGreen)
    drawRadialArc(canvas, cx, cy, r * 0.77f, 80f, 60f, r * 0.055f, Color.rgb(64, 175, 255))

    drawTicksAndNumbers(
      canvas = canvas,
      cx = cx,
      cy = cy,
      r = r,
      startDeg = 220f,
      sweepDeg = 280f,
      minVal = 0f,
      maxVal = 100f,
      majorStep = 20f,
      minorDivisions = 2,
      palette = palette,
    )

    textPaint.color = palette.tickColor
    textPaint.textSize = r * 0.13f
    textPaint.isFakeBoldText = false
    canvas.drawText("HUMIDITY", cx, cy - r * 0.22f, textPaint)
    canvas.drawText("% RH", cx, cy + r * 0.30f, textPaint)

    val humidity = (weather?.humidityPercent ?: 45).coerceIn(0, 100)
    monoPaint.color = palette.accentText
    monoPaint.textSize = r * 0.20f
    monoPaint.isFakeBoldText = true
    canvas.drawText("$humidity%", cx, cy + r * 0.56f, monoPaint)

    val frac = humidity / 100f
    drawNeedle(
      canvas,
      cx,
      cy,
      220f + frac * 280f,
      r * 0.72f,
      r * 0.18f,
      r * 0.06f,
      palette.needlePrimary,
      glow = palette.isNight,
    )
    drawCenterCap(canvas, cx, cy, r, palette)
    drawGlassReflection(canvas, cx, cy, r)
  }

  fun drawMiniEngineGauge(
    canvas: Canvas,
    rect: RectF,
    label: String,
    valueText: String,
    fraction: Float,
    lowAlert: Boolean,
    palette: CockpitPalette,
  ) {
    fillPaint.shader =
      LinearGradient(
        rect.left,
        rect.top,
        rect.right,
        rect.bottom,
        palette.bezelHighlight,
        palette.bezelOuter,
        Shader.TileMode.CLAMP,
      )
    canvas.drawRoundRect(rect, rect.height() * 0.12f, rect.height() * 0.12f, fillPaint)
    fillPaint.shader = null

    val inner = RectF(rect.left + 3f, rect.top + 3f, rect.right - 3f, rect.bottom - 3f)
    fillPaint.color = palette.dialFace
    canvas.drawRoundRect(inner, rect.height() * 0.08f, rect.height() * 0.08f, fillPaint)

    val arcBox =
      RectF(
        inner.left + inner.width() * 0.12f,
        inner.top + inner.height() * 0.14f,
        inner.right - inner.width() * 0.12f,
        inner.bottom + inner.height() * 0.45f,
      )
    strokePaint.strokeWidth = inner.height() * 0.08f
    strokePaint.color = palette.arcRed
    canvas.drawArc(arcBox, 210f, 26f, false, strokePaint)
    strokePaint.color = palette.arcGreen
    canvas.drawArc(arcBox, 236f, 68f, false, strokePaint)
    strokePaint.color = palette.arcAmber
    canvas.drawArc(arcBox, 304f, 26f, false, strokePaint)

    val px = inner.centerX()
    val py = inner.bottom - inner.height() * 0.16f
    val clamped = fraction.coerceIn(0f, 1f)
    val angle = -60f + clamped * 120f
    val rad = Math.toRadians((angle - 90f).toDouble())
    val nLen = inner.height() * 0.62f
    strokePaint.color = if (lowAlert) palette.arcRed else palette.needlePrimary
    strokePaint.strokeWidth = inner.height() * 0.06f
    strokePaint.strokeCap = Paint.Cap.ROUND
    canvas.drawLine(px, py, px + cos(rad).toFloat() * nLen, py + sin(rad).toFloat() * nLen, strokePaint)

    monoPaint.color = if (lowAlert) palette.arcRed else palette.accentText
    monoPaint.textSize = inner.height() * 0.25f
    monoPaint.isFakeBoldText = true
    canvas.drawText(valueText, inner.centerX(), inner.top + inner.height() * 0.48f, monoPaint)

    textPaint.color = palette.tickColor
    textPaint.textSize = inner.height() * 0.20f
    textPaint.isFakeBoldText = true
    canvas.drawText(label, inner.centerX(), inner.bottom - inner.height() * 0.08f, textPaint)
  }

  fun drawVorDial(
    canvas: Canvas,
    spot: DialSpot,
    weather: WeatherData?,
    palette: CockpitPalette,
  ) {
    val (cx, cy, r) = Triple(spot.cx, spot.cy, spot.radius)
    drawBezelAndFace(canvas, cx, cy, r, palette)

    for (deg in 0 until 360 step 15) {
      val rad = Math.toRadians((deg - 90f).toDouble())
      val isMajor = deg % 90 == 0
      val tIn = if (isMajor) r * 0.68f else r * 0.74f
      strokePaint.color = palette.tickColor
      strokePaint.strokeWidth = if (isMajor) r * 0.03f else r * 0.015f
      canvas.drawLine(
        cx + cos(rad).toFloat() * tIn,
        cy + sin(rad).toFloat() * tIn,
        cx + cos(rad).toFloat() * r * 0.82f,
        cy + sin(rad).toFloat() * r * 0.82f,
        strokePaint,
      )
    }

    strokePaint.color = Color.argb(120, 220, 225, 230)
    strokePaint.strokeWidth = r * 0.02f
    canvas.drawLine(cx - r * 0.52f, cy, cx + r * 0.52f, cy, strokePaint)
    canvas.drawLine(cx, cy - r * 0.52f, cx, cy + r * 0.52f, strokePaint)
    fillPaint.shader = null
    fillPaint.color = palette.tickColor
    for (i in -2..2) {
      if (i != 0) canvas.drawCircle(cx + i * r * 0.16f, cy, r * 0.03f, fillPaint)
    }

    val nextHour = weather?.hourly?.getOrNull(1)
    val delta = if (nextHour != null && weather != null) nextHour.tempC - weather.temperatureC else 0.0
    val cdiOffset = (delta.toFloat() / 4f).coerceIn(-1f, 1f) * r * 0.34f

    strokePaint.color = palette.needleSecondary
    strokePaint.strokeWidth = r * 0.055f
    canvas.drawLine(cx + cdiOffset, cy - r * 0.48f, cx + cdiOffset, cy + r * 0.48f, strokePaint)

    val dayBadge = if (weather?.isDay != false) "DAY" else "NGT"
    monoPaint.color = palette.accentText
    monoPaint.textSize = r * 0.16f
    canvas.drawText(dayBadge, cx, cy - r * 0.46f, monoPaint)

    textPaint.color = palette.tickColor
    textPaint.textSize = r * 0.13f
    canvas.drawText("1H TREND", cx, cy + r * 0.62f, textPaint)
    drawGlassReflection(canvas, cx, cy, r)
  }

  fun drawQuartzChronometer(
    canvas: Canvas,
    spot: DialSpot,
    calendar: Calendar,
    settings: CockpitSettings,
    palette: CockpitPalette,
  ) {
    val (cx, cy, r) = Triple(spot.cx, spot.cy, spot.radius)
    drawBezelAndFace(canvas, cx, cy, r, palette)

    textPaint.color = palette.tickColor
    textPaint.textSize = r * 0.115f
    textPaint.isFakeBoldText = true
    canvas.drawText(
      if (settings.showStopwatchOnChrono) "FLIGHT TIMER" else "QUARTZ CHRONO",
      cx,
      cy - r * 0.44f,
      textPaint,
    )

    val lcdRect = RectF(cx - r * 0.68f, cy - r * 0.28f, cx + r * 0.68f, cy + r * 0.24f)
    fillPaint.shader = null
    fillPaint.color = palette.lcdBg
    canvas.drawRoundRect(lcdRect, r * 0.08f, r * 0.08f, fillPaint)
    strokePaint.color = palette.bezelInner
    strokePaint.strokeWidth = r * 0.025f
    canvas.drawRoundRect(lcdRect, r * 0.08f, r * 0.08f, strokePaint)

    if (settings.showStopwatchOnChrono) {
      val elapsedStr =
        WeatherCodeMapper.formatElapsedHms(settings.currentStopwatchMs(calendar.timeInMillis))
      val statusStr = if (settings.stopwatchRunning) "FLT • RUN" else "FLT • HOLD"
      monoPaint.color = palette.lcdText
      monoPaint.textSize = lcdRect.height() * 0.43f
      monoPaint.isFakeBoldText = true
      canvas.drawText(
        elapsedStr,
        lcdRect.centerX(),
        lcdRect.centerY() + monoPaint.textSize * 0.10f,
        monoPaint,
      )
      monoPaint.textSize = lcdRect.height() * 0.23f
      canvas.drawText(statusStr, lcdRect.centerX(), lcdRect.bottom - lcdRect.height() * 0.12f, monoPaint)
    } else {
      val pattern = if (settings.use24HourClock) "HH:mm:ss" else "hh:mm:ss"
      val timeStr = SimpleDateFormat(pattern, Locale.US).format(calendar.time)
      val amPm =
        if (settings.use24HourClock) "24H"
        else SimpleDateFormat("a", Locale.US).format(calendar.time)
      val dateStr = SimpleDateFormat("EEE dd MMM", Locale.US).format(calendar.time).uppercase()

      monoPaint.color = palette.lcdText
      monoPaint.textSize = lcdRect.height() * 0.44f
      monoPaint.isFakeBoldText = true
      canvas.drawText(
        timeStr,
        lcdRect.centerX(),
        lcdRect.centerY() + monoPaint.textSize * 0.10f,
        monoPaint,
      )
      monoPaint.textSize = lcdRect.height() * 0.24f
      canvas.drawText(
        "$dateStr • $amPm",
        lcdRect.centerX(),
        lcdRect.bottom - lcdRect.height() * 0.12f,
        monoPaint,
      )
    }

    val btnY = cy + r * 0.50f
    fillPaint.color = palette.arcRed
    canvas.drawCircle(cx - r * 0.32f, btnY, r * 0.075f, fillPaint)
    canvas.drawCircle(cx + r * 0.32f, btnY, r * 0.075f, fillPaint)
    fillPaint.color =
      when {
        settings.stopwatchRunning -> palette.arcGreen
        settings.currentStopwatchMs(calendar.timeInMillis) > 0L -> palette.arcAmber
        else -> palette.screwFill
      }
    canvas.drawCircle(cx, btnY + r * 0.08f, r * 0.065f, fillPaint)

    textPaint.color = palette.tickColor
    textPaint.textSize = r * 0.095f
    canvas.drawText("MODE", cx - r * 0.32f, btnY - r * 0.12f, textPaint)
    canvas.drawText("RUN/RST", cx + r * 0.32f, btnY - r * 0.12f, textPaint)
    drawGlassReflection(canvas, cx, cy, r)
  }

  fun drawHobbsMeter(
    canvas: Canvas,
    rect: RectF,
    calendar: Calendar,
    palette: CockpitPalette,
  ) {
    fillPaint.shader =
      LinearGradient(
        rect.left,
        rect.top,
        rect.right,
        rect.bottom,
        palette.bezelHighlight,
        palette.bezelOuter,
        Shader.TileMode.CLAMP,
      )
    canvas.drawRoundRect(rect, rect.height() * 0.14f, rect.height() * 0.14f, fillPaint)
    fillPaint.shader = null

    textPaint.color = palette.tickColor
    textPaint.textSize = rect.height() * 0.22f
    textPaint.isFakeBoldText = true
    canvas.drawText("HOBBS  DAY", rect.centerX(), rect.top + rect.height() * 0.28f, textPaint)

    val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR).toString().padStart(3, '0')
    val hour = calendar.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
    val digits = "$dayOfYear.$hour"

    val win =
      RectF(
        rect.left + rect.width() * 0.08f,
        rect.top + rect.height() * 0.36f,
        rect.right - rect.width() * 0.08f,
        rect.bottom - rect.height() * 0.12f,
      )
    fillPaint.color = Color.rgb(16, 20, 18)
    canvas.drawRoundRect(win, rect.height() * 0.06f, rect.height() * 0.06f, fillPaint)

    monoPaint.color = if (palette.isNight) palette.accentText else Color.rgb(240, 245, 240)
    monoPaint.textSize = win.height() * 0.72f
    monoPaint.isFakeBoldText = true
    canvas.drawText(digits, win.centerX(), win.centerY() + monoPaint.textSize * 0.34f, monoPaint)
  }

  fun drawRedPlacard(
    canvas: Canvas,
    rect: RectF,
    weather: WeatherData?,
    settings: CockpitSettings,
    palette: CockpitPalette,
  ) {
    fillPaint.shader = null
    fillPaint.color = palette.placardBg
    canvas.drawRoundRect(rect, rect.height() * 0.10f, rect.height() * 0.10f, fillPaint)
    strokePaint.color = Color.argb(215, 255, 255, 255)
    strokePaint.strokeWidth = (rect.height() * 0.05f).coerceAtLeast(1.5f)
    canvas.drawRoundRect(rect, rect.height() * 0.10f, rect.height() * 0.10f, strokePaint)

    val city = (weather?.cityName ?: settings.cityName).uppercase().take(16)
    val sunrise = extractTime(weather?.sunriseIso) ?: "06:15"
    val sunset = extractTime(weather?.sunsetIso) ?: "17:45"
    val line1 = "$city  •  ${WeatherCodeMapper.aviationTag(weather?.weatherCode ?: 0)}"
    val line2 =
      "SR $sunrise   SS $sunset   UV ${String.format(Locale.US, "%.1f", weather?.uvIndex ?: 2.0)}"

    monoPaint.color = Color.WHITE
    monoPaint.isFakeBoldText = true
    monoPaint.textSize = rect.height() * 0.30f
    canvas.drawText(line1, rect.centerX(), rect.top + rect.height() * 0.42f, monoPaint)
    monoPaint.textSize = rect.height() * 0.25f
    canvas.drawText(line2, rect.centerX(), rect.top + rect.height() * 0.78f, monoPaint)
  }

  private fun extractTime(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    val idx = iso.indexOf('T')
    return if (idx >= 0 && iso.length >= idx + 6) iso.substring(idx + 1, idx + 6) else null
  }
}
