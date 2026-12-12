package com.example.cockpit

import android.graphics.PointF
import android.graphics.RectF
import com.example.model.CockpitInstrument
import kotlin.math.hypot
import kotlin.math.min

data class DialSpot(
  val instrument: CockpitInstrument,
  val cx: Float,
  val cy: Float,
  val radius: Float,
)

data class RectSpot(
  val instrument: CockpitInstrument,
  val rect: RectF,
)

data class CockpitLayout(
  val width: Float,
  val height: Float,
  val panelRect: RectF,
  val topBannerRect: RectF,
  val bottomBannerRect: RectF,
  val tailPlateRect: RectF,
  val warningLedLeft: PointF,
  val dimmerLeft: PointF,
  val dimmerRight: PointF,
  val annunciators: List<PointF>,
  val warningLedRight: PointF,
  val ledRadius: Float,
  val primaryDials: List<DialSpot>,
  val engineGauges: List<RectSpot>,
  val placardRect: RectSpot,
  val vorDial: DialSpot,
  val chronoDial: DialSpot,
  val lightSwitchRect: RectSpot,
  val hobbsRect: RectSpot,
  val ignitionCenter: PointF,
  val fuelKnobCenter: PointF,
  val consoleYTop: Float,
)

object CockpitGeometry {

  fun compute(
    width: Float,
    height: Float,
    topInset: Float = 0f,
    bottomInset: Float = 0f,
  ): CockpitLayout {
    val safeTop = topInset + height * 0.02f
    val safeBottom = height - bottomInset - height * 0.02f
    val availH = (safeBottom - safeTop).coerceAtLeast(200f)
    val availW = (width * 0.96f).coerceAtLeast(180f)

    // Target panel aspect ratio ~ 1 : 1.24 (classic N300CK cockpit panel proportions)
    val targetAspect = 1.24f
    val maxPanelH = availH * 0.84f
    val panelW: Float
    val panelH: Float
    if (availW * targetAspect <= maxPanelH) {
      panelW = availW
      panelH = availW * targetAspect
    } else {
      panelH = maxPanelH
      panelW = panelH / targetAspect
    }

    val panelLeft = (width - panelW) / 2f
    val panelTop = safeTop + (availH - panelH) * 0.46f
    val panelRect = RectF(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH)

    val bannerW = panelW
    val bannerH = min(availH * 0.068f, panelH * 0.095f).coerceAtLeast(24f)
    val topBannerRect =
      RectF(
        panelLeft,
        (panelTop - bannerH - panelH * 0.015f).coerceAtLeast(topInset + 4f),
        panelLeft + bannerW,
        (panelTop - panelH * 0.015f).coerceAtLeast(topInset + bannerH + 4f),
      )
    val bottomBannerRect =
      RectF(
        panelLeft,
        panelRect.bottom + panelH * 0.015f,
        panelLeft + bannerW,
        (panelRect.bottom + panelH * 0.015f + bannerH).coerceAtMost(height - bottomInset - 4f),
      )

    // Header row inside panel
    val headerY = panelTop + panelH * 0.055f
    val tailPlateRect =
      RectF(
        panelLeft + panelW * 0.055f,
        headerY - panelH * 0.021f,
        panelLeft + panelW * 0.255f,
        headerY + panelH * 0.018f,
      )
    val ledRadius = panelW * 0.021f
    val warningLedLeft = PointF(panelLeft + panelW * 0.295f, headerY)
    val dimmerLeft = PointF(panelLeft + panelW * 0.365f, headerY)
    val dimmerRight = PointF(panelLeft + panelW * 0.445f, headerY)
    val annunciators =
      (0 until 5).map { idx ->
        PointF(panelLeft + panelW * (0.535f + idx * 0.072f), headerY)
      }
    val warningLedRight = PointF(panelLeft + panelW * 0.905f, headerY)

    // 2x4 Primary Flight Instruments
    val dialRadius = panelW * 0.104f
    val colXs = listOf(0.155f, 0.385f, 0.615f, 0.845f).map { panelLeft + panelW * it }
    val row1Y = panelTop + panelH * 0.195f
    val row2Y = panelTop + panelH * 0.398f

    val row1Instruments =
      listOf(
        CockpitInstrument.MANIFOLD_PRESSURE,
        CockpitInstrument.AIRSPEED_WIND,
        CockpitInstrument.ATTITUDE_HORIZON,
        CockpitInstrument.ALTIMETER_TEMP,
      )
    val row2Instruments =
      listOf(
        CockpitInstrument.ROTOR_RPM,
        CockpitInstrument.TURN_COORDINATOR,
        CockpitInstrument.HEADING_COMPASS,
        CockpitInstrument.VSI_HUMIDITY,
      )

    val primaryDials =
      row1Instruments.mapIndexed { i, inst -> DialSpot(inst, colXs[i], row1Y, dialRadius) } +
        row2Instruments.mapIndexed { i, inst -> DialSpot(inst, colXs[i], row2Y, dialRadius) }

    // Engine strip (left 48% of panel, 2 rows x 3 cols)
    val stripLeft = panelLeft + panelW * 0.055f
    val stripGapX = panelW * 0.016f
    val gaugeW = panelW * 0.132f
    val gaugeH = panelH * 0.060f
    val stripRow1Y = panelTop + panelH * 0.535f
    val stripRow2Y = panelTop + panelH * 0.625f

    val engineTypes =
      listOf(
        CockpitInstrument.FUEL_BATTERY,
        CockpitInstrument.FUEL_PRESS_PRECIP,
        CockpitInstrument.CYL_TEMP_FEELS,
        CockpitInstrument.OIL_PRESS_GUSTS,
        CockpitInstrument.OIL_TEMP_UV,
        CockpitInstrument.AMP_CHARGING,
      )
    val engineGauges =
      engineTypes.mapIndexed { idx, inst ->
        val row = idx / 3
        val col = idx % 3
        val gx = stripLeft + col * (gaugeW + stripGapX)
        val gy = if (row == 0) stripRow1Y else stripRow2Y
        RectSpot(inst, RectF(gx, gy, gx + gaugeW, gy + gaugeH))
      }

    // Red operational placard below engine gauges
    val placardRect =
      RectSpot(
        CockpitInstrument.RED_PLACARD,
        RectF(
          stripLeft,
          panelTop + panelH * 0.706f,
          stripLeft + 3 * gaugeW + 2 * stripGapX,
          panelTop + panelH * 0.770f,
        ),
      )

    // VOR & Quartz Chronometer (right half of mid section)
    val midRightRadius = panelW * 0.097f
    val vorDial =
      DialSpot(
        CockpitInstrument.VOR_FORECAST,
        panelLeft + panelW * 0.625f,
        panelTop + panelH * 0.618f,
        midRightRadius,
      )
    val chronoDial =
      DialSpot(
        CockpitInstrument.QUARTZ_CHRONOMETER,
        panelLeft + panelW * 0.855f,
        panelTop + panelH * 0.618f,
        midRightRadius,
      )

    // Bottom console
    val consoleYTop = panelTop + panelH * 0.785f
    val lightSwitchRect =
      RectSpot(
        CockpitInstrument.LIGHT_SWITCH,
        RectF(
          panelLeft + panelW * 0.055f,
          panelTop + panelH * 0.840f,
          panelLeft + panelW * 0.255f,
          panelTop + panelH * 0.922f,
        ),
      )
    val hobbsRect =
      RectSpot(
        CockpitInstrument.HOBBS_METER,
        RectF(
          panelLeft + panelW * 0.680f,
          panelTop + panelH * 0.768f,
          panelLeft + panelW * 0.855f,
          panelTop + panelH * 0.828f,
        ),
      )
    val ignitionCenter = PointF(panelLeft + panelW * 0.785f, panelTop + panelH * 0.900f)
    val fuelKnobCenter = PointF(panelLeft + panelW * 0.920f, panelTop + panelH * 0.915f)

    return CockpitLayout(
      width = width,
      height = height,
      panelRect = panelRect,
      topBannerRect = topBannerRect,
      bottomBannerRect = bottomBannerRect,
      tailPlateRect = tailPlateRect,
      warningLedLeft = warningLedLeft,
      dimmerLeft = dimmerLeft,
      dimmerRight = dimmerRight,
      annunciators = annunciators,
      warningLedRight = warningLedRight,
      ledRadius = ledRadius,
      primaryDials = primaryDials,
      engineGauges = engineGauges,
      placardRect = placardRect,
      vorDial = vorDial,
      chronoDial = chronoDial,
      lightSwitchRect = lightSwitchRect,
      hobbsRect = hobbsRect,
      ignitionCenter = ignitionCenter,
      fuelKnobCenter = fuelKnobCenter,
      consoleYTop = consoleYTop,
    )
  }

