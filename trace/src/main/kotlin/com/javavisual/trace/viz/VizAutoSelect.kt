package com.javavisual.trace.viz

import com.javavisual.trace.ArrayObj
import com.javavisual.trace.BoxObj
import com.javavisual.trace.Event
import com.javavisual.trace.BuilderObj
import com.javavisual.trace.Frame
import com.javavisual.trace.HashObj
import com.javavisual.trace.HeapId
import com.javavisual.trace.HeapObject
import com.javavisual.trace.Loc
import com.javavisual.trace.LoopPart
import com.javavisual.trace.RecordObj
import com.javavisual.trace.Span
import com.javavisual.trace.Step
import com.javavisual.trace.TextObj
import com.javavisual.trace.Trace
import com.javavisual.trace.Value

/**
 * Picks the visualizers for a trace that no lesson describes: the Lab, and every replay of code
 * the learner wrote (VISUALIZERS section 17). Pure: the same trace always gives the same list.
 */
object VizAutoSelect {
    /** The result is cut to this many. */
    const val MAX_SPECS = 4

    private const val MAX_BOX_VARS = 2
    private const val MAX_TABLE_COLUMNS = 4

    /** The twelve rules, applied in order. */
    fun select(trace: Trace): List<VizSpec> {
        val facts = Facts(trace)
        val out = ArrayList<VizSpec>()
        if (facts.async) out.add(VizSpec.EventLoop) // 1
        if (facts.pipe) out.add(VizSpec.StreamPipeline) // 2
        if (facts.thrown) out.add(VizSpec.ExceptionUnwind) // 3
        facts.hashVariable?.let { out.add(VizSpec.HashBuckets(it)) } // 4
        if (facts.sameNameTwice) out.add(VizSpec.CallTree()) // 5
        if (facts.maxDepth >= 2) out.add(VizSpec.StackFrames) // 6
        if (facts.hasPlainRecord() || facts.identity) out.add(VizSpec.HeapGraph(showStrings = facts.identity)) // 7
        if (facts.boxes) { // 8
            out.add(VizSpec.IndexedBoxes(facts.boxVars.take(MAX_BOX_VARS), facts.pointers.toList()))
        }
        val pair = facts.busiestPair() // 9
        if (pair != null) out.add(VizSpec.CounterGrid(pair.first, pair.second))
        facts.digitNumber()?.let { out.add(facts.digitPeel(it)) } // 10
        if (pair == null) { // 11
            facts.longestLoop()?.let { line ->
                out.add(VizSpec.IterationTable(line, facts.assignedIn[line].orEmpty().take(MAX_TABLE_COLUMNS)))
            }
        }
        if (trace.stdout.indexOf('\n') in 0 until trace.stdout.lastIndex) out.add(VizSpec.CharGrid) // 12
        return out.take(MAX_SPECS)
    }

    /** Everything the rules ask about a trace, gathered in one pass over its steps. */
    private class Facts(private val trace: Trace) {
        var async = false
        var pipe = false
        var thrown = false
        var hashVariable: String? = null
        var sameNameTwice = false
        var maxDepth = 0

        /** Rule 7 (M34b): a `==` or `!=` between two variables that hold Strings or wrapper objects. */
        var identity = false

        /** Rule 8. */
        var boxes = false
        val boxVars = LinkedHashSet<String>()
        val pointers = LinkedHashSet<String>()

        /** Rule 11: for each loop line, the variables given a value inside that loop, in order. */
        val assignedIn = LinkedHashMap<Int, LinkedHashSet<String>>()

        private val records = LinkedHashMap<HeapId, String>()
        private val thrownIds = HashSet<HeapId>()
        private var hashSeen = false

        /** Rule 9: (outer line, inner line) to the number of steps inside the inner body. */
        private val pairSteps = LinkedHashMap<Pair<Int, Int>, Int>()

        /** Rule 11: for each loop line and run, the highest round that happened. */
        private val rounds = LinkedHashMap<Int, HashMap<Int, Int>>()

        /** Rule 10: names seen as `name % 10`, in order, and names divided by 10. */
        private val peeled = LinkedHashSet<String>()
        private val divided = HashSet<String>()

