package com.javavisual.interp.ts.narrate

/**
 * A calculation as the narration tells it: the source text, the same text with the values filled in, and the result.
 * For example `a + b`, `3 + 4`, `7`.
 */
internal class Calc(val text: String, val evaluated: String, val result: String)

/**
 * The one line that explains each step (INTERPRETER_SPEC section 5, in the words of JavaScript). Pure text in, text out: every
 * value arrives already in display form (`5`, `"hi"`, `undefined`).
 */
internal object Narrator {
    const val MAX_LENGTH = 110

    /** Values longer than this are cut short so one long string cannot push the line over the limit. */
    private const val MAX_VALUE = 34
    private const val MAX_SINGLE_VALUE = 60
    private const val MAX_PRINTED = 70

    fun start(): String = "The program starts."

    fun end(): String = "The program ends."

    // ---- The first sentence: what an expression works out to ----

    /** `a + b is 3 + 4 = 7.` */
    fun calc(c: Calc): String {
        val result = clip(c.result)
        return if (c.evaluated == c.text || c.evaluated == c.result) "${c.text} is $result." else "${c.text} is ${c.evaluated} = $result."
    }

    /** `marks >= 50 is 75 >= 50: true.` */
    fun test(c: Calc): String =
        if (c.evaluated == c.text || c.evaluated == c.result) "${c.text} is ${c.result}." else "${c.text} is ${c.evaluated}: ${c.result}."

    /** N15: [leftResult] is what the left side gave. */
    fun shortCircuit(leftText: String, op: String, leftResult: String): String {
        val left = if (leftText == leftResult) "The left side" else leftText
        return when (op) {
            "&&" -> "$left is $leftResult, so the right side of && is skipped. The result is $leftResult."
            "||" -> "$left is $leftResult, so the right side of || is skipped. The result is $leftResult."
            else -> "$left is $leftResult, so the right side of ?? is skipped. The result is $leftResult."
        }
    }

    /** A condition whose value is not true or false: JavaScript turns it into one. */
    fun truthiness(text: String, shown: String, result: Boolean): String =
        if (text == shown) "$text counts as $result." else "$text is ${clip(shown)}, which counts as $result."

    fun constantTest(result: Boolean): String = "The condition is always $result."

    // ---- Declarations ----

    fun declare(kind: String, name: String, value: String, explain: String? = null): String {
        val what = if (kind == "const") "New constant" else "New variable"
        return fit(explain, "$what $name holds ${clip(value, MAX_SINGLE_VALUE)}.")
    }

    fun declareUndefined(kind: String, name: String): String {
        val what = if (kind == "const") "New constant" else "New variable"
        return "$what $name has no value yet, so it holds undefined."
    }

    /** `var x = 5` runs on a variable that has been there since the start, as undefined. */
    fun varSet(name: String, old: String, new: String, explain: String? = null): String =
        fit(explain, "$name was there from the start. It changes from ${clip(old)} to ${clip(new)}.")

    fun varNoValue(name: String, current: String): String = "var $name was there from the start. It holds ${clip(current)}."

    // ---- Assignments ----

    fun assign(name: String, old: String, new: String, explain: String? = null): String = fit(explain, change(name, old, new))

    /** `sum += i adds 3. sum changes from 3 to 6.` [text] is the whole statement without the semicolon. */
    fun compound(text: String, op: String, operand: String, name: String, old: String, new: String): String {
        val what = when (op) {
            "+=" -> "adds ${clip(operand)}"
            "-=" -> "subtracts ${clip(operand)}"
            "*=" -> "multiplies by ${clip(operand)}"
            "/=" -> "divides by ${clip(operand)}"
            "%=" -> "keeps the remainder after dividing by ${clip(operand)}"
            "**=" -> "raises it to the power ${clip(operand)}"
            else -> null
        }
        return fit(what?.let { "${clip(text, MAX_SINGLE_VALUE)} $it." }, change(name, old, new))
    }

    /** `x ||= 5` and the like: the right side is used only when the left one allows it. */
    fun logicalAssign(text: String, op: String, name: String, current: String, skipped: Boolean, new: String): String {
        val rule = when (op) {
            "&&=" -> "only changes a variable that is truthy"
            "||=" -> "only changes a variable that is falsy"
            else -> "only changes a variable that is null or undefined"
        }
        return if (skipped) {
            fit("${clip(text, MAX_SINGLE_VALUE)} $rule.", "$name is $current, so it stays.")
        } else {
            fit("${clip(text, MAX_SINGLE_VALUE)} $rule.", change(name, current, new))
        }
    }

