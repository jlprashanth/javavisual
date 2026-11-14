package com.javavisual.lesson.model

import kotlinx.serialization.Serializable

/** `course.json`: the stages of one language and the unlock order of their lessons. */
@Serializable
data class Course(
    val schema: Int,
    val language: String,
    val title: String,
    val stages: List<StageInfo>,
) {
    /** Every lesson id, in unlock order. */
    val lessonIds: List<String> get() = stages.flatMap { it.lessons }

    fun stageOf(lessonId: String): StageInfo? = stages.firstOrNull { lessonId in it.lessons }
}

@Serializable
data class StageInfo(
    /** `s02`: also the name of the folder that holds the stage's lesson files. */
    val id: String,
    val number: Int,
    val title: String,
    val lessons: List<String>,
)
