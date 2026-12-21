package com.alexmollard.launcher.releases

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import com.alexmollard.launcher.content.Story
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexmollard.launcher.MainActivity
import com.alexmollard.launcher.ui.Palette
import com.alexmollard.launcher.ui.MenuAction
import com.alexmollard.launcher.ui.LauncherSheet
import androidx.compose.ui.text.PlatformTextStyle
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Stable
internal class ReleaseState(private val repository: ReleaseRepository, private val scope: kotlinx.coroutines.CoroutineScope) {
    var entries by mutableStateOf(repository.saved())
        private set
    var read by mutableStateOf(repository.readIds())
        private set
    var status by mutableStateOf(repository.status())
        private set
    var checking by mutableStateOf(false)
        private set
    var checkedAt by mutableStateOf(repository.checkedAt())
        private set
    var opened by mutableStateOf(false)
    var includeRead by mutableStateOf(false)
    var coverage by mutableStateOf(false)
    suspend fun refresh(force: Boolean) {
        checking = true
        try { entries = repository.refresh(force); status = repository.status(); checkedAt = repository.checkedAt() }
        finally { checking = false }
    }
    fun refreshNow() { scope.launch { refresh(true) } }
    fun markRead(id: String) { repository.markRead(id); read = repository.readIds() }
}

/** Hosted by SpaceScreen, so an offscreen lazy row cannot cancel or defer refresh. */
@Composable internal fun rememberReleaseState(activity: MainActivity): ReleaseState {
    val scope = rememberCoroutineScope()
    val state = remember(activity) { ReleaseState(ReleaseRepository(activity), scope) }
    LaunchedEffect(activity.refreshTick.intValue) { state.refresh(false) }
    return state
}

private fun releaseDate(entry: Story): String = if (entry.publishedAt > 0)
    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(entry.publishedAt)) else "Date unavailable"

private fun openRelease(activity: MainActivity, entry: Story, message: (String) -> Unit) {
    try { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(entry.url))) }
    catch (_: android.content.ActivityNotFoundException) { message("No browser available") }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun ReleaseSection(activity: MainActivity, p: Palette, message: (String) -> Unit, state: ReleaseState) = with(state) {
    var options by remember { mutableStateOf(false) }
    val unreadGroups = remember(entries, read) { groupReleases(entries, read, false) }
    val unread = unreadGroups.size
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().clickable { opened = true }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("AI model releases", Modifier.weight(1f), color = p.ink, fontSize = 20.sp, lineHeight = 27.sp, fontFamily = FontFamily.Serif)
            Icon(Icons.Outlined.ChevronRight, "Open AI model releases", tint = p.muted)
        }
        val latest = unreadGroups.firstOrNull()?.entries?.firstOrNull()
        if (latest != null) {
            Column(Modifier.fillMaxWidth().clickable { opened = true }.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("$unread unread · ${latest.source}", color = p.accent, fontSize = 11.sp, lineHeight = 17.sp)
                Text(latest.title, color = p.ink, fontSize = 15.sp, lineHeight = 22.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        } else Text(when {
            checking -> "Checking announcements…"
            checkedAt > 0 -> "No unread announcements · checked " + java.time.Instant.ofEpochMilli(checkedAt).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
            else -> "No unread announcements · not checked yet"
        }, color = p.muted, fontSize = 12.sp, lineHeight = 18.sp)
    }
    if (opened) ModalBottomSheet(onDismissRequest = { opened = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RectangleShape, dragHandle = null, containerColor = p.surface, tonalElevation = 0.dp) {
        val visible = remember(entries, read, includeRead) { groupReleases(entries, read, includeRead) }
        LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(.88f)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal = 24.dp),
            contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "release-header") {
                Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("AI model releases", fontSize = 25.sp, lineHeight = 32.sp, fontFamily = FontFamily.Serif, color = p.ink,
                            style = LocalTextStyle.current.copy(platformStyle = PlatformTextStyle(includeFontPadding = true)))
                        Text("$unread unread", color = p.muted, fontSize = 12.sp, lineHeight = 18.sp)
                    }
                    IconButton(shape = com.alexmollard.launcher.ui.Sharp, onClick = { opened = false }) { Icon(Icons.Outlined.Close, "Close model releases", tint = p.muted) }
                }
            }
            item(key = "release-controls") {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(shape = com.alexmollard.launcher.ui.Sharp, onClick = { includeRead = false }, colors = ButtonDefaults.textButtonColors(contentColor = if (!includeRead) p.accent else p.muted)) { Text("Unread") }
                        TextButton(shape = com.alexmollard.launcher.ui.Sharp, onClick = { includeRead = true }, colors = ButtonDefaults.textButtonColors(contentColor = if (includeRead) p.accent else p.muted)) { Text("All") }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(shape = com.alexmollard.launcher.ui.Sharp, onClick = { refreshNow() }, enabled = !checking) {
                            if (checking) CircularProgressIndicator(Modifier.size(17.dp), color = p.accent, strokeWidth = 2.dp)
                            else Icon(Icons.Outlined.Refresh, "Refresh announcements", Modifier.size(19.dp), tint = p.muted)
                        }
                        IconButton(shape = com.alexmollard.launcher.ui.Sharp, onClick = { options = true }) { Icon(Icons.Outlined.MoreHoriz, "AI release options", tint = p.muted) }
                    }
                }
            }
            if (visible.isEmpty()) item(key = "release-empty") {
                Text(if (checking) "Looking for announcements…" else if (includeRead) "No saved announcements yet." else "You’re caught up. Saved announcements are in All.",
                    color = p.muted, fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(vertical = 24.dp))
            }
            items(visible, key = { it.key }) { group ->
                ReleaseAnnouncement(group, p, Modifier.animateItem(), open = { openRelease(activity, it, message) }, markRead = { group.entries.forEach { markRead(it.id) } })
            }
            item(key = "release-footer") {
                Text(status, color = p.muted, fontSize = 11.sp, lineHeight = 17.sp, modifier = Modifier.padding(vertical = 16.dp))
            }
        }
    }
    if (options && opened) LauncherSheet(onDismissRequest = { options = false }, title = { Text("Release options") }, text = {
        MenuAction("Intelligence Index leaderboard", onClick = {
            try { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://artificialanalysis.ai/leaderboards/models"))) }
            catch (_: android.content.ActivityNotFoundException) { message("No browser available") }
        }, subtitle = "Current scores and top models · Artificial Analysis")
        MenuAction(if (coverage) "Hide sources & coverage" else "Sources & coverage", onClick = { coverage = !coverage })
        AnimatedVisibility(coverage) {
            Text("Checks ${releaseSources.joinToString { it.name }}. Hugging Face also covers other labs. Checks when Your space opens or resumes, at most hourly; Refresh checks now. No notifications. Feeds and headline filtering can miss releases; this is not exhaustive coverage of every company.",
                color = p.muted, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp))
        }
    })
}

