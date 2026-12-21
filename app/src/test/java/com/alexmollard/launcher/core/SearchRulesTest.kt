package com.alexmollard.launcher.core

import org.junit.Assert.*
import org.junit.Test

class SearchRulesTest {
    private fun eval(s: String) = Calc.evaluate(s)

    @Test fun precedenceBracketsAndSymbols() {
        assertEquals(14.0, eval("2+3*4")!!, 1e-9)
        assertEquals(20.0, eval("(2+3)×4")!!, 1e-9)
        assertEquals(2.5, eval("10 ÷ 4")!!, 1e-9)
        assertEquals(-1.0, eval("2−3")!!, 1e-9)
        assertEquals(-6.0, eval("-2*3")!!, 1e-9)
    }
    @Test fun percentIsHundredths() {
        assertEquals(20.0, eval("200*10%")!!, 1e-9)
        assertEquals(0.5, eval("50%")!!, 1e-9)
    }
    @Test fun plainNumbersAndWordsAreNotSums() {
        assertNull(eval("42"))
        assertNull(eval("-5"))
        assertNull(eval("maps"))
        assertNull(eval("2+"))
        assertNull(eval("(2+3"))
        assertNull(eval("1/0"))
        assertNull(eval("2++"))
    }
    @Test fun formatDropsNoise() {
        assertEquals("0.3", Calc.format(0.1 + 0.2))
        assertEquals("14", Calc.format(14.0))
        assertEquals("0.3333333333", Calc.format(1.0 / 3))
    }
    @Test fun recentlyInstalledIsTheLastSevenDaysNewestFirst() {
        val day = 24 * 60 * 60_000L
        val now = 100 * day
        fun app(id: String, at: Long) = AppEntry("$id/.M", id, ".M", id, "Other", installedAt = at)
        val apps = listOf(app("old", now - 8 * day), app("new", now - day), app("newer", now - 60_000), app("unknown", 0))
        assertEquals(listOf("newer", "new"), Rules.recentlyInstalled(apps, now).map { it.packageName })
    }
    @Test fun recentsWindows() {
        val day = 24 * 60 * 60_000L
        val now = 10 * day + 5 * 3_600_000L
        val midnight = 10 * day
        val records = listOf(LaunchRecord("a", now - 3_600_000L, 1), LaunchRecord("b", now - 3 * day, 1), LaunchRecord("c", now - 9 * day, 1))
        assertEquals(setOf("a"), Rules.usedWithin(records, "today", now, midnight))
        assertEquals(setOf("a", "b"), Rules.usedWithin(records, "week", now, midnight))
        assertEquals(setOf("a", "b", "c"), Rules.usedWithin(records, "all", now, midnight))
    }
    @Test fun agoLabels() {
        assertEquals("just now", Rules.ago(1_000, 30_000))
        assertEquals("5m ago", Rules.ago(0, 5 * 60_000L))
        assertEquals("2h ago", Rules.ago(0, 2 * 3_600_000L + 1))
        assertEquals("3d ago", Rules.ago(0, 3 * 24 * 3_600_000L))
    }
}
