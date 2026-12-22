# Visualizers

Every picture in the app is drawn from a `Trace` (see `INTERPRETER_SPEC.md` section 3). This document says what the learner sees in each visualizer and exactly which trace fields produce it.

Contents: 1 Player shell · 2 Rules for all visualizers · 3 Variables panel · 4 Iteration table · 5 Two-counter grid · 6 Character grid · 7 Digit peeling · 8 Stack frames · 9 Call tree · 10 Indexed boxes · 11 Heap graph · 12 HashMap buckets · 13 Exception unwinding · 14 Stream pipeline · 15 Event loop (reserved) · 16 `VizSpec` · 17 `VizAutoSelect`

---

## 1. Player shell

`PlayerScaffold` (`ui/player`) is the one screen layout used wherever code is shown running: Watch, every replay, hint 3, the Fix phase's first run, and the Lab.

```
+--------------------------------------------+
|  CodePane        (about 38% of the height) |
|   3   int n = 3;                           |
|   4 > for (int i = 1; i <= n; i++) {       |   current line: filled background
|   5       for (int j = 1; j <= i; j++) {   |   current span: underline
+--------------------------------------------+
|  NarrationBar    i <= n is 2 <= 3: true... |   one or two lines
|  [note card, when a lesson note matches]   |
+--------------------------------------------+
|  Tabs:  Variables | Grid | Output          |
|  (the selected visualizer fills this area) |
+--------------------------------------------+
|  |<   <    >   >|   [====o--------] 12/87  |   Transport
+--------------------------------------------+
```

```kotlin
@Stable
class PlayerState(
    val trace: Trace,
    initialStep: Int = 0,
    val tokens: List<Token> = emptyList(),     // of trace.source, for syntax colors; empty = no colors
    val editableLines: IntRange? = null,       // 1-based lines that are not wrapper; null = nothing is dimmed
) {
    var stepIndex by mutableIntStateOf(initialStep)   // 0 .. trace.steps.lastIndex
    var playing by mutableStateOf(false)
    val step: Step get() = trace.steps[stepIndex]
    fun forward(); fun back(); fun first(); fun last(); fun seek(index: Int)
}

// ui/player/PlayerState.kt. From M7 the only place in the app that makes a PlayerState.
fun playerState(trace: Trace, registry: RuntimeRegistry, assembled: Assembled? = null, initialStep: Int = 0): PlayerState

@Composable
fun PlayerScaffold(
    state: PlayerState,
    viz: List<VizSpec>,
    notes: List<ResolvedNote> = emptyList(),   // (stepIndex, text)
    hideSource: Boolean = false,
    onReachedEnd: () -> Unit = {},
    modifier: Modifier = Modifier,
)
```

Behaviour:

- **Transport.** First, back, forward, last, a scrubber slider, and a `current / total` counter. Holding back or forward repeats at 8 steps per second. A play/pause button advances at the `playSpeed` setting (0.5, 1 or 2 steps per second) and pauses automatically at a step that has a note and at the last step.
- **Backward.** `back()` is `stepIndex - 1`. Nothing else is needed because every step is a complete snapshot.
- **CodePane.** Shows `trace.source` with line numbers and syntax colors. The line `step.line` has a filled background; `step.span` is underlined. It scrolls to keep the current line visible. Lines of the fixed wrapper (outside `Assembled`'s editable range) are dimmed.
- **How the colors and the dimming reach `CodePane` (built in M7).** They travel inside `PlayerState`, so `PlayerScaffold`'s signature does not change and the player needs no runtime and no language. `playerState(...)` fills them in: `tokens = registry.get(trace.language).tokenize(trace.source)`, and `editableLines = editableFromLine until editableFromLine + editableLineCount` of `assembled`, or `null` without one. `PlayerScaffold` hands both to `CodePane(source, line, span, tokens, editableLines, modifier)`. A token is drawn in `CodeColors.of(kind)`. A line outside `editableLines` is drawn dimmed and without token colors, exactly like the header and footer of `CodeEditor`; the current-line background and the span underline still show on it, because `Start` and `End` sit on wrapper lines. Until M7 the pane has one text color and dims nothing.

  | Player opened for | `assembled` passed to `playerState` | Milestone |
  |---|---|---|
  | Lab | none: the whole file is the learner's | M7 |
  | Watch segment | `Programs.assemble(language, segment.program)` | M7 |
  | Replay of a predict, trace or warm-up item | `Programs.assemble(language, item.program)` | M8, M10 |
  | Fix and Write: the first run of the buggy code, a run or replay of the learner's code | `runtime.assemble(mode, code, test.given, test.driver)` for the test shown | M9 |
  | Hint 3 | none: the source is hidden | M10 |
- **NarrationBar.** `step.narration`.
- **Notes.** When `stepIndex` equals a note's step, the note text appears as a card above the tabs until the learner moves on.
- **Tabs.** `Variables` is always first. Then one tab per `VizSpec`, labelled by type (`Table`, `Grid`, `Output`, `Digits`, `Stack`, `Calls`, `Boxes`, `Heap`, `Buckets`, `Unwind`, `Pipeline`, `Loop`). `Output` is always present: it is the character grid when a `charGrid` spec is listed, otherwise a plain console. The first lesson-specified visualizer is selected initially.
- **`hideSource`.** The code pane and narration are replaced by one card: "Source hidden". Everything else works.
- **`onReachedEnd`** fires the first time the last step is shown.

`VizHost(spec, trace, stepIndex)` in `ui/viz/VizHost.kt` maps a `VizSpec` to its composable with a `when` that has an `else` branch showing "This view is not available yet".

---

## 2. Rules for all visualizers

1. **Pure.** Signature `@Composable fun XxxViz(trace: Trace, stepIndex: Int, spec: VizSpec.Xxx, modifier: Modifier)`. Output depends only on those arguments. No visualizer stores what it showed before.
2. **Index once.** Anything that needs history (rows so far, calls so far) is computed once per trace with `remember(trace) { buildIndex(trace) }` into a structure that answers "state at step k" in O(1) or O(log n). Index builders are plain functions in the same file and are unit-tested on the JVM.
3. **Animate between neighbours only.** Motion comes from `animate*AsState` and `AnimatedContent` keyed on `stepIndex`. Going from step k to k+1 or k-1 animates; jumps by scrubbing snap. Animations last 250 ms or less and never block stepping.
4. **Show what changed.** The thing written by the current step (from `Event.Assign.loc`, `Event.Declare.loc`, `Event.Op.target`) is drawn in the "changed" color. Things read by it (`Step.reads`) use the "read" color.
5. **Colors and text** come from the theme (`ARCHITECTURE.md` section 11). Values are formatted with `Value.show(step.heap)`.
6. **Fit a phone.** Content scrolls inside the visualizer area. A visualizer never needs landscape.
7. **Unknown data is ignored**, not crashed on: every `when` over events and heap objects has an `else`.

Files in `app/.../ui/viz/`, one per visualizer, and the milestone that creates each:

| Spec type | File | Tab label | Milestone |
|---|---|---|---|
| `iterationTable` | `IterationTableViz.kt` | Table | M4 |
| `counterGrid` | `CounterGridViz.kt` | Grid | M4 |
| `charGrid` | `CharGridViz.kt` | Output | M4 (input mode M8) |
| `digitPeel` | `DigitPeelViz.kt` | Digits | M22 |
| `stackFrames` | `StackFramesViz.kt` | Stack | M25 |
| `callTree` | `CallTreeViz.kt` | Calls | M25 |
| `indexedBoxes` | `IndexedBoxesViz.kt` | Boxes | M30 |
| `heapGraph` | `HeapGraphViz.kt` | Heap | M34b |
| `hashBuckets` | `HashBucketsViz.kt` | Buckets | M45 |
| `exceptionUnwind` | `ExceptionUnwindViz.kt` | Unwind | M48 |
| `streamPipeline` | `StreamPipelineViz.kt` | Pipeline | M52 |
| `eventLoop` | `EventLoopViz.kt` | Loop | TS4 |

The transport counter shows `stepIndex + 1` of `steps.size`, so a trace of 8 steps starts at `1 / 8`.

---

## 3. Variables panel (always available)

**The learner sees** a card for the executing frame, titled with the frame name. Inside, variables are grouped by scope as nested boxes: parameters outermost, then each open block or loop scope inside the previous one. Each row is `type name = value`. A variable with no value yet shows `?`. When a block ends, its box disappears. Static fields appear in a separate "static" card. Caller frames are listed collapsed underneath (tap to expand).

**Driven by:** `step.frames.last().scopes[*].variables`, `step.statics`, `Event.Declare.loc` and `Event.Assign.loc` for highlighting. Reference values show an arrow glyph and the target's `show()` text.

No `VizSpec`; it is not listed in lesson JSON.

---

## 4. Iteration table

For single loops and for the hand "dry run" table.

**The learner sees** a table that grows by one row per loop iteration. The first column is the round number. The other columns are the variables named in the spec. The current round's row is highlighted and its cells update live as the body runs; the cell changed by the current step flashes. Finished rows keep the values they had at the end of that round. When the same loop runs again (an inner loop on the next outer round), a thin divider separates the runs. Rows that have not happened yet are not shown. Stepping back removes rows.

**Spec:** `{ "type": "iterationTable", "loopLine": 5, "columns": ["i", "j", "count"] }`

**Driven by:** `Frame.loops` entries with `loopLine == spec.loopLine`. A row is identified by `(run, iteration)`. A row covers the steps whose `LoopPos.part` is `CONDITION` (with result true, or the `Declare` that gives a for-each its variable, which comes right after the check) or `BODY` for that iteration; steps with part `UPDATE` belong to no row, so `i++` in a `for` header does not disturb the finished row. A cell is the named variable's value in the executing frame at the last covered step that is at or before `stepIndex`.

---

## 5. Two-counter grid

For nested loops. This is the main tool for Stage 2 and Stage 3.

**The learner sees**

- Two counter chips at the top: `i = 2` and `j = 3`, each with its loop condition filled in underneath (`j <= i` then `3 <= 2`: false). The chip of the counter that just changed pulses.
- Two captions above the grid. The first counts: `inner body runs so far: 6`. The second says what a box is, with the program's own counter names: `Each box is one run of the inner body (row = i, column = j)`.
- A grid. Rows are outer rounds, columns are inner rounds. Each cell stands for one run of the inner body. With `j <= n` the filled area is a rectangle; with `j <= i` it is a triangle. The shape of the work is visible.
  - **Headers** name the counter and give its value: `i = 1`, `i = 2` down the side, `j = 1`, `j = 2` along the top. A bare `1` is never shown as a header for a loop that has a counter.
  - **Visited cells** are filled and show their place in visiting order with a `#` in front: `#1`, `#2`, `#3`. The current cell is highlighted; cells never visited stay empty.
  - A box is 40 dp wide and grows wider only when a header or a `#` number does not fit.

The `#`, the `name = value` headers and the second caption exist for one reason: nothing in the grid may look like something the program printed. A learner compared plain numbers in the cells with the Output tab and read them as output.

A loop without a counter (no init part, and none named in the spec) keeps the round number as its header, and the second caption says `row = outer round` or `column = inner round` for it.

**Spec:** `{ "type": "counterGrid", "outerLine": 4, "innerLine": 5 }`. Optional `outerVar` and `innerVar` name the counters; when omitted, the counter of each loop is the first variable declared or assigned in that loop's `INIT` step.

**Driven by:** steps whose executing frame has `loops` containing both lines with the inner `part == BODY`: that step's `(outer.iteration, inner.iteration)` is a visited cell. A visited cell's `#` number is its position among the visited cells in step order. A header label is the counter's name, ` = `, and the counter's value at the first step of that round; the caption takes the same two names. Condition text and values come from the latest `Event.Condition` of each loop (`text`, `evaluated`, `result`).

---

## 6. Character grid

For patterns, and for any multi-line output.

**The learner sees** the program's output so far laid out in a monospace grid, one character per cell. Characters printed by the current step are highlighted. A cursor cell shows where the next character will go. A toggle labelled `·` switches between showing spaces as blank cells and showing them as middle dots, with each line end marked by a small return arrow. The toggle starts in the state of the `dotsDefault` setting.

The same component has two more modes:

- **Compare mode** (test feedback): expected and actual grids stacked, the first differing cell outlined in the error color in both.
- **Input mode** (predict items with `input: "grid"`): an editable grid the learner types the expected output into, with the same dots toggle.

**Spec:** `{ "type": "charGrid" }`

**Driven by:** `trace.stdout.substring(0, step.outLen)`; the highlighted range is from the previous step's `outLen` to this one's.

---

## 7. Digit peeling

For number problems built on `% 10` and `/ 10`.

**The learner sees** the number as a row of digit boxes. When the last digit is taken (`d = n % 10`), the rightmost box lifts and travels into a slot labelled with the digit variable. When the number is shortened (`n = n / 10` or `n /= 10`), the rightmost box drops away. If a result variable is named, it is shown as a second row of digit boxes that grows (`rev = rev * 10 + d` slides the digit in on the right).

**Spec:** `{ "type": "digitPeel", "numberVar": "n", "digitVar": "d", "resultVar": "rev" }`. `digitVar` and `resultVar` are optional.

**Driven by:** values of the named variables in the executing frame at `stepIndex`, and `Event.Assign` / `Event.Declare` on those variables to trigger the lift, drop and slide.

**Recursion (decided 2026-12-13, M29).** Digit peeling follows a number that is assigned in one frame (`n = n / 10`). A number passed to a new call is not an assignment, so recursion on digits (Day 79) does not use this visualizer: the digits are seen in the Stack tab, where each frame holds its own `n`.

---

## 8. Stack frames

For methods.

**The learner sees** the call stack as cards stacked vertically, newest on top. Each card shows the frame name, its parameters and locals (grouped by scope as in the variables panel), and the line it is waiting on. On a call, a new card slides in and the argument values travel from the call expression into the parameters. On a return, the returned value is shown on the card (`returns 9`), then the card slides out and the value lands in the caller. When a `finally` keeps the frame for some steps after its `return`, the value lands when the frame has gone. Waiting frames are dimmed.

**Spec:** `{ "type": "stackFrames" }`

**Driven by:** `step.frames` (order, `name`, `line`, `scopes`, `state`, `returnValue`), `Event.Call` (frame id, args), `Event.Return` (frame id, value).

**Built in M25** (`StackFramesViz.kt`). A card shows `name`, `line N` (a waiting frame: `waiting on line N`), and the variables as `type name = value`, one box inside the other for each scope that has a variable (the parameter scope of `main` is empty and is left out). **Fix-up C:** a scope of captured variables (a TypeScript closure's, `closure`; a Java lambda's, `captured`) is a box of its own with that name on it, also when it is the frame's only scope, and the scopes after it stand beside it, not inside; the Variables tab does the same. On the `Call` step the new card has its parameters marked changed and slides in; on the `Return` step it carries `returns 9` (or `done: gives nothing back`); on the step after it the card slides out over the top one and the caller shows `got 9`. A written variable is marked changed. The index (`StackFramesIndex`) holds `maxDepth` and every `Return`; a step's cards are read from that step and the one before it.

---

## 9. Call tree

For recursion.

**The learner sees** a tree that grows as calls happen. Each node is one call, labelled `fib(3)`. The path from the root to the executing call is highlighted. A finished call shows its result (`fib(3) → 2`) and is dimmed. Nodes with the same label share a tint, so repeated work in tree recursion stands out. Tapping a node collapses or expands its subtree; finished subtrees more than two levels below the active path collapse automatically. A counter shows `calls so far: 9`.

**Spec:** `{ "type": "callTree" }`. Optional `"function": "fib"` limits the tree to calls of that name.

**Driven by:** `Event.Call` and `Event.Return` in steps `0..stepIndex`, linked by `frameId` and the frame's `parentId`. The index stores, per node, the step it was called and the step it returned.

**Built in M25** (`CallTreeViz.kt`). Decisions the text above leaves open:
- The tree is a list of lines, one for each call, indented by depth; calls made from `main` are roots (`main` is not a node, so `fib(5)` is 15 calls, not 16). A node is called when its `Call` step has been reached and finished from its `Return` step, which is where `→ result` appears. A call that is cut off by an exception ends at its `Unwind` and shows no result.
- Same label, same tint: every call whose label (`name(args)`) occurs twice or more in the whole run has one of four tints, the same on every step, so a node never changes tint as the run goes on. A call made once has none.
- Folding: while a call is executing, a finished call that is not on the path to it, has calls under it, and sits more than two levels below the deepest path call it hangs from (or more than two below the top of the tree, when it hangs from none) is folded and shows `+n` for the calls it hides. While no call is executing (before the first call, after the last) nothing is folded by that rule. A tap turns a call's fold over; the taps are kept per trace in the view, and the index answers `at(step, toggled)`.
- `function` makes only calls of that name nodes; a call of that name made inside another method hangs from the nearest node above it.

---

## 10. Indexed boxes

For arrays and strings.

**The learner sees** each chosen array as a row of boxes with index numbers underneath. Pointer variables (`i`, `j`, `mid`) appear as labelled markers under the box whose index equals their value; a marker outside the valid range sits just past the end, in a dashed box. **A variable is a pointer only of the arrays, lists or texts it indexes in the program** (`a[i]`, `g[r][c]`, `list.get(i)`, `s.charAt(i)`), and is drawn only under those: with `a[i]` and `b[j]` in the program, `i` is under `a` and `j` under `b`; a variable that merely holds a number (`sum`) is not a pointer. A marker past the end is in the error color **only on a step where the program really reads or writes outside** the array, list or text with that name; on every other step, such as when a loop just ends with `i` equal to the length, it is drawn in a neutral color. The box written by the current step flashes; boxes read by it are outlined. A swap animates the two values crossing. A `String` or `StringBuilder` is a row of character boxes. A 2D array is a grid, one row of boxes per inner array, with row and column markers.

**Spec:** `{ "type": "indexedBoxes", "vars": ["a"], "pointers": ["lo", "hi", "mid"] }`

**Driven by:** the variables named in `vars`, resolved in the executing frame (or, if absent there, the nearest caller frame) to `ArrayObj`, `TextObj`, `BuilderObj` or `SeqObj`; `pointers` values from the executing frame; `Event.Assign` with `Loc.Element` for writes; `Step.reads` with `Loc.Element` for reads.

**Built in M30** (`IndexedBoxesViz.kt`). Decisions the text above leaves open:

- **Two names, one row.** Variables of `vars` that hold the same array are one row labelled with both names (`arr, data`); after one is given another array they are two rows. A variable that is `null` is a note (`null: no array yet`), one that does not exist yet is left out.
- **Which frame.** Variables and pointers are looked up in the executing frame, then in the frames that called it, then in the statics, so `vars: ["arr", "data"]` works inside the callee.
- **2D.** A name in the first subscript of the grid (`t[c][r]`: `c`) is a row marker (to the left of the grid, an arrow beside its row); a name in the second subscript (`r`) is a column marker under the grid. Only when the program indexes the grid with none of the `pointers` is the first name the row marker and the others column markers.
- **Fix-up A: which array a pointer belongs to.** `buildBoxes` reads the program (`trace.source`) with `IndexUse` (`:trace`): a name is an index of `a` when it stands in the subscript of `a[...]` or in the index argument of `a.get(...)`, `set`, `remove`, `add(i, x)`, `charAt`, `setCharAt`, `deleteCharAt`, `insert`, `substring`, `subList`. Only the name itself counts: in `count[s.charAt(i) - 'a']` the name `i` is an index of `s`, not of `count`. A variable that holds the same array in another frame (a parameter) counts as the array. A name in `pointers` that the program never uses as an index anywhere (`lo` beside `a[mid]`) is the lesson's own choice and is drawn under every array of the spec, as before; a name that indexes something, but not this array, is not drawn under it. A row that is `null` is a note in its row; rows may differ in length.
- **Past the end.** A marker whose value is outside the array (below 0 or from the length up) sits in a dashed box just past the last box and shows its value (`i = 3`). In a 2D array a row marker outside the grid sits in a dashed row below it. **Fix-up C: the color.** The box and the marker are neutral (the faint text color) unless the step really reaches outside: it throws an `...IndexOutOfBoundsException` (or is an `Unwind` or `finally` step that carries that exception), or `Step.reads` holds an element the array does not have (TypeScript reads `undefined` there), **and** the step's own expression uses the name as an index of this array. A name the program never uses as an index (`hi = a.length`) is never red.
- **Written and read.** The box an element `Assign` wrote has the changed color and a short flash; `Arrays.sort` and `Arrays.fill` mark every box. Boxes in `Step.reads` are outlined. A value that was copied from another box of the same array (`a[j] = a[i]`), or that is the second half of a swap (the step before wrote the other box and the two now hold each other's values), flies from that box to the new one during the step's animation (at most 250 ms; none when the learner jumps).
- **Texts and lists.** A `String` or `StringBuilder` is a row of one-character boxes, a `SeqObj` a row of its elements; they are not written or read by `Loc.Element`.
- **Built in M34: builder flash and text pointers.** A `StringBuilder` row flashes the characters its step changed (the range between the characters the text before and after share at the start and the end; `reverse` flashes the whole row). Strings and builders also get pointer markers under their boxes: see rule 8 in section 17.
- **Index builder.** `buildBoxes(trace, stepIndex, spec)` is the pure function the view draws; it is tested on the JVM against TC-G03, G04, G05, G07 and G10.

---

## 11. Heap graph

For objects and references.

**The learner sees** two columns. Left: the variables of the stack frames. Right: one card per heap object, with its type and fields. An arrow runs from every reference variable and every reference field to the object it points at; `null` is a small crossed circle with no arrow. Two variables pointing at the same card make aliasing obvious. A new object's card fades in on its `New` step. A field written by the current step flashes. Objects that nothing points at any more are greyed out.

Strings and wrapper objects are drawn inline as values unless `showStrings` is true (used by the string identity lesson).

**Spec:** `{ "type": "heapGraph" }`, optional `"showStrings": true`.

**Driven by:** `step.frames[*].scopes[*].variables`, `step.statics`, `step.heap` (`RecordObj.fields`, `ArrayObj.elements`, and with `showStrings` also `TextObj` and `BoxObj`), `Event.New`, `Event.Assign` with `Loc.Field`. Reachability is computed from frames and statics. Layout is deterministic: object cards in `HeapId` order top to bottom; arrows are curves from the variable row to the card edge. No physics.

**Built in M34b** (`HeapGraphViz.kt`; the pure `buildHeapGraph(trace, stepIndex, spec)` is what the JVM tests read). Decisions the text above leaves open:

- **Left column.** One box per frame, the executing frame first (as on the Stack tab), then one box per class that has static fields. A box has the frame name and a row for each variable (`this` first, then every scope in order): the name, and the value written inline for a number, a `char`, a `boolean`, and for a String or wrapper when `showStrings` is off. A reference is a name and a dot at the right edge of the row; `null` is a crossed circle. Frames that are not executing are slightly dimmed. A variable that the step declared or assigned has the changed color, and so does its arrow.
- **Right column.** One card per object in the step's heap, in `HeapId` order, so a card keeps its place for the whole run. The title is the type (`Counter`, `int[]`, `String`, `Integer`, `StringBuilder`), then one row per field (`name`) or element (`[0]`). A card shows at most 10 rows and ends with `+n` for the rest. An empty `Optional` reads `empty` (it holds nothing, which is not the same as holding `null`: no crossed circle). A String card has its text in quotes and the small tag `literal` when the object is the one Java keeps for a literal text (`TextObj.interned`); a wrapper card has the number; a builder card has its current text; a stream card has one row for each of its stages (`filter`, then `count` once that last step runs). Texts longer than 22 characters end with `…`.
- **`showStrings` off.** A String or wrapper (not an `Optional`) has no card; where it is held its value is written inline. **On:** each is a card, so `"hi"` twice as literals is one card with two arrows, `new String("hi")` is a second card with the same text, two `Integer` of 128 are two cards and two of 127 are one.
- **Arrows.** A curve from the dot of each reference (variable, field or element) to the left edge of its card, drawn under the boxes. A reference to a missing object has no arrow.
- **Greyed.** A card is greyed when no variable reaches it: the roots are the variables of every frame, `this`, the static fields, the value a frame is returning and the exception in flight, followed through fields, elements, entries and captured variables (`reachableIds`). An object stays on the screen after it is dropped (the interpreter never removes one), greyed, together with the arrows that point at it. A result that a statement throws away (`s.toUpperCase();`) is never put on the heap by the interpreter, so it has no card.
- **Fresh and written.** A card that was not in the previous step's heap (or is the `New` step's object) fades in during the move to its step (at most 250 ms); the field or element that an `Assign` wrote has the changed color and a short flash. The pan scrolls to the written slot, else to the new card.
- **Index.** `buildHeapGraph` is tested against TC-H01 (literals and `new String`), the `Integer` 127 and 128 case, the String methods that give back the same object, TC-H02, arrays, builders, `null`, static fields and frames that call each other. It is checked on the JVM only: the drawing was never seen on a screen (see `PROGRESS.md`).

---

## 12. HashMap buckets

For hashing internals.

**The learner sees** the table as a vertical strip of numbered buckets. Each bucket holds a chain of entry chips (`"Aa" → 1`), in chain order. An operation banner above shows the current operation in stages:

1. `"BB".hashCode() = 2112`
2. `2112 & 15 = 0` (the table size minus one, shown in binary on request) and bucket 0 lights up
3. each chain entry compared in turn (`"Aa".equals("BB")`: false)
4. the entry is appended (collision: the chain gets longer) or its value replaced

On a resize the strip doubles in length and the entries move to their new buckets. A footer shows `size 13 / capacity 32, resize at 24`.

With `hashSteps` on, each stage is its own step. With it off, the stages play as one short animation inside the single `Op` step.

**Spec:** `{ "type": "hashBuckets", "variable": "m" }`

**Driven by:** the `HashObj` the variable refers to (`buckets`, `size`, `setLike`); `Event.Hash` (`phase`, `key`, `hash`, `bucket`, `chainPos`) when present, otherwise `Event.Op.hash`.

**Built in M45** (`HashBucketsViz.kt`; the pure `buildBuckets(trace, stepIndex, spec)` is what the JVM tests read). Decisions the text above leaves open:

- **Layout.** From the top: the banner (at most the last five stages), the strip (a canvas the learner can drag, one row for each bucket: its number, then its chain of chips joined by small arrows), the footer. A chip is `key → value` for a map and `key` for a set.
- **The table changes at the `Op` step, never at a Hash step** (rule 4.9 of `INTERPRETER_SPEC.md`). At a Hash step the strip is the table as the operation found it: INDEX lights the bucket, COMPARE outlines the chip it is looking at, PLACE draws the new entry as a dashed ghost chip where it will go (its value is read from the `Op` step that follows), REPLACE marks the chip whose value will change, and RESIZE leaves the strip as it is while the footer says `size 12 / capacity 16, growing to 32`. At the `Op` step the entry is in, drawn in the changed color with a short flash.
- **The banner at each step.** On a Hash step: the stages of the operation from its HASH step up to this one, the current one in bold. On an `Op` step of a `put`, `add` or `remove`: the whole operation, last stage in bold, built from `Op.hash` and the table as the step before it left it, so it is the same with `hashSteps` on or off (the "short animation" of the text above is this list; there is no staged animation). On any other step, including a `get` and the learner's own `hashCode` and `equals` calls, there is no operation to show: the banner says so and the strip is just the table.
- **Stage texts.** `"BB".hashCode() = 2112` (for a key that is not a String: `Hash of 5 = 5`; the number is the key's own hash code, recovered from the table's mixed hash by `h ^ (h >>> 16)`, which is its own inverse), then, when mixing in the top bits changed it, a second line `Java mixes in the top bits: 96737 becomes 96736`, `2112 & 15 = 0: bucket 0`, `"BB".equals("Aa"): false` (the looked-for key is the receiver, as in the JDK; when the two hashes differ no `equals` is asked and the line says `"Aa" has another hash: not the same key`), `Bucket 3 is empty: 3 goes in` or `"BB" goes at the end of bucket 0, place 2`, `"Aa" is there already: its value is replaced` (`is in the set already: nothing changes` for a set), `Size 13 is over 12: the table grows to 32 buckets`, `"Aa" leaves bucket 0` or `"x" is not in bucket 0: nothing is removed`. Tapping the index line shows its numbers in binary. Whether a COMPARE found the key is read from the step after it (REPLACE, or a `remove` that made the table smaller), since the Hash step does not carry it.
- **Doubling.** At the `Op` step that grew the table the strip has the new number of buckets, an entry that stands in another bucket than before flies from its old row (at most 250 ms; none when the learner jumps). A chain of 8 that grows a ninth in a table under 64 buckets also doubles it (the JDK's `treeifyBin`): its stage says `One chain is too long`.
- **Other things.** A variable that does not exist yet reads "Nothing to show yet.", a `null` one `m is null: no table yet`, and one that holds anything else than a hash table (a `TreeMap`, a `LinkedHashMap`, a list, a number) `m does not keep its entries in buckets`: an ordered map has no buckets, and no view draws it (`MapObj`; see `stage-09.md`, "Interpreter features", point 9).
- **Tab.** `Buckets`. `VizAutoSelect` rule 4 already picks it for a Lab run that holds a `HashObj`.

---

## 13. Exception unwinding

For exceptions.

**The learner sees** the stack-frames view with additions. A frame inside a `try` shows a badge listing what it catches (`catches ArithmeticException`, `finally`). On a throw, an exception token labelled with the type appears in the top frame. On each unwind step the top frame is crossed out and removed, and the token drops to the frame below. When a frame's badge matches, the token lands in the badge and the catch line lights up. A `finally` badge flashes when its block starts. If the token falls out of `main`, a banner reads `Uncaught ArithmeticException: / by zero. The program stopped.`

**Spec:** `{ "type": "exceptionUnwind" }`

**Driven by:** everything from Stack frames, plus `Frame.handlers`, `Frame.state == UNWINDING`, `Event.Throw`, `Event.Unwind`, `Event.Catch`, `Event.Finally`, and `trace.outcome`.

**Built in M48** (`ExceptionUnwindViz.kt`; the pure `buildExceptionUnwind(trace).at(step)` is what the JVM tests read). It reuses `StackFramesIndex` and `FrameCard`, so the cards are the stack view's. Decisions the text above leaves open:

- **The token is in flight** from a `Throw` step until the next `Catch`: it sits on the frame whose state is `UNWINDING` (the one the step's `Unwind` crosses out), else on the top frame (the throw itself, and a `finally` that runs while the exception passes). On the `Catch` step it is inside the matching badge and the card says `caught here, line N`; on the step after it, nothing is in flight. A `throw e` in a `catch` starts it again.
- **A crossed-out frame** is one with `state == UNWINDING`: two diagonals over the card. On the next step it is gone from the stack and fades out over the top card, as a returned frame does. `main` stays on screen, crossed out, on the last step.
- **A badge for each `Handler` of the frame**: `catches A, B · finally`. At the `Catch` step the matching handler is already gone from the frame (the interpreter moves it to `Handler(line, [], true)`), so the badge shown is read from the step before. At a `Finally` step the innermost handler with a `finally` is lit.
- **The banner** is for the last step of a run whose `outcome` is `Uncaught`; with no message it reads `Uncaught X. The program stopped.`

---

## 14. Stream pipeline

For streams.

**The learner sees** a horizontal conveyor. On the left, the source elements wait in a queue. In the middle, one box per stage (`filter`, `map`, `sorted`, ...) in order. On the right, the result area. One element token is in flight at a time: it moves from the queue into the first stage; a `filter` either lets it through or drops it out of the bottom; a `map` changes its label; a `sorted` box holds tokens until the source is empty, then releases them in order; the terminal stage collects it. A short-circuit closes the gate on the source with the remaining elements still waiting. Until a terminal operation runs, nothing moves.

**Spec:** `{ "type": "streamPipeline" }`

**Driven by:** `PipeObj` (`source`, `stages`, `done`) on the heap and `Event.Pipe` (`pipe`, `stage`, `action`, `input`, `output`) in steps `0..stepIndex`. When a trace has several pipelines the view shows the one from the most recent `Pipe` event.

**Built in M52** (`StreamPipelineViz.kt`; the pure `buildStreamPipeline(trace).at(step)` is what the JVM tests read). Decisions the text above leaves open:

- **Layout.** A row of boxes that scrolls sideways and keeps the active box in view: `source`, one box per stage (its name, `filter`, `map`, ...), the last stage (the terminal operation), and `collected`. Each list shows its first 8 values and `+n more`. The box kept in view is the source, then the stage of the element in flight, then `collected`; **once the stream has ended (`PipeObj.done`) it is `collected`**, so the results are on screen without a drag (Fix-up C).
- **Which stream.** The one with the latest activity: a `Pipe` step of it, or the step at which it first shows on the heap. A stream that is only stored shows from the step that makes it; a second stream takes over when it appears. Before any stream exists the tab reads "No stream yet."
- **Nothing moves until the last step.** While the last stage is not a terminal operation's name (`PipeObj.stages` has only the intermediate stages), the source waits, the last box is an empty slot (`last step not run yet`) and a line says "Nothing moves until a last step such as count() or collect() runs." This is TC-L10.
- **The element in flight** is one chip. At a `Pipe` step it is the step's own: `PASS` stays in the stage's box (`passes`), `MAP` shows the new value with `was <old>`, `DROP` is the newest chip of the stage's `dropped` list (it falls out of the bottom of the box), `HOLD` is the newest chip of its `held` list (the word `dropped` or `held` is said once, as the heading of that list, and the slot above stays empty), `COLLECT` is the newest chip of `collected`, `STOP` has none and closes the gate. At any other step of a running stream (the lambda of a stage running: `Call`, `Print`, `Return`) it is the *next* `Pipe` event's input, waiting in that event's stage (`checking`). A stream whose terminal operation has ended (`PipeObj.done`) has none. Motion: the chip slides in from the left over the pulse, between neighbouring steps only.
- **The queue.** The source values not yet taken. A value is taken at the first `Pipe` step of a trip: a trip starts at the stage of the stream's first event (not always stage 0: a `sorted()` that the JDK skips gives no steps), goes on while the actions are `PASS` or `MAP`, and ends with `DROP`, `HOLD` or `COLLECT`. A trip that starts at any other stage releases a value that `sorted` held and is not a source value.
- **`sorted`** (and so stage-11 point 7). Its box lists what it holds, in the order they came; from its last `HOLD` on (the source is empty) the list is in the order the later steps take them out, and each leaves the list as its trip starts. What a `limit` after it never takes stays in the list, and the gate banner says `limit ended the pipeline early.`
- **The result area** (stage-11, "Visualizers") shows, for every terminal operation, the values the last stage took in (its `COLLECT` steps, `input`), titled `collected`: the list for `collect`/`toList`, the single value for `findFirst`, the numbers `count`, `sum`, `reduce`, `max` were given. The value the operation gives back (a map, a number, a text) is not drawn here; the Variables tab shows it once it is stored or printed.
- **A `count()` that runs no stage** (the JDK knows the size) gives no `Pipe` step. The view of a stream that was shown before (stored in a variable) then ends with `The stream knew its size, so no element had to move.` A source with no elements gets no such line: there was nothing to move.
- **Banner.** After a `STOP`, `<stage> ended the pipeline early. The elements left never move.` (`stage` is the one named by the `STOP` step: `limit`, `findFirst`, `anyMatch`, ...). The values left in the queue stay in it.

---

## 15. Event loop (reserved for the TypeScript track)

Not built in v1. The spec type exists so lesson JSON and `VizAutoSelect` never change.

**The learner will see** three areas: the call stack; a shelf of suspended async functions, each showing the `await` it is paused on; and two queues, microtasks and macrotasks, with the next task to run at the front. A banner names the loop phase. On `await` a frame moves from the stack to the shelf. When its promise settles a resume task joins the microtask queue. When the stack is empty the front task leaves the queue and its frame returns to the stack.

**Spec:** `{ "type": "eventLoop" }`

**Driven by:** `Step.async` (`phase`, `suspended`, `microtasks`, `macrotasks`), `Event.Async`, `PromiseObj`.

---

## 16. `VizSpec` (`trace/viz/VizSpec.kt`)

Serialized with kotlinx-serialization, class discriminator `"type"`.

```kotlin
@Serializable
sealed interface VizSpec {
    @Serializable @SerialName("iterationTable")
    data class IterationTable(val loopLine: Int, val columns: List<String>) : VizSpec

    @Serializable @SerialName("counterGrid")
    data class CounterGrid(val outerLine: Int, val innerLine: Int, val outerVar: String? = null, val innerVar: String? = null) : VizSpec

    @Serializable @SerialName("charGrid")
    data object CharGrid : VizSpec

    @Serializable @SerialName("digitPeel")
    data class DigitPeel(val numberVar: String, val digitVar: String? = null, val resultVar: String? = null) : VizSpec

    @Serializable @SerialName("stackFrames")
    data object StackFrames : VizSpec

    @Serializable @SerialName("callTree")
    data class CallTree(val function: String? = null) : VizSpec

    @Serializable @SerialName("indexedBoxes")
    data class IndexedBoxes(val vars: List<String>, val pointers: List<String> = emptyList()) : VizSpec

    @Serializable @SerialName("heapGraph")
    data class HeapGraph(val showStrings: Boolean = false) : VizSpec

    @Serializable @SerialName("hashBuckets")
    data class HashBuckets(val variable: String) : VizSpec

    @Serializable @SerialName("exceptionUnwind")
    data object ExceptionUnwind : VizSpec

    @Serializable @SerialName("streamPipeline")
    data object StreamPipeline : VizSpec

    @Serializable @SerialName("eventLoop")
    data object EventLoop : VizSpec
}
```

All twelve are declared in M1 even though their composables arrive over many milestones. Until a composable exists, `VizHost` shows the placeholder.

---

## 17. `VizAutoSelect` (`trace/viz/VizAutoSelect.kt`)

`fun select(trace: Trace): List<VizSpec>`. Used by the Lab and by every replay of learner-written code, where no lesson spec applies. **Fix-up A:** a replay of a learner's *Write* shows the views the lesson names in the Write's `viz` when it names any (Day 69: Digits), and is auto-selected only otherwise; an `iterationTable` or `counterGrid` the lesson names carries line numbers that do not fit the learner's code, so it is replaced by the one this function picks for the run, and left out when the run has none. A replay of a learner's Fix is always auto-selected. Pure and unit-tested. Rules are applied in this order; the result is cut to the first four.

| # | Condition on the trace | Adds |
|---|---|---|
| 1 | any step has `async != null` | `EventLoop` |
| 2 | any `Event.Pipe` | `StreamPipeline` |
| 3 | any `Event.Throw` | `ExceptionUnwind` |
| 4 | any `HashObj` on any heap | `HashBuckets(variable)` for the first variable that refers to one |
| 5 | some frame name appears twice on the stack at once | `CallTree()` |
| 6 | largest `frames.size` is 2 or more | `StackFrames` |
| 7 | any `RecordObj` that is not an exception or iterator; or (M34b) a source `a == b` or `a != b` at a step whose two names are variables of the executing frame that hold a `String` or a wrapper object (not `a == b.intern()`, not an `int`) | `HeapGraph(showStrings)`: `showStrings` is true exactly when the second condition held |
| 8 | any variable refers to an `ArrayObj` or a `BuilderObj` (M34), or an `Element` location is read or written, or a step's source text indexes a `String` or `StringBuilder` variable (`w.charAt(i)`, `sb.setCharAt(i, c)`, `deleteCharAt`, `substring`, `insert`; M34) | `IndexedBoxes(vars, pointers)`: `vars` = up to two such variables (a printed-only `String` does not count); `pointers` = `int` variables of the same frame whose names stand in the subscript of the step's own source line (`a[i]`, `g[r][c]`, `a[j + 1]`) at a step that reads or writes an element (Fix-up A; before, any `int` whose value equalled an index used counted, so `sum` beside `g[0][0]` became a pointer) |
| 9 | some frame has two entries in `loops` at once | `CounterGrid(outerLine, innerLine)` for the pair with the most inner body steps |
| 10 | some variable has a `Declare` or `Assign` whose source text contains `% 10` and the same or another step divides that variable by 10 | `DigitPeel(numberVar)` |
| 11 | any loop, and rule 9 did not fire | `IterationTable(loopLine, columns)` for the loop with the most iterations; `columns` = up to four variables assigned inside it |
| 12 | `stdout` has a line break before its last character | `CharGrid` |

Rule 10 reads source text through `step.span` and `trace.source`.