@Composable private fun ReleaseAnnouncement(group: ReleaseGroup, p: Palette, modifier: Modifier, open: (Story) -> Unit, markRead: () -> Unit) {
    val entry = group.entries.first()
    var links by remember(group.key) { mutableStateOf(false) }
    Column(modifier.animateContentSize().fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (group.unreadCount > 0) Text("NEW", color = p.accent, fontSize = 10.sp, lineHeight = 17.sp)
            Text("${entry.source} · ${releaseDate(entry)}", color = p.muted, fontSize = 11.sp, lineHeight = 17.sp)
        }
        Text(entry.title, color = p.ink, fontSize = 18.sp, lineHeight = 26.sp,
            style = LocalTextStyle.current.copy(platformStyle = PlatformTextStyle(includeFontPadding = true)),
            modifier = Modifier.fillMaxWidth().clickable { open(entry) }.padding(vertical = 4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (group.unreadCount > 0) TextButton(shape = com.alexmollard.launcher.ui.Sharp, onClick = markRead, colors = ButtonDefaults.textButtonColors(contentColor = p.accent)) { Text("Mark read") }
            if (group.entries.size > 1) TextButton(shape = com.alexmollard.launcher.ui.Sharp, onClick = { links = !links }, colors = ButtonDefaults.textButtonColors(contentColor = p.muted)) {
                Text(if (links) "Hide related links" else "${group.entries.size} related links")
            }
        }
        AnimatedVisibility(links) {
            Column {
                group.entries.forEachIndexed { index, related ->
                    TextButton(shape = com.alexmollard.launcher.ui.Sharp, onClick = { open(related) }, colors = ButtonDefaults.textButtonColors(contentColor = p.muted)) {
                        Text("${related.source} · ${releaseDate(related)} · Link ${index + 1}", fontSize = 12.sp, lineHeight = 18.sp)
                    }
                }
            }
        }
        HorizontalDivider(color = p.muted.copy(alpha = .15f))
    }
}
