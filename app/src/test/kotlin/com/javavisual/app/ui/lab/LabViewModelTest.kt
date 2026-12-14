package com.javavisual.app.ui.lab

import com.javavisual.app.FakeLabSnippetDao
import com.javavisual.app.labRepository
import com.javavisual.app.lang.buildRegistry
import com.javavisual.app.testScope
import com.javavisual.trace.LanguageId
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lab snippets: saved by themselves, listed, opened, deleted; and the player the Lab opens. */
class LabViewModelTest {
    private val dao = FakeLabSnippetDao()
    private val registry = buildRegistry()
    private val starter = registry.get(LanguageId.JAVA).editorProfile.starterFile

    /** A new ViewModel on the same table is the app opened again. */
    private fun lab() = LabViewModel(
        registry = registry,
        language = LanguageId.JAVA,
        interpreter = Dispatchers.Unconfined,
        lab = labRepository(dao),
        saveScope = testScope(),
        snippetTitle = { "Snippet $it" },
        scope = testScope(),
    )

    private fun program(body: String) = "public class Main {\n    public static void main(String[] args) {\n        $body\n    }\n}\n"

    /** Typing, then the pause that saves. */
    private fun LabViewModel.type(text: String) {
        onEdited(text)
        saveNow()
    }

    @Test
    fun theFirstStartShowsAnEmptyProgramAndStoresNothing() {
        val lab = lab()
        assertTrue(lab.state.value.loaded)
        assertEquals(OpenSnippet(0, starter), lab.state.value.open)
        lab.onEdited(starter)
        lab.saveNow()
        lab.showSnippets()
        assertEquals(emptyList<SnippetRow>(), lab.state.value.snippets)
        assertEquals(0, dao.rows.value.size)
    }

    /** Acceptance 6: write a snippet, close the app, reopen. */
    @Test
    fun whatIsWrittenIsStoredAndOpensAgain() {
        val first = lab()
        first.type(program("int x = 1;"))
        first.type(program("int x = 12;"))
        val row = dao.rows.value.single()
        assertEquals("Snippet 1", row.title)
        assertEquals("java", row.language)
        assertEquals(program("int x = 12;"), row.code)

        val again = lab()
        assertEquals(OpenSnippet(0, program("int x = 12;")), again.state.value.open)
        assertEquals(listOf(SnippetRow(1, "Snippet 1", "int x = 12;", open = true)), again.state.value.snippets)
        // Going on in it changes the same row.
        again.type(program("int x = 123;"))
        assertEquals(program("int x = 123;"), dao.rows.value.single().code)
    }

    @Test
    fun aNewSnippetLeavesTheOldOneStoredAndIsStoredWhenWrittenIn() {
        val lab = lab()
        lab.onEdited(program("int a = 1;"))
        // New without waiting for the pause: the text is saved first.
        lab.newSnippet()
        assertEquals(program("int a = 1;"), dao.rows.value.single().code)
        assertEquals(OpenSnippet(1, starter), lab.state.value.open)
        assertFalse(lab.state.value.listing)
        assertEquals(listOf(false), lab.state.value.snippets.map { it.open })

        lab.type(program("int b = 2;"))
        assertEquals(listOf("Snippet 2", "Snippet 1"), lab.state.value.snippets.map { it.title })
        assertEquals(listOf(true, false), lab.state.value.snippets.map { it.open })
        assertEquals(listOf("int b = 2;", "int a = 1;"), lab.state.value.snippets.map { it.preview })
    }

