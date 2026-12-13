package com.example.model

import com.squareup.moshi.JsonClass
import java.util.Locale

enum class LightingMode {
  AUTO,
  DAY,
  NIGHT_GREEN,
  NIGHT_AMBER,
  NIGHT_BLUE,
}

enum class TempUnit {
  CELSIUS,
  FAHRENHEIT,
}

enum class WindUnit {
  KMH,
  KTS,
  MPH,
}

enum class WeatherConditionKind {
  CLEAR,
  PARTLY_CLOUDY,
  CLOUDY,
  FOG,
  RAIN,
  SNOW,
  THUNDERSTORM,
}

enum class AvionicsAccent {
  AIRBUS_CLASSIC,
  EMERALD_HUD,
  SOLAR_AMBER,
  CYBER_CYAN,
  CRIMSON_TAC,
}

enum class FcuDisplayMode {
  FLIGHT_WX,
  COMPASS_ENV,
  TELEMETRY,
}

enum class NdRangeMode(val innerLabel: String, val outerLabel: String) {
  NM_20("10", "20"),
  NM_40("20", "40"),
  NM_80("40", "80"),
  NM_160("80", "160"),
}

enum class PressureUnit {
  HPA,
  INHG,
}

enum class CoordFormat {
  DMS,
  DECIMAL,
  AVIATION_FIX,
}

enum class RadarSweepSpeed(val cycleMs: Long) {
  OFF(0L),
  SLOW(7000L),
  NORMAL(4000L),
  FAST(2000L),
}

enum class WallpaperFpsMode(val frameDelayMs: Long) {
  ECO_10(100L),
  SMOOTH_20(50L),
  ULTRA_30(33L),
}

enum class WeatherRefreshInterval(val intervalMs: Long) {
  MIN_15(15 * 60_000L),
  MIN_30(30 * 60_000L),
  HOUR_1(60 * 60_000L),
  HOUR_3(180 * 60_000L),
}

enum class FplnBottomMode {
  SUN_BATTERY,
  WIND_DEWPOINT,
  AIRSPACE_METAR,
}

enum class CockpitPreset {
  AIRBUS_DAY,
  NVG_STEALTH,
  AMBER_NIGHT,
  CYBER_RADAR,
}

data class CockpitSettings(
  val tailSign: String = "A320",
  val cityName: String = "Riyadh",
  val latitude: Double = 24.7136,
  val longitude: Double = 46.6753,
  val useGps: Boolean = true,
  val lightingMode: LightingMode = LightingMode.AUTO,
  val avionicsAccent: AvionicsAccent = AvionicsAccent.AIRBUS_CLASSIC,
  val fcuDisplayMode: FcuDisplayMode = FcuDisplayMode.FLIGHT_WX,
  val ndRangeMode: NdRangeMode = NdRangeMode.NM_80,
  val compassHeadingUp: Boolean = true,
  val tempUnit: TempUnit = TempUnit.CELSIUS,
  val windUnit: WindUnit = WindUnit.KTS,
  val pressureUnit: PressureUnit = PressureUnit.HPA,
  val coordFormat: CoordFormat = CoordFormat.DMS,
  val radarSweepSpeed: RadarSweepSpeed = RadarSweepSpeed.NORMAL,
  val wallpaperFpsMode: WallpaperFpsMode = WallpaperFpsMode.SMOOTH_20,
  val weatherRefreshInterval: WeatherRefreshInterval = WeatherRefreshInterval.MIN_30,
  val fplnBottomMode: FplnBottomMode = FplnBottomMode.SUN_BATTERY,
  val use24HourClock: Boolean = true,
  val showClockSeconds: Boolean = true,
  val enableMotionSensors: Boolean = true,
  val enableParallax: Boolean = true,
  val parallaxIntensity: Float = 1.0f,
  val enableGlassGlare: Boolean = true,
  val enableScanlines: Boolean = true,
  val enableWeatherEffects: Boolean = true,
  val enableHardwareLeds: Boolean = true,
  val vignetteStrength: Float = 0.55f,
  val displayBrightness: Float = 1.0f,
  val panelLightSwitchOn: Boolean = false,
  val pitchZeroDeg: Float = 0f,
  val rollZeroDeg: Float = 0f,
  val stopwatchRunning: Boolean = false,
  val stopwatchStartEpochMs: Long = 0L,
  val stopwatchAccumulatedMs: Long = 0L,
  val showStopwatchOnChrono: Boolean = false,
) {
  fun currentStopwatchMs(nowMs: Long = System.currentTimeMillis()): Long {
    val active =
      if (stopwatchRunning && stopwatchStartEpochMs > 0L) (nowMs - stopwatchStartEpochMs).coerceAtLeast(0L)
      else 0L
    return (stopwatchAccumulatedMs + active).coerceAtLeast(0L)
  }
}

