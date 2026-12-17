package com.example.weather

import androidx.compose.runtime.Immutable
import com.example.safety.CrashGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

@Immutable
data class HourlyForecastPoint(
    val hourLabel: String,
    val tempCelsius: Int,
    val weatherCode: Int
)

@Immutable
data class LiveWeatherData(
    val cityName: String,
    val currentTempC: Int,
    val conditionText: String,
    val weatherCode: Int,
    val highTempC: Int,
    val lowTempC: Int,
    val hourly: List<HourlyForecastPoint>
)

@Immutable
sealed class WeatherLoadState {
    data object Loading : WeatherLoadState()
    @Immutable
    data class Ready(val data: LiveWeatherData) : WeatherLoadState()
    @Immutable
    data class Unavailable(val cityName: String, val reason: String) : WeatherLoadState()
}

object OpenMeteoWeatherClient {

    suspend fun fetchCityWeather(cityQuery: String): WeatherLoadState = withContext(Dispatchers.IO) {
        val cleanCity = cityQuery.trim().ifEmpty { "Colombo" }
        try {
            val encoded = URLEncoder.encode(cleanCity, "UTF-8")
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json"
            val geoJson = JSONObject(httpGet(geoUrl))
            val results = geoJson.optJSONArray("results")
            if (results == null || results.length() == 0) {
                return@withContext WeatherLoadState.Unavailable(cleanCity, "City not found")
            }
            val first = results.getJSONObject(0)
            val resolvedName = first.optString("name", cleanCity)
            val lat = first.getDouble("latitude")
            val lon = first.getDouble("longitude")

            val forecastUrl =
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,weather_code" +
                    "&hourly=temperature_2m,weather_code" +
                    "&daily=temperature_2m_max,temperature_2m_min" +
                    "&timezone=auto&forecast_days=2"
            val forecastJson = JSONObject(httpGet(forecastUrl))

            val current = forecastJson.getJSONObject("current")
            val currentTemp = current.optDouble("temperature_2m", 25.0).roundToInt()
            val currentCode = current.optInt("weather_code", 0)
            val currentTimeStr = current.optString("time", "")

            val daily = forecastJson.getJSONObject("daily")
            val high = daily.getJSONArray("temperature_2m_max").optDouble(0, currentTemp.toDouble()).roundToInt()
            val low = daily.getJSONArray("temperature_2m_min").optDouble(0, currentTemp.toDouble()).roundToInt()

            val hourlyObj = forecastJson.getJSONObject("hourly")
            val times = hourlyObj.getJSONArray("time")
            val temps = hourlyObj.getJSONArray("temperature_2m")
            val codes = hourlyObj.getJSONArray("weather_code")

            var startIdx = 0
            val currentHourPrefix = currentTimeStr.take(13)
            for (i in 0 until times.length()) {
                if (times.optString(i).startsWith(currentHourPrefix)) {
                    startIdx = i
                    break
                }
            }

            val hourlyPoints = buildList {
                for (offset in 0 until 6) {
                    val idx = startIdx + offset
                    if (idx >= times.length()) break
                    val rawTime = times.optString(idx)
                    val hour = rawTime.substringAfter("T", "00:00").take(2)
                    val temp = temps.optDouble(idx, currentTemp.toDouble()).roundToInt()
                    val code = codes.optInt(idx, currentCode)
                    add(HourlyForecastPoint(hourLabel = hour, tempCelsius = temp, weatherCode = code))
                }
            }

            WeatherLoadState.Ready(
                LiveWeatherData(
                    cityName = resolvedName,
                    currentTempC = currentTemp,
                    conditionText = describeWeatherCode(currentCode),
                    weatherCode = currentCode,
                    highTempC = high,
                    lowTempC = low,
                    hourly = hourlyPoints
                )
            )
        } catch (t: Throwable) {
            CrashGuard.recordWarning("open_meteo_fetch", t)
            WeatherLoadState.Unavailable(cleanCity, "Offline • Tap to retry")
        }
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6_000
            readTimeout = 6_000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            stream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    fun describeWeatherCode(code: Int): String = when (code) {
        0 -> "clear sky"
        1 -> "mainly clear"
        2 -> "partly cloudy"
        3 -> "overcast clouds"
        45, 48 -> "fog"
        51, 53, 55 -> "light drizzle"
        61, 63, 65 -> "rain showers"
        71, 73, 75 -> "snow"
        80, 81, 82 -> "rain showers"
        95, 96, 99 -> "thunderstorm"
        else -> "cloudy"
    }
}
