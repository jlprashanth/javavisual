package com.javavisual.app.data.repo

import com.javavisual.app.data.db.AppDatabase
import com.javavisual.app.data.db.LabSnippetDao
import com.javavisual.app.data.db.LabSnippetEntity
import com.javavisual.trace.LanguageId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The programs the learner keeps in the Lab. */
class LabRepository internal constructor(
    private val snippets: LabSnippetDao,
    private val now: () -> Long = System::currentTimeMillis,
) {
    constructor(db: AppDatabase) : this(db.labSnippetDao())

    /** Every snippet of [language], the one changed last first. */
    fun list(language: LanguageId): Flow<List<LabSnippetEntity>> =
        snippets.all().map { all -> all.filter { it.language == language.id } }

    suspend fun load(id: Long): LabSnippetEntity? = snippets.get(id)

    /** The snippet that was changed last, in any language. Null when there is none. */
    suspend fun newest(): LabSnippetEntity? = snippets.newest()

    /**
     * Stores [code]. With no [id] a new snippet is made and its id returned; it is named by
     * [title], which is given the new id (`Snippet 3`).
     */
    suspend fun save(id: Long?, language: LanguageId, code: String, title: (id: Long) -> String): Long {
        if (id != null && snippets.get(id) != null) {
            snippets.setCode(id, code, now())
            return id
        }
        val made = snippets.add(LabSnippetEntity(title = "", language = language.id, code = code, updatedAt = now()))
        snippets.rename(made, title(made))
        return made
    }

    suspend fun delete(id: Long) = snippets.delete(id)
}
