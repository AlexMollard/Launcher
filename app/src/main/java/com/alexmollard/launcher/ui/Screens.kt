package com.alexmollard.launcher.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.text.style.TextAlign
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

@Composable fun HomeScreen(activity: MainActivity, apps: List<AppEntry>, loading: Boolean, weather: Weather?, weatherFailed: Boolean, p: Palette, drawer: PageMotion,
    navigate: (Page) -> Unit, menu: () -> Unit, weatherClick: () -> Unit, launch: (AppEntry) -> Unit, actions: (AppEntry) -> Unit,
    slotMenu: (Int) -> Unit, fillSlot: (Int) -> Unit, lock: (() -> Unit)?, notifications: () -> Unit) {
    val density = LocalDensity.current
    val bottomInset = WindowInsets.navigationBars.getBottom(density) / density.density
    val revision by activity.store.revision.collectAsState()
    val ids = remember(revision, apps) { if (activity.store.favouritesConfigured) activity.store.favourites else Rules.favourites(apps, null).map { it.id } }
    val tried = remember(revision) { activity.store.gesturesTried }
    LaunchedEffect(Unit) {
        // People who saw the old guide already know the side swipes; only swipe up changed.
        if (tried.isEmpty() && activity.getPreferences(0).getBoolean("gesturesSeen", false)) activity.store.gesturesTried = setOf("space", "pins")
    }
    LaunchedEffect(drawer.page) {
        val used = when (drawer.page) { Page.Apps, Page.Recents -> "apps"; Page.Space -> "space"; Page.Pins -> "pins"; else -> null }
        if (used != null && used !in activity.store.gesturesTried) activity.store.gesturesTried += used
    }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activity.refreshTick.intValue) { now = System.currentTimeMillis() }
    val alarm = remember(now) { activity.getSystemService(android.app.AlarmManager::class.java).nextAlarmClock?.triggerTime?.takeIf { Rules.alarmDue(it, now) } }
    Box(Modifier.fillMaxSize().homeGestures(density.density, bottomInset, drawer, notifications)
        .pointerInput(lock != null) { detectTapGestures(onLongPress = { menu() }, onDoubleTap = lock?.let { l -> { _ -> l() } }) }) {
        Column(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(start = 26.dp, top = 24.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.clip(Sharp).clickable(onClick = weatherClick).padding(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Cloud, null, Modifier.size(22.dp), tint = p.accent)
                Spacer(Modifier.width(9.dp))
                Column {
                    val uv = weather?.uvMax?.let { "UV ${String.format(androidx.compose.ui.platform.LocalConfiguration.current.locales[0], "%.0f", it)}" }
                    val forecastToday = weather?.days?.firstOrNull { now >= it.at && now < it.at + 86_400_000 }
                    val range = forecastToday?.let { "  ↑${it.high.toInt()}° ↓${it.low.toInt()}°" }.orEmpty()
                    Text(weather?.let { "${it.temperature.toInt()}°  ${it.description}$range" } ?: "Weather", color = p.ink, fontSize = 14.sp)
                    val details = weather?.let { w -> listOfNotNull(w.feelsLike?.let { "Feels ${it.toInt()}°" }, uv, WeatherRules.rainLine(w.hours, now, Clock::time)) }.orEmpty()
                    if (details.isNotEmpty()) Text(details.joinToString(" · "), color = p.ink.copy(alpha = .8f), fontSize = 12.sp)
                    weather?.let { Text("${it.city.name.substringBefore(',')} · ${Clock.time(it.fetchedAt)}${if (weatherFailed) " · not updating" else ""}",
                        color = if (weatherFailed) p.accent else p.muted, fontSize = 11.sp) }
                    if (weather == null) Text(if (weatherFailed) "Not updating" else "Tap to choose a city", color = if (weatherFailed) p.accent else p.muted, fontSize = 11.sp)
                }
            }
            val today = java.time.LocalDate.now().format(DateTimeFormatter.ofPattern("EEE d MMM"))
            val alarmText = alarm?.let { " · Alarm ${Clock.time(it)}" }.orEmpty()
            Text(today + alarmText, Modifier.padding(start = 33.dp).clip(Sharp)
                .clickable(onClickLabel = "Open alarms") { activity.open(Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS)) }.padding(horizontal = 2.dp, vertical = 2.dp),
                color = p.muted, fontSize = 11.sp)
        }
        val coach = listOfNotNull("↑  Swipe up for apps".takeIf { "apps" !in tried }, "→  Swipe right for Your space".takeIf { "space" !in tried }, "←  Swipe left for Pins".takeIf { "pins" !in tried })
        if (coach.isNotEmpty()) Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 104.dp, start = 24.dp, end = 24.dp)
            .clip(SharpSurface).background(p.surface.copy(alpha = .82f))
            .clickable(onClickLabel = "Hide gesture hints") { activity.store.gesturesTried = setOf("apps", "space", "pins") }.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            coach.forEach { Text(it, color = p.ink, fontSize = 12.sp, lineHeight = 17.sp) }
            Text("Each hint fades once you've used it · ${3 - coach.size} of 3 tried", color = p.accent, fontSize = 10.sp, lineHeight = 14.sp)
        }
        Dock(activity, apps, ids, loading, p, Modifier.align(Alignment.BottomCenter).navigationBarsPadding(), launch, actions, slotMenu, fillSlot) { navigate(Page.Apps) }
    }
}

