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

/** Unread counts per package for notification dots; counts only, nothing about the content is kept. */
object NotificationDots {
    private val mutableCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts = mutableCounts.asStateFlow()
    internal fun replace(counts: Map<String, Int>) { mutableCounts.value = counts }
}

class ProtonNotificationService : NotificationListenerService() {
    override fun onListenerConnected() { ProtonAlerts.connected.value = true; refresh(); refreshDots() }
    override fun onListenerDisconnected() { ProtonAlerts.clear(); NotificationDots.replace(emptyMap()) }
    override fun onDestroy() { ProtonAlerts.clear(); NotificationDots.replace(emptyMap()); super.onDestroy() }
    override fun onNotificationPosted(sbn: StatusBarNotification) { if (sbn.packageName == "ch.protonmail.android") refresh(); refreshDots() }
    override fun onNotificationRemoved(sbn: StatusBarNotification) { if (sbn.packageName == "ch.protonmail.android") refresh(); refreshDots() }
    private fun active(): List<StatusBarNotification>? = try { activeNotifications.orEmpty().toList() } catch (_: SecurityException) { null }
    private fun refresh() {
        val notifications = active() ?: run { ProtonAlerts.clear(); return }
        ProtonAlerts.replace(notifications.filter {
            acceptsProtonAlert(it.packageName, it.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0)
        }.map {
            val extras = it.notification.extras
            MailAlert(it.key, extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.take(200).orEmpty().ifBlank { "Proton Mail" },
                extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.take(400).orEmpty(), it.postTime, it.notification.contentIntent)
        })
    }
    private fun refreshDots() {
        val notifications = active() ?: run { NotificationDots.replace(emptyMap()); return }
        NotificationDots.replace(notifications.filter {
            countsAsUnread(it.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0, it.isOngoing, it.isClearable)
        }.groupingBy { it.packageName }.eachCount())
    }
}
internal fun acceptsProtonAlert(packageName: String, summary: Boolean) = packageName == "ch.protonmail.android" && !summary
/** Media players, downloads and other ongoing notices are not something to catch up on. */
internal fun countsAsUnread(summary: Boolean, ongoing: Boolean, clearable: Boolean) = !summary && !ongoing && clearable
