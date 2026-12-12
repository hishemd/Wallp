package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.CitySearchResult
import com.example.model.HourlyWeatherItem
import com.example.model.WeatherData
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class WeatherRepository(
  private val context: Context,
  private val preferencesRepository: CockpitPreferencesRepository,
) {
  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

  private val okHttp =
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .build()

  private val weatherApi: OpenMeteoWeatherApi =
    Retrofit.Builder()
      .baseUrl("https://api.open-meteo.com/")
      .client(okHttp)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(OpenMeteoWeatherApi::class.java)

  private val geocodingApi: OpenMeteoGeocodingApi =
    Retrofit.Builder()
      .baseUrl("https://geocoding-api.open-meteo.com/")
      .client(okHttp)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(OpenMeteoGeocodingApi::class.java)

  fun hasCoarseLocationPermission(): Boolean {
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED ||
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION,
      ) == PackageManager.PERMISSION_GRANTED
  }

  @SuppressLint("MissingPermission")
  suspend fun resolveDeviceCoordinates(): Pair<Double, Double>? =
    withContext(Dispatchers.IO) {
      if (!hasCoarseLocationPermission()) return@withContext null
      val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        ?: return@withContext null
      val providers =
        listOf(
          LocationManager.NETWORK_PROVIDER,
          LocationManager.GPS_PROVIDER,
          LocationManager.PASSIVE_PROVIDER,
        )
      var best: Location? = null
      for (provider in providers) {
        if (runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)) {
          val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
          if (loc != null && (best == null || loc.time > best.time)) {
            best = loc
          }
        }
      }
      best?.let { it.latitude to it.longitude }
    }

  suspend fun reverseGeocodeCity(lat: Double, lon: Double): String? =
    withContext(Dispatchers.IO) {
      if (!Geocoder.isPresent()) return@withContext null
      val geocoder = Geocoder(context, Locale.getDefault())
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        suspendCancellableCoroutine { cont ->
          runCatching {
            geocoder.getFromLocation(lat, lon, 1) { list ->
              val addr = list.firstOrNull()
              val name = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
              if (cont.isActive) cont.resume(name)
            }
          }.onFailure {
            if (cont.isActive) cont.resume(null)
          }
        }
      } else {
        @Suppress("DEPRECATION")
        runCatching {
          val list = geocoder.getFromLocation(lat, lon, 1)
          val addr = list?.firstOrNull()
          addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
        }.getOrNull()
      }
    }

  suspend fun searchCities(query: String): Result<List<CitySearchResult>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@runCatching emptyList()
        val lang = if (Locale.getDefault().language == "ar") "ar" else "en"
        val res = geocodingApi.searchCity(name = trimmed, language = lang)
        res.results.orEmpty().map {
          CitySearchResult(
            name = it.name,
            country = it.country.orEmpty(),
            admin1 = it.admin1,
            latitude = it.latitude,
            longitude = it.longitude,
          )
        }
      }
    }

  suspend fun fetchAndCacheWeather(
    cityName: String,
    latitude: Double,
    longitude: Double,
  ): Result<WeatherData> =
    withContext(Dispatchers.IO) {
      runCatching {
        val response = weatherApi.getForecast(latitude = latitude, longitude = longitude)
        val current = response.current ?: error("Missing current weather payload")
        val nowHourPrefix =
          SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).format(Date())

        val times = response.hourly?.time.orEmpty()
        val temps = response.hourly?.temperature2m.orEmpty()
        val codes = response.hourly?.weatherCode.orEmpty()
        val probs = response.hourly?.precipitationProbability.orEmpty()

        val startIndex =
          times.indexOfFirst { it.startsWith(nowHourPrefix) }.let { idx ->
            if (idx >= 0) idx else 0
          }
        val hourlyItems = mutableListOf<HourlyWeatherItem>()
        for (i in startIndex until minOf(times.size, startIndex + 8)) {
          hourlyItems +=
            HourlyWeatherItem(
              timeIso = times[i],
              tempC = temps.getOrElse(i) { current.temperature2m },
              weatherCode = codes.getOrElse(i) { current.weatherCode },
              precipProb = probs.getOrElse(i) { 0 },
            )
        }

        val currentPrecipProb = hourlyItems.firstOrNull()?.precipProb ?: 0
        val sunrise = response.daily?.sunrise?.firstOrNull().orEmpty()
        val sunset = response.daily?.sunset?.firstOrNull().orEmpty()
        val uvMax = response.daily?.uvIndexMax?.firstOrNull() ?: 0.0

        val data =
          WeatherData(
            cityName = cityName,
            latitude = response.latitude,
            longitude = response.longitude,
            temperatureC = current.temperature2m,
            apparentTempC = current.apparentTemperature,
            humidityPercent = current.relativeHumidity2m,
            surfacePressureHpa = current.surfacePressure,
            windSpeedKmh = current.windSpeed10m,
            windDirectionDeg = current.windDirection10m,
            windGustsKmh = current.windGusts10m,
            precipProbPercent = currentPrecipProb,
            cloudCoverPercent = current.cloudCover,
            uvIndex = uvMax,
            weatherCode = current.weatherCode,
            isDay = current.isDay == 1,
            sunriseIso = sunrise,
            sunsetIso = sunset,
            updatedAtMillis = System.currentTimeMillis(),
            hourly = hourlyItems,
          )
        preferencesRepository.saveWeather(data)
        data
      }
    }
}