fun defaultFavourites(apps: List<AppEntry>): List<AppEntry> {
    return Rules.favourites(apps, null)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable fun AppTile(activity: MainActivity, app: AppEntry, p: Palette, label: Boolean = true, modifier: Modifier = Modifier, click: () -> Unit, longClick: (() -> Unit)?) {
    val dot = (unreadCounts()[app.packageName] ?: 0) > 0
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .94f else 1f, tween(if (pressed) 70 else 120), label = "App press")
    Column(modifier.graphicsLayer { scaleX = scale; scaleY = scale }.clip(Sharp)
        .combinedClickable(interactionSource = interaction, indication = LocalIndication.current, onClick = click, onLongClick = longClick, onLongClickLabel = "App actions")
        .semantics { contentDescription = if (dot) "${app.label}, unread notifications" else app.label }.padding(horizontal = 3.dp, vertical = if (label) 10.dp else 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        AppIcon(activity, app, p, if (label) 26.dp else 23.dp, dot)
        if (label) { Spacer(Modifier.height(9.dp)); Text(app.label, color = p.ink, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 14.sp) }
    }
}

@Composable fun PageHeader(title: String, p: Palette, back: () -> Unit, settings: () -> Unit, menuLabel: String = "Settings", trailing: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), fontSize = 30.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal, color = p.ink)
        trailing()
        IconButton(shape = Sharp, onClick = settings) { Icon(Icons.Outlined.MoreHoriz, menuLabel, tint = p.muted, modifier = Modifier.size(21.dp)) }
        IconButton(shape = Sharp, onClick = back) { Icon(Icons.Outlined.Close, "Home", tint = p.muted, modifier = Modifier.size(21.dp)) }
    }
}

/** Apps · Recents switch shared by both drawer pages; swiping sideways still works too. */
@Composable fun DrawerTabs(selected: Int, p: Palette, select: (Int) -> Unit) {
    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        listOf("Apps", "Recents").forEachIndexed { index, label ->
            val on = index == selected
            Text(label, Modifier.clickable(enabled = !on, role = androidx.compose.ui.semantics.Role.Tab) { select(index) }
                .drawBehind { if (on) drawLine(p.accent, Offset(0f, size.height - 1.dp.toPx()), Offset(size.width, size.height - 1.dp.toPx()), 2.dp.toPx()) }
                .padding(vertical = 8.dp).semantics { this.selected = on }, color = if (on) p.ink else p.muted, fontSize = 14.sp)
        }
    }
}

