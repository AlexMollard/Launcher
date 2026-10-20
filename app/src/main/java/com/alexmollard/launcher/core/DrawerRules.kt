package com.alexmollard.launcher.core

object DrawerRules {
    fun horizontal(page: Page?): Boolean = page == Page.Space || page == Page.Pins
    fun axisDelta(page: Page?, dx: Float, dy: Float): Float = when (page) {
        Page.Space -> -dx
        Page.Pins -> dx
        else -> dy
    }
    fun extent(page: Page?, width: Float, height: Float, panelWidth: Float): Float = when (page) {
        Page.Space -> width
        Page.Pins -> panelWidth
        else -> height
    }.coerceAtLeast(1f)

    fun releaseVelocity(tracked: Float, distance: Float, lastDelta: Float, durationMillis: Long, idleMillis: Long): Float = when {
        idleMillis > 120L -> 0f
        tracked == 0f && durationMillis in 1L..180L && distance * lastDelta > 0f -> distance * 1000f / durationMillis
        else -> tracked
    }

    fun progress(current: Float, dy: Float, height: Float): Float =
        if (height <= 0f) current else (current - dy / height).coerceIn(0f, 1f)

    fun staysOpen(progress: Float, velocityDp: Float, startedOpen: Boolean = false): Boolean = when {
        progress <= 0f -> false
        progress >= 1f -> true
        velocityDp < -300f -> true
        velocityDp > 300f -> false
        else -> progress >= if (startedOpen) .75f else .25f
    }
}
