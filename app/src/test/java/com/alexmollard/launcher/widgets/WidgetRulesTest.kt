package com.alexmollard.launcher.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetRulesTest {
    @Test fun cancelledBindingDeletesOnlyPendingInstance() {
        assertEquals(WidgetSetupAction.DELETE, widgetSetupAction(false, true, true, true))
    }
    @Test fun consentWithoutProviderCannotPublishEmptyTile() {
        assertEquals(WidgetSetupAction.DELETE, widgetSetupAction(true, false, false, false))
    }
    @Test fun bindingRequestsRequiredConfigurationBeforePublishing() {
        assertEquals(WidgetSetupAction.CONFIGURE, widgetSetupAction(true, true, true, false))
    }
    @Test fun successfulConfigurationPublishesWithoutConfiguringAgain() {
        assertEquals(WidgetSetupAction.PUBLISH, widgetSetupAction(true, true, true, true))
    }
    @Test fun optionalOrAbsentConfigurationPublishesAfterConsent() {
        assertEquals(WidgetSetupAction.PUBLISH, widgetSetupAction(true, true, false, false))
    }
    @Test fun initialResizableWidgetUsesProviderDefaultRatherThanResizeMinimum() {
        assertEquals(220, widgetHeight(null, 220, 120, 360, true))
    }
    @Test fun nonResizableProviderKeepsItsNativeHeight() {
        assertEquals(220, widgetHeight(500, 220, 120, 360, false))
    }
    @Test fun resizingHonoursProviderMinimumAndMaximum() {
        assertEquals(120, widgetHeight(10, 220, 120, 360, true))
        assertEquals(360, widgetHeight(900, 220, 120, 360, true))
    }
    @Test fun invalidMaximumBelowDefaultIsIgnoredPerAndroidContract() {
        assertEquals(500, widgetHeight(500, 220, 120, 180, true))
    }
}