        /** Rule 10: `d = n % 10` seen as (d, n), and `rev = rev * 10 + d` seen as (rev, d), in order. */
        private val digitTakes = LinkedHashSet<Pair<String, String>>()
        private val digitJoins = LinkedHashSet<Pair<String, String>>()
        private val lines: SourceLines? =
            if ('%' in trace.source || '[' in trace.source || INDEXED_TEXT.containsMatchIn(trace.source) || SAME_OBJECT.containsMatchIn(trace.source)) SourceLines(trace.source) else null

        init {
            var lastHeap: Map<HeapId, HeapObject>? = null
            var lastHeapSize = -1
            for (step in trace.steps) {
                if (step.async != null) async = true
                event(step)
                maxDepth = maxOf(maxDepth, step.frames.size)
                // An object keeps its kind for life, so only a heap that grew can hold a new kind.
                if (step.heap !== lastHeap && step.heap.size != lastHeapSize) {
                    heap(step.heap)
                    lastHeap = step.heap
                    lastHeapSize = step.heap.size
                }
                val frame = step.frames.lastOrNull() ?: continue
                variables(step, frame)
                elements(step, frame)
                indexedText(step, frame)
                sameObject(step, frame)
                loops(step, frame)
            }
        }

        private fun event(step: Step) {
            when (val e = step.event) {
                is Event.Pipe -> pipe = true
                is Event.Throw -> {
                    thrown = true
                    thrownIds.add(e.error)
                }
                is Event.Catch -> thrownIds.add(e.error)
                is Event.Call -> {
                    val names = HashSet<String>()
                    if (step.frames.any { !names.add(it.name) }) sameNameTwice = true
                }
                is Event.Declare -> digits(step, e.loc.name, isAssign = false)
                is Event.Assign -> name(e.loc)?.let { digits(step, it, isAssign = true) }
                else -> {}
            }
        }

        private fun heap(heap: Map<HeapId, HeapObject>) {
            for (obj in heap.values) {
                when (obj) {
                    is HashObj -> hashSeen = true
                    is RecordObj -> records.getOrPut(obj.id) { obj.typeName }
                    else -> {}
                }
            }
        }

        /** Rules 4 and 8: what the variables of the executing frame and the statics point at. */
        private fun variables(step: Step, frame: Frame) {
            if (step.heap.isEmpty()) return
            for (scope in frame.scopes) {
                for (variable in scope.variables) refersTo(variable.name, variable.value, step.heap)
            }
            for (scope in step.statics) {
                for (variable in scope.variables) refersTo(variable.name, variable.value, step.heap)
            }
        }

        private fun refersTo(name: String, value: Value, heap: Map<HeapId, HeapObject>) {
            if (value !is Value.Ref) return
            when (heap[value.id]) {
                is HashObj -> if (hashVariable == null) hashVariable = name
                is ArrayObj -> {
                    boxes = true
                    boxVars.add(name)
                }
                // A StringBuilder changes in place: its characters are worth seeing (M34).
                is BuilderObj -> {
                    boxes = true
                    boxVars.add(name)
                }
                else -> {}
            }
        }

        /**
         * Rule 8 for text (M34): a String or StringBuilder that the step indexes, as in `word.charAt(i)`, `sb.setCharAt(i, c)` or
         * `s.substring(i, j)`: it is drawn as boxes, with the `int` variables that are the indexes as pointers. A String that is
         * only printed or joined is not.
         */
        private fun indexedText(step: Step, frame: Frame) {
            val text = lines?.text(step.span) ?: return
            if ('(' !in text || step.heap.isEmpty()) return
            for (match in INDEXED_TEXT.findAll(text)) {
                val receiver = lookup(frame, match.groupValues[1]) ?: continue
                val obj = step.heap[(receiver as? Value.Ref)?.id]
                if (obj !is TextObj && obj !is BuilderObj) continue
                boxes = true
                boxVars.add(match.groupValues[1])
                for (arg in match.groupValues.drop(3).filter { it.isNotEmpty() }) {
                    val value = lookup(frame, arg)
                    if (value is Value.Prim && value.typeName == "int") pointers.add(arg)
                }
            }
        }

