package com.alexmollard.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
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
    browseApps: () -> Unit,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    var options by rememberSaveable { mutableStateOf(false) }
    val revision by activity.store.revision.collectAsState()
    val unavailable = remember(revision, apps, loading) { if (loading) emptyList() else activity.store.pinnedApps.filterNot { id -> apps.any { it.id == id } } }
    Column(modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Pins", Modifier.weight(1f), color = p.ink, fontFamily = FontFamily.Serif,
                fontSize = 20.sp, lineHeight = 27.sp)
            IconButton(onClick = { options = true }) {
                Icon(Icons.Outlined.MoreHoriz, "Pinned apps options", Modifier.size(20.dp), tint = p.muted)
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState,
            contentPadding = PaddingValues(bottom = 16.dp)) {
            if (apps.isEmpty()) item(key = "empty") { QuietMessage(if (loading) "Loading pinned apps…" else "No pinned apps yet.", p) }
            items(apps, key = { it.id }) { app ->
                PinnedAppRow(activity, app, p, { launch(app) }, { edit(app) })
            }
        }
    }
    if (options) LauncherSheet(onDismissRequest = { options = false }, title = { Text("Pinned apps") }, text = {
        MenuAction("Pin apps", { options = false; browseApps() }, icon = Icons.Outlined.PushPin)
        if (unavailable.isNotEmpty()) {
            MenuLabel("Unavailable apps")
            unavailable.forEach { id ->
                MenuAction("Remove ${id.substringBefore('/')}", onClick = { activity.store.pinnedApps -= id },
                    subtitle = "Not installed \u00b7 free this pin slot", showChevron = false)
            }
        }
        MenuAction("Close panel", { options = false; close() }, icon = Icons.Outlined.Close, showChevron = false)
    })
}

@OptIn(ExperimentalFoundationApi::class)
@Composable private fun PinnedAppRow(activity: MainActivity, app: AppEntry, p: Palette, launch: () -> Unit, edit: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .96f else 1f,
        tween(if (pressed) 70 else 120), label = "Pinned app press")
    val prepared = activity.apps.preparedIcon(app)
    val mono = prepared?.monochrome == true
    val genericIcon = if (mono) null else when (app.packageName) {
        "com.android.camera", "com.android.camera2", "com.sec.android.app.camera" -> Icons.Outlined.CameraAlt
        "com.android.documentsui", "com.google.android.documentsui" -> Icons.Outlined.Folder
        "com.android.settings" -> Icons.Outlined.Settings
        else -> null
    }
    val bitmap = remember(prepared, genericIcon) { if (genericIcon == null) prepared?.bitmap?.asImageBitmap() else null }
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .combinedClickable(interactionSource = interaction, indication = LocalIndication.current,
            onClick = launch, onLongClick = edit, onLongClickLabel = "App options")
        .padding(horizontal = 4.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (bitmap != null) Image(bitmap, null, Modifier.size(23.dp), contentScale = ContentScale.Fit,
            colorFilter = if (mono) ColorFilter.tint(p.ink) else null)
        else Icon(genericIcon ?: Icons.Outlined.Apps, null, Modifier.size(23.dp), tint = p.ink)
        Text(app.label, Modifier.weight(1f), color = p.ink, fontSize = 12.sp, lineHeight = 18.sp,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