@JsonClass(generateAdapter = true)
data class HourlyWeatherItem(
  val timeIso: String,
  val tempC: Double,
  val weatherCode: Int,
  val precipProb: Int,
)

@JsonClass(generateAdapter = true)
data class WeatherData(
  val cityName: String,
  val latitude: Double,
  val longitude: Double,
  val temperatureC: Double,
  val apparentTempC: Double,
  val humidityPercent: Int,
  val surfacePressureHpa: Double,
  val windSpeedKmh: Double,
  val windDirectionDeg: Int,
  val windGustsKmh: Double,
  val precipProbPercent: Int,
  val cloudCoverPercent: Int,
  val uvIndex: Double,
  val weatherCode: Int,
  val isDay: Boolean,
  val sunriseIso: String,
  val sunsetIso: String,
  val updatedAtMillis: Long,
  val hourly: List<HourlyWeatherItem> = emptyList(),
)

data class CitySearchResult(
  val name: String,
  val country: String,
  val admin1: String?,
  val latitude: Double,
  val longitude: Double,
) {
  val displayName: String
    get() = listOfNotNull(name, admin1?.takeIf { it.isNotBlank() }, country.takeIf { it.isNotBlank() }).joinToString(", ")
}

data class DeviceTelemetry(
  val batteryPercent: Int = 85,
  val isCharging: Boolean = false,
  val pitchDeg: Float = 0f,
  val rollDeg: Float = 0f,
  val azimuthDeg: Float = 0f,
  val isOnline: Boolean = true,
)

enum class CockpitInstrument {
  MANIFOLD_PRESSURE,
  AIRSPEED_WIND,
  ATTITUDE_HORIZON,
  ALTIMETER_TEMP,
  ROTOR_RPM,
  TURN_COORDINATOR,
  HEADING_COMPASS,
  VSI_HUMIDITY,
  FUEL_BATTERY,
  FUEL_PRESS_PRECIP,
  CYL_TEMP_FEELS,
  OIL_PRESS_GUSTS,
  OIL_TEMP_UV,
  AMP_CHARGING,
  VOR_FORECAST,
  QUARTZ_CHRONOMETER,
  HOBBS_METER,
  RED_PLACARD,
  LIGHT_SWITCH,
  SYNC_KNOB,
  GYRO_SWITCH,
}

object WeatherCodeMapper {
  fun classify(code: Int): WeatherConditionKind =
    when (code) {
      0, 1 -> WeatherConditionKind.CLEAR
      2 -> WeatherConditionKind.PARTLY_CLOUDY
      3 -> WeatherConditionKind.CLOUDY
      45, 48 -> WeatherConditionKind.FOG
      51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherConditionKind.RAIN
      71, 73, 75, 77, 85, 86 -> WeatherConditionKind.SNOW
      95, 96, 99 -> WeatherConditionKind.THUNDERSTORM
      else -> WeatherConditionKind.PARTLY_CLOUDY
    }

  fun aviationTag(code: Int): String =
    when (classify(code)) {
      WeatherConditionKind.CLEAR -> "SKC / CLEAR"
      WeatherConditionKind.PARTLY_CLOUDY -> "SCT CLOUDS"
      WeatherConditionKind.CLOUDY -> "OVC CLOUDY"
      WeatherConditionKind.FOG -> "BR / FOG"
      WeatherConditionKind.RAIN -> "RA / RAIN"
      WeatherConditionKind.SNOW -> "SN / SNOW"
      WeatherConditionKind.THUNDERSTORM -> "TS / STORM"
    }

