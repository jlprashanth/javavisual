package com.javavisual.trace.viz

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which names are the indexes of which array (VISUALIZERS section 10, Fix-up A). */
class IndexUseTest {
    @Test
    fun aNameInTheSubscriptIsAnIndexOfThatArrayOnly() {
        val uses = IndexUse.scan("int x = a[i] + b[j] + sum;")
        assertEquals(setOf("i"), uses.rows["a"])
        assertEquals(setOf("j"), uses.rows["b"])
        assertEquals(setOf("i", "j"), uses.used)
        assertFalse("sum" in uses.used)
    }

    @Test
    fun theFirstSubscriptIsTheRowAndTheSecondTheColumn() {
        val uses = IndexUse.scan("t[c][r] = g[r][c];")
        assertEquals(setOf("c"), uses.rows["t"])
        assertEquals(setOf("r"), uses.columns["t"])
        assertEquals(setOf("r"), uses.rows["g"])
        assertEquals(setOf("c"), uses.columns["g"])
    }

    @Test
    fun arithmeticInTheSubscriptStillNamesTheVariable() {
        val uses = IndexUse.scan("a[j + 1] = a[(lo + hi) / 2] + a[a.length - 1];")
        assertEquals(setOf("j", "lo", "hi"), uses.rows["a"])
    }

    @Test
    fun anotherArraysSubscriptOrACallIsNotTheIndex() {
        val uses = IndexUse.scan("count[s.charAt(i) - 'a']++; c[b[k]] = Math.min(m, 3);")
        assertEquals(emptySet<String>(), uses.rows["count"].orEmpty())
        assertEquals(setOf("i"), uses.rows["s"])
        assertEquals(setOf("k"), uses.rows["b"])
        assertEquals(emptySet<String>(), uses.rows["c"].orEmpty())
        assertFalse("m" in uses.used)
    }

    @Test
    fun listsAndTextsAreIndexedByTheirMethods() {
        val uses = IndexUse.scan("x = list.get(i); list.set(j, 5); w.substring(k, n); sb.setCharAt(p, 'x'); names.add(q); names.add(r, \"z\");")
        assertEquals(setOf("i", "j"), uses.rows["list"])
        assertEquals(setOf("k", "n"), uses.rows["w"])
        assertEquals(setOf("p"), uses.rows["sb"])
        assertEquals(setOf("r"), uses.rows["names"])
    }

    @Test
    fun declarationsStringsAndCommentsAreNotIndexes() {
        val uses = IndexUse.scan("int[] a = new int[n]; String s = \"a[i]\"; // b[j]\n")
        assertTrue(uses.used.isEmpty())
        assertTrue(uses.rows.isEmpty())
    }
}
