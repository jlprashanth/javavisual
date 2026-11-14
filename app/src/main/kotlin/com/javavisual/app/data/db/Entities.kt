package com.javavisual.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * The tables of ARCHITECTURE section 8. All times are epoch milliseconds. Lock state is never
 * stored: it is computed from `lesson_progress` and `course.json`. A lesson with no row has
 * not been started.
 */

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    /** `IN_PROGRESS` or `PASSED`. */
    val state: String,
    /** A `Phase` name. */
    val currentPhase: String,
    /** Comma-separated segment ids. */
    val watchedSegments: String,
    val failedWriteRuns: Int,
    val startedAt: Long,
    val passedAt: Long?,
) {
    companion object {
        const val IN_PROGRESS = "IN_PROGRESS"
        const val PASSED = "PASSED"
    }
}

@Entity(tableName = "item_progress", primaryKeys = ["lessonId", "phase", "itemId"])
data class ItemProgressEntity(
    val lessonId: String,
    /** `PREDICT` or `TRACE`. */
    val phase: String,
    val itemId: String,
    val done: Boolean,
    val attempts: Int,
)

@Entity(tableName = "attempt", indices = [Index("lessonId")])
data class AttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lessonId: String,
    val phase: String,
    /** An item id, or `fix` / `write`. */
    val itemId: String,
    val at: Long,
    /** The text or code submitted. */
    val answer: String,
    val correct: Boolean,
    val misconceptionId: String?,
    val replayStep: Int?,
)

@Entity(tableName = "draft", primaryKeys = ["lessonId", "phase"])
data class DraftEntity(val lessonId: String, val phase: String, val code: String, val updatedAt: Long)

@Entity(tableName = "warmup_result")
data class WarmupResultEntity(
    @PrimaryKey val lessonId: String,
    val sourceLessonId: String,
    val itemId: String,
    val correct: Boolean,
    val at: Long,
)

@Entity(tableName = "lab_snippet")
data class LabSnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val language: String,
    val code: String,
    val updatedAt: Long,
)

@Entity(tableName = "setting")
data class SettingEntity(@PrimaryKey val key: String, val value: String)
