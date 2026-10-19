package com.alexmollard.launcher.ui

import android.app.WallpaperManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

data class Palette(val ink: Color, val muted: Color, val accent: Color, val surface: Color, val light: Boolean)

@Composable fun launcherPalette(theme: String): Palette {
    val context = LocalContext.current
    return remember(theme) {
        when (theme) {
            "light" -> Palette(Color(0xFF20303B), Color(0xFF647078), Color(0xFF9B5736), Color(0xFFFFF5E5), true)
            "cool" -> Palette(Color(0xFFEEF6F5), Color(0xFFA8BCBE), Color(0xFF8BD8CB), Color(0xFF101D25), false)
            "wallpaper" -> {
                val colour = runCatching { WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)?.primaryColor?.toArgb() }.getOrNull()
                Palette(Color(0xFFF7F0E5), Color(0xFFBEB9B2), colour?.let { Color(it) } ?: Color(0xFFF4C16E), Color(0xFF16191C), false)
            }
            else -> Palette(Color(0xFFF4ECDF), Color(0xFFBDB5A9), Color(0xFFF6BE68), Color(0xFF181A19), false)
        }
    }
}

@Composable fun LauncherTheme(p: Palette, content: @Composable () -> Unit) {
    val base = if (p.light) lightColorScheme(primary = p.accent, onPrimary = Color.White, background = p.surface, onBackground = p.ink, surface = p.surface, onSurface = p.ink, onSurfaceVariant = p.muted)
    else darkColorScheme(primary = p.accent, onPrimary = Color(0xFF17191B), background = p.surface, onBackground = p.ink, surface = p.surface, onSurface = p.ink, onSurfaceVariant = p.muted)
    val colors = base.copy(primaryContainer = lerp(p.surface, p.accent, .16f), onPrimaryContainer = p.ink,
        secondary = p.accent, secondaryContainer = lerp(p.surface, p.accent, .16f), onSecondaryContainer = p.ink,
        tertiary = p.accent, tertiaryContainer = lerp(p.surface, p.accent, .12f), onTertiaryContainer = p.ink,
        surfaceVariant = lerp(p.surface, p.ink, .06f), outline = lerp(p.surface, p.muted, .6f), outlineVariant = lerp(p.surface, p.muted, .3f))
    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalContentColor provides p.ink, content = content)
    }
}
