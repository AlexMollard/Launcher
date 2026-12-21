package com.alexmollard.launcher.core

import org.junit.Assert.*
import org.junit.Test

class RulesTest {
    private fun app(n: Int) = AppEntry("app$n", "pkg$n", "Activity", "App $n", "Other")
    @Test fun historyKeepsMoreThanEightAndExcludesRemovedApps() {
        val apps = (1..24).map(::app)
        val history = (1..25).map { LaunchRecord("app$it", 10_000L + it, 1) }
        val ranked = Rules.rank(apps, history, 11_000)
        assertEquals(24, ranked.size)
        assertEquals("app24", ranked.first().id)
        assertEquals(24, ranked.distinctBy { it.id }.size)
    }
    @Test fun newestStaysFirstEvenWhenAnotherAppIsVeryFrequent() {
        val result = Rules.rank(listOf(app(1), app(2)), listOf(LaunchRecord("app1", 99_000, 1), LaunchRecord("app2", 98_000, 1000)), 100_000)
        assertEquals("app1", result.first().id)
    }
    @Test fun staleFrequencyDoesNotOvertakeRecentApps() {
        val result = Rules.rank((1..3).map(::app), listOf(LaunchRecord("app1", 100_000, 1), LaunchRecord("app2", 90_000, 1), LaunchRecord("app3", 1, 999)), 100_000_000)
        assertTrue(result.indexOf(app(2)) < result.indexOf(app(3)))
    }
    @Test fun swipeUpOpensAppsFromEitherHalfBelowTheWeather() {
        assertEquals(Page.Apps, Rules.gesture(80f, 700f, 5f, -180f, 400f, 800f, 24f))
        assertEquals(Page.Apps, Rules.gesture(320f, 700f, 5f, -180f, 400f, 800f, 24f))
        assertEquals(Page.Apps, Rules.gesture(200f, 300f, 0f, -180f, 400f, 800f, 24f))
        assertEquals(Page.Space, Rules.gesture(80f, 300f, 180f, 3f, 400f, 800f, 24f))
    }
    @Test fun swipeUpOnTheWeatherDoesNothing() {
        assertNull(Rules.gesture(200f, 100f, 0f, -180f, 400f, 800f, 24f))
    }
    @Test fun drawerDirectionIsKnownBeforeTheFingerIsReleased() {
        assertEquals(Page.Apps, Rules.gesture(80f, 700f, 0f, -16f, 400f, 800f, 24f))
        assertEquals(Page.Apps, Rules.gesture(320f, 700f, 0f, -16f, 400f, 800f, 24f))
    }
    @Test fun nextAfterWrapsAndStartsAtTheFirstForUnknown() {
        assertEquals("b", Rules.nextAfter(listOf("a", "b"), "a"))
        assertEquals("a", Rules.nextAfter(listOf("a", "b"), "b"))
        assertEquals("a", Rules.nextAfter(listOf("a", "b"), "custom"))
    }
    @Test fun alarmShowsOnlyWithinADay() {
        assertTrue(Rules.alarmDue(10_000L + 3_600_000L, 10_000L))
        assertFalse(Rules.alarmDue(10_000L + 25 * 3_600_000L, 10_000L))
        assertFalse(Rules.alarmDue(null, 10_000L))
        assertFalse(Rules.alarmDue(5_000L, 10_000L))
    }
    @Test fun spaceLivesOnTheLeftAndBeginsTrackingEarly() {
        assertEquals(Page.Space, Rules.gesture(80f, 300f, 16f, 0f, 400f, 800f, 24f))
        assertEquals(Page.Pins, Rules.gesture(300f, 300f, -180f, 0f, 400f, 800f, 24f))
        assertEquals(Page.Pins, Rules.gesture(300f, 300f, -16f, 0f, 400f, 800f, 24f))
    }
    @Test fun notificationsNeedADeliberateDownwardHomeSwipe() {
        assertTrue(Rules.opensNotifications(300f, 2f, 100f, 800f, 24f))
        assertFalse(Rules.opensNotifications(300f, 2f, -100f, 800f, 24f))
        assertFalse(Rules.opensNotifications(300f, 100f, 70f, 800f, 24f))
        assertFalse(Rules.opensNotifications(790f, 0f, 100f, 800f, 24f))
        assertFalse(Rules.opensNotifications(300f, 0f, 15f, 800f, 24f))
    }
    @Test fun shortDiagonalsAndSystemNavigationAreIgnored() {
        assertNull(Rules.gesture(80f, 790f, 0f, -180f, 400f, 800f, 24f))
        assertNull(Rules.gesture(80f, 700f, 5f, -4f, 400f, 800f, 24f))
        assertNull(Rules.gesture(80f, 700f, 120f, -130f, 400f, 800f, 24f))
    }
}

class AdditionalRulesTest {
    private fun app(n: Int) = AppEntry("app$n", "pkg$n", "Activity", "App $n", "Other")
    @org.junit.Test fun duplicateHistoryAndInstalledActivitiesAppearOnce() {
        val apps = listOf(app(1), app(1), app(2))
        val history = listOf(LaunchRecord("app1", 100, 1), LaunchRecord("app1", 200, 2))
        org.junit.Assert.assertEquals(listOf(app(1)), Rules.rank(apps, history, 300))
    }
    @org.junit.Test fun frequencyCanPromoteNearbyHistoryButNotNewest() {
        val history = listOf(LaunchRecord("app1", 100_000, 1), LaunchRecord("app2", 99_000, 1), LaunchRecord("app3", 98_000, 100))
        org.junit.Assert.assertEquals(listOf(app(1), app(3), app(2)), Rules.rank((1..3).map(::app), history, 101_000))
    }
    @org.junit.Test fun groupingUsesPlatformCategoryAndKnownApps() {
        org.junit.Assert.assertEquals("Games", Rules.group("example.game", "Adventure", 0))
        org.junit.Assert.assertEquals("Fitness", Rules.group("example.ironvellum", "Ironvellum", -1))
        org.junit.Assert.assertEquals("Social", Rules.group("com.instagram.android", "Instagram", -1))
        org.junit.Assert.assertEquals("Other", Rules.group("example.unknown", "Unknown", -1))
    }
    @org.junit.Test fun allInferredGroupsExistInTheDrawer() {
        val available = setOf("Social", "Everyday", "Fitness", "Games", "Media", "Tools", "Other")
        val names = listOf("unknown", "ironvellum", "macrofactor", "tramtracker", "firefox", "gmail", "instagram", "calendar", "maps", "calculator")
        names.forEach { name ->
            (-1..8).forEach { category ->
                val inferred = Rules.group("example.$name", name, category)
                org.junit.Assert.assertTrue("Missing drawer group for $name category $category: $inferred", inferred in available)
            }
        }
        org.junit.Assert.assertEquals("Fitness", Rules.group("com.sbs.diet", "MacroFactor", -1))
        org.junit.Assert.assertEquals("Everyday", Rules.group("com.yarratrams.tramtracker", "tramTracker", -1))
        org.junit.Assert.assertEquals("Everyday", Rules.group("org.mozilla.firefox", "Firefox", -1))
        org.junit.Assert.assertEquals("Everyday", Rules.group("com.google.android.gm", "Gmail", -1))
    }
    @org.junit.Test fun highOriginUpwardGestureDoesNotOpenDrawer() {
        org.junit.Assert.assertNull(Rules.gesture(50f, 100f, 0f, -100f, 400f, 800f, 24f))
    }
}