    @Test
    fun openingASnippetPutsItsCodeInTheEditor() {
        val lab = lab()
        lab.type(program("int a = 1;"))
        lab.newSnippet()
        lab.type(program("int b = 2;"))
        lab.showSnippets()
        assertTrue(lab.state.value.listing)

        lab.openSnippet(1)
        assertEquals(OpenSnippet(2, program("int a = 1;")), lab.state.value.open)
        assertFalse(lab.state.value.listing)
        assertEquals(listOf(false, true), lab.state.value.snippets.map { it.open })
        // The editor shows the opened text: that is not an edit.
        lab.onEdited(program("int a = 1;"))
        lab.saveNow()
        assertEquals(listOf("Snippet 2", "Snippet 1"), lab.state.value.snippets.map { it.title })

        // Changed last now comes first, and is what opens next time.
        lab.type(program("int a = 10;"))
        assertEquals(listOf("Snippet 1", "Snippet 2"), lab.state.value.snippets.map { it.title })
        assertEquals(program("int a = 10;"), lab().state.value.open.text)
    }

    @Test
    fun deletingASnippet() {
        val lab = lab()
        lab.type(program("int a = 1;"))
        lab.newSnippet()
        lab.type(program("int b = 2;"))
        lab.showSnippets()

        // Another one than the open one: the editor keeps its text.
        lab.deleteSnippet(1)
        assertEquals(listOf("Snippet 2"), lab.state.value.snippets.map { it.title })
        assertEquals(1, lab.state.value.open.serial)
        assertTrue(lab.state.value.listing)

        // The open one: an empty program takes its place, and a save under way does not bring it back.
        lab.onEdited(program("int b = 22;"))
        lab.deleteSnippet(2)
        lab.saveNow()
        assertEquals(emptyList<SnippetRow>(), lab.state.value.snippets)
        assertEquals(OpenSnippet(2, starter), lab.state.value.open)
        assertTrue(lab.state.value.listing)
        assertEquals(0, dao.rows.value.size)
        assertEquals(starter, lab().state.value.open.text)
    }

    @Test
    fun thePreviewIsTheFirstLineThatAnEmptyProgramDoesNotHave() {
        assertEquals("int x = 1;", LabViewModel.preview(program("int x = 1;"), starter))
        assertEquals("", LabViewModel.preview(starter, starter))
        assertEquals("// sum", LabViewModel.preview("// sum\n$starter", starter))
    }

    // ---- Check and Run ----

    @Test
    fun runOpensAPlayerWithColorsAndNothingDimmed() {
        val lab = lab()
        val source = program("System.out.println(1);")
        lab.onEdited(source)
        lab.run(source)
        val player = lab.state.value.player
        assertNotNull(player)
        assertEquals(registry.get(LanguageId.JAVA).tokenize(source), player!!.tokens)
        assertNull("the whole file is the learner's", player.editableLines)
        assertTrue(lab.state.value.checked)

        lab.closePlayer()
        assertNull(lab.state.value.player)
        // An edit drops the result.
        lab.onEdited(program("System.out.println(2);"))
        assertFalse(lab.state.value.checked)
    }

    /** M45: a table's `put` is run with its Hash steps, and the Buckets tab is chosen. */
    @Test
    fun aRunWithAHashMapGivesHashStepsAndTheBucketsTab() {
        val lab = lab()
        val source = "import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n" +
            "        Map<String, Integer> m = new HashMap<>();\n        m.put(\"Aa\", 1);\n        m.put(\"BB\", 2);\n    }\n}\n"
        lab.onEdited(source)
        lab.run(source)
        val player = lab.state.value.player!!
        assertTrue(player.trace.steps.any { it.event is com.javavisual.trace.Event.Hash })
        assertEquals(listOf(com.javavisual.trace.viz.VizSpec.HashBuckets("m")), lab.state.value.viz)
    }

    @Test
    fun aRejectedProgramListsItsProblemsAndTheSnippetsStay() {
        val lab = lab()
        val source = program("int x = 5")
        lab.type(source)
        lab.check(source)
        assertTrue(lab.state.value.checked)
        assertEquals(1, lab.state.value.diagnostics.size)
        lab.run(source)
        assertNull(lab.state.value.player)
        assertFalse(lab.state.value.running)
        assertEquals(1, lab.state.value.diagnostics.size)
        assertEquals(1, lab.state.value.snippets.size)
        assertTrue(lab.state.value.loaded)
    }
}
