package com.javavisual.interp.java.narrate

import com.javavisual.interp.java.lib.Format

/**
 * A calculation as the narration tells it: the source text, the same text with the values
 * filled in, and the result. For example `a + b`, `3 + 4`, `7`.
 */
internal class Calc(val text: String, val evaluated: String, val result: String)

/**
 * The first sentence of a narration, the one that explains a value or a condition.
 *
 * [working] holds longer forms that show the working step by step (`25 + 2 * 4 = 25 + 8 = 33`),
 * best first. Each is used only when the whole line stays within [Narrator.WORKING_MAX]; when
 * none fits, [plain] is used as before.
 */
internal class Explain(val plain: String, val working: List<String> = emptyList())

/**
 * The one line that explains each step (INTERPRETER_SPEC section 5). Pure text in, text out:
 * every value arrives already in display form (`5`, `'a'`, `"hi"`).
 */
internal object Narrator {
    const val MAX_LENGTH = 110

    /**
     * The longest line that shows the working of a calculation step by step (N34 of
     * INTERPRETER_SPEC section 5). Lines this long were measured to fit in the two lines of
     * the narration bar on the Pixel 6 (M18).
     */
    const val WORKING_MAX = 100

    /** Values longer than this are cut short so one long string cannot push the line over the limit. */
    private const val MAX_VALUE = 34

    /** A sentence that shows one value only has room for a longer one. */
    private const val MAX_SINGLE_VALUE = 60
    private const val MAX_PRINTED = 70

    /** Room for one argument in `Call add with a = 3, b = 4.` */
    private const val MAX_PARAM = 20

    // ---- N01, N31 ----

    fun start(): String = "The program starts in main."

    fun end(): String = "main is finished. The program ends."

    // ---- Explaining an expression (first sentence of N03, N05, N10, N15) ----

    /** `a + b is 3 + 4 = 7.` */
    fun calc(c: Calc): String {
        val result = clip(c.result)
        return if (c.evaluated == c.text || c.evaluated == c.result) "${c.text} is $result." else "${c.text} is ${c.evaluated} = $result."
    }

    /** `marks >= 50 is 75 >= 50: true.` */
    fun test(c: Calc): String {
        return if (c.evaluated == c.text || c.evaluated == c.result) "${c.text} is ${c.result}." else "${c.text} is ${c.evaluated}: ${c.result}."
    }

    /**
     * The working of a calculation, one operator at a time: [steps] are the expression after
     * each step, the first with the values filled in. Best first: with the source text in front
     * (`25 + (kg - 10) * 4 is 25 + (12 - 10) * 4 = 25 + 2 * 4 = 25 + 8 = 33.`), then without it.
     * [test] ends a condition with `: true` as N10 does.
     */
    fun working(text: String, steps: List<String>, result: String, test: Boolean): List<String> {
        val end = if (test) ": $result." else " = $result."
        val chain = steps.joinToString(" = ") + end
        return if (steps.first() == text) listOf(chain) else listOf("$text is $chain", chain)
    }

    /**
     * `==` or `!=` between two objects compares which objects they are, not what they hold:
     * `x == y is true: x and y are the same Integer object.` [className] is null when the two
     * sides are of different classes. [names] are the two sides when both are plain names.
     */
    fun identity(text: String, result: Boolean, same: Boolean, className: String?, names: Pair<String, String>?): String {
        val sides = if (names != null) "${names.first} and ${names.second}" else "the two sides"
        val kind = className?.let { "$it " }.orEmpty()
        val what = if (same) "are the same ${kind}object" else "are two different ${kind}objects"
        return "$text is $result: $sides $what."
    }

    /** A condition that is just `true` or `false`, as in `while (true)`. */
    fun constantTest(result: Boolean): String = "The condition is always $result."

    /** N15. [leftResult] is what the left side gave: false for `&&`, true for `||`. */
    fun shortCircuit(leftText: String, op: String, leftResult: Boolean): String {
        // `false && ...`: "false is false" would say nothing.
        val left = if (leftText == leftResult.toString()) "The left side" else leftText
        return "$left is $leftResult, so the right side of $op is skipped. The result is $leftResult."
    }

    // ---- N02 to N04 ----

    fun declare(name: String, value: String, explain: Explain? = null): String =
        fitExplained(explain, "New variable $name holds ${clip(value, MAX_SINGLE_VALUE)}.")

