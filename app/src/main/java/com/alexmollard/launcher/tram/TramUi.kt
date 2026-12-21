package com.alexmollard.launcher.tram

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexmollard.launcher.MainActivity
import com.alexmollard.launcher.ui.*
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private fun clock(time: Long): String = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
private fun openTracker(activity: MainActivity, stop: TramStop) {
    val intent = activity.packageManager.getLaunchIntentForPackage("com.yarratrams.tramtracker")
    if (intent != null && activity.open(intent)) return
    activity.open(Intent(Intent.ACTION_VIEW, Uri.parse("https://tramtracker.com.au/pid.html?tid=${stop.number}")))
}

@Composable fun TramCard(activity: MainActivity, state: TramState, p: Palette) {
    val revision by activity.store.revision.collectAsState()
    val selectedKey = remember(revision) { activity.store.selectedTramStop }
    val selected = TramRules.selectedStop(state.stops, selectedKey) ?: return
    val names = remember(revision) { activity.store.tramNames }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Trams", Modifier.weight(1f), color = p.ink, fontSize = 20.sp, lineHeight = 27.sp, fontFamily = FontFamily.Serif)
            IconButton(onClick = state::refreshNow, enabled = !state.checking) {
                if (state.checking) CircularProgressIndicator(Modifier.size(17.dp), color = p.accent, strokeWidth = 2.dp)
                else Icon(Icons.Outlined.Refresh, "Refresh tram departures", Modifier.size(19.dp), tint = p.muted)
            }
        }
        if (state.stops.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            state.stops.forEach { stop ->
                val active = stop.key == selected.key
                val colour by androidx.compose.animation.animateColorAsState(if (active) p.accent else p.muted, label = "Journey colour")
                Column(Modifier.width(IntrinsicSize.Min).widthIn(min = 56.dp).selectable(selected = active, role = Role.Tab,
                    onClick = { activity.store.selectedTramStop = stop.key }), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                        Text(TramRules.journeyLabel(stop, names), color = colour, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                    Box(Modifier.fillMaxWidth().height(2.dp).background(if (active) p.accent else androidx.compose.ui.graphics.Color.Transparent))
                }
            }
        }
        androidx.compose.animation.Crossfade(targetState = selected, animationSpec = androidx.compose.animation.core.tween(150), label = "Tram journey") { stop ->
            TramJourney(activity, stop, state, p)
        }
    }
}

@Composable private fun TramJourney(activity: MainActivity, stop: TramStop, state: TramState, p: Palette) {
    val snapshot = state.snapshots[stop.key]
    val failed = stop.key in state.errors
    val stale = snapshot != null && (failed || TramRules.stale(snapshot.fetchedAt, state.now))
    val next = snapshot?.departures.orEmpty().filter { TramRules.upcoming(it.arrival, state.now) }.take(2)
    Column(Modifier.fillMaxWidth().clickable { openTracker(activity, stop) }.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Tram, null, Modifier.size(19.dp), tint = p.accent)
            Text(stop.name, Modifier.weight(1f).padding(start = 10.dp, end = 8.dp), color = p.ink, fontSize = 14.sp, lineHeight = 20.sp)
            Icon(Icons.Outlined.ChevronRight, "Open tramTracker for ${stop.name}", Modifier.size(18.dp), tint = p.muted)
        }
        Text("${stop.route} → ${stop.destination}", color = p.muted, fontSize = 12.sp, lineHeight = 18.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            next.forEach { departure ->
                val time = if (stale) clock(departure.arrival) else TramRules.countdown(departure.arrival, state.now)
                Column {
                    Text(time, color = p.ink, fontSize = 23.sp, lineHeight = 29.sp, fontFamily = FontFamily.Serif)
                    if (!departure.realtime || departure.disruption) Text(
                        if (departure.disruption) "Service change" else "Timetable", color = p.muted, fontSize = 10.sp, lineHeight = 15.sp)
                }
            }
        }
        val status = when {
            snapshot == null && state.checking -> "Checking departures…"
            snapshot == null -> "Live departures unavailable"
            stale -> "Last update ${clock(snapshot.fetchedAt)} · live updates unavailable"
            next.isEmpty() -> "No departures listed · ${clock(snapshot.fetchedAt)}"
            else -> "tramTRACKER · updated ${clock(snapshot.fetchedAt)}"
        }
        Text(status, color = p.muted, fontSize = 10.sp, lineHeight = 16.sp)
    }
}

