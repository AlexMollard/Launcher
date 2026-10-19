package com.alexmollard.launcher.widgets

internal enum class WidgetSetupAction { DELETE, CONFIGURE, PUBLISH }

internal fun widgetSetupAction(
    accepted: Boolean,
    providerPresent: Boolean,
    configurationRequired: Boolean,
    configurationFinished: Boolean,
): WidgetSetupAction = when {
    !accepted || !providerPresent -> WidgetSetupAction.DELETE
    configurationRequired && !configurationFinished -> WidgetSetupAction.CONFIGURE
    else -> WidgetSetupAction.PUBLISH
}

internal fun widgetHeight(requested: Int?, default: Int, minimum: Int, maximum: Int, resizable: Boolean): Int {
    val normal = default.coerceAtLeast(1)
    if (!resizable || requested == null) return normal
    val low = if (minimum in 1..normal) minimum else normal
    val high = if (maximum >= normal) maximum else Int.MAX_VALUE
    return requested.coerceIn(low, high)
}
