package com.alexmollard.launcher.core

import org.junit.Assert.*
import org.junit.Test

class LauncherPolicyTest {
    private val apps = (1..6).map { AppEntry("$it", "pkg$it", "Activity", "App $it", "Other") }
    @Test fun intentionallyEmptyDockStaysEmpty() { assertTrue(Rules.favourites(apps, emptyList()).isEmpty()) }
    @Test fun unconfiguredDockGetsFiveDistinctDefaults() { assertEquals(5, Rules.favourites(apps, null).distinctBy { it.id }.size) }
    @Test fun fifthFavouritePersistsInChosenOrderAndSixthIsExcluded() {
        assertEquals(listOf("5", "3", "1", "4", "2"), Rules.favourites(apps, listOf("5", "3", "1", "4", "2", "6")).map { it.id })
    }
    @Test fun existingFourFavouritesAreNotSilentlyChanged() {
        assertEquals(listOf("3", "1", "4", "2"), Rules.favourites(apps, listOf("3", "1", "4", "2")).map { it.id })
    }
    @Test fun dockDragMovesAcrossSlotsWithoutDroppingApps() {
        val ids = listOf("1", "2", "3", "4", "5")
        assertEquals(listOf("2", "3", "4", "5", "1"), Rules.moveFavourite(ids, 0, 4))
        assertEquals(ids, Rules.moveFavourite(ids, -1, 2))
        assertEquals(ids, Rules.moveFavourite(ids, 2, 5))
        assertEquals(ids, Rules.moveFavourite(ids, 2, 2))
    }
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
    @Test fun panelPinsKeepSavedOrderAndDoNotDependOnHistory() {
        assertEquals(listOf("3", "1"), Rules.pinned(apps, listOf("3", "missing", "1", "3")).map { it.id })
        assertTrue(Rules.pinned(apps, emptyList()).isEmpty())
        val many = (1..20).map { AppEntry("$it", "pkg$it", "Activity", "App $it", "Other") }
        assertEquals(12, Rules.pinned(many, many.map { it.id }).size)
    }
    @Test fun narrowPanelTracksItsOwnWidthInBothDirections() {
        assertTrue(DrawerRules.horizontal(Page.Pins))
        assertTrue(DrawerRules.horizontal(Page.Space))
        assertFalse(DrawerRules.horizontal(Page.Apps))
        assertEquals(-88f, DrawerRules.axisDelta(Page.Pins, -88f, 0f))
        assertEquals(-88f, DrawerRules.axisDelta(Page.Space, 88f, 0f))
        assertEquals(-88f, DrawerRules.axisDelta(Page.Apps, 0f, -88f))
        assertEquals(176f, DrawerRules.extent(Page.Pins, 400f, 800f, 176f))
        assertEquals(400f, DrawerRules.extent(Page.Space, 400f, 800f, 176f))
        assertEquals(800f, DrawerRules.extent(Page.Recents, 400f, 800f, 176f))
        assertEquals(.5f, DrawerRules.progress(0f, -88f, DrawerRules.extent(Page.Pins, 400f, 800f, 176f)))
        assertEquals(.5f, DrawerRules.progress(1f, 88f, DrawerRules.extent(Page.Pins, 400f, 800f, 176f)))
    }
}
