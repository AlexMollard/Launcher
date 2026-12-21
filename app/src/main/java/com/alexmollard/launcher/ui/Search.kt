package com.alexmollard.launcher.ui

import android.app.SearchManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexmollard.launcher.MainActivity
import com.alexmollard.launcher.content.Story
import com.alexmollard.launcher.core.AppEntry
import com.alexmollard.launcher.core.Calc
import com.alexmollard.launcher.platform.Contact
import com.alexmollard.launcher.platform.Contacts

/** Searchable Launcher settings: title, extra words people type, and the Settings section that holds it. */
internal data class SettingHit(val title: String, val words: String, val section: String)
internal val settingsIndex = listOf(
    SettingHit("Hidden apps", "hide unhide drawer", "apps"),
    SettingHit("Keyboard when Apps opens", "search keyboard focus typing", "apps"),
    SettingHit("Back up & restore", "backup export import restore phone move transfer", "data"),
    SettingHit("Wallpaper & colours", "theme accent colour color background scene", "appearance"),
    SettingHit("12 or 24-hour time", "clock time format am pm 12 24 hour", "appearance"),
    SettingHit("Weather city", "location place temperature uv", "weather"),
    SettingHit("Your space", "calendar widgets sections tasks tram", "space"),
    SettingHit("Reading sources", "news feeds worth a look articles", "reading"),
    SettingHit("Saved stories", "bookmarks articles", "saved"),
    SettingHit("Gestures", "swipe up down left right", "apps"),
    SettingHit("Double tap to lock", "lock screen sleep accessibility", "apps"),
    SettingHit("Usage access", "history screen time recents", "apps"),
    SettingHit("Hidden from Recents", "hide recents", "apps"),
    SettingHit("Default home app", "home launcher default", "apps"),
)

class SearchExtras(val shortcuts: List<ShortcutInfo>, val contacts: List<Contact>, val stories: List<Story>)

/** Loads shortcuts once per search session and contacts per query; both stay empty when Android withholds them. */
@Composable fun rememberSearchExtras(activity: MainActivity, query: String): SearchExtras {
    val searching = query.isNotBlank()
    var shortcuts by remember { mutableStateOf<List<ShortcutInfo>>(emptyList()) }
    LaunchedEffect(searching) { if (searching && shortcuts.isEmpty()) shortcuts = activity.apps.allShortcuts() }
    var contacts by remember { mutableStateOf<List<Contact>>(emptyList()) }
    LaunchedEffect(query, activity.refreshTick.intValue) {
        kotlinx.coroutines.delay(150)
        contacts = Contacts.search(activity, query)
    }
    val revision by activity.store.revision.collectAsState()
    val stories = remember(revision, query) {
        if (!searching) emptyList() else activity.content.savedStories(activity.store.bookmarks).filter { it.title.contains(query.trim(), true) }.take(3)
    }
    val matchingShortcuts = remember(shortcuts, query) {
        if (!searching) emptyList() else shortcuts.filter { (it.shortLabel?.toString().orEmpty() + " " + it.longLabel?.toString().orEmpty()).contains(query.trim(), true) }.take(4)
    }
    return SearchExtras(matchingShortcuts, contacts, stories)
}

fun copyResult(activity: MainActivity, value: String) {
    activity.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Result", value))
}

