package com.example

import com.example.model.AvionicsAccent
import com.example.model.CockpitSettings
import com.example.model.FcuDisplayMode
import com.example.model.NdRangeMode
import com.example.model.TempUnit
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherConditionKind
import com.example.model.WeatherData
import com.example.model.WindUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun weather_code_and_unit_conversions_are_accurate() {
    assertEquals(WeatherConditionKind.THUNDERSTORM, WeatherCodeMapper.classify(95))
    assertEquals(WeatherConditionKind.RAIN, WeatherCodeMapper.classify(63))
    assertEquals(WeatherConditionKind.CLEAR, WeatherCodeMapper.classify(0))
    assertEquals("77°F", WeatherCodeMapper.formatTemp(25.0, TempUnit.FAHRENHEIT))
    assertEquals("25°C", WeatherCodeMapper.formatTemp(25.0, TempUnit.CELSIUS))
    assertEquals("10 kts", WeatherCodeMapper.formatWind(18.52, WindUnit.KTS))
    assertEquals("NW", WeatherCodeMapper.cardinalDirection(315))
    assertEquals("N", WeatherCodeMapper.cardinalDirection(359))
    assertEquals("E", WeatherCodeMapper.cardinalDirection(90))
    assertEquals("01:02:05", WeatherCodeMapper.formatElapsedHms(3_725_000L))
  }

  @Test
  fun metar_and_stopwatch_calculations_work() {
    val weather =
      WeatherData(
        cityName = "Riyadh",
        latitude = 24.71,
        longitude = 46.67,
        temperatureC = 28.0,
        apparentTempC = 27.0,
        humidityPercent = 30,
        surfacePressureHpa = 1014.0,
        windSpeedKmh = 18.52,
        windDirectionDeg = 320,
        windGustsKmh = 20.0,
        precipProbPercent = 0,
        cloudCoverPercent = 5,
        uvIndex = 6.0,
        weatherCode = 0,
        isDay = true,
        sunriseIso = "2026-12-13T06:28",
        sunsetIso = "2026-12-13T17:06",
        updatedAtMillis = 1000L,
      )
    val metar = WeatherCodeMapper.buildMetarString(weather)
    assertTrue(metar.startsWith("METAR RIYA 32010KT CAVOK"))
    assertTrue(metar.endsWith("Q1014"))

    val settings =
      CockpitSettings(
        stopwatchRunning = true,
        stopwatchStartEpochMs = 10_000L,
        stopwatchAccumulatedMs = 5_000L,
      )
    assertEquals(15_000L, settings.currentStopwatchMs(20_000L))
    assertEquals(AvionicsAccent.AIRBUS_CLASSIC, settings.avionicsAccent)
    assertEquals(FcuDisplayMode.FLIGHT_WX, settings.fcuDisplayMode)
    assertEquals(NdRangeMode.NM_80, settings.ndRangeMode)
    assertTrue(settings.compassHeadingUp)
  }
}
