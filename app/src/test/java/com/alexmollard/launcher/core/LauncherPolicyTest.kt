package com.alexmollard.launcher.core

import org.junit.Assert.*
import org.junit.Test

class LauncherPolicyTest {
    private val apps = (1..6).map { AppEntry("$it", "pkg$it", "Activity", "App $it", "Other") }
    @Test fun intentionallyEmptyDockStaysEmpty() { assertTrue(Rules.favourites(apps, emptyList()).isEmpty()) }
    @Test fun unconfiguredDockGetsFourDistinctDefaults() { assertEquals(4, Rules.favourites(apps, null).distinctBy { it.id }.size) }
    @Test fun chosenOrderSurvivesMissingApp() { assertEquals(listOf("3", "1"), Rules.favourites(apps, listOf("3", "missing", "1")).map { it.id }) }
    @Test fun oldMissingOrDifferentCityWeatherIsRefreshed() {
        assertTrue(Rules.weatherRefreshDue("Sydney", "Sydney", 1, 2_000_000, false))
        assertTrue(Rules.weatherRefreshDue("Sydney", null, 0, 1000, false))
        assertTrue(Rules.weatherRefreshDue("Sydney", "Melbourne", 1000, 2000, false))
    }
    @Test fun recentWeatherIsCachedUnlessExplicitlyRefreshed() {
        assertFalse(Rules.weatherRefreshDue("Sydney", "Sydney", 1000, 2000, false))
        assertTrue(Rules.weatherRefreshDue("Sydney", "Sydney", 1000, 2000, true))
    }
}
