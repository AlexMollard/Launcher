package com.alexmollard.launcher.ui

import android.content.Intent
import android.content.pm.ShortcutInfo
import android.net.Uri
import android.provider.Settings
import android.text.format.Formatter
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexmollard.launcher.MainActivity
import com.alexmollard.launcher.core.AppEntry
import com.alexmollard.launcher.core.Rules
import com.alexmollard.launcher.proton.NotificationDots
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val APP_GROUPS = listOf("Social", "Everyday", "Fitness", "Games", "Media", "Tools", "Other")

/** One icon renderer for every surface; the dot marks unread notifications. */
@Composable fun AppIcon(activity: MainActivity, app: AppEntry, p: Palette, size: Dp, dot: Boolean = false) {
    val prepared = activity.apps.preparedIcon(app)
    val mono = prepared?.monochrome == true
    val genericIcon = if (mono) null else when (app.packageName) {
        "com.android.camera", "com.android.camera2", "com.sec.android.app.camera" -> Icons.Outlined.CameraAlt
        "com.android.documentsui", "com.google.android.documentsui" -> Icons.Outlined.Folder
        "com.android.settings" -> Icons.Outlined.Settings
        else -> null
    }
    val bitmap = remember(prepared, genericIcon) { if (genericIcon == null) prepared?.bitmap?.asImageBitmap() else null }
    Box(Modifier.size(size)) {
        if (bitmap != null) Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, colorFilter = if (mono) ColorFilter.tint(p.ink) else null)
        else Icon(genericIcon ?: Icons.Outlined.Apps, null, Modifier.fillMaxSize(), tint = p.ink)
        if (dot) Box(Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-3).dp).size(8.dp).clip(CircleShape).background(p.accent).border(1.5.dp, p.surface, CircleShape))
    }
}

@Composable fun unreadCounts(): Map<String, Int> = NotificationDots.counts.collectAsState().value

