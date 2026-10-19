package com.alexmollard.launcher.core

import org.junit.Assert.*
import org.junit.Test

class DrawerRulesTest {
    @Test fun sparseFlickSamplesKeepMomentumButPausesAndReversalsDoNot() {
        assertEquals(-1500f, DrawerRules.releaseVelocity(0f, -180f, -180f, 120L, 0L), .01f)
        assertEquals(0f, DrawerRules.releaseVelocity(-1500f, -180f, -20f, 120L, 150L), 0f)
        assertEquals(0f, DrawerRules.releaseVelocity(0f, -180f, 20f, 120L, 0L), 0f)
        assertEquals(0f, DrawerRules.releaseVelocity(0f, -180f, -20f, 500L, 0L), 0f)
    }
    @Test fun openingTracksDistanceBeforeReleaseAndCanReverse() {
        val raised = DrawerRules.progress(0f, -300f, 1000f)
        assertEquals(.3f, raised, .0001f)
        assertEquals(.1f, DrawerRules.progress(raised, 200f, 1000f), .0001f)
    }
    @Test fun draggingDownMovesAnOpenDrawerWithoutOvershooting() {
        assertEquals(.8f, DrawerRules.progress(1f, 200f, 1000f), .0001f)
        assertEquals(0f, DrawerRules.progress(.2f, 500f, 1000f), 0f)
        assertEquals(1f, DrawerRules.progress(.8f, -500f, 1000f), 0f)
        assertEquals(.4f, DrawerRules.progress(.4f, 10f, 0f), 0f)
    }
    @Test fun deliberateQuarterScreenMovementSettlesWithoutRequiringAFling() {
        assertFalse(DrawerRules.staysOpen(.2f, 0f))
        assertTrue(DrawerRules.staysOpen(.4f, 0f))
        assertTrue(DrawerRules.staysOpen(.8f, 0f, startedOpen = true))
        assertFalse(DrawerRules.staysOpen(.6f, 0f, startedOpen = true))
    }
    @Test fun flingDirectionWinsOverDistanceAwayFromEndpoints() {
        assertTrue(DrawerRules.staysOpen(.15f, -1000f))
        assertFalse(DrawerRules.staysOpen(.85f, 1000f))
    }
    @Test fun shortFlickOpensButAPausedShortDragReturnsHome() {
        assertTrue(DrawerRules.staysOpen(.07f, -450f))
        assertFalse(DrawerRules.staysOpen(.07f, 0f))
        assertFalse(DrawerRules.staysOpen(.93f, 450f, startedOpen = true))
    }
    @Test fun reversingAllTheWayHomeDoesNotReopenTheDrawer() {
        assertFalse(DrawerRules.staysOpen(0f, -1000f))
        assertTrue(DrawerRules.staysOpen(1f, 1000f))
    }
}
