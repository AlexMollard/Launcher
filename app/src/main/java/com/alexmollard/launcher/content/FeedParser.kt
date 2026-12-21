package com.alexmollard.launcher.content

import org.w3c.dom.Element
import org.xml.sax.InputSource
import org.xml.sax.SAXParseException
import org.xml.sax.helpers.DefaultHandler
import java.io.StringReader
import java.net.URI
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

data class FeedSource(val id: String, val title: String, val url: String, val category: String)
data class City(val name: String, val latitude: Double, val longitude: Double)
data class Story(val id: String, val title: String, val url: String, val source: String, val category: String, val publishedAt: Long, val imageUrl: String?)
/** rainChance is Open-Meteo's precipitation probability in percent, null when missing. */
data class HourForecast(val at: Long, val temperature: Double, val code: Int, val rainChance: Int? = null)
/** at is local midnight of the day. */
data class DayForecast(val at: Long, val code: Int, val high: Double, val low: Double, val rainChance: Int?)
data class Weather(val city: City, val temperature: Double, val description: String, val fetchedAt: Long, val uvMax: Double? = null, val hours: List<HourForecast> = emptyList(),
    val feelsLike: Double? = null, val days: List<DayForecast> = emptyList())
data class CalendarEntry(val title: String, val startMillis: Long, val allDay: Boolean)

internal object FeedParser {
    fun parse(xml: String, source: FeedSource): List<Story> {
        if (xml.length > 2_000_000 || xml.contains("<!DOCTYPE", ignoreCase = true) || xml.contains("<!ENTITY", ignoreCase = true)) return emptyList()
        return runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                isExpandEntityReferences = false
                // Android and desktop JAXP implementations differ in optional feature support.
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
                runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
            }
            val builder = factory.newDocumentBuilder().apply {
                setEntityResolver { _, _ -> InputSource(StringReader("")) }
                setErrorHandler(object : DefaultHandler() {
                    override fun error(e: SAXParseException) { throw e }
                    override fun fatalError(e: SAXParseException) { throw e }
                })
            }
            val doc = builder.parse(InputSource(StringReader(xml)))
            val all = doc.getElementsByTagNameNS("*", "item").let { if (it.length > 0) it else doc.getElementsByTagNameNS("*", "entry") }
            (0 until minOf(all.length, 200)).mapNotNull { index ->
                val entry = all.item(index) as? Element ?: return@mapNotNull null
                val children = (0 until entry.childNodes.length).mapNotNull { entry.childNodes.item(it) as? Element }
                fun text(vararg names: String) = children.firstOrNull { it.localName in names || it.tagName in names }?.textContent.orEmpty().trim()
                val title = text("title").replace(Regex("\\s+"), " ").take(300)
                val link = children.filter { it.localName == "link" || it.tagName == "link" }.firstOrNull { it.getAttribute("rel") in listOf("", "alternate") }
                val rawUrl = link?.getAttribute("href")?.ifBlank { link.textContent }?.trim().orEmpty()
                val url = resolve(source.url, rawUrl) ?: return@mapNotNull null
                if (title.isBlank()) return@mapNotNull null
                val date = text("published", "pubDate", "updated", "date")
                val time = runCatching { Instant.parse(date).toEpochMilli() }.getOrElse {
                    runCatching { ZonedDateTime.parse(date, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() }.getOrDefault(0L)
                }
                val media = entry.getElementsByTagNameNS("*", "thumbnail")
                val image = (media.item(0) as? Element)?.getAttribute("url")?.let { resolve(source.url, it) }
                    ?: children.firstOrNull { (it.localName == "enclosure" || it.localName == "content") && (it.getAttribute("type").startsWith("image/") || it.getAttribute("medium") == "image") }?.getAttribute("url")?.let { resolve(source.url, it) }
                Story(canonicalUrl(url), title, url, source.title, source.category, time, image
                    ?: articleImage(text("encoded", "description", "content", "summary"), url, embedded = true))
            }
        }.getOrDefault(emptyList())
    }

    private fun resolve(base: String, value: String): String? = if (value.isBlank()) null else runCatching { safeHttpsUrl(URI(base).resolve(value).toString()) }.getOrNull()
}

internal fun safeHttpsUrl(value: String): String? = runCatching {
    val uri = URI(value.trim())
    val host = uri.host?.lowercase(Locale.ROOT) ?: return null
    if (!uri.scheme.equals("https", ignoreCase = true) || uri.rawUserInfo != null || host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local") || host.startsWith("[") || host.matches(Regex("[0-9.]+")) || !host.contains('.')) return null
    uri.toASCIIString()
}.getOrNull()

private fun canonicalUrl(value: String): String = runCatching {
    val uri = URI(value)
    val query = uri.rawQuery?.split('&')?.filterNot { it.substringBefore('=').lowercase(Locale.ROOT).let { key -> key.startsWith("utm_") || key in setOf("fbclid", "gclid") } }?.sorted()?.joinToString("&")?.takeIf { it.isNotEmpty() }
    "https://${uri.rawAuthority.lowercase(Locale.ROOT)}${uri.rawPath.trimEnd('/')}" + (query?.let { "?$it" } ?: "")
}.getOrDefault(value)

/** Round-robin newest categories so prolific sources cannot consume the whole finite edition. */
internal fun selectEdition(stories: List<Story>, limit: Int = 6): List<Story> {
    val newest = stories.filter { safeHttpsUrl(it.url) != null && it.title.isNotBlank() }
        .sortedWith(compareByDescending<Story> { it.publishedAt }.thenBy { it.url })
        .distinctBy { canonicalUrl(it.url) }
        .distinctBy { it.title.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ") }
    val queues = newest.groupBy { it.category }.values.map { it.toMutableList() }
    val result = mutableListOf<Story>()
    while (result.size < limit.coerceIn(0, 6)) {
        var added = false
        for (queue in queues) {
            if (queue.isNotEmpty() && result.size < limit.coerceIn(0, 6)) {
                result += queue.removeAt(0)
                added = true
            }
        }
        if (!added) break
    }
    return result
}

/** Publisher metadata wins; feed body images are a fallback only inside the feed itself. */
internal fun articleImage(html: String, base: String, embedded: Boolean = false): String? {
    val doc = org.jsoup.Jsoup.parse(html, base)
    val metadata = doc.select("meta[property=og:image], meta[name=twitter:image]")
        .map { it.absUrl("content") }
    val candidates = metadata + if (embedded) doc.select("img[src]").map { it.absUrl("src") } else emptyList()
    return candidates.firstNotNullOfOrNull(::safeHttpsUrl)
}
