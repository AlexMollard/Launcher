package com.alexmollard.launcher.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

@Composable fun SettingsScreen(activity: MainActivity, p: Palette, weather: Weather?, refreshWeather: () -> Unit, back: () -> Unit, refreshNews: () -> Unit, message: (String) -> Unit) {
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
    Box(Modifier.fillMaxSize().backgroundForSettings(p)) {
        LazyColumn(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { PageHeader("Make it yours", p, back, back) }
            item {
                SectionLabel("APPEARANCE", p)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("warm" to "Warm", "cool" to "Cool", "light" to "Light").forEach { (key, name) -> FilterChip(selected = currentTheme == key, onClick = { store.theme = key }, label = { Text(name) }) }
                }
                FilterChip(selected = currentTheme == "wallpaper", onClick = { store.theme = "wallpaper" }, label = { Text("Wallpaper colours") })
                QuietMessage("Small icons, familiar layout. Long press an app to change its group or place it in your dock.", p)
                TextButton(onClick = activity::pickWallpaper) { Icon(Icons.Outlined.Wallpaper, null); Spacer(Modifier.width(8.dp)); Text("Choose wallpaper image") }
                if (store.wallpaperUri.isNotBlank()) TextButton(onClick = { store.wallpaperUri = "" }) { Text("Use current system wallpaper") }
                Text("The system wallpaper stays on Home. Choose its original image here to use the same blurred artwork across the other pages.", color = p.muted, fontSize = 12.sp, lineHeight = 18.sp)
            }
            item {
                SectionLabel("WEATHER", p)
                Text(selectedCity?.name ?: "Choose your city", color = p.ink)
                OutlinedTextField(cityQuery, { cityQuery = it }, label = { Text("City name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                TextButton(enabled = cityQuery.trim().length >= 2 && !findingCity, onClick = {
                    findingCity = true
                    scope.launch {
                        try { cities = activity.content.searchCities(cityQuery); if (cities.isEmpty()) message("No matching cities found.") }
                        catch (_: Exception) { message("Couldn’t search cities. Check your connection.") }
                        finally { findingCity = false }
                    }
                }) { Text(if (findingCity) "Searching…" else "Find city") }
                cities.forEach { city -> Text(city.name, Modifier.fillMaxWidth().clickable { store.city = city; cities = emptyList(); message("Weather city updated") }.padding(vertical = 12.dp), color = p.ink, fontSize = 13.sp) }
                weather?.let { weather ->
                    Text("${weather.temperature.toInt()}° · ${weather.description}\nUpdated ${Instant.ofEpochMilli(weather.fetchedAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM, HH:mm"))}", color = p.muted, fontSize = 12.sp)
                }
                if (selectedCity != null) TextButton(onClick = refreshWeather) { Text("Refresh weather") }
                TextButton(onClick = { activity.open(Intent(Intent.ACTION_VIEW, Uri.parse("https://open-meteo.com/"))) }) { Text("Weather by Open-Meteo") }
            }
            item {
                SectionLabel("YOUR DAY & APP HISTORY", p)
                TextButton(onClick = activity::requestCalendar) { Text("Allow read-only calendar access") }
                TextButton(onClick = activity::requestUsageAccess) { Text(if (activity.apps.hasUsageAccess()) "Manage Usage Access" else "Include apps opened outside Launcher") }
                QuietMessage("Without Usage Access, Recents remembers apps you open here. With access, it can include the rest of your rotation too.", p)
                TextButton(onClick = { confirmClear = true }) { Text("Clear app history") }
                TextButton(onClick = activity::chooseDefaultHome) { Text("Choose default home app") }
            }
            item {
                SectionLabel("READING SOURCES", p)
                sources.forEach { source ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(source.title, color = p.ink); Text(source.category, color = p.muted, fontSize = 12.sp) }
                        IconButton(onClick = { store.feedSources = sources - source; refreshNews() }) { Icon(Icons.Outlined.Close, "Remove ${source.title}", tint = p.muted) }
                    }
                }
                TextButton(enabled = sources.size < 12, onClick = { sourceName = ""; sourceUrl = ""; sourceError = ""; sourceDialog = true }) { Text("Add RSS or Atom source") }
                TextButton(onClick = { store.feedSources = null; refreshNews() }) { Text("Restore default sources") }
                QuietMessage("Up to six stories per edition, balanced across your sources. Articles open at their original publisher.", p)
            }
            item {
                SectionLabel("SAVED STORIES", p)
                val saved = activity.content.savedStories(bookmarks)
                if (saved.isEmpty()) QuietMessage("Bookmark a story in Your space to keep it here.", p)
                saved.forEach { story ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(story.title, Modifier.weight(1f).clickable { activity.open(Intent(Intent.ACTION_VIEW, Uri.parse(story.url))) }.padding(vertical = 10.dp), color = p.ink, fontSize = 14.sp)
                        IconButton(onClick = { store.bookmarks -= story.id }) { Icon(Icons.Outlined.BookmarkRemove, "Remove saved story", tint = p.muted) }
                    }
                }
            }
            item { Text("Launcher 0.1 · Local-first\nSwipe up left: Apps · up right: Recents\nSwipe left: Your space\nLong press wallpaper for alternative navigation.", color = p.muted, fontSize = 12.sp, lineHeight = 19.sp) }
        }
    }
    if (sourceDialog) LauncherSheet(onDismissRequest = { sourceDialog = false }, title = { Text("Add a reading source") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(sourceName, { sourceName = it.take(80) }, label = { Text("Source name") }, singleLine = true)
            OutlinedTextField(sourceUrl, { sourceUrl = it.take(1000) }, label = { Text("HTTPS feed URL") }, singleLine = true)
            listOf("Games", "Graphics", "AI").forEach { name -> Row(Modifier.fillMaxWidth().clickable { category = name }, verticalAlignment = Alignment.CenterVertically) { RadioButton(category == name, onClick = { category = name }); Text(name) } }
            if (sourceError.isNotBlank()) Text(sourceError, color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = { TextButton(onClick = {
        if (sourceName.isBlank() || safeHttpsUrl(sourceUrl.trim()) == null) sourceError = "Enter a name and a valid public HTTPS feed URL."
        else {
            store.feedSources = ((store.feedSources ?: activity.content.defaultSources) + FeedSource(UUID.randomUUID().toString(), sourceName.trim(), sourceUrl.trim(), category)).distinctBy { it.url }.take(12)
            sourceDialog = false; refreshNews()
        }
    }) { Text("Add source") } }, dismissButton = { TextButton(onClick = { sourceDialog = false }) { Text("Cancel") } })
    if (confirmClear) LauncherSheet(onDismissRequest = { confirmClear = false }, title = { Text("Clear app history?") }, text = { Text("This only removes Launcher’s local history. New launches will start a fresh list.") }, confirmButton = { TextButton(onClick = { store.clearHistory(); confirmClear = false; message("App history cleared") }) { Text("Clear history") } }, dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } })
}

private fun Modifier.backgroundForSettings(p: Palette) = this.then(Modifier.background(p.surface))
@Composable private fun SectionLabel(text: String, p: Palette) { Text(text, Modifier.padding(top = 12.dp, bottom = 10.dp), color = p.accent, fontSize = 10.sp, letterSpacing = 1.5.sp) }
