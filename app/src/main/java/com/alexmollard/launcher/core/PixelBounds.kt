package com.alexmollard.launcher.core

/** Bounds use exclusive right/bottom coordinates, matching Bitmap.createBitmap dimensions. */
data class PixelBounds(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top

    companion object {
        fun find(pixels: IntArray, width: Int, height: Int, alphaThreshold: Int = 16): PixelBounds? {
            require(width >= 0 && height >= 0 && width.toLong() * height == pixels.size.toLong())
            require(alphaThreshold in 0..255)
            var left = width
            var top = height
            var right = -1
            var bottom = -1
            for (y in 0 until height) for (x in 0 until width) {
                if ((pixels[y * width + x] ushr 24) > alphaThreshold) {
                    left = minOf(left, x)
                    top = minOf(top, y)
                    right = maxOf(right, x)
                    bottom = maxOf(bottom, y)
                }
            }
            return if (right < left) null else PixelBounds(left, top, right + 1, bottom + 1)
        }
    }
}
