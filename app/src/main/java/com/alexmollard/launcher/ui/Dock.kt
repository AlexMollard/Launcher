package com.alexmollard.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import kotlin.math.abs

/**
 * Drag locally, persist on drop; cancellation leaves the saved order untouched.
 * Holding without moving opens the app's actions (or the open slot's menu) instead of a drag.
 */
@Composable fun Dock(activity: MainActivity, apps: List<AppEntry>, ids: List<String>, loading: Boolean, p: Palette, modifier: Modifier,
    launch: (AppEntry) -> Unit, actions: (AppEntry) -> Unit, slotMenu: (Int) -> Unit, fillSlot: (Int) -> Unit, browse: () -> Unit) {
    val byId = remember(apps) { apps.associateBy { it.id } }
    // A trailing "+" invites a sixth-less dock to grow; it is not part of the saved order.
    val addSlot = !loading && ids.size < Rules.DOCK_CAPACITY && ids.isNotEmpty()
    var order by remember(ids) { mutableStateOf(ids) }
    var dragged by remember { mutableStateOf<String?>(null) }
    var moved by remember { mutableStateOf(false) }
    var centre by remember { mutableFloatStateOf(0f) }
    var travel by remember { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
        val count = (order.size + if (addSlot) 1 else 0).coerceAtLeast(1)
        val slot = constraints.maxWidth.toFloat() / count
        val slotWidth = maxWidth / count
        Box(Modifier.fillMaxWidth().height(52.dp).pointerInput(ids, slot) {
            detectDragGesturesAfterLongPress(
                onDragStart = { position ->
                    val index = (position.x / slot).toInt()
                    if (index in order.indices) {
                        dragged = order[index]; centre = (index + .5f) * slot; moved = false; travel = 0f
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
                onDrag = { change, amount ->
                    dragged?.let { id ->
                        change.consume()
                        travel += abs(amount.x)
                        if (travel > viewConfiguration.touchSlop) moved = true
                        centre = (centre + amount.x).coerceIn(slot / 2, slot * (order.size - .5f))
                        order = Rules.moveFavourite(order, order.indexOf(id), (centre / slot).toInt().coerceIn(order.indices))
                    }
                },
                onDragEnd = {
                    dragged?.let { id ->
                        if (moved) activity.store.favourites = order
                        else byId[id]?.let(actions) ?: slotMenu(order.indexOf(id))
                    }
                    dragged = null
                },
                onDragCancel = { order = ids; dragged = null },
            )
        }) {
            order.forEachIndexed { index, id ->
                key(id) {
                    val restingX by animateFloatAsState(index * slot, tween(140), label = "Dock position")
                    val lifted by animateFloatAsState(if (dragged == id) 1.12f else 1f, tween(100), label = "Dock lift")
                    val placed = Modifier.width(slotWidth).zIndex(if (dragged == id) 1f else 0f)
                        .graphicsLayer { translationX = if (dragged == id) centre - slot / 2 else restingX; scaleX = lifted; scaleY = lifted }
                        .semantics {
                            customActions = listOfNotNull(
                                if (index > 0) CustomAccessibilityAction("Move left") { activity.store.favourites = Rules.moveFavourite(order, index, index - 1); true } else null,
                                if (index < order.lastIndex) CustomAccessibilityAction("Move right") { activity.store.favourites = Rules.moveFavourite(order, index, index + 1); true } else null,
                                byId[id]?.let { app -> CustomAccessibilityAction("App actions") { actions(app); true } },
                            )
                        }
                    val app = byId[id]
                    // The tile's click consumes the release, which cancels the drag detector, so a still hold ends here.
                    val held = dragged == id && !moved
                    if (app != null) AppTile(activity, app, p, false, placed, { if (held) actions(app) else if (dragged == null) launch(app) }, null)
                    else if (!loading) OpenSlot(p, placed, "Empty dock slot ${index + 1}. Tap to choose an app.") { if (held) slotMenu(index) else fillSlot(index) }
                }
            }
            if (addSlot) OpenSlot(p, Modifier.width(slotWidth).graphicsLayer { translationX = order.size * slot }, "Add an app to the dock") { fillSlot(order.size) }
            if (!loading && order.isEmpty()) IconButton(onClick = browse) { Icon(Icons.Outlined.Apps, "Browse apps", tint = p.ink) }
        }
    }
}

@Composable private fun OpenSlot(p: Palette, modifier: Modifier, label: String, click: () -> Unit) {
    Box(modifier.height(52.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(30.dp).clip(CircleShape).border(1.5.dp, p.ink.copy(alpha = .6f), CircleShape)
            .clickable(onClickLabel = label, onClick = click), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Add, label, Modifier.size(16.dp), tint = p.ink.copy(alpha = .8f))
        }
    }
}
