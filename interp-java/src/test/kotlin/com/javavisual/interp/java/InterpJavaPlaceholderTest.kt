package com.javavisual.interp.java

import org.junit.Assert.assertEquals
import org.junit.Test

class InterpJavaPlaceholderTest {
    @Test
    fun placeholderExists() {
        assertEquals("interp-java", InterpJavaPlaceholder.NAME)
    }
}
