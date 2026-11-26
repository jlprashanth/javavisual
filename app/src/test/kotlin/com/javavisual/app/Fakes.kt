package com.javavisual.app

import com.javavisual.app.data.db.AttemptDao
import com.javavisual.app.data.db.AttemptEntity
import com.javavisual.app.data.db.DraftDao
import com.javavisual.app.data.db.DraftEntity
import com.javavisual.app.data.db.ItemProgressDao
import com.javavisual.app.data.db.ItemProgressEntity
import com.javavisual.app.data.db.LabSnippetDao
import com.javavisual.app.data.db.LabSnippetEntity
import com.javavisual.app.data.db.LessonProgressDao
import com.javavisual.app.data.db.LessonProgressEntity
import com.javavisual.app.data.db.SettingDao
import com.javavisual.app.data.db.SettingEntity
import com.javavisual.app.data.db.WarmupDao
import com.javavisual.app.data.db.WarmupResultEntity
import com.javavisual.app.data.repo.LabRepository
import com.javavisual.app.data.repo.LessonRepository
import com.javavisual.app.data.repo.ProgressRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.io.File

/*
 * The tables in memory, for JVM tests of repositories and ViewModels. Every flow is a
 * MutableStateFlow and every test scope is unconfined, so a write is seen by its readers
 * before the call that made it returns: the tests need no waiting.
 */

class FakeLessonProgressDao : LessonProgressDao {
    val rows = MutableStateFlow<Map<String, LessonProgressEntity>>(emptyMap())

    override fun all(): Flow<List<LessonProgressEntity>> = rows.map { it.values.toList() }

    override fun watch(lessonId: String): Flow<LessonProgressEntity?> = rows.map { it[lessonId] }

    override suspend fun get(lessonId: String): LessonProgressEntity? = rows.value[lessonId]

    override suspend fun put(progress: LessonProgressEntity) {
        rows.value = rows.value + (progress.lessonId to progress)
    }
}

class FakeItemProgressDao : ItemProgressDao {
    val rows = MutableStateFlow<List<ItemProgressEntity>>(emptyList())

    override fun ofLesson(lessonId: String): Flow<List<ItemProgressEntity>> = rows.map { all -> all.filter { it.lessonId == lessonId } }

    override suspend fun get(lessonId: String, phase: String, itemId: String): ItemProgressEntity? =
        rows.value.firstOrNull { it.lessonId == lessonId && it.phase == phase && it.itemId == itemId }

    override suspend fun put(item: ItemProgressEntity) {
        rows.value = rows.value.filterNot { it.lessonId == item.lessonId && it.phase == item.phase && it.itemId == item.itemId } + item
    }
}

class FakeAttemptDao : AttemptDao {
    val rows = MutableStateFlow<List<AttemptEntity>>(emptyList())

    override suspend fun add(attempt: AttemptEntity): Long {
        val id = rows.value.size + 1L
        rows.value = rows.value + attempt.copy(id = id)
        return id
    }

    override fun ofLesson(lessonId: String): Flow<List<AttemptEntity>> = rows.map { all -> all.filter { it.lessonId == lessonId } }
}

class FakeDraftDao : DraftDao {
    val rows = MutableStateFlow<List<DraftEntity>>(emptyList())

    override fun watch(lessonId: String, phase: String): Flow<String?> =
        rows.map { all -> all.firstOrNull { it.lessonId == lessonId && it.phase == phase }?.code }

    override suspend fun put(draft: DraftEntity) {
        rows.value = rows.value.filterNot { it.lessonId == draft.lessonId && it.phase == draft.phase } + draft
    }
}

class FakeWarmupDao : WarmupDao {
    val rows = HashMap<String, WarmupResultEntity>()

    override suspend fun get(lessonId: String): WarmupResultEntity? = rows[lessonId]

    override suspend fun put(result: WarmupResultEntity) {
        rows[result.lessonId] = result
    }
}

