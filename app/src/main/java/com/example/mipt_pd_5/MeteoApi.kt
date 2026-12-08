package com.example.mipt_pd_5

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ExecutionException
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

data class Place(val code: String, val name: String, val division: String, val lat: Double, val lon: Double)

data class Hour(
    val timeUtc: String, val temp: Double, val feelsLike: Double, val wind: Double, val gust: Double,
    val windDir: Int, val humidity: Int, val pressure: Double, val precip: Double, val condition: String,
)

data class StationTemp(val name: String, val lat: Double, val lon: Double, val temp: Double)

private const val BASE = "https://api.meteo.lt/v1"

// Every API request goes through here, so this is the single "logged-in only" gate.
private suspend fun get(path: String): String = withContext(Dispatchers.IO) {
    val user = checkNotNull(FirebaseAuth.getInstance().currentUser) { "Neprisijungęs vartotojas" }
    // currentUser is only a local cache; this refreshes the ID token once it expires (~1 h), which fails for
    // disabled/deleted/revoked accounts, so they stop sending requests instead of staying "logged in" forever.
    try {
        Tasks.await(user.getIdToken(false))
    } catch (e: ExecutionException) {
        if (e.cause is FirebaseAuthInvalidUserException) FirebaseAuth.getInstance().signOut()
        throw e.cause ?: e
    }
    val conn = URL(BASE + path).openConnection() as HttpURLConnection
    conn.connectTimeout = 10_000
    conn.readTimeout = 15_000
    try {
        if (conn.responseCode != 200) error("HTTP ${conn.responseCode}: $path")
        conn.inputStream.bufferedReader().use { it.readText() }
    } finally {
        conn.disconnect()
    }
}

private inline fun <T> JSONArray.map(f: (JSONObject) -> T) = List(length()) { f(getJSONObject(it)) }

// Parsing runs on Default, not the caller's Main: /places alone is ~450 KB of JSON.
suspend fun fetchPlaces(): List<Place> = withContext(Dispatchers.Default) {
    JSONArray(get("/places")).map {
        val c = it.getJSONObject("coordinates")
        Place(it.getString("code"), it.getString("name"), it.getString("administrativeDivision"),
            c.getDouble("latitude"), c.getDouble("longitude"))
    }
}

suspend fun fetchForecast(code: String): List<Hour> = withContext(Dispatchers.Default) {
    JSONObject(get("/places/$code/forecasts/long-term")).getJSONArray("forecastTimestamps").map {
        Hour(
            it.getString("forecastTimeUtc"), it.optDouble("airTemperature"), it.optDouble("feelsLikeTemperature"),
            it.optDouble("windSpeed"), it.optDouble("windGust"), it.optInt("windDirection"),
            it.optInt("relativeHumidity"), it.optDouble("seaLevelPressure"), it.optDouble("totalPrecipitation"),
            it.optString("conditionCode"),
        )
    }
}

suspend fun fetchLiveTemps(): List<StationTemp> = withContext(Dispatchers.Default) {
    val codes = JSONArray(get("/stations")).map { it.getString("code") }
    codes.map { code ->
        async {
            runCatching {
                val o = JSONObject(get("/stations/$code/observations/latest"))
                val s = o.getJSONObject("station")
                val c = s.getJSONObject("coordinates")
                val obs = o.getJSONArray("observations")
                val last = obs.getJSONObject(obs.length() - 1)
                StationTemp(s.getString("name"), c.getDouble("latitude"), c.getDouble("longitude"),
                    last.getDouble("airTemperature"))
            }.getOrNull()
        }
    }.awaitAll().filterNotNull()
}

fun filterPlaces(places: List<Place>, division: String?, query: String): List<Place> {
    val q = query.trim()
    return places.filter {
        (division == null || it.division == division) && (q.isEmpty() || it.name.contains(q, ignoreCase = true))
    }
}

fun nearestPlace(places: List<Place>, lat: Double, lon: Double): Place? {
    val k = cos(Math.toRadians(lat)) // shrink longitude degrees at this latitude
    return places.minByOrNull { val dy = it.lat - lat; val dx = (it.lon - lon) * k; dx * dx + dy * dy }
}

fun conditionEmoji(code: String?, night: Boolean = false): String = when (code) {
    "clear" -> if (night) "🌙" else "☀️"
    "partly-cloudy", "cloudy-with-sunny-intervals" -> if (night) "☁️" else "⛅"
    "cloudy" -> "☁️"
    "light-rain", "rain", "heavy-rain", "freezing-rain" -> "🌧️"
    "thunder", "isolated-thunderstorms", "thunderstorms", "heavy-rain-with-thunderstorms" -> "⛈️"
    "light-sleet", "sleet", "hail" -> "🌨️"
    "light-snow", "snow", "heavy-snow" -> "❄️"
    "fog" -> "🌫️"
    else -> "🌡️"
}

/** ARGB: blue at <= -10 °C, red at >= 25 °C, linear in between. */
fun tempColor(t: Double): Int {
    val f = ((t + 10) / 35).coerceIn(0.0, 1.0)
    val r = (40 + f * (230 - 40)).toInt()
    val b = (230 - f * (230 - 40)).toInt()
    return (0xFF shl 24) or (r shl 16) or (90 shl 8) or b
}

fun conditionLabel(code: String?): String = when (code) {
    "clear" -> "Giedra"
    "partly-cloudy" -> "Mažai debesuota"
    "cloudy-with-sunny-intervals" -> "Debesuota su pragiedruliais"
    "cloudy" -> "Debesuota"
    "light-rain" -> "Nedidelis lietus"
    "rain" -> "Lietus"
    "heavy-rain" -> "Smarkus lietus"
    "thunder" -> "Perkūnija"
    "isolated-thunderstorms" -> "Trumpas lietus su perkūnija"
    "thunderstorms" -> "Lietus su perkūnija"
    "heavy-rain-with-thunderstorms" -> "Smarkus lietus su perkūnija"
    "light-sleet" -> "Nedidelė šlapdriba"
    "sleet" -> "Šlapdriba"
    "freezing-rain" -> "Lijundra"
    "hail" -> "Kruša"
    "light-snow" -> "Nedidelis sniegas"
    "snow" -> "Sniegas"
    "heavy-snow" -> "Smarkus sniegas"
    "fog" -> "Rūkas"
    else -> ""
}

/** Arrow pointing where the wind blows; meteo [dir] is where it comes FROM (0 = north wind -> "↓"). */
fun windArrow(dir: Int): String = "↓↙←↖↑↗→↘"[(((dir % 360) + 360 + 22) / 45) % 8].toString()

/** "3°", and never "-0°". */
fun deg(t: Double): String = String.format(Locale.US, "%.0f°", t).replace("-0°", "0°")

/** Sun below the horizon? Day length from solar declination, solar noon from longitude; good to ~15 min. */
fun isNight(utcMillis: Long, lat: Double, lon: Double): Boolean {
    val days = utcMillis / 86_400_000.0
    val dayOfYear = days % 365.2422 // the epoch is Jan 1, so this is the day of the year
    val decl = Math.toRadians(23.44) * sin(2 * PI * (dayOfYear - 80) / 365.2422)
    val cosH = (-tan(Math.toRadians(lat)) * tan(decl)).coerceIn(-1.0, 1.0)
    val halfDayHours = Math.toDegrees(acos(cosH)) / 15
    val fromNoon = abs((days % 1) * 24 - (12 - lon / 15))
    return minOf(fromNoon, 24 - fromNoon) > halfDayHours
}
