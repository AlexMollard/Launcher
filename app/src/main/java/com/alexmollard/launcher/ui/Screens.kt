package com.alexmollard.launcher.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.CalendarContract
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.alexmollard.launcher.MainActivity
import com.alexmollard.launcher.content.*
import com.alexmollard.launcher.core.*
import com.alexmollard.launcher.widgets.WidgetSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable fun HomeScreen(activity: MainActivity, apps: List<AppEntry>, loading: Boolean, weather: Weather?, p: Palette, drawer: PageMotion,
    navigate: (Page) -> Unit, menu: () -> Unit, weatherClick: () -> Unit, launch: (AppEntry) -> Unit, notifications: () -> Unit) {
    val density = LocalDensity.current
    val bottomInset = WindowInsets.navigationBars.getBottom(density) / density.density
    val revision by activity.store.revision.collectAsState()
    val ids = remember(revision) { activity.store.favourites }
    val favourites = Rules.favourites(apps, if (activity.store.favouritesConfigured) ids else null)
    var guide by rememberSaveable { mutableStateOf(!activity.getPreferences(0).getBoolean("gesturesSeen", false)) }
    LaunchedEffect(drawer.page) { if (drawer.page != null) { guide = false; activity.getPreferences(0).edit().putBoolean("gesturesSeen", true).apply() } }
    Box(Modifier.fillMaxSize().homeGestures(density.density, bottomInset, drawer, notifications).pointerInput(Unit) { detectTapGestures(onLongPress = { menu() }) }) {
        Row(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(start = 26.dp, top = 24.dp)
            .clip(RoundedCornerShape(8.dp)).clickable(onClick = weatherClick).padding(2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Cloud, null, Modifier.size(22.dp), tint = p.accent)
            Spacer(Modifier.width(9.dp))
            Column {
                Text(weather?.let { "${it.temperature.toInt()}°  ${it.description}" } ?: "Weather", color = p.ink, fontSize = 14.sp)
                weather?.let { Text("${it.city.name.substringBefore(',')} · ${Instant.ofEpochMilli(it.fetchedAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))}", color = p.muted, fontSize = 11.sp) }
                weather?.uvMax?.let { Text("UV peak today · ${String.format(androidx.compose.ui.platform.LocalConfiguration.current.locales[0], "%.1f", it)}", color = p.muted, fontSize = 11.sp) }
            }
        }
        if (guide) Text("Swipe up left for Apps · right for Recents\nSwipe right for Your space · down for notifications",
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 104.dp, start = 24.dp, end = 24.dp)
                .clickable { guide = false; activity.getPreferences(0).edit().putBoolean("gesturesSeen", true).apply() },
            color = p.ink.copy(alpha = .75f), fontSize = 11.sp, lineHeight = 18.sp)
        Dock(activity, favourites, loading, p, Modifier.align(Alignment.BottomCenter).navigationBarsPadding(), launch) { navigate(Page.Apps) }
    }
}

