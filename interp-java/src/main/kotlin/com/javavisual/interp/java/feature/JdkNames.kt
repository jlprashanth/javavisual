package com.javavisual.interp.java.feature

/**
 * Names taken once from the real JDK (by `JdkNamesGenerator` in the test sources). They tell a
 * real JDK class or member that JavaVisual does not model from a typo.
 */
internal object JdkNames {
    /** Simple names of the public top-level classes of the common `java.*` packages. */
    val classes: Set<String> by lazy { load("/jdk-classes.txt") }

    /** `Type.member` for every public member of every modelled class. */
    val members: Set<String> by lazy { load("/jdk-members.txt") }

    private fun load(resource: String): Set<String> {
        val stream = JdkNames::class.java.getResourceAsStream(resource) ?: return emptySet()
        return stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toHashSet()
        }
    }
}