  fun readableLabel(code: Int, isArabic: Boolean): String =
    when (classify(code)) {
      WeatherConditionKind.CLEAR -> if (isArabic) "سماء صافية" else "Clear Sky"
      WeatherConditionKind.PARTLY_CLOUDY -> if (isArabic) "غائم جزئياً" else "Partly Cloudy"
      WeatherConditionKind.CLOUDY -> if (isArabic) "غائم" else "Overcast"
      WeatherConditionKind.FOG -> if (isArabic) "ضباب" else "Fog / Mist"
      WeatherConditionKind.RAIN -> if (isArabic) "أمطار" else "Rain"
      WeatherConditionKind.SNOW -> if (isArabic) "ثلوج" else "Snow"
      WeatherConditionKind.THUNDERSTORM -> if (isArabic) "عاصفة رعدية" else "Thunderstorm"
    }

  fun cardinalDirection(deg: Int): String {
    val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val idx = (((deg % 360) + 360) % 360 + 22) / 45 % 8
    return dirs[idx]
  }

  fun buildMetarString(weather: WeatherData): String {
    val station = weather.cityName.uppercase().filter { it.isLetter() }.take(4).padEnd(4, 'X')
    val dir = weather.windDirectionDeg.toString().padStart(3, '0')
    val kts = Math.round(weather.windSpeedKmh * 0.539957).toString().padStart(2, '0')
    val gusts = Math.round(weather.windGustsKmh * 0.539957)
    val windPart = if (gusts > kts.toInt() + 4) "${dir}${kts}G${gusts}KT" else "${dir}${kts}KT"
    val wxPart =
      when (classify(weather.weatherCode)) {
        WeatherConditionKind.CLEAR -> "CAVOK"
        WeatherConditionKind.PARTLY_CLOUDY -> "SCT035"
        WeatherConditionKind.CLOUDY -> "OVC020"
        WeatherConditionKind.FOG -> "BR"
        WeatherConditionKind.RAIN -> "-RA"
        WeatherConditionKind.SNOW -> "-SN"
        WeatherConditionKind.THUNDERSTORM -> "TSRA"
      }
    val t = formatMetarTemp(weather.temperatureC)
    val dew = formatMetarTemp(weather.temperatureC - ((100 - weather.humidityPercent) / 5.0))
    val qnh = "Q${weather.surfacePressureHpa.toInt()}"
    return "METAR $station $windPart $wxPart $t/$dew $qnh"
  }

  private fun formatMetarTemp(tempC: Double): String {
    val rounded = Math.round(tempC).toInt()
    return if (rounded < 0) "M${(-rounded).toString().padStart(2, '0')}"
    else rounded.toString().padStart(2, '0')
  }

  fun formatTemp(tempC: Double, unit: TempUnit): String =
    when (unit) {
      TempUnit.CELSIUS -> "${Math.round(tempC)}°C"
      TempUnit.FAHRENHEIT -> "${Math.round(tempC * 9.0 / 5.0 + 32.0)}°F"
    }

  fun convertTempValue(tempC: Double, unit: TempUnit): Double =
    when (unit) {
      TempUnit.CELSIUS -> tempC
      TempUnit.FAHRENHEIT -> tempC * 9.0 / 5.0 + 32.0
    }

  fun formatWind(kmh: Double, unit: WindUnit): String =
    when (unit) {
      WindUnit.KMH -> "${Math.round(kmh)} km/h"
      WindUnit.KTS -> "${Math.round(kmh * 0.539957)} kts"
      WindUnit.MPH -> "${Math.round(kmh * 0.621371)} mph"
    }

  fun convertWindValue(kmh: Double, unit: WindUnit): Double =
    when (unit) {
      WindUnit.KMH -> kmh
      WindUnit.KTS -> kmh * 0.539957
      WindUnit.MPH -> kmh * 0.621371
    }

  fun hpaToInHg(hpa: Double): Double = hpa * 0.02953

  fun formatPressure(hpa: Double, unit: PressureUnit): String =
    when (unit) {
      PressureUnit.HPA -> "${Math.round(hpa)} hPa"
      PressureUnit.INHG -> String.format(Locale.US, "%.2f inHg", hpaToInHg(hpa))
    }

  fun formatPressureShort(hpa: Double, unit: PressureUnit): String =
    when (unit) {
      PressureUnit.HPA -> "${Math.round(hpa)}"
      PressureUnit.INHG -> String.format(Locale.US, "%.2f", hpaToInHg(hpa))
    }

  fun formatElapsedHms(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
  }
}
