package com.javavisual.trace

import org.junit.Assert.assertEquals
import org.junit.Test

class TracePlaceholderTest {
    @Test
    fun placeholderExists() {
        assertEquals("trace", TracePlaceholder.NAME)
    }
}
