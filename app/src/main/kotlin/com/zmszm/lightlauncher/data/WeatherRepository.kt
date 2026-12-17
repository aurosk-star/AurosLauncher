package com.zmszm.lightlauncher.data

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import androidx.core.content.ContextCompat
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt
import org.json.JSONObject

internal enum class WeatherKind {
  Sunny,
  Cloudy,
  Rainy,
  Snowy,
  Foggy,
}

internal data class WeatherInfo(
  val city: String?,
  val condition: String,
  val tempC: Int,
  val kind: WeatherKind,
) {
  val summary: String
    get() =
      if (city.isNullOrBlank()) {
        "$condition $tempC°"
      } else {
        "$city · $condition $tempC°"
      }
}

private const val SYSTEM_WEATHER_URI = "content://com.oplus.weather.service.provider.data/weather_info"
private const val SYSTEM_CITY_URI = "content://com.oplus.weather.service.provider.data/attent_city"
private const val CACHE_CITY = "weather_city"
private const val CACHE_CONDITION = "weather_condition"
private const val CACHE_TEMP = "weather_temp"
private const val CACHE_KIND = "weather_kind"

internal fun locationPermission(): String = Manifest.permission.ACCESS_COARSE_LOCATION

internal fun hasLocationPermission(context: Context): Boolean =
  ContextCompat.checkSelfPermission(context, locationPermission()) == PackageManager.PERMISSION_GRANTED

internal fun readCachedWeather(prefs: SharedPreferences): WeatherInfo? {
  val condition = prefs.getString(CACHE_CONDITION, null) ?: return null
  val temp = prefs.getInt(CACHE_TEMP, Int.MIN_VALUE)
  if (temp == Int.MIN_VALUE) return null
  val city = prefs.getString(CACHE_CITY, null)
  val kind =
    runCatching { WeatherKind.valueOf(prefs.getString(CACHE_KIND, null) ?: WeatherKind.Cloudy.name) }
      .getOrDefault(WeatherKind.Cloudy)
  return WeatherInfo(city = city, condition = condition, tempC = temp, kind = kind)
}

internal fun saveCachedWeather(prefs: SharedPreferences, weather: WeatherInfo) {
  prefs
    .edit()
    .putString(CACHE_CITY, weather.city)
    .putString(CACHE_CONDITION, weather.condition)
    .putInt(CACHE_TEMP, weather.tempC)
    .putString(CACHE_KIND, weather.kind.name)
    .apply()
}

/**
 * Weather loading order:
 * 1. ColorOS system weather provider (no network, exact local city/condition/temp).
 * 2. Open-Meteo current weather (free, no API key) using last known coarse location.
 * Returns null when neither is available (e.g. location permission denied).
 */
internal suspend fun loadWeather(context: Context): WeatherInfo? {
  querySystemWeather(context)?.let { return it }
  if (!hasLocationPermission(context)) return null
  val location = lastKnownLocation(context) ?: return null
  val current = queryOpenMeteo(location.first, location.second) ?: return null
  val city = reverseGeocode(context, location.first, location.second)
  return WeatherInfo(
    city = city,
    condition = current.condition,
    tempC = current.tempC,
    kind = current.kind,
  )
}

/** Reads cached data written by ColorOS Weather; returns null if unavailable or not permitted. */
private fun querySystemWeather(context: Context): WeatherInfo? {
  var condition: String? = null
  var tempC: Int? = null
  try {
    context.contentResolver
      .query(Uri.parse(SYSTEM_WEATHER_URI), null, null, null, null)
      ?.use { cursor ->
        if (cursor.moveToFirst()) {
          val weatherIndex = cursor.getColumnIndex("current_weather")
          if (weatherIndex >= 0 && !cursor.isNull(weatherIndex)) {
            condition = cursor.getString(weatherIndex)?.takeIf { it.isNotBlank() }
          }
          val tempIndex = cursor.getColumnIndex("current_temp")
          if (tempIndex >= 0 && !cursor.isNull(tempIndex)) {
            tempC = cursor.getInt(tempIndex)
          }
        }
      }
  } catch (_: Exception) {
    return null
  }
  if (condition == null || tempC == null) return null

  var city: String? = null
  try {
    context.contentResolver
      .query(Uri.parse(SYSTEM_CITY_URI), null, null, null, null)
      ?.use { cursor ->
        if (cursor.moveToFirst()) {
          val nameIndex = cursor.getColumnIndex("city_name")
          if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
            city = cursor.getString(nameIndex)?.takeIf { it.isNotBlank() }
          }
        }
      }
  } catch (_: Exception) {}

  return WeatherInfo(
    city = city,
    condition = condition,
    tempC = tempC,
    kind = kindFromText(condition),
  )
}

