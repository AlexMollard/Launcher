package com.alexmollard.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IconPackRulesTest {
    private val map = IconPackRules.map(listOf(
        "ComponentInfo{com.android.chrome/com.google.android.apps.chrome.Main}" to "chrome",
        "ComponentInfo{com.spotify.music/.MainActivity}" to "spotify",
        "ComponentInfo{com.android.chrome/com.google.android.apps.chrome.Main}" to "chrome_alt",
        "ComponentInfo{broken" to "nope",
        "ComponentInfo{com.example/.Blank}" to " ",
    ))

    @Test fun parsesExactRelativeAndKeepsFirstDuplicate() {
        assertEquals("chrome", IconPackRules.drawableFor(map, "com.android.chrome", "com.google.android.apps.chrome.Main"))
        assertEquals("spotify", IconPackRules.drawableFor(map, "com.spotify.music", "com.spotify.music.MainActivity"))
        assertEquals(2, map.size)
    }

    @Test fun fallsBackToAnyIconForTheSameAppOnly() {
        assertEquals("chrome", IconPackRules.drawableFor(map, "com.android.chrome", "com.other.Activity"))
        assertNull(IconPackRules.drawableFor(map, "com.android.chromex", "x"))
        assertNull(IconPackRules.drawableFor(map, "com.example", "com.example.Blank"))
    }
}
