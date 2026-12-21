package com.alexmollard.launcher.content

/** Plain-language rain timing from the hourly forecast. */
object WeatherRules {
    private const val HOUR = 3_600_000L
    /** Chance at which an hour counts as wet; WMO codes decide when the chance is missing. */
    const val LIKELY = 50

    fun wet(hour: HourForecast): Boolean =
        hour.rainChance?.let { it >= LIKELY } ?: (hour.code in 51..67 || hour.code in 71..86 || hour.code >= 95)

    private fun word(hour: HourForecast) = if (hour.code in 71..77 || hour.code in 85..86) "Snow" else "Rain"

    /**
     * "Rain likely from 3 pm", "Rain until 5 pm", "Rain for the next day" or "Dry for the next day",
     * over the hours from the current one onward. Null when there are too few hours to say.
     */
    fun rainLine(hours: List<HourForecast>, now: Long, time: (Long) -> String): String? {
        val ahead = hours.filter { it.at + HOUR > now }.sortedBy { it.at }
        if (ahead.size < 3) return null
        val span = if (ahead.size >= 24) "the next day" else "the next ${ahead.size} hours"
        val first = ahead.first()
        if (wet(first)) {
            val dry = ahead.firstOrNull { !wet(it) } ?: return "${word(first)} for $span"
            return "${word(first)} until ${time(dry.at)}"
        }
        val start = ahead.firstOrNull { wet(it) } ?: return "Dry for $span"
        return "${word(start)} likely from ${time(start.at)}"
    }
}
