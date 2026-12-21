package com.alexmollard.launcher.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexmollard.launcher.core.AppEntry
import androidx.compose.foundation.lazy.items
import com.alexmollard.launcher.MainActivity
import com.alexmollard.launcher.content.City
import com.alexmollard.launcher.content.FeedSource
import com.alexmollard.launcher.content.Weather
import com.alexmollard.launcher.content.safeHttpsUrl
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

@Composable fun SettingsScreen(activity: MainActivity, p: Palette, weather: Weather?, refreshWeather: () -> Unit, back: () -> Unit, refreshNews: () -> Unit, message: (String) -> Unit, initialSection: String = "", apps: List<AppEntry> = emptyList()) {
    val scope = rememberCoroutineScope()
    val store = activity.store
    val revision by store.revision.collectAsState()
    val currentTheme = remember(revision) { store.theme }
    val sources = remember(revision) { store.feedSources ?: activity.content.defaultSources }
    val bookmarks = remember(revision) { store.bookmarks }
    val selectedCity = remember(revision) { store.city }
    var cityQuery by remember { mutableStateOf("") }
    var cities by remember { mutableStateOf(emptyList<City>()) }
    var findingCity by remember { mutableStateOf(false) }
    var sourceDialog by remember { mutableStateOf(false) }
    var sourceName by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Graphics") }
    var sourceError by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    var weatherPicker by remember { mutableStateOf(false) }
    var weatherQuery by remember { mutableStateOf("") }
    var hiddenPicker by remember { mutableStateOf(false) }
    val weatherApp = remember(revision) { store.weatherApp }
    val hiddenRecents = remember(revision) { store.hiddenRecents }
    var section by rememberSaveable(initialSection) { mutableStateOf(initialSection) }
    fun goBack() { if (section.isNotBlank()) section = "" else back() }
    BackHandler(onBack = ::goBack)
    val title = when (section) {
        "appearance" -> "Appearance"
        "weather" -> "Weather"
        "space" -> "Your space"
        "apps" -> "Apps & gestures"
        "reading" -> "Reading sources"
        "saved" -> "Saved stories"
        else -> "Settings"
    }
    Box(Modifier.fillMaxSize().background(p.surface)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 24.dp, top = 10.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = ::goBack) { Icon(Icons.Outlined.ArrowBack, "Back", tint = p.ink) }
                Text(title, color = p.ink, fontFamily = FontFamily.Serif, fontSize = 27.sp, lineHeight = 35.sp)
            }
            Crossfade(targetState = section, modifier = Modifier.weight(1f), animationSpec = tween(160), label = "Settings section") { shownSection ->
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (shownSection) {
                        "appearance" -> item { AppearanceSettings(activity, p, currentTheme, store.wallpaperUri) }
                        "weather" -> {
                            item { MenuAction("Weather app", onClick = { weatherQuery = ""; weatherPicker = true },
                                subtitle = if (weatherApp.isBlank()) "Automatic · Samsung Weather when available" else apps.firstOrNull { it.id == weatherApp }?.label ?: "Selected app unavailable",
                                icon = Icons.Outlined.OpenInNew) }
                            item {
                                MenuLabel("HOME WEATHER")
                                Text(selectedCity?.name ?: "Choose your city", color = p.ink, fontSize = 21.sp)
                                weather?.let { current ->
                                    Text("${current.temperature.toInt()}° · ${current.description}\nUpdated ${Instant.ofEpochMilli(current.fetchedAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM, HH:mm"))}", color = p.muted, fontSize = 13.sp, lineHeight = 20.sp)
                                }
                            }
                            item {
                                OutlinedTextField(cityQuery, { cityQuery = it.take(120) }, label = { Text("City name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                MenuAction(if (findingCity) "Searching…" else "Find city", enabled = cityQuery.trim().length >= 2 && !findingCity, icon = Icons.Outlined.Search, showChevron = false, onClick = {
                                    findingCity = true
                                    scope.launch {
                                        try { cities = activity.content.searchCities(cityQuery); if (cities.isEmpty()) message("No matching cities found.") }
                                        catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                                        catch (_: Exception) { message("Couldn’t search cities. Check your connection.") }
                                        finally { findingCity = false }
                                    }
                                })
                            }
                            cities.forEach { city -> item {
                                MenuAction(city.name, icon = Icons.Outlined.Place, onClick = { store.city = city; cities = emptyList(); cityQuery = ""; message("Weather city updated") })
                            } }
                            if (selectedCity != null) item { MenuAction("Refresh weather", onClick = refreshWeather, icon = Icons.Outlined.Refresh, showChevron = false) }
                            item { MenuAction("Weather by Open-Meteo", onClick = { activity.open(Intent(Intent.ACTION_VIEW, Uri.parse("https://open-meteo.com/"))) }, icon = Icons.Outlined.OpenInNew) }
                        }
                        "space" -> {
                            item { QuietMessage("Calendar events, app widgets and a small reading edition, together in Your space.", p) }
                            item { MenuAction("Calendar access", onClick = activity::requestCalendar, subtitle = "Read-only access to your next appointment", icon = Icons.Outlined.CalendarMonth) }
                            item { MenuAction("Reading sources", onClick = { section = "reading" }, subtitle = "Choose what appears in Worth a look", icon = Icons.Outlined.Article) }
                            item { MenuAction("Saved stories", onClick = { section = "saved" }, subtitle = "Return to articles you bookmarked", icon = Icons.Outlined.Bookmarks) }
                            item { MenuLabel("APP WIDGETS"); QuietMessage("Add and arrange widgets from the Your space menu. Each widget keeps its own app’s settings.", p) }
                        }
                        "apps" -> {
                            item { MenuLabel("GESTURES") }
                            item { GestureHint("Swipe up", "Apps", p); GestureHint("Swipe right", "Your space", p); GestureHint("Swipe left", "Pinned apps", p); GestureHint("Swipe sideways in drawers", "Recents / Apps", p); GestureHint("Swipe down on Home", "Notifications", p); GestureHint("Hold a dock app", "App actions", p) }
                            item {
                                var lock by remember { mutableStateOf(activity.store.doubleTapLock) }
                                val running = com.alexmollard.launcher.platform.LockService.running
                                MenuAction("Double tap to lock", onClick = { lock = !lock; activity.store.doubleTapLock = lock },
                                    subtitle = when { !lock -> "Off"; running -> "On"; else -> "On · needs Launcher turned on in Accessibility" },
                                    icon = Icons.Outlined.Lock, showChevron = false, trailing = { Switch(lock, { lock = it; activity.store.doubleTapLock = it }) })
                                if (lock && !running) MenuAction("Open Accessibility settings", onClick = { activity.open(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                                    subtitle = "Turn on “Launcher · double tap to lock”. It reads nothing on screen.", icon = Icons.Outlined.Accessibility)
                            }
                            item { MenuLabel("APP HISTORY") }
                            item { MenuAction("Usage access", onClick = activity::requestUsageAccess, subtitle = if (activity.apps.hasUsageAccess()) "On · includes apps opened outside Launcher" else "Include apps opened outside Launcher", icon = Icons.Outlined.History) }
                            item { MenuAction("Clear app history", onClick = { confirmClear = true }, subtitle = "Remove Launcher’s local recent-app history", icon = Icons.Outlined.DeleteOutline, destructive = true, showChevron = false) }
                            item { MenuAction("Hidden from Recents", onClick = { hiddenPicker = true }, subtitle = "${hiddenRecents.size} apps · still visible in All apps", icon = Icons.Outlined.VisibilityOff) }
                            item { MenuLabel("HOME APP") }
                            item { MenuAction("Default home app", onClick = activity::chooseDefaultHome, subtitle = "Use Launcher when you return Home", icon = Icons.Outlined.Home) }
                        }
                        "reading" -> {
                            item { QuietMessage("Up to six stories per edition, balanced across your sources.", p) }
                            sources.forEach { source -> item {
                                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) { Text(source.title, color = p.ink, fontSize = 16.sp); Text(source.category, color = p.muted, fontSize = 12.sp) }
                                    IconButton(onClick = { store.feedSources = sources - source; refreshNews() }) { Icon(Icons.Outlined.DeleteOutline, "Remove ${source.title}", tint = p.muted) }
                                }
                            } }
                            item { MenuAction("Add a source", enabled = sources.size < 12, onClick = { sourceName = ""; sourceUrl = ""; sourceError = ""; sourceDialog = true }, subtitle = "RSS or Atom · ${sources.size} of 12", icon = Icons.Outlined.Add) }
                            item { MenuAction("Restore default sources", onClick = { store.feedSources = null; refreshNews() }, icon = Icons.Outlined.RestartAlt, showChevron = false) }
                        }
                        "saved" -> {
                            val saved = activity.content.savedStories(bookmarks)
                            if (saved.isEmpty()) item { QuietMessage("Bookmark a story in Your space to keep it here.", p) }
                            saved.forEach { story -> item {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(story.title, Modifier.weight(1f).clickable { activity.open(Intent(Intent.ACTION_VIEW, Uri.parse(story.url))) }.padding(vertical = 16.dp), color = p.ink, fontSize = 16.sp, lineHeight = 23.sp)
                                    IconButton(onClick = { store.bookmarks -= story.id }) { Icon(Icons.Outlined.BookmarkRemove, "Remove saved story", tint = p.muted) }
                                }
                            } }
                        }
                        else -> {
                            item { MenuAction("Appearance", onClick = { section = "appearance" }, subtitle = "Wallpapers & matching colours", icon = Icons.Outlined.Palette) }
                            item { MenuAction("Weather", onClick = { section = "weather" }, subtitle = selectedCity?.name ?: "Choose a city for Home", icon = Icons.Outlined.Cloud) }
                            item { MenuAction("Your space", onClick = { section = "space" }, subtitle = "Calendar, widgets & reading", icon = Icons.Outlined.Dashboard) }
                            item { MenuAction("Apps & gestures", onClick = { section = "apps" }, subtitle = "Navigation, recents & default Home", icon = Icons.Outlined.Apps) }
                            item { MenuAction("Reading sources", onClick = { section = "reading" }, subtitle = "${sources.size} sources in your edition", icon = Icons.Outlined.Article) }
                            item { MenuAction("Saved stories", onClick = { section = "saved" }, subtitle = "Your bookmarked articles", icon = Icons.Outlined.Bookmarks) }
                            item { Text("Launcher 0.1 · Local-first", Modifier.padding(top = 20.dp), color = p.muted, fontSize = 12.sp) }
                        }
                    }
                }
            }
        }
    }
    if (weatherPicker) LauncherSheet(onDismissRequest = { weatherPicker = false }, title = { Text("Weather app") }, text = {
        OutlinedTextField(weatherQuery, { weatherQuery = it }, label = { Text("Find an app") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        MenuAction("Automatic", onClick = { store.weatherApp = ""; weatherPicker = false }, subtitle = "Samsung Weather when available", showChevron = false)
        val matching = apps.filter { it.label.contains(weatherQuery, true) }.sortedBy { it.label.lowercase() }
        if (matching.isEmpty()) QuietMessage("No apps match your search.", p)
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
            items(matching, key = { it.id }) { app -> MenuAction(app.label, onClick = { store.weatherApp = app.id; weatherPicker = false }, showChevron = false,
                trailing = { if (weatherApp == app.id) Icon(Icons.Outlined.Check, "Selected") }) }
        }
    })
    if (hiddenPicker) LauncherSheet(onDismissRequest = { hiddenPicker = false }, title = { Text("Hidden from Recents") }, text = {
        val hidden = apps.filter { it.id in hiddenRecents }.sortedBy { it.label.lowercase() }
        if (hidden.isEmpty()) QuietMessage("No installed apps are hidden from Recents.", p)
        hidden.forEach { app -> MenuAction(app.label, onClick = { store.hiddenRecents -= app.id }, subtitle = "Tap to show in Recents again", icon = Icons.Outlined.Visibility, showChevron = false) }
    })
    if (sourceDialog) LauncherSheet(onDismissRequest = { sourceDialog = false }, title = { Text("Add a reading source") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(sourceName, { sourceName = it.take(80) }, label = { Text("Source name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(sourceUrl, { sourceUrl = it.take(1000) }, label = { Text("HTTPS feed URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            MenuLabel("CATEGORY")
            listOf("Games", "Graphics", "AI").forEach { name ->
                MenuAction(name, onClick = { category = name }, showChevron = false,
                    trailing = { if (category == name) Icon(Icons.Outlined.Check, "Selected", tint = p.accent) })
            }
            if (sourceError.isNotBlank()) Text(sourceError, color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = { Button(onClick = {
        if (sourceName.isBlank() || safeHttpsUrl(sourceUrl.trim()) == null) sourceError = "Enter a name and a valid public HTTPS feed URL."
        else {
            store.feedSources = ((store.feedSources ?: activity.content.defaultSources) + FeedSource(UUID.randomUUID().toString(), sourceName.trim(), sourceUrl.trim(), category)).distinctBy { it.url }.take(12)
            sourceDialog = false; refreshNews()
        }
    }) { Text("Add source") } }, dismissButton = { TextButton(onClick = { sourceDialog = false }) { Text("Cancel") } })
    if (confirmClear) LauncherSheet(onDismissRequest = { confirmClear = false }, title = { Text("Clear app history?") }, text = { Text("This only removes Launcher’s local history. New launches will start a fresh list.") }, confirmButton = { TextButton(onClick = { store.clearHistory(); confirmClear = false; message("App history cleared") }) { Text("Clear history") } }, dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } })
}

@Composable private fun GestureHint(gesture: String, destination: String, p: Palette) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        if (maxWidth < 320.dp || LocalDensity.current.fontScale > 1.3f) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(gesture, color = p.muted, fontSize = 14.sp, lineHeight = 20.sp)
                Text(destination, color = p.ink, fontSize = 14.sp, lineHeight = 20.sp)
            }
        } else Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(gesture, Modifier.weight(1f), color = p.muted, fontSize = 14.sp, lineHeight = 20.sp)
            Text(destination, Modifier.weight(1f), color = p.ink, fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.End)
        }
    }
}
