package com.javavisual.app.data.repo

import com.javavisual.app.data.db.AppDatabase
import com.javavisual.app.data.db.AttemptDao
import com.javavisual.app.data.db.AttemptEntity
import com.javavisual.app.data.db.DraftDao
import com.javavisual.app.data.db.DraftEntity
import com.javavisual.app.data.db.ItemProgressDao
import com.javavisual.app.data.db.ItemProgressEntity
import com.javavisual.app.data.db.LessonProgressDao
import com.javavisual.app.data.db.LessonProgressEntity
import com.javavisual.app.data.db.WarmupDao
import com.javavisual.app.data.db.WarmupResultEntity
import com.javavisual.lesson.model.Course
import com.javavisual.lesson.model.Phase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** What the Learn screen shows for a lesson. `LOCKED` is computed, never stored. */
enum class LessonState { LOCKED, AVAILABLE, IN_PROGRESS, PASSED }

/**
 * What the learner has done, and the gating that follows from it (ARCHITECTURE section 7).
 *
 * [unlockAll] is `BuildConfig.UNLOCK_ALL`: a verification build treats every lesson as
 * available. It changes nothing that is stored.
 */
class ProgressRepository internal constructor(
    private val lessons: LessonProgressDao,
    private val items: ItemProgressDao,
    private val attempts: AttemptDao,
    private val drafts: DraftDao,
    private val warmups: WarmupDao,
    val unlockAll: Boolean,
    private val now: () -> Long = System::currentTimeMillis,
) {
    constructor(db: AppDatabase, unlockAll: Boolean) : this(
        db.lessonProgressDao(), db.itemProgressDao(), db.attemptDao(), db.draftDao(), db.warmupDao(), unlockAll,
    )

    fun lessonStates(course: Course): Flow<Map<String, LessonState>> =
        lessons.all().map { rows -> lessonStates(course.lessonIds, rows, unlockAll) }

    fun progress(lessonId: String): Flow<LessonProgressEntity?> = lessons.watch(lessonId)

    /** Makes the lesson's row when it has none. A lesson that was started keeps what it has. */
    suspend fun start(lessonId: String, firstPhase: Phase) {
        if (lessons.get(lessonId) != null) return
        lessons.put(
            LessonProgressEntity(
                lessonId = lessonId,
                state = LessonProgressEntity.IN_PROGRESS,
                currentPhase = firstPhase.name,
                watchedSegments = "",
                failedWriteRuns = 0,
                startedAt = now(),
                passedAt = null,
            ),
        )
    }

    suspend fun setPhase(lessonId: String, phase: Phase) = change(lessonId) { it.copy(currentPhase = phase.name) }

    suspend fun markSegmentWatched(lessonId: String, segmentId: String) = change(lessonId) {
        val watched = watchedSegments(it)
        if (segmentId in watched) it else it.copy(watchedSegments = (watched + segmentId).joinToString(","))
    }

    suspend fun recordAttempt(attempt: AttemptEntity) {
        attempts.add(attempt)
        if (attempt.phase != Phase.PREDICT.name && attempt.phase != Phase.TRACE.name) return
        val item = items.get(attempt.lessonId, attempt.phase, attempt.itemId)
            ?: ItemProgressEntity(attempt.lessonId, attempt.phase, attempt.itemId, done = false, attempts = 0)
        items.put(item.copy(attempts = item.attempts + 1))
    }

    /** The predict and trace items of a lesson that have been tried: how often, and whether they are done. */
    fun items(lessonId: String): Flow<List<ItemProgressEntity>> = items.ofLesson(lessonId)

    suspend fun markItemDone(lessonId: String, phase: Phase, itemId: String) {
        val item = items.get(lessonId, phase.name, itemId) ?: ItemProgressEntity(lessonId, phase.name, itemId, done = false, attempts = 0)
        items.put(item.copy(done = true))
    }

    /** The new number of failed runs of the Write phase. */
    suspend fun addFailedWriteRun(lessonId: String): Int {
        val row = lessons.get(lessonId) ?: return 0
        lessons.put(row.copy(failedWriteRuns = row.failedWriteRuns + 1))
        return row.failedWriteRuns + 1
    }

    /** Called by the Write phase only, when every test has passed. */
    suspend fun markPassed(lessonId: String) = change(lessonId) {
        if (it.state == LessonProgressEntity.PASSED) it
        else it.copy(state = LessonProgressEntity.PASSED, currentPhase = Phase.DONE.name, passedAt = now())
    }

    suspend fun saveWarmup(result: WarmupResultEntity) = warmups.put(result)

    /** How the warm-up of a lesson was answered. Null: it has not been asked yet. */
    suspend fun warmup(lessonId: String): WarmupResultEntity? = warmups.get(lessonId)

    /** The newest answer of [itemId] that was right: for `write`, the code that passed the lesson. */
    suspend fun lastCorrectAnswer(lessonId: String, itemId: String): String? =
        attempts.ofLesson(lessonId).first().lastOrNull { it.itemId == itemId && it.correct }?.answer

    fun draft(lessonId: String, phase: Phase): Flow<String?> = drafts.watch(lessonId, phase.name)

    suspend fun saveDraft(lessonId: String, phase: Phase, code: String) = drafts.put(DraftEntity(lessonId, phase.name, code, now()))

    private suspend fun change(lessonId: String, change: (LessonProgressEntity) -> LessonProgressEntity) {
        val row = lessons.get(lessonId) ?: return
        val changed = change(row)
        if (changed != row) lessons.put(changed)
    }

    companion object {
        /**
         * The state of every lesson of a course. A lesson is available when it is the first
         * of the course or the one before it is passed; otherwise it is locked, whatever its
         * own row says. With [unlockAll] nothing is locked.
         */
        fun lessonStates(lessonIds: List<String>, rows: List<LessonProgressEntity>, unlockAll: Boolean): Map<String, LessonState> {
            val byId = rows.associateBy { it.lessonId }
            val states = LinkedHashMap<String, LessonState>()
            var previousPassed = true
            for (id in lessonIds) {
                val row = byId[id]
                val passed = row?.state == LessonProgressEntity.PASSED
                states[id] = when {
                    !previousPassed && !unlockAll -> LessonState.LOCKED
                    passed -> LessonState.PASSED
                    row != null -> LessonState.IN_PROGRESS
                    else -> LessonState.AVAILABLE
                }
                previousPassed = passed
            }
            return states
        }

        fun watchedSegments(row: LessonProgressEntity?): List<String> =
            row?.watchedSegments?.split(',')?.filter { it.isNotEmpty() }.orEmpty()
    }
}
