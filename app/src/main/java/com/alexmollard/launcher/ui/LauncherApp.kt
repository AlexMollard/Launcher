package com.alexmollard.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.alexmollard.launcher.MainActivity
import com.alexmollard.launcher.content.*
import com.alexmollard.launcher.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable fun LauncherApp(activity: MainActivity) {
    val store = activity.store
    val revision by store.revision.collectAsState()
    val tick = activity.refreshTick.intValue
    // Re-read on every resume too, so a change to Android's own 12/24-hour setting shows up.
    val clockFormat = remember(revision) { store.clockFormat }
    LaunchedEffect(clockFormat, tick) { Clock.use24 = TimeFormat.use24(clockFormat, android.text.format.DateFormat.is24HourFormat(activity)) }
    val homeRequest = activity.homeRequest.intValue
    val scope = rememberCoroutineScope()
    val drawer = remember(scope) { PageMotion(scope) }
    drawer.density = LocalDensity.current.density
    var loadedApps by remember { mutableStateOf(emptyList<AppEntry>()) }
    var loading by remember { mutableStateOf(true) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var settingsStart by remember { mutableStateOf("") }
    var homeMenu by remember { mutableStateOf(false) }
    var editApp by remember { mutableStateOf<AppEntry?>(null) }
    var dockSlotMenu by remember { mutableStateOf<Int?>(null) }
    var dockPicker by remember { mutableStateOf<Int?>(null) }
    var editDock by remember { mutableStateOf(false) }
    var weather by remember { mutableStateOf(activity.content.cachedWeather()) }
    var weatherRequest by remember { mutableIntStateOf(0) }
    var lastWeatherRequest by remember { mutableIntStateOf(0) }
    var stories by remember { mutableStateOf(activity.content.cachedStories()) }
    var appointment by remember { mutableStateOf<CalendarEntry?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    var newsStatus by remember { mutableStateOf("") }
    val readingStatus by activity.content.readingStatus.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var messageJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var weatherFailed by remember { mutableStateOf(false) }
    // Capture JSON-backed values before memoised screen lambdas so every relevant update is observed.
    val history = remember(revision) { store.history() }
    // Only a fresh install sees setup; someone updating with a city, dock or history already set never does.
    // Decided once at launch, so finishing a step doesn't close setup; only Done, Skip, Back or a restore does.
    val firstRun = rememberSaveable { !store.setupDone && store.city == null && !store.favouritesConfigured && store.history().isEmpty() }
    val showSetup = remember(revision) { firstRun && !store.setupDone }
    val renames = remember(revision) { store.renames }
    val colourIcons = remember(revision) { store.colourIcons }
    val installed = remember(loadedApps, renames) { Rules.applyRenames(loadedApps, renames) }
    val selectedTheme = remember(revision) { store.theme }
    val selectedCity = remember(revision) { store.city }
    val wallpaperUri = remember(revision) { store.wallpaperUri }
    val hiddenRecents = remember(revision) { store.hiddenRecents }
    val pinIds = remember(revision) { store.pinnedApps }
    val pinned = remember(installed, pinIds) { Rules.pinned(installed, pinIds) }
    val ranked = remember(installed, history, hiddenRecents) { Rules.rank(installed, history, System.currentTimeMillis()).filterNot { it.id in hiddenRecents } }
    val page = drawer.page ?: Page.Home
    val wallpaper = rememberWallpaper(activity, wallpaperUri)
    val p = launcherPalette(selectedTheme, wallpaper, wallpaperUri, tick)
    fun navigate(next: Page) {
        if (next == Page.Home) drawer.close() else drawer.open(next)
    }
    // Newest message wins: cancelling the previous call dismisses it (or drops it from the queue).
    fun notify(text: String, actionLabel: String?, onAction: (() -> Unit)?) {
        if (snackbar.currentSnackbarData?.visuals?.message == text) return
        messageJob?.cancel()
        messageJob = scope.launch {
            val result = snackbar.showSnackbar(text, actionLabel, withDismissAction = true,
                duration = if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) onAction?.invoke()
        }
    }
    fun message(text: String) = notify(text, null, null)
    fun refreshContent(force: Boolean = false) {
        if (refreshing) return
        scope.launch {
            refreshing = true
            try {
                val sources = store.feedSources ?: activity.content.defaultSources
                stories = activity.content.loadStories(sources, force)
                newsStatus = if (stories.isEmpty() && sources.isNotEmpty()) "No stories available. Try refreshing or check your sources." else ""
            } catch (_: Exception) { newsStatus = "Couldn't refresh. Saved stories are still available." }
            finally { refreshing = false }
        }
    }
    val iconPack = remember(revision) { store.iconPack }
    LaunchedEffect(tick, colourIcons, iconPack) {
        try {
            loadedApps = activity.apps.load(colourIcons, iconPack)
            store.mergeUsage(activity.apps.usageHistory(loadedApps))
            appointment = activity.content.loadCalendar()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            // Resuming Home can replace an in-flight refresh; cancellation is not a data failure.
            throw cancelled
        } catch (error: Exception) {
            android.util.Log.w("LauncherRefresh", "Phone data refresh failed", error)
            // A background refresh only speaks up when it leaves nothing to show.
            if (installed.isEmpty()) message("Couldn't load your apps. Your saved settings are safe.")
        }
        finally { loading = false }
    }
    LaunchedEffect(homeRequest) { if (homeRequest > 0) { drawer.reset(); navigate(Page.Home); settings = false } }
    LaunchedEffect(selectedCity, tick, weatherRequest, page) {
        val city = selectedCity
        if (city != null) {
            val cached = activity.content.cachedWeather()?.takeIf { it.city == city }
            val force = weatherRequest != lastWeatherRequest
            lastWeatherRequest = weatherRequest
            if (Rules.weatherRefreshDue(city.name, cached?.city?.name, cached?.fetchedAt ?: 0L, System.currentTimeMillis(), force)) {
                try { weather = activity.content.loadWeather(city); weatherFailed = false }
                catch (error: kotlinx.coroutines.CancellationException) { throw error }
                catch (_: Exception) {
                    weather = cached; weatherFailed = true
                    // Background retries show on the weather row; only a refresh the user asked for gets a message.
                    if (force) message("Weather unavailable. Showing the last saved reading, if available.")
                }
            } else weather = cached
        } else { weather = null; weatherFailed = false }
    }
    LaunchedEffect(page) { if (page == Page.Space) refreshContent() }
    SideEffect {
        WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
            isAppearanceLightStatusBars = p.light
            isAppearanceLightNavigationBars = p.light
        }
    }
    BackHandler {
        if (settings) settings = false else navigate(Page.Home)
    }
    val uninstalled by activity.uninstalled.collectAsState()
    LaunchedEffect(uninstalled) {
        uninstalled?.let { gone ->
            if (editApp?.packageName == gone.packageName) editApp = null
            // An uninstall can't be undone, so the message offers the way back instead.
            val docked = Rules.idsForPackage(store.favourites, gone.packageName).isNotEmpty()
            notify("${gone.label} uninstalled and removed from Launcher.${if (docked) " Its dock slot is open." else ""}", "Reinstall") { activity.openPlayStore(gone.packageName) }
            activity.uninstalled.value = null
        }
    }
    val widgetMessage by activity.widgets.message.collectAsState()
    LaunchedEffect(widgetMessage) { widgetMessage?.let { message(it) } }
    val launch: (AppEntry) -> Unit = { app ->
        if (activity.apps.launch(app)) { store.recordLaunch(app.id); drawer.reset(); navigate(Page.Home) }
        else { message("${app.label} is no longer available."); activity.refreshTick.intValue++ }
    }
    LauncherTheme(p) {
        Box(Modifier.fillMaxSize().onSizeChanged { drawer.height = it.height.toFloat().coerceAtLeast(1f); drawer.width = it.width.toFloat().coerceAtLeast(1f); drawer.panelWidth = (176f * drawer.density).coerceAtMost(drawer.width) }) {
            WallpaperBackdrop(wallpaper, settings, p)
            Box(Modifier.graphicsLayer { alpha = if (drawer.page == Page.Pins) 1f else 1f - drawer.progress }
                .then(if (drawer.page != null || settings) Modifier.clearAndSetSemantics { } else Modifier)) {
                HomeScreen(activity, installed, loading, weather, weatherFailed, p, drawer, ::navigate, { homeMenu = true }, {
                    if (weather == null) { settingsStart = "weather"; settings = true }
                    else {
                        val chosen = store.weatherApp.takeIf { it.isNotBlank() }
                        val chosenApp = installed.firstOrNull { it.id == chosen }
                        val samsungWeather = activity.packageManager.getLaunchIntentForPackage("com.sec.android.daemonapp")
                        val otherWeather = installed.firstOrNull { it.label.contains("weather", ignoreCase = true) }
                        if (chosenApp != null) launch(chosenApp)
                        else if (chosen != null) message("Your selected weather app is unavailable. Choose another in Settings > Weather.")
                        else if (samsungWeather != null && activity.open(samsungWeather)) Unit
                        else if (otherWeather != null) launch(otherWeather)
                        else message("No weather app is installed.")
                    }
                }, launch, { editApp = it }, { dockSlotMenu = it }, { dockPicker = it }, if (store.doubleTapLock) ({
                    if (!com.alexmollard.launcher.platform.LockService.lock())
                        notify("Turn on “Launcher · double tap to lock” in Accessibility to use this.", "Open") { activity.open(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                }) else null) {
                    // Say it once; Settings › Apps & gestures keeps the gesture list after that.
                    val prefs = activity.getPreferences(0)
                    if (!activity.showNotifications() && !prefs.getBoolean("shadeHintSeen", false)) {
                        prefs.edit().putBoolean("shadeHintSeen", true).apply()
                        message("Swipe down from the status bar to open notifications on this device.")
                    }
                }
            }
            drawer.page?.let { current ->
                // Keep dismissal in stationary coordinates and use the visible page's scroll position.
                val recentsList = rememberLazyListState()
                val appsList = rememberLazyListState()
                val spaceList = rememberLazyListState()
                val pinsList = rememberLazyListState()
                val pager = key(current == Page.Apps || current == Page.Recents) {
                    rememberPagerState(initialPage = if (current == Page.Apps) 0 else 1, pageCount = { 2 })
                }
                val activeList = if (current == Page.Space) spaceList else if (pager.currentPage == 0) appsList else recentsList
                if (current == Page.Pins) {
                    val outsideWidth = with(LocalDensity.current) { (drawer.width - drawer.panelWidth * drawer.progress).coerceAtLeast(0f).toDp() }
                    Box(Modifier.fillMaxSize().panelDismissGestures(drawer, pinsList)) {
                        Box(Modifier.fillMaxHeight().width(outsideWidth)
                            .background(Color.Black.copy(alpha = .12f * drawer.progress))
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,
                                onClickLabel = "Close pinned apps", onClick = { drawer.close() }))
                        Box(Modifier.align(androidx.compose.ui.Alignment.TopEnd).width(176.dp).fillMaxHeight()
                            .graphicsLayer { translationX = (1f - drawer.progress) * drawer.panelWidth }
                            .background(p.surface.copy(alpha = .94f))) {
                            PinnedPanel(activity, pinned, p, launch, { editApp = it }, { drawer.close() },
                                pinsList, installed, ::notify, loading = loading)
                        }
                    }
                } else Box(Modifier.fillMaxSize().panelDismissGestures(drawer, activeList)) {
                    Box(Modifier.fillMaxSize().graphicsLayer {
                        translationX = if (current == Page.Space) -(1f - drawer.progress) * drawer.width else 0f
                        translationY = if (current == Page.Space) 0f else (1f - drawer.progress) * drawer.height
                    }) {
                        WallpaperBackdrop(wallpaper, true, p)
                        if (current == Page.Space) {
                            SpaceScreen(activity, appointment, stories, refreshing, newsStatus.ifBlank { readingStatus }, p, { refreshContent(true) }, { drawer.close() }, { settingsStart = ""; settings = true }, ::message,
                                weather, { settingsStart = "weather"; settings = true }, { settingsStart = it; settings = true })
                        } else {
                            // Match Home: Apps on the left, Recents on the right; follow the finger.
                            val tabScope = rememberCoroutineScope()
                            val selectTab: (Int) -> Unit = { tabScope.launch { pager.animateScrollToPage(it) } }
                            val settled by remember { derivedStateOf { drawer.progress >= 1f } }
                            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), key = { it }) { index ->
                                if (index == 1) RecentsScreen(activity, ranked, p, launch, { editApp = it }, { drawer.close() }, { settingsStart = ""; settings = true }, recentsList,
                                    history, selectTab, ::notify)
                                else AppsScreen(activity, installed, loading, p, launch, { editApp = it }, { drawer.close() }, { settingsStart = ""; settings = true }, appsList,
                                    history, settled && current == Page.Apps && pager.currentPage == 0, selectTab, { settingsStart = it; settings = true }, ::message)
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(visible = settings,
                enter = fadeIn(tween(140)) + slideInVertically(tween(180)) { it / 24 },
                exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { it / 24 }) {
                SettingsScreen(activity, p, weather, { weatherRequest++ }, { settings = false }, { refreshContent(true) }, ::message, initialSection = settingsStart, apps = installed)
            }
            if (showSetup && !settings && !editDock) SetupScreen(activity, p,
                chooseCity = { settingsStart = "weather"; settings = true }, editDock = { editDock = true },
                restore = { settingsStart = "data"; settings = true })
            // On Home the dock fills the bottom 84 dp above the nav bar; keep messages clear of it, and of the keyboard while typing.
            SnackbarHost(snackbar, Modifier.align(androidx.compose.ui.Alignment.BottomCenter).navigationBarsPadding().imePadding()
                .padding(start = 16.dp, end = 16.dp, bottom = if (drawer.page == null && !settings) 92.dp else 16.dp))
        }
        if (homeMenu) LauncherSheet(onDismissRequest = { homeMenu = false }, title = { Text("Home options") }, text = {
            val tiles: List<Triple<String, String?, Pair<androidx.compose.ui.graphics.vector.ImageVector, () -> Unit>>> = listOf(
                Triple("Wallpaper & colours", null, Icons.Outlined.Palette to { settingsStart = "appearance"; settings = true; homeMenu = false }),
                Triple("Add widgets", null, Icons.Outlined.Widgets to { homeMenu = false; navigate(Page.Space); activity.widgets.add() }),
                Triple("Settings", null, Icons.Outlined.Settings to { settingsStart = ""; settings = true; homeMenu = false }),
                Triple("Edit dock", null, Icons.Outlined.Dock to { homeMenu = false; editDock = true }),
                Triple("Icons", if (colourIcons) "Full colour" else "Monochrome", Icons.Outlined.InvertColors to { store.colourIcons = !colourIcons }),
                Triple("Next wallpaper", wallpaperChoices.firstOrNull { it.uri == wallpaperUri }?.name ?: if (wallpaperUri.isBlank()) "None set" else "Your photo", Icons.Outlined.Wallpaper to {
                    Rules.nextAfter(wallpaperChoices, wallpaperChoices.firstOrNull { it.uri == wallpaperUri } ?: wallpaperChoices.last())?.let {
                        store.wallpaperUri = it.uri; store.theme = "wallpaper"
                    }
                }),
            )
            tiles.forEach { (title, subtitle, action) -> MenuAction(title, onClick = action.second, subtitle = subtitle, icon = action.first, showChevron = false) }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            MenuLabel("Go to")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf(Triple("Apps", Icons.Outlined.Apps, Page.Apps), Triple("Recents", Icons.Outlined.History, Page.Recents),
                    Triple("Your space", Icons.Outlined.Dashboard, Page.Space), Triple("Pins", Icons.Outlined.PushPin, Page.Pins)).forEach { (label, icon, target) ->
                    Column(Modifier.clip(Sharp).clickable { navigate(target); homeMenu = false }.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(icon, null, Modifier.size(22.dp), tint = p.accent)
                        Text(label, color = p.ink, fontSize = 12.sp)
                    }
                }
            }
        })
        val dockIds = remember(revision, installed) { if (store.favouritesConfigured) store.favourites else Rules.favourites(installed, null).map { it.id } }
        fun setSlot(index: Int, id: String) {
            store.favourites = if (index < dockIds.size) dockIds.toMutableList().apply { set(index, id) } else dockIds + id
        }
        dockSlotMenu?.let { index ->
            LauncherSheet(onDismissRequest = { dockSlotMenu = null }, title = { Text("Open dock slot") }, text = {
                MenuAction("Choose an app", onClick = { dockSlotMenu = null; dockPicker = index }, icon = Icons.Outlined.Add)
                MenuAction("Close the gap", onClick = { store.favourites = dockIds.filterIndexed { i, _ -> i != index }; dockSlotMenu = null },
                    subtitle = "The dock spreads its other apps out", icon = Icons.Outlined.UnfoldLess, showChevron = false)
            })
        }
        dockPicker?.let { index ->
            AppPicker(activity, installed.filter { it.id !in dockIds }, p, "Dock slot ${index + 1}", done = { picked ->
                picked.firstOrNull()?.let { setSlot(index, it) }; dockPicker = null
            }, dismiss = { dockPicker = null })
        }
        if (editDock) LauncherSheet(onDismissRequest = { editDock = false }, title = { Text("Edit dock") }, text = {
            Text("Hold and drag on Home to reorder.", color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
            (0 until Rules.DOCK_CAPACITY).forEach { index ->
                val app = dockIds.getOrNull(index)?.let { id -> installed.firstOrNull { it.id == id } }
                MenuAction(app?.label ?: if (index < dockIds.size) "Not installed" else "Empty", onClick = { editDock = false; dockPicker = index },
                    subtitle = "Slot ${index + 1} · tap to replace", icon = Icons.Outlined.SwapHoriz, showChevron = false, trailing = {
                        if (index < dockIds.size) IconButton(onClick = { store.favourites = dockIds.filterIndexed { i, _ -> i != index } }) {
                            Icon(Icons.Outlined.RemoveCircleOutline, "Remove from slot ${index + 1}", tint = p.muted)
                        }
                    })
            }
        })
        editApp?.let { app -> AppActions(activity, installed.firstOrNull { it.id == app.id } ?: app, installed, p, launch, ::notify) { editApp = null } }
    }
}

@Composable fun rememberWallpaper(activity: MainActivity, uri: String, maxSize: Int = 1800): Bitmap? {
    var bitmap by remember(uri, maxSize) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uri, maxSize) {
        bitmap = if (uri.isBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val source = if (uri.startsWith("asset:wallpapers/")) ImageDecoder.createSource(activity.assets, uri.removePrefix("asset:"))
                    else ImageDecoder.createSource(activity.contentResolver, Uri.parse(uri))
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val ratio = maxOf(info.size.width, info.size.height) / maxSize.toFloat()
                    if (ratio > 1) decoder.setTargetSize((info.size.width / ratio).toInt(), (info.size.height / ratio).toInt())
                }
            }.getOrNull()
        }
    }
    return bitmap
}

@Composable private fun WallpaperBackdrop(bitmap: Bitmap?, overlay: Boolean, p: Palette) {
    Box(Modifier.fillMaxSize()) {
        bitmap?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize().then(if (overlay) Modifier.blur(18.dp) else Modifier), contentScale = ContentScale.Crop) }
        if (overlay) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(p.surface.copy(alpha = if (bitmap == null) .94f else .75f), p.surface.copy(alpha = if (bitmap == null) .94f else .55f), p.surface.copy(alpha = if (bitmap == null) .94f else .68f)))))
        else Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .06f), Color.Transparent, Color.Black.copy(alpha = .32f)))))
    }
}

