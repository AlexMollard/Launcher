package com.alexmollard.launcher.widgets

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
            TextButton(onClick = controller::discardPending) { Text("Discard unfinished setup") }
        }
        widgets.forEachIndexed { index, widget ->
            key(widget.id) {
                val info = controller.info(widget.id)
                if (info == null) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Widget app unavailable", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { controller.remove(widget.id) }) { Text("Remove") }
                    }
                } else {
                    if (editing) {
                        Text(controller.label(info), style = MaterialTheme.typography.labelLarge)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                            TextButton(onClick = { controller.move(widget.id, -1) }, enabled = index > 0) { Text("Move up") }
                            TextButton(onClick = { controller.move(widget.id, 1) }, enabled = index < widgets.lastIndex) { Text("Move down") }
                            TextButton(onClick = { controller.remove(widget.id) }) { Text("Remove") }
                        }
                        if (info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0) {
                            Row {
                                TextButton(onClick = { controller.resize(widget.id, widget.heightDp - 48) }) { Text("Shorter") }
                                TextButton(onClick = { controller.resize(widget.id, widget.heightDp + 48) }) { Text("Taller") }
                            }
                        }
                    }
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
    providers?.let { available ->
        AlertDialog(
            onDismissRequest = controller::dismissPicker,
            title = { Text("Add an app widget") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (available.isEmpty()) Text("No app widgets are available on this device.")
                    available.forEach { info ->
                        TextButton(onClick = { controller.choose(info) }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(controller.label(info))
                                Text(info.provider.packageName, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = controller::dismissPicker) { Text("Cancel") } },
        )
    }
}
