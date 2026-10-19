package com.alexmollard.launcher.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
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
    val homeRequest = activity.homeRequest.intValue
    val scope = rememberCoroutineScope()
    var installed by remember { mutableStateOf(emptyList<AppEntry>()) }
    var loading by remember { mutableStateOf(true) }
    var pageName by rememberSaveable { mutableStateOf(Page.Home.name) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var homeMenu by remember { mutableStateOf(false) }
    var editApp by remember { mutableStateOf<AppEntry?>(null) }
    var weather by remember { mutableStateOf(activity.content.cachedWeather()) }
    var weatherRequest by remember { mutableIntStateOf(0) }
    var lastWeatherRequest by remember { mutableIntStateOf(0) }
    var stories by remember { mutableStateOf(activity.content.cachedStories()) }
    var appointment by remember { mutableStateOf<CalendarEntry?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    var newsStatus by remember { mutableStateOf("") }
    val readingStatus by activity.content.readingStatus.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    // Capture JSON-backed values before memoised screen lambdas so every relevant update is observed.
    val history = remember(revision) { store.history() }
    val selectedTheme = remember(revision) { store.theme }
    val selectedCity = remember(revision) { store.city }
    val wallpaperUri = remember(revision) { store.wallpaperUri }
    val ranked = remember(installed, history) { Rules.rank(installed, history, System.currentTimeMillis()) }
    val p = launcherPalette(selectedTheme)
    val page = Page.valueOf(pageName)
    fun navigate(next: Page) { pageName = next.name }
    fun message(text: String) { scope.launch { snackbar.showSnackbar(text) } }
    fun refreshContent(force: Boolean = false) {
        if (refreshing) return
        scope.launch {
            refreshing = true
            try {
                val sources = store.feedSources ?: activity.content.defaultSources
                stories = activity.content.loadStories(sources, force)
                newsStatus = if (stories.isEmpty() && sources.isNotEmpty()) "No stories available. Try refreshing or check your sources." else ""
            } catch (_: Exception) { newsStatus = "Couldn’t refresh. Saved stories are still available." }
            finally { refreshing = false }
        }
    }
    LaunchedEffect(tick) {
        try {
            installed = activity.apps.load()
            store.mergeUsage(activity.apps.usageHistory(installed))
            appointment = activity.content.loadCalendar()
        } catch (_: Exception) { message("Couldn’t refresh all phone data. Your saved settings are safe.") }
        finally { loading = false }
    }
    LaunchedEffect(homeRequest) { if (homeRequest > 0) { navigate(Page.Home); settings = false } }
    LaunchedEffect(selectedCity, tick, weatherRequest, page) {
        val city = selectedCity
        if (city != null) {
            val cached = activity.content.cachedWeather()?.takeIf { it.city == city }
            val force = weatherRequest != lastWeatherRequest
            lastWeatherRequest = weatherRequest
            if (Rules.weatherRefreshDue(city.name, cached?.city?.name, cached?.fetchedAt ?: 0L, System.currentTimeMillis(), force)) {
                try { weather = activity.content.loadWeather(city) }
                catch (error: kotlinx.coroutines.CancellationException) { throw error }
                catch (_: Exception) { weather = cached; message("Weather unavailable. Showing the last saved reading, if available.") }
            } else weather = cached
        } else weather = null
    }
    LaunchedEffect(page) { if (page == Page.Space) refreshContent() }
    SideEffect {
        WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
            isAppearanceLightStatusBars = p.light
            isAppearanceLightNavigationBars = p.light
        }
    }
    BackHandler(enabled = settings || page != Page.Home) {
        if (settings) settings = false else navigate(Page.Home)
    }
    val widgetMessage by activity.widgets.message.collectAsState()
    LaunchedEffect(widgetMessage) { widgetMessage?.let { message(it) } }
    LauncherTheme(p) {
        Box(Modifier.fillMaxSize()) {
            WallpaperBackdrop(activity, wallpaperUri, page != Page.Home || settings, p)
            AnimatedContent(targetState = page, label = "page", transitionSpec = {
                when {
                    targetState == Page.Space -> (slideInHorizontally(tween(200)) { it } + fadeIn(tween(170))) togetherWith (slideOutHorizontally(tween(200)) { -it / 4 } + fadeOut(tween(130)))
                    targetState == Page.Home && initialState == Page.Space -> (slideInHorizontally(tween(200)) { -it / 4 } + fadeIn(tween(170))) togetherWith (slideOutHorizontally(tween(200)) { it } + fadeOut(tween(120)))
                    targetState != Page.Home -> (slideInVertically(tween(210)) { it } + fadeIn(tween(180))) togetherWith fadeOut(tween(100))
                    else -> fadeIn(tween(160)) togetherWith (slideOutVertically(tween(200)) { it } + fadeOut(tween(150)))
                }.using(SizeTransform(clip = false))
            }) { current ->
                val launch: (AppEntry) -> Unit = { app ->
                    if (activity.apps.launch(app)) { store.recordLaunch(app.id); navigate(Page.Home) }
                    else { message("${app.label} is no longer available."); activity.refreshTick.intValue++ }
                }
                when (current) {
                    Page.Home -> HomeScreen(activity, installed, weather, p, ::navigate, { homeMenu = true }, { settings = true }, launch)
                    Page.Apps -> AppsScreen(activity, installed, loading, p, launch, { editApp = it }, { navigate(Page.Home) }, { settings = true })
                    Page.Recents -> RecentsScreen(activity, ranked, p, launch, { editApp = it }, { navigate(Page.Home) }, { settings = true })
                    Page.Space -> SpaceScreen(activity, appointment, stories, refreshing, newsStatus.ifBlank { readingStatus }, p, { refreshContent(true) }, { navigate(Page.Home) }, { settings = true }, ::message)
                }
            }
            if (settings) SettingsScreen(activity, p, weather, { weatherRequest++ }, { settings = false }, { refreshContent(true) }, ::message)
            SnackbarHost(snackbar, Modifier.align(androidx.compose.ui.Alignment.BottomCenter).navigationBarsPadding().padding(16.dp))
        }
        if (homeMenu) AlertDialog(onDismissRequest = { homeMenu = false }, title = { Text("Make it yours") }, text = {
            Column {
                listOf("Apps" to Page.Apps, "Recents" to Page.Recents, "Your space" to Page.Space).forEach { (title, next) ->
                    TextButton(onClick = { navigate(next); homeMenu = false }) { Text(title) }
                }
                TextButton(onClick = { settings = true; homeMenu = false }) { Text("Appearance & settings") }
            }
        }, confirmButton = { TextButton(onClick = { homeMenu = false }) { Text("Close") } })
        editApp?.let { app -> AppActions(activity, app, installed, p) { editApp = null } }
    }
}

