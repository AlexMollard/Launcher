package com.alexmollard.launcher.content

import org.junit.Assert.*
import org.junit.Test

class FeedParserTest {
    private val games = FeedSource("games", "Games", "https://example.org/feed", "Games")

    @Test fun `RSS resolves relative links and reads date and thumbnail`() {
        val xml = """<rss xmlns:media="http://search.yahoo.com/mrss/"><channel><item>
            <title>Shaders &amp; games</title><link>/article</link>
            <pubDate>Mon, 19 Oct 2026 10:00:00 GMT</pubDate>
            <media:thumbnail url="https://example.org/image.jpg"/>
            </item></channel></rss>"""
        val result = FeedParser.parse(xml, games).single()
        assertEquals("Shaders & games", result.title)
        assertEquals("https://example.org/article", result.url)
        assertEquals(1792404000000L, result.publishedAt)
        assertEquals("https://example.org/image.jpg", result.imageUrl)
    }

    @Test fun `Atom uses alternate link and ISO timestamp`() {
        val xml = """<feed xmlns="http://www.w3.org/2005/Atom"><entry><title>New release</title>
            <link rel="self" href="https://example.org/api"/><link rel="alternate" href="https://example.org/release"/>
            <updated>2026-10-19T10:00:00Z</updated></entry></feed>"""
        assertEquals("https://example.org/release", FeedParser.parse(xml, games).single().url)
        assertEquals(1792404000000L, FeedParser.parse(xml, games).single().publishedAt)
    }

    @Test fun `unsafe links and external entity documents cannot become stories`() {
        assertTrue(FeedParser.parse("<rss><channel><item><title>Bad</title><link>javascript:alert(1)</link></item></channel></rss>", games).isEmpty())
        assertTrue(FeedParser.parse("""<!DOCTYPE rss [<!ENTITY xxe SYSTEM "file:///etc/passwd">]><rss><channel><item><title>&xxe;</title><link>https://example.org</link></item></channel></rss>""", games).isEmpty())
        assertNull(safeHttpsUrl("https://user:pass@example.org/path"))
        assertNull(safeHttpsUrl("http://example.org"))
    }

    @Test fun `malformed source returns empty without poisoning other results`() {
        assertTrue(FeedParser.parse("<rss><broken", games).isEmpty())
        val valid = FeedParser.parse("<rss><channel><item><title>Good</title><link>https://example.org/good</link></item></channel></rss>", games)
        assertEquals(1, selectEdition(valid).size)
        assertTrue(selectEdition(emptyList()).isEmpty())
    }

    @Test fun `edition bounds deduplicates and balances categories despite a busy source`() {
        val busy = (0..20).map { story("game$it", "Games", 1000L - it) }
        val graphics = story("graphics", "Graphics", 1)
        val ai = story("ai", "AI", 2)
        val duplicate = busy.first().copy(url=busy.first().url + "?utm_source=feed#fragment")
        val edition = selectEdition(busy + duplicate + graphics + ai)
        assertEquals(6, edition.size)
        assertEquals(setOf("Games", "Graphics", "AI"), edition.map { it.category }.toSet())
        assertEquals(6, edition.map { it.id }.toSet().size)
        assertEquals("game0", edition.first().title)
    }

    @Test fun `feed embedded images resolve relative paths`() {
        val xml = """<rss><channel><item><title>Image</title><link>https://example.org/article</link><description><![CDATA[<img src="/photo.jpg">]]></description></item></channel></rss>"""
        assertEquals("https://example.org/photo.jpg", FeedParser.parse(xml, games).single().imageUrl)
    }
    @Test fun `publisher metadata supports entities relative URLs and rejects unsafe images`() {
        assertEquals("https://example.org/photo.jpg?a=1&b=2", articleImage("""<meta content='/photo.jpg?a=1&amp;b=2' property='og:image'>""", "https://example.org/story"))
        assertEquals("https://example.org/twitter.jpg", articleImage("""<meta property='og:image' content='http://unsafe.org/a'><meta name='twitter:image' content='/twitter.jpg'>""", "https://example.org/story"))
        assertNull(articleImage("<img src='/unrelated-ad.jpg'>", "https://example.org/story"))
    }

    private fun story(title: String, category: String, time: Long) =
        Story(title, title, "https://example.org/$title", "Example", category, time, null)
}
