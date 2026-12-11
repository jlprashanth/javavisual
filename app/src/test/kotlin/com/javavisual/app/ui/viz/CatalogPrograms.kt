package com.javavisual.app.ui.viz

import java.io.File

/** The Java source of a case of `docs/catalog`, read from the catalog file itself. */
internal object CatalogPrograms {
    /** Gradle runs unit tests with the module directory as the working directory. */
    private val catalogDir: File =
        listOf(File("../docs/catalog"), File("docs/catalog")).first { it.isDirectory }

    /** The first `java` block under the heading of case [id], for example `TC-D09`. */
    fun java(id: String): String {
        for (file in catalogDir.listFiles { f -> f.extension == "md" }.orEmpty().sortedBy { it.name }) {
            val lines = file.readLines()
            val heading = lines.indexOfFirst { it.startsWith("### $id ") }
            if (heading < 0) continue
            val open = (heading + 1 until lines.size).first { lines[it].trim() == "```java" }
            val close = (open + 1 until lines.size).first { lines[it].trim() == "```" }
            return lines.subList(open + 1, close).joinToString("\n", postfix = "\n")
        }
        error("no case $id in the catalog")
    }
}
