package com.alexmollard.launcher.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherRulesTest {
    private val hour = 3_600_000L
    private val now = 10 * hour + 20 * 60_000L // 10:20
    private fun day(vararg chances: Int?, code: Int = 3) = chances.mapIndexed { i, c -> HourForecast((10 + i) * hour, 20.0, code, c) }
    private val label: (Long) -> String = { "${it / hour}h" }

    @Test fun dryAllDay() = assertEquals("Dry for the next day", WeatherRules.rainLine(day(*Array(25) { 10 }), now, label))

    @Test fun rainLater() = assertEquals("Rain likely from 13h", WeatherRules.rainLine(day(0, 10, 20, 60, 80), now, label))

    @Test fun rainingNowUntil() = assertEquals("Rain until 12h", WeatherRules.rainLine(day(90, 70, 20, 0), now, label))

    @Test fun rainingThroughout() = assertEquals("Rain for the next 4 hours", WeatherRules.rainLine(day(90, 90, 90, 90), now, label))

    @Test fun pastHoursIgnored() {
        val hours = listOf(HourForecast(8 * hour, 20.0, 61, 90), HourForecast(9 * hour, 20.0, 61, 90)) + day(0, 0, 0)
        assertEquals("Dry for the next 3 hours", WeatherRules.rainLine(hours, now, label))
    }

    @Test fun codeDecidesWhenChanceMissing() {
        assertEquals("Rain likely from 11h", WeatherRules.rainLine(listOf(HourForecast(10 * hour, 20.0, 3, null), HourForecast(11 * hour, 20.0, 63, null), HourForecast(12 * hour, 20.0, 3, null)), now, label))
    }

    @Test fun snowSaysSnow() = assertEquals("Snow for the next 3 hours", WeatherRules.rainLine(day(80, 80, 80, code = 73), now, label))

    @Test fun tooFewHours() = assertNull(WeatherRules.rainLine(day(0, 0), now, label))
}
