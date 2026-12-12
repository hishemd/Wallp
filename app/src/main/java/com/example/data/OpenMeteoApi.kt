package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class OpenMeteoForecastResponse(
  val latitude: Double,
  val longitude: Double,
  val current: CurrentWeatherDto? = null,
  val hourly: HourlyWeatherDto? = null,
  val daily: DailyWeatherDto? = null,
)

@JsonClass(generateAdapter = true)
data class CurrentWeatherDto(
  @Json(name = "temperature_2m") val temperature2m: Double = 0.0,
  @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int = 50,
  @Json(name = "apparent_temperature") val apparentTemperature: Double = 0.0,
  @Json(name = "is_day") val isDay: Int = 1,
  @Json(name = "weather_code") val weatherCode: Int = 0,
  @Json(name = "cloud_cover") val cloudCover: Int = 0,
  @Json(name = "surface_pressure") val surfacePressure: Double = 1013.25,
  @Json(name = "wind_speed_10m") val windSpeed10m: Double = 0.0,
  @Json(name = "wind_direction_10m") val windDirection10m: Int = 0,
  @Json(name = "wind_gusts_10m") val windGusts10m: Double = 0.0,
)

@JsonClass(generateAdapter = true)
data class HourlyWeatherDto(
  val time: List<String> = emptyList(),
  @Json(name = "temperature_2m") val temperature2m: List<Double> = emptyList(),
  @Json(name = "weather_code") val weatherCode: List<Int> = emptyList(),
  @Json(name = "precipitation_probability") val precipitationProbability: List<Int> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class DailyWeatherDto(
  val sunrise: List<String> = emptyList(),
  val sunset: List<String> = emptyList(),
  @Json(name = "uv_index_max") val uvIndexMax: List<Double> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GeocodingSearchResponse(
  val results: List<GeocodingResultDto>? = null,
)

@JsonClass(generateAdapter = true)
data class GeocodingResultDto(
  val name: String,
  val latitude: Double,
  val longitude: Double,
  val country: String? = null,
  val admin1: String? = null,
)

interface OpenMeteoWeatherApi {
  @GET("v1/forecast")
  suspend fun getForecast(
    @Query("latitude") latitude: Double,
    @Query("longitude") longitude: Double,
    @Query("current")
    current: String =
      "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,cloud_cover,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m",
    @Query("hourly")
    hourly: String = "temperature_2m,weather_code,precipitation_probability",
    @Query("daily")
    daily: String = "sunrise,sunset,uv_index_max",
    @Query("timezone") timezone: String = "auto",
    @Query("forecast_days") forecastDays: Int = 2,
  ): OpenMeteoForecastResponse
}

interface OpenMeteoGeocodingApi {
  @GET("v1/search")
  suspend fun searchCity(
    @Query("name") name: String,
    @Query("count") count: Int = 10,
    @Query("language") language: String = "en",
    @Query("format") format: String = "json",
  ): GeocodingSearchResponse
}