    fun incDecStatement(text: String, op: String, name: String, old: String, new: String): String =
        fit("$text ${if (op == "++") "adds" else "subtracts"} 1.", change(name, old, new))

    fun postfixInside(text: String, name: String, old: String, new: String): String =
        fit(null, "$text gives the old value $old, then $name becomes $new.")

    fun prefixInside(text: String, name: String, new: String): String =
        fit(null, "$text makes $name $new first, then gives $new.")

    fun assignInside(text: String, name: String, new: String): String {
        val value = clip(new)
        val whole = "$text stores $value in $name, then gives $value."
        return fit(null, if (whole.length <= MAX_LENGTH) whole else "$name becomes $value, and that is the value used.")
    }

    private fun change(name: String, old: String, new: String): String = "$name changes from ${clip(old)} to ${clip(new)}."

    // ---- Conditions ----

    fun ifCondition(explain: String, result: Boolean, hasElse: Boolean): String = fit(
        explain,
        when {
            result -> "Go into the if block."
            hasElse -> "Go to the else part."
            else -> "Skip the if block."
        },
    )

    /** [round] is the number of the round that starts when the check is true. */
    fun loopCondition(explain: String, result: Boolean, round: Int): String =
        fit(explain, if (result) "Run the loop body (round $round)." else "The loop ends.")

    /** The check after a do-while's body. */
    fun doWhileCondition(explain: String, result: Boolean, round: Int): String =
        fit(explain, if (result) "Run the loop body again (round $round)." else "The loop ends.")

    fun forOfNext(subject: String, index: Int): String = "${clip(subject)} has a character at index $index."

    fun forOfDone(subject: String): String = "${clip(subject)} has no more characters."

    fun forOfDeclare(name: String, value: String, subject: String, index: Int): String =
        fit(null, "New variable $name holds ${clip(value, MAX_SINGLE_VALUE)}, the character at index $index of ${clip(subject)}.")

    // ---- switch, break, continue ----

    fun switchJump(text: String, value: String, target: String?): String = when {
        target == null -> fit(null, "No case matches ${clip(value)}. Skip the switch.")
        target == "default" -> fit(null, "No case matches ${clip(value)}. Jump to default.")
        else -> fit("$text is ${clip(value)}.", "Jump to ${clip(target, MAX_SINGLE_VALUE)}.")
    }

    fun fallthrough(label: String): String = "No break, so execution falls into ${clip(label, MAX_SINGLE_VALUE)}. "

    fun withPrefix(prefix: String?, narration: String): String =
        if (prefix != null && prefix.length + narration.length <= MAX_LENGTH) prefix + narration else narration

    fun breakJump(label: String?, inSwitch: Boolean, loops: Int = 1): String = when {
        label == null -> if (inSwitch) "break leaves the switch." else "break leaves the loop."
        loops == 2 -> "break $label leaves both loops."
        loops > 2 -> "break $label leaves all $loops loops."
        else -> "break $label leaves the loop."
    }

    fun continueJump(label: String?): String =
        if (label == null) "continue skips to the next round." else "continue $label skips to the next round of the $label loop."

    // ---- console.log ----

    /** [text] is what was printed, without the line end. */
    fun print(text: String, explain: String? = null): String = when {
        text.isEmpty() -> "End the line."
        else -> fit(explain, "Print ${quoted(text)} and end the line.")
    }

    /** A call on a string or number that is a whole statement, so its value is thrown away. */
    fun discarded(call: String, gave: String, receiver: String?, receiverShown: String): String {
        val first = "${clip(call, MAX_SINGLE_VALUE)} makes ${clip(gave)} and throws it away."
        val effect = if (receiver != null) "$receiver is still ${clip(receiverShown, MAX_SINGLE_VALUE)}." else "The value it was called on is unchanged."
        return fit(first, effect)
    }

    // ---- Functions, objects, arrays ----

    /** N21: [bindings] are the parameters with the values they got, `x = 3`. */
    fun call(name: String, bindings: List<String>): String {
        val withValues = if (bindings.isEmpty()) "" else " with " + bindings.joinToString(", ")
        return fit(null, "Call ${clip(name, MAX_SINGLE_VALUE)}$withValues. A new frame goes on the stack.")
    }

    /** N22. */
    /** With [finallyAhead] a `finally` of this frame still runs, so the frame does not leave yet. */
    fun returns(name: String, value: String, caller: String, finallyAhead: Boolean = false): String =
        fit(null, "${clip(name, MAX_SINGLE_VALUE)} returns ${clip(value)} to $caller. " + if (finallyAhead) "finally runs first." else "Its frame is removed.")