    fun declareUnset(name: String): String = "New variable $name has no value yet."

    // ---- N05 to N09 ----

    /** [old] is null when the variable had no value yet. */
    fun assign(name: String, old: String?, new: String, explain: Explain? = null): String =
        fitExplained(explain, change(name, old, new))

    /** `sum += i adds 3. sum changes from 3 to 6.` [text] is the whole statement without the semicolon. */
    fun compound(text: String, op: String, operand: String, name: String, old: String, new: String): String {
        val what = when (op) {
            "+=" -> "adds ${clip(operand)}"
            "-=" -> "subtracts ${clip(operand)}"
            "*=" -> "multiplies by ${clip(operand)}"
            "/=" -> "divides by ${clip(operand)}"
            "%=" -> "keeps the remainder after dividing by ${clip(operand)}"
            else -> null
        }
        return fit(what?.let { "$text $it." }, change(name, old, new))
    }

    /** `i++ adds 1. i changes from 2 to 3.` */
    fun incDecStatement(text: String, op: String, name: String, old: String, new: String): String =
        fit("$text ${if (op == "++") "adds" else "subtracts"} 1.", change(name, old, new))

    /** `i++ gives the old value 5, then i becomes 6.` */
    fun postfixInside(text: String, name: String, old: String, new: String): String =
        fit(null, "$text gives the old value $old, then $name becomes $new.")

    /** `++i makes i 7 first, then gives 7.` */
    fun prefixInside(text: String, name: String, new: String): String =
        fit(null, "$text makes $name $new first, then gives $new.")

    /** An assignment in the middle of an expression: `i = 5 stores 5 in i, then gives 5.` */
    fun assignInside(text: String, name: String, new: String): String {
        val value = clip(new)
        val whole = "$text stores $value in $name, then gives $value."
        return fit(null, if (whole.length <= MAX_LENGTH) whole else "$name becomes $value, and that is the value used.")
    }

    private fun change(name: String, old: String?, new: String): String =
        if (old == null) "$name gets its first value, ${clip(new, MAX_SINGLE_VALUE)}." else "$name changes from ${clip(old)} to ${clip(new)}."

    // ---- N10 to N14 ----

    /** [explain] is [test] or [shortCircuit] for the condition. */
    fun ifCondition(explain: Explain, result: Boolean, hasElse: Boolean): String = fitExplained(
        explain,
        when {
            result -> "Go into the if block."
            hasElse -> "Go to the else part."
            else -> "Skip the if block."
        },
    )

    /** [round] is the number of the round that starts when the check is true. */
    fun loopCondition(explain: Explain, result: Boolean, round: Int): String =
        fitExplained(explain, if (result) "Run the loop body (round $round)." else "The loop ends.")

    // ---- N16 to N18 ----

    /** [target] is `case 2`, `default`, or null when nothing matches and there is no default. */
    fun switchJump(text: String, value: String, target: String?): String = when {
        target == null -> fit(null, "No case matches ${clip(value)}. Skip the switch.")
        target == "default" -> fit(null, "No case matches ${clip(value)}. Jump to default.")
        else -> fit("$text is ${clip(value)}.", "Jump to ${clip(target, MAX_SINGLE_VALUE)}.")
    }

    /** N17: put in front of the narration of the first step after falling into the next label. */
    fun fallthrough(label: String): String = "No break, so execution falls into ${clip(label, MAX_SINGLE_VALUE)}. "

    fun withPrefix(prefix: String?, narration: String): String =
        if (prefix != null && prefix.length + narration.length <= MAX_LENGTH) prefix + narration else narration

    /** [loops] is how many loops a labeled break leaves. */
    fun breakJump(label: String?, inSwitch: Boolean, loops: Int = 1): String = when {
        label == null -> if (inSwitch) "break leaves the switch." else "break leaves the loop."
        loops == 2 -> "break $label leaves both loops."
        loops > 2 -> "break $label leaves all $loops loops."
        else -> "break $label leaves the loop."
    }

    fun continueJump(label: String?): String =
        if (label == null) "continue skips to the next round." else "continue $label skips to the next round of the $label loop."

    // ---- N19, N20 ----

