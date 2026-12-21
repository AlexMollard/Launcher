package com.alexmollard.launcher.core

enum class SpaceSection(val id: String, val label: String) {
    TRAM("tram", "Trams"), CALENDAR("calendar", "Calendar"), HOURS("hours", "Next hours"), TASKS("tasks", "Today"),
    WIDGETS("widgets", "App widgets"), PROTON("proton", "Proton Mail"), RELEASES("releases", "AI model releases"), NEWS("news", "Worth a look")
}

object SpaceSections {
    fun order(saved: List<String>): List<String> {
        val defaults = SpaceSection.entries.map { it.id }
        return (saved.filter { it in defaults } + defaults).distinct()
    }
    fun visible(saved: List<String>, hidden: Set<String>): List<String> = order(saved).filterNot { it in hidden }
    fun move(saved: List<String>, id: String, delta: Int): List<String> {
        val ids = order(saved)
        val from = ids.indexOf(id)
        if (from < 0) return ids
        val to = (from.toLong() + delta).coerceIn(0L, ids.lastIndex.toLong()).toInt()
        return ids.toMutableList().apply { add(to, removeAt(from)) }
    }
}
