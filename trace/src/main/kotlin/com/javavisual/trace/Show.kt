package com.javavisual.trace

/*
 * Display functions used by visualizers, by trace-table grading and by the test catalog.
 * Both are pure.
 */

/** Containers nested deeper than this are shown as `[...]`. */
private const val MAX_DEPTH = 3

/** The short text a value is shown as, for example `5`, `'a'`, `"hi"`, `[1, 2, 3]`, `Counter#3`. */
fun Value.show(heap: Map<HeapId, HeapObject>): String = showValue(this, heap, 0)

private fun showValue(value: Value, heap: Map<HeapId, HeapObject>, depth: Int): String = when (value) {
    is Value.Prim -> if (value.typeName == "char") "'" + escape(value.text, '\'') + "'" else value.text
    Value.Null -> "null"
    Value.Unset -> "?"
    Value.Undefined -> "undefined"
    is Value.Ref -> showObject(value.id, heap, depth)
}

private fun showObject(id: HeapId, heap: Map<HeapId, HeapObject>, depth: Int): String {
    val obj = heap[id] ?: return "?#${id.n}"
    fun inner(value: Value) = showValue(value, heap, depth + 1)
    fun list(values: List<Value>): String =
        if (depth >= MAX_DEPTH) "[...]" else values.joinToString(", ", "[", "]") { inner(it) }
    return when (obj) {
        is TextObj -> quote(obj.text)
        is BuilderObj -> quote(obj.text)
        is ArrayObj -> list(obj.elements)
        is SeqObj -> list(obj.elements)
        is BoxObj -> {
            val boxed = obj.value
            when {
                !obj.typeName.startsWith("Optional") -> if (boxed == null) "null" else inner(boxed)
                boxed == null -> "${obj.typeName}.empty"
                else -> "${obj.typeName}[${inner(boxed)}]"
            }
        }
        is MapObj -> when {
            obj.setLike -> list(obj.entries.map { it.key })
            depth >= MAX_DEPTH -> "{...}"
            else -> obj.entries.joinToString(", ", "{", "}") { entry(it.key, it.value, ::inner) }
        }
        is HashObj -> {
            val entries = obj.buckets.flatten()
            when {
                obj.setLike -> list(entries.map { it.key })
                depth >= MAX_DEPTH -> "{...}"
                else -> entries.joinToString(", ", "{", "}") { entry(it.key, it.value, ::inner) }
            }
        }
        is RecordObj -> "${obj.typeName}#${id.n}"
        is FuncObj -> "lambda#${id.n}"
        is PipeObj -> "Stream#${id.n}"
        is PromiseObj -> "Promise#${id.n}"
    }
}

private fun entry(key: Value, value: Value?, inner: (Value) -> String): String =
    inner(key) + "=" + (if (value == null) "null" else inner(value))

private fun quote(text: String): String = "\"" + escape(text, '"') + "\""

private fun escape(text: String, quoteChar: Char): String {
    val sb = StringBuilder(text.length + 2)
    for (c in text) {
        when (c) {
            '\n' -> sb.append("\\n")
            '\t' -> sb.append("\\t")
            '\\' -> sb.append("\\\\")
            quoteChar -> sb.append('\\').append(c)
            else -> sb.append(c)
        }
    }
    return sb.toString()
}

/** The one-word form of an event used by catalog checks, for example `Assign(i 5->6 ++)`. */
fun Event.brief(heap: Map<HeapId, HeapObject>): String = when (this) {
    Event.Start -> "Start"
    Event.End -> "End"
    Event.Finally -> "Finally"
    is Event.Declare -> "Declare(${loc.name}=${value.show(heap)})"
    is Event.Assign -> "Assign(${target(loc)} ${old.show(heap)}->${new.show(heap)} $op)"
    is Event.Condition -> "Condition($result)"
    is Event.Switch -> "Switch($target)"
    is Event.Jump -> {
        val word = if (kind == JumpKind.BREAK) "break" else "continue"
        if (label == null) "Jump($word)" else "Jump($word $label)"
    }
    is Event.Print -> "Print(${quote(text)})"
    is Event.Call -> "Call($name)"
    is Event.Return -> "Return(${value?.show(heap) ?: ""})"
    is Event.New -> "New($typeName)"
    is Event.Op -> "Op($name)"
    is Event.Hash -> "Hash($phase)"
    is Event.Pipe -> "Pipe($action)"
    is Event.Throw -> "Throw($typeName)"
    is Event.Catch -> "Catch($typeName)"
    is Event.Unwind -> "Unwind($name)"
    is Event.Async -> "Async($kind)"
}

private fun target(loc: Loc): String = when (loc) {
    is Loc.Local -> loc.name
    is Loc.Static -> loc.name
    is Loc.Field -> "." + loc.name
    is Loc.Element -> "[${loc.index}]"
}