@Composable fun AppsScreen(activity: MainActivity, apps: List<AppEntry>, loading: Boolean, p: Palette, launch: (AppEntry) -> Unit, edit: (AppEntry) -> Unit, back: () -> Unit, settings: () -> Unit,
    listState: LazyListState = rememberLazyListState(), history: List<com.alexmollard.launcher.core.LaunchRecord> = emptyList(), autoFocus: Boolean = false,
    selectTab: (Int) -> Unit = {}, openSettings: (String) -> Unit = {}, message: (String) -> Unit = {}) {
    val revision by activity.store.revision.collectAsState()
    val overrides = remember(revision) { activity.store.groupOverrides }
    val compactGroups = remember(revision) { activity.store.compactGroups }
    val hidden = remember(revision) { activity.store.hiddenApps }
    val sort = remember(revision) { activity.store.appsSort }
    var query by rememberSaveable { mutableStateOf("") }
    var showHidden by rememberSaveable { mutableStateOf(false) }
    val groups = listOf("Social", "Everyday", "Fitness", "Games", "Media", "Tools", "Other")
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    // Leaving the Apps page (to Recents, or closing) must take the keyboard with it.
    LaunchedEffect(autoFocus) { if (autoFocus && activity.store.searchKeyboard) runCatching { focus.requestFocus() } else if (!autoFocus) focusManager.clearFocus() }
    val extras = rememberSearchExtras(activity, query)
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal = 22.dp)) {
        val gridColumns = LayoutRules.appColumns(maxWidth.value, LocalDensity.current.fontScale)
        val browsing = remember(apps, hidden) { apps.filterNot { it.id in hidden } }
        // Search looks through hidden apps too; browsing does not.
        val filtered = remember(apps, browsing, query) {
            if (query.isBlank()) browsing else apps.filter { it.label.contains(query.trim(), true) || it.originalLabel.contains(query.trim(), true) || it.packageName.contains(query.trim(), true) }
                .sortedWith(compareBy<AppEntry> { !it.label.startsWith(query.trim(), true) }.thenBy { it.label.lowercase() })
        }
        val calc = remember(query) { com.alexmollard.launcher.core.Calc.evaluate(query) }
        // Dock apps are already one tap away on Home, so they never take a suggestion slot.
        val dock = remember(revision, apps) { (if (activity.store.favouritesConfigured) activity.store.favourites else defaultFavourites(apps).map { it.id }).toSet() }
        val hour = remember(history) { Rules.hourOf(System.currentTimeMillis()) }
        val suggested = remember(browsing, history, dock, hour, gridColumns) { Rules.suggested(browsing, history, hour, dock, gridColumns) }
        // Own layer, so the stuck search field can erase the rows under it and leave the wallpaper showing.
        LazyColumn(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen },
            state = listState, contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)) {
            item(key = "apps-header") { PageHeader("Apps", p, back, settings); DrawerTabs(0, p, selectTab) }
            stickyHeader(key = "apps-search") {
                val stuck by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
                TextField(query, { query = it.take(100) }, Modifier.fillMaxWidth().drawBehind {
                    // Reaches up over the list's top padding too, where rows would otherwise peek out.
                    if (stuck) drawRect(androidx.compose.ui.graphics.Color.Black, Offset(0f, -16.dp.toPx()), size.copy(height = size.height + 16.dp.toPx()), blendMode = androidx.compose.ui.graphics.BlendMode.Clear)
                }.padding(top = 14.dp, bottom = 6.dp).focusRequester(focus), singleLine = true,
                    placeholder = { Text("Search apps, settings, contacts, sums", fontSize = 14.sp) }, leadingIcon = { Icon(Icons.Outlined.Search, null, Modifier.size(20.dp)) },
                    trailingIcon = { if (query.isNotEmpty()) IconButton(shape = Sharp, onClick = { query = "" }) { Icon(Icons.Outlined.Close, "Clear search", Modifier.size(18.dp)) } },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Go),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onGo = {
                        if (calc != null) { val text = com.alexmollard.launcher.core.Calc.format(calc); copyResult(activity, text); message("Copied $text") }
                        else filtered.firstOrNull()?.let(launch)
                    }),
                    shape = Sharp, colors = TextFieldDefaults.colors(focusedContainerColor = p.ink.copy(alpha = .12f),
                        unfocusedContainerColor = p.ink.copy(alpha = .08f), focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent))
            }
            if (query.isBlank()) item(key = "apps-view-mode") {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) {
                    listOf("groups" to "Groups", "az" to "A–Z", "used" to "Most used").forEach { (key, label) ->
                        Text(label, Modifier.clip(Sharp).clickable(role = androidx.compose.ui.semantics.Role.RadioButton) { activity.store.appsSort = key }
                            .padding(horizontal = 10.dp, vertical = 6.dp).semantics { selected = sort == key }, color = if (sort == key) p.accent else p.muted, fontSize = 12.sp)
                    }
                }
            }
            if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (!loading && filtered.isEmpty() && query.isBlank()) item { QuietMessage("No launchable apps found.", p) }
            if (query.isNotBlank()) {
                if (filtered.isNotEmpty()) items(filtered.take(gridColumns * 2).chunked(gridColumns)) { row -> AppRow(activity, row, p, launch, edit, gridColumns) }
                else if (calc == null) item { QuietMessage("No apps match “${query.trim()}”.", p) }
                searchResults(activity, query, extras, apps, p, openSettings, message)
            } else if (sort != "groups") {
                val counts = history.associate { it.appId to it.count }
                val ordered = if (sort == "used") filtered.sortedWith(compareByDescending<AppEntry> { counts[it.id] ?: 0 }.thenBy { it.label.lowercase() })
                    else filtered.sortedBy { it.label.lowercase() }
                items(ordered.chunked(gridColumns)) { row -> AppRow(activity, row, p, launch, edit, gridColumns) }
            } else {
                if (suggested.isNotEmpty()) {
                    item(key = "heading:suggested") { Text("SUGGESTED", Modifier.fillMaxWidth().heightIn(min = 44.dp).wrapContentHeight(), color = p.accent, fontSize = 10.sp, letterSpacing = 1.4.sp) }
                    item(key = "row:suggested") { AppRow(activity, suggested, p, launch, edit, gridColumns) }
                }
                val fresh = Rules.recentlyInstalled(filtered, System.currentTimeMillis()).take(gridColumns)
                if (fresh.isNotEmpty()) {
                    item(key = "heading:new") { Text("NEW · LAST 7 DAYS", Modifier.fillMaxWidth().heightIn(min = 44.dp).wrapContentHeight(), color = p.accent, fontSize = 10.sp, letterSpacing = 1.4.sp) }
                    item(key = "row:new") { AppRow(activity, fresh, p, launch, edit, gridColumns) }
                }
                val populated = groups.map { group -> group to filtered.filter { (overrides[it.id] ?: it.group) == group } }.filter { it.second.isNotEmpty() }
                val fullWidth = populated.filter { it.second.size > 2 }.map { listOf(it) }
                val sections = if (gridColumns == 4) fullWidth.take(1) + populated.filter { it.second.size <= 2 }.chunked(2) + fullWidth.drop(1)
                    else populated.map { listOf(it) }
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
                    val columns = if (section.size == 2) 2 else gridColumns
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
            val hiddenApps = apps.filter { it.id in hidden }
            if (query.isBlank() && hiddenApps.isNotEmpty()) {
                item(key = "hidden-toggle") {
                    TextButton(shape = Sharp, onClick = { showHidden = !showHidden }, modifier = Modifier.padding(top = 8.dp)) {
                        Icon(Icons.Outlined.VisibilityOff, null, Modifier.size(16.dp), tint = p.muted)
                        Text(if (showHidden) "  Hide ${hiddenApps.size} hidden apps" else "  ${hiddenApps.size} hidden apps · show", color = p.muted, fontSize = 12.sp)
                    }
                }
                if (showHidden) items(hiddenApps.chunked(gridColumns), key = { "hidden:" + it.first().id }) { row ->
                    Box(Modifier.graphicsLayer { alpha = .6f }) { AppRow(activity, row, p, launch, edit, gridColumns) }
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

@Composable fun RecentsScreen(activity: MainActivity, apps: List<AppEntry>, p: Palette, launch: (AppEntry) -> Unit, edit: (AppEntry) -> Unit, back: () -> Unit, settings: () -> Unit,
    listState: LazyListState = rememberLazyListState(), history: List<com.alexmollard.launcher.core.LaunchRecord> = emptyList(), selectTab: (Int) -> Unit = {},
    notify: (String, String?, (() -> Unit)?) -> Unit = { _, _, _ -> }) {
    val revision by activity.store.revision.collectAsState()
    val cards = remember(revision) { activity.store.recentCards }
    val window = remember(revision) { activity.store.recentsWindow }
    var options by remember { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val now = remember(revision) { System.currentTimeMillis() }
    val midnight = remember(now) { java.time.LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }
    val inWindow = remember(history, window, now) { Rules.usedWithin(history, window, now, midnight) }
    val windowed = apps.filter { it.id in inWindow }
    val visible = if (expanded) windowed else windowed.take(12)
    val lastUsed = remember(history) { history.associate { it.appId to it.lastUsed } }
    var screenTime by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    LaunchedEffect(revision) { screenTime = activity.apps.screenTime(midnight) }
    val usageAccess = remember(revision, activity.refreshTick.intValue) { activity.apps.hasUsageAccess() }
    fun forget(app: AppEntry) {
        val record = activity.store.forget(app.id) ?: return
        notify("${app.label} removed from Recents.", "Undo") { activity.store.unforget(record) }
    }
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal = 22.dp)) {
        val gridColumns = LayoutRules.appColumns(maxWidth.value, LocalDensity.current.fontScale)
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)) {
            item(key = "recents-header") { PageHeader("Recents", p, back, { options = true }, menuLabel = "Recents options"); DrawerTabs(1, p, selectTab) }
            item(key = "recents-subtitle") {
                Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("today" to "Today", "week" to "This week", "all" to "All").forEach { (key, label) ->
                        Text(label, Modifier.clip(Sharp).clickable(role = androidx.compose.ui.semantics.Role.RadioButton) { activity.store.recentsWindow = key }
                            .padding(horizontal = 10.dp, vertical = 6.dp).semantics { selected = window == key }, color = if (window == key) p.accent else p.muted, fontSize = 12.sp)
                    }
                }
            }
            if (windowed.isEmpty()) item {
                QuietMessage(when {
                    apps.isEmpty() && !usageAccess -> "Apps you open from Launcher show up here. Allow Usage access to include apps opened elsewhere too."
                    apps.isEmpty() -> "Nothing opened yet."
                    else -> "Nothing opened ${if (window == "today") "today" else "this week"}."
                }, p)
                if (!usageAccess) Button(shape = Sharp, onClick = activity::requestUsageAccess) { Text("Allow Usage access") }
            }
            if (cards) items(visible, key = { it.id }) { app ->
                val dismiss = rememberSwipeToDismissBoxState()
                LaunchedEffect(dismiss.currentValue) { if (dismiss.currentValue != SwipeToDismissBoxValue.Settled) { forget(app); dismiss.snapTo(SwipeToDismissBoxValue.Settled) } }
                SwipeToDismissBox(dismiss, modifier = Modifier.animateItem(), enableDismissFromStartToEnd = false, backgroundContent = {
                    Box(Modifier.fillMaxSize().background(p.accent.copy(alpha = .14f)).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterEnd) {
                        Text("Forget", color = p.accent, fontSize = 12.sp)
                    }
                }) {
                    // Opaque so the Forget strip only shows while swiping; rows are split by a hairline, not boxed.
                    Row(Modifier.fillMaxWidth().background(p.surface).drawBehind { drawLine(p.ink.copy(alpha = .1f), Offset(0f, size.height), Offset(size.width, size.height), 1f) }.clickable { launch(app) }
                        .semantics { customActions = listOf(androidx.compose.ui.semantics.CustomAccessibilityAction("Remove from Recents") { forget(app); true }) }
                        .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AppTile(activity, app, p, false, Modifier.width(48.dp), { launch(app) }, { edit(app) })
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(app.label, color = p.ink)
                            val used = lastUsed[app.id]?.let { Rules.ago(it, now) }
                            val time = screenTime[app.packageName]?.let { ms -> " · ${if (ms >= 3_600_000) "${ms / 3_600_000}h ${(ms / 60_000) % 60}m" else "${(ms / 60_000).coerceAtLeast(1)}m"} today" }.orEmpty()
                            if (used != null) Text(used + time, color = p.muted, fontSize = 11.sp)
                        }
                        IconButton(shape = Sharp, onClick = { edit(app) }) { Icon(Icons.Outlined.MoreHoriz, "Options for ${app.label}", tint = p.muted) }
                    }
                }
            } else items(visible.chunked(gridColumns), key = { row -> row.first().id }) { row ->
                Box(Modifier.animateItem().padding(bottom = 18.dp)) { AppRow(activity, row, p, launch, edit, gridColumns) }
            }
            if (windowed.size > 12) item {
                TextButton(shape = Sharp, onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Show less" else "Show more history", color = p.muted, fontSize = 12.sp)
                }
            }

        }
    }
    if (options) LauncherSheet(onDismissRequest = { options = false }, title = { Text("Recents") }, text = {
        MenuAction(if (cards) "Use app icons" else "Use list with times", onClick = { activity.store.recentCards = !cards; options = false },
            subtitle = if (cards) null else "Shows when you last opened each app; swipe a row to forget it", icon = Icons.Outlined.GridView, showChevron = false)
        if (!activity.apps.hasUsageAccess()) MenuAction("Include apps opened elsewhere", onClick = { options = false; activity.requestUsageAccess() }, icon = Icons.Outlined.History)
        MenuAction("Launcher settings", onClick = { options = false; settings() }, icon = Icons.Outlined.Settings)
    })

}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun SpaceScreen(activity: MainActivity, appointment: CalendarEntry?, stories: List<Story>, refreshing: Boolean, newsStatus: String, p: Palette, refresh: () -> Unit, back: () -> Unit, settings: () -> Unit, message: (String) -> Unit,
    weather: com.alexmollard.launcher.content.Weather? = null, chooseCity: () -> Unit = {}, openSettings: (String) -> Unit = {}) {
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
    var tramOptions by remember { mutableStateOf(false) }
    val hasCalendar = activity.checkSelfPermission(android.Manifest.permission.READ_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED
    var options by remember { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var protonOptions by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var newTask by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var quickTask by rememberSaveable { mutableStateOf("") }
    val empty = tramStops.isEmpty() && appointment == null && tasks.isEmpty() && hostedWidgets.isEmpty()
    PullToRefreshBox(refreshing, onRefresh = refresh, modifier = Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding(), contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(java.time.LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM")).uppercase(), color = p.muted, fontSize = 10.sp, letterSpacing = 2.sp)
            PageHeader("Your space", p, back, { options = true }, menuLabel = "Your space options") {
                if (editing) IconButton(shape = Sharp, onClick = { editing = false }) { Icon(Icons.Outlined.Check, "Done editing", tint = p.accent) }
            }
        }
        if (editing) item(key = "arrange") {
            Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text("Hold ⠿ to drag a section. Switch off what you don't need.", Modifier.padding(bottom = 4.dp), color = p.muted, fontSize = 12.sp)
                ReorderColumn(sectionOrder, p, commit = { activity.store.spaceOrder = it }) { id ->
                    val section = com.alexmollard.launcher.core.SpaceSection.entries.first { it.id == id }
                    val shown = id !in hiddenSections
                    Text(section.label, Modifier.weight(1f), color = if (shown) p.ink else p.muted, fontSize = 15.sp)
                    Switch(shown, { activity.store.hiddenSpaceSections = if (it) hiddenSections - id else hiddenSections + id })
                }
                HorizontalDivider(Modifier.padding(top = 8.dp))
            }
        }
        if (empty && !editing) item(key = "setup") {
            Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Text("Add what you check every day", color = p.ink, fontFamily = FontFamily.Serif, fontSize = 20.sp)
                MenuAction("A task", onClick = { newTask = true; text = "" }, icon = Icons.Outlined.Checklist, showChevron = false)
                MenuAction("A tram stop", onClick = { tramOptions = true }, icon = Icons.Outlined.Tram, showChevron = false)
                MenuAction("Your calendar", onClick = { if (!hasCalendar) activity.requestCalendar() else activity.store.hiddenSpaceSections -= "calendar" }, icon = Icons.Outlined.CalendarMonth, showChevron = false)
                MenuAction("An app widget", onClick = { activity.widgets.add() }, icon = Icons.Outlined.Widgets, showChevron = false)
                HorizontalDivider(Modifier.padding(top = 8.dp))
            }
        }
        visibleSections.forEach { id ->
            when (id) {
                "hours" -> if (weather != null && weather.hours.isNotEmpty() && !editing) item(key = "hours") {
                    var week by remember { mutableStateOf(false) }
                    val nowMs = System.currentTimeMillis()
                    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("NEXT HOURS · ${weather.city.name.substringBefore(',').uppercase()}", Modifier.weight(1f).clickable(onClickLabel = "Change city", onClick = chooseCity),
                                color = p.accent, fontSize = 10.sp, letterSpacing = 1.sp)
                            if (weather.days.isNotEmpty()) Text(if (week) "HIDE WEEK" else "WEEK", Modifier.clip(Sharp).clickable { week = !week }.padding(horizontal = 6.dp, vertical = 4.dp),
                                color = p.accent, fontSize = 10.sp, letterSpacing = 1.sp)
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp).clickable(onClickLabel = if (week) "Hide week" else "Show week") { week = !week }, horizontalArrangement = Arrangement.SpaceBetween) {
                            val strip = weather.hours.filter { it.at >= nowMs - 3_600_000 }.take(6)
                            val showRain = strip.any { (it.rainChance ?: 0) >= 20 }
                            strip.forEachIndexed { index, hour ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(if (index == 0) "Now" else Clock.hour(hour.at), color = p.muted, fontSize = 11.sp)
                                    Icon(weatherIcon(hour.code), null, Modifier.size(20.dp), tint = p.ink)
                                    Text("${hour.temperature.toInt()}°", color = p.ink, fontSize = 13.sp)
                                    // Blank below 20% keeps the columns aligned without noise.
                                    if (showRain) Text(hour.rainChance?.takeIf { it >= 20 }?.let { "$it%" } ?: " ", color = p.accent, fontSize = 10.sp)
                                }
                            }
                        }
                        WeatherRules.rainLine(weather.hours, nowMs, Clock::time)?.let { Text(it, Modifier.padding(top = 6.dp), color = p.muted, fontSize = 12.sp) }
                        if (week) Column(Modifier.padding(top = 10.dp)) {
                            weather.days.filter { it.at + 86_400_000 > nowMs }.forEachIndexed { index, day ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (index == 0) "Today" else Instant.ofEpochMilli(day.at).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE")),
                                        Modifier.width(56.dp), color = p.ink, fontSize = 13.sp)
                                    Icon(weatherIcon(day.code), null, Modifier.size(18.dp), tint = p.ink)
                                    Text(day.rainChance?.takeIf { it >= 20 }?.let { "$it%" } ?: "", Modifier.padding(start = 10.dp).weight(1f), color = p.accent, fontSize = 12.sp)
                                    Text("${day.low.toInt()}°", Modifier.width(36.dp), color = p.muted, fontSize = 13.sp, textAlign = TextAlign.End)
                                    Text("${day.high.toInt()}°", Modifier.width(36.dp), color = p.ink, fontSize = 13.sp, textAlign = TextAlign.End)
                                }
                            }
                        }
                    }
                } else if (weather == null && editing) item(key = "hours") {
                    TextButton(shape = Sharp, onClick = chooseCity, modifier = Modifier.padding(top = 12.dp)) { Text("Choose a city for Next hours") }
                }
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
                                    if (it.allDay) date.format(DateTimeFormatter.ofPattern("EEE, d MMM · 'ALL DAY'"))
                                    else date.format(DateTimeFormatter.ofPattern("EEE, d MMM")) + " · " + Clock.time(it.startMillis).uppercase()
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
                                if (editing) IconButton(shape = Sharp, onClick = { newTask = true; text = "" }) { Icon(Icons.Outlined.Add, "Add task", tint = p.ink) }
                            }
                            tasks.forEach { task ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(task.done, { activity.store.toggleTask(task.id) })
                                    Text(task.text, Modifier.weight(1f).clickable { editingTask = task; text = task.text }.padding(vertical = 4.dp), color = if (task.done) p.muted else p.ink, fontSize = 14.sp, lineHeight = 20.sp)
                                    if (editing) IconButton(shape = Sharp, onClick = { editingTask = task; text = task.text }) { Icon(Icons.Outlined.MoreHoriz, "Edit ${task.text}", tint = p.muted, modifier = Modifier.size(18.dp)) }
                                }
                            }
                            fun addQuick() { if (quickTask.isNotBlank()) { activity.store.addTask(quickTask.trim()); quickTask = "" } }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Add, null, Modifier.padding(horizontal = 12.dp).size(20.dp), tint = p.muted)
                                androidx.compose.foundation.text.BasicTextField(quickTask, { if (it.length <= 300) quickTask = it }, Modifier.weight(1f).padding(vertical = 10.dp),
                                    singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = p.ink, fontSize = 14.sp),
                                    cursorBrush = androidx.compose.ui.graphics.SolidColor(p.accent),
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { addQuick() }),
                                    decorationBox = { inner -> Box { if (quickTask.isEmpty()) Text("Add a task", color = p.muted, fontSize = 14.sp); inner() } })
                                if (quickTask.isNotBlank()) TextButton(shape = Sharp, onClick = ::addQuick) { Text("Add") }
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
                            IconButton(shape = Sharp, onClick = refresh, enabled = !refreshing) { Icon(Icons.Outlined.Refresh, "Refresh stories", tint = p.muted, modifier = Modifier.size(20.dp)) }
                        }
                        if (refreshing) LinearProgressIndicator(Modifier.fillMaxWidth(), color = p.accent)
                        if (newsStatus.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) { QuietMessage(newsStatus, p) }
                            if (!refreshing) TextButton(shape = Sharp, onClick = refresh) { Text("Try again") }
                        }
                    }
                    items(stories, key = { "news:${it.id}" }) { story -> StoryRow(activity, story, p, message) }
                    if (stories.isNotEmpty()) item(key = "news-end") {
                        Text("That’s your selection for now", Modifier.fillMaxWidth().padding(vertical = 16.dp), color = p.muted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
    }
    if (tramOptions) com.alexmollard.launcher.tram.TramSettings(activity, tramState, p) { tramOptions = false }
    com.alexmollard.launcher.widgets.WidgetPicker(activity.widgets)
    if (protonOptions) com.alexmollard.launcher.proton.ProtonOptions(activity, p) { protonOptions = false }
    if (options) LauncherSheet(onDismissRequest = { options = false }, title = { Text("Your space") }, text = {
        // A tile disappears once there is nothing left for it to add.
        val tiles = listOfNotNull(
            Triple("Task", Icons.Outlined.Checklist) { options = false; newTask = true; text = "" },
            Triple(if (tramStops.isEmpty()) "Tram stop" else "Tram stops", Icons.Outlined.Tram) { options = false; tramOptions = true },
            if (hasCalendar && "calendar" !in hiddenSections) null else Triple("Calendar", Icons.Outlined.CalendarMonth) {
                options = false; activity.store.hiddenSpaceSections -= "calendar"; if (!hasCalendar) activity.requestCalendar()
            },
            Triple("Widget", Icons.Outlined.Widgets) { options = false; activity.widgets.add() },
            if (weather != null && "hours" !in hiddenSections) null else Triple("Next hours", Icons.Outlined.WbSunny) {
                options = false; activity.store.hiddenSpaceSections -= "hours"; if (weather == null) chooseCity()
            },
            Triple("Reading source", Icons.Outlined.Article) { options = false; openSettings("reading") },
        )
        MenuLabel("Add")
        tiles.forEach { (label, icon, action) -> MenuAction(label, onClick = action, icon = icon, showChevron = false) }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        MenuAction(if (editing) "Finish editing" else "Edit and arrange", onClick = { editing = !editing; options = false },
            subtitle = "Reorder sections, switch them off, change widgets", icon = Icons.Outlined.Edit, showChevron = false)
        MenuAction("Proton Mail alerts", onClick = { options = false; protonOptions = true }, icon = Icons.Outlined.MailOutline)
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
    }, confirmButton = { Button(shape = Sharp, enabled = text.isNotBlank(), onClick = {
        if (newTask) activity.store.addTask(text.trim()) else editingTask?.let { activity.store.updateTask(it.id, text.trim()) }
        newTask = false; editingTask = null
    }) { Text("Save") } }, dismissButton = {
        TextButton(shape = Sharp, onClick = { newTask = false; editingTask = null }) { Text("Cancel") }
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
            ArticleImage(activity, story, p, Modifier.padding(top = 4.dp).size(84.dp).clip(Sharp))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(story.source, Modifier.weight(1f), color = p.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButton(shape = Sharp, onClick = {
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

/** WMO weather codes from Open-Meteo, grouped into the few shapes an icon can show. */
fun weatherIcon(code: Int): androidx.compose.ui.graphics.vector.ImageVector = when (code) {
    0, 1 -> Icons.Outlined.WbSunny
    2, 3, 45, 48 -> Icons.Outlined.Cloud
    in 51..67, in 80..82 -> Icons.Outlined.Umbrella
    in 71..77, 85, 86 -> Icons.Outlined.AcUnit
    in 95..99 -> Icons.Outlined.Thunderstorm
    else -> Icons.Outlined.Cloud
}

@Composable fun QuietMessage(text: String, p: Palette) { Text(text, Modifier.padding(vertical = 12.dp), color = p.muted, fontSize = 13.sp, lineHeight = 20.sp) }