  fun hitTest(x: Float, y: Float, layout: CockpitLayout): CockpitInstrument? {
    for (dial in layout.primaryDials) {
      if (hypot(x - dial.cx, y - dial.cy) <= dial.radius * 1.15f) {
        return dial.instrument
      }
    }
    if (hypot(x - layout.vorDial.cx, y - layout.vorDial.cy) <= layout.vorDial.radius * 1.15f) {
      return layout.vorDial.instrument
    }
    if (
      hypot(x - layout.chronoDial.cx, y - layout.chronoDial.cy) <= layout.chronoDial.radius * 1.15f
    ) {
      return layout.chronoDial.instrument
    }
    for (g in layout.engineGauges) {
      if (g.rect.contains(x, y)) return g.instrument
    }
    if (layout.placardRect.rect.contains(x, y)) return layout.placardRect.instrument
    if (layout.hobbsRect.rect.contains(x, y)) return layout.hobbsRect.instrument
    if (layout.lightSwitchRect.rect.contains(x, y)) return layout.lightSwitchRect.instrument
    // Also allow tapping dimmer knobs to toggle lighting
    val dimmerTapR = layout.panelRect.width() * 0.055f
    if (
      hypot(x - layout.dimmerLeft.x, y - layout.dimmerLeft.y) <= dimmerTapR ||
        hypot(x - layout.dimmerRight.x, y - layout.dimmerRight.y) <= dimmerTapR
    ) {
      return CockpitInstrument.LIGHT_SWITCH
    }
    return null
  }
}
