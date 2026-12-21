package com.alexmollard.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexmollard.launcher.MainActivity

internal data class WallpaperChoice(val name: String, val uri: String, val description: String)
internal val wallpaperChoices = listOf(
    WallpaperChoice("Amber rooftops", "asset:wallpapers/amber_rooftops.png", "Warm dusk · anime city"),
    WallpaperChoice("Moonlit garden", "asset:wallpapers/moonlit_garden.png", "Cool night · quiet garden"),
    WallpaperChoice("Alpine horizon", "asset:wallpapers/alpine_horizon.png", "Mountain air · anime landscape"),
    WallpaperChoice("City afterglow", "asset:wallpapers/city_afterglow.png", "Modern skyline · neon dusk"),
)

@Composable fun AppearanceSettings(activity: MainActivity, p: Palette, currentTheme: String, wallpaperUri: String) {
    var gallery by remember { mutableStateOf(false) }
    var iconPacks by remember { mutableStateOf(false) }
    val name = wallpaperChoices.find { it.uri == wallpaperUri }?.name
        ?: if (wallpaperUri.isBlank()) "System wallpaper" else "Your photo"
    val currentBitmap = rememberWallpaper(activity, wallpaperUri, 420)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MenuLabel("WALLPAPER")
        Row(Modifier.fillMaxWidth().clickable { gallery = true }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(width = 66.dp, height = 92.dp).background(p.accent.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
                if (currentBitmap != null) Image(currentBitmap.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Icon(Icons.Outlined.PhotoLibrary, null, tint = p.accent)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(name, color = p.ink, fontSize = 17.sp)
                Text("Choose wallpaper", color = p.accent, fontSize = 13.sp)
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = p.muted)
        }
        MenuLabel("COLOURS")
        MenuAction("Match wallpaper", onClick = { activity.store.theme = "wallpaper" }, subtitle = "Accent follows your background", showChevron = false,
            trailing = { if (currentTheme == "wallpaper") Icon(Icons.Outlined.Check, "Selected", tint = p.accent) })
        listOf(Triple("warm", "Warm", Color(0xFFF6BE68)), Triple("cool", "Cool", Color(0xFF8BD8CB)), Triple("light", "Light", Color(0xFF9B5736))).forEach { (key, label, colour) ->
            MenuAction(label, onClick = { activity.store.theme = key }, showChevron = false, trailing = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(18.dp).background(colour, CircleShape))
                    if (currentTheme == key) Icon(Icons.Outlined.Check, "Selected", tint = p.accent)
                }
            })
        }
        Text("Changes apply to Launcher only. Your system and lock-screen wallpaper stay as they are.", color = p.muted, fontSize = 12.sp, lineHeight = 18.sp)
        MenuLabel("ICONS")
        val revision by activity.store.revision.collectAsState()
        val packs = remember(revision) { com.alexmollard.launcher.platform.IconPacks.installed(activity) }
        val chosen = remember(revision) { activity.store.iconPack }
        MenuAction("Icon pack", onClick = { iconPacks = true }, subtitle = packs.firstOrNull { it.packageName == chosen }?.label
            ?: if (packs.isEmpty()) "None installed" else "None")
        if (iconPacks) LauncherSheet(onDismissRequest = { iconPacks = false }, title = { Text("Icon pack") }, text = {
            MenuAction("None", onClick = { activity.store.iconPack = ""; iconPacks = false }, subtitle = "Each app's own icon", showChevron = false,
                trailing = { if (chosen.isBlank()) Icon(Icons.Outlined.Check, "Selected", tint = p.accent) })
            packs.forEach { pack ->
                MenuAction(pack.label, onClick = { activity.store.iconPack = pack.packageName; iconPacks = false }, showChevron = false,
                    trailing = { if (pack.packageName == chosen) Icon(Icons.Outlined.Check, "Selected", tint = p.accent) })
            }
            if (packs.isEmpty()) QuietMessage("Install an icon pack app that supports Nova or ADW launchers, then choose it here.", p)
            else QuietMessage("Apps the pack doesn't cover keep their own icon.", p)
        })
        MenuLabel("TIME")
        val clockFormat = remember(revision) { activity.store.clockFormat }
        val phone24 = android.text.format.DateFormat.is24HourFormat(activity)
        listOf(Triple("system", "Follow phone", if (phone24) "24-hour now" else "12-hour now"), Triple("12", "12-hour", "4:05 pm"), Triple("24", "24-hour", "16:05")).forEach { (key, label, example) ->
            MenuAction(label, onClick = { activity.store.clockFormat = key }, subtitle = example, showChevron = false,
                trailing = { if (clockFormat == key) Icon(Icons.Outlined.Check, "Selected", tint = p.accent) })
        }
    }
    if (gallery) LauncherSheet(onDismissRequest = { gallery = false }, title = { Text("Wallpapers") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Pick a scene with matching colours, or use your own photo.", color = p.muted, fontSize = 13.sp)
            wallpaperChoices.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { choice ->
                        val bitmap = rememberWallpaper(activity, choice.uri, 600)
                        val selected = choice.uri == wallpaperUri
                        Column(Modifier.weight(1f).clickable {
                            activity.store.wallpaperUri = choice.uri
                            activity.store.theme = "wallpaper"
                            gallery = false
                        }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.fillMaxWidth().height(155.dp).background(p.accent.copy(alpha = .08f))
                                .then(if (selected) Modifier.border(2.dp, p.accent) else Modifier)) {
                                bitmap?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                                if (selected) Icon(Icons.Outlined.Check, "Selected", Modifier.align(Alignment.TopEnd).padding(6.dp).background(p.surface, CircleShape).padding(4.dp), tint = p.accent)
                            }
                            Text(choice.name, color = p.ink, fontSize = 15.sp)
                            Text(choice.description, color = p.muted, fontSize = 11.sp)
                        }
                    }
                }
            }
            MenuAction("Choose your own photo", onClick = { gallery = false; activity.pickWallpaper() }, icon = Icons.Outlined.AddPhotoAlternate)
            MenuAction("Use system wallpaper", onClick = { activity.store.wallpaperUri = ""; gallery = false }, icon = Icons.Outlined.Wallpaper, showChevron = false)
            Text("Your photo keeps the selected colour mode. Choose Match wallpaper to follow it automatically.", color = p.muted, fontSize = 12.sp, lineHeight = 18.sp)
        }
    })
}
