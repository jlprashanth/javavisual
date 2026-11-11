package com.javavisual.trace.viz

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Which visualizer to show and how. Serialized with the class discriminator "type". */
@Serializable
sealed interface VizSpec {
    @Serializable
    @SerialName("iterationTable")
    data class IterationTable(val loopLine: Int, val columns: List<String>) : VizSpec

    @Serializable
    @SerialName("counterGrid")
    data class CounterGrid(
        val outerLine: Int,
        val innerLine: Int,
        val outerVar: String? = null,
        val innerVar: String? = null,
    ) : VizSpec

    @Serializable
    @SerialName("charGrid")
    data object CharGrid : VizSpec

    @Serializable
    @SerialName("digitPeel")
    data class DigitPeel(val numberVar: String, val digitVar: String? = null, val resultVar: String? = null) : VizSpec

    @Serializable
    @SerialName("stackFrames")
    data object StackFrames : VizSpec

    @Serializable
    @SerialName("callTree")
    data class CallTree(val function: String? = null) : VizSpec

    @Serializable
    @SerialName("indexedBoxes")
    data class IndexedBoxes(val vars: List<String>, val pointers: List<String> = emptyList()) : VizSpec

    @Serializable
    @SerialName("heapGraph")
    data class HeapGraph(val showStrings: Boolean = false) : VizSpec

    @Serializable
    @SerialName("hashBuckets")
    data class HashBuckets(val variable: String) : VizSpec

    @Serializable
    @SerialName("exceptionUnwind")
    data object ExceptionUnwind : VizSpec

    @Serializable
    @SerialName("streamPipeline")
    data object StreamPipeline : VizSpec

    @Serializable
    @SerialName("eventLoop")
    data object EventLoop : VizSpec
}
