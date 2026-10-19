package com.alexmollard.launcher.core

import java.io.ByteArrayInputStream
import java.io.IOException
import org.junit.Assert.*
import org.junit.Test

class BoundedInputTest {
    @Test fun exactLimitIsAccepted() { assertArrayEquals(byteArrayOf(1, 2, 3), readLimited(ByteArrayInputStream(byteArrayOf(1, 2, 3)), 3)) }
    @Test fun excessiveResponseIsRejected() { assertThrows(IOException::class.java) { readLimited(ByteArrayInputStream(ByteArray(20)), 10) } }
    @Test fun emptyResponseIsAccepted() { assertTrue(readLimited(ByteArrayInputStream(byteArrayOf()), 10).isEmpty()) }
}
