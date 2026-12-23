import org.teavm.gradle.api.JSModuleType
import org.teavm.gradle.tasks.GenerateJavaScriptTask

/*
 * The app's interpreters and grader, compiled to JavaScript with TeaVM.
 *
 * The sources of :trace, :interp-java, :interp-ts and :lesson stay the only copy: `patchSources`
 * copies them into build/ and changes the few places a browser cannot run. Each change must find
 * its text exactly once, so a change in the original stops this build instead of being lost.
 */
plugins {
    kotlin("jvm") version "2.2.10"
    kotlin("plugin.serialization") version "2.2.10"
    id("org.teavm") version "0.17.1"
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-collections-immutable:0.4.0")
    implementation(teavm.libs.jso)
    implementation(teavm.libs.jsoApis)
    // Only for the ResourceSupplier: the compiler loads it, the page never does.
    compileOnly("org.teavm:teavm-classlib:0.17.1")
}

val repository = layout.projectDirectory.dir("../..")
val modules = listOf("trace", "interp-java", "interp-ts", "lesson")

/** One change to one file: [find] must be there exactly once. */
data class Patch(val file: String, val find: String, val replace: String)

val semaphore = """

/** TeaVM has no java.util.concurrent.Semaphore; this is the part of it the coroutine uses. */
private class Semaphore(private var permits: Int) {
    private val lock = Object()

    fun release() {
        synchronized(lock) {
            permits++
            lock.notifyAll()
        }
    }

    fun acquireUninterruptibly() {
        synchronized(lock) {
            while (permits == 0) lock.wait()
            permits--
        }
    }
}
"""

val patches = listOf(
    // One stack is all there is in a browser: the run uses the caller's.
    Patch(
        "com/javavisual/interp/java/JavaRuntime.kt",
        """    private fun <T> onBigStack(block: () -> T): T {
        var outcome: Result<T>? = null
        val worker = Thread(null, { outcome = runCatching(block) }, "javavisual-run", RUN_STACK_BYTES)
        worker.start()
        worker.join()
        return outcome!!.getOrThrow()
    }
""",
        "    private fun <T> onBigStack(block: () -> T): T = block()\n",
    ),
    Patch(
        "com/javavisual/interp/ts/TsRuntime.kt",
        """    private fun <T> onBigStack(block: () -> T): T {
        var outcome: Result<T>? = null
        val worker = Thread(null, { outcome = runCatching(block) }, "javavisual-ts-run", RUN_STACK_BYTES)
        worker.start()
        worker.join()
        return outcome!!.getOrThrow()
    }
""",
        "    private fun <T> onBigStack(block: () -> T): T = block()\n",
    ),
    Patch(
        "com/javavisual/interp/ts/eval/Coroutine.kt",
        """Thread(null, { run() }, "javavisual-ts-async", STACK_BYTES)""",
        """Thread({ run() }, "javavisual-ts-async")""",
    ),
    Patch("com/javavisual/interp/ts/eval/Coroutine.kt", "import java.util.concurrent.Semaphore\n", ""),
    Patch(
        "com/javavisual/interp/ts/eval/Coroutine.kt",
        "internal class CoroutineAbort : Error(null, null, false, false)\n",
        "internal class CoroutineAbort : Error(null, null, false, false)\n" + semaphore,
    ),
)

val patchedSources = layout.buildDirectory.dir("patched-sources")

val patchSources = tasks.register("patchSources") {
    val sources = modules.map { repository.dir("$it/src/main/kotlin").asFile }
    val output = patchedSources.get().asFile
    val changes = patches.map { Triple(it.file, it.find, it.replace) }
    sources.forEach { inputs.dir(it).withPathSensitivity(PathSensitivity.RELATIVE) }
    inputs.property("patches", changes.joinToString("\u0000"))
    outputs.dir(output)
    doLast {
        output.deleteRecursively()
        sources.forEach { it.copyRecursively(output, overwrite = false) }
        for ((file, find, replace) in changes) {
            val target = output.resolve(file)
            val text = target.readText().replace("\r\n", "\n")
            val wanted = find.replace("\r\n", "\n")
            val found = text.split(wanted).size - 1
            check(found == 1) { "Patch of $file: expected its text once, found it $found times:\n$wanted" }
            target.writeText(text.replace(wanted, replace.replace("\r\n", "\n")))
        }
    }
}

sourceSets["main"].apply {
    // The member lists of the two interpreters, read where they are.
    resources.srcDir(repository.dir("interp-java/src/main/resources"))
    resources.srcDir(repository.dir("interp-ts/src/main/resources"))
}
kotlin.sourceSets["main"].kotlin.srcDir(patchSources.map { patchedSources.get() })

/*
 * One engine per language. In one build together, the TypeScript coroutines (threads that wait)
 * make TeaVM rewrite the Java interpreter too, for waits it never does: that engine needed about
 * 750 KB of stack for Day 78 where the Java one alone needs 550, and a phone's worker has little.
 */
teavm {
    js {
        mainClass.set("com.javavisual.web.JavaApiKt")
        moduleType.set(JSModuleType.ES2015)
        obfuscated.set(true)
        targetFileName.set("java.js")
        // The TypeScript coroutines are threads, and so is every exported call.
        asyncEnabled.set(true)
    }
}

// The engine's answers on the JVM, to compare with what the JavaScript answers.
tasks.register<JavaExec>("jvmAnswers") {
    dependsOn(tasks.named("testClasses"))
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.javavisual.web.AnswersKt")
    args(repository.dir("app/src/main/assets").asFile.absolutePath, layout.buildDirectory.dir("jvm-answers").get().asFile.absolutePath)
}

// The TypeScript engine: the same settings, its own exports. `generateJavaScript` makes both.
val javaEngine = tasks.named<GenerateJavaScriptTask>("generateJavaScript")
val typeScriptEngine = tasks.register<GenerateJavaScriptTask>("generateTypeScriptJavaScript") {
    val java = javaEngine.get()
    classpath.from(java.classpath)
    daemonClasspath.from(java.daemonClasspath)
    outputDir.set(java.outputDir)
    mainClass.set("com.javavisual.web.ts.TsApiKt")
    targetFileName.set("typescript.js")
    moduleType.set(java.moduleType)
    obfuscated.set(java.obfuscated)
    asyncEnabled.set(java.asyncEnabled)
    optimization.set(java.optimization)
    dependsOn(tasks.named("classes"))
}
javaEngine.configure { finalizedBy(typeScriptEngine) }
