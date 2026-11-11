package com.javavisual.trace

class RuntimeRegistry(runtimes: List<LanguageRuntime>) {
    private val byLanguage: Map<LanguageId, LanguageRuntime> = runtimes.associateBy { it.language }

    /** Throws if missing: that is a programming error. */
    fun get(language: LanguageId): LanguageRuntime =
        byLanguage[language] ?: error("No runtime registered for language '${language.id}'")

    fun has(language: LanguageId): Boolean = language in byLanguage
}
