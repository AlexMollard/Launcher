package com.alexmollard.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexmollard.launcher.MainActivity
import com.alexmollard.launcher.core.AppEntry

/**
 * Pick one app (tap) or several (checkboxes, up to [limit]). Search matches the shown and original name.
 * shortcut: loads every app into one LazyColumn; fine for a few hundred apps, page it if that ever grows.
 */
@Composable fun AppPicker(activity: MainActivity, apps: List<AppEntry>, p: Palette, title: String,
    initial: Set<String> = emptySet(), multi: Boolean = false, limit: Int = Int.MAX_VALUE,
    done: (List<String>) -> Unit, dismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var chosen by remember { mutableStateOf(initial.toList()) }
    val matching = remember(apps, query) {
        apps.filter { it.label.contains(query, true) || it.originalLabel.contains(query, true) }.sortedBy { it.label.lowercase() }
    }
    LauncherSheet(onDismissRequest = dismiss, title = { Text(title) }, text = {
        OutlinedTextField(query, { query = it.take(60) }, label = { Text("Find an app") }, singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Search, null) }, modifier = Modifier.fillMaxWidth())
        if (multi) Text("${chosen.size} of $limit chosen", Modifier.padding(top = 10.dp, start = 4.dp), color = p.accent, fontSize = 12.sp)
        if (matching.isEmpty()) QuietMessage("No apps match “$query”.", p)
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp).padding(top = 6.dp)) {
            items(matching, key = { it.id }) { app ->
                val on = app.id in chosen
                val enabled = !multi || on || chosen.size < limit
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(enabled = enabled, role = if (multi) Role.Checkbox else Role.Button) {
                    if (!multi) done(listOf(app.id)) else chosen = if (on) chosen - app.id else chosen + app.id
                }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    AppIcon(activity, app, p, 24.dp)
                    Text(app.label, Modifier.weight(1f), color = p.ink.copy(alpha = if (enabled) 1f else .4f), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (multi) Icon(if (on) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank, null, tint = if (on) p.accent else p.muted)
                }
            }
        }
    }, confirmButton = if (multi) ({ Button(onClick = { done(chosen) }) { Text("Done") } }) else null,
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } })
}

/** A square shortcut in option sheets, with an optional one-line current value. */
@Composable fun OptionTile(title: String, icon: ImageVector, p: Palette, modifier: Modifier = Modifier, subtitle: String? = null, click: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(p.ink.copy(alpha = .05f)).clickable(role = Role.Button, onClick = click)
        .heightIn(min = 84.dp).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
        Icon(icon, null, Modifier.size(22.dp), tint = p.accent)
        Text(title, color = p.ink, fontSize = 12.sp, lineHeight = 15.sp, textAlign = TextAlign.Center, maxLines = 2)
        if (subtitle != null) Text(subtitle, color = p.muted, fontSize = 10.sp, lineHeight = 13.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}
