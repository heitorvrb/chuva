package dev.chuva.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** Previsão como a Open-Meteo entrega: horários locais da cidade, °C e mm. */
@Serializable
data class Forecast(
    val timezone: String,
    val fetchedAtEpochSec: Long,
    val currentTempC: Double?,
    val hourlyTimes: List<String>,
    val hourlyTempC: List<Double?>,
    val hourlyPrecipMm: List<Double?>,
    val dailyDates: List<String>,
    val dailyMinC: List<Double?>,
    val dailyMaxC: List<Double?>,
)

data class CityCandidate(
    val name: String,
    val admin1: String?,
    val country: String?,
    val latitude: Double,
    val longitude: Double,
)

private val json = Json { ignoreUnknownKeys = true }

fun forecastUrl(latitude: Double, longitude: Double): String =
    String.format(
        Locale.ROOT,
        "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
            "&hourly=temperature_2m,precipitation&daily=temperature_2m_min,temperature_2m_max" +
            "&current=temperature_2m&timezone=auto&forecast_days=3",
        latitude, longitude,
    )

fun geocodingUrl(query: String, language: String): String =
    "https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(query.trim(), "UTF-8")}" +
        "&count=10&language=$language&format=json"

private fun JsonElement?.doubles(): List<Double?> =
    this?.jsonArray?.map { if (it is JsonNull) null else it.jsonPrimitive.doubleOrNull } ?: emptyList()

private fun JsonElement?.strings(): List<String> =
    this?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList()

private fun JsonObject.str(key: String): String? =
    (this[key] as? JsonElement)?.takeIf { it !is JsonNull }?.jsonPrimitive?.content

fun parseForecast(body: String, fetchedAtEpochSec: Long): Forecast {
    val root = json.parseToJsonElement(body).jsonObject
    val hourly = root["hourly"]?.jsonObject
    val daily = root["daily"]?.jsonObject
    val current = root["current"]?.jsonObject
    return Forecast(
        timezone = root.str("timezone") ?: "UTC",
        fetchedAtEpochSec = fetchedAtEpochSec,
        currentTempC = current?.get("temperature_2m")?.takeIf { it !is JsonNull }?.jsonPrimitive?.doubleOrNull,
        hourlyTimes = hourly?.get("time").strings(),
        hourlyTempC = hourly?.get("temperature_2m").doubles(),
        hourlyPrecipMm = hourly?.get("precipitation").doubles(),
        dailyDates = daily?.get("time").strings(),
        dailyMinC = daily?.get("temperature_2m_min").doubles(),
        dailyMaxC = daily?.get("temperature_2m_max").doubles(),
    )
}

fun parseGeocoding(body: String): List<CityCandidate> {
    val results = json.parseToJsonElement(body).jsonObject["results"]?.jsonArray ?: return emptyList()
    return results.mapNotNull { el ->
        val o = el.jsonObject
        val lat = o["latitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
        val lon = o["longitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
        CityCandidate(o.str("name") ?: return@mapNotNull null, o.str("admin1"), o.str("country"), lat, lon)
    }
}

fun interface HttpGet {
    suspend fun get(url: String): String
}

class UrlConnectionHttpGet : HttpGet {
    override suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 15_000
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw java.io.IOException("HTTP $code")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}

class OpenMeteo(private val http: HttpGet = UrlConnectionHttpGet()) {
    suspend fun forecast(latitude: Double, longitude: Double, nowEpochSec: Long): Forecast =
        parseForecast(http.get(forecastUrl(latitude, longitude)), nowEpochSec)

    suspend fun search(query: String, language: String): List<CityCandidate> =
        if (query.isBlank()) emptyList() else parseGeocoding(http.get(geocodingUrl(query, language)))
}
