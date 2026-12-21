package com.alexmollard.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Test

class SuggestedTest {
    private fun app(n: Int) = AppEntry("app$n", "pkg$n", "Activity", "App $n", "Other")
    private fun hours(vararg slots: Pair<Int, Int>) = List(24) { h -> slots.firstOrNull { it.first == h }?.second ?: 0 }

    @Test fun addHourStartsFromEmptyAndCounts() {
        val once = Rules.addHour(emptyList(), 8)
        assertEquals(24, once.size)
        assertEquals(1, once[8])
        assertEquals(2, Rules.addHour(once, 8)[8])
    }

    @Test fun mergeTakesTheLargerSlotAndKeepsOldRecords() {
        assertEquals(hours(1 to 3, 2 to 5), Rules.mergeHours(hours(1 to 3, 2 to 1), hours(1 to 2, 2 to 5)))
        assertEquals(hours(4 to 1), Rules.mergeHours(emptyList(), hours(4 to 1)))
        assertEquals(hours(4 to 1), Rules.mergeHours(hours(4 to 1), emptyList()))
    }

    @Test fun suggestsByTimeOfDayAndSkipsDockAndWeakOrMissingData() {
        val apps = (1..6).map(::app)
        val history = listOf(
            LaunchRecord("app1", 10, 9, hours(8 to 4)),          // strong at 8: 8
            LaunchRecord("app2", 20, 9, hours(7 to 2, 9 to 2)),   // either side of 8: 4
            LaunchRecord("app3", 30, 9, hours(8 to 1)),           // too weak: 2
            LaunchRecord("app4", 40, 9, hours(20 to 9)),          // evening only
            LaunchRecord("app5", 50, 9, hours(8 to 6)),           // in the dock
            LaunchRecord("app6", 60, 9),                          // saved before hours existed
            LaunchRecord("gone", 70, 9, hours(8 to 9)))           // uninstalled
        assertEquals(listOf("app1", "app2"), Rules.suggested(apps, history, 8, setOf("app5"), 4).map { it.id })
        assertEquals(listOf("app1"), Rules.suggested(apps, history, 8, setOf("app5"), 1).map { it.id })
        assertEquals(listOf("app4"), Rules.suggested(apps, history, 20, emptySet(), 4).map { it.id })
    }

    @Test fun wrapsAroundMidnight() {
        val history = listOf(LaunchRecord("app1", 10, 3, hours(23 to 3)))
        assertEquals(listOf("app1"), Rules.suggested(listOf(app(1)), history, 0, emptySet(), 4).map { it.id })
    }
}
