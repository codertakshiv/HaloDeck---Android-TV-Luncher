package com.auratv.launcher.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

data class GeoLocationResult(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
)

class WeatherRepository(private val context: Context) {

    private val cachePrefs = context.getSharedPreferences("halodeck_weather_cache", Context.MODE_PRIVATE)

    fun loadCachedOrDefault(locationName: String, baseDate: LocalDate = LocalDate.now()): WeatherInfo {
        val cachedJson = cachePrefs.getString("last_weather_json", null)
        if (!cachedJson.isNullOrBlank()) {
            runCatching {
                return parseWeatherJson(
                    body = cachedJson,
                    locationName = cachePrefs.getString("last_location_name", locationName) ?: locationName,
                    isCached = true,
                    updatedText = cachePrefs.getString("last_updated_text", "Cached") ?: "Cached",
                )
            }
        }
        val fmt = DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.getDefault())
        val forecast = (1..5).map { offset ->
            ForecastDay(
                temp = "--°C",
                dateLabel = baseDate.plusDays(offset.toLong()).format(fmt),
                weatherCode = 0,
            )
        }
        return WeatherInfo(locationName = locationName, forecast = forecast, isCached = true)
    }

    suspend fun fetchLiveWeather(
        locationName: String,
        latitude: Double,
        longitude: Double,
        baseDate: LocalDate = LocalDate.now(),
    ): WeatherInfo = withContext(Dispatchers.IO) {
        val fallback = loadCachedOrDefault(locationName, baseDate)
        runCatching {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude" +
                    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,surface_pressure,wind_speed_10m,weather_code" +
                    "&daily=temperature_2m_max,weather_code,uv_index_max,sunrise,sunset&timezone=auto&forecast_days=6"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val updatedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
            val info = parseWeatherJson(body, locationName, isCached = false, updatedText = updatedAt)

            cachePrefs.edit()
                .putString("last_weather_json", body)
                .putString("last_location_name", locationName)
                .putString("last_updated_text", updatedAt)
                .apply()

            info
        }.getOrDefault(fallback)
    }

    suspend fun searchCity(query: String): List<GeoLocationResult> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = URL("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=5&language=en&format=json")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val results = JSONObject(body).optJSONArray("results") ?: JSONArray()
            (0 until results.length()).mapNotNull { i ->
                val obj = results.getJSONObject(i)
                GeoLocationResult(
                    name = obj.optString("name"),
                    country = obj.optString("country"),
                    latitude = obj.optDouble("latitude"),
                    longitude = obj.optDouble("longitude"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun parseWeatherJson(
        body: String,
        locationName: String,
        isCached: Boolean,
        updatedText: String,
    ): WeatherInfo {
        val json = JSONObject(body)
        val current = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        val dates = daily.getJSONArray("time")
        val maxTemps = daily.getJSONArray("temperature_2m_max")
        val codes = daily.getJSONArray("weather_code")
        val uvArr = daily.optJSONArray("uv_index_max")
        val sunriseArr = daily.optJSONArray("sunrise")
        val sunsetArr = daily.optJSONArray("sunset")

        val fmt = DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.getDefault())
        val forecast = (1 until minOf(6, dates.length())).map { i ->
            val date = LocalDate.parse(dates.getString(i))
            ForecastDay(
                temp = "${maxTemps.getDouble(i).roundToInt()}°C",
                dateLabel = date.format(fmt),
                weatherCode = codes.getInt(i),
            )
        }

        val sunriseStr = formatIsoTime(sunriseArr?.optString(0))
        val sunsetStr = formatIsoTime(sunsetArr?.optString(0))
        val code = current.getInt("weather_code")

        return WeatherInfo(
            locationName = locationName,
            temp = "${current.getDouble("temperature_2m").roundToInt()}°C",
            feelsLike = "${current.getDouble("apparent_temperature").roundToInt()}°C",
            condition = weatherCodeToLabel(code),
            weatherCode = code,
            sunrise = sunriseStr,
            sunset = sunsetStr,
            humidity = "${current.getInt("relative_humidity_2m")}%",
            windSpeed = "${current.getDouble("wind_speed_10m")} km/h",
            pressure = "${current.getDouble("surface_pressure").roundToInt()} hPa",
            uvIndex = String.format(Locale.US, "%.1f", uvArr?.optDouble(0, 3.0) ?: 3.0),
            forecast = forecast,
            isCached = isCached,
            lastUpdatedText = updatedText,
        )
    }

    private fun formatIsoTime(iso: String?): String {
        if (iso.isNullOrBlank()) return "--:--"
        return runCatching {
            val dt = LocalDateTime.parse(iso)
            dt.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault()))
        }.getOrDefault("--:--")
    }

    private fun weatherCodeToLabel(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly Cloudy"
        3 -> "Cloudy"
        45, 48 -> "Fog"
        51, 53, 55, 61, 63, 65 -> "Rain"
        71, 73, 75 -> "Snow"
        95, 96, 99 -> "Storm"
        else -> "Clear"
    }
}
