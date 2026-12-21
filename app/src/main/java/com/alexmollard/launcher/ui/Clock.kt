package com.alexmollard.launcher.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.alexmollard.launcher.core.TimeFormat

/** The resolved 12/24-hour choice; composables that read it repaint when the setting or Android's own format changes. */
object Clock {
    var use24 by mutableStateOf(true)
    fun time(at: Long) = TimeFormat.time(at, use24)
    fun hour(at: Long) = TimeFormat.hour(at, use24)
    fun dateTime(at: Long, datePattern: String) = TimeFormat.dateTime(at, datePattern, use24)
}
