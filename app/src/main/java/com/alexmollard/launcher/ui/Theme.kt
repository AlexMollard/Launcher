package com.alexmollard.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import android.app.WallpaperManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext

data class Palette(val ink: Color, val muted: Color, val accent: Color, val surface: Color, val light: Boolean)

/** Keep extracted colours readable on the dark launcher surfaces and on filled buttons. */
fun wallpaperAccent(argb: Int): Color {
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(argb, hsl)
    hsl[1] = hsl[1].coerceIn(.18f, .65f)
    hsl[2] = hsl[2].coerceIn(.68f, .79f)
    return Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
}

@Composable fun launcherPalette(theme: String, wallpaper: android.graphics.Bitmap?, wallpaperUri: String, refresh: Int): Palette {
    val context = LocalContext.current
    val manager = remember(context) { WallpaperManager.getInstance(context) }
    var systemRevision by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.DisposableEffect(manager) {
        val listener = WallpaperManager.OnColorsChangedListener { _, which ->
            if (which and WallpaperManager.FLAG_SYSTEM != 0) systemRevision++
        }
        manager.addOnColorsChangedListener(listener, android.os.Handler(android.os.Looper.getMainLooper()))
        onDispose { manager.removeOnColorsChangedListener(listener) }
    }
    val accent by androidx.compose.runtime.produceState(Color(0xFFF4C16E), wallpaper, wallpaperUri, refresh, systemRevision) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val colours = runCatching {
                if (wallpaper != null) android.app.WallpaperColors.fromBitmap(wallpaper)
                else if (wallpaperUri.isBlank()) manager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) else null
            }.getOrNull()
            // Secondary colours often contain the artwork's character rather than its dark backdrop.
            val candidates = listOfNotNull(colours?.primaryColor, colours?.secondaryColor, colours?.tertiaryColor)
            val colour = candidates.maxByOrNull {
                val hsl = FloatArray(3)
                androidx.core.graphics.ColorUtils.colorToHSL(it.toArgb(), hsl)
                hsl[1] * (1f - kotlin.math.abs(hsl[2] - .5f))
            }
            colour?.let { wallpaperAccent(it.toArgb()) } ?: Color(0xFFF4C16E)
        }
    }
    val target = remember(theme, accent) {
        when (theme) {
            "light" -> Palette(Color(0xFF20303B), Color(0xFF647078), Color(0xFF9B5736), Color(0xFFFFF5E5), true)
            "cool" -> Palette(Color(0xFFEEF6F5), Color(0xFFA8BCBE), Color(0xFF8BD8CB), Color(0xFF101D25), false)
            "wallpaper" -> Palette(Color(0xFFF7F0E5), Color(0xFFBEB9B2), accent, lerp(Color(0xFF141719), accent, .035f), false)
            else -> Palette(Color(0xFFF4ECDF), Color(0xFFBDB5A9), Color(0xFFF6BE68), Color(0xFF181A19), false)
        }
    }
    val ink by animateColorAsState(target.ink, tween(180), label = "Text colour")
    val muted by animateColorAsState(target.muted, tween(180), label = "Secondary colour")
    val animatedAccent by animateColorAsState(target.accent, tween(180), label = "Accent colour")
    val surface by animateColorAsState(target.surface, tween(180), label = "Surface colour")
    return Palette(ink, muted, animatedAccent, surface, target.light)
}

/** Tight corners everywhere: 2dp for small parts, 4dp for surfaces. Only true dots stay round. */
val Sharp = androidx.compose.foundation.shape.RoundedCornerShape(3.dp)
val SharpSurface = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
private val SharpShapes = androidx.compose.material3.Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(2.dp), small = Sharp, medium = SharpSurface, large = SharpSurface, extraLarge = SharpSurface)

@Composable fun LauncherTheme(p: Palette, content: @Composable () -> Unit) {
    val base = if (p.light) lightColorScheme(primary = p.accent, onPrimary = Color.White, background = p.surface, onBackground = p.ink, surface = p.surface, onSurface = p.ink, onSurfaceVariant = p.muted)
    else darkColorScheme(primary = p.accent, onPrimary = Color(0xFF17191B), background = p.surface, onBackground = p.ink, surface = p.surface, onSurface = p.ink, onSurfaceVariant = p.muted)
    val colors = base.copy(primaryContainer = lerp(p.surface, p.accent, .16f), onPrimaryContainer = p.ink,
        secondary = p.accent, secondaryContainer = lerp(p.surface, p.accent, .16f), onSecondaryContainer = p.ink,
        tertiary = p.accent, tertiaryContainer = lerp(p.surface, p.accent, .12f), onTertiaryContainer = p.ink,
        surfaceVariant = lerp(p.surface, p.ink, .06f), outline = lerp(p.surface, p.muted, .6f), outlineVariant = lerp(p.surface, p.muted, .3f))
    MaterialTheme(colorScheme = colors, shapes = SharpShapes) {
        CompositionLocalProvider(LocalContentColor provides p.ink, content = content)
    }
}