@Composable private fun WallpaperBackdrop(activity: MainActivity, uri: String, overlay: Boolean, p: Palette) {
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uri) {
        bitmap = if (uri.isBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(activity.contentResolver, Uri.parse(uri))) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val ratio = maxOf(info.size.width, info.size.height) / 1800f
                    if (ratio > 1) decoder.setTargetSize((info.size.width / ratio).toInt(), (info.size.height / ratio).toInt())
                }
            }.getOrNull()
        }
    }
    Box(Modifier.fillMaxSize()) {
        bitmap?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize().then(if (overlay) Modifier.blur(18.dp) else Modifier), contentScale = ContentScale.Crop) }
        if (overlay) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(p.surface.copy(alpha = if (bitmap == null) .94f else .75f), p.surface.copy(alpha = if (bitmap == null) .94f else .55f), p.surface.copy(alpha = if (bitmap == null) .94f else .68f)))))
        else Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .06f), Color.Transparent, Color.Black.copy(alpha = .32f)))))
    }
}

// Input measured in dp; system navigation inset is excluded from the launch gesture region.
fun Modifier.homeGestures(density: Float, bottomInset: Float, navigate: (Page) -> Unit): Modifier = pointerInput(density, bottomInset) {
    var start = Offset.Zero
    var delta = Offset.Zero
    detectDragGestures(onDragStart = { start = it; delta = Offset.Zero }, onDrag = { change, amount ->
        delta += amount
        if (delta.getDistance() > 24 * density) change.consume()
    }, onDragEnd = {
        Rules.gesture(start.x / density, start.y / density, delta.x / density, delta.y / density, size.width / density, size.height / density, bottomInset)?.let(navigate)
    })
}