    fun finished(name: String, caller: String, finallyAhead: Boolean = false): String =
        fit(null, "${clip(name, MAX_SINGLE_VALUE)} " + if (finallyAhead) "returns to $caller. finally runs first." else "is finished. Back to $caller.")

    /** N27 for a frame that is left because nothing in it catches the error. */
    fun unwind(name: String): String = fit(null, "${clip(name, MAX_SINGLE_VALUE)} has no matching catch. Its frame is thrown away.")

    /** N23. */
    fun newObject(typeName: String): String = "Create a new $typeName object on the heap."

    fun classReady(name: String): String = fit(null, "Class $name is ready. new $name(...) makes objects from it.")

    /** `this.count changes from 1 to 2.` (N24): the target is a member or an element. */
    fun assignPlace(place: String, old: String, new: String, explain: String? = null): String =
        fit(explain, "${clip(place, MAX_SINGLE_VALUE)} changes from ${clip(old)} to ${clip(new)}.")

    /** `const { x } = point` and `const [a] = list`: a name that gets a part of a value. */
    fun declareFrom(kind: String, name: String, value: String, source: String): String {
        val what = if (kind == "const") "New constant" else "New variable"
        return fit(null, "$what $name holds ${clip(value, MAX_SINGLE_VALUE)}, taken from ${clip(source, MAX_SINGLE_VALUE)}.")
    }

    fun assignFrom(name: String, old: String, new: String, source: String): String =
        fit(null, "$name changes from ${clip(old)} to ${clip(new)}, taken from ${clip(source, MAX_SINGLE_VALUE)}.")

    /** An array method that changes its array (N25): [call] is the source of the call, [text] says what it did. */
    fun op(call: String, effect: String): String = fit("${clip(call, MAX_SINGLE_VALUE)} $effect", "")

    fun forOfNextItem(subject: String, index: Int): String = "${clip(subject)} has an element at index $index."

    fun forOfDoneItems(subject: String): String = "${clip(subject)} has no more elements."

    fun forOfDeclareItem(name: String, value: String, subject: String, index: Int): String =
        fit(null, "New variable $name holds ${clip(value, MAX_SINGLE_VALUE)}, the element at index $index of ${clip(subject)}.")

    // ---- Errors ----

    /** `throw new Error("boom") throws the Error. Nobody catches it, so the program stops.` Told at the Throw step. */
    fun throwError(text: String, typeName: String, message: String): String =
        fit("${clip(text, MAX_SINGLE_VALUE)} makes $typeName: ${clip(message, MAX_SINGLE_VALUE)}.", "JavaScript throws it.")

    /** An error the language itself throws: `Cannot access 'x' before initialization. JavaScript throws ReferenceError.` */
    fun throwBecause(reason: String, typeName: String): String = fit("$reason.", "JavaScript throws $typeName.")

    fun uncaught(typeName: String): String = "Nobody caught $typeName. The program stops."

    // ---- try, catch, finally ----

    fun caught(typeName: String, message: String, param: String?): String =
        fit("Caught ${clip(typeName, MAX_SINGLE_VALUE)}${if (message.isEmpty()) "" else ": " + clip(message, MAX_SINGLE_VALUE)}.", if (param == null) "The catch block runs." else "$param now holds the error.")

    fun finallyRuns(): String = "The finally block runs, whatever happened before it."

    /** `throw e` where `e` already holds an error. */
    fun throwAgain(text: String, typeName: String, message: String): String =
        fit("${clip(text, MAX_SINGLE_VALUE)} throws ${clip(typeName, MAX_SINGLE_VALUE)}${if (message.isEmpty()) "" else ": " + clip(message, MAX_SINGLE_VALUE)} again.", "JavaScript looks for a catch.")

    // ---- Async code ----

    fun callAsync(name: String, bindings: List<String>): String {
        val withValues = if (bindings.isEmpty()) "" else " with " + bindings.joinToString(", ")
        return fit(null, "Call ${clip(name, MAX_SINGLE_VALUE)}$withValues. It is async, so it runs until its first await.")
    }

    fun returnsAsync(name: String, value: String?, promise: String, finallyAhead: Boolean = false): String =
        if (finallyAhead) fit(null, "${clip(name, MAX_SINGLE_VALUE)} returns ${value?.let { clip(it) } ?: "nothing"}. finally runs first.")
        else if (value == null) fit(null, "${clip(name, MAX_SINGLE_VALUE)} is finished. $promise will be fulfilled with undefined.")
        else fit(null, "${clip(name, MAX_SINGLE_VALUE)} returns ${clip(value)}. $promise will be fulfilled with it.")

