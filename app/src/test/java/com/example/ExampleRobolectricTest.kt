package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.example.cockpit.CockpitGeometry
import com.example.cockpit.CockpitRenderer
import com.example.model.CockpitInstrument
import com.example.model.CockpitSettings
import com.example.model.DeviceTelemetry
import com.example.model.TempUnit
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherConditionKind
import com.example.model.WeatherData
import com.example.model.WindUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches AeroDeck`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("AeroDeck", appName)
  }

  @Test
  fun `cockpit geometry computes valid hit regions and renders frame`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val layout = CockpitGeometry.compute(1080f, 2200f, topInset = 80f, bottomInset = 60f)

    assertEquals(8, layout.primaryDials.size)
    assertEquals(6, layout.engineGauges.size)

    // Tapping the Attitude Indicator center should hit ATTITUDE_HORIZON
    val attitude = layout.primaryDials.first { it.instrument == CockpitInstrument.ATTITUDE_HORIZON }
    assertEquals(
      CockpitInstrument.ATTITUDE_HORIZON,
      CockpitGeometry.hitTest(attitude.cx, attitude.cy, layout),
    )

    // Tapping Quartz Chronometer center should hit QUARTZ_CHRONOMETER
    assertEquals(
      CockpitInstrument.QUARTZ_CHRONOMETER,
      CockpitGeometry.hitTest(layout.chronoDial.cx, layout.chronoDial.cy, layout),
    )

    // Verify CockpitRenderer draws without throwing on a hardware-free software Bitmap Canvas
    val bitmap = Bitmap.createBitmap(1080, 2200, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val renderer = CockpitRenderer(context)
    val sampleWeather =
      WeatherData(
        cityName = "Riyadh",
        latitude = 24.7136,
        longitude = 46.6753,
        temperatureC = 28.0,
        apparentTempC = 27.0,
        humidityPercent = 32,
        surfacePressureHpa = 1014.0,
        windSpeedKmh = 18.5,
        windDirectionDeg = 320,
        windGustsKmh = 28.0,
        precipProbPercent = 5,
        cloudCoverPercent = 10,
        uvIndex = 6.5,
        weatherCode = 0,
        isDay = true,
        sunriseIso = "2026-12-12T06:28",
        sunsetIso = "2026-12-12T17:06",
        updatedAtMillis = System.currentTimeMillis(),
      )
    renderer.render(
      canvas = canvas,
      layout = layout,
      settings = CockpitSettings(),
      weather = sampleWeather,
      telemetry = DeviceTelemetry(),
    )
    assertNotNull(bitmap)
    assertTrue(bitmap.width == 1080)
  }

  @Test
  fun `weather code and unit conversions are accurate`() {
    assertEquals(WeatherConditionKind.THUNDERSTORM, WeatherCodeMapper.classify(95))
    assertEquals(WeatherConditionKind.RAIN, WeatherCodeMapper.classify(63))
    assertEquals("77°F", WeatherCodeMapper.formatTemp(25.0, TempUnit.FAHRENHEIT))
    assertEquals("10 kts", WeatherCodeMapper.formatWind(18.52, WindUnit.KTS))
  }
}
