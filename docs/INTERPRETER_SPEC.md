# Interpreter Spec

The interpreter runs a subset of Java inside the app and records everything that happens as a **trace**. Every visualizer, every lesson answer and every piece of feedback is computed from that trace. No JVM is bundled and no network is used.

Contents

1. Principles
2. Public interface (`:trace` module)
3. Trace data model
4. Step emission rules
5. Narration
6. Java subset per level
7. Java semantics that must match exactly
8. Diagnostics: compile errors and unsupported features
9. Test catalog and checks format
10. Test harnesses
11. Implementation layout of `:interp-java`

---

## 1. Principles

1. **The trace is the product.** `run()` returns the complete trace of the whole execution. Nothing is computed lazily while the learner steps.
2. **A step is one finished action.** Each step's snapshot shows the state immediately *after* that action. Stepping backward is reading `steps[index - 1]`.
3. **Snapshots are immutable and complete.** A step never refers to a previous step to be understood. Unchanged frames, scopes and heap objects are shared by reference between consecutive steps (persistent collections), so memory stays small.
4. **Deterministic.** The same source always gives the same trace. Nothing random and nothing time-based is supported.
5. **Language-neutral model.** Nothing in `:trace` mentions Java. The model already contains the parts only TypeScript will use (section 3.7). Java never fills them.
6. **Never guess.** Code outside the supported subset is rejected before running with an `UNSUPPORTED` diagnostic that names the exact feature. It is never reported as a mistake in the learner's code.
7. **Real Java is the judge.** Unit tests compile and run the same programs with the JDK compiler and compare (section 10.2). The JDK is used at test time only.

---

## 2. Public interface (`:trace` module)

Package `com.javavisual.trace`. Pure Kotlin, no Android imports. Files: `Language.kt`, `Diagnostic.kt`, `Trace.kt`, `Values.kt`, `Heap.kt`, `Events.kt`, `Async.kt`, `Show.kt`, `RuntimeRegistry.kt`, `viz/VizSpec.kt`, `viz/VizAutoSelect.kt`.

```kotlin
// Language.kt
@JvmInline value class LanguageId(val id: String) {
    companion object {
        val JAVA = LanguageId("java")
        val TYPESCRIPT = LanguageId("typescript")   // reserved, no runtime in v1
    }
}

interface LanguageRuntime {
    val language: LanguageId
    val editorProfile: EditorProfile

    /** Never throws. Used for syntax highlighting on every keystroke; must be fast. */
    fun tokenize(source: String): List<Token>

    /** Builds a complete program from lesson pieces. See section 10.1. */
    fun assemble(
        mode: WriteMode,
        code: List<String>,
        given: List<String> = emptyList(),
        driver: List<String> = emptyList(),
    ): Assembled

    /** Parse and static checks only. Empty list means the program can run. */
    fun check(source: String): List<Diagnostic>

    /** check() first; if clean, executes and returns the whole trace. Never throws. */
    fun run(request: RunRequest): RunResult
}

data class RunRequest(
    val source: String,
    val limits: Limits = Limits(),
    val options: RunOptions = RunOptions(),
    /** FILE-mode tests: variable name -> initializer source text. See section 10.1. */
    val inputOverrides: Map<String, String> = emptyMap(),
)

data class Limits(
    val maxSteps: Int = 20_000,
    val maxCallDepth: Int = 200,
    val maxOutputChars: Int = 20_000,
    val maxHeapObjects: Int = 5_000,
    val maxTextChars: Int = 10_000,   // the longest text one String may hold (rule 4.8)
)

data class RunOptions(
    /** true: every hash-table operation also emits Hash steps (section 4.9). */
    val hashSteps: Boolean = false,
)

sealed interface RunResult {
    data class Rejected(val diagnostics: List<Diagnostic>) : RunResult   // nothing ran
    data class Ran(val trace: Trace) : RunResult                         // includes runs that crashed
}

enum class WriteMode { BODY, FUNCTIONS, TYPES, FILE }

data class Assembled(
    val source: String,
    val editableFromLine: Int,     // 1-based line of the first line of `code`
    val editableLineCount: Int,
    val indent: Int,               // spaces added in front of every non-empty `code` line
)

data class EditorProfile(
    val symbolKeys: List<String>,
    val indentUnit: String,
    val blockOpen: Char,
    val blockClose: Char,
    val starterFile: String,       // what a new Lab snippet contains
)

data class Token(val kind: TokenKind, val start: Int, val end: Int)   // offsets into source, end exclusive
enum class TokenKind { KEYWORD, TYPE, IDENTIFIER, NUMBER, STRING, CHAR, COMMENT, OPERATOR, PUNCTUATION, ERROR }
```

```kotlin
// Diagnostic.kt
enum class DiagnosticKind { SYNTAX, COMPILE, UNSUPPORTED, HARNESS }

data class Diagnostic(
    val kind: DiagnosticKind,
    val code: String,              // "S001", "E004", "U", "H001"
    val span: Span,
    val message: String,           // plain English, one sentence, shown as is
    val feature: String? = null,   // UNSUPPORTED only: the registry display name
    val hint: String? = null,      // optional second short sentence
)
```

```kotlin
// RuntimeRegistry.kt
class RuntimeRegistry(runtimes: List<LanguageRuntime>) {
    fun get(language: LanguageId): LanguageRuntime      // throws if missing: a programming error
    fun has(language: LanguageId): Boolean
}
```

Java values of `editorProfile`: `symbolKeys = ["{", "}", "(", ")", "[", "]", ";", "\"", "<", ">", "=", "+", "-", "*", "/", "%", "!", "&", "|", "'", ".", ",", ":"]`, `indentUnit = "    "`, `blockOpen = '{'`, `blockClose = '}'`, `starterFile` = an empty `public class Main` with an empty `main`.

The Java implementation is `class JavaRuntime : LanguageRuntime` in `com.javavisual.interp.java`. It is the only public class of `:interp-java`.

---

## 3. Trace data model

**Frozen from milestone M1.** Later milestones may only make additive changes: a new nullable field with a default, a new subclass of a sealed interface, a new enum constant. Each such change is recorded in `docs/PROGRESS.md`. Every `when` over `Event`, `HeapObject` or `Value` outside `:trace` must have an `else` branch so additions never break a build.

### 3.1 Trace and Step

```kotlin
// Trace.kt
data class Trace(
    val schema: Int = 1,
    val language: LanguageId,
    val source: String,
    val steps: List<Step>,          // never empty
    val stdout: String,             // complete output of the run
    val outcome: Outcome,
)

sealed interface Outcome {
    data object Normal : Outcome
    data class Uncaught(val typeName: String, val message: String?, val error: HeapId) : Outcome
    data class LimitHit(val limit: LimitKind) : Outcome
}
enum class LimitKind { STEPS, OUTPUT, HEAP, TEXT }

data class Step(
    val index: Int,
    val line: Int,                  // 1-based line in Trace.source
    val span: Span,                 // the exact expression or statement this step is about
    val event: Event,
    val frames: List<Frame>,        // call stack; first = entry frame, last = executing frame
    val statics: List<StaticScope>, // static fields, grouped by class
    val heap: Map<HeapId, HeapObject>,
    val outLen: Int,                // output so far = trace.stdout.substring(0, outLen)
    val narration: String,
    val reads: List<Loc> = emptyList(),   // elements and fields read by this step (not locals)
    val async: AsyncState? = null,  // reserved for TypeScript; always null in Java traces
)

data class Span(val startLine: Int, val startCol: Int, val endLine: Int, val endCol: Int)  // 1-based, end exclusive
```

### 3.2 Frames, scopes, variables

```kotlin
data class Frame(
    val id: Int,                    // unique per call, in call order; entry frame is 0
    val parentId: Int?,             // the calling frame
    val name: String,               // see naming below
    val line: Int,                  // line this frame is currently at
    val receiver: HeapId?,          // `this`; null in static code
    val scopes: List<Scope>,        // outermost first; scopes[0] holds the parameters
    val loops: List<LoopPos>,       // loops this frame is currently inside, outermost first
    val handlers: List<Handler>,    // try blocks this frame is currently inside, outermost first
    val state: FrameState,
    val returnValue: Value? = null, // set on the Return step
)
enum class FrameState { RUNNING, WAITING, RETURNING, UNWINDING, SUSPENDED }

data class Scope(val id: Int, val kind: ScopeKind, val variables: List<Variable>)
enum class ScopeKind { PARAMETERS, BLOCK, LOOP, CATCH, LAMBDA, CLOSURE, MODULE }

data class Variable(
    val name: String,
    val typeName: String,           // "int", "String", "int[]", "Counter", "number"
    val value: Value,
    val declLine: Int,
    val isFinal: Boolean = false,
)

data class StaticScope(val owner: String, val variables: List<Variable>)

data class LoopPos(val loopLine: Int, val run: Int, val iteration: Int, val part: LoopPart)
enum class LoopPart { INIT, CONDITION, BODY, UPDATE }

data class Handler(val tryLine: Int, val catches: List<String>, val hasFinally: Boolean)
```

Frame names: a static method of the entry class is its bare name (`square`); other static methods are `Util.max`; instance methods are `Counter.increment`; constructors are `new Counter`; lambdas are `lambda`; the entry frame is `main`.

`main`'s `String[] args` parameter is never shown: it is not in `scopes` and creates no heap object.

`FrameState`: the last frame is `RUNNING`; frames below it are `WAITING`. On a `Return` step the returning frame is `RETURNING` and is gone in the next step. On an `Unwind` step the abandoned frame is `UNWINDING` and is gone in the next step. `SUSPENDED` is reserved (section 3.7).

`LoopPos`: `loopLine` is the line of the loop keyword. `run` counts, per trace and per `loopLine`, how many times that loop statement has been entered (1-based). `iteration` is 1-based: `INIT` steps have iteration 0; a `CONDITION` step in `while`/`for` carries the number of the iteration that starts if the check is true; in `do-while` it carries the iteration that just finished; `BODY` and `UPDATE` steps carry the current iteration.

### 3.3 Values

```kotlin
// Values.kt
sealed interface Value {
    data class Prim(val typeName: String, val text: String) : Value   // text is the display form
    data class Ref(val id: HeapId) : Value
    data object Null : Value
    data object Unset : Value        // declared, not yet assigned
    data object Undefined : Value    // reserved for TypeScript
}
@JvmInline value class HeapId(val n: Int)   // 1, 2, 3 ... in allocation order
```

`Prim.text` is exactly what `System.out.print` would print for that value (`5`, `2.5`, `true`, `a`).

### 3.4 Heap objects

```kotlin
// Heap.kt
sealed interface HeapObject { val id: HeapId; val typeName: String }

data class TextObj(override val id: HeapId, override val typeName: String, val text: String, val interned: Boolean) : HeapObject
data class ArrayObj(override val id: HeapId, override val typeName: String, val elements: List<Value>) : HeapObject
data class RecordObj(override val id: HeapId, override val typeName: String, val fields: List<Variable>) : HeapObject
data class BoxObj(override val id: HeapId, override val typeName: String, val value: Value?) : HeapObject
data class BuilderObj(override val id: HeapId, override val typeName: String, val text: String) : HeapObject
data class SeqObj(override val id: HeapId, override val typeName: String, val kind: SeqKind, val elements: List<Value>) : HeapObject
data class MapObj(override val id: HeapId, override val typeName: String, val entries: List<MapEntry>, val setLike: Boolean) : HeapObject
data class HashObj(override val id: HeapId, override val typeName: String, val buckets: List<List<HashEntry>>, val size: Int, val setLike: Boolean) : HeapObject
data class FuncObj(override val id: HeapId, override val typeName: String, val label: String, val captured: List<Variable>) : HeapObject
data class PipeObj(override val id: HeapId, override val typeName: String, val source: List<Value>, val stages: List<String>, val done: Boolean) : HeapObject
data class PromiseObj(override val id: HeapId, override val typeName: String, val state: PromiseState, val result: Value?) : HeapObject  // reserved

enum class SeqKind { LIST, QUEUE, STACK, DEQUE }
data class MapEntry(val key: Value, val value: Value?)
data class HashEntry(val hash: Int, val key: Value, val value: Value?)
enum class PromiseState { PENDING, FULFILLED, REJECTED }
```

How Java maps onto them:

| Java | Heap object |
|---|---|
| `String` | `TextObj` (`interned = true` for literals and compile-time constants) |
| arrays | `ArrayObj`; a 2D array is an `ArrayObj` whose elements are `Ref`s to row arrays |
| instances of user classes, exceptions, iterators | `RecordObj` (an exception has a `message` field) |
| `Integer`, `Long`, `Double`, `Character`, `Boolean` | `BoxObj` with a `Prim` value |
| `Optional` | `BoxObj`; `value == null` means empty |
| `StringBuilder` | `BuilderObj` |
| `ArrayList`, `LinkedList` | `SeqObj(LIST)`; `LinkedList` used as `Queue` stays `LIST` |
| `ArrayDeque`, `Stack`, `PriorityQueue` | `SeqObj(DEQUE)`, `SeqObj(STACK)`, `SeqObj(QUEUE)` |
| `HashMap`, `HashSet` | `HashObj` (`setLike` for sets; a set entry has `value == null`) |
| `TreeMap`, `LinkedHashMap`, `TreeSet`, `LinkedHashSet` | `MapObj`, entries in iteration order |
| lambdas, method references, anonymous classes | `FuncObj` (`captured` lists the captured variables) |
| `Stream`, `IntStream` | `PipeObj` |

### 3.5 Events

