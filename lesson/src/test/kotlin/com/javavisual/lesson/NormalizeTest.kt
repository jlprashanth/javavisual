package com.javavisual.lesson

import com.javavisual.lesson.engine.Normalize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NormalizeTest {
    @Test
    fun blanksAtTheEndOfALineDoNotCount() {
        assertTrue(Normalize.same("1 2 3\n", "1 2 3 \n"))
        assertTrue(Normalize.same("1\n1 2\n", "1 \n1 2\t\n"))
        assertEquals("1\n1 2", Normalize.output("1 \n1 2 \n"))
    }

    @Test
    fun emptyLinesAtTheEndDoNotCount() {
        assertTrue(Normalize.same("*\n**\n", "*\n**"))
        assertTrue(Normalize.same("*\n**", "*\n**\n\n  \n"))
        assertTrue(Normalize.same("", "\n\n"))
    }

    @Test
    fun everythingElseIsExact() {
        assertFalse("leading spaces", Normalize.same("  *\n", "*\n"))
        assertFalse("inner spaces", Normalize.same("1 2\n", "1  2\n"))
        assertFalse("case", Normalize.same("Yes\n", "yes\n"))
        assertFalse("an empty line at the start", Normalize.same("\n*\n", "*\n"))
        assertFalse("an empty line in the middle", Normalize.same("*\n\n*\n", "*\n*\n"))
        assertFalse(Normalize.same("12\n", "1\n2\n"))
    }

    @Test
    fun strictComparesTheRawText() {
        assertFalse(Normalize.same("1 2\n", "1 2 \n", strict = true))
        assertFalse(Normalize.same("1\n", "1", strict = true))
        assertTrue(Normalize.same("1 2\n", "1 2\n", strict = true))
    }

    @Test
    fun aTypedValueMayLeaveOutBlanksAndQuotes() {
        assertTrue(Normalize.sameValue("5", " 5 "))
        assertTrue(Normalize.sameValue("\"hi\"", "hi"))
        assertTrue(Normalize.sameValue("\"hi\"", "\"hi\""))
        assertTrue(Normalize.sameValue("'a'", "a"))
        assertFalse(Normalize.sameValue("5", "6"))
        assertFalse(Normalize.sameValue("\"hi\"", "Hi"))
        assertFalse(Normalize.sameValue("5", ""))
    }
}