        /**
         * Rule 7 (M34b): `a == b` or `a != b` where both names are variables of the executing frame that hold a String or a wrapper
         * object. Whether they are one object is the question the heap graph with `showStrings` answers. `a == b.intern()` is not read
         * as `a == b`, and two `int`s are not objects.
         */
        private fun sameObject(step: Step, frame: Frame) {
            if (identity || step.heap.isEmpty()) return
            val text = lines?.text(step.span) ?: return
            if ("==" !in text && "!=" !in text) return
            for (match in SAME_OBJECT.findAll(text)) {
                val left = step.heap[(lookup(frame, match.groupValues[1]) as? Value.Ref)?.id]
                val right = step.heap[(lookup(frame, match.groupValues[2]) as? Value.Ref)?.id]
                if (isStringOrWrapper(left) && isStringOrWrapper(right)) {
                    identity = true
                    return
                }
            }
        }

        private fun isStringOrWrapper(obj: HeapObject?): Boolean = obj is TextObj || (obj is BoxObj && !obj.typeName.startsWith("Optional"))

        private fun lookup(frame: Frame, name: String): Value? {
            for (scope in frame.scopes.asReversed()) scope.variables.lastOrNull { it.name == name }?.let { return it.value }
            return null
        }

        /**
         * Rule 8: elements read or written, the variables that hold their object, and the indexes used. An `int` variable is a
         * pointer only when its name stands in the subscript of the step's own source line (`a[i]`, `g[r][c]`, `a[j + 1]`): a
         * variable that merely holds the same number (`sum` beside `g[0][0]`) is not one.
         */
        private fun elements(step: Step, frame: Frame) {
            val written = (step.event as? Event.Assign)?.loc as? Loc.Element
            if (written == null && step.reads.none { it is Loc.Element }) return
            boxes = true
            val used = ArrayList<Loc.Element>()
            written?.let { used.add(it) }
            for (read in step.reads) if (read is Loc.Element) used.add(read)
            val indexNames = lines?.text(step.span)?.let { IndexUse.scan(it).used }.orEmpty()
            for (scope in frame.scopes) {
                for (variable in scope.variables) {
                    val value = variable.value
                    if (value is Value.Ref && used.any { it.obj == value.id }) boxVars.add(variable.name)
                    if (value is Value.Prim && value.typeName == "int" && variable.name in indexNames) pointers.add(variable.name)
                }
            }
        }

        /** Rules 9 and 11: which loops the executing frame is in, and what is assigned in them. */
        private fun loops(step: Step, frame: Frame) {
            val loops = frame.loops
            if (loops.isEmpty()) return
            val assigned = when (val e = step.event) {
                is Event.Declare -> e.loc.name.takeIf { e.value != Value.Unset }
                is Event.Assign -> name(e.loc)
                else -> null
            }
            for ((i, pos) in loops.withIndex()) {
                val names = assignedIn.getOrPut(pos.loopLine) { LinkedHashSet() }
                if (assigned != null) names.add(assigned)
                val happened = pos.part == LoopPart.BODY ||
                    (pos.part == LoopPart.CONDITION && (step.event as? Event.Condition)?.result == true)
                val runs = rounds.getOrPut(pos.loopLine) { HashMap() }
                if (happened) runs[pos.run] = maxOf(runs[pos.run] ?: 0, pos.iteration) else runs.getOrPut(pos.run) { 0 }
                for (j in i + 1 until loops.size) {
                    val pair = pos.loopLine to loops[j].loopLine
                    val inBody = if (loops[j].part == LoopPart.BODY) 1 else 0
                    pairSteps[pair] = (pairSteps[pair] ?: 0) + inBody
                }
            }
        }

        /** Rule 10: `% 10` on a variable in what this step ran, and that variable divided by 10. */
        private fun digits(step: Step, target: String, isAssign: Boolean) {
            val text = lines?.text(step.span) ?: return
            if ('%' in text) {
                for (match in MOD_TEN.findAll(text)) peeled.add(match.groupValues[1])
                TAKE_DIGIT.matchEntire(text)?.let { if (it.groupValues[1] == target) digitTakes.add(target to it.groupValues[2]) }
            }
            if ('*' in text) {
                JOIN_DIGIT.matchEntire(text)?.let {
                    if (it.groupValues[1] == target && it.groupValues[2] == target) digitJoins.add(target to it.groupValues[3])
                }
            }
            if (!isAssign || '/' !in text) return
            val shortForm = DIVIDE_ASSIGN.matchEntire(text)
            val longForm = ASSIGN_DIVIDED.matchEntire(text)
            if (shortForm != null && shortForm.groupValues[1] == target) divided.add(target)
            if (longForm != null && longForm.groupValues[1] == target && longForm.groupValues[2] == target) divided.add(target)
        }