fun defaultFavourites(apps: List<AppEntry>): List<AppEntry> {
    return Rules.favourites(apps, null)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable fun AppTile(activity: MainActivity, app: AppEntry, p: Palette, label: Boolean = true, modifier: Modifier = Modifier, click: () -> Unit, longClick: (() -> Unit)?) {
    val prepared = activity.apps.preparedIcon(app)
    val mono = prepared?.monochrome == true
    val genericIcon = if (mono) null else when (app.packageName) {
        "com.android.camera", "com.android.camera2", "com.sec.android.app.camera" -> Icons.Outlined.CameraAlt
        "com.android.documentsui", "com.google.android.documentsui" -> Icons.Outlined.Folder
        "com.android.settings" -> Icons.Outlined.Settings
        else -> null
    }
    val bitmap = remember(prepared, genericIcon) { if (genericIcon == null) prepared?.bitmap?.asImageBitmap() else null }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .94f else 1f, tween(if (pressed) 70 else 120), label = "App press")
    Column(modifier.graphicsLayer { scaleX = scale; scaleY = scale }.clip(RoundedCornerShape(10.dp))
        .combinedClickable(interactionSource = interaction, indication = LocalIndication.current, onClick = click, onLongClick = longClick)
        .semantics { contentDescription = app.label }.padding(horizontal = 3.dp, vertical = if (label) 10.dp else 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (bitmap != null) Image(bitmap, null, Modifier.size(if (label) 26.dp else 23.dp), contentScale = ContentScale.Fit, colorFilter = if (mono) ColorFilter.tint(p.ink) else null)
        else Icon(genericIcon ?: Icons.Outlined.Apps, null, Modifier.size(if (label) 26.dp else 23.dp), tint = p.ink)
        if (label) { Spacer(Modifier.height(9.dp)); Text(app.label, color = p.ink, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 14.sp) }
    }
}

@Composable fun PageHeader(title: String, p: Palette, back: () -> Unit, settings: () -> Unit, menuLabel: String = "Settings", trailing: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), fontSize = 30.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal, color = p.ink)
        trailing()
        IconButton(onClick = settings) { Icon(Icons.Outlined.MoreHoriz, menuLabel, tint = p.muted, modifier = Modifier.size(21.dp)) }
        IconButton(onClick = back) { Icon(Icons.Outlined.Close, "Home", tint = p.muted, modifier = Modifier.size(21.dp)) }
    }
}

