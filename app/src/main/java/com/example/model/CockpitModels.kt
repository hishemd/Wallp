package com.example.model

import com.squareup.moshi.JsonClass

enum class LightingMode {
  AUTO,
  DAY,
  NIGHT_GREEN,
  NIGHT_AMBER,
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

data class CockpitSettings(
  val tailSign: String = "N300CK",
  val cityName: String = "Riyadh",
  val latitude: Double = 24.7136,
  val longitude: Double = 46.6753,
  val useGps: Boolean = true,
  val lightingMode: LightingMode = LightingMode.AUTO,
  val tempUnit: TempUnit = TempUnit.CELSIUS,
  val windUnit: WindUnit = WindUnit.KTS,
  val use24HourClock: Boolean = true,
  val enableMotionSensors: Boolean = true,
  val panelLightSwitchOn: Boolean = false,
)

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
  val stopwatchElapsedSec: Long = 0L,
  val stopwatchRunning: Boolean = false,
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
}
