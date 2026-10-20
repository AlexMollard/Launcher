package com.alexmollard.launcher.core

object LayoutRules {
    /** Use the window's usable width; enlarged labels need wider app cells. */
    fun appColumns(availableWidthDp: Float, fontScale: Float): Int =
        (availableWidthDp / (80f * fontScale.coerceAtLeast(1f))).toInt().coerceIn(2, 4)
}
