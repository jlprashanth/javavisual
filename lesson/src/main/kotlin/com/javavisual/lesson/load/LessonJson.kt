package com.javavisual.lesson.load

import com.javavisual.lesson.engine.GenericFeedback
import com.javavisual.lesson.model.Course
import com.javavisual.lesson.model.Lesson
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Reads the JSON files of a course. Strict: an unknown key anywhere, a missing required key
 * or a value of the wrong kind is an error, so a typing mistake in a lesson file cannot go
 * unnoticed.
 */
object LessonJson {
    private val json = Json {
        ignoreUnknownKeys = false
        isLenient = false
        coerceInputValues = false
    }

    /** @throws LessonFormatException when the text is not a valid course file. */
    fun parseCourse(text: String): Course = parse { json.decodeFromString(Course.serializer(), text) }

    /** @throws LessonFormatException when the text is not a valid lesson file. */
    fun parseLesson(text: String): Lesson = parse { json.decodeFromString(Lesson.serializer(), text) }

    /** `feedback/generic_<language>.json`. @throws LessonFormatException when the text is not valid. */
    fun parseGenericFeedback(text: String): GenericFeedback = parse { json.decodeFromString(GenericFeedback.serializer(), text) }

    private inline fun <T> parse(block: () -> T): T = try {
        block()
    } catch (e: SerializationException) {
        throw LessonFormatException(e.message ?: "The file is not valid JSON for this format.")
    } catch (e: IllegalArgumentException) {
        throw LessonFormatException(e.message ?: "The file is not valid JSON for this format.")
    }
}

/** A course, lesson or feedback file that does not follow LESSON_FORMAT.md. */
class LessonFormatException(message: String) : Exception(message)
