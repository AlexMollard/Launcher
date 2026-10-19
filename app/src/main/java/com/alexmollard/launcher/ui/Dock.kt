package com.alexmollard.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.alexmollard.launcher.MainActivity
import com.alexmollard.launcher.core.AppEntry
import com.alexmollard.launcher.core.Rules

/** Drag locally, persist on drop; cancellation leaves the saved order untouched. */
@Composable fun Dock(activity: MainActivity, favourites: List<AppEntry>, loading: Boolean, p: Palette, modifier: Modifier,
    launch: (AppEntry) -> Unit, browse: () -> Unit) {
    val ids = favourites.map { it.id }
    var order by remember(ids) { mutableStateOf(ids) }
    var dragged by remember { mutableStateOf<String?>(null) }
    var centre by remember { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
        val slot = constraints.maxWidth.toFloat() / order.size.coerceAtLeast(1)
        val slotWidth = maxWidth / order.size.coerceAtLeast(1)
        Box(Modifier.fillMaxWidth().height(52.dp).pointerInput(ids, slot) {
            detectDragGesturesAfterLongPress(
                onDragStart = { position ->
                    if (order.isNotEmpty()) {
                        val index = (position.x / slot).toInt().coerceIn(order.indices)
                        dragged = order[index]; centre = (index + .5f) * slot
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
                onDrag = { change, amount ->
                    dragged?.let { id ->
                        change.consume()
                        centre = (centre + amount.x).coerceIn(slot / 2, slot * (order.size - .5f))
                        order = Rules.moveFavourite(order, order.indexOf(id), (centre / slot).toInt().coerceIn(order.indices))
                    }
                },
                onDragEnd = { if (dragged != null) activity.store.favourites = order; dragged = null },
                onDragCancel = { order = ids; dragged = null },
            )
        }) {
            order.forEachIndexed { index, id ->
                val app = favourites.firstOrNull { it.id == id } ?: return@forEachIndexed
                key(id) {
                    val restingX by animateFloatAsState(index * slot, tween(140), label = "Dock position")
                    val lifted by animateFloatAsState(if (dragged == id) 1.12f else 1f, tween(100), label = "Dock lift")
                    AppTile(activity, app, p, false, Modifier.width(slotWidth)
                        .zIndex(if (dragged == id) 1f else 0f)
                        .graphicsLayer { translationX = if (dragged == id) centre - slot / 2 else restingX; scaleX = lifted; scaleY = lifted }
                        .semantics {
                            customActions = listOfNotNull(
                                if (index > 0) CustomAccessibilityAction("Move left") { activity.store.favourites = Rules.moveFavourite(order, index, index - 1); true } else null,
                                if (index < order.lastIndex) CustomAccessibilityAction("Move right") { activity.store.favourites = Rules.moveFavourite(order, index, index + 1); true } else null,
                            )
                        }, { if (dragged == null) launch(app) }, null)
                }
            }
            if (!loading && order.isEmpty()) IconButton(onClick = browse) { Icon(Icons.Outlined.Apps, "Browse apps", tint = p.ink) }
        }
    }
}