    /** [text] is what was printed, without the line end. */
    fun print(text: String, newline: Boolean, explain: Explain? = null): String = when {
        !newline -> fitExplained(explain, "Print ${quoted(text)} and stay on the same line.")
        text.isEmpty() -> "End the line."
        else -> fitExplained(explain, "Print ${quoted(text)} and end the line.")
    }

    // ---- N21, N22 ----

    /** N21: `Call square with x = 3. A new frame goes on the stack.` [params] are the names with the values they got, in display form. */
    fun call(name: String, params: List<Pair<String, String>>): String {
        val with = if (params.isEmpty()) "" else " with " + params.joinToString(", ") { (n, v) -> "$n = ${clip(v, MAX_PARAM)}" }
        return fit("Call $name$with.", "A new frame goes on the stack.")
    }

    /**
     * N22: what a method gives back. [value] is null for a `void` method, which just ends.
     * [caller] is null for `main`. [explain] is the working of the returned expression, as it is for N03.
     * With [finallyAhead] a `finally` of this frame still runs, so the frame does not leave yet.
     */
    fun returns(name: String, caller: String?, value: String?, explain: Explain? = null, finallyAhead: Boolean = false): String = when {
        caller == null -> if (finallyAhead) "return leaves $name. finally runs first." else "return leaves $name. The program ends."
        value == null -> if (finallyAhead) "$name returns to $caller. finally runs first." else "$name is finished. Back to $caller."
        else -> fitExplained(explain, "$name returns ${clip(value, MAX_SINGLE_VALUE)} to $caller. " + if (finallyAhead) "finally runs first." else "Its frame is removed.")
    }

    /** The call that would need one frame more than the stack has room for. */
    fun stackFull(frames: Int): String =
        fit("The call stack is full: it holds $frames frames.", "Java throws StackOverflowError.")

    // ---- N26, N27 ----

    /** `10 / 0 is not allowed. Java throws ArithmeticException.` */
    fun throwNotAllowed(evaluated: String, typeName: String): String =
        fit("$evaluated is not allowed.", "Java throws $typeName.")

    /** A throw with its own reason: `cmd is null, so switch cannot use it. Java throws NullPointerException.` */
    fun throwBecause(reason: String, typeName: String): String = fit("$reason.", "Java throws $typeName.")

    /** `throw`: `Java throws IllegalArgumentException with the message "age must be >= 0".` */
    fun thrown(typeName: String, message: String?): String =
        fit(null, if (message == null) "Java throws $typeName." else "Java throws $typeName with the message ${quoted(message)}.")

    /** N28: `catch (ArithmeticException e) matches. Execution continues here.` [header] is what stands in the parentheses. */
    fun caught(header: String): String = fit(null, "catch ($header) matches. Execution continues here.")

    /** N28 */
    fun finallyRuns(): String = "finally always runs."

    fun unwind(frameName: String): String = "$frameName has no matching catch. Its frame is thrown away."

    fun uncaught(typeName: String): String = "Nobody caught $typeName. The program stops."

    // ---- Objects (J8a) ----

    /** N23: `Create a new Counter object on the heap.` */
    fun created(className: String): String = fit(null, "Create a new ${clip(className)} object on the heap.")

    // ---- Arrays (J6) ----

    /** `a[3] is not allowed: a has 3 elements, numbered 0 to 2. Java throws ArrayIndexOutOfBoundsException.` */
    fun outOfBounds(place: String, array: String, length: Int): String {
        val range = when (length) {
            0 -> "${clip(array)} has no elements"
            1 -> "${clip(array)} has 1 element, numbered 0"
            else -> "${clip(array)} has $length elements, numbered 0 to ${length - 1}"
        }
        return fit("${clip(place)} is not allowed: $range.", "Java throws ArrayIndexOutOfBoundsException.")
    }

    /** `Arrays.sort(a) puts the elements in order: [1, 2, 3].` */
    fun arraySorted(call: String, shown: String): String =
        fit(null, "${clip(call, MAX_SINGLE_VALUE)} puts the elements in order: ${clip(shown, MAX_SINGLE_VALUE)}.")

    /** `Arrays.fill(a, 7) gives every element the value 7: [7, 7, 7].` */
    fun arrayFilled(call: String, value: String, shown: String): String =
        fit(null, "${clip(call, MAX_SINGLE_VALUE)} gives every element the value ${clip(value)}: ${clip(shown, MAX_SINGLE_VALUE)}.")

