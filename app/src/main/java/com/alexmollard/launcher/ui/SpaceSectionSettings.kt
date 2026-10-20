package com.alexmollard.launcher.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexmollard.launcher.core.*

@Composable fun SpaceSectionSettings(store: LocalStore, dismiss: () -> Unit) {
    val revision by store.revision.collectAsState()
    val order = remember(revision) { store.spaceOrder }
    val hidden = remember(revision) { store.hiddenSpaceSections }
    LauncherSheet(onDismissRequest = dismiss, title = { Text("Your space layout") }, text = {
        order.forEachIndexed { index, id ->
            val section = SpaceSection.entries.first { it.id == id }
            key(id) {
                BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    val compact = maxWidth < 320.dp || LocalDensity.current.fontScale > 1.3f
                    val label: @Composable () -> Unit = {
                        Column(Modifier.padding(top = 8.dp, end = 4.dp)) {
                            Text(section.label, fontSize = 15.sp, lineHeight = 21.sp)
                            Text(if (id in hidden) "Hidden" else "Shown when there’s content", fontSize = 11.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    val controls: @Composable () -> Unit = {
                        Row {
                            IconButton(onClick = { store.spaceOrder = SpaceSections.move(order, id, -1) }, enabled = index > 0) {
                                Icon(Icons.Outlined.ArrowUpward, "Move ${section.label} up")
                            }
                            IconButton(onClick = { store.spaceOrder = SpaceSections.move(order, id, 1) }, enabled = index < order.lastIndex) {
                                Icon(Icons.Outlined.ArrowDownward, "Move ${section.label} down")
                            }
                            Switch(checked = id !in hidden, onCheckedChange = { visible ->
                                store.hiddenSpaceSections = if (visible) hidden - id else hidden + id
                            }, modifier = Modifier.padding(start = 2.dp).semantics { contentDescription = "Show ${section.label}" })
                        }
                    }
                    if (compact) Column {
                        label()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { controls() }
                    } else Row(Modifier.fillMaxWidth()) {
                        Box(Modifier.weight(1f)) { label() }
                        controls()
                    }
                }
            }
        }
        MenuAction("Restore default layout", onClick = { store.spaceOrder = emptyList(); store.hiddenSpaceSections = emptySet() }, icon = Icons.Outlined.RestartAlt, showChevron = false)
    })
}
