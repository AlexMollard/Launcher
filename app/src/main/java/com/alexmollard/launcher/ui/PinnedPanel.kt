package com.alexmollard.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import com.alexmollard.launcher.core.Rules
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexmollard.launcher.MainActivity
import com.alexmollard.launcher.core.AppEntry

/** A quiet edge rail; the parent owns its surface and finger-tracking motion. */
@Composable fun PinnedPanel(
    activity: MainActivity,
    apps: List<AppEntry>,
    p: Palette,
    launch: (AppEntry) -> Unit,
    edit: (AppEntry) -> Unit,
    close: () -> Unit,
    listState: LazyListState,
    allApps: List<AppEntry>,
    notify: (String, String?, (() -> Unit)?) -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    val store = activity.store
    var options by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var arranging by rememberSaveable { mutableStateOf(false) }
    val revision by store.revision.collectAsState()
    val ids = remember(revision) { store.pinnedApps }
    val iconsOnly = remember(revision) { store.pinsIconsOnly }
    val unread = unreadCounts()
    val byId = remember(apps) { apps.associateBy { it.id } }
    val unavailable = remember(ids, apps, loading) { if (loading) emptyList() else ids.filterNot { it in byId } }
    fun unpin(id: String) {
        val before = store.pinnedApps
        store.pinnedApps = before - id
        notify("Unpinned ${byId[id]?.label ?: id.substringBefore('/')}", "Undo") { store.pinnedApps = before }
    }
    Column(modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Pins", Modifier.weight(1f), color = p.ink, fontFamily = FontFamily.Serif,
                fontSize = 20.sp, lineHeight = 27.sp)
            if (arranging) IconButton(onClick = { arranging = false }) { Icon(Icons.Outlined.Check, "Finish arranging", Modifier.size(20.dp), tint = p.accent) }
            else IconButton(onClick = { options = true }) {
                Icon(Icons.Outlined.MoreHoriz, "Pinned apps options", Modifier.size(20.dp), tint = p.muted)
            }
        }
        if (arranging) Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ReorderColumn(ids, p, commit = { store.pinnedApps = it }) { id ->
                val app = byId[id]
                if (app != null) AppIcon(activity, app, p, 20.dp)
                Text(app?.label ?: id.substringBefore('/'), Modifier.weight(1f).padding(start = 8.dp), color = p.ink.copy(alpha = if (app == null) .5f else 1f),
                    fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = { unpin(id) }, Modifier.size(36.dp)) { Icon(Icons.Outlined.Close, "Unpin ${app?.label ?: id}", Modifier.size(16.dp), tint = p.muted) }
            }
        } else LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState,
            contentPadding = PaddingValues(bottom = 8.dp)) {
            if (apps.isEmpty() && unavailable.isEmpty()) item(key = "empty") {
                QuietMessage(if (loading) "Loading pinned apps…" else "Keep up to ${Rules.PINNED_APP_CAPACITY} apps one swipe away.", p)
            }
            items(apps, key = { it.id }) { app ->
                PinnedAppRow(activity, app, p, iconsOnly, (unread[app.packageName] ?: 0) > 0, { launch(app) }, { edit(app) })
            }
            items(unavailable, key = { "gone:$it" }) { id ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(id.substringBefore('/').substringAfterLast('.'), color = p.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Not installed", color = p.muted.copy(alpha = .7f), fontSize = 10.sp)
                    }
                    IconButton(onClick = { unpin(id) }, Modifier.size(36.dp)) { Icon(Icons.Outlined.Close, "Remove uninstalled pin", Modifier.size(16.dp), tint = p.muted) }
                }
            }
        }
        if (!arranging) Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable { picking = true }.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.PushPin, null, Modifier.size(18.dp), tint = p.accent)
            Text("Pin apps", Modifier.weight(1f), color = p.accent, fontSize = 13.sp)
            Text("${ids.size}/${Rules.PINNED_APP_CAPACITY}", color = p.muted, fontSize = 11.sp)
        }
    }
    if (options) LauncherSheet(onDismissRequest = { options = false }, title = { Text("Pinned apps") }, text = {
        MenuAction("Choose pinned apps", { options = false; picking = true }, subtitle = "${ids.size} of ${Rules.PINNED_APP_CAPACITY} slots used", icon = Icons.Outlined.PushPin)
        if (ids.size > 1) MenuAction("Arrange and unpin", { options = false; arranging = true }, icon = Icons.Outlined.DragIndicator, showChevron = false)
        Row(Modifier.fillMaxWidth().clickable { store.pinsIconsOnly = !iconsOnly }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Icons only", Modifier.weight(1f), color = p.ink, fontSize = 16.sp)
            Switch(iconsOnly, { store.pinsIconsOnly = it })
        }
        MenuAction("Close panel", { options = false; close() }, icon = Icons.Outlined.Close, showChevron = false)
    })
    if (picking) AppPicker(activity, allApps, p, "Pinned apps", initial = ids.toSet(), multi = true, limit = Rules.PINNED_APP_CAPACITY,
        done = { chosen -> store.pinnedApps = ids.filter { it in chosen } + chosen.filterNot { it in ids }; picking = false }, dismiss = { picking = false })
}

@OptIn(ExperimentalFoundationApi::class)
@Composable private fun PinnedAppRow(activity: MainActivity, app: AppEntry, p: Palette, iconsOnly: Boolean, dot: Boolean, launch: () -> Unit, edit: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .96f else 1f,
        tween(if (pressed) 70 else 120), label = "Pinned app press")
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .combinedClickable(interactionSource = interaction, indication = LocalIndication.current,
            onClick = launch, onLongClick = edit, onClickLabel = if (iconsOnly) "Open ${app.label}" else null, onLongClickLabel = "App options")
        .semantics(mergeDescendants = true) { if (iconsOnly) contentDescription = app.label }
        .padding(horizontal = 4.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (iconsOnly) Arrangement.Center else Arrangement.spacedBy(12.dp)) {
        AppIcon(activity, app, p, if (iconsOnly) 30.dp else 23.dp, dot)
        if (!iconsOnly) Text(app.label, Modifier.weight(1f), color = p.ink, fontSize = 12.sp, lineHeight = 18.sp,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
