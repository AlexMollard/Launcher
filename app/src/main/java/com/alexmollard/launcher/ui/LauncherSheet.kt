package com.alexmollard.launcher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shared flat sheet: generous text bounds, one close control, optional form actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun LauncherSheet(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
    back: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val heading: @Composable () -> Unit = {
        ProvideTextStyle(MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Serif,
            fontSize = 25.sp, lineHeight = 33.sp, platformStyle = PlatformTextStyle(includeFontPadding = true)), content = title)
    }
    val actions: @Composable () -> Unit = {
        if (confirmButton != null || dismissButton != null) {
            FlowRow(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                dismissButton?.invoke()
                confirmButton?.invoke()
            }
        }
    }
    ModalBottomSheet(onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RectangleShape, dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp) {
        BoxWithConstraints(Modifier.fillMaxWidth().heightIn(max = windowHeight * .9f)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .imePadding().padding(horizontal = 20.dp)) {
            // Keep navigation reachable when keyboard insets reduce the available height.
            val compact = maxHeight < 400.dp || (maxWidth < 320.dp && LocalDensity.current.fontScale > 1.3f)
            Column {
                Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (back != null) IconButton(onClick = back) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
                    Box(Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 4.dp)) {
                        if (!compact) heading()
                    }
                    IconButton(onClick = { scope.launch { sheetState.hide(); onDismissRequest() } }) { Icon(Icons.Outlined.Close, "Close menu") }
                }
                Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp).padding(bottom = 20.dp)) {
                    if (compact) Box(Modifier.padding(bottom = 16.dp)) { heading() }
                    text()
                    if (compact) actions()
                }
                if (!compact) actions()
            }
        }
    }
}

/** Large, left-aligned actions replace narrow centred text buttons throughout menus. */
@Composable fun MenuAction(
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
    showChevron: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val foreground = if (destructive) colors.error else colors.onSurface
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (icon != null) Icon(icon, null, Modifier.size(22.dp), tint = if (enabled) colors.primary else colors.onSurfaceVariant.copy(alpha = .4f))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = foreground.copy(alpha = if (enabled) 1f else .4f), fontSize = 15.sp, lineHeight = 21.sp)
            if (!subtitle.isNullOrBlank()) Text(subtitle, color = colors.onSurfaceVariant.copy(alpha = if (enabled) 1f else .4f), fontSize = 12.sp, lineHeight = 18.sp)
        }
        if (trailing != null) trailing()
        else if (showChevron) Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant.copy(alpha = if (enabled) .7f else .3f))
    }
}

@Composable fun MenuLabel(text: String) {
    Text(text.uppercase(), Modifier.padding(start = 8.dp, top = 18.dp, bottom = 6.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, lineHeight = 16.sp, letterSpacing = 1.3.sp)
}
