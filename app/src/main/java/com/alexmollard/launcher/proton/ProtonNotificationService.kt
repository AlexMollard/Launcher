package com.alexmollard.launcher.proton

import android.app.Notification
import android.app.PendingIntent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MailAlert(val key: String, val title: String, val preview: String, val time: Long, val open: PendingIntent?)
object ProtonAlerts {
    private val mutableAlerts = MutableStateFlow<List<MailAlert>>(emptyList())
    val alerts = mutableAlerts.asStateFlow()
    val connected = MutableStateFlow(false)
    internal fun replace(alerts: List<MailAlert>) { mutableAlerts.value = alerts.sortedByDescending { it.time }.take(20) }
    internal fun clear() { replace(emptyList()); connected.value = false }
}

class ProtonNotificationService : NotificationListenerService() {
    override fun onListenerConnected() { ProtonAlerts.connected.value = true; refresh() }
    override fun onListenerDisconnected() { ProtonAlerts.clear() }
    override fun onDestroy() { ProtonAlerts.clear(); super.onDestroy() }
    override fun onNotificationPosted(sbn: StatusBarNotification) { if (sbn.packageName == "ch.protonmail.android") refresh() }
    override fun onNotificationRemoved(sbn: StatusBarNotification) { if (sbn.packageName == "ch.protonmail.android") refresh() }
    private fun refresh() {
        val notifications = try { activeNotifications.orEmpty() } catch (_: SecurityException) { ProtonAlerts.clear(); return }
        ProtonAlerts.replace(notifications.filter {
            acceptsProtonAlert(it.packageName, it.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0)
        }.map {
            val extras = it.notification.extras
            MailAlert(it.key, extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.take(200).orEmpty().ifBlank { "Proton Mail" },
                extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.take(400).orEmpty(), it.postTime, it.notification.contentIntent)
        })
    }
}
internal fun acceptsProtonAlert(packageName: String, summary: Boolean) = packageName == "ch.protonmail.android" && !summary