@Composable fun AppsScreen(activity: MainActivity, apps: List<AppEntry>, loading: Boolean, p: Palette, launch: (AppEntry) -> Unit, edit: (AppEntry) -> Unit, back: () -> Unit, settings: () -> Unit, listState: LazyListState = rememberLazyListState()) {
    val revision by activity.store.revision.collectAsState()
    val overrides = remember(revision) { activity.store.groupOverrides }
    val compactGroups = remember(revision) { activity.store.compactGroups }
    var query by rememberSaveable { mutableStateOf("") }
    var all by rememberSaveable { mutableStateOf(false) }
    val groups = listOf("Social", "Everyday", "Fitness", "Games", "Media", "Tools", "Other")
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(16.dp))
        PageHeader("Apps", p, back, settings)
        Spacer(Modifier.height(14.dp))
        TextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Find an app", fontSize = 14.sp) }, leadingIcon = { Icon(Icons.Outlined.Search, null, Modifier.size(20.dp)) }, shape = RoundedCornerShape(6.dp), colors = TextFieldDefaults.colors(focusedContainerColor = p.ink.copy(alpha = .07f), unfocusedContainerColor = p.ink.copy(alpha = .04f), focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent, unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { TextButton(onClick = { all = !all }) { Text(if (all) "Grouped apps" else "All apps") } }
        val filtered = remember(apps, query) { apps.filter { it.label.contains(query, true) || it.packageName.contains(query, true) } }
        LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(bottom = 24.dp)) {
            if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (!loading && filtered.isEmpty()) item { QuietMessage(if (query.isBlank()) "No launchable apps found." else "No apps match “$query”.", p) }
            if (all || query.isNotBlank()) {
                items(filtered.sortedBy { it.label.lowercase() }.chunked(4)) { row -> AppRow(activity, row, p, launch, edit) }
            } else {
                val populated = groups.map { group -> group to filtered.filter { (overrides[it.id] ?: it.group) == group } }.filter { it.second.isNotEmpty() }
                val fullWidth = populated.filter { it.second.size > 2 }.map { listOf(it) }
                val sections = fullWidth.take(1) + populated.filter { it.second.size <= 2 }.chunked(2) + fullWidth.drop(1)
                sections.forEach { section ->
                    item(key = "heading:" + section.joinToString { it.first }) {
                        Row(Modifier.animateItem().fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            section.forEach { (group, members) ->
                                val compact = group in compactGroups
                                Column(Modifier.weight(1f)) {
                                    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable {
                                        activity.store.compactGroups = if (compact) activity.store.compactGroups - group else activity.store.compactGroups + group
                                    }, verticalAlignment = Alignment.CenterVertically) {
                                        Text(group.uppercase(), Modifier.weight(1f), color = p.muted, fontSize = 10.sp, letterSpacing = 1.4.sp)
                                        Icon(if (compact) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandLess, if (compact) "Expand $group" else "Collapse $group", tint = p.muted.copy(alpha = .6f), modifier = Modifier.size(16.dp))
                                    }
                                    if (compact) Text(members.take(4).joinToString(" · ") { it.label }, Modifier.fillMaxWidth().clickable { activity.store.compactGroups -= group }.padding(bottom = 12.dp), color = p.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    val columns = if (section.size == 2) 2 else 4
                    val rows = section.map { (group, members) -> if (group in compactGroups) emptyList() else members.chunked(columns) }
                    items(rows.maxOf { it.size }, key = { index -> "row:" + section.joinToString { it.first } + ":$index" }) { index ->
                        Row(Modifier.animateItem().fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            rows.forEach { groupRows ->
                                Box(Modifier.weight(1f)) {
                                    groupRows.getOrNull(index)?.let { AppRow(activity, it, p, launch, edit, columns) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun AppRow(activity: MainActivity, apps: List<AppEntry>, p: Palette, launch: (AppEntry) -> Unit, edit: (AppEntry) -> Unit, columns: Int = 4) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        apps.forEach { app -> AppTile(activity, app, p, modifier = Modifier.weight(1f), click = { launch(app) }, longClick = { edit(app) }) }
        repeat(columns - apps.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable fun RecentsScreen(activity: MainActivity, apps: List<AppEntry>, p: Palette, launch: (AppEntry) -> Unit, edit: (AppEntry) -> Unit, back: () -> Unit, settings: () -> Unit, listState: LazyListState = rememberLazyListState(), installed: List<AppEntry> = apps, browseApps: () -> Unit = {}) {
    val revision by activity.store.revision.collectAsState()
    val cards = remember(revision) { activity.store.recentCards }
    val pinnedIds = remember(revision) { activity.store.recentsPins }
    val hidden = remember(revision) { activity.store.hiddenRecents }
    val pinned = remember(pinnedIds, installed, hidden) { pinnedIds.filterNot { it in hidden }.mapNotNull { id -> installed.firstOrNull { it.id == id } } }
    var options by remember { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val visible = if (expanded) apps else apps.take(12)
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(16.dp))
        PageHeader("Recents", p, back, { options = true }, menuLabel = "Recents options")
        Text("Recently opened", Modifier.padding(top = 6.dp), color = p.muted, fontSize = 11.sp)
        LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(top = 22.dp, bottom = 24.dp)) {
            if (apps.isEmpty()) item { QuietMessage("Nothing recently opened.", p) }
            if (cards) items(visible, key = { it.id }) { app ->
                Row(Modifier.animateItem().fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(12.dp)).background(p.ink.copy(alpha = .05f)).clickable { launch(app) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppTile(activity, app, p, false, Modifier.width(48.dp), { launch(app) }, { edit(app) })
                    Text(app.label, Modifier.weight(1f).padding(start = 12.dp), color = p.ink)
                    IconButton(onClick = { edit(app) }) { Icon(Icons.Outlined.MoreHoriz, "Options for ${app.label}", tint = p.muted) }
                }
            } else items(visible.chunked(4), key = { row -> row.first().id }) { row ->
                Box(Modifier.animateItem().padding(bottom = 18.dp)) { AppRow(activity, row, p, launch, edit) }
            }
            if (apps.size > 12) item {
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Show less" else "Show more history", color = p.muted, fontSize = 12.sp)
                }
            }
            if (pinned.isNotEmpty()) item(key = "pinned-heading") {
                Text("Pinned apps", Modifier.padding(top = 12.dp, bottom = 6.dp), color = p.ink, fontSize = 20.sp, fontFamily = FontFamily.Serif)
            }
            items(pinned.chunked(4), key = { row -> "pinned:" + row.first().id }) { row ->
                Box(Modifier.animateItem().padding(bottom = 12.dp)) { AppRow(activity, row, p, launch, edit) }
            }

        }
    }
    if (options) LauncherSheet(onDismissRequest = { options = false }, title = { Text("Recents") }, text = {
        MenuAction("Pin apps", onClick = { options = false; browseApps() }, subtitle = "Long-press an app to pin it · up to 12", icon = Icons.Outlined.PushPin)
        MenuAction(if (cards) "Use app icons" else "Use larger app view", onClick = { activity.store.recentCards = !cards; options = false }, icon = Icons.Outlined.GridView, showChevron = false)
        if (!activity.apps.hasUsageAccess()) MenuAction("Include apps opened elsewhere", onClick = { options = false; activity.requestUsageAccess() }, icon = Icons.Outlined.History)
        MenuAction("Launcher settings", onClick = { options = false; settings() }, icon = Icons.Outlined.Settings)
    })

}

@Composable fun SpaceScreen(activity: MainActivity, appointment: CalendarEntry?, stories: List<Story>, refreshing: Boolean, newsStatus: String, p: Palette, refresh: () -> Unit, back: () -> Unit, settings: () -> Unit, message: (String) -> Unit) {
    val releaseState = com.alexmollard.launcher.releases.rememberReleaseState(activity)
    val revision by activity.store.revision.collectAsState()
    val tasks = remember(revision) { activity.store.tasks() }
    val sectionOrder = remember(revision) { activity.store.spaceOrder }
    val hiddenSections = remember(revision) { activity.store.hiddenSpaceSections }
    val visibleSections = remember(sectionOrder, hiddenSections) { SpaceSections.visible(sectionOrder, hiddenSections) }
    val tramStops = remember(revision) { activity.store.tramStops }
    val tramState = com.alexmollard.launcher.tram.rememberTramState(activity, tramStops, "tram" !in hiddenSections)
    val hostedWidgets by activity.widgets.widgets.collectAsState()
    val mailConnected by com.alexmollard.launcher.proton.ProtonAlerts.connected.collectAsState()
    val mailAlerts by com.alexmollard.launcher.proton.ProtonAlerts.alerts.collectAsState()
    var layoutOptions by remember { mutableStateOf(false) }
    var tramOptions by remember { mutableStateOf(false) }
    val hasCalendar = activity.checkSelfPermission(android.Manifest.permission.READ_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED
    var options by remember { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var protonOptions by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var newTask by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(java.time.LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM")).uppercase(), color = p.muted, fontSize = 10.sp, letterSpacing = 2.sp)
            PageHeader("Your space", p, back, { options = true }, menuLabel = "Your space options") {
                if (editing) IconButton(onClick = { editing = false }) { Icon(Icons.Outlined.Check, "Done editing", tint = p.accent) }
            }
        }
        visibleSections.forEach { id ->
            when (id) {
                "tram" -> if (tramStops.isNotEmpty()) item(key = "tram") {
                    Box(Modifier.padding(top = 8.dp)) { com.alexmollard.launcher.tram.TramCard(activity, tramState, p) }
                }
                "calendar" -> {
                    if (appointment != null || editing) item(key = "calendar") {
                        Row(Modifier.fillMaxWidth().padding(top = 16.dp).clickable {
                            if (!hasCalendar) activity.requestCalendar()
                            else if (appointment == null) activity.open(Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.calendar/time/${System.currentTimeMillis()}")))
                            else activity.open(Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.calendar/time/${appointment.startMillis}")))
                        }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CalendarToday, null, Modifier.size(18.dp), tint = p.muted)
                            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                                val time = appointment?.let {
                                    // ContentRepository normalizes all-day entries to local midnight.
                                    val date = Instant.ofEpochMilli(it.startMillis).atZone(ZoneId.systemDefault())
                                    date.format(DateTimeFormatter.ofPattern(if (it.allDay) "EEE, d MMM · 'ALL DAY'" else "EEE, d MMM · HH:mm"))
                                }
                                Text(time?.let { "NEXT UP · $it" } ?: "YOUR CALENDAR", color = p.accent, fontSize = 10.sp, lineHeight = 16.sp, letterSpacing = 1.sp)
                                Text(appointment?.title ?: if (hasCalendar) "Nothing coming up" else "Connect your calendar", color = p.ink, fontSize = 14.sp, lineHeight = 20.sp)
                }
                Icon(Icons.Outlined.ChevronRight, null, tint = p.muted)
            }
        }
                }
                "tasks" -> {
                    if (tasks.isNotEmpty() || editing) item(key = "tasks") {
                        Column(Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Today", Modifier.weight(1f), color = p.ink, fontSize = 20.sp, lineHeight = 27.sp, fontFamily = FontFamily.Serif)
                                if (editing) IconButton(onClick = { newTask = true; text = "" }) { Icon(Icons.Outlined.Add, "Add task", tint = p.ink) }
                            }
                            tasks.forEach { task ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(task.done, { activity.store.toggleTask(task.id) })
                                    Text(task.text, Modifier.weight(1f).clickable { editingTask = task; text = task.text }.padding(vertical = 4.dp), color = if (task.done) p.muted else p.ink, fontSize = 14.sp, lineHeight = 20.sp)
                                    if (editing) IconButton(onClick = { editingTask = task; text = task.text }) { Icon(Icons.Outlined.MoreHoriz, "Edit ${task.text}", tint = p.muted, modifier = Modifier.size(18.dp)) }
                                }
                            }
                        }
                    }
                }
                "widgets" -> {
                    if (hostedWidgets.isNotEmpty() || editing) item(key = "widgets") { WidgetSection(activity.widgets, Modifier.padding(top = 16.dp), controlsVisible = editing) }
                }
                "proton" -> {
                    if (mailConnected && mailAlerts.isNotEmpty()) item(key = "proton") {
                        Box(Modifier.padding(top = 16.dp)) { com.alexmollard.launcher.proton.ProtonSection(activity, p, message) }
                    }
                }
                "releases" -> {
                    item(key = "releases") {
                        Box(Modifier.padding(top = 16.dp)) { com.alexmollard.launcher.releases.ReleaseSection(activity, p, message, releaseState) }
                    }
                }
                "news" -> {
                    item(key = "news-heading") {
                        Row(Modifier.padding(top = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Worth a look", Modifier.weight(1f), color = p.ink, fontFamily = FontFamily.Serif, fontSize = 20.sp, lineHeight = 27.sp)

                        }
                        if (refreshing) LinearProgressIndicator(Modifier.fillMaxWidth(), color = p.accent)
                        if (newsStatus.isNotBlank()) QuietMessage(newsStatus, p)
                    }
                    items(stories, key = { "news:${it.id}" }) { story -> StoryRow(activity, story, p, message) }
                    if (stories.isNotEmpty()) item(key = "news-end") {
                        Text("That’s your selection for now", Modifier.fillMaxWidth().padding(vertical = 16.dp), color = p.muted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
    if (layoutOptions) SpaceSectionSettings(activity.store) { layoutOptions = false }
    if (tramOptions) com.alexmollard.launcher.tram.TramSettings(activity, tramState, p) { tramOptions = false }
    com.alexmollard.launcher.widgets.WidgetPicker(activity.widgets)
    if (protonOptions) com.alexmollard.launcher.proton.ProtonOptions(activity, p) { protonOptions = false }
    if (options) LauncherSheet(onDismissRequest = { options = false }, title = { Text("Your space") }, text = {
        MenuAction("Arrange sections", onClick = { options = false; layoutOptions = true }, icon = Icons.Outlined.Dashboard)
        MenuAction("Trams", onClick = { options = false; tramOptions = true }, icon = Icons.Outlined.Tram)
        MenuAction(if (editing) "Finish editing" else "Edit Your space", onClick = { editing = !editing; options = false }, icon = Icons.Outlined.Edit, showChevron = false)
        MenuAction("Add a task", onClick = { options = false; newTask = true; text = "" }, icon = Icons.Outlined.Add)
        MenuAction("Add app widgets", onClick = { options = false; activity.widgets.add() }, icon = Icons.Outlined.Widgets)
        MenuAction("Proton", onClick = { options = false; protonOptions = true }, icon = Icons.Outlined.MailOutline)
        if (!hasCalendar) MenuAction("Connect calendar", onClick = { options = false; activity.requestCalendar() }, icon = Icons.Outlined.CalendarMonth)
        MenuAction("Refresh stories", onClick = { options = false; refresh() }, enabled = !refreshing, icon = Icons.Outlined.Refresh, showChevron = false)
        MenuAction("Sources, saved stories & settings", onClick = { options = false; settings() }, icon = Icons.Outlined.Settings)
    })
    if (newTask || editingTask != null) LauncherSheet(onDismissRequest = { newTask = false; editingTask = null }, title = { Text(if (newTask) "Add a task" else "Edit task") }, text = {
        OutlinedTextField(text, { if (it.length <= 300) text = it }, label = { Text("What needs doing?") },
            modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 5)
        if (editingTask != null) {
            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            MenuAction("Delete task", onClick = { editingTask?.let { activity.store.deleteTask(it.id) }; editingTask = null },
                icon = Icons.Outlined.Delete, destructive = true, showChevron = false)
        }
    }, confirmButton = { Button(enabled = text.isNotBlank(), onClick = {
        if (newTask) activity.store.addTask(text.trim()) else editingTask?.let { activity.store.updateTask(it.id, text.trim()) }
        newTask = false; editingTask = null
    }) { Text("Save") } }, dismissButton = {
        TextButton(onClick = { newTask = false; editingTask = null }) { Text("Cancel") }
    })
}

@Composable private fun StoryRow(activity: MainActivity, story: Story, p: Palette, message: (String) -> Unit) {
    val revision by activity.store.revision.collectAsState()
    val saved = remember(revision, story.id) { story.id in activity.store.bookmarks }
    fun open() { if (!activity.open(Intent(Intent.ACTION_VIEW, Uri.parse(story.url)))) message("No browser is available to open this story.") }
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth().clickable { open() }, horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(story.category.uppercase(), color = p.accent, fontSize = 9.sp, letterSpacing = 1.sp)
                Text(story.title, Modifier.padding(top = 6.dp), color = p.ink, fontFamily = FontFamily.Serif,
                    fontSize = 17.sp, lineHeight = 23.sp)
            }
            ArticleImage(activity, story, p, Modifier.padding(top = 4.dp).size(84.dp).clip(RoundedCornerShape(6.dp)))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(story.source, Modifier.weight(1f), color = p.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButton(onClick = {
                if (!saved) activity.content.archiveStory(story)
                activity.store.bookmarks = if (saved) activity.store.bookmarks - story.id else activity.store.bookmarks + story.id
            }) {
                Icon(if (saved) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder, if (saved) "Unsave story" else "Save story", tint = if (saved) p.accent else p.muted, modifier = Modifier.size(17.dp))
            }
        }
    }
}

private val articleBitmaps = object : android.util.LruCache<String, Bitmap>(12 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount
}

@Composable private fun ArticleImage(activity: MainActivity, story: Story, p: Palette, modifier: Modifier) {
    var image by remember(story.id) { mutableStateOf(articleBitmaps.get(story.id)) }
    LaunchedEffect(story.id, story.imageUrl) {
        if (image == null) image = withContext(Dispatchers.IO) {
            val url = activity.content.storyImage(story) ?: return@withContext null
            runCatching {
                val bytes = fetchBytes(url)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                val sample = generateSequence(1) { it * 2 }.first { maxOf(bounds.outWidth, bounds.outHeight) / it <= 1024 }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                    ?.also { articleBitmaps.put(story.id, it) }
            }.getOrNull()
        }
    }
    // Reserve a consistent thumbnail footprint so image loading cannot move a headline off screen.
    Box(modifier.background(p.accent.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
        image?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            ?: Text(story.category.uppercase(), color = p.muted, fontSize = 9.sp, letterSpacing = 1.sp)
    }
}

@Composable fun QuietMessage(text: String, p: Palette) { Text(text, Modifier.padding(vertical = 12.dp), color = p.muted, fontSize = 13.sp, lineHeight = 20.sp) }

@Composable fun AppActions(activity: MainActivity, app: AppEntry, apps: List<AppEntry>, p: Palette, dismiss: () -> Unit) {
    val revision by activity.store.revision.collectAsState()
    val current = remember(revision) { Rules.favourites(apps, if (activity.store.favouritesConfigured) activity.store.favourites else null).map { it.id } }
    val group = remember(revision) { activity.store.groupOverrides[app.id] ?: app.group }
    val hidden = remember(revision) { app.id in activity.store.hiddenRecents }
    val pins = remember(revision) { activity.store.recentsPins }
    val pinned = app.id in pins
    var page by remember(app.id) { mutableStateOf("") }
    LauncherSheet(onDismissRequest = dismiss, back = if (page.isNotBlank()) ({ page = "" }) else null,
        title = { Text(when (page) { "dock" -> "Choose dock slot"; "group" -> "Move to group"; else -> app.label }) }, text = {
        Crossfade(targetState = page, animationSpec = tween(140), label = "App action page") { shownPage ->
        Column {
        when (shownPage) {
            "dock" -> {
                Text("Choose an app to replace with ${app.label}.", color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))
                current.forEachIndexed { index, id ->
                    MenuAction(apps.find { it.id == id }?.label ?: "Slot ${index + 1}", onClick = {
                        activity.store.favourites = current.toMutableList().apply { set(index, app.id) }; dismiss()
                    }, subtitle = "Dock slot ${index + 1}", icon = Icons.Outlined.SwapHoriz, showChevron = false)
                }
            }
            "group" -> {
                listOf("Social", "Everyday", "Fitness", "Games", "Media", "Tools", "Other").forEach { choice ->
                    MenuAction(choice, onClick = { activity.store.groupOverrides = activity.store.groupOverrides + (app.id to choice); dismiss() },
                        showChevron = false, trailing = { if (group == choice) Icon(Icons.Outlined.Check, "Current group", tint = p.accent) })
                }
            }
            else -> {
                MenuAction("Open app", onClick = { if (activity.apps.launch(app)) { activity.store.recordLaunch(app.id); dismiss() } }, icon = Icons.Outlined.OpenInNew, showChevron = false)
                when {
                    app.id in current -> MenuAction("Remove from dock", onClick = { activity.store.favourites = current - app.id; dismiss() }, icon = Icons.Outlined.RemoveCircleOutline, showChevron = false)
                    current.size < Rules.DOCK_CAPACITY -> MenuAction("Add to dock", onClick = { activity.store.favourites = current + app.id; dismiss() }, icon = Icons.Outlined.AddCircleOutline, showChevron = false)
                    else -> MenuAction("Choose dock slot", onClick = { page = "dock" }, subtitle = "Replace one of your five favourites", icon = Icons.Outlined.SwapHoriz)
                }
                MenuAction("Move to group", onClick = { page = "group" }, subtitle = group, icon = Icons.Outlined.Folder)
                MenuAction(if (pinned) "Unpin from Recents" else "Pin to Recents", onClick = {
                    activity.store.recentsPins = if (pinned) pins - app.id else pins + app.id
                    if (!pinned) activity.store.hiddenRecents -= app.id
                    dismiss()
                }, enabled = pinned || pins.size < Rules.RECENTS_PIN_CAPACITY,
                    subtitle = if (!pinned && pins.size >= Rules.RECENTS_PIN_CAPACITY) "All 12 pins are used · unpin an app first" else "Keep in the Pinned apps section",
                    icon = Icons.Outlined.PushPin, showChevron = false)
                MenuAction(if (hidden) "Show in Recents" else "Hide from Recents", onClick = {
                    activity.store.hiddenRecents = if (hidden) activity.store.hiddenRecents - app.id else activity.store.hiddenRecents + app.id
                    if (!hidden) activity.store.recentsPins -= app.id
                    dismiss()
                }, subtitle = "Always available in All apps", icon = Icons.Outlined.History, showChevron = false)
                MenuAction("App info", onClick = { activity.open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}"))); dismiss() }, icon = Icons.Outlined.Info)
            }
        }
        }
        }
    })
}
