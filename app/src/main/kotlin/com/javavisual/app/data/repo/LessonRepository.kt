package com.javavisual.app.data.repo

import android.content.res.AssetManager
import com.javavisual.lesson.engine.GenericFeedback
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.Course
import com.javavisual.lesson.model.Lesson
import com.javavisual.trace.LanguageId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.util.concurrent.ConcurrentHashMap

/**
 * The lesson content, read from the app's assets and kept once read. The files are the ones
 * `LessonAssetsTest` has checked, so a file that cannot be read is a broken build, not
 * something a learner can cause.
 *
 * [read] gives the text of the asset at a path; tests pass the files of `src/main/assets`.
 *
 * [withDevelopment] adds the development stage (`course-dev.json`) after the stages of the course.
 * It holds lessons that exist to try the app's own features, kept out of `course.json`. Only a
 * verification build (`-PunlockAll=true`, the check app) turns it on; the learner's build never does.
 */
class LessonRepository internal constructor(
    private val read: (path: String) -> String,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val withDevelopment: Boolean = false,
) {
    constructor(assets: AssetManager, withDevelopment: Boolean = false) :
        this({ path -> assets.open(path).bufferedReader().use { it.readText() } }, Dispatchers.IO, withDevelopment)

    private val courses = ConcurrentHashMap<LanguageId, Course>()
    private val lessons = ConcurrentHashMap<String, Lesson>()
    private val feedback = ConcurrentHashMap<LanguageId, GenericFeedback>()

    /** `lessons/<language>/course.json`. */
    suspend fun course(language: LanguageId): Course =
        courses[language] ?: withContext(io) { readCourse(language) }.also { courses[language] = it }

    private fun readCourse(language: LanguageId): Course {
        val course = LessonJson.parseCourse(read(coursePath(language)))
        if (!withDevelopment) return course
        // Only some languages have a development stage (Java does, TypeScript does not): a missing
        // `course-dev.json` means there is none. A missing `course.json` is still a broken build.
        val development = try {
            LessonJson.parseCourse(read(developmentCoursePath(language)))
        } catch (_: FileNotFoundException) {
            return course
        }
        return course.copy(stages = course.stages + development.stages)
    }

    suspend fun lesson(lessonId: String): Lesson =
        lessons[lessonId] ?: withContext(io) { LessonJson.parseLesson(read(lessonPath(lessonId))) }.also { lessons[lessonId] = it }

    /** `feedback/generic_<language>.json`. */
    suspend fun genericFeedback(language: LanguageId): GenericFeedback =
        feedback[language] ?: withContext(io) { LessonJson.parseGenericFeedback(read(feedbackPath(language))) }.also { feedback[language] = it }

    companion object {
        internal fun coursePath(language: LanguageId) = "lessons/${language.id}/course.json"

        /** The development stage: lessons that are not part of the course. */
        internal fun developmentCoursePath(language: LanguageId) = "lessons/${language.id}/course-dev.json"

        internal fun feedbackPath(language: LanguageId) = "feedback/generic_${language.id}.json"

        /** The path is derived from the id: `java-s02-l15` is `lessons/java/s02/java-s02-l15.json`. */
        internal fun lessonPath(lessonId: String): String {
            val parts = lessonId.split('-')
            require(parts.size == 3) { "'$lessonId' is not a lesson id" }
            return "lessons/${parts[0]}/${parts[1]}/$lessonId.json"
        }
    }
}