/** Coarse last known location from GPS / network / passive providers, newest first. */
private fun lastKnownLocation(context: Context): Pair<Double, Double>? {
  if (!hasLocationPermission(context)) return null
  return try {
    val manager = context.getSystemService(LocationManager::class.java) ?: return null
    @Suppress("MissingPermission")
    val candidates =
      listOf(
        LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER,
        LocationManager.PASSIVE_PROVIDER,
      ).mapNotNull { provider ->
        try {
          manager.getLastKnownLocation(provider)
        } catch (_: Exception) {
          null
        }
      }
    val best = candidates.maxByOrNull { it.time } ?: return null
    best.latitude to best.longitude
  } catch (_: Exception) {
    null
  }
}

private data class OpenMeteoCurrent(val tempC: Int, val condition: String, val kind: WeatherKind)

private fun queryOpenMeteo(lat: Double, lon: Double): OpenMeteoCurrent? {
  val url =
    URL(
      "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
        "&current=temperature_2m,weather_code&timezone=auto"
    )
  val connection =
    try {
      (url.openConnection() as HttpURLConnection).apply {
        connectTimeout = 8000
        readTimeout = 8000
        requestMethod = "GET"
        setRequestProperty("User-Agent", "LightLauncher/1.0")
      }
    } catch (_: Exception) {
      return null
    }
  return try {
    if (connection.responseCode !in 200..299) return null
    val body = connection.inputStream.bufferedReader().use { it.readText() }
    val current = JSONObject(body).getJSONObject("current")
    val tempC = current.getDouble("temperature_2m").roundToInt()
    val code = current.getInt("weather_code")
    val (condition, kind) = describeWmoCode(code)
    OpenMeteoCurrent(tempC = tempC, condition = condition, kind = kind)
  } catch (_: Exception) {
    null
  } finally {
    connection.disconnect()
  }
}

private fun reverseGeocode(context: Context, lat: Double, lon: Double): String? {
  return try {
    @Suppress("DEPRECATION")
    val addresses =
      Geocoder(context, Locale.CHINA).getFromLocation(lat, lon, 1) ?: return null
    val address = addresses.firstOrNull() ?: return null
    address.locality?.takeIf { it.isNotBlank() }
      ?: address.subAdminArea?.takeIf { it.isNotBlank() }
      ?: address.adminArea?.takeIf { it.isNotBlank() }
  } catch (_: Exception) {
    null
  }
}

private fun describeWmoCode(code: Int): Pair<String, WeatherKind> =
  when (code) {
    0 -> "晴" to WeatherKind.Sunny
    1, 2 -> "多云" to WeatherKind.Cloudy
    3 -> "阴" to WeatherKind.Cloudy
    45, 48 -> "雾" to WeatherKind.Foggy
    51, 53, 55, 56, 57 -> "毛毛雨" to WeatherKind.Rainy
    61, 63, 65, 66, 67 -> "雨" to WeatherKind.Rainy
    71, 73, 75, 77 -> "雪" to WeatherKind.Snowy
    80, 81, 82 -> "阵雨" to WeatherKind.Rainy
    85, 86 -> "阵雪" to WeatherKind.Snowy
    95, 96, 99 -> "雷雨" to WeatherKind.Rainy
    else -> "多云" to WeatherKind.Cloudy
  }

private fun kindFromText(text: String): WeatherKind =
  when {
    text.contains("晴") -> WeatherKind.Sunny
    text.contains("雪") || text.contains("冰雹") -> WeatherKind.Snowy
    text.contains("雨") || text.contains("雷") -> WeatherKind.Rainy
    text.contains("雾") || text.contains("霾") || text.contains("沙") || text.contains("尘") -> WeatherKind.Foggy
    else -> WeatherKind.Cloudy
  }
