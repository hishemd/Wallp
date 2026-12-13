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
  val bezelHighlight: Int,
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
      outerVoid = Color.rgb(10, 13, 18),
      panelTop = Color.rgb(214, 219, 224),
      panelBottom = Color.rgb(172, 179, 186),
      panelBorder = Color.rgb(52, 60, 68),
      panelInnerShadow = Color.rgb(112, 120, 128),
      labelDark = Color.rgb(26, 31, 36),
      bezelOuter = Color.rgb(22, 26, 30),
      bezelHighlight = Color.rgb(86, 94, 104),
      bezelInner = Color.rgb(46, 52, 58),
      dialFace = Color.rgb(15, 19, 23),
      dialGlowTint = Color.argb(0, 0, 0, 0),
      tickColor = Color.rgb(242, 246, 250),
      accentText = Color.rgb(138, 230, 175),
      needlePrimary = Color.rgb(252, 252, 254),
      needleSecondary = Color.rgb(255, 168, 38),
      arcGreen = Color.rgb(46, 204, 113),
      arcAmber = Color.rgb(243, 180, 40),
      arcRed = Color.rgb(231, 76, 60),
      lcdBg = Color.rgb(168, 182, 160),
      lcdText = Color.rgb(18, 26, 20),
      placardBg = Color.rgb(204, 38, 32),
      screwFill = Color.rgb(142, 150, 158),
      screwSlot = Color.rgb(38, 42, 48),
    )

  val NightGreen =
    CockpitPalette(
      isNight = true,
      outerVoid = Color.rgb(4, 7, 9),
      panelTop = Color.rgb(28, 37, 40),
      panelBottom = Color.rgb(17, 23, 25),
      panelBorder = Color.rgb(62, 86, 76),
      panelInnerShadow = Color.rgb(10, 14, 15),
      labelDark = Color.rgb(130, 238, 168),
      bezelOuter = Color.rgb(12, 16, 18),
      bezelHighlight = Color.rgb(48, 64, 58),
      bezelInner = Color.rgb(32, 44, 40),
      dialFace = Color.rgb(8, 13, 11),
      dialGlowTint = Color.argb(44, 74, 222, 128),
      tickColor = Color.rgb(138, 246, 172),
      accentText = Color.rgb(74, 222, 128),
      needlePrimary = Color.rgb(186, 255, 208),
      needleSecondary = Color.rgb(56, 189, 248),
      arcGreen = Color.rgb(74, 222, 128),
      arcAmber = Color.rgb(250, 204, 21),
      arcRed = Color.rgb(248, 113, 113),
      lcdBg = Color.rgb(14, 38, 24),
      lcdText = Color.rgb(112, 255, 164),
      placardBg = Color.rgb(118, 26, 26),
      screwFill = Color.rgb(66, 80, 74),
      screwSlot = Color.rgb(14, 20, 18),
    )

  val NightAmber =
    CockpitPalette(
      isNight = true,
      outerVoid = Color.rgb(8, 6, 5),
      panelTop = Color.rgb(38, 33, 29),
      panelBottom = Color.rgb(22, 19, 17),
      panelBorder = Color.rgb(94, 74, 54),
      panelInnerShadow = Color.rgb(12, 10, 8),
      labelDark = Color.rgb(255, 198, 118),
      bezelOuter = Color.rgb(15, 13, 12),
      bezelHighlight = Color.rgb(66, 56, 48),
      bezelInner = Color.rgb(46, 39, 34),
      dialFace = Color.rgb(13, 11, 9),
      dialGlowTint = Color.argb(44, 255, 179, 71),
      tickColor = Color.rgb(255, 212, 148),
      accentText = Color.rgb(255, 179, 71),
      needlePrimary = Color.rgb(255, 234, 192),
      needleSecondary = Color.rgb(96, 195, 255),
      arcGreen = Color.rgb(52, 211, 153),
      arcAmber = Color.rgb(255, 179, 71),
      arcRed = Color.rgb(248, 113, 113),
      lcdBg = Color.rgb(36, 24, 12),
      lcdText = Color.rgb(255, 196, 94),
      placardBg = Color.rgb(136, 28, 24),
      screwFill = Color.rgb(80, 70, 60),
      screwSlot = Color.rgb(18, 16, 14),
    )

  val NightBlue =
    CockpitPalette(
      isNight = true,
      outerVoid = Color.rgb(5, 9, 14),
      panelTop = Color.rgb(28, 39, 52),
      panelBottom = Color.rgb(16, 23, 32),
      panelBorder = Color.rgb(68, 96, 124),
      panelInnerShadow = Color.rgb(10, 15, 22),
      labelDark = Color.rgb(164, 218, 252),
      bezelOuter = Color.rgb(12, 17, 24),
      bezelHighlight = Color.rgb(54, 76, 98),
      bezelInner = Color.rgb(32, 46, 62),
      dialFace = Color.rgb(8, 13, 20),
      dialGlowTint = Color.argb(44, 56, 189, 248),
      tickColor = Color.rgb(206, 234, 255),
      accentText = Color.rgb(56, 189, 248),
      needlePrimary = Color.rgb(236, 248, 255),
      needleSecondary = Color.rgb(255, 184, 76),
      arcGreen = Color.rgb(52, 211, 153),
      arcAmber = Color.rgb(251, 191, 36),
      arcRed = Color.rgb(248, 113, 113),
      lcdBg = Color.rgb(14, 28, 44),
      lcdText = Color.rgb(112, 216, 255),
      placardBg = Color.rgb(128, 28, 34),
      screwFill = Color.rgb(66, 84, 102),
      screwSlot = Color.rgb(14, 20, 28),
    )

  fun resolve(settings: CockpitSettings, weather: WeatherData?): CockpitPalette {
    if (settings.panelLightSwitchOn && settings.lightingMode == LightingMode.AUTO) {
      return NightAmber
    }
    return when (settings.lightingMode) {
      LightingMode.DAY -> Day
      LightingMode.NIGHT_GREEN -> NightGreen
      LightingMode.NIGHT_AMBER -> NightAmber
      LightingMode.NIGHT_BLUE -> NightBlue
      LightingMode.AUTO -> {
        val isDay =
          weather?.isDay
            ?: run {
              val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
              hour in 6..18
            }
        if (isDay) Day else NightBlue
      }
    }
  }
}
