package com.alexmollard.launcher.content

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONException
import java.io.IOException
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class ContentRepository(context: Context) {
    private val appContext = context.applicationContext
    private val cache = appContext.getSharedPreferences("content", Context.MODE_PRIVATE)
    private val mutableReadingStatus = MutableStateFlow(cache.getString("readingStatus", "").orEmpty())
    val readingStatus: StateFlow<String> = mutableReadingStatus.asStateFlow()
    val defaultSources = listOf(
        FeedSource("games", "GamingOnLinux", "https://www.gamingonlinux.com/article_rss.php", "Games"),
        FeedSource("graphics", "GPUOpen", "https://gpuopen.com/feed/", "Graphics"),
        FeedSource("ai", "Hugging Face", "https://huggingface.co/blog/feed.xml", "AI")
    )

    suspend fun storyImage(story: Story): String? = withContext(Dispatchers.IO) {
        story.imageUrl?.let { return@withContext it }
        val key = "image:${story.id}"
        if (cache.contains(key)) return@withContext cache.getString(key, null)?.takeIf { it.isNotBlank() }
        try {
            val image = articleImage(fetch(story.url), story.url)
            cache.edit().putString(key, image.orEmpty()).apply()
            image
        } catch (_: IOException) { null }
    }

    suspend fun searchCities(query: String): List<City> = withContext(Dispatchers.IO) {
        if (query.trim().length < 2) return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim().take(120), "UTF-8")
        val array = JSONObject(fetch("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=en&format=json")).optJSONArray("results") ?: JSONArray()
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            City(listOf(item.getString("name"), item.optString("admin1"), item.optString("country")).filter { it.isNotBlank() }.distinct().joinToString(", "), item.getDouble("latitude"), item.getDouble("longitude"))
        }
    }

    suspend fun loadWeather(city: City): Weather = withContext(Dispatchers.IO) {
        require(city.latitude.isFinite() && city.latitude in -90.0..90.0 && city.longitude.isFinite() && city.longitude in -180.0..180.0)
        val response = JSONObject(fetch("https://api.open-meteo.com/v1/forecast?latitude=${city.latitude}&longitude=${city.longitude}&current=temperature_2m,apparent_temperature,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,uv_index_max&hourly=temperature_2m,weather_code,precipitation_probability&forecast_hours=25&timezone=auto&forecast_days=7&timeformat=unixtime"))
        val current = response.getJSONObject("current")
        val temperature = current.getDouble("temperature_2m")
        require(temperature.isFinite())
        val result = Weather(city, temperature, weatherDescription(current.getInt("weather_code")), System.currentTimeMillis(),
            response.optJSONObject("daily")?.optJSONArray("uv_index_max")?.optDouble(0)?.takeIf { it.isFinite() && it >= 0 },
            hours(response.optJSONObject("hourly")), current.optDouble("apparent_temperature").takeIf { it.isFinite() }, days(response.optJSONObject("daily")))
        val hoursJson = JSONArray().also { a -> result.hours.forEach { a.put(JSONObject().put("at", it.at).put("t", it.temperature).put("c", it.code).put("r", it.rainChance ?: JSONObject.NULL)) } }
        val daysJson = JSONArray().also { a -> result.days.forEach { a.put(JSONObject().put("at", it.at).put("c", it.code).put("hi", it.high).put("lo", it.low).put("r", it.rainChance ?: JSONObject.NULL)) } }
        cache.edit().putString("weather", JSONObject().put("name", city.name).put("lat", city.latitude).put("lon", city.longitude).put("temp", temperature).put("description", result.description).put("fetched", result.fetchedAt)
            .put("uv", result.uvMax ?: JSONObject.NULL).put("feels", result.feelsLike ?: JSONObject.NULL).put("hours", hoursJson).put("days", daysJson).toString()).apply()
        result
    }

    /** Open-Meteo hourly arrays (unix seconds) to forecasts; drops any hour with a missing or non-finite value. */
    private fun hours(hourly: JSONObject?): List<HourForecast> {
        val times = hourly?.optJSONArray("time") ?: return emptyList()
        val temps = hourly.optJSONArray("temperature_2m") ?: return emptyList()
        val codes = hourly.optJSONArray("weather_code") ?: return emptyList()
        val rain = hourly.optJSONArray("precipitation_probability")
        return (0 until minOf(times.length(), temps.length(), codes.length())).mapNotNull { i ->
            val t = temps.optDouble(i)
            if (times.isNull(i) || temps.isNull(i) || !t.isFinite()) null else HourForecast(times.optLong(i) * 1000, t, codes.optInt(i, -1), percent(rain, i))
        }
    }

    /** Open-Meteo daily arrays to forecasts; drops any day missing its high or low. */
    private fun days(daily: JSONObject?): List<DayForecast> {
        val times = daily?.optJSONArray("time") ?: return emptyList()
        val highs = daily.optJSONArray("temperature_2m_max") ?: return emptyList()
        val lows = daily.optJSONArray("temperature_2m_min") ?: return emptyList()
        val codes = daily.optJSONArray("weather_code")
        val rain = daily.optJSONArray("precipitation_probability_max")
        return (0 until minOf(times.length(), highs.length(), lows.length())).mapNotNull { i ->
            val hi = highs.optDouble(i); val lo = lows.optDouble(i)
            if (times.isNull(i) || !hi.isFinite() || !lo.isFinite()) null else DayForecast(times.optLong(i) * 1000, codes?.optInt(i, -1) ?: -1, hi, lo, percent(rain, i))
        }
    }

    private fun percent(array: JSONArray?, i: Int): Int? = array?.takeIf { i < it.length() && !it.isNull(i) }?.optInt(i, -1)?.takeIf { it in 0..100 }

    fun cachedWeather(): Weather? = runCatching {
        val item = JSONObject(cache.getString("weather", null) ?: return null)
        if (!item.has("uv")) return null
        val hours = item.optJSONArray("hours")?.let { a -> (0 until a.length()).map { a.getJSONObject(it).let { h -> HourForecast(h.getLong("at"), h.getDouble("t"), h.getInt("c"), h.optInt("r", -1).takeIf { it in 0..100 }) } } }.orEmpty()
        val days = item.optJSONArray("days")?.let { a -> (0 until a.length()).map { a.getJSONObject(it).let { d -> DayForecast(d.getLong("at"), d.getInt("c"), d.getDouble("hi"), d.getDouble("lo"), d.optInt("r", -1).takeIf { it in 0..100 }) } } }.orEmpty()
        Weather(City(item.getString("name"), item.getDouble("lat"), item.getDouble("lon")), item.getDouble("temp"), item.getString("description"), item.getLong("fetched"), item.optDouble("uv").takeIf { it.isFinite() && it >= 0 }, hours,
            item.optDouble("feels").takeIf { it.isFinite() }, days)
    }.getOrNull()

    fun cachedStories(): List<Story> = decodeStories(cache.getString("edition", null))

    /** Saved articles live separately from the rotating reading edition. */
    @Synchronized
    fun archiveStory(story: Story) {
        require(safeHttpsUrl(story.url) != null) { "Only HTTPS articles can be saved" }
        val archive = readArchive()
        archive.put(story.id, encodeStories(listOf(story)).getJSONObject(0))
        cache.edit().putString("savedArchive", archive.toString()).apply()
    }

    fun savedStories(ids: Set<String>): List<Story> {
        val archive = readArchive()
        val items = JSONArray()
        archive.keys().forEach { id -> archive.optJSONObject(id)?.let { items.put(it) } }
        val byId = (decodeStories(items.toString()) + cachedStories()).distinctBy { it.id }.associateBy { it.id }
        return ids.mapNotNull { byId[it] }
    }

    @Synchronized
    fun removeArchivedStory(id: String) {
        val archive = readArchive()
        archive.remove(id)
        cache.edit().putString("savedArchive", archive.toString()).apply()
    }

    private fun readArchive(): JSONObject = try {
        JSONObject(cache.getString("savedArchive", null) ?: "{}")
    } catch (_: JSONException) { JSONObject() }

    suspend fun loadStories(sources: List<FeedSource>, refresh: Boolean = false): List<Story> = withContext(Dispatchers.IO) {
        require(sources.size <= 12) { "Choose at most 12 feeds" }
        val validSources = sources.filter { safeHttpsUrl(it.url) != null }.distinctBy { it.url }
        val signature = validSources.joinToString("|") { "${it.url}:${it.title}:${it.category}" }
        val previousStatus = cache.getString("readingStatus", "").orEmpty()
        if (!refresh && !readingRefreshDue(System.currentTimeMillis(), cache.getLong("editionTime", 0), cache.getLong("editionAttempt", 0), previousStatus.isNotBlank(), cache.getString("sources", null) == signature)) {
            mutableReadingStatus.value = previousStatus
            return@withContext cachedStories()
        }
        data class SourceEdition(val stories: List<Story>, val refreshed: Boolean)
        val results = coroutineScope {
            validSources.map { source -> async {
                val key = "feed:${source.url}"
                fun stale() = SourceEdition(decodeStories(cache.getString(key, null)).map { it.copy(source = source.title, category = source.category) }, false)
                try {
                    val parsed = FeedParser.parse(fetch(source.url), source)
                    // A malformed/empty refresh cannot erase the last readable edition.
                    if (parsed.isNotEmpty()) {
                        cache.edit().putString(key, encodeStories(parsed.take(60)).toString()).apply()
                        SourceEdition(parsed, true)
                    } else stale()
                } catch (error: IOException) {
                    stale()
                } catch (error: JSONException) {
                    stale()
                } catch (error: IllegalArgumentException) {
                    stale()
                }
            } }.awaitAll()
        }
        val edition = selectEdition(results.flatMap { it.stories })
        val failed = results.count { !it.refreshed } + sources.distinctBy { it.url }.count { safeHttpsUrl(it.url) == null }
        val status = when {
            failed == 0 -> ""
            edition.isEmpty() -> "Could not refresh reading sources. Check your connection and feed URLs, then try again."
            else -> "$failed reading sources could not refresh. Saved articles are shown where available."
        }
        val editor = cache.edit().putString("edition", encodeStories(edition).toString()).putString("sources", signature)
            .putLong("editionAttempt", System.currentTimeMillis()).putString("readingStatus", status)
        if (failed == 0) editor.putLong("editionTime", System.currentTimeMillis())
        editor.apply()
        mutableReadingStatus.value = status
        edition
    }

    suspend fun loadCalendar(): CalendarEntry? = withContext(Dispatchers.IO) {
        if (appContext.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return@withContext null
        val now = System.currentTimeMillis()
        val localToday = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, localToday.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
            ContentUris.appendId(it, now + 90L * 24 * 60 * 60_000)
        }.build()
        try {
            appContext.contentResolver.query(uri,
                arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY),
                "${CalendarContract.Instances.STATUS} != ? AND ${CalendarContract.Instances.VISIBLE} = 1",
                arrayOf(CalendarContract.Events.STATUS_CANCELED.toString()), "${CalendarContract.Instances.BEGIN} ASC")?.use { cursor ->
                while (cursor.moveToNext()) {
                    val start = cursor.getLong(1)
                    val allDay = cursor.getInt(2) != 0
                    if (allDay) {
                        // CalendarContract stores all-day dates at UTC midnight, not device midnight.
                        val date = Instant.ofEpochMilli(start).atZone(ZoneOffset.UTC).toLocalDate()
                        if (date >= localToday) return@withContext CalendarEntry(cursor.getString(0).orEmpty().ifBlank { "Untitled event" }, date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(), true)
                    } else if (start >= now) return@withContext CalendarEntry(cursor.getString(0).orEmpty().ifBlank { "Untitled event" }, start, false)
                }
            }
        } catch (_: SecurityException) { /* Permission can be revoked while querying. */ }
        null
    }

    private fun decodeStories(value: String?): List<Story> = runCatching {
        val array = JSONArray(value ?: "[]")
        (0 until array.length()).mapNotNull { index ->
            val item = array.getJSONObject(index)
            val url = safeHttpsUrl(item.getString("url")) ?: return@mapNotNull null
            Story(item.getString("id"), item.getString("title"), url, item.getString("source"), item.getString("category"), item.optLong("publishedAt"), item.optString("imageUrl").takeIf { it.isNotBlank() }?.let(::safeHttpsUrl))
        }
    }.getOrDefault(emptyList())

    private fun encodeStories(stories: List<Story>) = JSONArray().also { array -> stories.forEach { story ->
        array.put(JSONObject().put("id", story.id).put("title", story.title).put("url", story.url).put("source", story.source).put("category", story.category).put("publishedAt", story.publishedAt).put("imageUrl", story.imageUrl.orEmpty()))
    } }

    private fun weatherDescription(code: Int): String = when (code) {
        0 -> "Clear sky"
        1 -> "Mainly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain showers"
        85, 86 -> "Snow showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Weather code $code"
    }
}

