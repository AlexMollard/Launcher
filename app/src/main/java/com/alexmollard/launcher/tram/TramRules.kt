package com.alexmollard.launcher.tram

object TramRules {
    private val dotNetDate = Regex("^/Date\\((-?\\d+)(?:[+-]\\d{4})?\\)/$")
    fun timestamp(value: String): Long? = dotNetDate.matchEntire(value)?.groupValues?.get(1)?.toLongOrNull()
    fun refreshDue(fetched: Long, now: Long): Boolean = fetched <= 0 || fetched - now > 15_000 || now - fetched >= 60_000
    fun stale(fetched: Long, now: Long): Boolean = fetched <= 0 || fetched - now > 15_000 || now - fetched > 120_000
    fun selectedStop(stops: List<TramStop>, key: String): TramStop? = stops.firstOrNull { it.key == key } ?: stops.firstOrNull()
    /** A name you gave the journey (kept only on the phone), else "City" for the CBD terminus, else the destination. */
    fun journeyLabel(stop: TramStop, names: Map<String, String> = emptyMap()): String =
        names[stop.key] ?: if (stop.destination == "Flinders Street Station") "City" else stop.destination
    fun upcoming(arrival: Long, now: Long): Boolean = arrival >= now - 60_000
    // Show departures one minute early as a walking buffer; preserve provider timestamps.
    fun countdown(arrival: Long, now: Long): String {
        val minutes = (arrival - now) / 60_000 - 1
        return if (minutes <= 0) "Due" else "$minutes min"
    }
}

data class TramDirection(val route: Int, val destination: String, val up: Boolean)
data class TramStop(val number: Int, val name: String, val route: Int, val destination: String, val up: Boolean, val suburb: String = "") {
    val key: String get() = "$route:$number"
}
data class TramDeparture(val route: String, val destination: String, val arrival: Long, val realtime: Boolean, val disruption: Boolean)
data class TramSnapshot(val departures: List<TramDeparture>, val fetchedAt: Long)
