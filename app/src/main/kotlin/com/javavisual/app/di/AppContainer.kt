package com.javavisual.app.di

import android.content.Context
import com.javavisual.app.BuildConfig
import com.javavisual.app.data.db.AppDatabase
import com.javavisual.app.data.repo.LabRepository
import com.javavisual.app.data.repo.LessonRepository
import com.javavisual.app.data.repo.ProgressRepository
import com.javavisual.app.data.repo.SettingsRepository
import com.javavisual.app.lang.buildRegistry
import com.javavisual.app.run.InterpreterDispatcher
import com.javavisual.lesson.engine.Grader
import com.javavisual.lesson.engine.Programs
import com.javavisual.trace.LanguageId
import com.javavisual.trace.RuntimeRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.util.concurrent.ConcurrentHashMap

/**
 * Everything the app shares, built by hand and on first use (ARCHITECTURE section 2: no
 * injection library). Made once, in `JavaVisualApp`.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    /** The language runtimes. */
    val registry: RuntimeRegistry by lazy { buildRegistry() }

    /** The languages that have a runtime (and a course), in the order the switcher shows them. */
    val languages: List<LanguageId> by lazy { listOf(LanguageId.JAVA, LanguageId.TYPESCRIPT).filter { registry.has(it) } }

    /** Where programs are checked and run. */
    val interpreterDispatcher: InterpreterDispatcher by lazy { InterpreterDispatcher() }

    /** Builds, runs and remembers the programs of lessons. */
    val programs: Programs by lazy { Programs(registry) }

    val database: AppDatabase by lazy { AppDatabase.open(appContext) }

    val lessons: LessonRepository by lazy { LessonRepository(appContext.assets, withDevelopment = BuildConfig.UNLOCK_ALL) }
    val progress: ProgressRepository by lazy { ProgressRepository(database, BuildConfig.UNLOCK_ALL) }
    val lab: LabRepository by lazy { LabRepository(database) }
    val settings: SettingsRepository by lazy { SettingsRepository(database) }

    /** For writes that must finish although the screen that asked for them has gone. */
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val graders = ConcurrentHashMap<LanguageId, Grader>()

    /** The grader of a language. It needs the generic feedback file, so the first call reads it. */
    suspend fun grader(language: LanguageId): Grader =
        graders[language] ?: Grader(programs, lessons.genericFeedback(language)).also { graders[language] = it }
}
