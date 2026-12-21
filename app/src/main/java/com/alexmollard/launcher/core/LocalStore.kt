package com.alexmollard.launcher.core

import android.content.Context
import com.alexmollard.launcher.content.City
import com.alexmollard.launcher.content.FeedSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Keys a backup neither carries nor overwrites. */
private val DEVICE_ONLY = setOf("history", "forgotten", "lastBackup")

class LocalStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("launcher", Context.MODE_PRIVATE)
    private val changes = MutableStateFlow(0)
    val revision: StateFlow<Int> = changes
    private fun changed() { changes.value += 1 }
    private fun string(key: String, fallback: String = "") = preferences.getString(key, fallback).orEmpty()
    private fun put(key: String, value: String?) { preferences.edit().putString(key, value).apply(); changed() }
    private fun array(key: String): JSONArray = runCatching { JSONArray(string(key, "[]")) }.getOrDefault(JSONArray())
    private fun strings(key: String): List<String> = array(key).let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } }
    private fun putStrings(key: String, values: Collection<String>) = put(key, JSONArray(values.toList()).toString())

    var spaceOrder: List<String>
        get() = SpaceSections.order(strings("spaceOrder"))
        set(value) = putStrings("spaceOrder", SpaceSections.order(value))
    var hiddenSpaceSections: Set<String>
        get() = strings("hiddenSpaceSections").toSet().intersect(SpaceSection.entries.map { it.id }.toSet())
        set(value) = putStrings("hiddenSpaceSections", value.intersect(SpaceSection.entries.map { it.id }.toSet()))
    var selectedTramStop: String
        get() = string("selectedTramStop")
        set(value) = put("selectedTramStop", value.take(100))
    var tramStops: List<com.alexmollard.launcher.tram.TramStop>
        get() = runCatching {
            val a = array("tramStops")
            (0 until a.length()).map { a.getJSONObject(it).let { row ->
                com.alexmollard.launcher.tram.TramStop(row.getInt("number"), row.getString("name"), row.getInt("route"), row.getString("destination"), row.getBoolean("up"), row.optString("suburb"))
            } }.filter { it.number > 0 && it.route > 0 }.distinctBy { it.key }.take(3)
        }.getOrDefault(emptyList())
        set(value) = put("tramStops", JSONArray().also { a -> value.distinctBy { it.key }.take(3).forEach { stop ->
            a.put(JSONObject().put("number", stop.number).put("name", stop.name).put("route", stop.route).put("destination", stop.destination).put("up", stop.up).put("suburb", stop.suburb))
        } }.toString())
    var theme: String
        get() = string("theme", "warm")
        set(value) = put("theme", value.takeIf { it in setOf("warm", "cool", "light", "wallpaper") } ?: "warm")
    var wallpaperUri: String
        get() = string("wallpaperUri")
        set(value) = put("wallpaperUri", value)
    var favourites: List<String>
        get() = strings("favourites")
        set(value) = putStrings("favourites", value.distinct().take(Rules.DOCK_CAPACITY))
    val favouritesConfigured: Boolean get() = preferences.contains("favourites")
    // Keep the original storage key so existing pins survive moving out of Recents.
    var pinnedApps: List<String>
        get() = strings("recentsPins")
        set(value) = putStrings("recentsPins", value.distinct().take(Rules.PINNED_APP_CAPACITY))
    var weatherApp: String
        get() = string("weatherApp")
        set(value) = put("weatherApp", value)
    var hiddenRecents: Set<String>
        get() = strings("hiddenRecents").toSet()
        set(value) = putStrings("hiddenRecents", value)
    var compactGroups: Set<String>
        get() = strings("compactGroups").toSet()
        set(value) = putStrings("compactGroups", value)
    var groupOverrides: Map<String, String>
        get() = runCatching { JSONObject(string("groups", "{}")).let { obj -> obj.keys().asSequence().associateWith { obj.getString(it) } } }.getOrDefault(emptyMap())
        set(value) = put("groups", JSONObject(value).toString())
    var recentCards: Boolean
        get() = preferences.getBoolean("recentCards", false)
        set(value) { preferences.edit().putBoolean("recentCards", value).apply(); changed() }
    var city: City?
        get() = runCatching { JSONObject(string("city")).let { City(it.getString("name"), it.getDouble("lat"), it.getDouble("lon")) } }.getOrNull()
        set(value) = put("city", value?.let { JSONObject().put("name", it.name).put("lat", it.latitude).put("lon", it.longitude).toString() })
    var feedSources: List<FeedSource>?
        get() = if (!preferences.contains("feeds")) null else runCatching {
            val a = array("feeds")
            (0 until a.length()).map { a.getJSONObject(it).let { row -> FeedSource(row.getString("id"), row.getString("title"), row.getString("url"), row.getString("category")) } }
        }.getOrDefault(emptyList())
        set(value) {
            if (value == null) { preferences.edit().remove("feeds").apply(); changed() }
            else put("feeds", JSONArray().also { a -> value.forEach { a.put(JSONObject().put("id", it.id).put("title", it.title).put("url", it.url).put("category", it.category)) } }.toString())
        }
    var bookmarks: Set<String>
        get() = strings("bookmarks").toSet()
        set(value) = putStrings("bookmarks", value)
    var hiddenApps: Set<String>
        get() = strings("hiddenApps").toSet()
        set(value) = putStrings("hiddenApps", value)
    var tramNames: Map<String, String>
        get() = runCatching { JSONObject(string("tramNames", "{}")).let { obj -> obj.keys().asSequence().associateWith { obj.getString(it) } } }.getOrDefault(emptyMap())
        set(value) = put("tramNames", JSONObject(value.filterValues { it.isNotBlank() }.mapValues { it.value.take(20) }).toString())
    var renames: Map<String, String>
        get() = runCatching { JSONObject(string("renames", "{}")).let { obj -> obj.keys().asSequence().associateWith { obj.getString(it) } } }.getOrDefault(emptyMap())
        set(value) = put("renames", JSONObject(value.filterValues { it.isNotBlank() }.mapValues { it.value.take(40) }).toString())
    private fun flag(key: String, fallback: Boolean) = preferences.getBoolean(key, fallback)
    private fun setFlag(key: String, value: Boolean) { preferences.edit().putBoolean(key, value).apply(); changed() }
    /** "system", "12" or "24"; see TimeFormat. */
    var clockFormat: String
        get() = string("clockFormat", "system")
        set(value) = put("clockFormat", value)
    /** Package name of the chosen icon pack, or blank for each app's own icon. */
    var iconPack: String
        get() = string("iconPack")
        set(value) = put("iconPack", value)
    var colourIcons: Boolean
        get() = flag("colourIcons", false)
        set(value) = setFlag("colourIcons", value)
    var pinsIconsOnly: Boolean
        get() = flag("pinsIconsOnly", false)
        set(value) = setFlag("pinsIconsOnly", value)
    /** "groups", "az" or "used". */
    var appsSort: String
        get() = string("appsSort", "groups").takeIf { it in setOf("groups", "az", "used") } ?: "groups"
        set(value) = put("appsSort", value)
    /** "today", "week" or "all". */
    var recentsWindow: String
        get() = string("recentsWindow", "all").takeIf { it in setOf("today", "week", "all") } ?: "all"
        set(value) = put("recentsWindow", value)
    var searchKeyboard: Boolean
        get() = flag("searchKeyboard", true)
        set(value) = setFlag("searchKeyboard", value)
    var doubleTapLock: Boolean
        get() = flag("doubleTapLock", false)
        set(value) = setFlag("doubleTapLock", value)
    var setupDone: Boolean
        get() = flag("setupDone", false)
        set(value) = setFlag("setupDone", value)
    var gesturesTried: Set<String>
        get() = strings("gesturesTried").toSet()
        set(value) = putStrings("gesturesTried", value)
    var lastBackup: Long
        get() = preferences.getLong("lastBackup", 0L)
        set(value) { preferences.edit().putLong("lastBackup", value).apply(); changed() }

    /** Drops every trace of an uninstalled package except dock slots, which stay open for a reinstall. */
    @Synchronized fun removePackage(packageName: String, removePins: Boolean) {
        fun gone(ids: Collection<String>) = Rules.idsForPackage(ids, packageName)
        hiddenApps = hiddenApps - gone(hiddenApps)
        hiddenRecents = hiddenRecents - gone(hiddenRecents)
        renames = renames.filterKeys { it !in gone(renames.keys) }
        groupOverrides = groupOverrides.filterKeys { it !in gone(groupOverrides.keys) }
        if (removePins) pinnedApps = pinnedApps - gone(pinnedApps)
        val stale = gone(history().map { it.appId })
        if (stale.isNotEmpty()) saveHistory(history().filterNot { it.appId in stale })
    }

    /** Every setting as one JSON object; caches live elsewhere, so this is the whole of the user's setup. */
    /** Settings only: app history is usage data, so it stays on the phone and survives a restore. */
    fun exportJson(): String = JSONObject().also { out ->
        preferences.all.filterKeys { it !in DEVICE_ONLY }.forEach { (key, value) -> when (value) {
            is String -> out.put(key, JSONObject().put("s", value))
            is Boolean -> out.put(key, JSONObject().put("b", value))
            is Long -> out.put(key, JSONObject().put("l", value))
            is Int -> out.put(key, JSONObject().put("i", value))
        } }
    }.put("_format", JSONObject().put("s", "launcher-backup-1")).toString()

    /** Replaces settings only when the file is a Launcher backup; returns false and changes nothing otherwise. */
    fun importJson(text: String): Boolean {
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return false
        if (root.optJSONObject("_format")?.optString("s") != "launcher-backup-1") return false
        val edit = preferences.edit()
        preferences.all.keys.filterNot { it in DEVICE_ONLY }.forEach(edit::remove)
        root.keys().forEach { key ->
            if (key == "_format" || key in DEVICE_ONLY) return@forEach
            val cell = root.optJSONObject(key) ?: return@forEach
            when {
                cell.has("s") -> edit.putString(key, cell.getString("s"))
                cell.has("b") -> edit.putBoolean(key, cell.getBoolean("b"))
                cell.has("l") -> edit.putLong(key, cell.getLong("l"))
                cell.has("i") -> edit.putInt(key, cell.getInt("i"))
            }
        }
        edit.putBoolean("setupDone", true).apply(); changed()
        return true
    }

    @Synchronized fun history(): List<LaunchRecord> = runCatching {
        val a = array("history")
        (0 until a.length()).map { a.getJSONObject(it).let { row ->
            val h = row.optJSONArray("h")?.let { h -> (0 until h.length()).map { i -> h.optInt(i).coerceAtLeast(0) } }?.takeIf { it.size == 24 }.orEmpty()
            LaunchRecord(row.getString("id"), row.getLong("at"), row.getInt("count").coerceAtLeast(1), h)
        } }
    }.getOrDefault(emptyList())
    private fun saveHistory(rows: Collection<LaunchRecord>) = put("history", JSONArray().also { a -> rows.forEach {
        val row = JSONObject().put("id", it.appId).put("at", it.lastUsed).put("count", it.count)
        if (it.hours.size == 24) row.put("h", JSONArray(it.hours))
        a.put(row)
    } }.toString())
    @Synchronized fun recordLaunch(appId: String, at: Long = System.currentTimeMillis()) {
        val rows = history().associateBy { it.appId }.toMutableMap()
        val old = rows[appId]
        rows[appId] = LaunchRecord(appId, maxOf(at, old?.lastUsed ?: 0), ((old?.count ?: 0).toLong() + 1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            Rules.addHour(old?.hours.orEmpty(), Rules.hourOf(at)))
        saveHistory(rows.values)
    }
    private fun forgotten(): Map<String, Long> = runCatching { JSONObject(string("forgotten", "{}")).let { o -> o.keys().asSequence().associateWith { o.getLong(it) } } }.getOrDefault(emptyMap())
    /** Removes one app from Recents until it is opened again; returns the record for Undo. */
    @Synchronized fun forget(appId: String, at: Long = System.currentTimeMillis()): LaunchRecord? {
        val old = history().firstOrNull { it.appId == appId }
        put("forgotten", JSONObject(forgotten() + (appId to at)).toString())
        saveHistory(history().filterNot { it.appId == appId })
        return old
    }
    @Synchronized fun unforget(record: LaunchRecord) {
        put("forgotten", JSONObject(forgotten() - record.appId).toString())
        saveHistory(history().filterNot { it.appId == record.appId } + record)
    }
    @Synchronized fun mergeUsage(records: List<LaunchRecord>) {
        val old = history()
        val cutoff = preferences.getLong("historyClearedAt", 0L)
        val forgotten = forgotten()
        val merged = (old + records.filter { it.lastUsed > cutoff && it.lastUsed > (forgotten[it.appId] ?: 0L) }).groupBy { it.appId }.map { (id, rows) -> LaunchRecord(id, rows.maxOf { it.lastUsed }, rows.maxOf { it.count }, rows.map { it.hours }.reduce(Rules::mergeHours)) }
        // Usage queries overlap: max avoids counting the same resumed activities repeatedly.
        if (old.toSet() != merged.toSet()) saveHistory(merged)
    }
    @Synchronized fun clearHistory() {
        preferences.edit().putLong("historyClearedAt", System.currentTimeMillis()).apply()
        saveHistory(emptyList())
    }
    @Synchronized fun tasks(): List<TaskItem> = runCatching {
        val a = array("tasks")
        (0 until a.length()).map { a.getJSONObject(it).let { row -> TaskItem(row.getString("id"), row.getString("text"), row.optBoolean("done")) } }
    }.getOrDefault(emptyList())
    private fun saveTasks(rows: List<TaskItem>) = put("tasks", JSONArray().also { a -> rows.forEach { a.put(JSONObject().put("id", it.id).put("text", it.text).put("done", it.done)) } }.toString())
    @Synchronized fun addTask(text: String) { if (text.isNotBlank()) saveTasks(tasks() + TaskItem(UUID.randomUUID().toString(), text.trim())) }
    @Synchronized fun updateTask(id: String, text: String) { if (text.isNotBlank()) saveTasks(tasks().map { if (it.id == id) it.copy(text = text.trim()) else it }) }
    @Synchronized fun toggleTask(id: String) = saveTasks(tasks().map { if (it.id == id) it.copy(done = !it.done) else it })
    @Synchronized fun deleteTask(id: String) = saveTasks(tasks().filterNot { it.id == id })
}