    // ---- Strings and builders (J7) ----

    /**
     * A call that changes a StringBuilder: `sb.append("d") adds "d" at the end. sb is now "abcd".` [call] is the call with its
     * values filled in, [args] the arguments as shown, [name] what the builder is called, [now] its text after the change.
     */
    fun builderChanged(method: String, call: String, args: List<String>, name: String, now: String): String {
        val first = args.getOrNull(0).orEmpty()
        val what = when (method) {
            "append" -> "adds ${clip(first)} at the end."
            "insert" -> "puts ${clip(args.getOrNull(1).orEmpty())} at index $first."
            "reverse" -> "turns the text around."
            "deleteCharAt" -> "removes the character at index $first."
            "delete" -> "removes the characters from index $first up to ${args.getOrNull(1).orEmpty()}."
            "replace" -> "puts ${clip(args.getOrNull(2).orEmpty())} in place of index $first up to ${args.getOrNull(1).orEmpty()}."
            "setCharAt" -> "puts ${args.getOrNull(1).orEmpty()} at index $first."
            "setLength" -> "cuts or pads the text to $first characters."
            else -> "changes the text."
        }
        return fit("${clip(call, MAX_SINGLE_VALUE)} $what", "$name is now ${clip(now, MAX_SINGLE_VALUE)}.")
    }

    /**
     * A call on a String or StringBuilder that is a whole statement, so its value is thrown away:
     * `s.toUpperCase() makes the new String "JAVA" and throws it away. s is still "java".`
     */
    fun discarded(call: String, gave: String, isNewText: Boolean, receiver: String?, receiverShown: String): String {
        val first = if (isNewText) "${clip(call, MAX_SINGLE_VALUE)} makes the new String ${clip(gave)} and throws it away." else "${clip(call, MAX_SINGLE_VALUE)} gives ${clip(gave)} and nothing keeps it."
        val effect = if (receiver != null) "$receiver is still ${clip(receiverShown, MAX_SINGLE_VALUE)}." else "The text it was called on is unchanged."
        return fit(first, effect)
    }

    // ---- Collections (J9a) ----

    /** `list has another value.` */
    fun forEachMore(collection: String): String = "${clip(collection)} has another value."

    /** `list has no more values.` */
    fun forEachNoMore(collection: String): String = "${clip(collection)} has no more values."

    /** `New variable x holds 4, the next value of list.` */
    fun forEachDeclareNext(name: String, value: String, collection: String): String =
        fit(null, "New variable $name holds ${clip(value, MAX_SINGLE_VALUE)}, the next value of ${clip(collection)}.")

