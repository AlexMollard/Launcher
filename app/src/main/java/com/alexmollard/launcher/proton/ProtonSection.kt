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
import com.alexmollard.launcher.ui.MenuAction
import com.alexmollard.launcher.ui.MenuLabel

@Composable fun ProtonSection(activity: MainActivity, p: Palette, message: (String) -> Unit) {
    val connected by ProtonAlerts.connected.collectAsState()
    val alerts by ProtonAlerts.alerts.collectAsState()
    if (connected && alerts.isNotEmpty()) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Proton Mail", color = p.ink, fontSize = 20.sp, lineHeight = 27.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Serif)
                Text(when {
                    !connected -> "Connect your mail alerts"
                    alerts.isEmpty() -> "No new mail alerts"
                    else -> "${alerts.size} active ${if (alerts.size == 1) "alert" else "alerts"}"
                }, color = p.muted, fontSize = 12.sp)
            }
        }
        if (connected) {
            alerts.take(3).forEach { alert ->
                Column(Modifier.fillMaxWidth().clickable {
                    try {
                        if (alert.open != null) alert.open.send()
                        else activity.packageManager.getLaunchIntentForPackage("ch.protonmail.android")?.let { activity.open(it) }
                    } catch (_: android.app.PendingIntent.CanceledException) { message("This notification is no longer available.") }
                }.padding(vertical = 6.dp)) {
                    Text(alert.title, color = p.ink, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (alert.preview.isNotBlank()) Text(alert.preview, color = p.muted, fontSize = 12.sp, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable fun ProtonOptions(activity: MainActivity, p: Palette, dismissOptions: () -> Unit) {
    val connected by ProtonAlerts.connected.collectAsState()
    val alerts by ProtonAlerts.alerts.collectAsState()
    LauncherSheet(onDismissRequest = dismissOptions, title = { Text("Proton") }, text = {
        MenuLabel("Mail alerts")
        Text(if (connected) "Connected · ${alerts.size} active alerts" else "Notification access is not connected", color = p.ink, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        MenuAction(if (connected) "Manage notification access" else "Connect mail alerts", onClick = {
            dismissOptions(); activity.open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }, subtitle = "Mail previews stay on this phone and disappear when the notification is removed.")
        MenuLabel("Widgets for Your space")
        MenuAction("Proton Calendar", onClick = { dismissOptions(); activity.widgets.addFor("me.proton.android.calendar") }, subtitle = "Choose a calendar widget")
        MenuAction("Proton VPN", onClick = { dismissOptions(); activity.widgets.addFor("ch.protonvpn.android") }, subtitle = "Choose a VPN widget")
    })
}