```kotlin
// Events.kt
sealed interface Loc {
    data class Local(val frameId: Int, val scopeId: Int, val name: String) : Loc
    data class Static(val owner: String, val name: String) : Loc
    data class Field(val obj: HeapId, val name: String) : Loc
    data class Element(val obj: HeapId, val index: Int) : Loc
}

sealed interface Event {
    data object Start : Event
    data object End : Event
    data class Declare(val loc: Loc.Local, val value: Value) : Event
    data class Assign(val loc: Loc, val old: Value, val new: Value, val op: String) : Event
    data class Condition(val construct: Construct, val text: String, val evaluated: String, val result: Boolean) : Event
    data class Switch(val value: Value, val target: String) : Event          // "case 2", "default", "none"
    data class Jump(val kind: JumpKind, val label: String?) : Event
    data class Print(val text: String) : Event                               // includes "\n" for println
    data class Call(val frameId: Int, val name: String, val args: List<Value>) : Event
    data class Return(val frameId: Int, val name: String, val value: Value?) : Event
    data class New(val obj: HeapId, val typeName: String) : Event
    data class Op(val target: HeapId?, val name: String, val args: List<Value>, val result: Value?, val hash: HashInfo? = null) : Event
    data class Hash(val obj: HeapId, val phase: HashPhase, val key: Value, val hash: Int, val bucket: Int, val chainPos: Int?) : Event
    data class Pipe(val pipe: HeapId, val stage: Int, val action: PipeAction, val input: Value, val output: Value?) : Event
    data class Throw(val error: HeapId, val typeName: String, val message: String?) : Event
    data class Unwind(val frameId: Int, val name: String) : Event
    data class Catch(val error: HeapId, val typeName: String) : Event
    data object Finally : Event
    data class Async(val kind: AsyncKind, val taskId: Int?, val frameId: Int?, val promise: HeapId?) : Event   // reserved
}

enum class Construct { IF, WHILE, DO_WHILE, FOR, FOR_EACH }
enum class JumpKind { BREAK, CONTINUE }
enum class HashPhase { HASH, INDEX, COMPARE, PLACE, REPLACE, RESIZE }
enum class PipeAction { PASS, DROP, MAP, HOLD, COLLECT, STOP }
data class HashInfo(val key: Value, val hash: Int, val bucket: Int, val chainPos: Int, val collided: Boolean, val replaced: Boolean, val resizedTo: Int?)
```

`Condition.text` is the source text (`i <= n`); `Condition.evaluated` has the values filled in (`3 <= 5`).

### 3.6 Display functions (`Show.kt`)

Used by visualizers, by trace-table grading and by the test catalog. Both are pure.

`fun Value.show(heap: Map<HeapId, HeapObject>): String`

| Value | Shown as |
|---|---|
| `Prim` | `text`; a `char` gets single quotes: `'a'` |
| `Null` / `Unset` / `Undefined` | `null` / `?` / `undefined` |
| `Ref` to `TextObj`, `BuilderObj` | the text in double quotes, with `\n`, `\t`, `\"`, `\\` escaped |
| `Ref` to `ArrayObj`, `SeqObj` | `[1, 2, 3]`, elements shown recursively (depth limit 3, then `[...]`) |
| `Ref` to `BoxObj` | the inner value; `Optional[5]`; `Optional.empty` |
| `Ref` to `MapObj`, `HashObj` | `{k=v, k2=v2}` in iteration order; set-like: `[a, b]` |
| `Ref` to `RecordObj` | `TypeName#id`, for example `Counter#3` |
| `Ref` to `FuncObj` / `PipeObj` / `PromiseObj` | `lambda#id` / `Stream#id` / `Promise#id` |

`fun Event.brief(heap: Map<HeapId, HeapObject>): String`

| Event | Brief form |
|---|---|
| `Start`, `End`, `Finally` | `Start`, `End`, `Finally` |
| `Declare` | `Declare(x=5)`, `Declare(x=?)` |
| `Assign` | `Assign(i 5->6 ++)`. Target is the variable name for locals and statics, `.name` for a field, `[index]` for an element |
| `Condition` | `Condition(true)` |
| `Switch` | `Switch(case 2)`, `Switch(default)`, `Switch(none)` |
| `Jump` | `Jump(break)`, `Jump(continue)`, `Jump(break outer)` |
| `Print` | `Print("11 \n")` |
| `Call` / `Return` | `Call(square)` / `Return(9)`, `Return()` |
| `New` | `New(Counter)` |
| `Op`, `Hash`, `Pipe` | `Op(add)`, `Hash(INDEX)`, `Pipe(DROP)` |
| `Throw`, `Catch` | `Throw(ArithmeticException)`, `Catch(ArithmeticException)` |
| `Unwind` | `Unwind(divide)` |

### 3.7 Reserved for TypeScript (defined now, unused by Java)

These types exist in `:trace` from M1 so that the TypeScript track never changes the trace model. `JavaRuntime` never creates them. Visualizers ignore them until the event-loop visualizer is built.

```kotlin
// Async.kt
data class AsyncState(
    val phase: LoopPhase,
    val suspended: List<Frame>,          // async frames paused at an await, oldest first; state = SUSPENDED
    val microtasks: List<QueuedTask>,    // promise jobs; index 0 runs next
    val macrotasks: List<QueuedTask>,    // timers and callbacks; index 0 runs next
)
enum class LoopPhase { RUN_SCRIPT, DRAIN_MICROTASKS, RUN_TASK, IDLE }

data class QueuedTask(
    val id: Int,
    val label: String,                   // short text shown in the queue, e.g. "resume loadUser" or "then(...)"
    val source: TaskSource,
    val line: Int,                       // where it was scheduled
    val promise: HeapId?,                // the promise it is tied to
    val resumesFrame: Int?,              // Frame.id of the suspended frame it will resume
)
enum class TaskSource { AWAIT_RESUME, PROMISE_REACTION, TIMER, CALLBACK }

enum class AsyncKind { AWAIT_SUSPEND, AWAIT_RESUME, ENQUEUE_MICROTASK, ENQUEUE_MACROTASK, DEQUEUE_MICROTASK, DEQUEUE_MACROTASK, PROMISE_SETTLE }
```

Also reserved: `Value.Undefined`, `FrameState.SUSPENDED`, `ScopeKind.CLOSURE` and `ScopeKind.MODULE`, `PromiseObj`, `Event.Async`, and `FuncObj.captured` (Java lambdas already use it, TypeScript closures will too).

How an `await` will appear, so the shape is proven sufficient: step k has `Event.Async(AWAIT_SUSPEND, frameId = f, promise = p)`; frame f leaves `frames` and appears in `async.suspended` with state `SUSPENDED`, its scopes intact. When p settles, a step has `Event.Async(PROMISE_SETTLE)` followed by `Event.Async(ENQUEUE_MICROTASK, taskId = t)` and `async.microtasks` gains a `QueuedTask(source = AWAIT_RESUME, resumesFrame = f)`. When the call stack empties, `phase` becomes `DRAIN_MICROTASKS`, a step has `Event.Async(DEQUEUE_MICROTASK, taskId = t)`, then `Event.Async(AWAIT_RESUME, frameId = f)` puts frame f back on `frames`.

---

## 4. Step emission rules

These rules decide how many steps a program produces. The catalog checks (`steps`, `count`, `events`) pin them down.

**4.1 Start and end.** Step 0 is `Start` on the line of `main`'s declaration, with the entry frame present and empty. Static fields with initializers are already set at step 0 and emit no steps. A program that ends normally finishes with an `End` step on `main`'s closing brace; the entry frame is still shown so final values stay visible.

**4.2 Statements.** One step per executed statement, emitted after its effect:

| Statement | Step |
|---|---|
| declaration | one `Declare` per declarator (`int a = 7, b = 2;` gives two). No initializer: `Declare` with `Unset` |
| assignment, compound assignment, `i++;`, `--i;` | one `Assign` |
| `System.out.print/println/printf` | one `Print` |
| `if` | one `Condition(IF)` per condition evaluated. `else if` has its own. `else` has none |
| `switch` | one `Switch`. Falling through a label emits nothing |
| `while`, `for` | one `Condition` per check, including the final false one |
| `do-while` | one `Condition` after each body run |
| `for` init and update | one step per declarator or expression, like ordinary statements |
| enhanced `for` | per element: `Condition(FOR_EACH, result = true)` then `Declare` of the loop variable; at the end one `Condition(FOR_EACH, result = false)` |
| `break`, `continue` | one `Jump` |
| `return` | one `Return` (rule 4.4) |
| `throw` | one `Throw` (rule 4.7) |
| empty statement, block braces, labels | nothing |

**4.3 Side effects inside expressions.** Every assignment, compound assignment, increment or decrement that is *not* the statement's own top-level expression emits its own `Assign` step at the moment it is evaluated, in Java's left-to-right evaluation order, with `span` covering just that sub-expression. The statement's own step comes last. `&&`, `||` and `?:` never emit steps; a skipped right side simply emits nothing.

Worked example (TC-A05):

```java
int i = 5;          // step 1  Declare(i=5)
int a = i++;        // step 2  Assign(i 5->6 ++)     step 3  Declare(a=5)
int b = ++i;        // step 4  Assign(i 6->7 ++)     step 5  Declare(b=7)
System.out.println(a + " " + b + " " + i);   // step 6  Print("5 7 7\n")
```

With `Start` (step 0) and `End` (step 7) that is 8 steps.

**4.4 Calls to user methods, constructors and lambdas.**

1. Arguments are evaluated left to right (their side effects emit steps by rule 4.3).
2. `Call` step: `line` is the callee's declaration line; the new frame is on the stack with parameters bound.
3. The body's steps.
4. `Return` step: `line` is the `return` statement, or the closing brace when a void method runs off its end. The frame is still on the stack with `state = RETURNING` and `returnValue` set.
5. The frame is gone in the next step, which is the caller's statement step. A statement that consists only of the call (`greet();`) emits no step of its own.

Worked example (TC-D01), 8 steps: `Start`, `Declare(a=3)`, `Call(square)`, `Declare(result=9)`, `Return(9)`, `Declare(b=9)`, `Print("9\n")`, `End`.

Built in M24: while the callee runs, the caller's frame is `WAITING` and its `line` is the line of the call; the `Call` step's `span` is the callee's name on its declaration line. The value of `return` is converted to the declared return type before the `Return` step (TC-D18). `return;` in `main` is a `Return()` step (frame `RETURNING`) followed by the usual `End` step. A static field's initializer may not hold a call of a method of the program or an assignment (`++` included): that is reported as "Not supported yet: a call or an assignment in the initializer of a static field", because the fields are set before step 0 and make no steps.

An expression lambda (`n -> n % 2 == 0`) is a call like any other: `Call(lambda)`, `Return(true)`.

**4.5 Object creation.** `new Counter("clicks")`: a `New` step first (the object is on the heap, every field at its default; the line is the `new` expression's), then the arguments, left to right (Java allocates the object before it works out the arguments), then the constructor as a call (`Call(new Counter)` on the constructor's own line ... `Return` on its closing brace), then the enclosing statement's step. The order is Java's: inside the constructor's frame `this(...)` (or, from J8b, `super(...)`) goes first and makes no step of its own besides the called constructor's frame; otherwise this class's field initializers run as the first steps of the frame (each an `Assign` on a `Loc.Field`, on the field's own line, only for a field with a written starting value); then the rest of the body. A class that writes no constructor has no frame: Java's empty constructor makes no `Call` and no `Return`, and the field initializers are `Assign` steps right after `New`, in the frame that made the object (decided in M37; it settles P8 point 1). With a parent (M38): a constructor with no `super(...)` or `this(...)` written runs the parent's constructor with no values first, as if `super();` stood on the constructor's own header line; a parent that writes no constructor has no frame, so its field initializers (and its own parent's constructor) come in the child's frame; a class that writes no constructor does the same in the frame that made the object. The parent's field initializers are always before the child's (P8 point 3). A statement that is only a call of the program's method or constructor makes no step of its own (`new Counter();` is allowed as a statement). Arrays, strings, wrappers, collections and exceptions created by the runtime appear on the heap silently with the step that completes their statement.

**4.6 Built-in (library) methods.** They never push a frame. A call that *changes* a heap object (`add`, `put`, `remove`, `set`, `append`, `insert`, `reverse`, `push`, `pop`, `poll`, `offer`, `sort`, `clear`, `next`, ...) emits one `Op` step when it is evaluated, wherever it sits in the expression. A call that only reads (`get`, `size`, `length`, `charAt`, `contains`, ...) emits nothing, with one exception (decided in M34): a statement that consists only of a call of an instance method of a `String` or `StringBuilder` that does not change its object (`s.toUpperCase();`, `w.replace('c', 'b');`, `s.length();`) emits one `Op` step on the receiver's heap object, with `result = null`. Its narration says that the new value is thrown away and that the receiver is unchanged ("`s.toUpperCase()` makes the new String \"JAVA\" and throws it away. s is still \"java\"."). This is the step TC-H02 checks on line 4. A static call statement (`Math.max(1, 2);`, `String.valueOf(1);`) emits no step. For hash tables `Op.hash` is always filled in.

**4.7 Exceptions.**

