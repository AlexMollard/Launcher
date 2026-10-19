package com.alexmollard.launcher.proton

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexmollard.launcher.MainActivity
import com.alexmollard.launcher.ui.Palette

@Composable fun ProtonSection(activity: MainActivity, p: Palette, message: (String) -> Unit) {
    val connected by ProtonAlerts.connected.collectAsState()
    val alerts by ProtonAlerts.alerts.collectAsState()
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("PROTON", color = p.accent, fontSize = 10.sp, letterSpacing = 1.4.sp)
        Row {
            TextButton(onClick = { activity.widgets.addFor("me.proton.android.calendar") }) { Text("Calendar widget") }
            TextButton(onClick = { activity.widgets.addFor("ch.protonvpn.android") }) { Text("VPN widget") }
        }
        Text("Mail notifications", color = p.ink, fontSize = 16.sp)
        if (!connected) {
            Text("Show Proton Mail alerts here. Previews stay on this phone and disappear when the notification is removed.", color = p.muted, fontSize = 12.sp)
            TextButton(onClick = { activity.open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("Enable notification access") }
        } else {
            if (alerts.isEmpty()) Text("No active Proton Mail alerts", color = p.muted, fontSize = 12.sp)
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
            TextButton(onClick = { activity.open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("Manage access") }
        }
    }
}
