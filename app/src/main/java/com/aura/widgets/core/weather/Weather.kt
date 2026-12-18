package com.aura.widgets.core.weather

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate

@Serializable
data class DayForecast(val date: String, val code: Int, val max: Float, val min: Float)

@Serializable
data class WeatherSnapshot(
    val place: String,
    val celsius: Boolean,
    val temp: Float,
    val humidity: Int,
    val wind: Float,
    val code: Int,
    val isDay: Boolean,
    val daily: List<DayForecast>,
    val fetchedAt: Long,
) {
    val unit get() = if (celsius) "°C" else "°F"
    val windUnit get() = if (celsius) "km/h" else "mph"
}

object WeatherParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun url(lat: Float, lon: Float, celsius: Boolean) =
        "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m,is_day" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min&forecast_days=4&timezone=auto" +
            (if (celsius) "" else "&temperature_unit=fahrenheit&wind_speed_unit=mph")

    fun parse(body: String, place: String, celsius: Boolean, now: Long): WeatherSnapshot {
        val root = json.parseToJsonElement(body).jsonObject
        val cur = root["current"]!!.jsonObject
        val daily = root["daily"]!!.jsonObject
        fun arr(k: String) = daily[k]!!.jsonArray
        val days = arr("time").indices.map { i ->
            DayForecast(
                arr("time")[i].jsonPrimitive.content,
                arr("weather_code")[i].jsonPrimitive.intOrNull ?: 0,
                (arr("temperature_2m_max")[i].jsonPrimitive.doubleOrNull ?: 0.0).toFloat(),
                (arr("temperature_2m_min")[i].jsonPrimitive.doubleOrNull ?: 0.0).toFloat(),
            )
        }
        return WeatherSnapshot(
            place = place, celsius = celsius,
            temp = (cur["temperature_2m"]!!.jsonPrimitive.doubleOrNull ?: error("no temperature")).toFloat(),
            humidity = cur["relative_humidity_2m"]?.jsonPrimitive?.intOrNull ?: 0,
            wind = (cur["wind_speed_10m"]?.jsonPrimitive?.doubleOrNull ?: 0.0).toFloat(),
            code = cur["weather_code"]?.jsonPrimitive?.intOrNull ?: 0,
            isDay = (cur["is_day"]?.jsonPrimitive?.intOrNull ?: 1) == 1,
            daily = days, fetchedAt = now,
        )
    }

    /** WMO weather interpretation codes as used by Open-Meteo. */
    fun describe(code: Int) = when (code) {
        0 -> "Clear"
        1 -> "Mostly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        in 51..57 -> "Drizzle"
        in 61..67 -> "Rain"
        in 71..77 -> "Snow"
        in 80..82 -> "Showers"
        85, 86 -> "Snow showers"
        95 -> "Thunderstorm"
        96, 99 -> "Thunderstorm, hail"
        else -> "Unknown"
    }

    fun dayName(date: String): String = try {
        LocalDate.parse(date).dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
    } catch (_: Exception) { date.takeLast(5) }

    fun forecastLine(s: WeatherSnapshot, days: Int = 3): String =
        s.daily.drop(1).take(days).joinToString("  ") { "${dayName(it.date)} ${it.max.toInt()}°/${it.min.toInt()}°" }

    @Suppress("unused") private fun JsonObject.str(k: String) = this[k]?.jsonPrimitive?.contentOrNull
}
