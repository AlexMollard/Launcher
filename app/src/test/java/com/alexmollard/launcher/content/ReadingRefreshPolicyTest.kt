package com.alexmollard.launcher.content

import org.junit.Assert.*
import org.junit.Test

class ReadingRefreshPolicyTest {
    @Test fun `healthy edition stays cached for thirty minutes`() {
        assertFalse(readingRefreshDue(2_000_000, 1_000_000, 1_000_000, false, true))
        assertTrue(readingRefreshDue(3_000_000, 1_000_000, 1_000_000, false, true))
    }
    @Test fun `stale edition retries after thirty seconds despite recent success`() {
        assertFalse(readingRefreshDue(1_020_000, 1_000_000, 1_000_000, true, true))
        assertTrue(readingRefreshDue(1_031_000, 1_000_000, 1_000_000, true, true))
    }
    @Test fun `first launch failure retries after short backoff without success timestamp`() {
        assertFalse(readingRefreshDue(1_020_000, 0, 1_000_000, true, true))
        assertTrue(readingRefreshDue(1_031_000, 0, 1_000_000, true, true))
    }
    @Test fun `new source configuration refreshes immediately`() {
        assertTrue(readingRefreshDue(1_001_000, 1_000_000, 1_000_000, false, false))
        assertTrue(readingRefreshDue(1_001_000, 1_000_000, 1_000_000, true, false))
    }
    @Test fun `clock rollback cannot indefinitely suppress refresh`() {
        assertTrue(readingRefreshDue(900_000, 1_000_000, 1_000_000, true, true))
        assertTrue(readingRefreshDue(900_000, 1_000_000, 1_000_000, false, true))
    }
}
