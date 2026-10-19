package com.alexmollard.launcher.tram

import org.junit.Assert.*
import org.junit.Test

class TramRulesTest {
    @Test fun dotNetTimestampOffsetIsNotAppliedTwice() {
        assertEquals(1792449775259L, TramRules.timestamp("/Date(1792449775259+1100)/"))
        assertEquals(1792449775259L, TramRules.timestamp("/Date(1792449775259-0500)/"))
        assertNull(TramRules.timestamp("not a time"))
        assertNull(TramRules.timestamp("/Date(999999999999999999999)/"))
    }
    @Test fun refreshAndStalenessHandleClockChangesAndMissingCache() {
        assertTrue(TramRules.refreshDue(0, 1000))
        assertFalse(TramRules.refreshDue(1000, 2000))
        assertTrue(TramRules.refreshDue(1000, 61000))
        assertTrue(TramRules.refreshDue(65000, 2000))
        assertTrue(TramRules.stale(1000, 122000))
        assertFalse(TramRules.stale(1000, 60000))
    }
    @Test fun smallProviderClockSkewDoesNotMarkFreshPredictionsUnavailable() {
        assertFalse(TramRules.refreshDue(2805, 2000))
        assertFalse(TramRules.stale(2805, 2000))
        assertTrue(TramRules.stale(65000, 2000))
    }
    @Test fun countdownIncludesOneMinuteEarlyBufferAndNeverShowsNegativeMinutes() {
        assertEquals("Due", TramRules.countdown(1000, 2000))
        assertEquals("Due", TramRules.countdown(61000, 2000))
        assertEquals("Due", TramRules.countdown(62001, 2000))
        assertEquals("Due", TramRules.countdown(121999, 2000))
        assertEquals("1 min", TramRules.countdown(122000, 2000))
        assertEquals("2 min", TramRules.countdown(241999, 2000))
        assertFalse(TramRules.upcoming(1000, 62000))
        assertTrue(TramRules.upcoming(1000, 61000))
    }
}
