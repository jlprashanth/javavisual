package com.javavisual.interp.java

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogParserTest {
    @Test
    fun readsEveryCaseOfTheCatalog() {
        val cases = CatalogParser.all
        assertEquals("INTERPRETER_SPEC section 9 says there are 172 cases", 172, cases.size)
        assertEquals("ids are unique", cases.size, cases.map { it.id }.toSet().size)
        assertEquals(
            setOf(
                "J1a.md", "J2.md", "J1b.md", "J5.md", "J6.md", "J7.md", "J8a.md", "J8b.md", "J9a.md", "J9b.md",
                "J10.md", "J11a.md", "J11b.md", "UNSUPPORTED.md",
            ),
            cases.map { it.file }.toSet(),
        )
    }

    @Test
    fun everyCaseIsComplete() {
        for (case in CatalogParser.all) {
            assertTrue("${case.id}: kind ${case.kind}", case.kind in setOf("run", "compile-error", "unsupported"))
            assertTrue("${case.id}: program", case.source.contains("class Main"))
            assertTrue("${case.id}: has checks", case.checks.isNotEmpty())
            if (case.kind == "run") {
                assertNotNull("${case.id}: stdout", case.stdout)
                assertTrue("${case.id}: outcome check", case.checks.any { it.name == "outcome" })
            } else {
                assertTrue("${case.id}: diag check", case.checks.all { it.name == "diag" })
            }
        }
    }

    @Test
    fun readsOneRunCaseExactly() {
        val case = CatalogParser.byId("TC-X00")
        assertEquals("J1a", case.level)
        assertEquals("run", case.kind)
        assertTrue(case.differential)
        assertEquals("before\n", case.stdout)
        assertTrue(case.source.startsWith("public class Main {\n"))
        assertTrue(case.source.endsWith("}\n"))
        assertFalse(case.source.contains('\r'))
    }

    @Test
    fun splitsChecksIntoNameFiltersAndExpectation() {
        val check = CatalogParser.parseCheck("var line=4 event=Declare hit=1 frame=main : a=5; s=\"x : y\"")
        assertEquals("var", check.name)
        assertEquals(mapOf("line" to "4", "event" to "Declare", "hit" to "1", "frame" to "main"), check.filters)
        assertEquals("a=5; s=\"x : y\"", check.expectation)

        val diag = CatalogParser.parseCheck("diag : SYNTAX S001 line=3")
        assertEquals("diag", diag.name)
        assertTrue(diag.filters.isEmpty())
        assertEquals("SYNTAX S001 line=3", diag.expectation)
    }
}