// Keep the Home pointer handler mounted while the drawer is revealed over it.
@Composable
fun Modifier.homeGestures(density: Float, bottomInset: Float, drawer: PageMotion, notifications: () -> Unit): Modifier {
    val latestNotifications by rememberUpdatedState(notifications)
    val gestureScope = rememberCoroutineScope()
    return pointerInput(density, bottomInset, drawer) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val start = down.position
            var last = start
            var target: Page? = null
            var notified = false
            var released = false
            var idleFrameMillis = 0L
            val idleFrames = gestureScope.launch {
                var previous = withFrameNanos { it }
                while (true) {
                    val frame = withFrameNanos { it }
                    // A blocked render frame is not evidence that the user held their finger still.
                    idleFrameMillis += ((frame - previous) / 1_000_000L).coerceIn(0L, 32L)
                    previous = frame
                }
            }
            var lastMotionDelta = Offset.Zero
            var lastMotionTime = down.uptimeMillis
            var lastMotionVelocity = androidx.compose.ui.unit.Velocity.Zero
            val velocity = VelocityTracker()
            velocity.addPosition(down.uptimeMillis, start)
            try {
                do {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    val total = change.position - start
                    val amount = change.position - last
                    last = change.position
                    if (!change.pressed) {
                        target?.let {
                            drawer.release(DrawerRules.releaseVelocity(
                                DrawerRules.axisDelta(it, lastMotionVelocity.x, lastMotionVelocity.y),
                                DrawerRules.axisDelta(it, total.x, total.y),
                                DrawerRules.axisDelta(it, lastMotionDelta.x, lastMotionDelta.y),
                                lastMotionTime - down.uptimeMillis, idleFrameMillis))
                        }
                        released = true
                        break
                    }
                    if (amount != Offset.Zero) {
                        change.historical.forEach { velocity.addPosition(it.uptimeMillis, it.position) }
                        velocity.addPosition(change.uptimeMillis, change.position)
                        lastMotionDelta = amount
                        idleFrameMillis = 0L
                        lastMotionVelocity = velocity.calculateVelocity()
                        lastMotionTime = change.uptimeMillis
                    }
                    if (change.isConsumed && target == null) break
                    if (target == null && !notified && total.getDistance() > viewConfiguration.touchSlop) {
                        if (Rules.opensNotifications(start.y / density, total.x / density, total.y / density, size.height / density, bottomInset)) {
                            notified = true
                            latestNotifications()
                        } else {
                            target = Rules.gesture(start.x / density, start.y / density, total.x / density, total.y / density,
                                size.width / density, size.height / density, bottomInset)
                            target?.let {
                                drawer.begin(it)
                                drawer.drag(DrawerRules.axisDelta(it, total.x, total.y))
                            }
                        }
                    } else if (target != null) drawer.drag(DrawerRules.axisDelta(target, amount.x, amount.y))
                    if (target != null || notified) change.consume()
                } while (event.changes.any { it.pressed })
            } finally {
                idleFrames.cancel()
                if (target != null && !released) drawer.release(0f)
            }
        }
    }
}