    /**
     * A call that changes a collection or an iterator (rule 4.6): `list.add(10) adds 10 at the end. list is now [10].`
     * [call] has the argument values filled in, [args] and [result] are shown as values are (`null` result: the method gives nothing),
     * [name] is what the collection is called, [now] its content after the change, [owner] its class. [hash] says what a table did.
     */
    fun collChanged(
        method: String,
        call: String,
        args: List<String>,
        result: String?,
        name: String,
        now: String,
        owner: String,
        hash: com.javavisual.trace.HashInfo?,
        isStatic: Boolean = false,
    ): String {
        val first = args.getOrNull(0).orEmpty()
        val second = args.getOrNull(1).orEmpty()
        val got = result.orEmpty()
        val isSet = owner == "HashSet" || owner == "Set" || owner == "LinkedHashSet" || owner == "TreeSet"
        val isMap = owner == "HashMap" || owner == "Map" || owner == "LinkedHashMap" || owner == "TreeMap"
        val isPriority = owner == "PriorityQueue"
        val isStack = owner == "Stack"
        val isQueueLike = owner == "ArrayDeque" || owner == "Deque" || owner == "Queue" || owner == "LinkedList"
        val isIterator = owner == "Iterator"
        val empty = got == "null"
        val what = when {
            isIterator && method == "next" -> "gives $got. The iterator moves on."
            isIterator && method == "remove" -> "removes the value that next() gave last."
            owner == "Map.Entry" -> "puts $first in the entry. It held $got."
            isStatic && method == "sort" -> "puts the values in order."
            isStatic && method == "reverse" -> "turns the order around."
            isStatic && method == "swap" -> "swaps box $second and box ${args.getOrNull(2).orEmpty()}."
            method == "clear" -> "removes everything."
            method == "addAll" -> "adds every value of $first."
            method == "putAll" -> "adds every pair of $first."
            isMap && method == "put" -> if (hash?.replaced == true) "gives key $first the value $second. It held $got." else "adds key $first with value $second."
            isMap && method == "putIfAbsent" -> if (hash?.replaced == true && got != "null") "finds key $first (value $got), so nothing changes." else "adds key $first with value $second."
            isMap && method == "remove" -> if (empty) "$first is not a key, so nothing changes." else "removes key $first. Its value was $got."
            isSet && method == "add" -> if (got == "true") "adds $first. The set did not have it." else "finds $first already in the set, so nothing changes."
            isSet && method == "remove" -> if (got == "true") "removes $first from the set." else "$first is not in the set, so nothing changes."
            method == "add" && args.size == 2 -> "puts $second in box $first. The values after it move one box right."
            isStatic && method == "sort" || method == "sort" -> "puts the values in order."
            isPriority && (method == "add" || method == "offer") -> "adds $first. The smallest value is kept at the front."
            isPriority && (method == "poll" || method == "remove" && args.isEmpty()) ->
                if (empty) "finds nothing in the queue, so it gives null." else "takes $got, the smallest value."
            method == "pollFirst" && isSet -> if (empty) "finds nothing in the set, so it gives null." else "takes $got, the smallest value."
            method == "pollLast" && isSet -> if (empty) "finds nothing in the set, so it gives null." else "takes $got, the biggest value."
            method == "add" || method == "offer" || method == "addLast" || method == "offerLast" ->
                if (isQueueLike && !isStack) "puts $first at the back." else "adds $first at the end."
            method == "push" -> if (isStack) "puts $first on top." else "puts $first at the front."
            method == "addFirst" || method == "offerFirst" -> "puts $first at the front."
            method == "pop" && isStack -> "takes $got off the top."
            method == "pop" || method == "poll" || method == "pollFirst" || method == "removeFirst" || (method == "remove" && args.isEmpty()) ->
                if (empty) "finds nothing at the front, so it gives null." else "takes $got from the front."
            method == "pollLast" || method == "removeLast" -> if (empty) "finds nothing at the back, so it gives null." else "takes $got from the back."
            method == "set" -> "puts $second in box $first, in place of $got."
            method == "remove" && (got == "true" || got == "false") ->
                if (got == "true") "removes $first, the first one it finds." else "does not find $first, so nothing changes."
            method == "remove" -> "removes box $first, which held $got. The values after it move one box left."
            else -> "changes it."
        }
        val effect = when {
            isIterator -> "The iterator has moved on."
            owner == "Map.Entry" -> "The map changes too."
            else -> "$name is now ${clip(now, MAX_SINGLE_VALUE)}."
        }
        return fit("${clip(call, MAX_SINGLE_VALUE)} $what", effect)
    }

    // ---- Hash steps (rule 4.9) ----

    // ---- Streams (J11b) ----

    /**
     * N30: one value at one stage of a stream (rule 4.10). [stage] is the name of the method (`filter`, `map`, `toList`); [input] and
     * [output] are shown as values are (`output` only for a stage that sends on something new).
     */
    fun pipe(action: com.javavisual.trace.PipeAction, stage: String, input: String, output: String?): String {
        val v = clip(input, MAX_VALUE)
        val w = clip(output.orEmpty(), MAX_VALUE)
        return when (action) {
            com.javavisual.trace.PipeAction.PASS -> when (stage) {
                "skip" -> "$v is past the values skip drops, so it goes on."
                "distinct" -> "$v is new, so distinct lets it through."
                "peek" -> "peek looks at $v and sends it on."
                else -> "$v passes $stage."
            }
            com.javavisual.trace.PipeAction.DROP -> when (stage) {
                "limit" -> "limit has all it asked for, so $v is dropped."
                "skip" -> "$v is one of the values skip drops."
                "distinct" -> "$v came before, so distinct drops it."
                else -> "$v is dropped by $stage."
            }
            com.javavisual.trace.PipeAction.MAP -> if (stage == "boxed") "boxed puts $v in an Integer box." else "$stage turns $v into $w."
            com.javavisual.trace.PipeAction.HOLD -> "$stage holds $v until the source is empty."
            com.javavisual.trace.PipeAction.COLLECT -> when (stage) {
                "forEach" -> "$v reaches forEach."
                "count" -> "count counts $v."
                "sum" -> "sum adds $v."
                "average" -> "average adds $v."
                "reduce" -> "$v goes into reduce."
                "max", "min" -> "$stage looks at $v."
                "anyMatch", "allMatch", "noneMatch" -> "$stage checks $v."
                "findFirst", "findAny" -> "$stage takes $v."
                else -> "$v is collected."
            }
            com.javavisual.trace.PipeAction.STOP -> "$stage stops the stream. $v and the values after it never start."
        }
    }