@Composable fun TramSettings(activity: MainActivity, state: TramState, p: Palette, dismiss: () -> Unit) {
    val revision by activity.store.revision.collectAsState()
    val saved = remember(revision) { activity.store.tramStops }
    val names = remember(revision) { activity.store.tramNames }
    var adding by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf<TramStop?>(null) }
    var name by remember { mutableStateOf("") }
    naming?.let { stop -> LauncherSheet(onDismissRequest = { naming = null }, title = { Text("Name this journey") }, text = {
        QuietMessage("Shown on the journey tab, e.g. Home or Work. Never sent anywhere.", p)
        OutlinedTextField(name, { name = it.take(20) }, label = { Text(TramRules.journeyLabel(stop)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
    }, confirmButton = { Button(shape = com.alexmollard.launcher.ui.Sharp, onClick = {
        activity.store.tramNames = names - stop.key + (stop.key to name.trim()); naming = null
    }) { Text("Save") } }, dismissButton = { TextButton(shape = com.alexmollard.launcher.ui.Sharp, onClick = { naming = null }) { Text("Cancel") } }) }
    if (adding) TramStopPicker(activity, saved, p, back = { adding = false }, dismiss = dismiss) { stop ->
        activity.store.tramStops = saved + stop
        adding = false
    } else LauncherSheet(onDismissRequest = dismiss, title = { Text("Trams") }, text = {
        saved.forEach { stop ->
            MenuAction(stop.name, onClick = { openTracker(activity, stop) }, subtitle = listOfNotNull(names[stop.key], "${stop.route} → ${stop.destination}").joinToString(" · "), showChevron = false,
                trailing = { Row {
                    IconButton(onClick = { name = names[stop.key].orEmpty(); naming = stop }) { Icon(Icons.Outlined.Edit, "Name the journey to ${stop.destination}") }
                    IconButton(onClick = { activity.store.tramStops = saved.filterNot { it.key == stop.key }; activity.store.tramNames = names - stop.key }) {
                        Icon(Icons.Outlined.DeleteOutline, "Remove ${stop.name} toward ${stop.destination}")
                    }
                } })
        }
        MenuAction("Add a stop", onClick = { adding = true }, enabled = saved.size < 3, subtitle = "Save up to three stops and directions", icon = Icons.Outlined.Add)
        MenuAction(if (state.checking) "Checking departures…" else "Refresh departures", onClick = state::refreshNow,
            enabled = saved.isNotEmpty() && !state.checking, icon = Icons.Outlined.Refresh, showChevron = false)
        MenuAction("About the live data", onClick = { activity.open(Intent(Intent.ACTION_VIEW, Uri.parse("https://tramtracker.com.au/"))) },
            subtitle = "tramTRACKER · updates while Your space is open", icon = Icons.Outlined.Info)
    })
}

@Composable private fun TramStopPicker(activity: MainActivity, saved: List<TramStop>, p: Palette,
    back: () -> Unit, dismiss: () -> Unit, select: (TramStop) -> Unit) {
    val repository = remember(activity) { TramRepository(activity) }
    var direction by remember { mutableStateOf<TramDirection?>(null) }
    var routes by remember { mutableStateOf(emptyList<TramDirection>()) }
    var stops by remember { mutableStateOf(emptyList<TramStop>()) }
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(direction, retry) {
        loading = true; error = ""
        try { val chosen = direction; if (chosen == null) routes = repository.directions() else stops = repository.stops(chosen) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { error = "Couldn’t load ${if (direction == null) "routes" else "stops"}. Check your connection and try again." }
        finally { loading = false }
    }
    fun goBack() { if (direction == null) back() else { direction = null; query = ""; stops = emptyList() } }
    LauncherSheet(onDismissRequest = dismiss, back = ::goBack, title = { Text(if (direction == null) "Choose direction" else "Choose stop") }, text = {
        direction?.let { Text("${it.route} → ${it.destination}", Modifier.padding(bottom = 12.dp), color = p.muted, fontSize = 13.sp, lineHeight = 19.sp) }
        OutlinedTextField(query, { query = it.take(100) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(if (direction == null) "Route or destination" else "Stop name or number") })
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 16.dp))
        if (error.isNotBlank()) { QuietMessage(error, p); MenuAction("Try again", onClick = { retry++ }, icon = Icons.Outlined.Refresh, showChevron = false) }
        if (direction == null) {
            val filtered = routes.filter { if (query.toIntOrNull() != null) it.route == query.toIntOrNull() else it.destination.contains(query, true) || it.route.toString().contains(query) }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                items(filtered, key = { "${it.route}:${it.up}" }) { route ->
                    MenuAction("${route.route} · ${route.destination}", onClick = { direction = route; query = "" }, icon = Icons.Outlined.Tram)
                }
                if (!loading && error.isBlank() && filtered.isEmpty()) item { QuietMessage("No matching routes.", p) }
            }
        } else {
            val filtered = stops.filter { it.name.contains(query, true) || it.number.toString().contains(query) || it.suburb.contains(query, true) }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                items(filtered, key = { it.key }) { stop ->
                    val chosen = saved.any { it.key == stop.key }
                    MenuAction(stop.name, onClick = { select(stop) }, subtitle = stop.suburb, enabled = !chosen, showChevron = false,
                        trailing = { if (chosen) Icon(Icons.Outlined.Check, "Already saved") })
                }
                if (!loading && error.isBlank() && filtered.isEmpty()) item { QuietMessage("No matching stops.", p) }
            }
        }
    })
}
