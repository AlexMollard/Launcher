package com.alexmollard.launcher.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import com.alexmollard.launcher.core.DrawerRules
import com.alexmollard.launcher.core.Page
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** A single progress value drives both the finger position and the release animation. */
@Stable
class PageMotion(private val scope: CoroutineScope) {
    var page by mutableStateOf<Page?>(null)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var height = 1f
    var width = 1f
    var panelWidth = 1f
    private val extent: Float get() = DrawerRules.extent(page, width, height, panelWidth)
    var density = 1f
    private var settling: Job? = null
    private var startedOpen = false

    fun begin(target: Page) {
        settling?.cancel()
        if (page == null) progress = 0f
        page = target
        startedOpen = false
    }
    fun interrupt() { settling?.cancel() }
    fun startDrag() { interrupt(); startedOpen = progress >= .5f }
    fun drag(dy: Float): Float {
        interrupt()
        val before = progress
        progress = DrawerRules.progress(before, dy, extent)
        return (before - progress) * extent
    }
    fun release(velocityY: Float) = settle(if (DrawerRules.staysOpen(progress, velocityY / density, startedOpen)) 1f else 0f, velocityY)
    fun open(target: Page) { begin(target); settle(1f) }
    fun close() { if (page != null) settle(0f) }
    fun reset() { interrupt(); progress = 0f; page = null }
    private fun settle(target: Float, velocityY: Float = 0f) {
        interrupt()
        settling = scope.launch {
            animate(progress, target, initialVelocity = -velocityY / extent,
                animationSpec = spring(dampingRatio = 1f, stiffness = 500f)) { value, _ ->
                progress = value.coerceIn(0f, 1f)
            }
            progress = target
            if (target == 0f) page = null
        }
    }

}

// Pointer input stays in stationary screen coordinates while the surface moves underneath.
@Composable
fun androidx.compose.ui.Modifier.panelDismissGestures(drawer: PageMotion, list: androidx.compose.foundation.lazy.LazyListState): androidx.compose.ui.Modifier =
    pointerInput(drawer, list, drawer.page) {
        val horizontal = DrawerRules.horizontal(drawer.page)
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
            val velocity = androidx.compose.ui.input.pointer.util.VelocityTracker()
            velocity.addPosition(down.uptimeMillis, down.position)
            var last = down.position
            var total = androidx.compose.ui.geometry.Offset.Zero
            var dragging = false
            var released = false
            try {
                do {
                    val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    velocity.addPosition(change.uptimeMillis, change.position)
                    val delta = change.position - last
                    total += delta
                    last = change.position
                    if (!change.pressed) {
                        if (dragging) {
                            val v = velocity.calculateVelocity()
                            drawer.release(DrawerRules.axisDelta(drawer.page, v.x, v.y))
                        }
                        released = true
                        break
                    }
                    // Once a sideways swipe wins, leave the whole gesture to the app pager.
                    if (!horizontal && !dragging && kotlin.math.abs(total.x) > viewConfiguration.touchSlop &&
                        kotlin.math.abs(total.x) > kotlin.math.abs(total.y) * 1.2f) break
                    val wantsClose = if (horizontal) {
                        DrawerRules.axisDelta(drawer.page, delta.x, 0f) > 0f && DrawerRules.axisDelta(drawer.page, total.x, 0f) > viewConfiguration.touchSlop && kotlin.math.abs(total.x) > kotlin.math.abs(total.y) * 1.2f
                    } else {
                        delta.y > 0f && total.y > viewConfiguration.touchSlop && kotlin.math.abs(total.y) > kotlin.math.abs(total.x) * 1.2f &&
                            (down.position.y < 160f * drawer.density || !list.canScrollBackward)
                    }
                    if (!dragging && wantsClose) {
                        dragging = true
                        drawer.startDrag()
                    }
                    if (dragging) {
                        drawer.drag(DrawerRules.axisDelta(drawer.page, delta.x, delta.y))
                        change.consume()
                    }
                } while (event.changes.any { it.pressed })
            } finally {
                if (dragging && !released) drawer.release(0f)
            }
        }
    }
