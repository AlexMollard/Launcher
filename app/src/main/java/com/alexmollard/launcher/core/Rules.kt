package com.alexmollard.launcher.core

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln

data class AppEntry(val id: String, val packageName: String, val className: String, val label: String, val group: String,
    val installedAt: Long = 0L, val originalLabel: String = label)
data class LaunchRecord(val appId: String, val lastUsed: Long, val count: Int)
data class TaskItem(val id: String, val text: String, val done: Boolean = false)
enum class Page { Home, Apps, Recents, Space, Pins }

object Rules {
    const val DOCK_CAPACITY = 5
    const val PINNED_APP_CAPACITY = 12
    fun favourites(apps: List<AppEntry>, saved: List<String>?): List<AppEntry> {
        if (saved != null) return saved.distinct().take(DOCK_CAPACITY).mapNotNull { id -> apps.find { it.id == id } }
        val preferred = listOf("instagram", "messag", "firefox", "ironvellum").mapNotNull { term ->
            apps.firstOrNull { it.packageName.contains(term, true) || it.label.contains(term, true) }
        }
        return (preferred + apps.filter { it.group in listOf("Social", "Everyday", "Fitness") } + apps).distinctBy { it.id }.take(DOCK_CAPACITY)
    }
    /** Saved dock ids keep their slot while the app is missing, so a reinstall returns it to the same place. */
    fun dockSlots(apps: List<AppEntry>, saved: List<String>?): List<AppEntry?> =
        saved?.distinct()?.take(DOCK_CAPACITY)?.map { id -> apps.find { it.id == id } } ?: favourites(apps, null)
    fun applyRenames(apps: List<AppEntry>, renames: Map<String, String>): List<AppEntry> =
        apps.map { app -> renames[app.id]?.takeIf { it.isNotBlank() }?.let { app.copy(label = it) } ?: app }
    fun idsForPackage(ids: Collection<String>, packageName: String): Set<String> =
        ids.filter { it.substringBefore('/') == packageName }.toSet()
    fun pinned(apps: List<AppEntry>, saved: List<String>): List<AppEntry> =
        saved.distinct().take(PINNED_APP_CAPACITY).mapNotNull { id -> apps.firstOrNull { it.id == id } }
    fun moveFavourite(ids: List<String>, from: Int, to: Int): List<String> {
        if (from !in ids.indices || to !in ids.indices || from == to) return ids
        return ids.toMutableList().apply { add(to, removeAt(from)) }
    }
    fun weatherRefreshDue(city: String, cachedCity: String?, fetchedAt: Long, now: Long, forced: Boolean): Boolean =
        forced || city != cachedCity || fetchedAt <= 0 || now - fetchedAt >= 15 * 60_000 || fetchedAt > now
    fun rank(apps: List<AppEntry>, history: List<LaunchRecord>, now: Long): List<AppEntry> {
        val records = history.groupBy { it.appId }.mapValues { (_, rows) ->
            LaunchRecord(rows.first().appId, rows.maxOf { it.lastUsed }, rows.maxOf { it.count })
        }
        val installed = apps.distinctBy { it.id }.filter { records.containsKey(it.id) }
        val newest = installed.maxByOrNull { records.getValue(it.id).lastUsed }?.id
        fun score(app: AppEntry): Double {
            val record = records.getValue(app.id)
            val age = (now - record.lastUsed).coerceAtLeast(0).toDouble()
            // Frequency may shift nearby entries by at most 30 seconds; old habits decay.
            val boost = (ln(record.count.coerceAtLeast(1).toDouble()) / ln(100.0)).coerceIn(0.0, 1.0) * 30_000 * exp(-age / 604_800_000)
            return record.lastUsed.toDouble() + boost
        }
        return installed.sortedWith(compareByDescending<AppEntry> { it.id == newest }.thenByDescending { score(it) }.thenBy { it.id })
    }

    fun gesture(startX: Float, startY: Float, dx: Float, dy: Float, width: Float, height: Float, bottomInset: Float): Page? {
        if (width <= 0 || height <= 0 || startX !in 0f..width || startY !in 0f..height || startY >= height - bottomInset.coerceAtLeast(0f)) return null
        if (dx > 8f && abs(dx) > abs(dy) * 1.5f) return Page.Space
        if (dx < -8f && abs(dx) > abs(dy) * 1.5f) return Page.Pins
        // Anywhere below the weather; Recents is a tab inside Apps, not a second invisible half.
        if (dy < -8f && abs(dy) > abs(dx) * 1.5f && startY >= HOME_TOP_ZONE_DP) return Page.Apps
        return null
    }
    const val HOME_TOP_ZONE_DP = 160f
    private const val DAY = 24 * 60 * 60_000L
    fun recentlyInstalled(apps: List<AppEntry>, now: Long): List<AppEntry> =
        apps.filter { it.installedAt in (now - 7 * DAY + 1)..now }.sortedByDescending { it.installedAt }
    /** Recents filter windows: today is since local midnight, a week is the last seven days. */
    fun usedWithin(records: List<LaunchRecord>, window: String, now: Long, midnight: Long): Set<String> = when (window) {
        "today" -> records.filter { it.lastUsed >= midnight }
        "week" -> records.filter { it.lastUsed >= now - 7 * DAY }
        else -> records
    }.map { it.appId }.toSet()
    fun ago(then: Long, now: Long): String {
        val minutes = ((now - then) / 60_000L).coerceAtLeast(0)
        return when {
            minutes < 1 -> "just now"
            minutes < 60 -> "${minutes}m ago"
            minutes < 24 * 60 -> "${minutes / 60}h ago"
            else -> "${minutes / (24 * 60)}d ago"
        }
    }
    fun <T> nextAfter(items: List<T>, current: T): T? =
        if (items.isEmpty()) null else items[(items.indexOf(current) + 1).mod(items.size)]
    /** Shows the alarm only when it rings within a day, so Home never advertises next week's alarm. */
    fun alarmDue(triggerAt: Long?, now: Long): Boolean = triggerAt != null && triggerAt > now && triggerAt - now <= 24 * 60 * 60_000L

    fun opensNotifications(startY: Float, dx: Float, dy: Float, height: Float, bottomInset: Float): Boolean =
        height > 0f && startY >= 0f && startY < height - bottomInset.coerceAtLeast(0f) && dy > 64f && abs(dy) > abs(dx) * 1.5f

    fun group(packageName: String, label: String, category: Int): String {
        val name = "$packageName $label".lowercase()
        return when {
            listOf("fitness", "workout", "ironvellum", "macrofactor", "health", "strava", "fitbit", "strong", "hevy").any(name::contains) -> "Fitness"
            category == 0 -> "Games"
            category == 1 || category == 2 || listOf("spotify", "youtube", "netflix", "music", "vlc", "audible").any(name::contains) -> "Media"
            category == 4 || listOf("instagram", "whatsapp", "discord", "telegram", "messaging", "messages", "facebook", "signal", "snapchat", "reddit").any(name::contains) -> "Social"
            category == 6 || listOf("maps", "uber", "transit", "waze", "tramtracker").any(name::contains) -> "Everyday"
            category == 7 || listOf("calendar", "notes", "notion", "office", "docs", "mail", "outlook", "todo").any(name::contains) -> "Everyday"
            listOf("browser", "firefox", "chrome", "internet", "camera", "phone", "dialer").any(name::contains) -> "Everyday"
            listOf("calculator", "settings", "files", "camera", "clock", "chatgpt", "claude").any(name::contains) -> "Tools"
            else -> "Other"
        }
    }
}
