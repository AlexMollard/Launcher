package com.alexmollard.launcher.core

import java.io.InputStream
import java.io.ByteArrayOutputStream
import java.io.IOException

internal fun readLimited(input: InputStream, limit: Int): ByteArray {
    require(limit >= 0)
    val bytes = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val read = input.read(buffer, 0, minOf(buffer.size, limit - bytes.size() + 1))
        if (read < 0) return bytes.toByteArray()
        if (bytes.size() + read > limit) throw IOException("Response exceeds size limit")
        bytes.write(buffer, 0, read)
    }
}