1. `Throw` step on the line where it happens. The exception object is on the heap.
2. If no handler in the current frame matches: one `Unwind(frameName)` step per abandoned frame, each on the line that frame was executing, the frame shown with `state = UNWINDING`. `finally` blocks of abandoned try statements run in between (a `Finally` step on the `finally` line, then its body's steps).
3. On a match: a `Catch` step on the `catch` line with the parameter declared in a `CATCH` scope.
4. A `finally` block always starts with a `Finally` step.
5. Uncaught: after `Unwind(main)` the trace ends. There is no `End` step. `outcome = Uncaught(...)`.

TC-X00 is the smallest example: `Start`, two `Declare`, `Print`, `Throw(ArithmeticException)`, `Unwind(main)`: 6 steps.

**4.8 Limits.** When the number of steps reaches `maxSteps` the run stops, the trace holds exactly `maxSteps` steps and `outcome = LimitHit(STEPS)`. `OUTPUT` and `HEAP` work the same way. `TEXT`: one String holds at most `maxTextChars` characters. When `+` or `+=` on text would give a longer result, the result is cut at `maxTextChars`, the next step recorded (the one that shows the cut text) is the last step of the run, and `outcome = LimitHit(TEXT)`. A result of exactly `maxTextChars` characters does not stop the run. Without this limit a loop that doubles a String (`s += s;`) would use up the device's memory long before `maxSteps`. When one step reaches more than one limit, the outcome names the first of `STEPS`, `OUTPUT`, `HEAP`, `TEXT`. A call that would create frame number `maxCallDepth + 1` throws `StackOverflowError` instead (an ordinary `Throw`, catchable).

**4.9 Hash steps (only with `RunOptions.hashSteps = true`, only on a `HashMap` or `HashSet`, not on a `LinkedHashMap`/`TreeMap` and so on).** Before the `Op` step of a write (`put`, `putIfAbsent`, `add`, `remove`), emit, all on the statement's line: for a learner's own key, the `Call`/`Return` steps of its `hashCode`; `Hash(HASH)` (the key's hash code after spreading; `bucket` = hash & (n - 1)); `Hash(INDEX)` (bucket); for each chain entry examined, the `Call`/`Return` steps of the learner's `equals` (only when the two hashes are equal, as the JDK does) and one `Hash(COMPARE)`; then, for `put`/`add`/`putIfAbsent`, `Hash(PLACE)` or `Hash(REPLACE)`, and `Hash(RESIZE)` when the table grows (`bucket` carries the new bucket count). A `remove` gives `HASH`, `INDEX`, `COMPARE`... and no final phase. **A read (`get`, `containsKey`, `contains`, `getOrDefault`) gives no Hash steps**, as rule 4.6 says (decision of M44: the lessons say so). The heap changes at the `Op` step, never at a Hash step. A `LinkedHashMap`/`LinkedHashSet`/`TreeMap`/`TreeSet` is a `MapObj` (entries in iteration order) and `Op.hash` is null for it.

**4.10 Stream pipelines.** A terminal operation drives the pipeline. For each source element, in order, one `Pipe` step per stage the element reaches: `PASS` or `DROP` for `filter`, `MAP` for `map`, `HOLD` for a stage that buffers (`sorted`), `COLLECT` for the terminal stage. `STOP` is emitted once when a short-circuit (`limit`, `findFirst`, `anyMatch`) ends the pull early. A lambda that runs for a stage is a normal call (rule 4.4) and its `Pipe` step follows its `Return`. Intermediate operations alone emit nothing: that is the laziness.

---

## 5. Narration

Every step has one narration line. Rules:

- At most 110 characters. One or two short sentences. Present tense. A line that shows the working of a calculation step by step (N34) is at most 100 characters, so that it fits in the two lines of the narration bar on the Pixel 6 (measured in M18).
- Concrete values, never "the value". Strings in double quotes, chars in single quotes.
- No term the learner has not met. Say "round 3" for iteration 3. Say "frame" only from J5.
- Say what happened and, for a decision, what happens next.

Templates (the implementation lives in `narrate/Narrator.kt`; these exact outputs are unit-tested):

| # | Code and state | Narration |
|---|---|---|
| N01 | `Start` | `The program starts in main.` |
| N02 | `int a = 5;` | `New variable a holds 5.` |
| N03 | `int c = a + b;` (3, 4) | `a + b is 3 + 4 = 7. New variable c holds 7.` |
| N04 | `int x;` | `New variable x has no value yet.` |
| N05 | `sum = sum + i;` (3, 3) | `sum + i is 3 + 3 = 6. sum changes from 3 to 6.` |
| N06 | `sum += i;` | `sum += i adds 3. sum changes from 3 to 6.` |
| N07 | `i++;` | `i++ adds 1. i changes from 2 to 3.` |
| N08 | `i++` inside an expression | `i++ gives the old value 5, then i becomes 6.` |
| N09 | `++i` inside an expression | `++i makes i 7 first, then gives 7.` |
| N10 | `if (marks >= 50)` true | `marks >= 50 is 75 >= 50: true. Go into the if block.` |
| N11 | `if` false with else | `marks >= 90 is 75 >= 90: false. Go to the else part.` |
| N12 | `if` false, no else | `x > 5 is 1 > 5: false. Skip the if block.` |
| N13 | loop check true | `i <= 4 is 3 <= 4: true. Run the loop body (round 3).` |
| N14 | loop check false | `i <= 4 is 5 <= 4: false. The loop ends.` |
| N15 | `&&` short-circuit | `i != 0 is false, so the right side of && is skipped. The result is false.` |
| N16 | `switch (day)` | `day is 2. Jump to case 2.` / `No case matches 9. Jump to default.` / `No case matches 7. Skip the switch.` |
| N17 | statement reached by fallthrough | prefix `No break, so execution falls into case 3. ` |
| N18 | `break;` / `continue;` | `break leaves the loop.` / `continue skips to the next round.` / `break outer leaves both loops.` |
| N19 | `print("11 ")` | `Print "11 " and stay on the same line.` |
| N20 | `println(6)` / `println()` | `Print "6" and end the line.` / `End the line.` |
| N21 | `Call` | `Call square with x = 3. A new frame goes on the stack.` |
| N22 | `Return` | `square returns 9 to main. Its frame is removed.` / `addTen is finished. Back to main.` / while a `finally` of that frame is still to run: `parse returns 42 to main. finally runs first.` |
| N23 | `New` | `Create a new Counter object on the heap.` |
| N24 | field or element write | `this.label changes from null to "clicks".` / `a[2] changes from 0 to 10.` |
| N25 | `Op` | `list.add(15) puts 15 at the end: [10, 15].` |
| N26 | `Throw` | `10 / 0 is not allowed. Java throws ArithmeticException.` |
| N27 | `Unwind` | `divide has no matching catch. Its frame is thrown away.` / `Nobody caught ArithmeticException. The program stops.` |
| N28 | `Catch`, `Finally` | `catch (ArithmeticException e) matches. Execution continues here.` / `finally always runs.` |
| N29 | `Hash` | `"BB".hashCode() is 2112.` / `2112 & 15 = 0, so bucket 0.` / `Bucket 0 already holds "Aa". Not equal, so "BB" is chained after it.` |
| N30 | `Pipe` | `1 is dropped by filter.` / `2 passes filter.` / `map turns 2 into 20.` / `20 is collected.` |
| N31 | `End` | `main is finished. The program ends.` |
| N32 | library call (`Math`, wrapper and `String` methods) | `Math.max(a, b) is 7.` (the call with its result, not each argument filled in). A failing call: `Integer.parseInt("abc") is not allowed. Java throws NumberFormatException.` A null wrapper: `count is null, so it has no int value. Java throws NullPointerException.` |
| N33 | `==` or `!=` between two objects (wrappers, `String`; neither side `null`) (M18) | `x == y is true: x and y are the same Integer object.` / `p == q is false: p and q are two different Integer objects.` / `p != q is true: p and q are two different Integer objects.` When a side is not a plain name: `the two sides are ...`. The class is named when both sides have the same one. An object against a primitive compares values and keeps N03/N10; a `null` side keeps them too. |
| N34 | a calculation with two or more arithmetic (`+ - * / %`) or comparison (`< <= > >= == !=`) operators (M18) | The working, one operator at a time, in Java's order (left side, right side, then the operator), with Java's result at each step: `25 + (kg - 10) * 4 is 25 + (12 - 10) * 4 = 25 + 2 * 4 = 25 + 8 = 33. cost changes from 0 to 33.` A condition ends with its result after a colon: `a + b > c * 2 is 3 + 4 > 5 * 2 = 7 > 5 * 2 = 7 > 10: false. Skip the if block.` With nothing to fill in, the source is the first step: `2 + 3 * 4 = 2 + 12 = 14.` A cast or a minus sign shows the value it gave. Fitting: the whole line with the working must be at most 100 characters; if it is longer, the same without `<source> is` in front (`1250 * 17 + 1250 * 3 = 21250 + 1250 * 3 = ...`); if that is longer too, the one-line form of N03/N05/N10 as before. Expressions with `&&`, `\|\|`, `!`, `?:`, `++`, `--`, an assignment, a call, text joined with `+`, or `==` between two objects (N33) keep the one-line form. Compound assignment (N06) is unchanged. |

When a template would exceed 110 characters (long expressions), drop the first sentence and keep the effect (`sum changes from 3 to 6.`).

---

## 6. Java subset per level

A level is delivered by one milestone (see `MILESTONES.md`). Levels are cumulative in the order listed. Anything not listed here is unsupported and must be reported by name (section 8.3).

### J1a: expressions, variables, conditionals (M2)

- Program shape: one file, `public class Main` with `public static void main(String[] args)`. `import java.util.*;` and single-class imports are accepted and ignored.
- Types: `int`, `long`, `double`, `boolean`, `char`, `String` (literals, concatenation, `null`).
- Literals: decimal `int`, `long` with `L`, `double` (with exponent), `char` and `String` with escapes `\n \t \\ \' \"`, `true`, `false`, `null`.
- Local variables, several declarators per statement, `final`.
- Operators: `+ - * / %`, unary `+ -`, `++ --` (prefix and postfix), `< <= > >= == !=`, `&& || !`, `& | ^ ~ << >> >>>`, `=` and every compound assignment, `?:`, casts between primitive types, parentheses, `+` on strings.
- Statements: block, `if` / `else`, classic `switch` on `int`, `char`, `String` (fallthrough, `default` anywhere), expression statement, empty statement.
- Output: `System.out.print(x)`, `System.out.println(x)`, `System.out.println()`.
- Comments: `//` and `/* */`.
- Runtime errors: `ArithmeticException` for integer `/` and `%` by zero.

### J2: loops (M3)

`while`, `do-while`, `for` (several init declarators and update expressions, any part may be empty), `break`, `continue`, labels on loops with `break label` / `continue label`.

### J1b: remaining Stage 1 features (M11)

- Types `byte`, `short`, `float` with Java's promotion and narrowing rules.
- Wrappers `Integer`, `Long`, `Double`, `Character`, `Boolean`: boxing, unboxing, the `-128..127` cache, `equals`, `MAX_VALUE`, `MIN_VALUE`, `Integer.parseInt`, `Long.parseLong`, `Double.parseDouble`, `valueOf`, `toString`, `intValue`, `doubleValue`. Also `Byte.MIN_VALUE/MAX_VALUE`, `Short.MIN_VALUE/MAX_VALUE`. Readings: `toString` is static and on a value (`Integer.toString(7)`, `n.toString()`) for all five wrappers; `valueOf` takes the primitive for all five, and a `String` for `Integer`, `Long`, `Double`, `Boolean`; `intValue` and `doubleValue` exist on `Integer`, `Long`, `Double` only. Every other member of these classes is reported with its real name (`Integer.longValue()`, `Integer.bitCount()`).
- `Byte`, `Short` and `Float` have no wrapper type here: only the `Byte` and `Short` constants above exist. `Byte b = 1;` and `Float.parseFloat(...)` are reported as `class Byte` / `class Float`.
- `switch` accepts a `byte`, `short`, `Integer` or `Character` selector as Java does (a wrapper is unboxed; `null` throws `NullPointerException`); a case label must fit the selector's type.
- `==` on two wrappers compares identity; wrapper against primitive compares values. `==` between two different wrapper classes is `E014`.
- `Math`: `abs`, `max`, `min`, `pow`, `sqrt`, `round`, `floor`, `ceil`.
- `String`: `length()`, `charAt(int)`, `equals(Object)`, `isEmpty()`, `String.valueOf(x)`.
- `NumberFormatException` from parsing.

### J5: static methods and recursion (M24)

Static methods in `Main` (parameters, `void`, return values, overloading, recursion, mutual recursion), static fields with initializers, `final` parameters, `StackOverflowError` at the depth limit.

Built in M24 (readings the documents left open):

- Calls are `name(args)` or `Main.name(args)`; static fields are `name` or `Main.name`, and a local variable or parameter hides a field of the same name (TC-D14). A method may be declared after the code that calls it. An instance method (no `static`) may be declared, and may call other instance methods; calling one from static code is E011. Instance fields arrived with J8a (M37).
- Overloading is rule 7.15 on the declared types (`check/Overloads.kt`, shared with the library): phase 1 identity and widening, phase 2 boxing and unboxing; the most specific wins; two methods with the same parameter types are E004.
- What can run is decided as javac decides it (JLS 14.22), in `check/Flow.kt`: E006 (a method with a result that can end without returning one), E007 (a statement that can never run). A condition counts as `true` or `false` only when it is a constant expression (a literal, a `final` variable with a constant value, an operator on those); `if` is never judged by its condition, so `if (false) { ... }` is fine; `while (false) { ... }` is E007 on its body; a `for` update is not a statement, so a `return` as the last statement of a loop body is fine; one E007 per region (the code after it counts as reachable again).
- `StackOverflowError` has no message (`Outcome.Uncaught.message` is null), as in the JDK. After the `Throw` step there is one `Unwind` step per frame, 200 at the limit, `main` last; the run has no `End` step.

### J6: arrays (M30)

Arrays of any element type and any number of dimensions, `new T[n]`, `new T[n][]`, initializers `{...}` and `new T[]{...}`, `length`, default values, index read and write, enhanced `for`, `ArrayIndexOutOfBoundsException`, `NegativeArraySizeException`, `NullPointerException`. `java.util.Arrays`: `toString`, `deepToString`, `sort` (primitive arrays and `String[]`), `equals`, `fill`, `copyOf`.

Built in M30 (readings the documents left open):

- **Imports.** `Arrays` needs `import java.util.Arrays;` (or `java.util.*;`), as with javac, or the name written in full (`java.util.Arrays.sort(a)`). Without one: `E029`. A program assembled in `FUNCTIONS` mode has no place for an import, so there `E029` says so and names the full form. (`JavaRuntime` remembers the sources it assembled in that mode; the checker gets the flag.) An import is still otherwise accepted and ignored.
- **Messages.** `ArrayIndexOutOfBoundsException` has the JDK's message `Index 3 out of bounds for length 3`; `NegativeArraySizeException` has `-1`. Messages of `NullPointerException` are the interpreter's own, as before. `a.length()`, `n.length` on a non-array, `a.length++` and `a.length = 3` are `E018`/`E013`; `E030` to `E032` are new.
- **Order of evaluation** (JLS 15.26): in `a[i] = v` the array, the index and the value are evaluated first, then the array is checked (`null`, then the bounds): `arr[i++] = i` stores the new `i` (TC-G13). In `a[i] += v` and `a[i]++` the array is checked first and the element is read before the right side runs.
- **Steps.** A write to an element is one `Assign` at `Loc.Element(heapId, index)`. `Step.reads` holds a `Loc.Element` for each element the step read (`a[i]` anywhere in the statement, and the element a for-each round copies); `Arrays.sort` and `Arrays.fill` are one `Op` step each (`name` `sort` or `fill`, `target` the array), and the heap shows the new elements. A for-each round is `Condition(FOR_EACH)` with `text` `int x : nums` and `evaluated` `0 < 3` (the index and the length), then `Declare` of the loop variable in a new `LOOP` scope that is closed at the end of the round; the last check is false. The array expression is evaluated once, before the first check.
- **Heap.** An array gets its `HeapId` when it is made; the inner arrays of `new int[2][3]` get lower ids than the outer one. A run may make 100 000 array elements in all (`Limits.maxArrayElements`, added in M30): more ends the run with `LimitHit(HEAP)`, because real Java would run out of memory.
- **Not built.** `args` of `main` used in the program is "Not supported yet: the args parameter of main". The range forms of `sort` and `fill`, `copyOfRange`, `Arrays.asList` (J9a), `Arrays.stream` (J11b), `clone()` and `toCharArray` (J7) are not built. `println(char[])` and `print(char[])` print the characters, as in Java; `String.valueOf(char[])` waits for J7.
- **Printing an array** gives `[I@` and a number, as in Java; the number is the interpreter's own, so a program that prints one differs from the JDK.

### J7: strings (M34)

- `String`: `length`, `charAt`, `substring` (1 and 2 args), `indexOf` and `lastIndexOf` (`String` or `char`), `contains`, `startsWith`, `endsWith`, `equals`, `equalsIgnoreCase`, `compareTo`, `toUpperCase`, `toLowerCase`, `trim`, `isEmpty`, `concat`, `replace` (char and String forms), `repeat`, `split` (literal separator, and the one pattern `"\\s+"`), `toCharArray`, `intern`, `String.valueOf` (all forms, including `char[]`), `String.join`, `new String(String)`, `new String(char[])`, `String.format`.
- Identity: literals and compile-time constant concatenations are interned; anything built at run time is a new object, **except** where the JDK gives back the same object (decided in M34, checked against JDK 21): `toUpperCase`, `toLowerCase`, `trim`, `replace`, `substring(0)`, `substring(0, length)`, `concat("")`, `repeat(1)`, `toString` and `String.valueOf(String)` return the receiver when nothing changes; an empty result is the interned `""`; `split` with no match gives an array holding the same String. `s + ""`, `String.join`, `String.valueOf(char[])`, `new String(...)` and `sb.toString()` are new objects.
- Exception messages are the JDK 21 ones: `charAt` "Index 3 out of bounds for length 3"; `substring`, `insert`, `delete`, `replace` "Range [a, b) out of bounds for length n"; `StringBuilder.charAt`, `deleteCharAt`, `setCharAt` "Index ... out of bounds ..."; `setLength(-1)` "String index out of range: -1"; `repeat(-1)` `IllegalArgumentException` "count is negative: -1"; `new StringBuilder(-1)` `NegativeArraySizeException` "-1". A `NullPointerException` from a null receiver carries the interpreter's own message (the one documented difference).
- `printf` and `String.format` hand the pattern to the platform's `String.format(Locale.ROOT, ...)` (with `%n` turned into `\n` first), so every conversion the JDK knows works, and `IllegalFormatException`s keep their type and message. `Character` methods exist in `char` and `int` forms. `new StringBuilder(CharSequence)` and `new String()` are accepted.
- `StringBuilder`: constructors (empty, `String`), `append` (any type), `insert`, `reverse`, `deleteCharAt`, `delete`, `setCharAt`, `charAt`, `length`, `toString`, `indexOf`.
- `Character`: `isDigit`, `isLetter`, `isLetterOrDigit`, `isUpperCase`, `isLowerCase`, `isWhitespace`, `toUpperCase`, `toLowerCase`, `getNumericValue`.
- `System.out.printf` and `String.format` with `%d %s %c %b %f %n %%`, optional width, `-` flag, `0` flag for `%d`, and precision for `%f`.
- `StringIndexOutOfBoundsException`.

### J8a: classes and objects (M37)

Several top-level classes in one file. Instance and static fields with initializers, constructors (overloaded, `this(...)`), instance and static methods, `this`, `null`, `private` enforced (other modifiers accepted), `final` fields, `instanceof`, reference casts, arrays of objects, overriding `toString`, `equals`, `hashCode` (with `Object` as the implicit parent), `@Override` accepted. String concatenation and `println` call `toString()`.

Built in M37:

- **Entry class.** The class named `Main` that has a `main`; else the first class that has one. Its static methods are named in frames and steps with the bare name (`square`), the static methods of other classes with the class (`Util.max`), instance methods `Counter.increment`, constructors `new Counter`, and the entry `main` (spec 3.2).
- **Text of an object.** `println`, `print`, `+`, `String.valueOf`, `append`, `printf %s` and `Arrays.toString` ask an object for its text. A class that wrote `toString()` gets a call, with its own `Call`/`Return` steps, before the step that prints (the span is the expression asking). Without one the text is `Name@` and the hash in hex (the hash is the class's `hashCode()` if it wrote one, else `HeapId.n * 31`). In narration an object is "a Counter".
- **`Object`.** A variable of type `Object` holds any object, a `String`, a wrapper (a number or truth value put there is boxed), or an array. `equals`, `hashCode` and `toString` of `Object` exist; a class that wrote its own is the one that runs (found at run time from the object's class). `new Object()` and an array of objects used as an `Object[]` (covariance) are "Not supported yet".
- **Checks.** Two kinds of object that can never be the same (`a == d`, `a instanceof String`, `(Dog) cat`) are an error, as in javac (`==` gives E014, `instanceof` and a cast E003 with a hint). A cast down (`(Dog) animal`) is checked when it runs: `ClassCastException`. Fields of other classes are used with `object.field`; a static field with `Class.field`. Static fields are set before the program starts, a class whose static fields another class's starting values read first (the entry class is first otherwise). A starting value of a static field that makes an object or calls a method is "Not supported yet" (it would need steps before `main`).
- **Overloads** choose by the declared types of the arguments (TC-O11); a class with no constructor accepts only `new X()`.
- **Errors.** E019 private (field, method, constructor), E011 (an instance member or `this` in static code), E009 (no constructor fits, as for methods), E026 (unknown class in `new`), E005 (a `final` field no constructor gives a value), E013 (a `final` field changed), E033, E034, E035 (`toString()`, `hashCode()` or `equals(Object)` without `public`), E012 (variant).

### J8b: inheritance and interfaces (M38)

`extends`, `super(...)`, `super.method()`, `super.field`, overriding with dynamic dispatch, field hiding, `protected`, `abstract` classes and methods, interfaces with abstract and `default` methods and constants, `implements` (several), an interface that extends interfaces, `Interface.super.method()`, upcasts, downcasts, `ClassCastException`, `final` classes and methods, Java's initialization order.

Built in M38:

- **Classes and their parents.** A class has one parent class (`extends`, else `Object`) and any number of interfaces (`implements`); an interface may extend several interfaces. A name that is not a class of the program is E026, or "Not supported yet: class X" when it is a JDK class (`extends Thread`). Cycles are E036, extending a `final` class E037, `extends` of an interface and `implements` of a class E038. A class's objects have the fields of its parents first, then its own; a field of the same name in a child hides the parent's, which stays in the object (the heap card names it `Parent.name`, the child's keeps the bare name, and `Loc.Field` uses the same names). The declared type picks the field (TC-O06); the object picks the method.
- **Finding a member.** A bare name or `object.name` looks in the class, then its parents, then its interfaces (constants). A method call looks at the methods of the class, then its parents, then the interfaces, one per parameter list (the nearest wins), then the ones every `Object` has; the overload is chosen from the declared types (rule 7.15) and **at run time** the object's own class picks the version: the nearest class with a body, else the most specific `default` method. A `private` or `static` method is not looked up again. The frame is named for the class that declares the method that runs (`Animal.describe` for a Dog; `Puppy.sound`).
- **Constructors (rule 4.5).** `New` comes first with every field at its default, so a method the parent's constructor calls sees the child's fields before their starting values (TC-O12). A constructor's frame starts with `this(...)` or `super(...)`, written or added by Java (an added `super()` is called from the constructor's own header line): the parent's constructor runs in a frame inside it (its starting values, then its body), then this class's starting values, then the rest of the body. A parent that writes no constructor has no frame: its starting values (and its own parent's constructor) are done in the child's frame. A class that writes no constructor has no frame either: the parent's constructor and then the child's starting values are done in the frame that made the object (TC-O04, TC-O12; P8 points 1 and 3).
- **`super`.** `super.m()` runs the parent's version without looking again at the object's class; `Shape.super.m()` runs the `default` method of an interface the class implements; `super.field` reads or writes the parent's field. `super.toString()`, `super.equals(o)` and `super.hashCode()` of an `Object` parent give `Name@hash`, the identity comparison and the identity hash.
- **Abstract.** A class with `abstract` methods, and any interface, cannot be created (E020). A class that is not abstract must give a body to every abstract method it inherits (E021); one with an abstract method of its own must itself be `abstract` (E021 again). A method without a body that is not abstract, an abstract one with a body, an interface method with a body and no `default`, and a `default` method with none are E042.
- **Replacing a method.** Same name and parameters: no weaker access (E035, now also for the methods of a parent class and an interface, whose methods are `public`), a return type that is the same or a child of the parent's (E039), not a `final` method (E040). `@Override` on a method that replaces nothing, not even one of `Object`, is E041. `super.m()` of an abstract method is E043.
- **Types.** A child goes where its parent, or an interface it implements, is wanted. The other way needs a cast: `Dog d = animal;` is E027 (javac: incompatible types). A cast, `==` and `instanceof` between a class and an interface are allowed unless the class is `final`; between two classes that are not related they are errors, as in J8a. An array of children used as an array of the parent is "Not supported yet: an array of Dog used as an Animal[]" (it would need `ArrayStoreException`).
- **Not built.** Anonymous classes and generic interfaces (J9a, J11a), `static` and `private` methods in an interface (never supported), nested classes (never), `new Object()` and `byte`, `short`, `float` in an `Object` (as J8a).

### J9a: collections (M43)

- Generic type arguments on the JDK types below, and the diamond `<>`. No user-declared generics.
- `ArrayList`, `LinkedList`, `List`: `add` (1 and 2 args), `get`, `set`, `remove(int)`, `remove(Object)`, `size`, `isEmpty`, `contains`, `indexOf`, `clear`, `addAll`, `iterator`.
- `ArrayDeque`, `Deque`, `Queue`, `Stack`: `push`, `pop`, `peek`, `offer`, `poll`, `add`, `remove`, `addFirst`, `addLast`, `pollFirst`, `pollLast`, `peekFirst`, `peekLast`, `size`, `isEmpty`.
- `HashSet`, `Set`: `add`, `remove`, `contains`, `size`, `isEmpty`, `clear`.
- `HashMap`, `Map`, `Map.Entry`: `put`, `get`, `getOrDefault`, `containsKey`, `containsValue`, `remove`, `size`, `isEmpty`, `keySet`, `values`, `entrySet`, `putIfAbsent`, `getKey`, `getValue`.
- `Iterator`: `hasNext`, `next`, `remove`. Enhanced `for` over any of the above.
- `Arrays.asList`, `List.of`, `Collections`: `sort` (natural order), `reverse`, `max`, `min`, `swap`.
- `ConcurrentModificationException` (fail-fast modification count), `NoSuchElementException`, `IndexOutOfBoundsException`.
- Printing a collection uses Java's format: `[1, 2, 3]`, `{a=1, b=2}`.

Decisions and limits of M43 (the document names the methods above; the build has more of the same family):

- **Imports.** In `types` and `file` mode the learner types the import (`import java.util.*;` or one per class). A collection class, `List`, `Collections` or `Arrays` used without one is `E029` (javac: cannot find symbol).
- **Methods.** Also `addAll(int, Collection)`, `lastIndexOf`, `equals`, `hashCode`, `toString`, `Stack` (`push`, `pop`, `peek`, `empty`, `search`, and the list methods), `Deque` (`element`, `getFirst`, `getLast`, `offerFirst`, `offerLast`, `removeFirst`, `removeLast`, `peekFirst`, `peekLast`; `descendingIterator` is not built), `Map` (`putAll`, `keySet().remove`, `entrySet().iterator()`, `Entry.setValue`), `Set.addAll`, `Collections.sort/reverse/swap/max/min` on a list of `Integer`, `String`, `Character`, `Double`, `Long` or `Boolean`. `keySet`, `values` and `entrySet` are live views. `Collections.sort(list, comparator)`, `list.sort(...)`, `TreeMap` and the like are J9b.
- **Not supported yet:** a collection without `<...>` (a raw type), a wildcard `?`, a cast to a collection type or `instanceof` a collection, and a user class with its own `equals` or `hashCode` as a key or element (`contains`, `indexOf`, `remove`, a hash key: M44).
- **Exceptions.** The JDK's message per class: `ArrayList` `Index 7 out of bounds for length 3`; `LinkedList` `Index: 7, Size: 3`; `Stack` `ArrayIndexOutOfBoundsException` (`Array index out of range: 7`), `EmptyStackException`; `NoSuchElementException`; `UnsupportedOperationException` for `List.of` and `Arrays.asList(...).add`; `ConcurrentModificationException` without a message; `NullPointerException` has the interpreter's own message.
- **Steps.** Rule 4.6: a call that changes a collection gives one `Op` (a hash table also fills `Op.hash`: key, hash, bucket, chain position, collided, replaced, resized-to); reads give none. A collection is created silently (rule 4.5, no `New`). A for-each over a collection is the loop of an array: `Condition(FOR_EACH)`, `Declare`, per element.
- **Hash tables** follow `java.util.HashMap`: spread `h ^ h >>> 16`, 16 buckets, resize when the size passes 0.75 of the capacity (the buckets split in order), append to the chain, a ninth entry in a chain of a table under 64 buckets doubles the table. **Known difference:** a chain of nine or more in a table of 64 or more buckets is a tree in the JDK, whose iteration order differs; the interpreter keeps the chain.
- **Known differences.** `Arrays.asList(array)` copies the array (the JDK writes through to it). An `ArrayDeque` iterator is an approximation of the JDK's under a change inside the loop.

### J9b: hashing internals and ordering (M44)

`RunOptions.hashSteps`. User-defined `equals` and `hashCode` used by `HashMap` and `HashSet`. Table resize. `Comparable`, `Comparator` (as classes), `Collections.sort(list, comparator)`, `list.sort(comparator)`, `TreeMap` (`firstKey`, `lastKey`, plus the `Map` methods), `TreeSet`, `LinkedHashMap`, `LinkedHashSet`, `PriorityQueue`.

Decisions taken in M44 (the library calls the learner's methods with the real `Call`/`Return` steps, in the order and number the JDK uses):
- A class may write `implements Comparable<T>` or `implements Comparator<T>`; `compareTo(T)`/`compare(T, T)` must be `public int` (`E035`, `E039`), and a missing one is `E021`. Other generic interfaces, raw `Comparable`/`Comparator`, and `Comparator.reversed`/`thenComparing`/`Collections.reverseOrder` are "Not supported yet" (J11a).
- `HashMap`/`HashSet` call the learner's `hashCode()`, then `equals(Object)` only when the hashes are equal (the key given is the receiver); `list.contains/indexOf/remove(Object)` call `o.equals(element)`; `Object.equals`/`hashCode` of an object without them are identity.
- `TreeMap`/`TreeSet` are a port of the JDK's red-black tree (`compare(key, node.key)` per level; the first key put in an empty map is compared with itself); `Collections.sort`/`list.sort` use the JDK's TimSort (`Arrays.sort`), so the number of `compare`/`compareTo` calls equals the JDK's. `PriorityQueue` is the JDK's binary heap (`siftUp`, `siftDown`, `removeAt`, `heapify`); it prints and iterates in array order.
- `Collections.sort(list)` of a class that is not `Comparable` is `E047`; at run time it is a `ClassCastException` with the JDK's message.
- `String.hashCode()`, `Integer/Long/Double/Boolean/Character.compare(a, b)`, `x.compareTo(y)` (a `Character` gives the difference of the codes, as the JDK does) and `x.hashCode()` are available.
- Tree bins are not built. `TreeMap.firstEntry`, `pollFirstEntry`, `headMap` and so on are "Not supported yet".

### J10: exceptions (M48)

`try` / `catch` / `finally`, multi-catch `A | B`, `throw`, `throws`, checked-exception checking, the hierarchy `Throwable` > `Exception` > `RuntimeException` and `Error`, built-ins `ArithmeticException`, `ArrayIndexOutOfBoundsException`, `StringIndexOutOfBoundsException`, `IndexOutOfBoundsException`, `NullPointerException`, `ClassCastException`, `NumberFormatException`, `IllegalArgumentException`, `IllegalStateException`, `UnsupportedOperationException`, `ConcurrentModificationException`, `NoSuchElementException`, `StackOverflowError`, `IOException` (as a checked type to declare and throw). Custom exception classes. `getMessage()`.

**Built in M48** (decisions where this section and the catalog leave a point open; each follows the JDK and javac):

- The library exception types are classes the checker builds itself (`check/ExceptionClasses.kt`, 26 types with their packages), with `()` and `(String)` constructors and the methods `getMessage()` and `getLocalizedMessage()`. A learner class extends them with the J8b rules. `IOException` and every type outside `java.lang` need their `import` (E029 without it) or the full name `java.io.IOException`.
- `new X(...)` of a library exception makes the object with no `New`, `Call` or `Return` step; the `Throw` step is the first event. `Throwable.toString()` and printing an exception give `java.lang.X: message` (a learner's class: its own name).
- Event order: `Return` comes before `Finally`; a frame's `Finally` comes before that frame's `Unwind`. The `Catch` step's `typeName` is the type written in the `catch` that matched, and it sits on the `catch` line, with the catch variable in a `CATCH` scope.
- `Frame.handlers`: one `Handler(tryLine, catches, hasFinally)` for each `try` the frame is inside. In a `catch` body it becomes `Handler(tryLine, [], true)` (removed when there is no `finally`), the same in the `finally` block, and it is removed when the whole `try` is left.
- A pending `break`, `continue`, `return` or exception is resumed after the `finally`, unless the `finally` itself leaves abruptly (then it replaces it, TC-X03).
- E006 and E007 follow JLS 14.22 for `try` and `throw`. A catch parameter that is effectively final, rethrown with `throw e`, throws only what the `try` can throw (precise rethrow).
- Not supported yet (reported as such): try-with-resources, an exception with a cause (`new X("m", cause)`), `getCause()`, `printStackTrace()`, `getStackTrace()`, `addSuppressed`. The `throws` clause of an overriding method is not compared with the overridden one.

### J11a: lambdas (M50)

Lambdas with expression or block bodies; user-declared functional interfaces; `Runnable`, `Comparator`, and `java.util.function`: `Predicate`, `Function`, `BiFunction`, `Consumer`, `BiConsumer`, `Supplier`, `UnaryOperator`, `BinaryOperator`. Anonymous classes that implement an interface. Method references (`Type::staticMethod`, `object::method`, `Type::instanceMethod`, `Type::new`). The effectively-final rule. `Iterable.forEach`, `Map.forEach`, `Collection.removeIf`, `List.sort`, `Comparator.comparing`, `thenComparing`, `reversed`, `reverseOrder`, `naturalOrder`.

**Built in M50** (decisions where this section, rule 4.4 and `curriculum/stage-11.md` left a point open; each follows the JDK and javac):

- **A lambda is a value, `FuncV`**, of a functional interface: `Runnable`, `Predicate<T>`, `Function<T,R>`, `BiFunction<T,U,R>`, `Consumer<T>`, `BiConsumer<T,U>`, `Supplier<T>`, `UnaryOperator<T>`, `BinaryOperator<T>`, `Comparator<T>`, or an interface of the program with exactly one method to write (no type parameters). The `java.util.function` ones need their `import` (E029). A lambda gets its types from the type it is stored in, passed to or returned as (`check/Functional.kt`); a call whose method is chosen by the lambda's number of names (`thenComparing(f)` against `thenComparing(c)`) picks by that number. It is on the heap as a `FuncObj` the first time a snapshot shows it, with `captured` listing the variables it kept.
- **Making a lambda, a method reference or an anonymous object (apart from its `New`) is no step.** A run of a lambda is a call: `Call` on the line of its names, a frame named `lambda` with its names in `PARAMETERS` and the variables it captured in a `LAMBDA` scope, the body's steps, and `Return` on the `return` line, on the closing brace of a body that ends without one, or, for a lambda with no body, on the lambda's own last line (a lambda with no body that gives nothing back, as `s -> System.out.println(s)`, gives `Call`, `Print`, `Return`). The value is turned into the interface's return type (an `Integer` for `Function<Integer,Integer>`, a primitive for `Predicate`).
- **Captured variables are copies**, taken when the lambda is made (a variable of the method around it, a parameter of an outer lambda, a for-each variable of this round). `this` is kept too, so a lambda uses the fields and methods of the object around it. E024 judges each use at the end of the method, when every change to the variable is known.
- **A method reference** (`String::length`, `Main::cost`, `Pet::age`, `System.out::println`, `obj::method`, `this::method`, `Pet::new`) is checked as the lambda it stands for (the static method first, then the method of the first value) and runs with no frame and no `Call` or `Return` of its own: the method it names gives its own `Call` and `Return` (a library method none), on top of the caller's frame. One that fits no method of the interface is E054.
- **Anonymous classes** are named `Main$1`, `Main$2`, ... in the order they are written (the frame is `Main$1.ok`, the heap card `Main$1`); the object gets a `New` step, then an `Assign` for each field written with a starting value, and no constructor `Call` (rule 4.5 for a class with no constructor), before the statement's own step. An anonymous class may use its own fields and the static fields and methods of the class around it. A local variable of the method around it, or a field of the object around it, is "Not supported yet: an anonymous class that uses a variable of the method around it, or a field of the object around it"; so is a class instead of an interface with values for its constructor, and a lambda for an interface of the program that has a `default` method.
- **Library functions.** `list.forEach`, `set.forEach`, `map.forEach((k, v) -> ...)` (the `ArrayList` rule: by position, `ConcurrentModificationException` at the end if the list changed), `removeIf` (the test on every value first, then one `Op`), `list.sort`, `Collections.sort(list, c)` and `TreeMap`/`TreeSet`/`PriorityQueue` with a lambda comparator (the JDK's own TimSort and tree code, so the comparisons come in the JDK's number and order), `Comparator.comparing(f)`, `c.reversed()`, `c.thenComparing(c2)`, `c.thenComparing(f)`, `c.thenComparing(f, c2)`, `Comparator.naturalOrder()`, `Comparator.reverseOrder()`, `Collections.reverseOrder()` and `Collections.reverseOrder(c)`. The comparators the library makes are values with no frame; the learner's key function or comparator they call gives its own `Call` and `Return` each time (stage-11 point 8). `Comparator.comparing(f, c)`, `comparingInt` and the like are "Not supported yet".
- **A chain that starts with a lambda** (`Comparator.comparing(n -> n % 10).thenComparing(...)`, as `Comparator.comparing(n -> ...).reversed()`) is E051, as javac refuses it; with a type written (`(Integer n) -> ...`), a method reference, or a target type (`Comparator<Integer> c = Comparator.comparing(n -> n % 10)`, `list.sort(Comparator.comparing(n -> ...))`) it is accepted (stage-11 point 10).

### J11b: streams and Optional (M51)

- Sources: `collection.stream()`, `Arrays.stream(array)`, `Stream.of(...)`, `IntStream.range`, `IntStream.rangeClosed`.
- Intermediate: `filter`, `map`, `mapToInt`, `mapToObj`, `boxed`, `sorted` (0 and 1 arg), `distinct`, `limit`, `skip`, `peek`.
- Terminal: `forEach`, `collect`, `reduce` (2-arg form), `count`, `sum`, `min`, `max`, `average`, `anyMatch`, `allMatch`, `noneMatch`, `findFirst`, `toList`.
- `Collectors`: `toList`, `toSet`, `joining` (0 and 1 arg), `groupingBy` (1 arg, and with `counting()`), `counting`, `toMap` (2 args).
- `Optional`: `of`, `empty`, `ofNullable`, `isPresent`, `isEmpty`, `get`, `orElse`, `orElseGet`, `map`, `filter`, `ifPresent`. `OptionalInt.getAsInt`, `OptionalDouble.getAsDouble`.

**Built in M51** (decisions where this section, rule 4.10 and `curriculum/stage-11.md` points 3 to 7 and 12 to 14 left a point open; each follows the JDK, and the 42 Watch, Predict and Trace programs of Days 142 to 148 run with exactly the step counts P11 counted):

- **A stream is a value that does nothing yet** (`PipeV`, on the heap as a `PipeObj` the first time a snapshot shows it). `list.stream()` reads the collection when a terminal operation runs, not when the stream is made (as the JDK does). Each stage call makes a new stream and uses up the one it was called on; using a stream a second time is `IllegalStateException: stream has already been operated upon or closed`. A terminal operation puts the stream on the heap with every stage and the terminal's name in `stages` and `done = false`, then `done = true` at the end; `Event.Pipe.stage` is the index into that list (the terminal stage is the last).
- **The pipeline runs as the JDK runs it**: a chain of sinks, one source value at a time through every stage (`filter`, `map`, `mapToInt`, `mapToObj`, `boxed`, `peek`, `distinct`, `skip`, `limit`), and `sorted` holds every value (`HOLD`) until the source is empty, sorts them with the JDK's own sort (the learner's comparator is called as often, and in the order, the JDK calls it) and sends them on. A pipeline with a `limit`, or a `findFirst` or `...Match` at its end, asks before each source value whether the stream was told to stop (`cancellationRequested`); `sorted` releases its values only while the stages after it have not asked to stop (so `sorted().limit(2)` over four values sends two).
- **One `Pipe` step per value at each stage it reaches, on the line of the method name of that stage.** Actions: `filter` `PASS` or `DROP`; `map`, `mapToInt`, `mapToObj`, `boxed` `MAP` (`output` is the new value); `peek`, `distinct`, `skip`, `limit` `PASS` or `DROP` (`limit` and `skip` drop what they do not let on; `distinct` drops a value seen before; `peek` is `PASS`); `sorted` `HOLD`; the terminal stage `COLLECT` for every value it takes in, whatever the operation (`toList`, `collect`, `forEach`, `reduce`, `count`, `sum`, `min`, `max`, `average`, `anyMatch` including the value that says no, `findFirst`). A stage given a lambda gives the lambda's `Call`, body and `Return` first, its `Pipe` step after them; a method reference to a method of the program gives the method's own `Call` and `Return` first, then the `Pipe` (stage-11 point 4: after, not before).
- **`STOP`** is one step, on the line of the stage that asked for the stop (`limit`, or the terminal `anyMatch`, `allMatch`, `noneMatch`, `findFirst`), given only when values are still waiting, at the source or in `sorted` (stage-11 point 5): after the last value's own `Pipe`. `input` is the first value that never started. A stop with nothing waiting gives no step.
- **The JDK's shortcuts** (stage-11 point 6): `count()` of a stream whose size is known (a collection, an array, `Stream.of`, a range, through `map`, `peek`, `sorted`, `boxed`, `skip` and `limit`, not through `filter` or `distinct`) runs no stage and gives no `Pipe` step; `sorted()` after a source that is already in natural order (a range, a `TreeSet`, the keys of a `TreeMap`) or an earlier `sorted()` does nothing, as `distinct()` after a source of distinct values (a set, a range, an earlier `distinct()`). A stage that does nothing gives no step. A `count()` that runs no stage gives no step either, but a stream that was already shown (stored in a variable) is put on the heap again with `count` as its last stage and `done = true`, so the next step shows it finished (M52); one never shown stays off the heap. After `sorted(comparator)` the values are no longer known to be in natural order, so a later `sorted()` sorts.
- **Collectors** are `Collectors.toList()` (an `ArrayList`), `toSet()` (a `HashSet`), `joining()` and `joining(sep)`, `counting()` (a `Long`), `groupingBy(f)` (a `HashMap` of `ArrayList`s, the keys in the table's order), `groupingBy(f, downstream)` with any collector of this list, and `toMap(k, v)` (`IllegalStateException: Duplicate key ...`). They exist only inside `collect(...)`: the checker types each with the type of the stream's values (`collectorOf`); a collector anywhere else is "Not supported yet". `Stream.toList()` gives a list that cannot change (`UnsupportedOperationException`).
- **`Optional`, `OptionalInt`, `OptionalDouble`** are boxes (`BoxObj`, `value` null for an empty one) printed `Optional[x]`, `Optional.empty`, `OptionalInt[5]`, `OptionalDouble[2.5]`; `get`, `getAsInt`, `getAsDouble` and `orElseThrow` of an empty one throw `NoSuchElementException: No value present`. `max` and `min` of a stream (with a comparator) compare the largest so far with each new value, the earlier one staying on a tie (`BinaryOperator.maxBy`); `reduce` with one argument is built too, as are `findAny`, `IntStream.toArray`, `IntStream.reduce` and `Optional.orElseThrow()`.
- **Types.** `Stream<T>`, `IntStream`, `Optional<T>`, `OptionalInt` and `OptionalDouble` can be written as types (E029 without their import: `java.util.stream.*` or the class, `java.util.*` for `Optional`). The result type of `map`, `mapToObj`, `Optional.map`, `groupingBy`'s and `toMap`'s functions is what their lambda returns (all its `return`s agree, boxed; numbers of several kinds give the widest): a lambda checked against a `Function<T, ?>` collects the types of its returns (`JType.INFER`). The lambdas of an `IntStream` take and give `int` (`IntPredicate`, `IntUnaryOperator`, `IntBinaryOperator`, `IntFunction`, `ToIntFunction`, `IntConsumer` exist inside the checker only: a program cannot name them). No new error code: a wrong type in a stage is E003, E002, E009 or E018 as anywhere else (all checked against javac); a block lambda for `map` that can end without `return` is E006 ("This lambda must give a value back on every path.").
- **Not built, reported as "Not supported yet"**: `flatMap`, `Stream.iterate`, `generate`, `empty`, `IntStream.of`, `empty`, `iterate`, `mapToLong`, `mapToDouble`, `DoubleStream`, `LongStream`, `Arrays.stream` of a `double[]` or a range, `Collectors.mapping`, `partitioningBy`, `summingInt`, `averagingInt`, `toMap` with three or four arguments, `groupingBy` with a map factory, `collect` with three arguments, a `Collector` held in a variable, `Optional.ifPresentOrElse`, `or`, `flatMap`, `stream`, a conditional between two `Optional`s (`c ? Optional.of(1) : Optional.empty()`, "?: with two different kinds of value"), `Stream.of()` with no values, and explicit type arguments (`Stream.<Integer>of()`, a syntax error today).

---

## 7. Java semantics that must match exactly

Each item is covered by at least one catalog case.

1. `int` and `long` arithmetic wraps on overflow. `int * int` is computed in `int` even when assigned to a `long` (TC-A08, TC-D18).
2. Integer `/` truncates toward zero; `%` takes the sign of the left operand (TC-A02). Integer division by zero throws; floating division by zero gives `Infinity` or `NaN` (TC-A10, TC-X00).
3. Binary numeric promotion: `byte`, `short`, `char` become `int`; then `long`, `float`, `double` as needed (TC-A13, TC-A21).
4. Compound assignment includes an implicit cast to the variable's type (TC-A07).
5. Operands are evaluated left to right; the left operand's value is captured before the right operand runs (TC-A06, TC-A17). Array index expressions are evaluated before the right-hand side (TC-G13). Arguments are evaluated left to right (TC-D07).
6. `&&` and `||` short-circuit; `&` and `|` do not (TC-A11).
7. String concatenation converts left to right (TC-A04). `null` becomes `"null"` (TC-H07).
8. `double` and `float` print as `Double.toString` / `Float.toString` do (TC-A10, TC-A21). Use the platform's `toString()`; lesson content avoids values whose shortest representation is debatable.
9. Scope: a local cannot be redeclared while another local of that name is in scope (TC-E11); it disappears at the end of its block (TC-B06, TC-C23, TC-E07, TC-E08); a local may hide a field (TC-D14).
10. Definite assignment before use (TC-E12).
11. `switch` falls through; `default` may be anywhere (TC-B04).
12. A dangling `else` binds to the nearest `if` (TC-B02).
13. Labeled `break` and `continue` (TC-C12, TC-C13).
14. Pass-by-value for primitives and for references (TC-D02, TC-G04, TC-O02, TC-H04).
15. Overload resolution happens at compile time on declared types: exact match, then widening, then boxing (TC-D06, TC-O11). `check/Overloads.kt` does this in Java's two phases (identity and widening; then boxing and unboxing), the most specific wins. It was built in M11 for the library and is reused for user methods in M24.
16. Wrapper identity: `Integer.valueOf` caches -128..127 (TC-A15, TC-K12).
17. String identity: literals and constant expressions are interned (TC-H01).
18. Dynamic dispatch for methods, static binding for fields (TC-O05, TC-O06). An overridden method called from a parent constructor sees default field values (TC-O12). Constructor and initializer order (TC-O04).
19. `finally` semantics, including `return` (TC-X03).
20. `HashMap`: `hash = h ^ (h >>> 16)`, initial table 16, resize to double when size exceeds 0.75 x capacity, entries keep their relative order on resize, new entries append to the bucket chain, no tree bins. `HashSet` is a `HashMap` underneath. Iteration is bucket by bucket (TC-K03, TC-K04, TC-K05, TC-K07, TC-K10, TC-K11).
21. Hash codes: `String` (s[0]*31^(n-1) + ...), `Integer` (the value), `Character` (the code), `Boolean` (1231 / 1237), `Long` ((int)(v ^ (v >>> 32))), `Double` (bits ^ (bits >>> 32)).
22. `ArrayList` iterators are fail-fast (TC-K02). `Collections.sort` is stable (TC-K09).
23. Streams are lazy and pull one element at a time; `sorted` buffers; `limit`, `findFirst`, `anyMatch` stop early (TC-L04, TC-L05, TC-L10).

Documented differences from real Java (lessons must not depend on these, and the differential test compares only the exception type for them):

- An object without `hashCode()` gets a deterministic identity hash (its `HeapId.n * 31`). Without `toString()` it prints `TypeName@` plus that hash in hex.
- `NullPointerException` and `ClassCastException` messages are our own: `Cannot call speak() because d is null.` A null wrapper that is unboxed says `Cannot call intValue() because count is null.`; `Double.parseDouble(null)` says `Cannot parse null text.`
- `NumberFormatException` and `StringIndexOutOfBoundsException` carry the JDK 21 message text. Tests compare it with the JDK, not with the phone's runtime.
- A library call that throws emits an ordinary `Throw` step whose span and line are the call's. The exception object is created after any String objects the call made, so its `HeapId` is not always 1.
- A call statement that only reads (`Math.max(1, 2);`) emits no step, except an instance call on a `String` or `StringBuilder`, which makes the "thrown away" `Op` step of rule 4.6.
- A class's text without `toString()` is `Name@` plus a deterministic hash (see above), and an `Object` that is a class of the program gets a call when its text is asked for; the JDK's hash differs, so lessons never print one.
- The call depth limit is 200 frames, far below a real JVM. A run that ends in `StackOverflowError` in the JDK and in the interpreter is the same run for the JDK comparison (V13, `CatalogTest`, the on-device check): how deep each went and the JDK's missing message are not compared, and of what was printed before the crash the shorter text must be the start of the longer one (decided by the user, M24).
- One String holds at most 10,000 characters (`Limits.maxTextChars`). A longer text is cut there and the run stops with `LimitHit(TEXT)`; real Java would go on until `OutOfMemoryError`.

---

## 8. Diagnostics

### 8.1 Behaviour

- A syntax error stops parsing: exactly one `SYNTAX` diagnostic is returned.
- Otherwise the checker reports every `COMPILE` error it finds, up to 10, in source order.
- `UNSUPPORTED` wins over everything: if the feature scan (section 11) finds an unsupported feature, only `UNSUPPORTED` diagnostics are returned (one per distinct feature, up to 5).
- Messages are one plain sentence. `hint` is an optional second sentence.

### 8.2 Error catalog

| Code | Kind | Message template | Catalog |
|---|---|---|---|
| S001 | SYNTAX | `Missing ';' at the end of this statement.` | TC-E01 |
| S002 | SYNTAX | `A '{' is never closed.` / `This '}' has no matching '{'.` | TC-E02 |
| S003 | SYNTAX | `Java did not expect {found} here.` hint: `Expected {expected}.` | TC-E05 |
| S004 | SYNTAX | `This text is missing its closing ".` | TC-E03 |
| S005 | SYNTAX | `A char holds exactly one character.` hint: `Use double quotes for text.` | TC-E04 |
| E001 | COMPILE | `There is no variable named {name} here.` hint: `{name} was declared in a block that ended on line {n}.` or `Did you mean {similar}?` | TC-E06, E07, E08 |
| E002 | COMPILE | `{from} does not fit into {to} without a cast.` hint: `Write ({to}) in front if losing data is fine.` | TC-E09 |
| E003 | COMPILE | `{from} cannot be used where {to} is needed.` | TC-E10 |
| E004 | COMPILE | `{name} is already declared on line {n}.` | TC-E11 |
| E005 | COMPILE | `{name} might not have a value yet when this line runs.` | TC-E12 |
| E006 | COMPILE | `This method must return {type} on every path.` | TC-E13 |
| E007 | COMPILE | `This line can never run.` | TC-E14 |
| E008 | COMPILE | `{name} is void: it gives nothing back, so there is no value to use here.` | TC-E15 |
| E009 | COMPILE | `No version of {name} takes ({argTypes}).` hint: `Available: {signatures}.` | TC-E16, E26 |
| E010 | COMPILE | `There is no method named {name}.` hint: `Did you mean {similar}?` | TC-E16 |
| E011 | COMPILE | `{name} is not static, so static code cannot use it without an object.` | TC-E17 |
| E012 | COMPILE | `A void method cannot return a value.` / `This method must return {type}.` / (a constructor, M37) `A constructor cannot return a value.` | TC-E18 |
| E013 | COMPILE | `{name} is final. It cannot be changed.` | TC-E19 |
| E014 | COMPILE | `{op} does not work on {left} and {right}.` | TC-E20 |
| E015 | COMPILE | `A condition must be true or false, but this is {type}.` hint (when the condition is an assignment): `= stores a value. Use == to compare.` | TC-E21 |
| E016 | COMPILE | `{keyword} only works inside a loop.` (`break`: `inside a loop or switch`) | TC-E22 |
| E017 | COMPILE | `{thing} appears twice.` | TC-E23 |
| E018 | COMPILE | `{type} has no {method or field} named {name}.` hint: `Did you mean {similar}?` | TC-E24 |
| E019 | COMPILE | `{name} is private in {class}.` | TC-E26 |
| E020 | COMPILE | `{class} is abstract. It cannot be created with new.` (an interface: `{class} is an interface. It cannot be created with new.`) hint: `Make an object of a class that extends or implements it.` | TC-E27 |
| E021 | COMPILE | `{class} must implement {method} from {interface}.` hint: `Write {method} in {class}, or declare {class} abstract.` (a class with an abstract method of its own: `{class} has the abstract method {method}, so {class} must be declared abstract.`) | TC-E27 |
| E022 | COMPILE | `{exception} is a checked exception.` hint: `Catch it, or add throws {exception} to the method.` | TC-E28 |
| E023 | COMPILE | `This catch can never run: {parent} above already catches {child}.` | TC-E28 |
| E024 | COMPILE | `A lambda can only use local variables that never change.` hint: `{name} changes on line {n}.` Reported at each use of the variable inside a lambda (javac: local variables referenced from a lambda expression must be final or effectively final); a for-each variable, a parameter, and a variable given its one value later are effectively final unless written to again; a lambda that writes to one is told on that line (M50); a variable declared outside a loop that gets a value inside it, where that assignment can come round again (no `break` or `return` right after it), is not effectively final either, wherever the lambda stands (M52: `int x; for (...) { x = i; run(() -> x); }`, as javac) | TC-E29, J11a (M50) |
| E050 | COMPILE | `This lambda has {n} name(s), but {Interface}'s method takes {m} value(s).` hint: `Write {m} name(s) before the arrow, as in n -> ... or (a, b) -> ....` (javac: incompatible parameter types in lambda expression; M50) | J11a (M50) |
| E051 | COMPILE | `Java cannot tell what kind of value {name} is here.` hint: `Write its type, as in (Integer {name}) -> ..., or use a method reference such as Integer::intValue.` (javac: a `Comparator.comparing(n -> ...)` that starts a chain, `.reversed()` or `.thenComparing(...)`, types `n` as `Object`; M50) | J11a (M50) |
| E052 | COMPILE | `{type} is not an interface with one method to write, so a lambda cannot stand for it.` hint: `A lambda goes where Runnable, Predicate, Function, Comparator or an interface of yours with one method is wanted.` (javac: incompatible types: {type} is not a functional interface; M50) | J11a (M50) |
| E053 | COMPILE | `{method} gives nothing back, so this lambda must do something, not work out a value.` hint: `Write a call or an assignment after the arrow, or use { } with a statement.` (javac: bad return type in lambda expression; M50) | J11a (M50) |
| E054 | COMPILE | `{Type::name} does not fit {Interface<...>}.` hint: `Check the name, and how many values the method takes.` (javac: invalid method reference; M50) | J11a (M50) |
| E026 | COMPILE | `There is no type named {name}.` hint: `Did you mean {similar}?` | TC-E25 |
| E027 | COMPILE | `{from} is not always a {to}.` hint: `Add a cast: ({to}).` (a parent class, interface or `Object` where a child class is wanted, with no cast; M38) | TC-E27 |
| E028 | COMPILE | `This number is too large for int.` hint: `Add L to make it a long.` | TC-E30 |
| E029 | COMPILE | `{class} needs an import.` hint: `Add import java.util.{class}; above the class.` In `FUNCTIONS` mode, which has no place for an import: `{class} needs an import, and this exercise has no place for one.` hint: `Write java.util.{class} in full where you use it, or use a loop instead.` | J6 (M30) |
| E030 | COMPILE | `{type} is not an array, so [ ] does not work on it.` | J6 (M30) |
| E031 | COMPILE | `A { } list can only fill an array, but this is {type}.` | J6 (M30) |
| E032 | COMPILE | `A for-each loop needs an array or a collection to go through, but this is {type}.` (until M43: `... needs an array to go through ...`) | J6 (M30), J9a (M43) |
| E033 | COMPILE | `this(...) can only be the first statement of a constructor.` (`super(...)` the same, M38) | J8a (M37) |
| E034 | COMPILE | `A constructor cannot call itself.` hint: `Follow the this(...) calls: they must end at a constructor that does not call another.` | J8a (M37) |
| E035 | COMPILE | `{name}() replaces a method of Object, so it must be public.` hint: `Write public in front of it.` (javac: attempting to assign weaker access privileges; for `toString()`, `hashCode()` and `equals(Object)`). From M38 also for a method that replaces one of a parent class or an interface: `{name}() replaces a public method of {class}, so it must be public.` (`protected`: `... so it must be protected or public.`; package access: `... so it cannot be private.`) | J8a (M37), J8b (M38) |
| E036 | COMPILE | `{class} cannot extend itself, even through other classes.` hint: `Follow the extends and implements: they must never lead back to {class}.` (javac: cyclic inheritance) | J8b (M38) |
| E037 | COMPILE | `{class} is final. No class can extend it.` hint: `Take final away from {class}, or do not extend it.` | J8b (M38) |
| E038 | COMPILE | `{name} is an interface, so a class cannot extend it.` hint: `Write implements {name} instead of extends {name}.` / `{name} is a class, so it cannot be implemented.` hint: `Write extends {name}, and a class can extend only one.` / `... so it cannot be extended by an interface.` hint: `An interface can only extend interfaces.` | J8b (M38) |
| E039 | COMPILE | `{method} must give back {type}, as the {method} of {class} does, not {type}.` hint: `Use the same return type as the method it replaces.` | J8b (M38) |
| E040 | COMPILE | `{method} is final in {class}, so it cannot be replaced.` hint: `Take final away in {class}, or use another name.` | J8b (M38) |
| E041 | COMPILE | `{method} has @Override, but no parent class or interface has a method like it.` hint: `Check the name and the parameter types against the parent's method.` Reported on the annotation. | J8b (M38) |
| E042 | COMPILE | `{method} has no body.` hint: `Give it { }, or write abstract in front of it.` / `{method} is abstract, so it cannot have a body.` / `{method} is in an interface, so it needs default to have a body.` / `{method} is a default method, so it needs a body.` | J8b (M38) |
| E043 | COMPILE | `{method} is abstract in {class}, so super cannot run it.` hint: `Only a method with a body can be called with super.` | J8b (M38) |
| E044 | COMPILE | `A collection holds objects, so {type} cannot be its type argument.` hint: `Write {Wrapper} instead of {type}.` (javac: unexpected type, required reference) | J9a (M43) |
| E045 | COMPILE | `{name} takes {n} type argument(s), but {m} {was/were} given.` hint: `Write Map<String, Integer>, with a type for the key and one for the value.` (javac: wrong number of type arguments) | J9a (M43) |
| E046 | COMPILE | `<> can only be written after new, as in new ArrayList<>().` hint: `Write the type between the brackets here: List<Integer>.` (javac: illegal start of type) | J9a (M43) |
| E047 | COMPILE | `<list> cannot be put in order: <Element> has no order of its own.` hint: `Make <Element> implement Comparable<<Element>>, or pass a Comparator as a second value.` (javac: no suitable method found for sort) | J9b (M44) |
| E048 | COMPILE | `{exception} is a checked exception, but nothing in this try can throw it.` hint: `Put the code that throws it inside the try, or take this catch away.` (javac: exception {exception} is never thrown in body of corresponding try statement; only for a checked exception that is not `Exception` or `Throwable`; M48) | J10 (M48) |
| E049 | COMPILE | `{child} is a kind of {parent}, so they cannot be listed together.` hint: `Keep only {parent}.` (javac: Alternatives in a multi-catch statement cannot be related by subclassing; M48) | J10 (M48) |
| H001 | HARNESS | `The tests need a variable named {name} declared in main.` | section 10.1 |

E025 is unassigned. E022, E023, E048 and E049 are built (J10, M48); E024 and E050 to E054 are built (J11a, M50). "Did you mean" uses edit distance of 2 or less against names in scope.

Catalog `diag` checks assert kind, code and line only. Message text is asserted by separate unit tests in `check/` for one example per code.

### 8.3 Unsupported features

`UNSUPPORTED` diagnostics have `code = "U"`, `feature` set to the display name, and `message = "Not supported yet: {feature}."` The app adds its own fixed sentence: "This is not a mistake in your code."

**Features of a later level** are reported with these names until their level is implemented (a milestone removes the entries it implements from the "not yet" list):

| Feature name | Arrives |
|---|---|
| `while loop`, `do-while loop`, `for loop`, `break`, `continue`, `labels` | J2 |
| `byte`, `short`, `float`, `wrapper types (Integer, Double, ...)`, `Math methods`, `String methods` (named as `String.length()` etc.) | J1b |
| `methods other than main`, `static fields` | J5 |
| `arrays`, `for-each loop` | J6 |
| `StringBuilder`, `printf / String.format` | J7 |
| `classes and objects (new)`, `instanceof` | J8a |
| `inheritance (extends)`, `abstract classes`, `interfaces` | J8b |
| `collections (List, Set, Map, Queue)`, `generic type arguments (<...>)` | J9a |
| `Comparable / Comparator`, `TreeMap`, `LinkedHashMap`, `PriorityQueue` | J9b |
| `try / catch / finally`, `throw`, `throws` | J10 |
| `lambda expressions`, `method references (::)`, `anonymous classes` | J11a |
| `streams`, `Optional` | J11b |

**Features that are never supported** (TC-U01 to TC-U15 and more):

| Feature name | Detected by |
|---|---|
| `Scanner (keyboard input)` | type `Scanner`, or `System.in` |
| `var (type inference for locals)` | `var` as a local type |
| `switch with arrows (->)` | `->` after a `case` label; also `switch` used as an expression |
| `text blocks (triple quotes)` | `"""` |
| `records` | `record` declaration |
| `enum types` | `enum` declaration |
| `classes declared inside another class` | a class, interface or enum declaration inside a class body or a method |
| `declaring your own generic class or method (<T>)` | type parameters on a user class, interface or method |
| `varargs (...)` | `...` in a parameter list |
| `instanceof with a pattern variable` | `instanceof Type name` |
| `threads` | `Thread`, `synchronized`, `volatile`, `ExecutorService`, `wait`, `notify` |
| `try-with-resources` | `try (` |
| `random numbers (Math.random, Random)` | `Math.random`, type `Random` |
| `the clock (System.currentTimeMillis, nanoTime)` | those calls |
| `System.exit` | that call |
| `package declarations` | `package` |
| `annotations` | any `@Name` except `@Override`, `@FunctionalInterface`, `@SuppressWarnings` (those are ignored) |
| `initializer blocks` | `{ ... }` or `static { ... }` directly in a class body |
| `static or private methods in interfaces` | those modifiers in an interface body |
| `hex, octal and binary number literals` | `0x`, `0b`, leading `0`, `_` in numbers |
| `unicode escapes (\u....)` | `\u` |
| `assert` | `assert` |
| `printStackTrace` | that call (it writes to the error stream) |
| `regular expressions` | `matches`, `replaceAll`, `Pattern`, or a `split` pattern other than a literal or `"\\s+"` |
| `class {Name}` | a JDK class that is not modelled (TC-U12) |
| `{Type}.{method}()` | a real JDK method of a modelled class that is not implemented (TC-U13) |

To tell a real-but-unmodelled JDK member from a typo, `:interp-java` ships two resource files generated once from the JDK by a test-source generator (`JdkNamesGenerator`): `jdk-classes.txt` (simple names of all public classes in `java.lang`, `java.util`, `java.util.function`, `java.util.stream`, `java.time`, `java.io`, `java.math`) and `jdk-members.txt` (`Type.member` for every public member of every modelled class). A name found there is `UNSUPPORTED`; a name not found there is a typo (`E018` or `E026`).

---

## 9. Test catalog

A case's `level` is the level of its topic, not a promise that it is rejected before that level. A case that uses nothing beyond an earlier level (TC-H06 uses only `length` and `charAt`, both J1b; TC-H07 only concatenation) runs as soon as those features exist. `FeatureScannerTest` lists these cases and checks their recorded output.

The catalog lives in `docs/catalog/`, one file per level: `J1a.md`, `J2.md`, `J1b.md`, `J5.md`, `J6.md`, `J7.md`, `J8a.md`, `J8b.md`, `J9a.md`, `J9b.md`, `J10.md`, `J11a.md`, `J11b.md`, `UNSUPPORTED.md`. There are 172 cases. Every program was compiled and run with JDK 21; the recorded `stdout`, exception types, exception messages and javac error lines are the real ones.

**The catalog files are the test data.** The builder does not retype them into Kotlin. `CatalogTest` in `:interp-java` parses the markdown files at test time (path passed as a system property by Gradle) and runs every case whose level is in `IMPLEMENTED_LEVELS`, a constant that each interpreter milestone extends. It lives in `CatalogParser` (test sources of `:interp-java`), so that `CatalogTest` and the on-device check (MILESTONES M14b) read the same list; extend it there.

### 9.1 Case format

Each case is a `### ID · title` heading followed by fenced blocks:

- ` ```case `: `key: value` lines. Keys: `id`, `level`, `kind` (`run`, `compile-error`, `unsupported`), and for `run` cases `differential` (`yes`/`no`) and `stdout` (a JSON string; the exact expected output).
- ` ```java `: the complete program.
- ` ```checks `: one check per line (section 9.2). Every `run` case has at least an `outcome` check.

Plain text between blocks is commentary for humans.

### 9.2 Checks

`name [filters] : expectation`. Filters: `line=N`, `event=Kind` (the event class name: `Declare`, `Assign`, `Condition`, ...), `hit=N` (the N-th step, 1-based, among the steps that match the other filters), `frame=NAME` (use the most recent frame with that name instead of the executing frame). All state is read *after* the selected step.

| Check | Meaning |
|---|---|
| `steps : N` | the trace has exactly N steps |
| `count [line=] [event=] : N` | exactly N steps match the filters |
| `events line=N : A \| B \| C` | the `brief()` forms of all steps on line N, in order, are exactly this list |
| `var line= [event=] hit= [frame=] : a=1; b="x"` | each named variable is visible in that frame and `show()`s as given. Pairs are separated by `; ` |
| `novar line= hit= : name` | no variable of that name is visible in the executing frame |
| `static line= hit= : name=value` | a static field has that value |
| `out line= [event=] hit= : "text"` | output so far equals the JSON string |
| `depth line= [event=] hit= : N` | `frames.size` |
| `max-depth : N` | the largest `frames.size` in the whole trace |
| `loop line= hit= : L1:k1; L2:k2` | the executing frame's `loops` contains a `LoopPos` with `loopLine = L` and `iteration = k`, for each pair |
| `alias line= [event=] hit= : a==b` or `a!=b` | two reference variables hold the same or different `HeapId`. `main.data` names a variable in another frame |
| `bucketcount line= [event=] hit= : m=16` | the `HashObj` in variable m has that many buckets |
| `chain line= [event=] hit= : m[0]=2` | bucket 0 of the `HashObj` in m holds that many entries |
| `outcome : Normal` / `Uncaught Type ["message"]` / `LimitHit STEPS` | `trace.outcome`. The message is checked only when given |
| `diag : KIND CODE [line=N]` | a diagnostic with that kind and code (and line) is present |
| `diag : UNSUPPORTED "feature name"` | an `UNSUPPORTED` diagnostic with exactly that `feature` |

For every `run` case `CatalogTest` also asserts: `trace.stdout == stdout`; every step has a non-empty single-line narration of at most 110 characters; `steps[i].index == i`; `outLen` never decreases; the last step's `outLen == stdout.length`.

If a hand-written check ever contradicts the emission rules in section 4, the rules win: fix the check and note it in `docs/PROGRESS.md`. A `stdout` value is never changed; it came from the real JDK.

Two cases need special limits and say so in their commentary: TC-C15 runs with `Limits(maxSteps = 1000)`; TC-D12 uses the default call depth.

### 9.3 Index

| ID | Level | Kind | What it pins down |
|---|---|---|---|
| TC-A01 | J1a | run | Operator precedence and left-to-right subtraction |
| TC-A02 | J1a | run | Integer division truncates toward zero; remainder takes the sign of the left operand |
| TC-A03 | J1a | run | int/int stays int even when stored in a double |
| TC-A04 | J1a | run | String concatenation is left to right |
| TC-A05 | J1a | run | i++ gives the old value, ++i gives the new value |
| TC-A06 | J1a | run | Several side effects in one expression run strictly left to right |
| TC-A07 | J1a | run | Compound assignment casts back to the variable's type |
| TC-A08 | J1a | run | int overflow wraps; int * int overflows before widening to long |
| TC-A10 | J1a | run | double arithmetic and how doubles print |
| TC-A11 | J1a | run | && and \|\| skip the right side; & and \| never skip |
| TC-A12 | J1a | run | Ternary operator, nested ternary, promotion of its branches |
| TC-A13 | J1a | run | char is a small number: arithmetic, casts, concatenation |
| TC-A14 | J1a | run | Boolean operators and their precedence |
| TC-A17 | J1a | run | Operands are evaluated left to right |
| TC-A19 | J1a | run | Bitwise and shift operators |
| TC-B01 | J1a | run | if / else-if picks the first true branch only |
| TC-B02 | J1a | run | A dangling else belongs to the nearest if |
| TC-B03 | J1a | run | Without braces an if controls one statement only |
| TC-B04 | J1a | run | switch falls through until break; default in the middle |
| TC-B05 | J1a | run | switch on String and char, grouped labels, no match |
| TC-B06 | J1a | run | Block scope: a name can be reused after its block ends |
| TC-X00 | J1a | run | Uncaught division by zero stops the program |
| TC-E01 to E07, E09, E10, E12, E19, E20, E23, E25, E30 | J1a | compile-error | Syntax errors, unknown names, type mismatches, uninitialized use, final, bad operands, duplicate case, unknown type, literal too large |
| TC-C01 | J2 | run | while loop: condition, body, update |
| TC-C02 | J2 | run | for loop order: init once, then check, body, update |
| TC-C03 | J2 | run | for loop with two variables and two updates |
| TC-C04 | J2 | run | do-while runs the body once even when the condition is false |
| TC-C05 | J2 | run | Off by one: < versus <= |
| TC-C06 | J2 | run | break leaves the loop immediately |
| TC-C07 | J2 | run | continue in for still runs the update; in while nothing is automatic |
| TC-C08 | J2 | run | Nested loops: the inner loop runs completely for every outer iteration |
| TC-C09 | J2 | run | Inner bound depends on the outer counter |
| TC-C10 | J2 | run | break inside the inner loop leaves only the inner loop |
| TC-C11 | J2 | run | continue inside the inner loop skips one inner iteration |
| TC-C12 | J2 | run | A labeled break leaves both loops |
| TC-C13 | J2 | run | A labeled continue starts the next outer iteration |
| TC-C14 | J2 | run | A counter declared outside the outer loop is not reset |
| TC-C15 | J2 | run (no differential) | An infinite loop is cut off by the step limit |
| TC-C16 | J2 | run | Changing the loop counter inside the body |
| TC-C17 | J2 | run | while (true) with break |
| TC-C18 | J2 | run | A loop whose condition starts false never runs body or update |
| TC-C19 | J2 | run | Two inner loops in sequence: spaces, then stars |
| TC-C20 | J2 | run | A stray semicolon after for makes an empty loop body |
| TC-C22 | J2 | run | Digit loop: peel the last digit, build the reverse |
| TC-C23 | J2 | run | A variable declared in a loop body is fresh each iteration |
| TC-E08, E11, E21, E22 | J2 | compile-error | Loop counter out of scope, redeclared locals, non-boolean condition, break outside a loop |
| TC-A09, A15, A16, A21 | J1b | run | Narrowing casts, wrapper identity and parsing, Math, byte/short/float/long limits |
| TC-D01 to D14, D17, D18 | J5 | run | Call and return, pass-by-value, frames and scope, early return, overloading, argument order, nested calls, recursion (linear, before/after, tree, runaway, lost result), static fields, return conversions |
| TC-E13 to E18 | J5 | compile-error | Missing return, unreachable code, void as a value, wrong arguments, static context, return type |
| TC-G01 to G08, G10, G12, G13 | J6 | run | Defaults, for-each copies, aliasing, references passed by value, bounds, 2D and jagged arrays, swaps, binary search, null arrays, index evaluation order |
| TC-H01 to H04, H06 to H10 | J7 | run | String identity, immutability, core methods, StringBuilder, char loops, conversions, compareTo, printf |
| TC-E24 | J7 | compile-error | Members a type does not have |
| TC-O01 to O03, O09 to O11 | J8a | run | Objects on the heap, references passed by value, static vs instance, equals/hashCode/toString, null calls, overload by declared type |
| TC-E26 | J8a | compile-error | private access, missing constructor |
| TC-O04 to O08, O12 | J8b | run | Constructor chaining, dynamic dispatch, field hiding, interfaces and abstract classes, casts, overridable call from a constructor |
| TC-E27 | J8b | compile-error | Abstract instantiation, missing implementation, downcast without cast |
| TC-K01 to K03, K07, K08, K11, K12 | J9a | run | ArrayList, fail-fast iteration, HashMap basics and order, HashSet order, stack and queue, counting, Integer identity in lists |
| TC-K04 to K06, K09, K10 | J9b | run | Collisions, resize, broken keys, sorting, map orderings |
| TC-X01 to X06, X08 to X10, X12 | J10 | run | Uncaught exceptions, try/catch/finally flow, finally with return, unwinding, catch order, custom checked exceptions, rethrow, loops with try |
| TC-E28 | J10 | compile-error | Unreported checked exception, unreachable catch |
| TC-L01, L02, L09 | J11a | run | Lambdas, built-in functional interfaces, method references and comparators |
| TC-E29 | J11a | compile-error | Captured variable is not effectively final |
| TC-L04 to L08, L10 | J11b | run | Laziness, short-circuiting, reductions, collectors, Optional |
| TC-U01 to U15 | all | unsupported | Each permanently unsupported feature is named exactly |

---

## 10. Test harnesses

### 10.1 `assemble` (Java)

`assemble(mode, code, given, driver)` builds the program below and returns where the `code` lines sit. Every non-empty `code` line is prefixed with `indent` spaces; `given` and `driver` lines are indented to match.

| Mode | Assembled program | `indent` |
|---|---|---|
| `BODY` | `public class Main {` / `    public static void main(String[] args) {` / given lines / **code** / `    }` / `}` | 8 |
| `FUNCTIONS` | `public class Main {` / **code** / blank line / `    public static void main(String[] args) {` / driver lines / `    }` / `}` | 4 |
| `TYPES` | **code** / blank line / `public class Main {` / `    public static void main(String[] args) {` / driver lines / `    }` / `}` | 0 |
| `FILE` | **code** only. `given` and `driver` must be empty | 0 |

In `FUNCTIONS` mode the learner's methods must be `static` because the generated `main` is; forgetting it gives `E011`, which is the teaching point.

Built in M25: `FUNCTIONS` code is not checked for its shape. It may start with `static` fields (Day 74's code does) and may hold fields before, between and after the methods; the interpreter reads fields before bodies, so their order does not matter. The code starts on line 2 (`editableFromLine` = 2), every non-empty code line is moved 4 to the right, and the driver's lines are moved 8 to the right, as they are inside `main`. `given` must be empty (`IllegalArgumentException`, as in `FILE` mode). An error on a driver line is the learner's code not fitting the test: `E008` (a `void` method used as a value), `E009`, `E010`, `E011`, `E002`/`E003` (the value is of another type). 

Built in M39: `TYPES` code is the learner's classes (and any `import`), not checked for its shape. They start on line 1 and are not moved (`editableFromLine` = 1, `indent` = 0, so code line N is line N of the program, as in `FILE` mode); a blank line, `public class Main {`, `    public static void main(String[] args) {`, the driver's lines (8 to the right) and the two closing braces follow. `given` must be empty (`IllegalArgumentException`). The learner's own error is on one of lines 1 to N; an error on a later line is the classes not fitting the test: `E018` (a method or field the driver uses is missing; the message says which), `E026` (a class is missing), `E009` (no constructor, or no method, takes those values), `E019` (the driver is in `Main`, so a `private` member is out of reach), `E008`, `E011`, `E002`/`E003`/`E027` (the value, or a class that is not a kind of the other, is of another type).

`RunRequest.inputOverrides` (used with `FILE` mode): for each entry `name -> text`, the initializer of the first local variable declaration named `name` directly in the body of `main` is replaced by the expression `text` (parsed in place, at the AST level, before checking). If `main` has no such declaration with an initializer, the result is `Rejected` with `H001`.

### 10.2 Differential testing

`DifferentialRunner` (test sources of `:interp-java`) takes a Java source string, compiles it with `javax.tools.ToolProvider.getSystemJavaCompiler()` into a temporary directory, runs it in a child `java` process with a 10 second timeout, and returns `stdout`, and the uncaught exception's simple class name and message if any.

- `CatalogTest` uses it for every `run` case with `differential: yes` as a second opinion on the recorded `stdout` (it must agree).
- `:lesson`'s `LessonAssetsTest` uses it for every program in every lesson file (section "Validator" in `LESSON_FORMAT.md`).
- Comparison: `stdout` exactly; the exception's simple class name; the message too, except for `NullPointerException` and `ClassCastException`.

This is test-time only. `javax.tools` is never referenced from `main` sources.

---

## 11. Implementation layout of `:interp-java`

Package root `com.javavisual.interp.java`. Dependencies: `:trace`, `kotlinx-collections-immutable`. Nothing else.

| Package | Files | Role |
|---|---|---|
| (root) | `JavaRuntime.kt` | The only public class. Wires the phases. Catches every internal exception and turns it into `Rejected` with one `SYNTAX S003` diagnostic at line 1 saying `JavaVisual could not read this program.`, so the app never crashes on input |
| `lex` | `Lexer.kt`, `JavaToken.kt` | Hand-written scanner. Knows every Java keyword and operator, including unsupported ones. Also backs `tokenize()` |
| `feature` | `FeatureScanner.kt`, `Features.kt` | Runs on the token stream before parsing. Finds unsupported and not-yet features by token patterns and returns `UNSUPPORTED` diagnostics. `Features.kt` is the registry of section 8.3: display name, level, detector |
| `ast` | `Nodes.kt` | Sealed classes for declarations, statements, expressions. Every node has a `Span` |
| `parse` | `Parser.kt`, `ExprParser.kt` | Recursive descent for declarations and statements; precedence climbing for expressions. Stops at the first error |
| `check` | `Checker.kt`, `Types.kt`, `Scopes.kt`, `Flow.kt`, `Overloads.kt`, `Messages.kt` | Types and symbol resolution, definite assignment, reachability, overload resolution, checked exceptions. Annotates the AST with resolved types and call targets. `Messages.kt` holds the templates of section 8.2 |
| `eval` | `Evaluator.kt`, `ExprEval.kt`, `Calls.kt`, `Machine.kt`, `TraceBuilder.kt`, `Signals.kt`, `RValue.kt` | Tree-walking interpreter. `Machine` holds the current frames, statics and heap in persistent collections. `TraceBuilder.emit(event, span, narration)` snapshots them into a `Step` in O(1) and enforces `Limits` |
| `lib` | `StringLib.kt`, `MathLib.kt`, `WrapperLib.kt`, `ArraysLib.kt`, `BuilderLib.kt`, `CollectionsLib.kt`, `HashTable.kt`, `StreamLib.kt`, `ExceptionTypes.kt`, `Format.kt` | Built-in classes, one file per family, added level by level. `HashTable.kt` is the bucket model of section 7 item 20 |
| `narrate` | `Narrator.kt` | Section 5 |
| `harness` | `Assembler.kt`, `InputOverrides.kt` | Section 10.1 |

Fixed decisions:

- `break`, `continue`, `return` and Java exceptions travel through the evaluator as Kotlin exceptions defined in `Signals.kt`, created without stack traces (`override fun fillInStackTrace() = this`).
- Runtime values inside the evaluator are `RValue` (ints as `Int`, longs as `Long`, ...), converted to trace `Value`s only when a snapshot needs them.
- `JavaRuntime.run` executes on the calling thread. The app calls it from a dedicated thread with an 8 MB stack (see `ARCHITECTURE.md`), so 200 interpreted frames never overflow the real stack.
- No reflection, no `java.lang.reflect`, no `javax.*` in main sources. The module must also run on Android.
