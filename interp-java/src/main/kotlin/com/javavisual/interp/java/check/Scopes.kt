package com.javavisual.interp.java.check

import com.javavisual.interp.java.ast.MethodDecl
import com.javavisual.interp.java.eval.RValue

/** One declared local variable. The evaluator keeps its value in [slot] of the running frame. */
internal class VarSymbol(
    val name: String,
    val type: JType,
    val declLine: Int,
    val isFinal: Boolean,
    val slot: Int,
) {
    /** The value of a `final` variable whose initializer is a constant: usable as a `case` label. */
    var constant: RValue? = null

    /** `String[] args` of main: in scope, but arrays cannot be used yet. */
    var isArrayParam: Boolean = false

    /** A static field of the class: [slot] is its place among the static fields, not in a frame. */
    var isStatic: Boolean = false

    /** A field of a class (static or not) (J8a): the class that declares it. Null for a local variable or a parameter. */
    var owner: ClassInfo? = null

    /** A copy of a variable of the method around a lambda, held in the lambda's own frame (J11a): the variable it copies. */
    var captureOf: VarSymbol? = null

    /** The variable a chain of captures started from: the one in the method that is not a lambda. */
    val root: VarSymbol get() = captureOf?.root ?: this

    /** A local that is assigned again after its first value (or `++`/`--`/`+=`): a lambda cannot use it. [changeLine] is where it first changes. */
    var changed: Boolean = false
    var changeLine: Int = 0

    /** The line of the latest plain assignment to this local: where a loop that gives it a value again is told (E024). */
    var assignLine: Int = 0

    /** A field written `private`: only the code of its own class may use it. */
    var isPrivate: Boolean = false

    /** The variable of a `catch` clause (J10). */
    var isCatchParam: Boolean = false

    /** The variable is the target of an assignment or `++` somewhere: a catch variable that is not is effectively final, and `throw e` throws only what the `try` could. */
    var reassigned: Boolean = false

    /** Where `throw e` stands in the body of the `catch` this variable belongs to. */
    val rethrowSites = ArrayList<com.javavisual.trace.Span>()

    /** A field with a starting value (`int count = 0;`): a `final` one cannot be given another. */
    var hasInitializer: Boolean = false

    /** A field of an object: [slot] is its place among the object's fields. */
    val isInstanceField: Boolean get() = owner != null && !isStatic
}

/** One method or constructor of the program, as a call finds it. */
internal class MethodSym(val decl: MethodDecl, val isStatic: Boolean) : Overloadable {
    override val params: List<JType> get() = decl.paramTypes

    /** `max(int, int)`, `Counter(String)` */
    val signature: String get() = "${decl.name}(${params.joinToString(", ") { it.display }})"
}

/** The names visible at one point of a method, innermost block last. */
internal class Scopes {
    private val stack = ArrayList<LinkedHashMap<String, VarSymbol>>()

    /** Names whose block has ended, with the line of the closing brace. For the hint of E001. */
    private val ended = HashMap<String, Int>()

    fun push() {
        stack.add(LinkedHashMap())
    }

    fun pop(endLine: Int) {
        val gone = stack.removeAt(stack.lastIndex)
        for (name in gone.keys) ended[name] = endLine
    }

    fun lookup(name: String): VarSymbol? {
        for (i in stack.indices.reversed()) stack[i][name]?.let { return it }
        return null
    }

    /** How many blocks are open: a lambda remembers it, to tell which variables are the method's around it. */
    val depth: Int get() = stack.size

    /** The same, with the place in the stack where the variable was found. */
    fun lookupIndexed(name: String): Pair<VarSymbol, Int>? {
        for (i in stack.indices.reversed()) stack[i][name]?.let { return it to i }
        return null
    }

    fun declare(symbol: VarSymbol) {
        stack.last()[symbol.name] = symbol
        ended.remove(symbol.name)
    }

    /** The line where the block that declared [name] ended, if there was one. */
    fun endedOn(name: String): Int? = ended[name]

    fun visibleNames(): List<String> = stack.flatMap { it.keys }

    fun visibleSymbols(): List<VarSymbol> = stack.flatMap { it.values }
}

/** Finds the name a learner most likely meant. */
internal object Similar {
    /** The candidate within two edits of [name], nearest first. Very short names never match. */
    fun to(name: String, candidates: Iterable<String>): String? {
        var best: String? = null
        var bestDistance = 3
        for (candidate in candidates) {
            if (candidate == name) continue
            val d = distance(name, candidate)
            if (d < bestDistance && d < maxOf(name.length, candidate.length)) {
                best = candidate
                bestDistance = d
            }
        }
        return best
    }

    /** Edit distance: the number of letters to add, remove or change. */
    fun distance(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val current = IntArray(b.length + 1)
            current[0] = i
            for (j in 1..b.length) {
                val change = previous[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = minOf(change, previous[j] + 1, current[j - 1] + 1)
            }
            previous = current
        }
        return previous[b.length]
    }
}
