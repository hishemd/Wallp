package com.example

import com.example.model.TempUnit
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherConditionKind
import com.example.model.WindUnit
import org.junit.Assert.assertEquals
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
    assertEquals("29.92", String.format(java.util.Locale.US, "%.2f", WeatherCodeMapper.hpaToInHg(1013.25)))
  }
}
