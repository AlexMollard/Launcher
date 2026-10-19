package com.alexmollard.launcher.core

import org.junit.Assert.*
import org.junit.Test

class SpaceSectionsTest {
    @Test fun savedOrderKeepsValidIdsAndAppendsMissingSectionsOnce() {
        val ids = SpaceSections.order(listOf("news", "unknown", "news", "widgets"))
        assertEquals(listOf("news", "widgets"), ids.take(2))
        assertEquals(SpaceSection.entries.map { it.id }.toSet(), ids.toSet())
        assertEquals(ids.size, ids.distinct().size)
    }
    @Test fun movingAnItemPreservesEverySectionAndBoundsAreSafe() {
        val ids = SpaceSections.order(emptyList())
        assertEquals(ids.drop(1) + ids.first(), SpaceSections.move(ids, ids.first(), 100))
        assertEquals(ids, SpaceSections.move(ids, "unknown", 1))
        assertEquals(ids, SpaceSections.move(ids, ids.first(), -1))
    }
    @Test fun hiddenSectionsAreFilteredWithoutChangingStoredOrder() {
        val ids = SpaceSections.order(emptyList())
        assertEquals(ids.filterNot { it == "tasks" }, SpaceSections.visible(ids, setOf("tasks", "unknown")))
        assertTrue(SpaceSections.visible(ids, ids.toSet()).isEmpty())
        assertEquals(ids, SpaceSections.visible(ids, emptySet()))
    }
}