/** HTTPS only, bounded redirects, compressed/declared bodies bounded after decoding. */
internal fun fetch(address: String): String = fetchBytes(address).toString(Charsets.UTF_8)

internal fun fetchBytes(address: String): ByteArray {
    var next = safeHttpsUrl(address) ?: throw IOException("Only public HTTPS sources are supported")
    repeat(4) {
        val connection = URI(next).toURL().openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "PersonalLauncher/0.1 RSS reader")
            connection.setRequestProperty("Accept", "application/rss+xml, application/atom+xml, application/json, text/xml, */*")
            connection.setRequestProperty("Accept-Encoding", "identity")
            if (connection.responseCode in listOf(301, 302, 303, 307, 308)) {
                val location = connection.getHeaderField("Location") ?: throw IOException("Missing redirect")
                next = safeHttpsUrl(URI(next).resolve(location).toString()) ?: throw IOException("Unsafe redirect")
            } else {
                if (connection.responseCode !in 200..299) throw IOException("Source returned HTTP ${connection.responseCode}")
                if (connection.contentLengthLong > 2_000_000) throw IOException("Source exceeds 2 MB limit")
                val bytes = connection.inputStream.use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    val deadline = System.nanoTime() + 15_000_000_000L
                    while (true) {
                        if (System.nanoTime() > deadline) throw IOException("Source took too long")
                        val count = input.read(buffer)
                        if (count < 0) break
                        if (output.size() + count > 2_000_000) throw IOException("Source exceeds 2 MB limit")
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                }
                if (bytes.size > 2_000_000) throw IOException("Source exceeds 2 MB limit")
                return bytes
            }
        } finally { connection.disconnect() }
    }
    throw IOException("Too many redirects")
}
