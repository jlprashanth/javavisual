package com.javavisual.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/* Reads that drive the screens return a Flow; writes are suspend functions. */

@Dao
interface LessonProgressDao {
    @Query("SELECT * FROM lesson_progress")
    fun all(): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress WHERE lessonId = :lessonId")
    fun watch(lessonId: String): Flow<LessonProgressEntity?>

    @Query("SELECT * FROM lesson_progress WHERE lessonId = :lessonId")
    suspend fun get(lessonId: String): LessonProgressEntity?

    @Upsert
    suspend fun put(progress: LessonProgressEntity)
}

@Dao
interface ItemProgressDao {
    @Query("SELECT * FROM item_progress WHERE lessonId = :lessonId")
    fun ofLesson(lessonId: String): Flow<List<ItemProgressEntity>>

    @Query("SELECT * FROM item_progress WHERE lessonId = :lessonId AND phase = :phase AND itemId = :itemId")
    suspend fun get(lessonId: String, phase: String, itemId: String): ItemProgressEntity?

    @Upsert
    suspend fun put(item: ItemProgressEntity)
}

@Dao
interface AttemptDao {
    @Insert
    suspend fun add(attempt: AttemptEntity): Long

    @Query("SELECT * FROM attempt WHERE lessonId = :lessonId ORDER BY at")
    fun ofLesson(lessonId: String): Flow<List<AttemptEntity>>
}

@Dao
interface DraftDao {
    @Query("SELECT code FROM draft WHERE lessonId = :lessonId AND phase = :phase")
    fun watch(lessonId: String, phase: String): Flow<String?>

    @Upsert
    suspend fun put(draft: DraftEntity)
}

@Dao
interface WarmupDao {
    @Query("SELECT * FROM warmup_result WHERE lessonId = :lessonId")
    suspend fun get(lessonId: String): WarmupResultEntity?

    @Upsert
    suspend fun put(result: WarmupResultEntity)
}

@Dao
interface LabSnippetDao {
    /** Newest first. */
    @Query("SELECT * FROM lab_snippet ORDER BY updatedAt DESC, id DESC")
    fun all(): Flow<List<LabSnippetEntity>>

    @Query("SELECT * FROM lab_snippet WHERE id = :id")
    suspend fun get(id: Long): LabSnippetEntity?

    @Query("SELECT * FROM lab_snippet ORDER BY updatedAt DESC, id DESC LIMIT 1")
    suspend fun newest(): LabSnippetEntity?

    @Insert
    suspend fun add(snippet: LabSnippetEntity): Long

    @Query("UPDATE lab_snippet SET title = :title WHERE id = :id")
    suspend fun rename(id: Long, title: String)

    @Query("UPDATE lab_snippet SET code = :code, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setCode(id: Long, code: String, updatedAt: Long)

    @Query("DELETE FROM lab_snippet WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface SettingDao {
    @Query("SELECT value FROM setting WHERE `key` = :key")
    fun watch(key: String): Flow<String?>

    @Upsert
    suspend fun put(setting: SettingEntity)
}
