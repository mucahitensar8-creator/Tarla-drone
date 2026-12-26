package com.example.data

import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class WeatherCity(
  val name: String,
  val country: String,
  val latitude: Double,
  val longitude: Double,
)

data class HourlyForecast(
  val timeLabel: String,
  val tempC: Int,
  val precipChance: Int,
  val weatherCode: Int,
)

data class DailyForecast(
  val dayLabel: String,
  val maxC: Int,
  val minC: Int,
  val weatherCode: Int,
)

data class WeatherReport(
  val city: WeatherCity,
  val tempC: Int,
  val feelsLikeC: Int,
  val humidity: Int,
  val windKmh: Int,
  val precipMm: Double,
  val weatherCode: Int,
  val hourly: List<HourlyForecast>,
  val daily: List<DailyForecast>,
)

object WeatherRepository {
  val DEFAULT_CITY = WeatherCity("İstanbul", "Türkiye", 41.0082, 28.9784)

  private val client = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(12, TimeUnit.SECONDS)
    .build()

  suspend fun searchCity(query: String): Result<WeatherCity> = withContext(Dispatchers.IO) {
    runCatching {
      val trimmed = query.trim()
      if (trimmed.isEmpty()) error("Şehir adı boş")
      val encoded = URLEncoder.encode(trimmed, "UTF-8")
      val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=tr&format=json"
      val body = executeGet(url)
      val root = JSONObject(body)
      val results = root.optJSONArray("results")
        ?: error("Şehir bulunamadı")
      if (results.length() == 0) error("Şehir bulunamadı")
      val first = results.getJSONObject(0)
      WeatherCity(
        name = first.optString("name", trimmed),
        country = first.optString("country", ""),
        latitude = first.getDouble("latitude"),
        longitude = first.getDouble("longitude"),
      )
    }
  }

  suspend fun fetchForecast(city: WeatherCity): Result<WeatherReport> = withContext(Dispatchers.IO) {
    runCatching {
      val url = "https://api.open-meteo.com/v1/forecast" +
        "?latitude=${city.latitude}&longitude=${city.longitude}" +
        "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m" +
        "&hourly=temperature_2m,precipitation_probability,weather_code" +
        "&daily=temperature_2m_max,temperature_2m_min,weather_code" +
        "&timezone=auto&forecast_days=7"
      val root = JSONObject(executeGet(url))
      val cur = root.getJSONObject("current")

      val hourlyObj = root.getJSONObject("hourly")
      val hTimes = hourlyObj.getJSONArray("time")
      val hTemps = hourlyObj.getJSONArray("temperature_2m")
      val hPrecip = hourlyObj.getJSONArray("precipitation_probability")
      val hCodes = hourlyObj.getJSONArray("weather_code")
      val currentTime = cur.optString("time", "")
      var startIdx = 0
      for (i in 0 until hTimes.length()) {
        if (hTimes.getString(i) >= currentTime.take(13)) {
          startIdx = i
          break
        }
      }
      val hourlyList = ArrayList<HourlyForecast>()
      for (i in startIdx until minOf(startIdx + 12, hTimes.length())) {
        val raw = hTimes.getString(i)
        val hhmm = if (raw.length >= 16) raw.substring(11, 16) else raw
        hourlyList.add(
          HourlyForecast(
            timeLabel = hhmm,
            tempC = kotlin.math.round(hTemps.getDouble(i)).toInt(),
            precipChance = hPrecip.optInt(i, 0),
            weatherCode = hCodes.optInt(i, 0),
          ),
        )
      }

      val dailyObj = root.getJSONObject("daily")
      val dDates = dailyObj.getJSONArray("time")
      val dMax = dailyObj.getJSONArray("temperature_2m_max")
      val dMin = dailyObj.getJSONArray("temperature_2m_min")
      val dCodes = dailyObj.getJSONArray("weather_code")
      val dailyList = ArrayList<DailyForecast>()
      for (i in 0 until dDates.length()) {
        val rawDate = dDates.getString(i)
        val label = if (i == 0) "Bugün" else formatShortDate(rawDate)
        dailyList.add(
          DailyForecast(
            dayLabel = label,
            maxC = kotlin.math.round(dMax.getDouble(i)).toInt(),
            minC = kotlin.math.round(dMin.getDouble(i)).toInt(),
            weatherCode = dCodes.optInt(i, 0),
          ),
        )
      }

      WeatherReport(
        city = city,
        tempC = kotlin.math.round(cur.getDouble("temperature_2m")).toInt(),
        feelsLikeC = kotlin.math.round(cur.getDouble("apparent_temperature")).toInt(),
        humidity = cur.optInt("relative_humidity_2m", 0),
        windKmh = kotlin.math.round(cur.optDouble("wind_speed_10m", 0.0)).toInt(),
        precipMm = cur.optDouble("precipitation", 0.0),
        weatherCode = cur.optInt("weather_code", 0),
        hourly = hourlyList,
        daily = dailyList,
      )
    }
  }

  private fun executeGet(url: String): String {
    val req = Request.Builder().url(url).get().build()
    client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) error("HTTP ${resp.code}")
      return resp.body?.string() ?: error("Boş yanıt")
    }
  }

  private fun formatShortDate(isoDate: String): String {
    // YYYY-MM-DD -> DD.MM
    val parts = isoDate.split("-")
    return if (parts.size == 3) "${parts[2]}.${parts[1]}" else isoDate
  }

  fun codeToLabelTr(code: Int): String = when (code) {
    0 -> "Açık Güneşli"
    1 -> "Az Bulutlu"
    2 -> "Parçalı Bulutlu"
    3 -> "Çok Bulutlu"
    45, 48 -> "Sisli"
    51, 53, 55, 56, 57 -> "Çiseleme"
    61, 63, 65, 66, 67 -> "Yağmurlu"
    71, 73, 75, 77 -> "Karlı"
    80, 81, 82 -> "Sağanak Yağış"
    85, 86 -> "Kar Sağanağı"
    95, 96, 99 -> "Gökgürültülü"
    else -> "Değişken"
  }
}
