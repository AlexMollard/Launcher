package com.alexmollard.launcher.core

import com.alexmollard.launcher.proton.countsAsUnread
import org.junit.Assert.*
import org.junit.Test

class AppStateRulesTest {
    private fun app(n: Int, pkg: String = "pkg$n") = AppEntry("$pkg/.Main$n", pkg, ".Main$n", "App $n", "Other")

    @Test fun missingDockAppKeepsItsSlotOpen() {
        val apps = listOf(app(1), app(3))
        val slots = Rules.dockSlots(apps, listOf(app(1).id, app(2).id, app(3).id))
        assertEquals(listOf(app(1), null, app(3)), slots)
    }
    @Test fun unconfiguredDockFallsBackToDefaults() {
        assertEquals(Rules.favourites(listOf(app(1)), null), Rules.dockSlots(listOf(app(1)), null))
    }
    @Test fun renamesChangeTheLabelButKeepTheOriginal() {
        val renamed = Rules.applyRenames(listOf(app(1), app(2)), mapOf(app(1).id to "Mail", app(2).id to " "))
        assertEquals("Mail", renamed[0].label)
        assertEquals("App 1", renamed[0].originalLabel)
        assertEquals("App 2", renamed[1].label)
    }
    @Test fun packageMatchIsExactNotPrefix() {
        val ids = listOf("com.a/.Main", "com.a/.Other", "com.ab/.Main")
        assertEquals(setOf("com.a/.Main", "com.a/.Other"), Rules.idsForPackage(ids, "com.a"))
    }
    @Test fun onlyClearableStandaloneNotificationsCountAsUnread() {
        assertTrue(countsAsUnread(summary = false, ongoing = false, clearable = true))
        assertFalse(countsAsUnread(summary = true, ongoing = false, clearable = true))
        assertFalse(countsAsUnread(summary = false, ongoing = true, clearable = false))
    }
}