@Composable fun AppActions(activity: MainActivity, app: AppEntry, apps: List<AppEntry>, p: Palette, launch: (AppEntry) -> Unit,
    notify: (String, String?, (() -> Unit)?) -> Unit, dismiss: () -> Unit) {
    val store = activity.store
    val revision by store.revision.collectAsState()
    val dock = remember(revision, apps) { if (store.favouritesConfigured) store.favourites else Rules.favourites(apps, null).map { it.id } }
    val group = remember(revision) { store.groupOverrides[app.id] ?: app.group }
    val hiddenRecents = remember(revision) { app.id in store.hiddenRecents }
    val hiddenApps = remember(revision) { app.id in store.hiddenApps }
    val pins = remember(revision) { store.pinnedApps }
    val pinned = app.id in pins
    val inDock = app.id in dock
    val unread = unreadCounts()[app.packageName] ?: 0
    var page by remember(app.id) { mutableStateOf("") }
    var name by remember(app.id) { mutableStateOf(app.label) }
    var details by remember(app.id) { mutableStateOf<com.alexmollard.launcher.platform.Apps.Details?>(null) }
    var shortcuts by remember(app.id) { mutableStateOf(emptyList<ShortcutInfo>()) }
    val system = remember(app.id) { activity.apps.isSystemApp(app) }
    LaunchedEffect(app.id) {
        details = activity.apps.details(app)
        shortcuts = withContext(Dispatchers.IO) { activity.apps.shortcuts(app) }
    }
    fun appInfo() = activity.open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}")))
    fun addToDock() {
        val missing = dock.indexOfFirst { id -> apps.none { it.id == id } }
        when {
            dock.size < Rules.DOCK_CAPACITY -> store.favourites = dock + app.id
            missing >= 0 -> store.favourites = dock.toMutableList().apply { set(missing, app.id) }
            else -> page = "dock"
        }
    }
    LauncherSheet(onDismissRequest = dismiss, back = if (page.isNotBlank()) ({ page = "" }) else null,
        title = {
            if (page.isBlank()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppIcon(activity, app, p, 30.dp)
                Column {
                    Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val facts = listOfNotNull(group, details?.version?.let { "v$it" }, details?.bytes?.let { Formatter.formatShortFileSize(activity, it) })
                    Text(facts.joinToString(" · "), fontFamily = FontFamily.Default, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else Text(when (page) { "dock" -> "Choose dock slot"; "group" -> "Move to group"; else -> "Rename" })
        }, text = {
        Crossfade(targetState = page, animationSpec = tween(140), label = "App action page") { shownPage ->
        Column {
        when (shownPage) {
            "dock" -> {
                Text("Replace one of your five dock apps with ${app.label}.", color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))
                dock.forEachIndexed { index, id ->
                    MenuAction(apps.find { it.id == id }?.label ?: "Empty slot", onClick = {
                        store.favourites = dock.toMutableList().apply { set(index, app.id) }; page = ""
                    }, subtitle = "Dock slot ${index + 1}", icon = Icons.Outlined.SwapHoriz, showChevron = false)
                }
            }
            "group" -> APP_GROUPS.forEach { choice ->
                MenuAction(choice, onClick = { store.groupOverrides = store.groupOverrides + (app.id to choice); page = "" },
                    showChevron = false, trailing = { if (group == choice) Icon(Icons.Outlined.Check, "Current group", tint = p.accent) })
            }
            "rename" -> {
                OutlinedTextField(name, { name = it.take(40) }, label = { Text("Name on this launcher") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Original name: ${app.originalLabel}. Search finds both.", color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    if (app.label != app.originalLabel) TextButton(onClick = { store.renames = store.renames - app.id; page = "" }) { Text("Use original name") }
                    Button(enabled = name.isNotBlank(), onClick = {
                        store.renames = if (name.trim() == app.originalLabel) store.renames - app.id else store.renames + (app.id to name.trim()); page = ""
                    }) { Text("Save") }
                }
            }
            else -> {
                if (shortcuts.isNotEmpty()) {
                    MenuLabel("Shortcuts")
                    shortcuts.forEach { shortcut ->
                        MenuAction(shortcut.shortLabel?.toString() ?: shortcut.id, onClick = {
                            if (activity.apps.startShortcut(shortcut)) { activity.store.recordLaunch(app.id); dismiss() }
                            else notify("That shortcut isn't available right now.", null, null)
                        }, icon = Icons.Outlined.Bolt, showChevron = false)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StateTile(if (inDock) "In dock" else "Add to dock", if (inDock) "Slot ${dock.indexOf(app.id) + 1}" else "${dock.size} of ${Rules.DOCK_CAPACITY} used",
                        inDock, Icons.Outlined.Dock, p, Modifier.weight(1f)) { if (inDock) store.favourites = dock - app.id else addToDock() }
                    StateTile(if (pinned) "Pinned" else "Pin", "${pins.size} of ${Rules.PINNED_APP_CAPACITY} used", pinned, Icons.Outlined.PushPin, p, Modifier.weight(1f),
                        enabled = pinned || pins.size < Rules.PINNED_APP_CAPACITY) { store.pinnedApps = if (pinned) pins - app.id else pins + app.id }
                    StateTile(if (hiddenRecents) "Hidden" else "Hide", "from Recents", hiddenRecents, Icons.Outlined.History, p, Modifier.weight(1f)) {
                        store.hiddenRecents = if (hiddenRecents) store.hiddenRecents - app.id else store.hiddenRecents + app.id
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                MenuAction("Move to group", onClick = { page = "group" }, subtitle = group, icon = Icons.Outlined.Folder)
                MenuAction("Rename", onClick = { name = app.label; page = "rename" }, subtitle = if (app.label != app.originalLabel) "Originally ${app.originalLabel}" else null, icon = Icons.Outlined.Edit)
                MenuAction(if (hiddenApps) "Show in Apps" else "Hide from Apps", onClick = {
                    store.hiddenApps = if (hiddenApps) store.hiddenApps - app.id else store.hiddenApps + app.id
                }, subtitle = "Search still finds hidden apps", icon = if (hiddenApps) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, showChevron = false)
                MenuAction("Notifications", onClick = {
                    activity.open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, app.packageName)) || appInfo()
                }, subtitle = if (unread > 0) "$unread unread" else null, icon = Icons.Outlined.Notifications)
                MenuAction("Open in Play Store", onClick = { if (!activity.openPlayStore(app.packageName)) notify("No app store is available.", null, null) }, icon = Icons.Outlined.Storefront)
                MenuAction("Share app", onClick = {
                    activity.open(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, "${app.originalLabel}: https://play.google.com/store/apps/details?id=${app.packageName}"), null))
                }, icon = Icons.Outlined.Share, showChevron = false)
                MenuAction("App info", onClick = { appInfo() }, icon = Icons.Outlined.Info)
                if (system) MenuAction("Disable in App info", onClick = { appInfo() }, subtitle = "System apps can't be uninstalled", icon = Icons.Outlined.Block)
                else MenuAction("Uninstall", onClick = {
                    if (!activity.uninstall(app.packageName, app.label)) notify("Couldn't open the uninstall dialog.", "App info") { appInfo() }
                }, subtitle = listOfNotNull("in dock".takeIf { inDock }, "pinned".takeIf { pinned }).takeIf { it.isNotEmpty() }?.joinToString(prefix = "Also removes it from Launcher: "),
                    icon = Icons.Outlined.Delete, destructive = true, showChevron = false)
            }
        }
        }
        }
    })
}

/** A toggle that shows its state, so the sheet never words a setting as a command. */
@Composable private fun StateTile(title: String, subtitle: String, on: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector, p: Palette,
    modifier: Modifier, enabled: Boolean = true, toggle: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.clip(shape).background(if (on) p.accent.copy(alpha = .16f) else p.ink.copy(alpha = .05f))
        .then(if (on) Modifier.border(1.5.dp, p.accent, shape) else Modifier)
        .toggleable(on, enabled = enabled, role = Role.Switch) { toggle() }
        .heightIn(min = 76.dp).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, Modifier.size(18.dp), tint = if (enabled) p.accent else p.muted.copy(alpha = .4f))
        Text(title, color = p.ink.copy(alpha = if (enabled) 1f else .4f), fontSize = 13.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, color = p.muted, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 2)
    }
}
