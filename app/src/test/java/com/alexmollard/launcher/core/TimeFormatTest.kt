package com.alexmollard.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

class TimeFormatTest {
    private val utc = ZoneId.of("UTC")
    private val afternoon = ZonedDateTime.of(2026, 12, 21, 16, 5, 0, 0, utc).toInstant().toEpochMilli()
    private val midnight = ZonedDateTime.of(2026, 12, 21, 0, 30, 0, 0, utc).toInstant().toEpochMilli()

    @Test fun settingOverridesPhone() {
        assertEquals(true, TimeFormat.use24("system", true))
        assertEquals(false, TimeFormat.use24("system", false))
        assertEquals(false, TimeFormat.use24("12", true))
        assertEquals(true, TimeFormat.use24("24", false))
    }

    @Test fun formats() {
        assertEquals("16:05", TimeFormat.time(afternoon, true, utc, Locale.UK))
        assertEquals("4:05 pm", TimeFormat.time(afternoon, false, utc, Locale.US))
        assertEquals("12:30 am", TimeFormat.time(midnight, false, utc, Locale.US))
        assertEquals("4 pm", TimeFormat.hour(afternoon, false, utc, Locale.US))
        assertEquals("16", TimeFormat.hour(afternoon, true, utc, Locale.US))
        assertEquals("21 Dec, 4:05 pm", TimeFormat.dateTime(afternoon, "d MMM", false, utc, Locale.US))
    }
}
