package com.alexmollard.launcher.releases

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexmollard.launcher.MainActivity
import com.alexmollard.launcher.ui.Palette
import com.alexmollard.launcher.ui.MenuAction
import com.alexmollard.launcher.ui.MenuLabel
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
    var opened by mutableStateOf(false)
    var includeRead by mutableStateOf(false)
    var coverage by mutableStateOf(false)
    suspend fun refresh(force: Boolean) {
        checking = true
        try { entries = repository.refresh(force); status = repository.status() }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun ReleaseSection(activity: MainActivity, p: Palette, message: (String) -> Unit, state: ReleaseState) = with(state) {
    val unread = entries.count { it.id !in read }
    Row(Modifier.fillMaxWidth().clickable { opened = true }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("AI model releases", color = p.ink, fontSize = 20.sp, fontFamily = FontFamily.Serif)
            Text(if (checking) "Checking announcements…" else if (unread > 0) "$unread unread · kept until you read them" else "Your model announcement inbox", color = p.muted, fontSize = 12.sp)
        }
        Icon(Icons.Outlined.ChevronRight, "Open AI model releases", tint = p.accent)
    }
    if (opened) ModalBottomSheet(onDismissRequest = { opened = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RectangleShape, dragHandle = null, containerColor = p.surface, tonalElevation = 0.dp) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.88f).padding(horizontal = 24.dp)) {
            Row(Modifier.padding(top = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("AI model releases", Modifier.weight(1f), fontSize = 25.sp, lineHeight = 32.sp, fontFamily = FontFamily.Serif, color = p.ink, style = LocalTextStyle.current.copy(platformStyle = PlatformTextStyle(includeFontPadding = true)))
                IconButton(onClick = { opened = false }) { Icon(Icons.Outlined.Close, "Close model releases") }
            }
            val visible = entries.filter { includeRead || it.id !in read }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 12.dp)) {
                item(key = "release-controls") {
                    Column(Modifier.fillMaxWidth()) {
                        MenuLabel("$unread unread")
                        MenuAction(if (includeRead) "Showing all releases" else "Showing unread releases",
                            onClick = { includeRead = !includeRead },
                            subtitle = if (includeRead) "Tap to show unread only" else "Tap to include releases you have read",
                            showChevron = false,
                            trailing = { Switch(checked = includeRead, onCheckedChange = { includeRead = it }) })
                        MenuAction(if (checking) "Checking announcements…" else "Refresh announcements",
                            onClick = { refreshNow() }, subtitle = status, enabled = !checking)
                        MenuAction("Intelligence Index leaderboard", onClick = {
                            try { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://artificialanalysis.ai/leaderboards/models"))) }
                            catch (_: android.content.ActivityNotFoundException) { message("No browser available") }
                        }, subtitle = "Current scores and top models · Artificial Analysis")
                        MenuAction(if (coverage) "Hide sources & coverage" else "Sources & coverage", onClick = { coverage = !coverage })
                        if (coverage) Text("Checks ${releaseSources.joinToString { it.name }}. Hugging Face also covers other labs. Checks when Your space opens or resumes, at most hourly; Refresh checks now. No notifications. Feeds and headline filtering can miss releases; this is not exhaustive coverage of every company.", color = p.muted, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        MenuLabel(if (includeRead) "All announcements" else "Unread announcements")
                    }
                }
                if (visible.isEmpty()) item { Text(if (checking) "Looking for announcements…" else "No unread announcements. Saved releases remain available under Include read.", color = p.muted, modifier = Modifier.padding(vertical = 20.dp)) }
                items(visible, key = { it.id }) { entry ->
                    Column(Modifier.animateItem().fillMaxWidth().padding(vertical = 12.dp)) {
                        Text(entry.source + if (entry.publishedAt > 0) " · " + DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(entry.publishedAt)) else " · Date unavailable", fontSize = 11.sp, color = p.muted)
                        Text(entry.title, color = p.ink, fontSize = 17.sp, lineHeight = 24.sp, style = LocalTextStyle.current.copy(platformStyle = PlatformTextStyle(includeFontPadding = true)), modifier = Modifier.fillMaxWidth().clickable {
                            try {
                                activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(entry.url)))
                                markRead(entry.id)
                            } catch (_: android.content.ActivityNotFoundException) { message("No browser available") }
                        }.padding(horizontal = 4.dp, vertical = 10.dp))
                        if (entry.id !in read) MenuAction("Mark read", onClick = { markRead(entry.id) }, showChevron = false)
                        HorizontalDivider(color = p.muted.copy(alpha = .15f))
                    }
                }
            }
        }
    }
}
