package com.javavisual.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Rules of docs/ARCHITECTURE.md that the compiler cannot enforce. */
class ArchitectureTest {
    /** Gradle runs unit tests with the module directory as the working directory. */
    private val moduleDir: File = listOf(File("."), File("app")).first { File(it, "src/main/kotlin/com/javavisual/app").isDirectory }
    private val sourceRoot = File(moduleDir, "src/main/kotlin")

    @Test
    fun onlyLanguagesKtNamesAConcreteRuntime() {
        val sources = sourceRoot.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue("found the app sources", sources.size > 5)
        val naming = sources
            .filter { file -> file.readLines().any { "com.javavisual.interp" in it } }
            .map { it.relativeTo(sourceRoot).invariantSeparatorsPath }
        assertEquals(listOf("com/javavisual/app/lang/Languages.kt"), naming)
    }

    /** Visualizers are drawn from a trace and nothing else: of this project they use `:trace`, the theme and the resources. */
    @Test
    fun visualizersImportOnlyTheTraceModule() {
        val files = File(sourceRoot, "com/javavisual/app/ui/viz").listFiles { file -> file.extension == "kt" }.orEmpty()
        assertTrue("found the visualizers", files.size >= 4)
        val allowed = listOf("com.javavisual.trace.", "com.javavisual.app.ui.theme.", "com.javavisual.app.R")
        val foreign = files.flatMap { file ->
            file.readLines()
                .filter { it.startsWith("import com.javavisual.") }
                .map { it.removePrefix("import ").trim() }
                .filter { imported -> allowed.none { imported.startsWith(it) } }
                .map { "${file.name}: $it" }
        }
        assertEquals(emptyList<String>(), foreign)
    }

    @Test
    fun theAppAsksForNoInternetPermission() {
        val manifest = File(moduleDir, "src/main/AndroidManifest.xml").readText()
        assertFalse("fully offline: no INTERNET permission", "android.permission.INTERNET" in manifest)
    }
}