        /** Rule 7: an object of a class the program wrote. Exceptions and iterators are not that. */
        fun hasPlainRecord(): Boolean = records.any { (id, type) ->
            id !in thrownIds && !type.endsWith("Exception") && !type.endsWith("Error") && type != "Throwable" && !type.endsWith("Iterator")
        }

        /** Rule 9: the pair of nested loops with the most steps inside the inner body; the first one wins a tie. */
        fun busiestPair(): Pair<Int, Int>? = pairSteps.entries.maxByOrNull { it.value }?.key

        fun digitNumber(): String? = peeled.firstOrNull { it in divided }

        /**
         * Rule 10: the number, with the variable that takes its last digit (`d = n % 10`) and the
         * one that gathers digits (`rev = rev * 10 + d`), when the program has them.
         */
        fun digitPeel(number: String): VizSpec.DigitPeel {
            val digit = digitTakes.firstOrNull { it.second == number }?.first
            val result = digit?.let { d -> digitJoins.firstOrNull { it.second == d }?.first }
            return VizSpec.DigitPeel(number, digit, result)
        }

        /** Rule 11: the loop with the most rounds, all its runs together; the first one wins a tie. */
        fun longestLoop(): Int? = rounds.entries.maxByOrNull { it.value.values.sum() }?.key

        private fun name(loc: Loc): String? = when (loc) {
            is Loc.Local -> loc.name
            is Loc.Static -> loc.name
            else -> null
        }
    }

    private const val NAME = """[A-Za-z_$][\w$]*"""

    /** `word.charAt(i)`, `sb.setCharAt(i, c)`, `sb.deleteCharAt(i)`, `s.substring(i, j)`, `sb.insert(i, x)`: the text, the method, then up to two names. */
    private val INDEXED_TEXT = Regex("""($NAME)\s*\.\s*(charAt|setCharAt|deleteCharAt|substring|insert)\s*\(\s*($NAME)\s*(?:,\s*($NAME)\s*)?[,)]""")

    /** `a == b` or `a != b` between two plain names: not `a.size() == b`, not `a == b.intern()`, not `a == b[0]`. */
    private val SAME_OBJECT = Regex("""(?<![\w$.\])])($NAME)\s*[=!]=\s*($NAME)(?![\w$.(\[])""")

    /** `n % 10`, but not `n % 100` and not `n % 10.5`. */
    private val MOD_TEN = Regex("""($NAME)\s*%\s*10(?![\w.])""")

    /** `d = n % 10`, with or without a type in front (`int d = n % 10`). */
    private val TAKE_DIGIT = Regex("""\s*(?:\w+\s+)?($NAME)\s*=\s*($NAME)\s*%\s*10\s*""")

    /** `rev = rev * 10 + d` */
    private val JOIN_DIGIT = Regex("""\s*(?:\w+\s+)?($NAME)\s*=\s*($NAME)\s*\*\s*10\s*\+\s*($NAME)\s*""")

    /** `n /= 10` */
    private val DIVIDE_ASSIGN = Regex("""\s*($NAME)\s*/=\s*10\s*""")

    /** `n = n / 10` */
    private val ASSIGN_DIVIDED = Regex("""\s*($NAME)\s*=\s*($NAME)\s*/\s*10\s*""")

    /** Finds the text of a piece of source from its span. A line ends at `\n`, `\r\n` or a lone `\r`. */
    private class SourceLines(private val source: String) {
        private val starts: IntArray

        init {
            val found = ArrayList<Int>()
            found.add(0)
            for (i in source.indices) {
                val c = source[i]
                if (c == '\n' || (c == '\r' && !(i + 1 < source.length && source[i + 1] == '\n'))) found.add(i + 1)
            }
            starts = found.toIntArray()
        }

        fun text(span: Span): String {
            val from = offset(span.startLine, span.startCol)
            val to = offset(span.endLine, span.endCol)
            return if (from < to) source.substring(from, to) else ""
        }

        private fun offset(line: Int, col: Int): Int =
            (starts[(line - 1).coerceIn(0, starts.lastIndex)] + col - 1).coerceIn(0, source.length)
    }
}