class FakeLabSnippetDao : LabSnippetDao {
    val rows = MutableStateFlow<List<LabSnippetEntity>>(emptyList())
    private var lastId = 0L

    private fun newestFirst(all: List<LabSnippetEntity>) = all.sortedWith(compareByDescending<LabSnippetEntity> { it.updatedAt }.thenByDescending { it.id })

    override fun all(): Flow<List<LabSnippetEntity>> = rows.map(::newestFirst)

    override suspend fun get(id: Long): LabSnippetEntity? = rows.value.firstOrNull { it.id == id }

    override suspend fun newest(): LabSnippetEntity? = newestFirst(rows.value).firstOrNull()

    override suspend fun add(snippet: LabSnippetEntity): Long {
        val id = ++lastId
        rows.value = rows.value + snippet.copy(id = id)
        return id
    }

    override suspend fun rename(id: Long, title: String) {
        rows.value = rows.value.map { if (it.id == id) it.copy(title = title) else it }
    }

    override suspend fun setCode(id: Long, code: String, updatedAt: Long) {
        rows.value = rows.value.map { if (it.id == id) it.copy(code = code, updatedAt = updatedAt) else it }
    }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
    }
}

class FakeSettingDao : SettingDao {
    val rows = MutableStateFlow<Map<String, String>>(emptyMap())

    override fun watch(key: String): Flow<String?> = rows.map { it[key] }

    override suspend fun put(setting: SettingEntity) {
        rows.value = rows.value + (setting.key to setting.value)
    }
}

/** A clock that moves on by one with every reading, so "changed last" is never a tie. */
class TickingClock(private var time: Long = 1_000) : () -> Long {
    override fun invoke(): Long = ++time
}

/** One learner's stored progress. Two repositories on the same store are two starts of the app, or two builds. */
class ProgressStore {
    val lessons = FakeLessonProgressDao()
    val items = FakeItemProgressDao()
    val attempts = FakeAttemptDao()
    val drafts = FakeDraftDao()
    val warmups = FakeWarmupDao()
    val clock = TickingClock()

    fun repository(unlockAll: Boolean = false) = ProgressRepository(lessons, items, attempts, drafts, warmups, unlockAll, clock)
}

fun labRepository(dao: FakeLabSnippetDao = FakeLabSnippetDao()) = LabRepository(dao, TickingClock())

/**
 * The real lesson files, read from the source tree as the app reads them from the APK, except
 * `course.json`: it lists the lessons of the content milestones, and most of these tests are
 * written on the two development lessons, Day 24 and Day 27, which it no longer lists. They
 * get a course of their own, [DEV_COURSE].
 */
fun assetLessons(): LessonRepository = LessonRepository(::assetText, Dispatchers.Unconfined)

val DEV_COURSE = """
    {
      "schema": 1, "language": "java", "title": "Java",
      "stages": [ { "id": "s02", "number": 2, "title": "Loops", "lessons": ["java-s02-l12", "java-s02-l15"] } ]
    }
""".trimIndent()

/** Gradle runs unit tests with the module directory as the working directory. */
fun assetsDir(): File = listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.isDirectory }

/**
 * The text of an asset; `course.json` is the development course, in which Day 24 is the first
 * lesson and so has no warm-up (in the real course it names Day 15). [realCourse] asks for the real
 * course and the lessons as they are.
 */
fun assetText(path: String, realCourse: Boolean = false): String {
    if (path == "lessons/java/course.json" && !realCourse) return DEV_COURSE
    val text = File(assetsDir(), path).readText()
    return if (path.endsWith("java-s02-l12.json") && !realCourse) text.replaceFirst(DAY24_WARMUP, "") else text
}

private val DAY24_WARMUP = Regex("""\r?\n[ \t]*"warmup": \{[^}]*\},""")

/** Runs everything at once, on the thread of the test. */
fun testScope(): CoroutineScope = CoroutineScope(Dispatchers.Unconfined)
