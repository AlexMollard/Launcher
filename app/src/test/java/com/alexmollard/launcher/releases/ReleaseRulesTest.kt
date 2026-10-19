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
    @Test fun groupsOnlyMatchingPublisherAndExactTitleWithoutDroppingLinks() {
        val first = Story("one", "Introducing Model 3.1", "https://lab.example/a", "Lab", "AI", 1, null)
        val duplicate = first.copy(id = "two", title = "  Introducing   Model 3.1 ", url = "https://lab.example/b", publishedAt = 2)
        val version = first.copy(id = "version", title = "Introducing Model 3.2", publishedAt = 3)
        val otherLab = first.copy(id = "other", source = "Another lab", publishedAt = 4)
        val grouped = groupReleases(listOf(first, duplicate, version, otherLab), emptySet(), true)
        assertEquals(3, grouped.size)
        assertEquals(setOf("one", "two", "version", "other"), grouped.flatMap { it.entries }.map { it.id }.toSet())
        assertEquals(listOf(duplicate, first), grouped.single { it.entries.size == 2 }.entries)
    }
    @Test fun unreadGroupsRetainReadLinksAndDisappearOnlyAfterExplicitRead() {
        val first = Story("one", "Introducing Model 3", "https://lab.example/a", "Lab", "AI", 1, null)
        val second = first.copy(id = "two", url = "https://lab.example/b", publishedAt = 2)
        val before = groupReleases(listOf(first, second), setOf("one"), false)
        assertEquals(2, before.single().entries.size)
        assertEquals(1, before.single().unreadCount)
        assertTrue(groupReleases(listOf(first, second), setOf("one", "two"), false).isEmpty())
        assertEquals(1, groupReleases(listOf(first, second), setOf("one", "two"), true).size)
    }
}
