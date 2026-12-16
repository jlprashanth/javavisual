package com.javavisual.interp.java

import com.javavisual.trace.Limits
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File

/** One `### ID · title` case of `docs/catalog/<level>.md`. */
class CatalogCase(
    val id: String,
    val title: String,
    /** "J1a", "J2", ... or "ALL". */
    val level: String,
    /** "run", "compile-error" or "unsupported". */
    val kind: String,
    val differential: Boolean,
    /** The exact expected output; `run` cases only. */
    val stdout: String?,
    /** The complete program. */
    val source: String,
    val checks: List<CatalogCheck>,
    val file: String,
) {
    override fun toString(): String = id
}

/** One line of a `checks` block: `name [filters] : expectation`. */
class CatalogCheck(
    val name: String,
    val filters: Map<String, String>,
    val expectation: String,
    val raw: String,
)

/**
 * Reads the test catalog. The markdown files are the test data: programs and recorded output
 * are never retyped into Kotlin. Format: INTERPRETER_SPEC section 9.1.
 */
object CatalogParser {
    private val HEADING = Regex("""^### (TC-[A-Z]+\d+) · (.+)$""")

    /**
     * Each interpreter milestone adds its level. Cases of level ALL (unsupported features) always run.
     * `CatalogTest` and the on-device check (`DeviceCheckGenerator`) both read this one list.
     */
    val IMPLEMENTED_LEVELS = setOf("J1a", "J2", "J1b", "J5", "J6", "J7", "J8a", "J8b", "J9a", "J9b", "J10", "J11a", "J11b")

    /** Cases whose commentary asks for limits of their own (INTERPRETER_SPEC section 9.2). */
    val SPECIAL_LIMITS = mapOf("TC-C15" to Limits(maxSteps = 1000))

    val catalogDir: File by lazy {
        File(System.getProperty("javavisual.catalogDir") ?: error("System property javavisual.catalogDir is not set"))
    }

    val all: List<CatalogCase> by lazy { load(catalogDir) }

    fun byId(id: String): CatalogCase = all.firstOrNull { it.id == id } ?: error("No catalog case $id")

    /** Cases of one level file, for example "J1a" or "UNSUPPORTED". */
    fun ofFile(name: String): List<CatalogCase> = all.filter { it.file == "$name.md" }

    fun load(dir: File): List<CatalogCase> {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".md") }?.sortedBy { it.name }
            ?: error("Catalog directory not found: $dir")
        return files.flatMap { parse(it.readText(Charsets.UTF_8), it.name) }
    }

    fun parse(text: String, file: String): List<CatalogCase> {
        val cases = ArrayList<CatalogCase>()
        val lines = text.lines()
        var i = 0
        var id: String? = null
        var title = ""
        var blocks = HashMap<String, List<String>>()

        fun finish() {
            val caseId = id ?: return
            val keys = (blocks["case"] ?: error("$caseId in $file has no case block")).filter { it.isNotBlank() }.associate {
                val colon = it.indexOf(':')
                require(colon > 0) { "$caseId in $file: bad case line '$it'" }
                it.substring(0, colon).trim() to it.substring(colon + 1).trim()
            }
            require(keys["id"] == caseId) { "$file: heading $caseId does not match id ${keys["id"]}" }
            val java = blocks["java"] ?: error("$caseId in $file has no java block")
            cases.add(
                CatalogCase(
                    id = caseId,
                    title = title,
                    level = keys["level"] ?: error("$caseId has no level"),
                    kind = keys["kind"] ?: error("$caseId has no kind"),
                    differential = keys["differential"] == "yes",
                    stdout = keys["stdout"]?.let { Json.decodeFromString(String.serializer(), it) },
                    source = java.joinToString("\n", postfix = "\n"),
                    checks = (blocks["checks"] ?: emptyList()).filter { it.isNotBlank() }.map { parseCheck(it) },
                    file = file,
                ),
            )
        }

        while (i < lines.size) {
            val line = lines[i]
            val heading = HEADING.matchEntire(line.trimEnd())
            if (heading != null) {
                finish()
                id = heading.groupValues[1]
                title = heading.groupValues[2]
                blocks = HashMap()
            } else if (line.startsWith("```") && line.length > 3) {
                val name = line.substring(3).trim()
                val body = ArrayList<String>()
                i++
                while (i < lines.size && lines[i].trimEnd() != "```") body.add(lines[i++])
                if (id != null) {
                    require(name !in blocks) { "$id in $file has two $name blocks" }
                    blocks[name] = body
                }
            }
            i++
        }
        finish()
        return cases
    }

    fun parseCheck(line: String): CatalogCheck {
        val split = line.indexOf(" : ")
        require(split > 0) { "Bad check line: '$line'" }
        val head = line.substring(0, split).trim().split(Regex("\\s+"))
        val filters = head.drop(1).associate {
            val eq = it.indexOf('=')
            require(eq > 0) { "Bad filter '$it' in check '$line'" }
            it.substring(0, eq) to it.substring(eq + 1)
        }
        return CatalogCheck(head[0], filters, line.substring(split + 3).trim(), line)
    }
}
