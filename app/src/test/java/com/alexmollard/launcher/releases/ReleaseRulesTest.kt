package com.alexmollard.launcher.releases

import com.alexmollard.launcher.content.Story
import org.junit.Assert.*
import org.junit.Test

class ReleaseRulesTest {
    @Test fun announcementsAcceptKnownAndNewFamilies() {
        listOf("Introducing GPT-5", "Claude Sonnet 4.5", "Introducing Timestral", "Meet our new image model", "Qwen3 released", "Gemini 2.5 is available").forEach { assertTrue(it, isModelAnnouncement(it)) }
    }
    @Test fun avoidsGenericCorporateAndTutorialNews() {
        listOf("Anthropic opens Singapore office", "How to use GPT-5", "Mistral partners with NVIDIA", "Our new usage policy", "AI transforms accounting", "Building effective agents").forEach { assertFalse(it, isModelAnnouncement(it)) }
    }
    @Test fun retainsMissingAndUnreadEntriesAcrossRotatingFeeds() {
        val old = Story("old", "Introducing GPT-4", "https://openai.com/old", "OpenAI", "AI", 1, null)
        val next = old.copy(id = "next", title = "Introducing GPT-5", publishedAt = 2)
        assertEquals(listOf(next, old), mergeReleases(listOf(old), listOf(next, old)))
        assertEquals(listOf(old), mergeReleases(listOf(old), emptyList()))
    }
    @Test fun officialIndexExtractsTitlesWithoutDateAndRejectsOffsiteLinks() {
        val html = """<a href='/news/model'><time>Oct 1, 2026</time><span class='News__title'>Introducing Claude 5</span></a><a href='https://evil.example/news/a'>Introducing Claude 99</a>"""
        val result = parseReleasePage(html, ReleaseSource("Anthropic", "https://www.anthropic.com/news", "/news/"))
        assertEquals(1, result.size)
        assertEquals("Introducing Claude 5", result.single().title)
        assertTrue(result.single().publishedAt > 0)
    }
}
