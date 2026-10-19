package com.alexmollard.launcher.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import com.alexmollard.launcher.ui.LauncherSheet
import com.alexmollard.launcher.ui.MenuAction
import com.alexmollard.launcher.ui.MenuLabel
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.runtime.remember
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Check
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/** Place in the dashboard's vertical scroll. Provider content and click handling remain native. */
@Composable
fun WidgetSection(controller: WidgetController, modifier: Modifier = Modifier) {
    val widgets by controller.widgets.collectAsState()
    val message by controller.message.collectAsState()
    val providers by controller.picker.collectAsState()
    val pending by controller.pending.collectAsState()
    var editing by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<Int?>(null) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text("FROM YOUR APPS", fontSize = 10.sp, letterSpacing = 1.4.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row {
                if (widgets.isNotEmpty()) IconButton(onClick = { editing = !editing }) {
                    Icon(if (editing) Icons.Outlined.Check else Icons.Outlined.MoreHoriz, if (editing) "Done" else "Edit widgets", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = controller::add) { Icon(Icons.Outlined.Add, "Add widget", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        if (widgets.isEmpty()) Text("Add your workout widget or another app widget here.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (pending != android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID) {
            MenuAction("Discard unfinished setup", onClick = controller::discardPending, destructive = true, showChevron = false)
        }
        widgets.forEach { widget ->
            key(widget.id) {
                val info = controller.info(widget.id)
                if (info == null) {
                    MenuAction("Remove unavailable widget", onClick = { controller.remove(widget.id) },
                        subtitle = "The widget app is no longer available", destructive = true, showChevron = false)
                } else {
                    if (editing) MenuAction(controller.label(info),
                        onClick = { selectedId = widget.id },
                        subtitle = "Height, position & removal")
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val width = controller.widthFor(info, maxWidth.value.toInt())
                        val height = controller.heightFor(info, widget.heightDp)
                        // Oversized fixed-width providers remain usable via horizontal scrolling.
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                            AndroidView(
                                factory = { controller.createView(widget, info) },
                                modifier = Modifier.width(width.dp).height(height.dp),
                                update = { controller.updateSize(it, width, height) },
                            )
                        }
                    }
                }
            }
        }
    }
    widgets.firstOrNull { it.id == selectedId }?.let { selected ->
        val info = controller.info(selected.id)
        val index = widgets.indexOf(selected)
        LauncherSheet(onDismissRequest = { selectedId = null }, title = { Text(info?.let(controller::label) ?: "Widget") }, text = {
            if (info != null && info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0) {
                val height = controller.heightFor(info, selected.heightDp)
                MenuLabel("Height")
                MenuAction("Make shorter", onClick = { controller.resize(selected.id, height - 48) },
                    subtitle = "Give the widget less room", icon = Icons.Outlined.Remove,
                    enabled = controller.heightFor(info, height - 48) < height, showChevron = false)
                MenuAction("Make taller", onClick = { controller.resize(selected.id, height + 48) },
                    subtitle = "Give the widget more room", icon = Icons.Outlined.Add,
                    enabled = controller.heightFor(info, height + 48) > height, showChevron = false)
            } else MenuLabel("This widget has a fixed height")
            MenuLabel("Position · ${index + 1} of ${widgets.size}")
            MenuAction("Move up", onClick = { controller.move(selected.id, -1) }, icon = Icons.Outlined.ArrowUpward,
                enabled = index > 0, showChevron = false)
            MenuAction("Move down", onClick = { controller.move(selected.id, 1) }, icon = Icons.Outlined.ArrowDownward,
                enabled = index < widgets.lastIndex, showChevron = false)
            MenuLabel("Remove from Your space")
            MenuAction("Remove widget", onClick = { controller.remove(selected.id); selectedId = null },
                subtitle = "The app and its data stay on your phone", icon = Icons.Outlined.DeleteOutline,
                destructive = true, showChevron = false)
        })
    }
    providers?.let { available ->
        var query by rememberSaveable { mutableStateOf("") }
        var expanded by rememberSaveable { mutableStateOf<String?>(null) }
        val groups = remember(available) {
            available.groupBy { it.provider.packageName }.entries.sortedBy { controller.appLabel(it.value.first()).lowercase() }
        }
        LauncherSheet(
            onDismissRequest = controller::dismissPicker,
            title = { Text("App widgets") },
            text = {
                OutlinedTextField(query, { query = it }, label = { Text("Search apps or widgets") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp))
                val matching = groups.filter { (_, entries) -> controller.appLabel(entries.first()).contains(query, true) || entries.any { controller.label(it).contains(query, true) } }
                if (matching.isEmpty()) Text(if (available.isEmpty()) "No app widgets are available." else "No matching widgets.")
                matching.forEach { (app, entries) ->
                    val open = expanded == app || query.isNotBlank()
                    Row(Modifier.fillMaxWidth().clickable { expanded = if (expanded == app) null else app }.padding(horizontal = 12.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        val context = LocalContext.current
                        val appIcon = remember(app) { runCatching { context.packageManager.getApplicationIcon(app).toBitmap(64, 64).asImageBitmap() }.getOrNull() }
                        appIcon?.let { Image(it, null, Modifier.size(32.dp)); Spacer(Modifier.width(14.dp)) }
                        Column(Modifier.weight(1f)) {
                            Text(controller.appLabel(entries.first()), style = MaterialTheme.typography.titleMedium)
                            Text("${entries.size} ${if (entries.size == 1) "widget" else "widgets"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, if (open) "Collapse" else "Expand")
                    }
                    AnimatedVisibility(open, enter = expandVertically(tween(160)) + fadeIn(tween(120)), exit = shrinkVertically(tween(160)) + fadeOut(tween(100))) {
                    Column { entries.filter { query.isBlank() || controller.appLabel(it).contains(query, true) || controller.label(it).contains(query, true) }.forEach { info ->
                        MenuAction(controller.label(info), onClick = { controller.choose(info) },
                            subtitle = if (info.targetCellWidth > 0 && info.targetCellHeight > 0) "${info.targetCellWidth} × ${info.targetCellHeight} cells" else "App widget",
                            icon = Icons.Outlined.Add)

                    }
                    }
                    }
                }
            },
        )
    }
}
