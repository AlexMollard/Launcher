package com.alexmollard.launcher.core

import org.junit.Assert.*
import org.junit.Test

class PixelBoundsTest {
    @Test fun opaqueImageRetainsFullBounds() {
        assertEquals(PixelBounds(0, 0, 4, 3), PixelBounds.find(IntArray(12) { -1 }, 4, 3))
    }
    @Test fun emptyImageHasNoVisibleBounds() {
        assertNull(PixelBounds.find(IntArray(12), 4, 3))
        assertNull(PixelBounds.find(intArrayOf(), 0, 0))
    }
    @Test fun nonSquareGlyphKeepsItsOriginalAspectRatio() {
        val pixels = IntArray(8 * 6)
        for (y in 2..3) for (x in 1..6) pixels[y * 8 + x] = -1
        val bounds = PixelBounds.find(pixels, 8, 6)!!
        assertEquals(PixelBounds(1, 2, 7, 4), bounds)
        assertEquals(6, bounds.width)
        assertEquals(2, bounds.height)
    }
    @Test fun thresholdIgnoresFaintPaddingButIncludesEdgePixels() {
        val pixels = IntArray(20) { 16 shl 24 }
        pixels[4] = 17 shl 24
        pixels[15] = -1
        assertEquals(PixelBounds(0, 0, 5, 4), PixelBounds.find(pixels, 5, 4))
    }
    @Test fun onePixelGlyphHasNonzeroBounds() {
        val pixels = IntArray(9)
        pixels[4] = -1
        assertEquals(PixelBounds(1, 1, 2, 2), PixelBounds.find(pixels, 3, 3))
    }
    @Test(expected = IllegalArgumentException::class) fun invalidDimensionsAreRejected() {
        PixelBounds.find(IntArray(5), 3, 2)
    }
}
