package com.example.cockpit

import android.graphics.Color
import com.example.model.CockpitSettings
import com.example.model.LightingMode
import com.example.model.WeatherData
import java.util.Calendar

data class CockpitPalette(
  val isNight: Boolean,
  val outerVoid: Int,
  val panelTop: Int,
  val panelBottom: Int,
  val panelBorder: Int,
  val panelInnerShadow: Int,
  val labelDark: Int,
  val bezelOuter: Int,
  val bezelInner: Int,
  val dialFace: Int,
  val dialGlowTint: Int,
  val tickColor: Int,
  val accentText: Int,
  val needlePrimary: Int,
  val needleSecondary: Int,
  val arcGreen: Int,
  val arcAmber: Int,
  val arcRed: Int,
  val lcdBg: Int,
  val lcdText: Int,
  val placardBg: Int,
  val screwFill: Int,
  val screwSlot: Int,
)

object CockpitThemePalettes {
  val Day =
    CockpitPalette(
      isNight = false,
      outerVoid = Color.rgb(11, 14, 18),
      panelTop = Color.rgb(210, 215, 220),
      panelBottom = Color.rgb(176, 183, 190),
      panelBorder = Color.rgb(55, 62, 70),
      panelInnerShadow = Color.rgb(120, 128, 136),
      labelDark = Color.rgb(28, 33, 38),
      bezelOuter = Color.rgb(24, 28, 32),
      bezelInner = Color.rgb(44, 50, 56),
      dialFace = Color.rgb(16, 20, 24),
      dialGlowTint = Color.argb(0, 0, 0, 0),
      tickColor = Color.rgb(240, 244, 248),
      accentText = Color.rgb(155, 225, 175),
      needlePrimary = Color.rgb(250, 250, 252),
      needleSecondary = Color.rgb(255, 168, 38),
      arcGreen = Color.rgb(46, 204, 113),
      arcAmber = Color.rgb(243, 180, 40),
      arcRed = Color.rgb(231, 76, 60),
      lcdBg = Color.rgb(166, 178, 158),
      lcdText = Color.rgb(20, 28, 22),
      placardBg = Color.rgb(204, 38, 32),
      screwFill = Color.rgb(138, 146, 154),
      screwSlot = Color.rgb(42, 46, 52),
    )

  val NightGreen =
    CockpitPalette(
      isNight = true,
      outerVoid = Color.rgb(5, 8, 10),
      panelTop = Color.rgb(30, 38, 42),
      panelBottom = Color.rgb(20, 26, 29),
      panelBorder = Color.rgb(62, 82, 74),
      panelInnerShadow = Color.rgb(12, 16, 18),
      labelDark = Color.rgb(130, 238, 168),
      bezelOuter = Color.rgb(14, 18, 20),
      bezelInner = Color.rgb(34, 44, 40),
      dialFace = Color.rgb(9, 14, 12),
      dialGlowTint = Color.argb(38, 74, 222, 128),
      tickColor = Color.rgb(138, 246, 172),
      accentText = Color.rgb(74, 222, 128),
      needlePrimary = Color.rgb(180, 255, 204),
      needleSecondary = Color.rgb(56, 189, 248),
      arcGreen = Color.rgb(74, 222, 128),
      arcAmber = Color.rgb(250, 204, 21),
      arcRed = Color.rgb(248, 113, 113),
      lcdBg = Color.rgb(16, 40, 26),
      lcdText = Color.rgb(110, 255, 160),
      placardBg = Color.rgb(120, 28, 28),
      screwFill = Color.rgb(66, 78, 74),
      screwSlot = Color.rgb(16, 22, 20),
    )

  val NightAmber =
    CockpitPalette(
      isNight = true,
      outerVoid = Color.rgb(9, 7, 6),
      panelTop = Color.rgb(38, 34, 31),
      panelBottom = Color.rgb(24, 21, 19),
      panelBorder = Color.rgb(92, 74, 56),
      panelInnerShadow = Color.rgb(14, 12, 10),
      labelDark = Color.rgb(255, 198, 118),
      bezelOuter = Color.rgb(16, 14, 13),
      bezelInner = Color.rgb(46, 40, 35),
      dialFace = Color.rgb(14, 12, 10),
      dialGlowTint = Color.argb(38, 255, 179, 71),
      tickColor = Color.rgb(255, 212, 148),
      accentText = Color.rgb(255, 179, 71),
      needlePrimary = Color.rgb(255, 232, 188),
      needleSecondary = Color.rgb(96, 195, 255),
      arcGreen = Color.rgb(52, 211, 153),
      arcAmber = Color.rgb(255, 179, 71),
      arcRed = Color.rgb(248, 113, 113),
      lcdBg = Color.rgb(38, 26, 14),
      lcdText = Color.rgb(255, 194, 92),
      placardBg = Color.rgb(138, 30, 26),
      screwFill = Color.rgb(78, 70, 62),
      screwSlot = Color.rgb(20, 18, 16),
    )

  fun resolve(settings: CockpitSettings, weather: WeatherData?): CockpitPalette {
    if (settings.panelLightSwitchOn && settings.lightingMode == LightingMode.AUTO) {
      return NightAmber
    }
    return when (settings.lightingMode) {
      LightingMode.DAY -> Day
      LightingMode.NIGHT_GREEN -> NightGreen
      LightingMode.NIGHT_AMBER -> NightAmber
      LightingMode.AUTO -> {
        val isDay =
          weather?.isDay
            ?: run {
              val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
              hour in 6..18
            }
        if (isDay) Day else NightAmber
      }
    }
  }
}