/** Everything search finds beyond app tiles, in the order people usually want it. */
fun LazyListScope.searchResults(activity: MainActivity, query: String, extras: SearchExtras, apps: List<AppEntry>, p: Palette,
    openSettings: (String) -> Unit, message: (String) -> Unit) {
    val q = query.trim()
    Calc.evaluate(q)?.let { value ->
        val text = Calc.format(value)
        item(key = "calc") {
            ResultRow(Icons.Outlined.Calculate, "= $text", "Return or tap to copy", p) { copyResult(activity, text); message("Copied $text") }
        }
    }
    if (extras.shortcuts.isNotEmpty()) {
        item(key = "shortcuts-label") { ResultLabel("Shortcuts", p) }
        extras.shortcuts.forEach { shortcut ->
            item(key = "shortcut:${shortcut.`package`}/${shortcut.id}") {
                val owner = apps.firstOrNull { it.packageName == shortcut.`package` }
                ResultRow(Icons.Outlined.Bolt, shortcut.shortLabel?.toString().orEmpty(), owner?.label, p, app = owner, activity = activity) {
                    if (!activity.apps.startShortcut(shortcut)) message("That shortcut isn't available right now.")
                }
            }
        }
    }
    val settings = settingsIndex.filter { it.title.contains(q, true) || it.words.contains(q, true) }.take(3)
    if (settings.isNotEmpty()) {
        item(key = "settings-label") { ResultLabel("Launcher settings", p) }
        settings.forEach { hit -> item(key = "setting:${hit.title}") { ResultRow(Icons.Outlined.Settings, hit.title, null, p) { openSettings(hit.section) } } }
    }
    if (extras.stories.isNotEmpty()) {
        item(key = "stories-label") { ResultLabel("Saved stories", p) }
        extras.stories.forEach { story ->
            item(key = "story:${story.id}") {
                ResultRow(Icons.Outlined.Bookmark, story.title, story.source, p) {
                    if (!activity.open(Intent(Intent.ACTION_VIEW, Uri.parse(story.url)))) message("No browser is available to open this story.")
                }
            }
        }
    }
    if (extras.contacts.isNotEmpty()) {
        item(key = "contacts-label") { ResultLabel("Contacts", p) }
        extras.contacts.forEach { contact ->
            item(key = "contact:${contact.name}") {
                ResultRow(Icons.Outlined.Person, contact.name, contact.number, p, trailing = {
                    IconButton(onClick = { activity.open(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(contact.number)))) }) { Icon(Icons.Outlined.Call, "Call ${contact.name}", tint = p.accent) }
                    IconButton(onClick = { activity.open(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(contact.number)))) }) { Icon(Icons.Outlined.Sms, "Message ${contact.name}", tint = p.accent) }
                }) { activity.open(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(contact.number)))) }
            }
        }
    }
    item(key = "elsewhere-label") { ResultLabel("Search elsewhere", p) }
    item(key = "web") {
        ResultRow(Icons.Outlined.Public, "Search the web for “$q”", null, p) {
            if (!activity.open(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q)) &&
                !activity.open(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q))))) message("No browser is available.")
        }
    }
    item(key = "play") {
        ResultRow(Icons.Outlined.Storefront, "Search Play Store for “$q”", null, p) {
            if (!activity.open(Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=" + Uri.encode(q)))) &&
                !activity.open(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=" + Uri.encode(q) + "&c=apps")))) message("No app store is available.")
        }
    }
    if (!Contacts.granted(activity)) item(key = "contacts-optin") {
        ResultRow(Icons.Outlined.PersonSearch, "Search contacts too", "Asks for read-only contacts access", p, quiet = true) { activity.requestContacts() }
    }
}

@Composable private fun ResultLabel(text: String, p: Palette) {
    Text(text.uppercase(), Modifier.padding(top = 18.dp, bottom = 4.dp, start = 4.dp), color = p.muted, fontSize = 10.sp, letterSpacing = 1.4.sp)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable private fun ResultRow(icon: ImageVector, title: String, subtitle: String?, p: Palette, app: AppEntry? = null, activity: MainActivity? = null,
    quiet: Boolean = false, trailing: @Composable RowScope.() -> Unit = {}, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(Sharp).clickable(onClick = click).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (app != null && activity != null) AppIcon(activity, app, p, 22.dp) else Icon(icon, null, Modifier.size(22.dp), tint = if (quiet) p.muted else p.accent)
        Column(Modifier.weight(1f)) {
            Text(title, color = if (quiet) p.muted else p.ink, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                fontFamily = if (title.startsWith("= ")) FontFamily.Serif else null)
            if (subtitle != null) Text(subtitle, color = p.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}
