package com.alexmollard.launcher.releases

import android.content.Context
import com.alexmollard.launcher.content.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.io.IOException
import java.net.URI
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

internal data class ReleaseSource(val name: String, val url: String, val path: String? = null)
internal val releaseSources = listOf(
    ReleaseSource("OpenAI", "https://openai.com/news/rss.xml"),
    ReleaseSource("Google DeepMind", "https://deepmind.google/blog/rss.xml"),
    ReleaseSource("Google AI", "https://blog.google/technology/ai/rss/"),
    ReleaseSource("Mistral", "https://mistral.ai/news/rss"),
    ReleaseSource("Hugging Face", "https://huggingface.co/blog/feed.xml"),
    ReleaseSource("NVIDIA", "https://blogs.nvidia.com/feed/"),
    ReleaseSource("Anthropic", "https://www.anthropic.com/news", "/news/"),
    ReleaseSource("Meta AI", "https://ai.meta.com/blog/", "/blog/")
)

internal fun parseReleasePage(html: String, source: ReleaseSource): List<Story> {
    val doc = Jsoup.parse(html, source.url)
    return doc.select("a[href]").mapNotNull { link ->
        val url = safeHttpsUrl(link.absUrl("href")) ?: return@mapNotNull null
        val uri = URI(url)
        if (uri.host != URI(source.url).host || !uri.path.startsWith(source.path.orEmpty()) || uri.path.trimEnd('/') == source.path?.trimEnd('/')) return@mapNotNull null
        val title = (link.selectFirst("h2, h3, [class*=__title]")?.text() ?: link.text()).trim().take(300)
        if (!isModelAnnouncement(title)) return@mapNotNull null
        val date = link.selectFirst("time")?.text().orEmpty()
        val published = runCatching { LocalDate.parse(date, DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli() }.getOrDefault(0)
        Story(url.substringBefore('#').trimEnd('/'), title, url, source.name, "AI models", published, null)
    }.distinctBy { it.id }
}

internal class ReleaseRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("model_releases", Context.MODE_PRIVATE)
    private val mutex = Mutex()
    fun readIds(): Set<String> = prefs.getStringSet("read", emptySet()).orEmpty().toSet()
    fun markRead(id: String) { prefs.edit().putStringSet("read", readIds() + id).apply() }
    fun status(): String = prefs.getString("status", "Not checked yet").orEmpty()
    fun checkedAt(): Long = prefs.getLong("checked", 0)
    fun saved(): List<Story> = runCatching {
        val array = JSONArray(prefs.getString("items", "[]"))
        (0 until array.length()).mapNotNull { index ->
            val obj = array.getJSONObject(index)
            val url = safeHttpsUrl(obj.getString("url")) ?: return@mapNotNull null
            Story(obj.getString("id"), obj.getString("title"), url, obj.getString("source"), "AI models", obj.optLong("date"), null)
        }
    }.getOrDefault(emptyList())

    suspend fun refresh(force: Boolean = false): List<Story> = mutex.withLock { withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!force && now - prefs.getLong("attempt", 0) in 0 until 3_600_000) return@withContext saved()
        val results = coroutineScope { releaseSources.map { source -> async {
            try {
                val body = fetch(source.url)
                val stories = if (source.path == null) {
                    val parsed = FeedParser.parse(body, FeedSource(source.name, source.name, source.url, "AI models"))
                    if (parsed.isEmpty()) throw IOException("Unreadable feed")
                    parsed.filter { isModelAnnouncement(it.title) }
                } else {
                    // A changed or blocked index must be reported, not silently treated as no releases.
                    if (Jsoup.parse(body, source.url).select("a[href]").none { it.absUrl("href").contains(source.path) }) throw IOException("Unreadable index")
                    parseReleasePage(body, source)
                }
                source.name to stories
            } catch (cancel: CancellationException) { throw cancel }
              catch (_: Exception) { source.name to null }
        } }.awaitAll() }
        val merged = mergeReleases(saved(), results.flatMap { it.second.orEmpty() })
        val array = JSONArray()
        merged.forEach { s -> array.put(JSONObject().put("id", s.id).put("title", s.title).put("url", s.url).put("source", s.source).put("date", s.publishedAt)) }
        val failed = results.filter { it.second == null }.map { it.first }
        prefs.edit().putString("items", array.toString()).putLong("attempt", now).putLong("checked", now)
            .putString("status", if (failed.isEmpty()) "All ${releaseSources.size} sources checked" else "Could not check: ${failed.joinToString()}. Saved releases kept.").apply()
        merged
    } }
}
