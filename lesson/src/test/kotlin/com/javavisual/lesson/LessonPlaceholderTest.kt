package com.javavisual.lesson

import org.junit.Assert.assertEquals
import org.junit.Test

class LessonPlaceholderTest {
    @Test
    fun placeholderExists() {
        assertEquals("lesson", LessonPlaceholder.NAME)
    }
}
