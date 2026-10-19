package com.alexmollard.launcher.proton

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexmollard.launcher.MainActivity
import com.alexmollard.launcher.ui.Palette
import com.alexmollard.launcher.ui.LauncherSheet

@Composable fun ProtonSection(activity: MainActivity, p: Palette, message: (String) -> Unit) {
    val connected by ProtonAlerts.connected.collectAsState()
    val alerts by ProtonAlerts.alerts.collectAsState()
    var options by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("PROTON MAIL", color = p.accent, fontSize = 10.sp, letterSpacing = 1.4.sp)
                Text(when {
                    !connected -> "Connect your mail alerts"
                    alerts.isEmpty() -> "No new mail alerts"
                    else -> "${alerts.size} active ${if (alerts.size == 1) "alert" else "alerts"}"
                }, color = p.muted, fontSize = 12.sp)
            }
            IconButton(onClick = { options = true }) { Icon(Icons.Outlined.MoreHoriz, "Proton options", tint = p.muted) }
        }
        if (connected) {
            alerts.take(3).forEach { alert ->
                Column(Modifier.fillMaxWidth().clickable {
                    try {
                        if (alert.open != null) alert.open.send()
                        else activity.packageManager.getLaunchIntentForPackage("ch.protonmail.android")?.let { activity.open(it) }
                    } catch (_: android.app.PendingIntent.CanceledException) { message("This notification is no longer available.") }
                }.padding(vertical = 6.dp)) {
                    Text(alert.title, color = p.ink, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (alert.preview.isNotBlank()) Text(alert.preview, color = p.muted, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    if (options) LauncherSheet(onDismissRequest = { options = false }, title = { Text("Proton") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Add Proton widgets to Your space", color = p.muted, fontSize = 13.sp)
            TextButton(modifier = Modifier.fillMaxWidth(), onClick = { options = false; activity.widgets.addFor("me.proton.android.calendar") }) { Text("Calendar widget") }
            TextButton(modifier = Modifier.fillMaxWidth(), onClick = { options = false; activity.widgets.addFor("ch.protonvpn.android") }) { Text("VPN widget") }
            Text("Mail previews stay on this phone and disappear when the notification is removed.", color = p.muted, fontSize = 13.sp)
            TextButton(modifier = Modifier.fillMaxWidth(), onClick = { options = false; activity.open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) {
                Text(if (connected) "Manage notification access" else "Enable notification access")
            }
        }
    }, confirmButton = { TextButton(onClick = { options = false }) { Text("Done") } })

}
