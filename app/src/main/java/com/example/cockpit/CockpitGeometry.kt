package com.example.cockpit

import android.graphics.RectF
import com.example.model.CockpitInstrument
import kotlin.math.min

data class CockpitLayout(
  val width: Float,
  val height: Float,
  val imageRect: RectF,
  val fcuSpdRect: RectF,
  val fcuHdgRect: RectF,
  val fcuAltRect: RectF,
  val fcuVsRect: RectF,
  val pfdRect: RectF,
  val ndRect: RectF,
  val ecamEngRect: RectF,
  val ecamSysRect: RectF,
  val weatherRect: RectF,
  val positionRect: RectF,
  val fplnRect: RectF,
  val apButtonsRect: RectF,
  val fdButtonRect: RectF,
  val gearFlapsRect: RectF,
)

object CockpitGeometry {
  private const val IMG_ASPECT = 1844f / 853f

  fun compute(
    width: Float,
    height: Float,
    topInset: Float = 0f,
    bottomInset: Float = 0f,
  ): CockpitLayout {
    val safeTop = topInset * 0.35f
    val safeBottom = height - bottomInset * 0.35f
    val availW = width.coerceAtLeast(180f)
    val availH = (safeBottom - safeTop).coerceAtLeast(240f)

    // Fit full cockpit image cleanly without cutting off any gauges
    val drawW: Float
    val drawH: Float
    if (availW * IMG_ASPECT <= availH) {
      drawW = availW
      drawH = availW * IMG_ASPECT
    } else {
      drawH = availH
      drawW = availH / IMG_ASPECT
    }

    val left = (width - drawW) / 2f
    val top = safeTop + (availH - drawH) / 2f
    val imageRect = RectF(left, top, left + drawW, top + drawH)

    fun box(l: Float, t: Float, r: Float, b: Float): RectF =
      RectF(left + l * drawW, top + t * drawH, left + r * drawW, top + b * drawH)

    return CockpitLayout(
      width = width,
      height = height,
      imageRect = imageRect,
      // Top FCU amber 7-segment display windows
      fcuSpdRect = box(0.052f, 0.095f, 0.194f, 0.125f),
      fcuHdgRect = box(0.246f, 0.095f, 0.384f, 0.125f),
      fcuAltRect = box(0.425f, 0.095f, 0.600f, 0.125f),
      fcuVsRect = box(0.646f, 0.095f, 0.784f, 0.125f),
      // Main EFIS displays
      pfdRect = box(0.036f, 0.264f, 0.474f, 0.453f),
      ndRect = box(0.531f, 0.264f, 0.968f, 0.453f),
      // Middle ECAM displays
      ecamEngRect = box(0.038f, 0.480f, 0.470f, 0.662f),
      ecamSysRect = box(0.532f, 0.480f, 0.968f, 0.662f),
      // Weather & Position displays
      weatherRect = box(0.048f, 0.688f, 0.468f, 0.802f),
      positionRect = box(0.553f, 0.688f, 0.950f, 0.802f),
      // Bottom-left F-PLN MCDU display
      fplnRect = box(0.032f, 0.830f, 0.346f, 0.960f),
      // Interactive hardware controls
      apButtonsRect = box(0.820f, 0.068f, 0.965f, 0.165f),
      fdButtonRect = box(0.415f, 0.185f, 0.585f, 0.240f),
      gearFlapsRect = box(0.380f, 0.825f, 0.970f, 0.985f),
    )
  }

  fun hitTest(x: Float, y: Float, layout: CockpitLayout): CockpitInstrument? {
    return when {
      layout.pfdRect.contains(x, y) -> CockpitInstrument.ATTITUDE_HORIZON
      layout.ndRect.contains(x, y) -> CockpitInstrument.HEADING_COMPASS
      layout.ecamEngRect.contains(x, y) -> CockpitInstrument.FUEL_BATTERY
      layout.ecamSysRect.contains(x, y) -> CockpitInstrument.MANIFOLD_PRESSURE
      layout.weatherRect.contains(x, y) -> CockpitInstrument.TURN_COORDINATOR
      layout.positionRect.contains(x, y) -> CockpitInstrument.QUARTZ_CHRONOMETER
      layout.fplnRect.contains(x, y) -> CockpitInstrument.VOR_FORECAST
      layout.fcuSpdRect.contains(x, y) -> CockpitInstrument.AIRSPEED_WIND
      layout.fcuHdgRect.contains(x, y) -> CockpitInstrument.HEADING_COMPASS
      layout.fcuAltRect.contains(x, y) -> CockpitInstrument.ALTIMETER_TEMP
      layout.fcuVsRect.contains(x, y) -> CockpitInstrument.VSI_HUMIDITY
      layout.apButtonsRect.contains(x, y) -> CockpitInstrument.GYRO_SWITCH
      layout.fdButtonRect.contains(x, y) -> CockpitInstrument.LIGHT_SWITCH
      layout.gearFlapsRect.contains(x, y) -> CockpitInstrument.SYNC_KNOB
      else -> null
    }
  }
}