    /** `The hash of "Aa" is 2112.` */
    fun hashOf(key: String, hash: Int): String = "The hash of ${clip(key, MAX_SINGLE_VALUE)} is $hash."

    /** `2112 & 15 is 0: it belongs in bucket 0.` */
    fun hashIndex(hash: Int, buckets: Int, bucket: Int): String = "$hash & ${buckets - 1} is $bucket: it belongs in bucket $bucket."

    /** One key of the chain is looked at. */
    fun hashCompare(bucket: Int, other: String, key: String, same: Boolean): String =
        fit("Bucket $bucket holds ${clip(other, MAX_SINGLE_VALUE)}.", if (same) "It is the same key as ${clip(key, MAX_SINGLE_VALUE)}." else "It is not ${clip(key, MAX_SINGLE_VALUE)}.")

    /** The key is not in the table: where it goes. */
    fun hashPlace(key: String, bucket: Int, empty: Boolean): String =
        if (empty) "Bucket $bucket is empty, so ${clip(key, MAX_SINGLE_VALUE)} goes in it."
        else "${clip(key, MAX_SINGLE_VALUE)} is not in bucket $bucket yet: it goes at the end of the chain."

    /** The key is there already. */
    fun hashReplace(key: String, setLike: Boolean): String =
        if (setLike) "${clip(key, MAX_SINGLE_VALUE)} is in the set already, so nothing changes."
        else "${clip(key, MAX_SINGLE_VALUE)} is a key already, so its value is replaced."

    /** The table doubles. */
    fun hashResize(buckets: Int): String = "The table is more than 3/4 full, so it grows to $buckets buckets."

    /** The check of a for-each loop that finds another element: `nums has an element at index 2.` */
    fun forEachNext(array: String, index: Int): String = "${clip(array)} has an element at index $index."

    /** The check that finds none: `nums has no more elements.` */
    fun forEachDone(array: String): String = "${clip(array)} has no more elements."

    /** The loop variable gets its own copy: `New variable x holds 4, a copy of nums[0].` */
    fun forEachDeclare(name: String, value: String, array: String, index: Int): String =
        fit(null, "New variable $name holds ${clip(value, MAX_SINGLE_VALUE)}, a copy of ${clip(array)}[$index].")

    // ---- Keeping the line short ----

    /**
     * Joins the explanation and the effect. A form that shows the working is used when the
     * whole line stays within [WORKING_MAX]; otherwise the plain explanation, and when that is
     * too long the explanation goes and the effect stays. Nothing ever leaves here longer than
     * [MAX_LENGTH] or on more than one line.
     */
    private fun fitExplained(first: Explain?, effect: String): String {
        if (first != null) {
            for (form in first.working) {
                val whole = "$form $effect"
                if (whole.length <= WORKING_MAX && whole.none { it < ' ' }) return whole
            }
        }
        return fit(first?.plain, effect)
    }

    private fun fit(first: String?, effect: String): String {
        val whole = if (first == null) effect else "$first $effect"
        val chosen = if (whole.length <= MAX_LENGTH) whole else effect
        val oneLine = if (chosen.any { it < ' ' }) chosen.map { if (it < ' ') ' ' else it }.joinToString("") else chosen
        return if (oneLine.length <= MAX_LENGTH) oneLine else oneLine.take(MAX_LENGTH - 3) + "..."
    }

    private fun quoted(text: String): String = clip(Format.quote(text), MAX_PRINTED)

    /** Shortens a long value: `"a very long te..."`. */
    private fun clip(value: String, max: Int = MAX_VALUE): String {
        if (value.length <= max) return value
        val quote = value.last().takeIf { it == '"' && value.first() == '"' }
        return value.take(max - 4) + "..." + (quote ?: "")
    }
}
