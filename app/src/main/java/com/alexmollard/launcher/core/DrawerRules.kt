package com.alexmollard.launcher.core

object DrawerRules {
    fun progress(current: Float, dy: Float, height: Float): Float =
        if (height <= 0f) current else (current - dy / height).coerceIn(0f, 1f)

    fun staysOpen(progress: Float, velocityDp: Float, startedOpen: Boolean = false): Boolean = when {
        progress <= 0f -> false
        progress >= 1f -> true
        velocityDp < -600f -> true
        velocityDp > 600f -> false
        else -> progress >= if (startedOpen) .75f else .25f
    }
}