    fun awaitSuspends(fn: String, promise: String, text: String): String =
        fit("${clip(text, MAX_SINGLE_VALUE)}: $fn pauses until $promise settles.", "The call stack is free for other code.")

    fun unwindAsync(name: String, promise: String): String =
        fit(null, "${clip(name, MAX_SINGLE_VALUE)} stops with the error. $promise will be rejected.")

    fun nativeNoop(name: String): String =
        "Calling $name again does nothing: the promise is already settled."

    fun enqueueMicroCallback(label: String): String =
        fit(null, "queueMicrotask puts ${clip(label, MAX_SINGLE_VALUE)} in the microtask queue. It runs when the call stack is empty.")

    fun enqueueFollow(label: String): String =
        fit(null, "Resolved with a promise: a microtask joins the queue to follow it (${clip(label, MAX_SINGLE_VALUE)}).")

    fun thenRegistered(promise: String, method: String, derived: String): String =
        fit("$promise.$method(...) registers a callback.", "It runs when $promise settles. The call gives $derived.")

    fun settled(promise: String, fulfilled: Boolean, value: String): String =
        if (fulfilled) fit(null, "$promise is fulfilled with ${clip(value, MAX_SINGLE_VALUE)}.") else fit(null, "$promise is rejected with ${clip(value, MAX_SINGLE_VALUE)}.")

    fun enqueueMicro(label: String, promise: String): String =
        fit(null, "$promise is settled and something waits for it: a microtask joins the queue (${clip(label, MAX_SINGLE_VALUE)}).")

    fun dequeueMicro(label: String): String =
        fit(null, "The call stack is empty, so the first microtask runs: ${clip(label, MAX_SINGLE_VALUE)}.")

    fun awaitResumes(fn: String, shown: String?, rejected: Boolean): String = when {
        rejected -> fit(null, "$fn is back on the stack. The await throws ${clip(shown ?: "", MAX_SINGLE_VALUE)}.")
        shown == null -> fit(null, "$fn is back on the stack, where it stopped.")
        else -> fit(null, "$fn is back on the stack. The await gives ${clip(shown, MAX_SINGLE_VALUE)}.")
    }

    fun enqueueMacro(label: String, delay: Long): String =
        fit(null, "A timer for $delay ms joins the macrotask queue (${clip(label, MAX_SINGLE_VALUE)}). It waits until the microtasks are done.")

    fun dequeueMacro(label: String): String =
        fit(null, "The microtasks are done, so the next timer runs: ${clip(label, MAX_SINGLE_VALUE)}.")

    fun clearTimer(label: String, found: Boolean): String =
        if (found) fit(null, "clearTimeout removes the timer (${clip(label, MAX_SINGLE_VALUE)}) from the macrotask queue.")
        else "clearTimeout does nothing: that timer has already run or been cleared."

    fun scriptDone(waiting: Boolean): String =
        if (waiting) "The script has finished and the call stack is empty. Queued tasks run next." else "The script has finished. Nothing is queued."

    fun loopIdle(stuck: Int): String =
        if (stuck == 0) "No tasks are left. The program ends."
        else "No tasks are left. $stuck paused ${if (stuck == 1) "function" else "functions"} will never resume. The program ends."

    fun unhandledRejection(promise: String, error: String): String =
        fit(null, "Nobody handled $promise, rejected with ${clip(error, MAX_SINGLE_VALUE)}. The program stops.")

    fun promiseCreated(promise: String): String = "$promise is created. It is pending."

    // ---- Keeping the line short ----

    /** Joins the explanation and the effect; when both are too long the explanation goes and the effect stays. */
    private fun fit(first: String?, effect: String): String {
        if (effect.isEmpty() && first != null) return fit(null, first)
        val whole = if (first == null) effect else "$first $effect"
        val chosen = if (whole.length <= MAX_LENGTH) whole else effect
        val oneLine = if (chosen.any { it < ' ' }) chosen.map { if (it < ' ') ' ' else it }.joinToString("") else chosen
        return if (oneLine.length <= MAX_LENGTH) oneLine else oneLine.take(MAX_LENGTH - 3) + "..."
    }

    private fun quoted(text: String): String = clip(com.javavisual.interp.ts.eval.Ops.quote(text), MAX_PRINTED)

    fun clipValue(value: String, max: Int = MAX_VALUE): String = clip(value, max)

    /** Shortens a long value: `"a very long te..."`. */
    private fun clip(value: String, max: Int = MAX_VALUE): String {
        if (value.length <= max) return value
        val quote = value.last().takeIf { it == '"' && value.first() == '"' }
        return value.take(max - 4) + "..." + (quote ?: "")
    }
}
