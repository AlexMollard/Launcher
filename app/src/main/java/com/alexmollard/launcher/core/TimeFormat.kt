package com.alexmollard.launcher.core

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Clock format: "system" follows Android's 12/24-hour setting; "12" and "24" force one. */
object TimeFormat {
    fun use24(setting: String, system24: Boolean): Boolean = when (setting) {
        "12" -> false
        "24" -> true
        else -> system24
    }
    /** "16:05" or "4:05 pm". */
    fun time(at: Long, use24: Boolean, zone: ZoneId = ZoneId.systemDefault(), locale: Locale = Locale.getDefault()): String =
        format(at, if (use24) "HH:mm" else "h:mm a", zone, locale)
    /** "16" or "4 pm", for hour labels. */
    fun hour(at: Long, use24: Boolean, zone: ZoneId = ZoneId.systemDefault(), locale: Locale = Locale.getDefault()): String =
        format(at, if (use24) "HH" else "h a", zone, locale)
    /** A date pattern followed by the time, e.g. "d MMM" -> "21 Dec, 4:05 pm". */
    fun dateTime(at: Long, datePattern: String, use24: Boolean, zone: ZoneId = ZoneId.systemDefault(), locale: Locale = Locale.getDefault()): String =
        format(at, "$datePattern, " + if (use24) "HH:mm" else "h:mm a", zone, locale)
    private fun format(at: Long, pattern: String, zone: ZoneId, locale: Locale): String =
        Instant.ofEpochMilli(at).atZone(zone).format(DateTimeFormatter.ofPattern(pattern, locale)).replace("AM", "am").replace("PM", "pm")
}
