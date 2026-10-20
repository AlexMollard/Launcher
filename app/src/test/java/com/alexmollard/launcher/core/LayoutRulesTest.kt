package com.alexmollard.launcher.core

import org.junit.Assert.*
import org.junit.Test

class LayoutRulesTest {
    @Test fun standardPhoneKeepsFourColumnsWhileNarrowWindowsUseThree() {
        assertEquals(4, LayoutRules.appColumns(367f, 1f))
        assertEquals(3, LayoutRules.appColumns(276f, 1f))
    }

    @Test fun enlargedLabelsGetWiderCellsWithoutAddingColumnsOnTablets() {
        assertEquals(2, LayoutRules.appColumns(276f, 2f))
        assertEquals(2, LayoutRules.appColumns(367f, 2f))
        assertEquals(4, LayoutRules.appColumns(900f, 1f))
        assertEquals(2, LayoutRules.appColumns(120f, 1f))
    }
}
