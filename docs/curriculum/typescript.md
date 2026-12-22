# TypeScript course (T1 to T17)

The full specification of the 17 TypeScript lessons, written by TS5 (2026-12-14) for the lesson milestones TS6 (T1 to T9) and TS7 (T10 to T17). It follows "P milestones: the rules" in `MILESTONES.md` and has the form of `docs/curriculum/stage-08.md`. Every program, note, answer and text is given in full, so a lesson file can be written from its entry without new decisions. Unlike the Java entries, each also gives the lesson's `goal` and `takeaways`.

**Order of work.** By the user's decision (2026-12-13, recorded at the top of `PROGRESS.md`), the TypeScript track is built after Stage 8 (M42) and before Stages 9 to 11 (P9, M43 onward).

**Who the course is for.** A learner who has done the Java course to Stage 8 and is learning TypeScript to write Playwright tests. The lessons build on Java where the two languages match, and spend their time where they differ: `==` against `===` (T3), `null` and `undefined` (T4, T5), types that are checked and then erased (T6), objects and arrays (T9, T10). Six lessons (T12 to T17) are on the event loop, promises, `async` and `await`, because every line of a Playwright test is awaited. T17 is a test in Playwright's shape.

**Written after the interpreter.** The P milestones of the Java course ran ahead of their interpreters. TS5 comes after TS1 to TS4, so `:interp-ts` already runs everything these lessons use. Every lesson here was written as a lesson file and checked with the real `LessonValidator`, the real `Grader` and the interpreter, as well as with Node.js and the TypeScript compiler. Those files are drafts: they are not committed (P milestones are documents only). TS6 and TS7 write them from this file.

## How the entries were made and checked

Every program in this file ran in three places:

- **Node.js 22.23.5**, which gave every expected output, way of ending and error message;
- **the TypeScript compiler 5.9.3** in strict mode (`scripts/ts-tools/oracle.mjs`, the oracle `NodeOracle` uses in the tests), which reports no error for any of them;
- **`:interp-ts`**, whose output, way of ending and error message match Node's on every one.

That is 626 programs: 123 Watch, Predict and Trace programs, 100 Fix runs (the code and the fixed code with each Fix test), 91 reference runs and 312 mutant runs. There were 0 differences between the interpreter and Node or tsc. Programs were assembled as the app assembles them (`ARCHITECTURE.md` section 15, `TsRuntime`). In `body` mode, the test's given lines come first, then the code. In `functions` and `types` mode, the code comes first, then a blank line, then the test's driver. A `file` program is the code alone, with each test's inputs replacing the initializers of the first top-level declarations of those names (`inputOverrides`; Node ran the same text with the initializers replaced).

Step counts, step references, Predict answers and trace-table cells are the interpreter's: they come from its traces, through `Derive` and `StepFinder`. They are not counted by hand.

`LessonValidator` ran on the 17 files as a course (`course.json` with one stage). It reports nothing except V36 on T17, a defect of the validator (see "Interpreter and lesson-engine points", point 1). A script also checked the rules that `stage-08.md` lists:

- **Counts and lengths.**
  - 3 Watch segments in every lesson, each with 2 or 3 notes of at most 120 characters, and no two notes on the same step.
  - Titles of at most 60 characters, goals of at most 90, takeaways of at most 120, Predict prompts of at most 120, each `why`, Fix story and `bugWhy` of at most 160.
  - Two hints of at most 240 characters each.
  - At most 4 Write prompt lines, each of at most 50 characters.
  - 4 to 6 Write tests, each with one example and at least two edge tests whose labels have at most 40 characters. 3 to 5 mutants. 2 or 3 Fix tests.
- **Step references.** Every note, replay and trace row names a step that exists (V20).
- **Step limits.**
  - Every Watch, Predict and Trace program stays within 200 steps. The largest is 82 steps, T16's Trace; the largest Watch is 69, T14's Watch 3.
  - Every reference run stays within 2000 steps. The largest is 103 steps, T17's test 6.
- **Endings.** Two Watches end with an uncaught error, and say so (`ends`): T1's Watch 3 (`ReferenceError`) and T15's Watch 2 (`Error`). No Predict or Trace program crashes. Each wrong answer differs from the answer.
- **Trace tables.** Each table has 3 or 4 rows and 2 or 3 columns. Each column is a variable that can be seen at every row (V22). At least half the cells are blank.
- **The Fix.** The code and the fixed code differ in one or two lines. The code fails at least one Fix test; the fixed code passes every one.
- **Mutants.** Each mutant:
  - changes at most two lines, with `find` occurring once on its line;
  - compiles, in tsc and in the interpreter;
  - fails at least one test;
  - never crashes and never reaches the step limit (crash feedback comes before a mutant's `why`, so a crashing mutant would never show it);
  - gives outputs that differ from every other mutant's;
  - is recognised by the `Grader` as itself, with its own `why`.
- **Item 7, as `QualityBarTest` checks it.** With numbers and input names blanked out, no Write solution is the program of a Watch, Predict, Trace or Fix of its own lesson, or another lesson's Write.
- **Hint 2** has numbers and none of the code marks `; { } System == <= >= ++ -- += -= && || !=`.
- **V35.** No prompt line contains the header of a function of the solution.
- **Warm-ups.** No two lessons use the same warm-up item. Each warm-up item is marked `warmupOk: true`, and every lesson marks at least one item.

Two rules were checked by hand, because no test reads them:

- **Item 11.** Every idea a Write needs is practised in a Predict item, the Trace or the Fix of the same lesson, not in a Watch alone. Each entry ends with the table of these ideas. "Plain use" marks an idea from Java or from an earlier lesson, used as it was there.
- **No repeated Write.** No Write repeats another TypeScript Write, and none is a Write of the Java course with only the syntax changed (see "Where this differs").

## Rules for the whole course

- **One stage.** `lessons/typescript/course.json` keeps its one stage, `s01` "What differs from Java", which holds all 17 lessons in order: `typescript-s01-l01` to `typescript-s01-l17`, days 1 to 17. The ids are the ones `CURRICULUM.md` names ("typescript-s01-l01 and so on"). The rule "`file` mode for the last lesson of every stage" makes T17 the one `file` lesson.
- **Modes.**

  | Lessons | Write | Fix |
  |---|---|---|
  | T1 to T5 | `body` | `body` |
  | T6 to T10, T12 to T16 | `functions` | `functions` |
  | T11 | `types` | `types` |
  | T17 | `file` | `functions` |

- **Programs.**
  - A Watch, Predict or Trace program is a whole script (`"frame": "body"`). In TypeScript a script needs no wrapper, so the code is the program, and line 1 is its first line.
  - Lines are kept short for the phone. Nine are longer than 80 characters: test data in T5, T6 and T9, two lines of T16's programs, and the typed function headers of T15's and T16's solutions. The longest is T16's header, at 105 characters. The code pane scrolls.
- **The ramp of the course.**
  - T1 to T5: values. Declarations, one number type, `==` against `===`, truthiness, `null` and `undefined`, written in `body` mode as in the first weeks of the Java course.
  - T6 to T10: types, functions and data. Annotations and interfaces, functions as values, closures, objects and arrays, `map`/`filter`/`reduce`, in `functions` mode.
  - T11: classes, which the learner knows from Java, in `types` mode.
  - T12 to T16: asynchronous code. T12 covers callbacks and the event loop, T13 promises, T14 `async` and `await`, T15 errors, and T16 `Promise.all` against awaiting in turn. The `eventLoop` visualizer is on every program from T12 on.
  - T17: a test in Playwright's shape, as a whole file.
- **The `wait` helper.** From T14 on, programs pause with `function wait(ms: number): Promise<void>`, a promise that a timer fulfils. It is the same three lines every time. T16 and T17 extend it with a clock (`now`), so that a program can print when it finished. Time in the interpreter is virtual: a wait of 30 ms takes no real time.
- **No signature in a prompt.** `functions` and `types` prompts name the function or class and say in words what it is given and what it gives back (V35, `LESSON_FORMAT.md` section 9.1). Choosing the types is part of the exercise. T6 is the one lesson whose Write asks for an `interface`, and the prompt names it.
- **Visualizers.**
  - `stackFrames` on every program but one (a T9 item shows `heapGraph` alone), beside `eventLoop` from T12.
  - `heapGraph` where objects and arrays are shared or copied (T9, T10, T11, T17's Watches).
  - `iterationTable` where the rounds of a loop matter.
  - `eventLoop` on every program of T12 to T17 (`VizAutoSelect` would also choose it, because those traces have async state).
- **Predict input.** Each lesson has `text` and `choice` items, except T16 and T17, whose items are all `choice`. An answer of more than one line is typed in the character grid (`grid`): T12 `p3`, T14 `p3`, T15 `p4` (V31). Every lesson marks at least one item `warmupOk: true`.
- **Length.**
  - About 20 minutes: T2.
  - About 25 minutes: T1, T3, T4, T6 to T8 and T10 to T13.
  - About 30 minutes: T5, T9 and T14 to T17, where item 11 needs a fourth Predict item (T5, T9, T14 to T16) or the lesson is the finale (T17).
- **What no program uses.**
  - Features the interpreter reports as "Not supported yet" (`INTERPRETER_SPEC.md` section 3.7, TS4 in `PROGRESS.md`): `setInterval`, `Promise.any`, `instanceof`, getters and setters, generators, top-level `await`, and `console.log` of an Error object (Node prints its stack trace).
  - `reject` with something that is not an Error, except T13's `text-not-error` mutant, whose rejection every test catches.
  - Printing a function.
- **Catch variables.** Strict TypeScript gives the variable of `catch (e)` the type `unknown`. Every `try`/`catch` here reads the message as `(e as Error).message`. A `.catch((e) => ...)` callback on a promise gets `e` as `any`, and reads `e.message` directly.

## Notation

The notation of `stage-08.md` is kept, with these changes:

- **Line numbers of Watch, Predict and Trace programs** are the script's own: line 1 is the first line shown.
- **Fix and Write code** in `functions` and `types` mode is the code alone. Code line N is line N of the assembled program, and the driver comes after a blank line. In `body` mode, the test's given lines come before the code. The Fix and Write visualizers name no lines there, except T1 to T5's `iterationTable`, whose loop line counts the given lines (the same number in every test). Mutant line numbers count the solution's lines from 1.
- **"line L, hit H[, event E]"** is a step reference `{ "line": L, "hit": H }`, with `"event": "E"` when given. `Async` is not an event name a lesson file may use (`Lesson.EVENTS`), so a note on an event-loop step names its line and hit only. Hit H counts every step on the line, whatever its event: for example, `setTimeout(...)` on line 2 is "line 2, hit 1", the step that queues the timer. A function's `Call` step is on its declaration line, so the call on a line of its own (`step("type", 30);`) has no step there.
- **Tests.** A `functions` or `types` test is named by its `show` text and gives its driver lines. A `body` test gives its given lines. A `file` test gives its inputs, as `steps = ["go"], broken = ""`.
- **Outputs.** Blocks show each line on its own line. Trailing spaces are not shown. A string in a trace-table cell is shown with its quotes, as `Derive` gives it.

## Warm-ups

| Lesson | Warm-up item | Its idea |
|---|---|---|
| T2 | `typescript-s01-l01` `p1` | T1: `var` belongs to the whole script, so `i` is still there after the loop, at 3 |
| T3 | `typescript-s01-l02` `p1` | T2: `9 / 2` is 4.5: there is no whole-number division |
| T4 | `typescript-s01-l03` `p1` | T3: `"10" == 10` is true, `"10" === 10` is false |
| T5 | `typescript-s01-l04` `p2` | T4: `p || 20` replaces a 0 as well as a missing value |
| T6 | `typescript-s01-l03` `p3` | T3: `+` with a text joins (`"5" + 1` is `51`); `Number(...)` makes a number first |
| T7 | `typescript-s01-l06` `p2` | T6: a type is not checked at run time: an `any` text passed as a number gives `44` |
| T8 | `typescript-s01-l07` `p1` | T7: a function passed as a value and called twice |
| T9 | `typescript-s01-l05` `p1` | T5: `?.` and `??` on a field that may be missing |
| T10 | `typescript-s01-l07` `p3` | T7: an array of functions applied in turn |
| T11 | `typescript-s01-l09` `p1` | T9: two names for one object |
| T12 | `typescript-s01-l08` `p1` | T8: a closure reads the variable itself, not its value when it was made |
| T13 | `typescript-s01-l12` `p1` | T12: timers run by delay once the script has finished |
| T14 | `typescript-s01-l13` `p2` | T13: each `then` passes what it gives back to the next |
| T15 | `typescript-s01-l14` `p1` | T14: `await` pauses its function and the caller goes on |
| T16 | `typescript-s01-l14` `p2` | T14: without `await`, a call gives a promise, not its value |
| T17 | `typescript-s01-l16` `p2` | T16: one rejection rejects `Promise.all` |

Every warm-up item is a TypeScript item, marked `warmupOk: true` in its entry. T1 has no warm-up: it is the first lesson of the course, as it was built in TS3.

## Interpreter and lesson-engine points

Everything these lessons use runs in `:interp-ts` as TS1 to TS4 built it. No new interpreter feature is needed. Writing the lessons found these points. Points 1 to 3 need a change in `:lesson`, which the phase rule forbids, so they are reported as design defects (see `PROGRESS.md`, TS5):

1. **Design defect, settled by TS7 part 2 (2026-12-15): V36 was Java-shaped.** `LessonValidator.declaredInMain` looks for the inputs of a `file` Write inside `main(...)`. A TypeScript file has no `main`: its inputs are top-level `const` declarations, which `TsRuntime`'s `InputOverrides` replaces correctly. On T17 the validator reports V36 for both inputs of every test (12 problems), so T17 cannot pass `LessonAssetsTest` as `:lesson` stands. Two answers keep the phase rule's spirit and the lesson as specified: give V36 a per-language rule (TypeScript: a top-level `const` or `let` with an initializer), or let the runtime say which names its overrides can reach. The user chose the first answer: `LessonValidator` V36 has a per-language rule (`declaredAtTopLevel` for TypeScript) and `QualityBarTest.withoutFrame` too. `QualityBarTest.withoutFrame` had the same Java shape (`require` a `main` header for `file` mode).
2. **Design defect from TS3 and TS4, settled by milestone TS8 (`TypeScriptDriverRules`; see `LESSON_FORMAT.md` section 10): driver-line feedback was keyed on Java's codes.** A learner whose function is misnamed, takes other parameters or prints instead of returning gets only the generic compile message in `functions` and `types` mode (T6 to T16). The lessons do not depend on it, but the feedback is weaker than the Java course's.
3. **The tests of the lesson files must apply `inputOverrides` for Node (done by TS7 part 2).** `TypeScriptLessonsTest` sends each program's `source` to Node. For T17's Write, Node would then run the solution's own starting values, not the test's. Applying the inputs to the text (as this milestone's check did) is a change to a test in `:lesson`, which TS7 makes when it adds T17. It changes no production code.
4. **A checker gap: TS2783.** tsc rejects `{ age: p.age + years, ...p }`: `'age' is specified more than once, so this usage will be overwritten`. The interpreter's checker accepts it, and it runs. It was found in T9's first set of mutants, and that mutant was replaced. No program here depends on it. Following the user's rule (the compiler decides), the interpreter should report TS2783. TS6 adds it with a test, because T9 is a TS6 lesson.
5. **What a callback can see.** A variable of the script (a top-level `let`) is not shown in the frame of a callback that the event loop calls. That frame holds its own variables and the closure variables it uses. So trace columns from T12 on are the callback's own variables or variables it closes over: T12's `i` and `wait`, T13's `ms` and `v`. This is how `:interp-ts` scopes frames (`ScopeKind.CLOSURE`); it is not a defect.
6. **`await` steps.** Each `await` makes three steps on its line: `AWAIT_SUSPEND`, then, when the promise settles, `DEQUEUE_MICROTASK` and `AWAIT_RESUME`. A reference by hit counts all three. The notes here point at an `await` line only by its first hit, the pause.
7. **A delay of 0** is shown as "1 ms" in the narration, as Node treats it (TS4, deviation 6). No note quotes the number.

## Lessons

### T1 · `typescript-s01-l01` · let, const and var

- **Concept.** `let` and `const` are block scoped, as a Java local is: a name made inside braces is gone after the closing brace. `var` belongs to the whole function or script: it exists from the start, holds `undefined` until its line runs, and is still there after the loop. A `let` or `const` exists from the start of its block too, but cannot be read before its line runs (the temporal dead zone): reading it throws a `ReferenceError`. `const` cannot be given a new value; it is the default, and `let` is for a value that changes.
- **Goal.** "Use let and const so that a name lives only inside its block."
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: `let`, `const`, `var`, block scope against function scope, hoisting, the dead zone, `ReferenceError`, a block `let` that hides an outer one (Java forbids that), `console.log`. Known: Java's local variables and their blocks, loops, `if`.
- **Warm-up.** none: the first lesson of the course has no warm-up.
- **Kept.** Built by TS3 (`app/src/main/assets/lessons/typescript/s01/typescript-s01-l01.json`) and kept unchanged: it meets every rule below. This entry describes the file as it is.
- **Takeaways.**
  1. "let and const live in their block. When the block ends, the name is gone."
  2. "var lives in the whole function or script, so it is still there after the loop."
  3. "A let or const cannot be read before its line runs. Use const unless the value must change."

**Watch**

Watch 1 · `w1` · let and const stay inside their block (18 steps). Viz: stackFrames.

```typescript
let total = 0;
for (let i = 1; i <= 3; i++) {
  const step = i * 2;
  total = total + step;
}
console.log(total);
```

Output:

```text
12
```

Notes:
- line 3, hit 1, event Declare: "step is made inside this round. It belongs to the loop's block."
- line 3, hit 2, event Declare: "A new round makes a new step. The old one is gone."
- line 6, hit 1: "The loop is over. i and step are gone. Only total is left."

Watch 2 · `w2` · One change: var instead of let (19 steps). Viz: stackFrames.

```typescript
var total = 0;
for (var i = 1; i <= 3; i++) {
  var step = i * 2;
  total = total + step;
}
console.log(i);
console.log(total);
```

Output:

```text
4
12
```

Notes:
- line 2, hit 1, event Assign: "i and step are already in the script, with no value yet. var does not wait for its block."
- line 6, hit 1: "The loop is over, but i is still here. var ignores the closing brace."

Watch 3 · `w3` · A let before its line (5 steps). Viz: stackFrames. Ends: `crash:ReferenceError`.

```typescript
function show(): void {
  console.log(limit);
}
show();
let limit = 3;
```

Output: nothing.

Then the run ends with an uncaught `ReferenceError`: Cannot access 'limit' before initialization.

Notes:
- line 4, hit 1: "limit is already in the script, but it shows ?. It gets a value only when line 5 runs."
- line 2, hit 1, event Throw: "Reading limit before its line is an error. let and const cannot be used early."

**Predict**

`p1` · "After the loop ends, what is the value of i?" Asks the value of `i` at the end; input `text`, review `w2`, `warmupOk: true`; 14 steps. Viz: stackFrames.

```typescript
for (var i = 0; i < 3; i++) {
  console.log(i * 10);
}
console.log(i);
```

Answer: `3`.

Wrong answer 1: `2` Why: "2 is the last round's value. Then i++ made it 3, and only then did 3 < 3 fail." Replay line 1, hit 4, event Condition.

Wrong answer 2: `0` Why: "0 is where i started. i changed each round, and var keeps it after the loop." Replay line 1, hit 3, event Assign.

`p2` · "What does this print?" Asks the output; input `choice`, review `w1`, `warmupOk: true`; 6 steps. Viz: stackFrames.

```typescript
let x = 1;
{
  let x = 2;
  console.log(x);
}
console.log(x);
```

Answer:

```text
2
1
```

Wrong answer 1: 

```text
2
2
```

Why: "The inner let x is a new variable. It does not change the outer x, which is still 1." Replay line 6, hit 1.

Wrong answer 2: 

```text
1
1
```

Why: "Inside the braces the new x hides the outer one, so that line shows 2." Replay line 4, hit 1.

Wrong answer 3: `2` Why: "The line after the braces still runs. It reads the outer x." Replay line 6, hit 1.

`p3` · "The function runs twice. What does this print?" Asks the output; input `choice`, review `w2`, `warmupOk: true`; 9 steps. Viz: stackFrames.

```typescript
function show(): void {
  console.log(count);
}
show();
var count = 5;
show();
```

Answer:

```text
undefined
5
```

Wrong answer 1: 

```text
5
5
```

Why: "var count exists from the start, but 5 is given only on line 5. The first call comes before that." Replay line 2, hit 1.

Wrong answer 2: 

```text
undefined
undefined
```

Why: "After line 5 runs, count is 5. The second call sees that." Replay line 2, hit 2.

**Trace table**

`t1` · "One row each time line 4 runs. Write the values right after it runs." Rows: each time line 4 runs (`line`) (4 rows, 22 steps). Columns: `i`, `sq`, `total`. Given: row 1 `i`, row 1 `sq`, row 1 `total`. Viz: iterationTable(line 2: i, sq, total), stackFrames.

```typescript
let total = 0;
for (let i = 1; i <= 4; i++) {
  const sq = i * i;
  total = total + sq;
}
console.log(total);
```

| i | sq | total |
|---|---|---|
| `1` | `1` | `1` |
| `2` | `4` | `5` |
| `3` | `9` | `14` |
| `4` | `16` | `30` |

Column why: `i`: "i goes up by 1 at the start of each round." `sq`: "sq is made new each round. It does not keep last round's value." `total`: "total is outside the loop, so it keeps adding."

**Planted bug (Fix)**

Story: "This should print the sum of 1 to n. It always prints 0." Viz: stackFrames.

Code given (`body` mode: the learner edits the code; each test's given lines come first, read-only):

```typescript
let result = 0;
for (let i = 1; i <= n; i++) {
  let result = 0;
  result = result + i;
}
console.log(result);
```

Fixed: line 3 (`let result = 0;`) are removed.

The fixed code:

```typescript
let result = 0;
for (let i = 1; i <= n; i++) {
  result = result + i;
}
console.log(result);
```

bugWhy: "The let inside the loop made a new result each round. The outer result never changed. Remove it."

Tests:

Fix test 1. Given:

```typescript
const n = 4;
```

Expected: `10`.

The planted bug prints `0`.

Fix test 2. Given:

```typescript
const n = 3;
```

Expected: `6`.

The planted bug prints `0`.

Fix test 3 [edge: one round]. Given:

```typescript
const n = 1;
```

Expected: `1`.

The planted bug prints `0`.

**From scratch** (`body`). Viz: iterationTable(line 3: i, odd, sum), stackFrames.

Prompt (one line each, at most 50 characters):

```text
Print the sum of the first n odd numbers:
1 + 3 + 5 + ... (n numbers).
Print the total once, after the loop.
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1 [example]. Given:

```typescript
const n = 3;
```

Expected: `9`.

Test 2. Given:

```typescript
const n = 5;
```

Expected: `25`.

Test 3 [edge: one number]. Given:

```typescript
const n = 1;
```

Expected: `1`.

Test 4 [edge: no numbers]. Given:

```typescript
const n = 0;
```

Expected: `0`.

Test 5 [edge: two-digit total]. Given:

```typescript
const n = 10;
```

Expected: `100`.

Reference solution (the largest run is 47 steps):

```typescript
let sum = 0;
for (let i = 1; i <= n; i++) {
  const odd = 2 * i - 1;
  sum = sum + odd;
}
console.log(sum);
```

Mutants (line numbers count the solution's lines from 1):

- `starts-at-one`: line 1: `let sum = 0;` → `let sum = 1;`. Fails tests 1, 2, 3, 4, 5. Why: "Every total is 1 too big. The total starts at 0, before any number is added."
- `even-numbers`: line 3: `2 * i - 1` → `2 * i`. Fails tests 1, 2, 3, 5. Why: "That adds 2, 4, 6. The odd numbers are one less: 1, 3, 5."
- `stops-early`: line 2: `i <= n` → `i < n`. Fails tests 1, 2, 3, 5. Why: "The last number is missing. i must be allowed to reach n."
- `new-variable`: line 4: `sum = sum + odd;` → `const next = sum + odd;`. Fails tests 1, 2, 3, 5. Why: "next is a new variable. sum never changes, so it stays 0. Assign to sum."
- `prints-in-loop`: line 4: `sum = sum + odd;` → `sum = sum + odd; console.log(sum);`; line 6: `console.log(sum);` → removed. Fails tests 1, 2, 4, 5. Why: "This prints after every round. Print once, after the loop has ended."

Hint 1: "Keep the total in a let before the loop. In each round, make the odd number as a const and add it to the total."

Hint 2 (the worked example): "n is 3. Round 1 makes 1, round 2 makes 3, round 3 makes 5. The total goes 0, 1, 4, 9. After the loop it prints 9."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a total in a `let` before the loop, changed in every round | the Trace (`total`), the Fix (a second `let result` inside the loop hides it) |
| a `const` made new in each round | w1, the Trace (`sq`) |
| the odd numbers 1, 3, 5 ... as `2 * i - 1` | plain use (Java, Stage 2) |
| printing once, after the loop | plain use (Java, Stage 2) |

---

### T2 · `typescript-s01-l02` · One number type

- **Concept.** TypeScript has one number type, a double, where Java has `int`, `long` and `double`. So `/` never drops the fraction: `7 / 2` is `3.5`. To get Java's whole-number division, say so: `Math.floor` rounds down (also below 0, so `Math.floor(-3.5)` is `-4`) and `Math.trunc` cuts toward 0 (`-3`), which is what Java's `int` division does. A whole number prints without `.0`. Numbers do not wrap around at `int`'s limit, and dividing by 0 gives `Infinity` instead of an `ArithmeticException`.
- **Goal.** "Use / and Math.floor knowing that every number can hold a fraction."
- **Length.** About 20 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: one number type, `/` with a fraction, `Math.floor`, `Math.trunc`, `Math.round`, whole numbers printed without `.0`, no wrap-around, `Infinity`. Known: Java's arithmetic, `%`, loops.
- **Warm-up.** `typescript-s01-l01` item `p1` (T1: `var` belongs to the whole script, so `i` is still there after the loop, at 3).
- **Takeaways.**
  1. "There is one number type. 7 / 2 is 3.5, and a whole number prints without .0."
  2. "Math.floor rounds down, even below 0. Math.trunc cuts toward 0, as Java's int division does."
  3. "Numbers do not wrap around, and / 0 gives Infinity instead of a crash."

**Watch**

Watch 1 · `w1` · Halving keeps the fraction (13 steps). Viz: stackFrames.

```typescript
let n = 7;
while (n > 1) {
  n = n / 2;
  console.log(n);
}
```

Output:

```text
3.5
1.75
0.875
```

Notes:
- line 3, hit 1, event Assign: "7 / 2 is 3.5. There is no int here, so the fraction stays."
- line 2, hit 4, event Condition: "0.875 > 1 is false. With Java's int, n would have gone 7, 3, 1."

Watch 2 · `w2` · One change: Math.floor drops the fraction (10 steps). Viz: stackFrames.

```typescript
let n = 7;
while (n > 1) {
  n = Math.floor(n / 2);
  console.log(n);
}
```

Output:

```text
3
1
```

Notes:
- line 3, hit 1, event Assign: "Math.floor(3.5) is 3. Now n goes 7, 3, 1, as Java's int division would."
- line 4, hit 1, event Print: "3 is printed as 3, not 3.0: there is only one number type."

Watch 3 · `w3` · No wrap-around, no crash on / 0 (7 steps). Viz: stackFrames.

```typescript
let big = 2147483647;
big = big + 1;
console.log(big);
const share = 10 / 0;
console.log(share);
```

Output:

```text
2147483648
Infinity
```

Notes:
- line 2, hit 1, event Assign: "A Java int would wrap to -2147483648 here. A number just goes on: 2147483648."
- line 4, hit 1, event Declare: "10 / 0 does not crash. The answer is Infinity."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 6 steps. Viz: stackFrames.

```typescript
const pages = 9;
const perDay = 2;
const days = pages / perDay;
console.log(days);
```

Answer: `4.5`.

Wrong answer 1: `4` Why: "There is no int. 9 / 2 keeps the half, so days is 4.5." Replay line 3, hit 1, event Declare.

`p2` · "What does this print?" Asks the output; input `choice`, review `w2`; 5 steps. Viz: stackFrames.

```typescript
const a = Math.floor(-7 / 2);
const b = Math.trunc(-7 / 2);
console.log(a, b);
```

Answer: `-4 -3`.

Wrong answer 1: `-3 -3` Why: "-7 / 2 is -3.5. Math.floor goes down, to -4. Only Math.trunc cuts toward 0, as Java's int division does." Replay line 1, hit 1, event Declare.

Wrong answer 2: `-4 -4` Why: "Math.trunc does not round down. It drops the fraction, so -3.5 becomes -3." Replay line 2, hit 1, event Declare.

Wrong answer 3: `-3.5 -3` Why: "Math.floor does not keep the fraction. It goes down to the whole number below: -4." Replay line 1, hit 1, event Declare.

`p3` · "What does this print?" Asks the output; input `choice`, review `w2`, `warmupOk: true`; 5 steps. Viz: stackFrames.

```typescript
const half = 6 / 4;
const whole = 6 / 3;
console.log(half, whole);
```

Answer: `1.5 2`.

Wrong answer 1: `1.5 2.0` Why: "There is no int and double, only number. A whole number prints without .0." Replay line 3, hit 1, event Print.

Wrong answer 2: `1 2` Why: "6 / 4 keeps the fraction: 1.5. Nothing rounds it down." Replay line 1, hit 1, event Declare.

**Trace table**

`t1` · "One row each time line 5 runs. Write the values right after it runs." Rows: each time line 5 runs (`line`) (3 rows, 15 steps). Columns: `week`, `price`. Given: row 1 `week`, row 1 `price`. Viz: iterationTable(line 3: week, price), stackFrames.

```typescript
let price = 50;
let week = 0;
while (price > 10) {
  week = week + 1;
  price = price / 2;
}
console.log(week, price);
```

| week | price |
|---|---|
| `1` | `25` |
| `2` | `12.5` |
| `3` | `6.25` |

Column why: `week`: "week goes up by 1 in each round." `price`: "price is halved each round and keeps its fraction: 25, then 12.5."

**Planted bug (Fix)**

Story: "This should print how many full teams of k players can be made from n players." Viz: stackFrames.

Code given (`body` mode: the learner edits the code; each test's given lines come first, read-only):

```typescript
const teams = n / k;
console.log(teams);
```

Fixed: line 1 (`const teams = n / k;`) becomes `const teams = Math.floor(n / k);`.

The fixed code:

```typescript
const teams = Math.floor(n / k);
console.log(teams);
```

bugWhy: "n / k keeps the fraction, so 7 players made 3.5 teams. Math.floor keeps only the full teams."

Tests:

Fix test 1. Given:

```typescript
const n = 7;
const k = 2;
```

Expected: `3`.

The planted bug prints `3.5`.

Fix test 2. Given:

```typescript
const n = 6;
const k = 3;
```

Expected: `2`.

The planted bug passes this test.

Fix test 3 [edge: fewer players than one team]. Given:

```typescript
const n = 2;
const k = 5;
```

Expected: `0`.

The planted bug prints `0.4`.

**From scratch** (`body`). Viz: iterationTable(line 4: i, sum), stackFrames.

Prompt (one line each, at most 50 characters):

```text
Print the average of the numbers from a to b,
then that average rounded down, on one line.
a is never above b.
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1 [example]. Given:

```typescript
const a = 1;
const b = 4;
```

Expected: `2.5 2`.

Test 2 [edge: one number]. Given:

```typescript
const a = 3;
const b = 3;
```

Expected: `3 3`.

Test 3 [edge: below zero]. Given:

```typescript
const a = -3;
const b = 0;
```

Expected: `-1.5 -2`.

Test 4. Given:

```typescript
const a = 2;
const b = 6;
```

Expected: `4 4`.

Test 5. Given:

```typescript
const a = 1;
const b = 10;
```

Expected: `5.5 5`.

Reference solution (the largest run is 39 steps):

```typescript
let sum = 0;
for (let i = a; i <= b; i++) {
  sum = sum + i;
}
const avg = sum / (b - a + 1);
console.log(avg, Math.floor(avg));
```

Mutants (line numbers count the solution's lines from 1):

- `trunc`: line 6: `Math.floor(avg)` → `Math.trunc(avg)`. Fails test 3. Why: "-1.5 rounded down is -2. Math.trunc cuts toward 0 and gives -1, as Java's int division would. Use Math.floor."
- `round`: line 6: `Math.floor(avg)` → `Math.round(avg)`. Fails tests 1, 3, 5. Why: "Math.round takes 2.5 up to 3. Rounding down is Math.floor."
- `count-off`: line 5: `(b - a + 1)` → `(b - a)`. Fails tests 1, 2, 3, 4, 5. Why: "From a to b there are b - a + 1 numbers. Dividing by b - a counts one too few."
- `floored-first`: line 5: `sum / (b - a + 1)` → `Math.floor(sum / (b - a + 1))`. Fails tests 1, 3, 5. Why: "The first number lost its fraction: avg was rounded down before it was printed. Print avg as it is, then rounded down."

Hint 1: "Add the numbers from a to b in a loop. Divide the sum by how many numbers there are. Print that, then Math.floor of it."

Hint 2 (the worked example): "a is 1 and b is 4. 1 + 2 + 3 + 4 is 10, and there are 4 numbers, so the average is 10 / 4, which is 2.5. Rounded down that is 2, so it prints 2.5 2."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `/` keeps the fraction: there is no whole-number division | p1, the Trace (`price` halved to 12.5), the Fix (`7 / 2` is 3.5 teams) |
| `Math.floor` rounds down, also below 0, unlike Java's `int` division | p2 (`-4` against `-3`), the Fix |
| a whole number prints without `.0` | p3 |
| the sum of the numbers from a to b, and how many there are (b - a + 1) | plain use (Java, Stage 2) |

---

### T3 · `typescript-s01-l03` · == and ===

- **Concept.** `==` converts its two values to a common type before it compares, so `"5" == 5`, `0 == ""` and `null == undefined` are all `true`. `===` never converts: values of two types are never `===`. Code uses `===` and `!==`, and turns text into a number itself with `Number(text)`. `switch` compares with `===`. Unlike `==` on Java Strings, `===` on two strings compares their text. TypeScript refuses `==` and `===` between types that can never match (`"5" == 5` written with literals is error TS2367), which is why every program here holds such values in a variable of type `any`, as a value typed into a page would be (TS1, deviation 5).
- **Goal.** "Compare with === and turn text into a number with Number before comparing."
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: `==` with conversion, `===`, `!==`, `any`, `Number(text)`, `+` joining a string and a number, `switch` comparing with `===`, `===` on strings. Known: Java's `==` and `equals`, `if`, `switch`, for-each.
- **Warm-up.** `typescript-s01-l02` item `p1` (T2: `9 / 2` is 4.5: there is no whole-number division).
- **Takeaways.**
  1. "== converts values before it compares: "5" == 5 and 0 == "" are true. === never converts."
  2. "Use === and !==. To compare typed text with a number, turn it into one with Number(text)."
  3. "=== on two strings compares their text, unlike == on Strings in Java."

**Watch**

Watch 1 · `w1` · == changes the type first, === does not (6 steps). Viz: stackFrames.

```typescript
const typed: any = "5";
const stock = 5;
console.log(typed == stock);
console.log(typed === stock);
```

Output:

```text
true
false
```

Notes:
- line 1, hit 1, event Declare: "any lets typed hold any value, so TypeScript does not check how it is compared."
- line 3, hit 1, event Print: "== turns the text "5" into the number 5, then compares: true."
- line 4, hit 1, event Print: "=== never changes a type. A string is not a number: false."

Watch 2 · `w2` · More that == turns into a match (9 steps). Viz: stackFrames.

```typescript
const zero: any = 0;
const empty: any = "";
const none: any = null;
console.log(zero == empty);
console.log(zero === empty);
console.log(none == undefined);
console.log(none === undefined);
```

Output:

```text
true
false
true
false
```

Notes:
- line 4, hit 1, event Print: "== turns "" into the number 0, so 0 == "" is true."
- line 6, hit 1, event Print: "null and undefined are == to each other, and to nothing else."
- line 7, hit 1, event Print: "=== says they are two different values: false."

Watch 3 · `w3` · === compares the text of two strings (5 steps). Viz: stackFrames.

```typescript
const first = "ab";
const word = first + "c";
console.log(word === "abc");
```

Output:

```text
true
```

Notes:
- line 2, hit 1, event Declare: "word is built while the program runs, a new string."
- line 3, hit 1, event Print: "In Java, == on Strings asks for one object. Here === compares the text: true."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 4 steps. Viz: stackFrames.

```typescript
const qty: any = "10";
console.log(qty == 10, qty === 10);
```

Answer: `true false`.

Wrong answer 1: `false false` Why: "== turns the text "10" into the number 10 before it compares, so == is true. Only === is false." Replay line 2, hit 1, event Print.

Wrong answer 2: `true true` Why: "=== does not convert. The string "10" is not the number 10." Replay line 2, hit 1, event Print.

`p2` · "What does this print?" Asks the output; input `choice`, review `w1`; 5 steps. Viz: stackFrames.

```typescript
const code: any = "2";
switch (code) {
  case 2:
    console.log("two");
    break;
  default:
    console.log("other");
}
```

Answer: `other`.

Wrong answer 1: `two` Why: "switch compares with ===. The string "2" is not the number 2, so it goes to default." Replay line 2, hit 1, event Switch.

Wrong answer 2: 

```text
two
other
```

Why: "Only one place is chosen, default: === finds no case equal to the string "2"." Replay line 7, hit 1, event Print.

`p3` · "What does this print?" Asks the output; input `choice`, review `w1`, `warmupOk: true`; 5 steps. Viz: stackFrames.

```typescript
const typed: any = "5";
console.log(typed + 1);
console.log(Number(typed) + 1);
```

Answer:

```text
51
6
```

Wrong answer 1: 

```text
6
6
```

Why: "+ with a string joins text: "5" + 1 is "51". Only Number(typed) makes it the number 5." Replay line 2, hit 1, event Print.

Wrong answer 2: 

```text
51
51
```

Why: "Number(typed) turns "5" into the number 5, and 5 + 1 is 6." Replay line 3, hit 1, event Print.

**Trace table**

`t1` · "One row each time line 6 runs. Write the values right after it runs." Rows: each time line 6 runs (`line`) (4 rows, 23 steps). Columns: `v`, `loose`, `strict`. Given: row 1 `v`, row 1 `loose`, row 1 `strict`. Viz: iterationTable(line 4: v, loose, strict), stackFrames.

```typescript
const items: any[] = [7, "7", 8, 7];
let loose = 0;
let strict = 0;
for (const v of items) {
  loose = loose + (v == 7 ? 1 : 0);
  strict = strict + (v === 7 ? 1 : 0);
}
console.log(loose, strict);
```

| v | loose | strict |
|---|---|---|
| `7` | `1` | `1` |
| `"7"` | `2` | `1` |
| `8` | `2` | `1` |
| `7` | `3` | `2` |

Column why: `v`: "v takes each value of items in turn, the text "7" too." `loose`: "== counts the text "7" as well, because it turns it into 7 first." `strict`: "=== counts only the number 7."

**Planted bug (Fix)**

Story: "This should print empty when nothing was typed, which is the empty text. A number, 0 too, is printed as qty and the number." Viz: stackFrames.

Code given (`body` mode: the learner edits the code; each test's given lines come first, read-only):

```typescript
if (qty == "") {
  console.log("empty");
} else {
  console.log("qty " + qty);
}
```

Fixed: line 1 (`if (qty == "") {`) becomes `if (qty === "") {`.

The fixed code:

```typescript
if (qty === "") {
  console.log("empty");
} else {
  console.log("qty " + qty);
}
```

bugWhy: "== turned "" into 0, so a real 0 looked empty. === finds only the empty text."

Tests:

Fix test 1. Given:

```typescript
const qty: any = 3;
```

Expected: `qty 3`.

The planted bug passes this test.

Fix test 2. Given:

```typescript
const qty: any = "";
```

Expected: `empty`.

The planted bug passes this test.

Fix test 3 [edge: a quantity of 0]. Given:

```typescript
const qty: any = 0;
```

Expected: `qty 0`.

The planted bug prints `empty`.

**From scratch** (`body`). Viz: stackFrames.

Prompt (one line each, at most 50 characters):

```text
typed is what was typed: a text or a number.
Print empty if it is the empty text, right if
it is the number answer, as text or as number,
and wrong otherwise.
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1 [example]. Given:

```typescript
const typed: any = "42";
const answer = 42;
```

Expected: `right`.

Test 2 [edge: a number, not a text]. Given:

```typescript
const typed: any = 42;
const answer = 42;
```

Expected: `right`.

Test 3 [edge: nothing typed]. Given:

```typescript
const typed: any = "";
const answer = 42;
```

Expected: `empty`.

Test 4. Given:

```typescript
const typed: any = "41";
const answer = 42;
```

Expected: `wrong`.

Test 5 [edge: the answer is 0]. Given:

```typescript
const typed: any = 0;
const answer = 0;
```

Expected: `right`.

Test 6. Given:

```typescript
const typed: any = "7.5";
const answer = 7.5;
```

Expected: `right`.

Reference solution (the largest run is 7 steps):

```typescript
if (typed === "") {
  console.log("empty");
} else if (Number(typed) === answer) {
  console.log("right");
} else {
  console.log("wrong");
}
```

Mutants (line numbers count the solution's lines from 1):

- `empty-loose`: line 1: `typed === ""` → `typed == ""`. Fails test 5. Why: "A typed 0 was called empty: == turns "" into 0. Check for the empty text with ===."
- `no-number`: line 3: `Number(typed) === answer` → `typed === answer`. Fails tests 1, 6. Why: "The text "42" was wrong: === does not turn text into a number. Use Number(typed) first."
- `text-compare`: line 3: `Number(typed) === answer` → `typed === String(answer)`. Fails tests 2, 5. Why: "Comparing as text misses a typed number: 42 is not the text "42". Turn typed into a number instead."

Hint 1: "First check for the empty text with ===. Then turn typed into a number with Number and compare that with answer using ===."

Hint 2 (the worked example): "typed is "42" and answer is 42. "42" is not the empty text. Number("42") is the number 42, the same as the answer, so it prints right."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `=== ""` finds only the empty text; `== ""` also matches 0 | w2, the Fix |
| `Number(text)` turns text into a number | p3 |
| a text is never `===` a number | p1, p2 (`switch`), the Trace (`strict`) |
| an `if` / `else if` / `else` chain | plain use (Java, Stage 1) |

---

### T4 · `typescript-s01-l04` · Truthy and falsy

- **Concept.** Java's conditions must be `boolean`. Here any value can be a condition: `0`, `""`, `null`, `undefined` and `NaN` count as false (falsy) and every other value counts as true (truthy), the text `"0"` too. `if (name)` is a short way to ask for a name that is not empty. It is wrong where 0 or `""` is a real value: then the code asks exactly, `x !== undefined` or `x !== null`. `a || b` gives back one of its values, not a boolean: `a` if it is truthy, else `b`, so `0 || 20` is `20` (T5's `??` keeps the 0).
- **Goal.** "Tell when if (x) is safe and when a real 0 needs an exact check."
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: truthy and falsy values, a number or a string as a condition, `NaN`, `||` giving back a value, `!== undefined` and `!== null` as exact checks. Known: `if`, for-each over an array, T3's `===`.
- **Warm-up.** `typescript-s01-l03` item `p1` (T3: `"10" == 10` is true, `"10" === 10` is false).
- **Takeaways.**
  1. "In a condition, 0, "", null, undefined and NaN count as false. Every other value counts as true."
  2. "if (x) also skips a real 0 or "". When 0 is a real value, ask exactly: x !== undefined."
  3. "a || b gives back a value, not a boolean: a if it counts as true, b if not."

**Watch**

Watch 1 · `w1` · A string as a condition (12 steps). Viz: stackFrames.

```typescript
const names = ["", "Ann"];
for (const name of names) {
  if (name) {
    console.log("hello " + name);
  } else {
    console.log("no name");
  }
}
```

Output:

```text
no name
hello Ann
```

Notes:
- line 3, hit 1, event Condition: "Java wants a boolean here. Here the empty string "" counts as false."
- line 3, hit 2, event Condition: "Any other string counts as true."

Watch 2 · `w2` · 0 counts as false too (16 steps). Viz: stackFrames.

```typescript
const counts = [3, 0, undefined];
for (const count of counts) {
  if (count) {
    console.log("count " + count);
  } else {
    console.log("no count");
  }
}
```

Output:

```text
count 3
no count
no count
```

Notes:
- line 3, hit 2, event Condition: "0 counts as false, so a real count of 0 looks like no count at all."
- line 3, hit 3, event Condition: "undefined counts as false too. Here no count is right."

Watch 3 · `w3` · One change: ask exactly for undefined (16 steps). Viz: stackFrames.

```typescript
const counts = [3, 0, undefined];
for (const count of counts) {
  if (count !== undefined) {
    console.log("count " + count);
  } else {
    console.log("no count");
  }
}
```

Output:

```text
count 3
count 0
no count
```

Notes:
- line 3, hit 2, event Condition: "0 !== undefined is true. The real 0 is printed now."
- line 3, hit 3, event Condition: "Only undefined goes to else."

**Predict**

`p1` · "How many values count as true? What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 26 steps. Viz: stackFrames.

```typescript
const values: any[] = [0, "0", "", "no", null, NaN];
let truthy = 0;
for (const v of values) {
  if (v) {
    truthy = truthy + 1;
  }
}
console.log(truthy);
```

Answer: `2`.

Wrong answer 1: `1` Why: ""0" is a string with one character in it. Only the empty string "" counts as false." Replay line 5, hit 1, event Assign.

Wrong answer 2: `3` Why: "NaN counts as false, as 0 does. Only "0" and "no" count as true here." Replay line 4, hit 6, event Condition.

`p2` · "What does this print?" Asks the output; input `choice`, review `w2`, `warmupOk: true`; 12 steps. Viz: stackFrames.

```typescript
const pages = [0, 12];
for (const p of pages) {
  const shown = p || 20;
  console.log(shown);
}
```

Answer:

```text
20
12
```

Wrong answer 1: 

```text
0
12
```

Why: "p || 20 gives 20 when p counts as false, and 0 counts as false." Replay line 3, hit 1, event Declare.

Wrong answer 2: 

```text
true
true
```

Why: "|| gives back one of its two values, not a boolean: 20, then 12." Replay line 3, hit 2, event Declare.

Wrong answer 3: 

```text
20
20
```

Why: "12 counts as true, so 12 || 20 gives back 12." Replay line 3, hit 2, event Declare.

`p3` · "What does this print?" Asks the output; input `text`, review `w2`; 4 steps. Viz: stackFrames.

```typescript
const n = Number("12a");
console.log(n ? "a number" : "not a number");
```

Answer: `not a number`.

Wrong answer 1: `a number` Why: "Number("12a") is NaN, the value for not a number. NaN counts as false." Replay line 1, hit 1, event Declare.

**Trace table**

`t1` · "One row each time line 6 or line 8 runs. Write the values right after it runs." Rows: each time line 6 or 8 runs (`lines`) (4 rows, 23 steps). Columns: `s`, `inStock`, `out`. Given: row 1 `s`, row 1 `inStock`, row 1 `out`. Viz: iterationTable(line 4: s, inStock, out), stackFrames.

```typescript
const stock = [2, 0, 5, 0];
let inStock = 0;
let out = 0;
for (const s of stock) {
  if (s) {
    inStock = inStock + 1;
  } else {
    out = out + 1;
  }
}
console.log(inStock, out);
```

| s | inStock | out |
|---|---|---|
| `2` | `1` | `0` |
| `0` | `1` | `1` |
| `5` | `2` | `1` |
| `0` | `2` | `2` |

Column why: `s`: "s takes each number of stock in turn." `inStock`: "A number that is not 0 counts as true, so it adds 1 here." `out`: "0 counts as false, so a 0 goes to else and adds 1 here."

**Planted bug (Fix)**

Story: "This should print how many are left, or unknown when stock is undefined. 0 left is a real answer." Viz: stackFrames.

Code given (`body` mode: the learner edits the code; each test's given lines come first, read-only):

```typescript
if (stock) {
  console.log(stock + " left");
} else {
  console.log("unknown");
}
```

Fixed: line 1 (`if (stock) {`) becomes `if (stock !== undefined) {`.

The fixed code:

```typescript
if (stock !== undefined) {
  console.log(stock + " left");
} else {
  console.log("unknown");
}
```

bugWhy: "if (stock) counts 0 as false, so 0 left looked unknown. Ask exactly: stock !== undefined."

Tests:

Fix test 1. Given:

```typescript
const stock: number | undefined = 4;
```

Expected: `4 left`.

The planted bug passes this test.

Fix test 2. Given:

```typescript
const stock: number | undefined = undefined;
```

Expected: `unknown`.

The planted bug passes this test.

Fix test 3 [edge: none left]. Given:

```typescript
const stock: number | undefined = 0;
```

Expected: `0 left`.

The planted bug prints `unknown`.

**From scratch** (`body`). Viz: iterationTable(line 5: m, given, missing, total), stackFrames.

Prompt (one line each, at most 50 characters):

```text
marks has a number for each mark given and null
for each one missing. Print how many were given
(0 is a mark), how many are missing, and the
total: given 3, missing 1, total 16
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1 [example]. Given:

```typescript
const marks: (number | null)[] = [7, null, 0, 9];
```

Expected: `given 3, missing 1, total 16`.

Test 2. Given:

```typescript
const marks: (number | null)[] = [5, 8];
```

Expected: `given 2, missing 0, total 13`.

Test 3 [edge: no marks]. Given:

```typescript
const marks: (number | null)[] = [];
```

Expected: `given 0, missing 0, total 0`.

Test 4 [edge: all missing]. Given:

```typescript
const marks: (number | null)[] = [null, null];
```

Expected: `given 0, missing 2, total 0`.

Test 5 [edge: marks of 0]. Given:

```typescript
const marks: (number | null)[] = [0, null, 0];
```

Expected: `given 2, missing 1, total 0`.

Reference solution (the largest run is 27 steps):

```typescript
let given = 0;
let missing = 0;
let total = 0;
for (const m of marks) {
  if (m !== null) {
    given = given + 1;
    total = total + m;
  } else {
    missing = missing + 1;
  }
}
console.log("given " + given + ", missing " + missing + ", total " + total);
```

Mutants (line numbers count the solution's lines from 1):

- `truthy-skips-zero`: line 5: `m !== null` → `m`. Fails tests 1, 5. Why: "A mark of 0 was counted as missing: 0 counts as false in if (m). Ask exactly: m !== null."
- `given-counts-all`: line 6: `given = given + 1;` → removed; line 4: `for (const m of marks) {` → `for (const m of marks) { given = given + 1;`. Fails tests 1, 4, 5. Why: "given counted the missing marks too. Count a mark as given only when it is not null."
- `null-as-mark`: line 9: `missing = missing + 1;` → `given = given + 1;`. Fails tests 1, 4, 5. Why: "A null was counted as a mark given. null means missing: it is not a mark of 0."

Hint 1: "Go through marks. A mark that is not null is given: count it and add it to the total. A null is missing: count it there."

Hint 2 (the worked example): "marks are 7, null, 0, 9. 7 is given, total 7. null is missing. 0 is a mark, so it is given and the total stays 7. 9 is given, total 16. So: given 3, missing 1, total 16."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `m !== null` keeps a mark of 0, where `if (m)` would skip it | w3, the Fix (`stock !== undefined`) |
| 0 counts as false in a condition | w2, p1, the Trace (`out`), the Fix |
| two counters chosen by an `if` / `else` in a loop | the Trace |
| for-each over an array with `for (const x of a)` | plain use (T1, Java's for-each) |

---

### T5 · `typescript-s01-l05` · null and undefined

- **Concept.** Java has one kind of nothing, `null`. TypeScript has two: `null`, which code writes on purpose, and `undefined`, which the language gives for what is missing: an array box past the end (Java would throw), a field that was never set, an argument that was not passed, a `let` given no value, the result of a function with no `return`. `null == undefined` is `true` and `null === undefined` is `false` (T3). `a?.b` reads `b` only when `a` is not `null` or `undefined`, and gives `undefined` instead of crashing. `a ?? b` gives `b` only when `a` is `null` or `undefined`; unlike `||` (T4), it keeps `0` and `""`.
- **Goal.** "Read values that may be missing with ?. and give defaults with ??."
- **Length.** About 30 minutes: 3 Watch segments, 4 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: `undefined` as a value, an optional field `nick?` and an optional parameter `name?`, `?.`, `??`, a function with no `return` giving `undefined`, an index past the end. Known: T4's `||`, objects with fields (Java), for-each.
- **Warm-up.** `typescript-s01-l04` item `p2` (T4: `p || 20` replaces a 0 as well as a missing value).
- **Takeaways.**
  1. "Java has null. TypeScript also has undefined: a missing box, field or argument, or a let with no value."
  2. "a?.b gives undefined when a is null or undefined, instead of crashing."
  3. "a ?? b gives b only when a is null or undefined. Unlike ||, it keeps 0 and ""."

**Watch**

Watch 1 · `w1` · Where undefined comes from (8 steps). Viz: stackFrames.

```typescript
const names = ["Ann", "Bo"];
console.log(names[5]);
let city: string | undefined;
console.log(city);
const user: { name: string; nick?: string } = { name: "Ann" };
console.log(user.nick);
```

Output:

```text
undefined
undefined
undefined
```

Notes:
- line 2, hit 1, event Print: "In Java this index would crash. Here a missing box just gives undefined."
- line 4, hit 1, event Print: "A let given no value holds undefined, not null."
- line 6, hit 1, event Print: "nick was never set, so reading it gives undefined."

Watch 2 · `w2` · ?. stops at a missing object (6 steps). Viz: stackFrames.

```typescript
const ann: { address?: { city: string } } = {};
const bo: { address?: { city: string } } = { address: { city: "Oslo" } };
console.log(ann.address?.city);
console.log(bo.address?.city);
```

Output:

```text
undefined
Oslo
```

Notes:
- line 3, hit 1, event Print: "ann has no address. ?. stops there and gives undefined instead of crashing."
- line 4, hit 1, event Print: "bo has an address, so ?. goes on to its city."

Watch 3 · `w3` · ?? against || (7 steps). Viz: stackFrames.

```typescript
const saved: number | undefined = 0;
console.log(saved || 10);
console.log(saved ?? 10);
const unset: number | undefined = undefined;
console.log(unset ?? 10);
```

Output:

```text
10
0
10
```

Notes:
- line 2, hit 1, event Print: "|| takes 10, because 0 counts as false."
- line 3, hit 1, event Print: "?? takes 10 only for null or undefined, so the 0 is kept."
- line 5, hit 1, event Print: "unset is undefined, so ?? gives 10."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 4 steps. Viz: stackFrames.

```typescript
const order: { id: number; coupon?: { code: string } } = { id: 7 };
console.log(order.coupon?.code ?? "none");
```

Answer: `none`.

Wrong answer 1: `undefined` Why: "?. gives undefined here, and then ?? puts "none" in its place." Replay line 2, hit 1, event Print.

`p2` · "What does this print?" Asks the output; input `choice`, review `w3`, `warmupOk: true`; 4 steps. Viz: stackFrames.

```typescript
const volume: number | null = 0;
console.log(volume ?? 5, volume || 5);
```

Answer: `0 5`.

Wrong answer 1: `5 5` Why: "?? replaces only null or undefined. The 0 is kept, so volume ?? 5 is 0." Replay line 2, hit 1, event Print.

Wrong answer 2: `0 0` Why: "|| replaces every value that counts as false, and 0 does." Replay line 2, hit 1, event Print.

`p3` · "The second call gives no argument. What does this print?" Asks the output; input `choice`, review `w1`; 8 steps. Viz: stackFrames.

```typescript
function hello(name?: string): string {
  return "hi " + (name ?? "you");
}
console.log(hello("Ann"));
console.log(hello());
```

Answer:

```text
hi Ann
hi you
```

Wrong answer 1: 

```text
hi Ann
hi undefined
```

Why: "name was not given, so it is undefined, and ?? puts "you" in its place." Replay line 2, hit 2, event Return.

Wrong answer 2: 

```text
hi Ann
hi null
```

Why: "A missing argument is undefined, not null. ?? replaces it with "you"." Replay line 1, hit 2, event Call.

`p4` · "add has no return. What does this print?" Asks the output; input `text`, review `w1`; 6 steps. Viz: stackFrames.

```typescript
function add(a: number, b: number) {
  const s = a + b;
}
console.log(add(1, 2));
```

Answer: `undefined`.

Wrong answer 1: `3` Why: "add works out s but never gives it back. A function with no return gives back undefined." Replay line 3, hit 1, event Return.

**Trace table**

`t1` · "One row each time line 5 runs. Write the values right after it runs." Rows: each time line 5 runs (`line`) (4 rows, 23 steps). Columns: `i`, `s`, `total`. Given: row 1 `i`, row 1 `s`, row 1 `total`. Viz: iterationTable(line 3: i, s, total), stackFrames.

```typescript
const sizes = [3, 0, 5];
let total = 0;
for (let i = 0; i < 4; i++) {
  const s = sizes[i] ?? 1;
  total = total + s;
}
console.log(total);
```

| i | s | total |
|---|---|---|
| `0` | `3` | `3` |
| `1` | `0` | `3` |
| `2` | `5` | `8` |
| `3` | `1` | `9` |

Column why: `i`: "i counts 0, 1, 2, 3: one more than sizes has boxes." `s`: "sizes[3] is past the end, undefined, so ?? gives 1. A 0 is kept." `total`: "total adds s in every round."

**Planted bug (Fix)**

Story: "A missing discount means 10 percent off. A discount of 0 means the full price. This should print the price to pay." Viz: stackFrames.

Code given (`body` mode: the learner edits the code; each test's given lines come first, read-only):

```typescript
const discount = item.discount || 10;
const pay = item.price - item.price * discount / 100;
console.log(pay);
```

Fixed: line 1 (`const discount = item.discount || 10;`) becomes `const discount = item.discount ?? 10;`.

The fixed code:

```typescript
const discount = item.discount ?? 10;
const pay = item.price - item.price * discount / 100;
console.log(pay);
```

bugWhy: "|| also put 10 in place of the 0. ?? replaces only a missing discount."

Tests:

Fix test 1. Given:

```typescript
const item: { price: number; discount?: number } = { price: 80, discount: 25 };
```

Expected: `60`.

The planted bug passes this test.

Fix test 2. Given:

```typescript
const item: { price: number; discount?: number } = { price: 80 };
```

Expected: `72`.

The planted bug passes this test.

Fix test 3 [edge: a discount of 0]. Given:

```typescript
const item: { price: number; discount?: number } = { price: 80, discount: 0 };
```

Expected: `80`.

The planted bug prints `72`.

**From scratch** (`body`). Viz: iterationTable(line 4: seats, total), stackFrames.

Prompt (one line each, at most 50 characters):

```text
Print one line per room: its name, its host's
name or nobody, and its seats or 2 when not set
(0 seats is real): A: Ann, 4 seats. Then print
the total of the seats: total 6
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1 [example]. Given:

```typescript
interface Room { name: string; host?: { name: string }; seats?: number }
const rooms: Room[] = [{ name: "A", host: { name: "Ann" }, seats: 4 }, { name: "B" }];
```

Expected:

```text
A: Ann, 4 seats
B: nobody, 2 seats
total 6
```

Test 2 [edge: a room with 0 seats]. Given:

```typescript
interface Room { name: string; host?: { name: string }; seats?: number }
const rooms: Room[] = [{ name: "C", host: { name: "Bo" }, seats: 0 }];
```

Expected:

```text
C: Bo, 0 seats
total 0
```

Test 3 [edge: no rooms]. Given:

```typescript
interface Room { name: string; host?: { name: string }; seats?: number }
const rooms: Room[] = [];
```

Expected: `total 0`.

Test 4. Given:

```typescript
interface Room { name: string; host?: { name: string }; seats?: number }
const rooms: Room[] = [{ name: "D", seats: 3 }, { name: "E", host: { name: "Cy" } }];
```

Expected:

```text
D: nobody, 3 seats
E: Cy, 2 seats
total 5
```

Test 5. Given:

```typescript
interface Room { name: string; host?: { name: string }; seats?: number }
const rooms: Room[] = [{ name: "F", host: { name: "Di" }, seats: 0 }, { name: "G" }];
```

Expected:

```text
F: Di, 0 seats
G: nobody, 2 seats
total 2
```

Reference solution (the largest run is 18 steps):

```typescript
let total = 0;
for (const r of rooms) {
  const host = r.host?.name ?? "nobody";
  const seats = r.seats ?? 2;
  total = total + seats;
  console.log(r.name + ": " + host + ", " + seats + " seats");
}
console.log("total " + total);
```

Mutants (line numbers count the solution's lines from 1):

- `or-not-nullish`: line 4: `r.seats ?? 2` → `r.seats || 2`. Fails tests 2, 5. Why: "A room with 0 seats got 2: || replaces every value that counts as false. Use ?? to replace only a missing one."
- `host-no-default`: line 3: `r.host?.name ?? "nobody"` → `r.host?.name`. Fails tests 1, 4, 5. Why: "A room with no host printed undefined. ?. gives undefined there; put nobody in its place with ??."
- `total-skips-default`: line 5: `total + seats` → `total + (r.seats ?? 0)`. Fails tests 1, 4, 5. Why: "A room with no seats set has 2 seats, so the total must add 2 for it too. Add the seats you printed."

Hint 1: "For each room, take the host's name with ?. and give nobody with ??. Take the seats with ?? and 2. Add the seats to a total, and print it at the end."

Hint 2 (the worked example): "Room A has host Ann and 4 seats: A: Ann, 4 seats. Room B has neither, so its host is nobody and its seats are 2: B: nobody, 2 seats. 4 + 2 is 6, so it ends with total 6."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `?.` reads through an object that may be missing | w2, p1 |
| `??` gives a default for `undefined` | p1, p3, the Trace (`sizes[3]`) |
| `??` keeps 0 where `||` replaces it | w3, p2, the Trace (`sizes[1]` is 0), the Fix |
| a total over an array of objects | plain use (T1, Java) |

---

### T6 · `typescript-s01-l06` · Type annotations

- **Concept.** A type annotation (`n: number`, `(): string`) is checked by the compiler before the program runs and then erased: the running program has no types, so a value let in through `any` keeps what it really is, and neither an annotation nor `as` converts anything (`Number()` does). An `interface` describes a shape: any object with those fields fits it, without `implements` (Java's types are named; TypeScript's are structural). A union `number | string` is either type; `typeof v === "string"` asks at run time which one it is, and inside that `if` the compiler treats `v` as a string. This is the first lesson in `functions` mode: the parameter and return types are part of what the learner writes.
- **Goal.** "Write types for parameters and objects, knowing they are checked and then erased."
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: annotations on parameters, return types and variables, `interface`, structural typing, `any`, erasure, union types, `typeof` and narrowing, `as`. Known: Java's declared types, T3's `Number()` and `+` with text.
- **Warm-up.** `typescript-s01-l03` item `p3` (T3: `+` with a text joins (`"5" + 1` is `51`); `Number(...)` makes a number first).
- **Takeaways.**
  1. "Types are checked before the run and then erased. A type never converts a value; Number() does."
  2. "An interface is a shape. Any object with those fields fits it, with no implements."
  3. "number | string is a union: either one. typeof v === "string" tells which it is while running."

**Watch**

Watch 1 · `w1` · An interface is a shape (10 steps). Viz: stackFrames.

```typescript
interface Point {
  x: number;
  y: number;
}
function show(p: Point): string {
  return "(" + p.x + ", " + p.y + ")";
}
const a = { x: 1, y: 2 };
const b = { x: 5, y: 0, label: "far" };
console.log(show(a));
console.log(show(b));
```

Output:

```text
(1, 2)
(5, 0)
```

Notes:
- line 8, hit 1, event Declare: "a is a plain object. Nowhere does it say that it is a Point."
- line 5, hit 1, event Call: "a has an x and a y that are numbers, so it fits Point. No implements is needed."
- line 5, hit 2, event Call: "b has one more field, label. It still has the shape of a Point."

Watch 2 · `w2` · The types are gone when the code runs (6 steps). Viz: stackFrames.

```typescript
function addOne(n: number): number {
  return n + 1;
}
const typed: any = "4";
console.log(addOne(typed));
```

Output:

```text
41
```

Notes:
- line 4, hit 1, event Declare: "any switches the checks off: typed may be passed where a number is wanted."
- line 2, hit 1, event Return: "n is declared a number, but types are erased before the run. n holds "4", so + joins: "41"."

Watch 3 · `w3` · A union and typeof (10 steps). Viz: stackFrames.

```typescript
function size(v: number | string): number {
  if (typeof v === "string") {
    return v.length;
  }
  return v;
}
console.log(size("hello"));
console.log(size(3));
```

Output:

```text
5
3
```

Notes:
- line 1, hit 1, event Call: "v may be a number or a string. number | string is a union type."
- line 2, hit 1, event Condition: "typeof asks what v holds while the program runs. Inside this if, v is a string."
- line 5, hit 1, event Return: "After the if, v can only be a number, so TypeScript lets it be returned as one."

**Predict**

`p1` · "What does this print?" Asks the output; input `choice`, review `w3`; 3 steps. Viz: stackFrames.

```typescript
console.log(typeof 3, typeof "3", typeof undefined, typeof null);
```

Answer: `number string undefined object`.

Wrong answer 1: `number string undefined null` Why: "typeof null is "object", an old rule of the language. Check for null with === null." Replay line 1, hit 1, event Print.

Wrong answer 2: `number number undefined object` Why: ""3" is in quotes, so it is a string, whatever it holds." Replay line 1, hit 1, event Print.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 6 steps. Viz: stackFrames.

```typescript
function twice(n: number): number {
  return n + n;
}
const typed: any = "4";
console.log(twice(typed));
```

Answer: `44`.

Wrong answer 1: `8` Why: "The type number does not convert. n holds the text "4", and "4" + "4" joins to 44." Replay line 2, hit 1, event Return.

`p3` · "What does this print?" Asks the output; input `choice`, review `w3`, `warmupOk: true`; 9 steps. Viz: stackFrames.

```typescript
function label(id: number | string): string {
  if (typeof id === "number") {
    return "#" + (id + 1);
  }
  return "#" + id + 1;
}
console.log(label(4), label("4"));
```

Answer: `#5 #41`.

Wrong answer 1: `#5 #5` Why: "In the second call id is the text "4". "#" + "4" + 1 joins text: #41." Replay line 5, hit 1, event Return.

Wrong answer 2: `#41 #41` Why: "For the number 4, typeof id is "number": the brackets add first, 4 + 1 is 5." Replay line 3, hit 1, event Return.

**Trace table**

`t1` · "One row each time line 13 runs. Write the values right after it runs." Rows: each time line 13 runs (`line`) (3 rows, 18 steps). Columns: `w`, `width`. Given: row 1 `w`, row 1 `width`. Viz: iterationTable(line 11: w, width), stackFrames.

```typescript
interface Tag {
  name: string;
  size: number | string;
}
const tags: Tag[] = [
  { name: "a", size: 2 },
  { name: "b", size: "xyz" },
  { name: "c", size: 4 },
];
let width = 0;
for (const t of tags) {
  const w = typeof t.size === "string" ? t.size.length : t.size;
  width = width + w;
}
console.log(width);
```

| w | width |
|---|---|
| `2` | `2` |
| `3` | `5` |
| `4` | `9` |

Column why: `w`: "A number size counts as itself; a text size counts as its number of letters." `width`: "width adds w in each round."

**Planted bug (Fix)**

Story: "nextCount is given what was typed, a text or a number, and should give back that number plus 1." Viz: stackFrames.

Code given (`functions` mode: the learner edits these functions; each test's driver comes after them):

```typescript
function nextCount(typed: any): number {
  const count: number = typed;
  return count + 1;
}
```

Fixed: line 2 (`const count: number = typed;`) becomes `const count: number = Number(typed);`.

The fixed code:

```typescript
function nextCount(typed: any): number {
  const count: number = Number(typed);
  return count + 1;
}
```

bugWhy: "The type number on count converted nothing: types are erased. Number(typed) turns the text into a number."

Tests:

Fix test 1: `nextCount("3")`. Driver:

```typescript
console.log(nextCount("3"));
```

Expected: `4`.

The planted bug prints `31`.

Fix test 2: `nextCount(9)`. Driver:

```typescript
console.log(nextCount(9));
```

Expected: `10`.

The planted bug passes this test.

Fix test 3: `nextCount("0")` [edge: the text 0]. Driver:

```typescript
console.log(nextCount("0"));
```

Expected: `1`.

The planted bug prints `01`.

**From scratch** (`functions`). Viz: iterationTable(line 8: sum), stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write an interface named Item: a name, and a
price that is a number or a text like "2.5".
Write a function named total. It is given an
array of Items and gives back their price sum.
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1: `total([tea 2, cake "3.5"])` [example]. Driver:

```typescript
console.log(total([{ name: "tea", price: 2 }, { name: "cake", price: "3.5" }]));
```

Expected: `5.5`.

Test 2: `total([])` [edge: no items]. Driver:

```typescript
console.log(total([]));
```

Expected: `0`.

Test 3: `total([a 1.25, b 4])`. Driver:

```typescript
console.log(total([{ name: "a", price: 1.25 }, { name: "b", price: 4 }]));
```

Expected: `5.25`.

Test 4: `total([pen "0.5", ink "2"])` [edge: only texts]. Driver:

```typescript
console.log(total([{ name: "pen", price: "0.5" }, { name: "ink", price: "2" }]));
```

Expected: `2.5`.

Test 5: `total([box "12"])`. Driver:

```typescript
console.log(total([{ name: "box", price: "12" }]));
```

Expected: `12`.

Reference solution (the largest run is 13 steps):

```typescript
interface Item {
  name: string;
  price: number | string;
}

function total(items: Item[]): number {
  let sum = 0;
  for (const item of items) {
    sum = sum + Number(item.price);
  }
  return sum;
}
```

Mutants (line numbers count the solution's lines from 1):

- `as-number`: line 9: `Number(item.price)` → `(item.price as number)`. Fails tests 1, 4, 5. Why: "as number only tells the checker. The text stayed a text, so + joined it: 23.5. Number() converts it."
- `parse-int`: line 9: `Number(item.price)` → `parseInt(String(item.price))`. Fails tests 1, 3, 4. Why: "parseInt keeps only the whole part, so 3.5 became 3. Number() keeps the fraction."
- `only-numbers`: line 9: `sum = sum + Number(item.price);` → `if (typeof item.price === "number") sum = sum + item.price;`. Fails tests 1, 4, 5. Why: "The prices written as text were left out. Turn them into numbers and add them too."

Hint 1: "Start a sum at 0. For each item, turn its price into a number with Number, so that a text like "2.5" becomes 2.5, and add it. Give back the sum."

Hint 2 (the worked example): "tea costs 2 and cake costs "3.5". The sum starts at 0. Number of 2 is 2, so the sum is 2. Number of "3.5" is 3.5, so the sum is 5.5. total gives back 5.5."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| an `interface` with a field whose type is a union | the Trace (`Tag`, `size: number \| string`) |
| a parameter that is an array of an interface | the Trace (`Tag[]`), w1 |
| a type does not convert; `Number()` does | w2, p2, the Fix |
| a sum over an array | plain use (T1, Java) |

---

### T7 · `typescript-s01-l07` · Functions are values

- **Concept.** A function is a value, as a number is: it can be kept in a `const`, put in an array, passed to another function and called there. `function (n: number): number { ... }` and the arrow `(n: number): number => n * 2` both make one; an arrow without braces gives back its expression, an arrow with braces is a block that needs `return` (without it the result is `undefined`, T5). The type of a function value is written `(n: number) => number`, so a parameter can be typed to take one. Java reaches the same with lambdas and functional interfaces (Stage 11, after this course); here no interface is needed.
- **Goal.** "Keep functions in variables, pass them to functions and call them there."
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: function expressions, arrow functions with and without braces, function types `(n: number) => boolean`, a function as a parameter and in an array, calling a parameter. Known: T6's annotations, T5's `undefined` from a function with no `return`, Java's methods.
- **Warm-up.** `typescript-s01-l06` item `p2` (T6: a type is not checked at run time: an `any` text passed as a number gives `44`).
- **Takeaways.**
  1. "A function is a value: it can be kept in a variable, passed to a function and called there."
  2. "(n: number) => n * 2 is an arrow function. The type of such a value is (n: number) => number."
  3. "An arrow with braces needs return. Without one, it gives back undefined."

**Watch**

Watch 1 · `w1` · A function in a variable (10 steps). Viz: stackFrames.

```typescript
const double = function (n: number): number {
  return n * 2;
};
const triple = (n: number): number => n * 3;
console.log(double(4));
console.log(triple(4));
```

Output:

```text
8
12
```

Notes:
- line 1, hit 1, event Declare: "The function is a value. double holds it, as a variable holds a number."
- line 4, hit 1, event Declare: "=> makes an arrow function, a shorter way to write the same thing."
- line 4, hit 1, event Return: "With no braces, the arrow gives back n * 3 without a return."

Watch 2 · `w2` · A function passed to a function (13 steps). Viz: stackFrames.

```typescript
function apply(f: (n: number) => number, x: number): number {
  return f(x);
}
const double = (n: number): number => n * 2;
console.log(apply(double, 5));
console.log(apply((n) => n + 1, 5));
```

Output:

```text
10
6
```

Notes:
- line 1, hit 1, event Call: "f holds a function. Its type says: it takes a number and gives back a number."
- line 4, hit 1, event Call: "apply calls f, and here f is double."
- line 6, hit 1, event Call: "This time f is an arrow written right inside the call."

Watch 3 · `w3` · One change: braces need a return (10 steps). Viz: stackFrames.

```typescript
const half = (n: number) => n / 2;
const halfBlock = (n: number) => {
  n / 2;
};
console.log(half(8));
console.log(halfBlock(8));
```

Output:

```text
4
undefined
```

Notes:
- line 5, hit 1, event Print: "Without braces, the arrow gives back n / 2."
- line 6, hit 1, event Print: "With braces it is a block, and a block gives back nothing without return: undefined."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 9 steps. Viz: stackFrames.

```typescript
function twice(f: (n: number) => number, x: number): number {
  return f(f(x));
}
console.log(twice((n) => n + 3, 1));
```

Answer: `7`.

Wrong answer 1: `4` Why: "f runs twice: f(1) is 4, and then f(4) is 7." Replay line 2, hit 1, event Return.

Wrong answer 2: `6` Why: "f is not added to itself. It is called on 1, then called again on what it gave back." Replay line 4, hit 2, event Call.

`p2` · "What does this print?" Asks the output; input `choice`, review `w3`; 6 steps. Viz: stackFrames.

```typescript
const add = (a: number, b: number) => {
  a + b;
};
console.log(add(2, 3));
```

Answer: `undefined`.

Wrong answer 1: `5` Why: "The braces make a block. Without return, the arrow gives back undefined." Replay line 4, hit 1, event Print.

Wrong answer 2: `NaN` Why: "Nothing is computed wrong: a + b is 5, but the block never gives it back, so the result is undefined." Replay line 4, hit 1, event Print.

`p3` · "What does this print?" Asks the output; input `choice`, review `w2`, `warmupOk: true`; 16 steps. Viz: stackFrames.

```typescript
const steps = [(n: number) => n + 1, (n: number) => n * 10];
let v = 2;
for (const step of steps) {
  v = step(v);
}
console.log(v);
```

Answer: `30`.

Wrong answer 1: `21` Why: "The steps run in the order of the array: first + 1 gives 3, then * 10 gives 30." Replay line 4, hit 1, event Assign.

Wrong answer 2: `20` Why: "v changes in each round, so the second step gets 3, not 2." Replay line 4, hit 2, event Assign.

**Trace table**

`t1` · "One row each time line 4 runs. Write the values right after it runs." Rows: each time line 4 runs (`line`) (3 rows, 22 steps). Columns: `i`, `x`. Given: row 1 `i`, row 1 `x`. Viz: iterationTable(line 3: i, x), stackFrames.

```typescript
const step = (n: number): number => n * 2 + 1;
let x = 1;
for (let i = 1; i <= 3; i++) {
  x = step(x);
}
console.log(x);
```

| i | x |
|---|---|
| `1` | `3` |
| `2` | `7` |
| `3` | `15` |

Column why: `i`: "i counts the rounds: 1, 2, 3." `x`: "step is called on the x of the round before: x * 2 + 1."

**Planted bug (Fix)**

Story: "applyAll should run each function in turn, each on the result of the one before, and give back the last result." Viz: stackFrames.

Code given (`functions` mode: the learner edits these functions; each test's driver comes after them):

```typescript
function applyAll(x: number, fs: ((n: number) => number)[]): number {
  let v = x;
  for (const f of fs) {
    v = f(x);
  }
  return v;
}
```

Fixed: line 4 (`v = f(x);`) becomes `v = f(v);`.

The fixed code:

```typescript
function applyAll(x: number, fs: ((n: number) => number)[]): number {
  let v = x;
  for (const f of fs) {
    v = f(v);
  }
  return v;
}
```

bugWhy: "Each function got x, the first value, so only the last one counted. Pass v, the result so far."

Tests:

Fix test 1: `applyAll(2, [+ 1, * 10])`. Driver:

```typescript
console.log(applyAll(2, [(n) => n + 1, (n) => n * 10]));
```

Expected: `30`.

The planted bug prints `20`.

Fix test 2: `applyAll(5, [- 1])`. Driver:

```typescript
console.log(applyAll(5, [(n) => n - 1]));
```

Expected: `4`.

The planted bug passes this test.

Fix test 3: `applyAll(1, [* 2, * 2, * 2])` [edge: one function three times]. Driver:

```typescript
console.log(applyAll(1, [(n) => n * 2, (n) => n * 2, (n) => n * 2]));
```

Expected: `8`.

The planted bug prints `2`.

**From scratch** (`functions`). Viz: iterationTable(line 3: i, count), stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a function named countWhere. It is given
an array of numbers and a test: a function that
answers true or false for one number. It gives
back how many numbers pass the test.
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1: `countWhere([3, 8, 1, 6], n > 4)` [example]. Driver:

```typescript
console.log(countWhere([3, 8, 1, 6], (n) => n > 4));
```

Expected: `2`.

Test 2: `countWhere([], n > 0)` [edge: no numbers]. Driver:

```typescript
console.log(countWhere([], (n) => n > 0));
```

Expected: `0`.

Test 3: `countWhere([5, 5, 5], n === 5)` [edge: every number passes]. Driver:

```typescript
console.log(countWhere([5, 5, 5], (n) => n === 5));
```

Expected: `3`.

Test 4: `countWhere([2, 4, 7], even)`. Driver:

```typescript
console.log(countWhere([2, 4, 7], (n) => n % 2 === 0));
```

Expected: `2`.

Test 5: `countWhere([0, 1, 2], n < 1)`. Driver:

```typescript
console.log(countWhere([0, 1, 2], (n) => n < 1));
```

Expected: `1`.

Reference solution (the largest run is 30 steps):

```typescript
function countWhere(xs: number[], test: (n: number) => boolean): number {
  let count = 0;
  for (let i = 0; i < xs.length; i++) {
    if (test(xs[i])) {
      count = count + 1;
    }
  }
  return count;
}
```

Mutants (line numbers count the solution's lines from 1):

- `counts-fails`: line 4: `test(xs[i])` → `!test(xs[i])`. Fails tests 3, 4, 5. Why: "That counts the numbers that fail the test. Add 1 when test answers true."
- `tests-index`: line 4: `test(xs[i])` → `test(i)`. Fails tests 1, 3. Why: "test was given the place i, not the number in that place. Give it xs[i]."
- `skips-first`: line 3: `let i = 0` → `let i = 1`. Fails tests 3, 4, 5. Why: "The first number was never tested: the boxes start at 0."

Hint 1: "Start a count at 0. Go through the numbers; call test on each one and add 1 to the count when it answers true. Give back the count."

Hint 2 (the worked example): "The numbers are 3, 8, 1, 6 and the test is n > 4. 3 fails. 8 passes, count 1. 1 fails. 6 passes, count 2. So it gives back 2."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a parameter whose type is a function, such as `(n: number) => boolean` | w2, p1 (`twice`), the Fix (an array of functions) |
| calling the function held in a parameter on a value | w2, p1, the Trace (`step(x)`) |
| passing the right value to it: the number, not a counter | p3 and the Fix (`v`, not `x`) |
| a count in a loop over an array | plain use (Java, Stage 6) |

---

### T8 · `typescript-s01-l08` · Closures

- **Concept.** A function made inside another function keeps the variables around it (its closure) alive after the outer function has ended. It reads them when it runs, so it sees their latest value, and it may change them: a Java lambda may only use local variables that never change. Each call of the outer function makes new variables, so two closures made by two calls share nothing, and each round of a `for (let ...)` loop has its own variable (with `var`, T1, all rounds share one). The Stack tab shows the closure as its own box in the frame.
- **Goal.** "Make functions that keep and change their own variables between calls."
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: a function that gives back a function, a captured variable kept between calls, the closure box in a frame, one variable per round of `for (let ...)`. Known: T7's function values and types, T1's `let` and `var`.
- **Warm-up.** `typescript-s01-l07` item `p1` (T7: a function passed as a value and called twice).
- **Takeaways.**
  1. "A function keeps the variables around it alive, even after the function that made them has ended."
  2. "It reads them when it runs, so it sees their latest value. Java would not allow one that changes."
  3. "Each call of a maker makes new variables, so closures made by two calls share nothing."

**Watch**

Watch 1 · `w1` · A counter that remembers (23 steps). Viz: stackFrames.

```typescript
function makeCounter(): () => number {
  let n = 0;
  return () => {
    n = n + 1;
    return n;
  };
}
const a = makeCounter();
const b = makeCounter();
a();
a();
console.log(a(), b());
```

Output:

```text
3 1
```

Notes:
- line 2, hit 1, event Declare: "Each call of makeCounter makes a new n."
- line 4, hit 1, event Assign: "makeCounter has ended, but the arrow kept its n alive: n is in its closure."
- line 4, hit 4, event Assign: "b was made by a second call, so it has an n of its own, and starts at 1."

Watch 2 · `w2` · A closure reads the variable, not a copy (11 steps). Viz: stackFrames.

```typescript
let greeting = "hi";
const say = () => console.log(greeting);
say();
greeting = "bye";
say();
```

Output:

```text
hi
bye
```

Notes:
- line 4, hit 1, event Assign: "In Java a lambda may not use a variable that changes. Here it can."
- line 2, hit 2, event Print: "say reads greeting when it runs, so it sees bye now."

Watch 3 · `w3` · Each round of a let loop has its own i (19 steps). Viz: stackFrames.

```typescript
const fs: (() => number)[] = [];
for (let i = 0; i < 3; i++) {
  fs.push(() => i * 10);
}
console.log(fs[0](), fs[2]());
```

Output:

```text
0 20
```

Notes:
- line 3, hit 1, event Op: "The arrow keeps this round's i. A let in a for loop is a new variable each round."
- line 5, hit 1, event Print: "fs[0] still sees its own i, 0, and fs[2] sees 2."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 8 steps. Viz: stackFrames.

```typescript
let rate = 2;
const price = (n: number): number => n * rate;
rate = 3;
console.log(price(10));
```

Answer: `30`.

Wrong answer 1: `20` Why: "price reads rate when it is called, not when it was made. By then rate is 3." Replay line 2, hit 1, event Call.

`p2` · "What does this print?" Asks the output; input `choice`, review `w1`, `warmupOk: true`; 23 steps. Viz: stackFrames.

```typescript
function makeStepper(step: number): () => number {
  let total = 0;
  return () => {
    total = total + step;
    return total;
  };
}
const byTwo = makeStepper(2);
const byFive = makeStepper(5);
byTwo();
byFive();
console.log(byTwo(), byFive());
```

Answer: `4 10`.

Wrong answer 1: `4 5` Why: "byFive was called once before too, so its total is 5 + 5." Replay line 4, hit 4, event Assign.

Wrong answer 2: `9 14` Why: "Each call of makeStepper makes its own total, so the two steppers share nothing." Replay line 4, hit 3, event Assign.

Wrong answer 3: `2 5` Why: "A total is kept between calls. It does not start again at 0." Replay line 4, hit 3, event Assign.

`p3` · "Day 1's var, in a loop that makes arrows. What does this print?" Asks the output; input `choice`, review `w3`; 19 steps. Viz: stackFrames.

```typescript
const fs: (() => number)[] = [];
for (var i = 0; i < 3; i++) {
  fs.push(() => i * 10);
}
console.log(fs[0](), fs[2]());
```

Answer: `30 30`.

Wrong answer 1: `0 20` Why: "var makes one i for the whole script, not one per round. The arrows run after the loop, when i is 3." Replay line 5, hit 1, event Print.

Wrong answer 2: `20 20` Why: "After the last round, i++ made i 3, and only then did the loop stop." Replay line 2, hit 4, event Condition.

**Trace table**

`t1` · "One row each time line 4 runs. Write the values right after it runs." Rows: each time line 4 runs (`line`) (3 rows, 16 steps). Columns: `n`, `sum`. Given: row 1 `n`, row 1 `sum`. Viz: stackFrames.

```typescript
function makeTotal(): (n: number) => number {
  let sum = 0;
  return (n: number) => {
    sum = sum + n;
    return sum;
  };
}
const add = makeTotal();
add(5);
add(2);
console.log(add(8));
```

| n | sum |
|---|---|
| `5` | `5` |
| `2` | `7` |
| `8` | `15` |

Column why: `n`: "n is the value given to add in that call." `sum`: "sum lives in the closure, so it keeps growing from call to call."

**Planted bug (Fix)**

Story: "Each ticket machine made by makeTicket should give 1, 2, 3 on its calls. Two machines count apart." Viz: stackFrames.

Code given (`functions` mode: the learner edits these functions; each test's driver comes after them):

```typescript
function makeTicket(): () => number {
  return () => {
    let n = 0;
    n = n + 1;
    return n;
  };
}
```

Fixed: line 2 (`return () => {`) becomes `let n = 0;`; line 3 (`let n = 0;`) becomes `return () => {`.

The fixed code:

```typescript
function makeTicket(): () => number {
  let n = 0;
  return () => {
    n = n + 1;
    return n;
  };
}
```

bugWhy: "n was made new inside the arrow at every call, so it always started at 0. Make it once, outside the arrow."

Tests:

Fix test 1: `the second ticket`. Driver:

```typescript
const next = makeTicket();
next();
console.log(next());
```

Expected: `2`.

The planted bug prints `1`.

Fix test 2: `the first ticket`. Driver:

```typescript
const next = makeTicket();
console.log(next());
```

Expected: `1`.

The planted bug passes this test.

Fix test 3: `two machines` [edge: two machines]. Driver:

```typescript
const a = makeTicket();
const b = makeTicket();
a();
a();
console.log(a(), b());
```

Expected: `3 1`.

The planted bug prints `1 1`.

**From scratch** (`functions`). Viz: stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a function named makeLimiter. It is given
a limit and gives back a function. That function
answers true for its first limit calls, then
false. Each limiter counts its own calls.
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1: `makeLimiter(2), 3 calls` [example]. Driver:

```typescript
const ok = makeLimiter(2);
console.log(ok(), ok(), ok());
```

Expected: `true true false`.

Test 2: `makeLimiter(0), 2 calls` [edge: a limit of 0]. Driver:

```typescript
const ok = makeLimiter(0);
console.log(ok(), ok());
```

Expected: `false false`.

Test 3: `two limiters of 1` [edge: two limiters]. Driver:

```typescript
const a = makeLimiter(1);
const b = makeLimiter(1);
a();
console.log(a(), b());
```

Expected: `false true`.

Test 4: `makeLimiter(3), 5 calls`. Driver:

```typescript
const ok = makeLimiter(3);
console.log(ok(), ok(), ok(), ok(), ok());
```

Expected: `true true true false false`.

Reference solution (the largest run is 22 steps):

```typescript
function makeLimiter(limit: number): () => boolean {
  let used = 0;
  return () => {
    used = used + 1;
    return used <= limit;
  };
}
```

Mutants (line numbers count the solution's lines from 1):

- `one-short`: line 5: `used <= limit` → `used < limit`. Fails tests 1, 3, 4. Why: "The last allowed call answered false. A call that makes used equal to limit is still allowed."
- `count-in-arrow`: line 2: `let used = 0;` → removed; line 3: `return () => {` → `return () => { let used = 0;`. Fails tests 1, 3, 4. Why: "used was made new at every call, so each call looked like the first. Make it once, outside the arrow."
- `count-shared`: line 2: `let used = 0;` → removed; line 1: `function makeLimiter` → `let used = 0; function makeLimiter`. Fails test 3. Why: "Two limiters shared one count, made outside makeLimiter. Make it inside, so each call of makeLimiter makes its own."

Hint 1: "Inside makeLimiter, before giving back the arrow, keep a count of calls in a let. Each call of the arrow adds 1 and answers whether the count is still within the limit."

Hint 2 (the worked example): "makeLimiter(2): the count starts at 0. The first call makes it 1, and 1 is within 2: true. The second makes it 2: true. The third makes it 3, more than 2: false."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a `let` in the maker, outside the arrow, kept from call to call | w1, p2, the Trace (`sum`), the Fix |
| each call of the maker makes its own variable | p2, the Fix (test 3, two machines) |
| the arrow changes the variable and answers from its new value | p1, the Trace |
| a function type for a function that gives back a `boolean` | plain use (T7) |

---

### T9 · `typescript-s01-l09` · Objects and arrays

- **Concept.** An object is written as a literal, `{ items: 2, owner: "Ann" }`, with no class, and an array as `[9, 7, 4]`. A variable holds an arrow to it, as in Java: two variables can share one object, `===` asks for one object (T3's text comparison is for strings only), and `const` stops the variable from changing, not the object. `{ ...a, x: 1 }` and `[...a]` make a new object or array with the same fields or boxes (a shallow copy: a field holding an array still shares it); a field written after the spread replaces the copied one. `const { name, age } = user` and `const [first, ...rest] = list` take values out (destructuring), also in the head of a `for...of`.
- **Goal.** "Build objects and arrays, copy them with spread and take them apart."
- **Length.** About 30 minutes: 3 Watch segments, 4 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: object and array literals, spread in objects and arrays, shallow copies, destructuring with defaults and rest, `===` on objects. Known: Java's references, `null`, arrays, T6's interfaces.
- **Warm-up.** `typescript-s01-l05` item `p1` (T5: `?.` and `??` on a field that may be missing).
- **Takeaways.**
  1. "{ } makes an object and [ ] an array, with no class. A variable holds an arrow to it, as in Java."
  2. "const stops the variable from changing, not the object. { ...a } and [...a] make shallow copies."
  3. "=== on objects asks for one object. { a, b } = obj and [x, ...rest] = arr take values out."

**Watch**

Watch 1 · `w1` · Two names, one object (8 steps). Viz: heapGraph, stackFrames.

```typescript
const cart = { items: 2, owner: "Ann" };
const same = cart;
same.items = 5;
console.log(cart.items);
cart.owner = "Bo";
console.log(same);
```

Output:

```text
5
{ items: 5, owner: 'Bo' }
```

Notes:
- line 1, hit 1, event Declare: "An object written with braces: no class is needed. cart holds an arrow to it, as in Java."
- line 2, hit 1, event Declare: "same gets the same arrow. There is still one object."
- line 3, hit 1, event Assign: "cart is const, but const only stops cart from pointing elsewhere. The object can change."

Watch 2 · `w2` · A copy with spread (7 steps). Viz: heapGraph, stackFrames.

```typescript
const cart = { items: 2, tags: ["new"] };
const copy = { ...cart, items: 9 };
copy.tags.push("sale");
console.log(cart.items, copy.items);
console.log(cart.tags);
```

Output:

```text
2 9
[ 'new', 'sale' ]
```

Notes:
- line 2, hit 1, event Declare: "{ ...cart } makes a new object with cart's fields. items: 9, written after, replaces one."
- line 3, hit 1, event Op: "The copy is shallow: copy.tags is the same array as cart.tags."
- line 5, hit 1, event Print: "So cart sees the new tag too."

Watch 3 · `w3` · Taking values out (9 steps). Viz: heapGraph, stackFrames.

```typescript
const user = { name: "Ann", age: 30, city: "Oslo" };
const { name, age } = user;
const scores = [9, 7, 4];
const [first, ...rest] = scores;
console.log(name, age, first, rest);
```

Output:

```text
Ann 30 9 [ 7, 4 ]
```

Notes:
- line 2, hit 1, event Declare: "{ name, age } = user makes two variables from the fields with those names."
- line 4, hit 1, event Declare: "[first, ...rest] takes the first box, and the rest as a new array."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 6 steps. Viz: heapGraph, stackFrames.

```typescript
const box = { n: 1 };
const other = box;
other.n = 7;
console.log(box.n);
```

Answer: `7`.

Wrong answer 1: `1` Why: "other and box are two names for one object. Changing other.n changes box.n." Replay line 3, hit 1, event Assign.

`p2` · "What does this print?" Asks the output; input `choice`, review `w2`, `warmupOk: true`; 7 steps. Viz: heapGraph, stackFrames.

```typescript
const a = { n: 1, tags: ["x"] };
const b = { ...a };
b.n = 2;
b.tags.push("y");
console.log(a.n, a.tags.length);
```

Answer: `1 2`.

Wrong answer 1: `1 1` Why: "Spread copied the arrow to tags, not the array. a and b share one tags array." Replay line 4, hit 1, event Op.

Wrong answer 2: `2 2` Why: "b is a new object, so b.n = 2 does not change a.n." Replay line 3, hit 1, event Assign.

`p3` · "What does this print?" Asks the output; input `choice`, review `w1`; 6 steps. Viz: heapGraph, stackFrames.

```typescript
const p = { x: 1 };
const q = { x: 1 };
const r = p;
console.log(p === q, p === r);
```

Answer: `false true`.

Wrong answer 1: `true true` Why: "=== on objects asks for one object, like == in Java. p and q are two objects with equal fields." Replay line 2, hit 1, event Declare.

Wrong answer 2: `false false` Why: "r was given p's arrow, so they are one object: p === r is true." Replay line 3, hit 1, event Declare.

`p4` · "What does this print?" Asks the output; input `choice`, review `w3`; 6 steps. Viz: heapGraph, stackFrames.

```typescript
const [a, b = 5, ...others] = [1, undefined, 3, 4];
console.log(a, b, others.length);
```

Answer: `1 5 2`.

Wrong answer 1: `1 undefined 2` Why: "A default after = is used when the box holds undefined, so b is 5." Replay line 1, hit 1, event Declare.

Wrong answer 2: `1 5 3` Why: "...others takes what is left after a and b: 3 and 4." Replay line 1, hit 1, event Declare.

**Trace table**

`t1` · "One row each time line 8 runs. Write the values right after it runs." Rows: each time line 8 runs (`line`) (3 rows, 18 steps). Columns: `name`, `qty`, `total`. Given: row 1 `name`, row 1 `qty`, row 1 `total`. Viz: iterationTable(line 7: name, qty, total), heapGraph.

```typescript
const stock = [
  { name: "pen", qty: 3 },
  { name: "ink", qty: 0 },
  { name: "pad", qty: 5 },
];
let total = 0;
for (const { name, qty } of stock) {
  total = total + qty;
}
console.log(total);
```

| name | qty | total |
|---|---|---|
| `"pen"` | `3` | `3` |
| `"ink"` | `0` | `3` |
| `"pad"` | `5` | `8` |

Column why: `name`: "Each round takes name out of the next object of stock." `qty`: "qty is taken out of the same object as name." `total`: "total adds qty in each round."

**Planted bug (Fix)**

Story: "withPrice should give back a new item with the new price, and leave the item it was given as it was." Viz: heapGraph, stackFrames.

Code given (`functions` mode: the learner edits these functions; each test's driver comes after them):

```typescript
interface Item {
  name: string;
  price: number;
}

function withPrice(item: Item, price: number): Item {
  const copy = item;
  copy.price = price;
  return copy;
}
```

Fixed: line 7 (`const copy = item;`) becomes `const copy = { ...item };`.

The fixed code:

```typescript
interface Item {
  name: string;
  price: number;
}

function withPrice(item: Item, price: number): Item {
  const copy = { ...item };
  copy.price = price;
  return copy;
}
```

bugWhy: "copy = item copied the arrow, not the object, so the old item changed too. { ...item } makes a new object."

Tests:

Fix test 1: `withPrice(pen at 2, 3)`. Driver:

```typescript
const a = { name: "pen", price: 2 };
const b = withPrice(a, 3);
console.log(a.price, b.price);
```

Expected: `2 3`.

The planted bug prints `3 3`.

Fix test 2: `withPrice(ink at 5, 5)`. Driver:

```typescript
const a = { name: "ink", price: 5 };
const b = withPrice(a, 5);
console.log(a.price, b.price);
```

Expected: `5 5`.

The planted bug passes this test.

Fix test 3: `two new prices for pad` [edge: two new prices]. Driver:

```typescript
const a = { name: "pad", price: 1 };
const b = withPrice(a, 4);
const c = withPrice(a, 6);
console.log(a.price, b.price, c.price);
```

Expected: `1 4 6`.

The planted bug prints `6 6 6`.

**From scratch** (`functions`). Viz: heapGraph, stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a function named older. It is given an
array of people (a name and an age) and years.
It gives back a new array of new people, each
years older. The people given stay unchanged.
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1: `older([Ann 30, Bo 5], 2)` [example]. Driver:

```typescript
const ps = [{ name: "Ann", age: 30 }, { name: "Bo", age: 5 }];
const qs = older(ps, 2);
console.log(qs[0].age, qs[1].age, ps[0].age);
```

Expected: `32 7 30`.

Test 2: `older([], 3)` [edge: no people]. Driver:

```typescript
console.log(older([], 3).length);
```

Expected: `0`.

Test 3: `older([Cy 40], 10)` [edge: the person given is unchanged]. Driver:

```typescript
const ps = [{ name: "Cy", age: 40 }];
const qs = older(ps, 10);
console.log(ps[0].age, qs[0].age, qs[0].name);
```

Expected: `40 50 Cy`.

Test 4: `older([Di 1], 0)` [edge: a new array of new objects]. Driver:

```typescript
const ps = [{ name: "Di", age: 1 }];
const qs = older(ps, 0);
console.log(qs === ps, qs[0] === ps[0], qs[0].age);
```

Expected: `false false 1`.

Test 5: `older([Ed 20, Fay 21, Gus 22], 1)`. Driver:

```typescript
const ps = [{ name: "Ed", age: 20 }, { name: "Fay", age: 21 }, { name: "Gus", age: 22 }];
const qs = older(ps, 1);
console.log(qs[0].age, qs[1].age, qs[2].age);
```

Expected: `21 22 23`.

Reference solution (the largest run is 18 steps):

```typescript
interface Person {
  name: string;
  age: number;
}

function older(people: Person[], years: number): Person[] {
  const result: Person[] = [];
  for (const p of people) {
    result.push({ ...p, age: p.age + years });
  }
  return result;
}
```

Mutants (line numbers count the solution's lines from 1):

- `changes-given`: line 9: `result.push({ ...p, age: p.age + years });` → `p.age = p.age + years; result.push(p);`. Fails tests 1, 3, 4. Why: "The people given got older too: p is an arrow to the caller's object. Push a copy made with spread."
- `same-people`: line 9: `result.push({ ...p, age: p.age + years });` → `result.push(p);`. Fails tests 1, 3, 4, 5. Why: "The new array holds the same people, still at their old ages. Push a new object for each, with the new age."
- `gives-back-given`: line 11: `return result;` → `return people;`. Fails tests 1, 3, 4, 5. Why: "The array given came back, not the new one. Give back result."

Hint 1: "Make an empty array for the result. For each person, push a new object: a copy made with spread, with age replaced by the age plus years. Give back the new array."

Hint 2 (the worked example): "Ann is 30, Bo is 5, and years is 2. The copy of Ann gets age 32 and the copy of Bo age 7. The new array holds the two copies, and Ann herself is still 30: it prints 32 7 30."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a copy made with spread, with one field replaced after it | w2 (`items: 9`), the Fix (`{ ...item }`) |
| a copy is a new object: changing it leaves the old one | p1 (an alias changes the old one), p2, the Fix |
| a new array built by pushing new objects, given back | the Trace walks an array of objects; plain use of `push` (T8's Watch 3) |
| an interface for the objects given | plain use (T6) |

---

### T10 · `typescript-s01-l10` · map, filter, reduce

- **Concept.** Arrays have `map` (a new array of what a function gives back for each item), `filter` (a new array of the items for which a function answers true) and `reduce` (one value folded from the items, starting from a value you give). They are Java's stream steps, built into every array and eager: each runs over the whole array and gives back a finished array at once, so the order of the work differs from a lazy Java stream, and there is no `stream()` or `collect`. The array they are called on is not changed. `reduce` without a start uses the first item, and on an empty array stops with a `TypeError`.
- **Goal.** "Turn arrays into new arrays and single values with map, filter and reduce."
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: `map`, `filter`, `reduce` with and without a start, chaining them, eager against lazy. Known: T7's arrow functions, T9's arrays and objects, T6's interfaces.
- **Warm-up.** `typescript-s01-l07` item `p3` (T7: an array of functions applied in turn).
- **Takeaways.**
  1. "map and filter call a function on every item and give back a new array. The old one is unchanged."
  2. "Each runs over the whole array at once. A Java stream is lazy and takes one item through every step."
  3. "reduce(f, start) folds an array into one value. Give it a start: an empty array without one crashes."

**Watch**

Watch 1 · `w1` · map and filter make new arrays (18 steps). Viz: stackFrames, heapGraph.

```typescript
const prices = [4, 12, 7];
const doubled = prices.map((p) => p * 2);
const cheap = prices.filter((p) => p < 10);
console.log(doubled, cheap, prices);
```

Output:

```text
[ 8, 24, 14 ] [ 4, 7 ] [ 4, 12, 7 ]
```

Notes:
- line 2, hit 1, event Declare: "map called the arrow on each price and put what it gave back into a new array."
- line 3, hit 1, event Declare: "filter kept the prices for which the arrow answered true."
- line 4, hit 1, event Print: "prices is unchanged: map and filter each made a new array."

Watch 2 · `w2` · Each step runs over the whole array first (22 steps). Viz: stackFrames.

```typescript
const r = [1, 2, 3]
  .map((n) => {
    console.log("map " + n);
    return n * 2;
  })
  .filter((n) => {
    console.log("filter " + n);
    return n > 2;
  });
console.log(r);
```

Output:

```text
map 1
map 2
map 3
filter 2
filter 4
filter 6
[ 4, 6 ]
```

Notes:
- line 3, hit 3, event Print: "map has run on every number before filter starts. A Java stream takes one number through both."
- line 7, hit 1, event Print: "filter now gets map's whole new array: 2, 4, 6."

Watch 3 · `w3` · reduce folds an array into one value (18 steps). Viz: stackFrames.

```typescript
const prices = [4, 12, 7];
const total = prices.reduce((sum, p) => sum + p, 0);
const most = prices.reduce((best, p) => (p > best ? p : best), 0);
console.log(total, most);
```

Output:

```text
23 12
```

Notes:
- line 2, hit 1, event Call: "reduce calls the arrow with the sum so far, which starts at 0, and the next price."
- line 2, hit 1, event Declare: "What the last call gave back is the result: 4, then 16, then 23."
- line 3, hit 1, event Declare: "The same fold can keep the largest value instead of a sum."

**Predict**

`p1` · "In which order are the lines printed?" Asks the output; input `choice`, review `w2`; 14 steps. Viz: stackFrames.

```typescript
[5, 1].map((n) => {
  console.log("m" + n);
  return n + 1;
}).filter((n) => {
  console.log("f" + n);
  return true;
});
```

Answer:

```text
m5
m1
f6
f2
```

Wrong answer 1: 

```text
m5
f6
m1
f2
```

Why: "map finishes the whole array first. Only then does filter run, over map's new array." Replay line 2, hit 2, event Print.

Wrong answer 2: 

```text
m5
m1
f5
f1
```

Why: "filter is called on what map gave back: 6 and 2." Replay line 5, hit 1, event Print.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 10 steps. Viz: stackFrames.

```typescript
const total = [3, 5, 2].reduce((acc, n) => acc + n * 2, 1);
console.log(total);
```

Answer: `21`.

Wrong answer 1: `20` Why: "The start is 1, not 0: 1 + 6 + 10 + 4 is 21." Replay line 1, hit 1, event Call.

Wrong answer 2: `11` Why: "Each n is doubled before it is added: 6, 10 and 4." Replay line 1, hit 1, event Return.

`p3` · "What does this print?" Asks the output; input `choice`, review `w1`, `warmupOk: true`; 17 steps. Viz: stackFrames, heapGraph.

```typescript
const xs = [4, 9, 16];
const ys = xs.map((n) => n / 2);
console.log(xs[0], ys[0], xs.filter((n) => n > 5).length);
```

Answer: `4 2 2`.

Wrong answer 1: `2 2 2` Why: "map gives back a new array. xs still holds 4, 9 and 16." Replay line 2, hit 1, event Declare.

Wrong answer 2: `4 2 3` Why: "filter keeps only 9 and 16, the numbers above 5." Replay line 3, hit 1, event Print.

**Trace table**

`t1` · "One row each time line 3 runs. Write the values right after it runs." Rows: each time line 3 runs (`line`) (3 rows, 14 steps). Columns: `sum`, `p`, `next`. Given: row 1 `sum`, row 1 `p`, row 1 `next`. Viz: stackFrames.

```typescript
const prices = [4, 10, 6];
const total = prices.reduce((sum, p) => {
  const next = sum + p;
  return next;
}, 0);
console.log(total);
```

| sum | p | next |
|---|---|---|
| `0` | `4` | `4` |
| `4` | `10` | `14` |
| `14` | `6` | `20` |

Column why: `sum`: "sum is what the call before gave back; in the first call it is the start, 0." `p`: "p is the next price of the array." `next`: "next is sum + p, and it becomes the sum of the next call."

**Planted bug (Fix)**

Story: "total should give back the sum of the prices, and 0 when there are no prices." Viz: stackFrames.

Code given (`functions` mode: the learner edits these functions; each test's driver comes after them):

```typescript
function total(prices: number[]): number {
  return prices.reduce((a, b) => a + b);
}
```

Fixed: line 2 (`return prices.reduce((a, b) => a + b);`) becomes `return prices.reduce((a, b) => a + b, 0);`.

The fixed code:

```typescript
function total(prices: number[]): number {
  return prices.reduce((a, b) => a + b, 0);
}
```

bugWhy: "Without a start, reduce has nothing to begin with when the array is empty, and stops with a TypeError. Start at 0."

Tests:

Fix test 1: `total([2, 3])`. Driver:

```typescript
console.log(total([2, 3]));
```

Expected: `5`.

The planted bug passes this test.

Fix test 2: `total([])` [edge: no prices]. Driver:

```typescript
console.log(total([]));
```

Expected: `0`.

The planted bug prints nothing. It ends with an uncaught `TypeError`: Reduce of empty array with no initial value.

Fix test 3: `total([7])`. Driver:

```typescript
console.log(total([7]));
```

Expected: `7`.

The planted bug passes this test.

**From scratch** (`functions`). Viz: stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a function named stockReport. It is given
an array of items, each with a name, a price and
inStock, true or false. It gives back a text:
in stock 2, total 5 (count and price total).
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1: `stockReport([pen 2 yes, ink 5 no, pad 3 yes])` [example]. Driver:

```typescript
console.log(stockReport([
  { name: "pen", price: 2, inStock: true },
  { name: "ink", price: 5, inStock: false },
  { name: "pad", price: 3, inStock: true },
]));
```

Expected: `in stock 2, total 5`.

Test 2: `stockReport([cup 4 no])` [edge: nothing in stock]. Driver:

```typescript
console.log(stockReport([
  { name: "cup", price: 4, inStock: false },
]));
```

Expected: `in stock 0, total 0`.

Test 3: `stockReport([])` [edge: no items]. Driver:

```typescript
console.log(stockReport([
]));
```

Expected: `in stock 0, total 0`.

Test 4: `stockReport([a 1.5 yes, b 2.5 yes])` [edge: everything in stock]. Driver:

```typescript
console.log(stockReport([
  { name: "a", price: 1.5, inStock: true },
  { name: "b", price: 2.5, inStock: true },
]));
```

Expected: `in stock 2, total 4`.

Test 5: `stockReport([x 10 yes, y 1 no, z 1 no])`. Driver:

```typescript
console.log(stockReport([
  { name: "x", price: 10, inStock: true },
  { name: "y", price: 1, inStock: false },
  { name: "z", price: 1, inStock: false },
]));
```

Expected: `in stock 1, total 10`.

Reference solution (the largest run is 21 steps):

```typescript
interface Item {
  name: string;
  price: number;
  inStock: boolean;
}

function stockReport(items: Item[]): string {
  const inStock = items.filter((it) => it.inStock);
  const total = inStock.map((it) => it.price).reduce((a, b) => a + b, 0);
  return "in stock " + inStock.length + ", total " + total;
}
```

Mutants (line numbers count the solution's lines from 1):

- `keeps-the-others`: line 8: `(it) => it.inStock` → `(it) => !it.inStock`. Fails tests 1, 2, 4, 5. Why: "filter kept the items that are not in stock. Keep those for which inStock is true."
- `counts-all`: line 10: `inStock.length` → `items.length`. Fails tests 1, 2, 5. Why: "The count was of every item: filter made a new array, and items is still the whole list. Count the filtered one."
- `totals-all`: line 9: `inStock.map` → `items.map`. Fails tests 1, 2, 5. Why: "The total added every price. filter does not change items: add up the prices of the filtered array."

Hint 1: "Keep the items in stock with filter. Take their prices with map and add them with reduce, starting at 0. Put the count and the total into the text."

Hint 2 (the worked example): "pen 2 is in stock, ink 5 is not, pad 3 is. filter keeps pen and pad: that is 2. map gives 2 and 3, and reduce adds them from 0 to 5. So it gives back in stock 2, total 5."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `filter` with a test on a field | w1, p3, the Fix's neighbour p1 |
| `map` to one field or value of each item | w1, w2, p3 |
| `reduce` adding from a start of 0 | w3, p2, the Trace, the Fix |
| the filtered array is a new one; the array given is unchanged | w1, p3 |

---

### T11 · `typescript-s01-l11` · Classes, briefly

- **Concept.** Classes work as in Java: `new`, constructors, methods, `extends`, `super(...)`, overriding where the object decides, `private`, `static`. What differs: every field is declared with its type (a field never set holds `undefined`); `public`, `private` or `readonly` before a constructor parameter makes it a field and fills it; inside a class, a field or method is always reached through `this` (leaving it out is a compile error); there is one constructor, no overloading; `private` is checked by the compiler and erased; and a class type is a shape like an interface (T6), so a plain object with the right fields fits it.
- **Goal.** "Write a class with fields, a constructor and methods that use this."
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: field declarations with types and starting values, parameter properties, `this` required, one constructor, class types as shapes. Known: Java's classes, inheritance and overriding (Stage 8), T9's objects.
- **Warm-up.** `typescript-s01-l09` item `p1` (T9: two names for one object).
- **Takeaways.**
  1. "Fields are declared with their types. public or private before a constructor parameter makes it a field."
  2. "Inside a class, a field or method is always reached through this."
  3. "extends, super and overriding work as in Java. A class type is a shape that a plain object can fit."

**Watch**

Watch 1 · `w1` · Fields from the constructor, and this (15 steps). Viz: heapGraph, stackFrames.

```typescript
class Account {
  constructor(public owner: string, private balance: number) {}

  deposit(n: number): void {
    this.balance = this.balance + n;
  }

  report(): string {
    return this.owner + " has " + this.balance;
  }
}
const acc = new Account("Ann", 5);
acc.deposit(3);
console.log(acc.report());
```

Output:

```text
Ann has 8
```

Notes:
- line 2, hit 1, event Call: "public owner in the constructor makes a field and fills it. No this.owner = owner is needed."
- line 5, hit 1, event Assign: "Inside a method a field is always this.balance. Without this it is an error, unlike Java."
- line 14, hit 1, event Print: "private is checked before the run: outside the class, acc.balance would not compile."

Watch 2 · `w2` · A class type is a shape too (14 steps). Viz: heapGraph, stackFrames.

```typescript
class Point {
  constructor(public x: number, public y: number) {}
}
function dist(p: Point): number {
  return Math.abs(p.x) + Math.abs(p.y);
}
console.log(dist(new Point(3, -4)));
console.log(dist({ x: 1, y: 1 }));
```

Output:

```text
7
2
```

Notes:
- line 4, hit 1, event Call: "dist wants a Point, and gets one made with new."
- line 4, hit 2, event Call: "A plain object with x and y fits Point too: TypeScript compares shapes, not class names."

Watch 3 · `w3` · extends and super, as in Java (26 steps). Viz: heapGraph, stackFrames.

```typescript
class Animal {
  constructor(public name: string) {}
  speak(): string {
    return this.name + " makes a sound";
  }
}
class Dog extends Animal {
  speak(): string {
    return super.speak() + ": woof";
  }
}
const pets: Animal[] = [new Animal("Cat"), new Dog("Rex")];
for (const p of pets) {
  console.log(p.speak());
}
```

Output:

```text
Cat makes a sound
Rex makes a sound: woof
```

Notes:
- line 12, hit 1, event Declare: "Dog writes no constructor, so Animal's runs for it, given the same name."
- line 8, hit 1, event Call: "The object decides which speak runs, as in Java: Rex is a Dog."
- line 4, hit 2, event Return: "super.speak() ran the parent's version first."

**Predict**

`p1` · "What does this print?" Asks the output; input `choice`, review `w1`; 7 steps. Viz: heapGraph, stackFrames.

```typescript
class Tag {
  label?: string;
  size = 1;
}
const t = new Tag();
console.log(t.label, t.size);
```

Answer: `undefined 1`.

Wrong answer 1: `null 1` Why: "A field that is never set holds undefined, not null as in Java." Replay line 6, hit 1, event Print.

Wrong answer 2: `undefined undefined` Why: "size = 1 gives that field its starting value. Only label, which has none, is undefined." Replay line 5, hit 1, event Declare.

`p2` · "What does this print?" Asks the output; input `choice`, review `w1`, `warmupOk: true`; 8 steps. Viz: heapGraph, stackFrames.

```typescript
class Pair {
  constructor(public name: string, count: number) {}
}
console.log(new Pair("a", 2));
```

Answer: `Pair { name: 'a' }`.

Wrong answer 1: `Pair { name: 'a', count: 2 }` Why: "Only a parameter with public, private or readonly becomes a field. count is just a parameter." Replay line 2, hit 1, event Call.

Wrong answer 2: `Pair {}` Why: "public name makes a field and fills it with "a"." Replay line 2, hit 1, event Call.

`p3` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 13 steps. Viz: heapGraph, stackFrames.

```typescript
class Shape {
  area(): number {
    return 0;
  }
  describe(): string {
    return "area " + this.area();
  }
}
class Square extends Shape {
  constructor(private side: number) {
    super();
  }
  area(): number {
    return this.side * this.side;
  }
}
console.log(new Square(3).describe());
```

Answer: `area 9`.

Wrong answer 1: `area 0` Why: "this is the Square, so this.area() runs Square's area, as in Java." Replay line 13, hit 1, event Call.

**Trace table**

`t1` · "One row each time line 11 runs. Write the values right after it runs." Rows: each time line 11 runs (`line`) (3 rows, 27 steps). Columns: `n`, `shown`. Given: row 1 `n`, row 1 `shown`. Viz: heapGraph, stackFrames.

```typescript
class Tally {
  private total = 0;
  add(n: number): number {
    this.total = this.total + n;
    return this.total;
  }
}
const t = new Tally();
let shown = 0;
for (const n of [5, 10, 3]) {
  shown = t.add(n);
}
console.log(shown);
```

| n | shown |
|---|---|
| `5` | `5` |
| `10` | `15` |
| `3` | `18` |

Column why: `n`: "n takes 5, 10 and 3 in turn." `shown`: "add changes this.total, the field of t, so the total keeps growing between calls."

**Planted bug (Fix)**

Story: "add should add n to the total the Tally keeps, and value should give that total back." Viz: heapGraph, stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver comes after them):

```typescript
class Tally {
  private total = 0;

  add(n: number): void {
    let total = this.total;
    total = total + n;
  }

  value(): number {
    return this.total;
  }
}
```

Fixed: lines 5 and 6 (`let total = this.total;`, `total = total + n;`) become one line, `this.total = this.total + n;`.

The fixed code:

```typescript
class Tally {
  private total = 0;

  add(n: number): void {
    this.total = this.total + n;
  }

  value(): number {
    return this.total;
  }
}
```

bugWhy: "let total copied the number into a local variable, and only the copy grew. The field changes only through this.total."

Tests:

Fix test 1: `add 4, add 6`. Driver:

```typescript
const t = new Tally();
t.add(4);
t.add(6);
console.log(t.value());
```

Expected: `10`.

The planted bug prints `0`.

Fix test 2: `nothing added` [edge: nothing added]. Driver:

```typescript
const t = new Tally();
console.log(t.value());
```

Expected: `0`.

The planted bug passes this test.

Fix test 3: `two tallies`. Driver:

```typescript
const a = new Tally();
const b = new Tally();
a.add(1);
b.add(2);
console.log(a.value(), b.value());
```

Expected: `1 2`.

The planted bug prints `0 0`.

**From scratch** (`types`). Viz: heapGraph, stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a class named Playlist with a field name,
set by new Playlist(name). add(song) adds a song.
next() gives back the songs in turn, the first
again after the last, or none if it has none.
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1: `a, b; next 3 times` [example]. Driver:

```typescript
const p = new Playlist("run");
p.add("a");
p.add("b");
console.log(p.next(), p.next(), p.next(), p.name);
```

Expected: `a b a run`.

Test 2: `no songs; next` [edge: no songs]. Driver:

```typescript
const p = new Playlist("x");
console.log(p.next());
```

Expected: `none`.

Test 3: `solo; next 2 times` [edge: one song]. Driver:

```typescript
const p = new Playlist("y");
p.add("solo");
console.log(p.next(), p.next());
```

Expected: `solo solo`.

Test 4: `a, b, c; next 4 times`. Driver:

```typescript
const p = new Playlist("z");
p.add("a");
p.add("b");
p.add("c");
console.log(p.next(), p.next(), p.next(), p.next());
```

Expected: `a b c a`.

Test 5: `two playlists` [edge: two playlists]. Driver:

```typescript
const p = new Playlist("p");
const q = new Playlist("q");
p.add("a");
q.add("b");
q.add("c");
console.log(p.next(), q.next(), q.next(), p.next());
```

Expected: `a b c a`.

Reference solution (the largest run is 47 steps):

```typescript
class Playlist {
  private songs: string[] = [];
  private pos = 0;

  constructor(public name: string) {}

  add(song: string): void {
    this.songs.push(song);
  }

  next(): string {
    if (this.songs.length === 0) {
      return "none";
    }
    const song = this.songs[this.pos];
    this.pos = (this.pos + 1) % this.songs.length;
    return song;
  }
}
```

Mutants (line numbers count the solution's lines from 1):

- `no-wrap`: line 16: `(this.pos + 1) % this.songs.length` → `this.pos + 1`. Fails tests 1, 3, 4, 5. Why: "After the last song next gave undefined. Go back to the first: % the number of songs."
- `place-not-kept`: line 16: `this.pos = ` → `const pos = `. Fails tests 1, 4, 5. Why: "next always gave the first song: the new place went into a local variable. Keep it in this.pos."
- `moves-first`: line 15: `const song = this.songs[this.pos];` → removed; line 16: `this.pos = (this.pos + 1) % this.songs.length;` → `this.pos = (this.pos + 1) % this.songs.length; const song = this.songs[this.pos];`. Fails tests 1, 4, 5. Why: "The first song was skipped: the place moved on before the song was read. Read the song, then move."

Hint 1: "Keep the songs in an array field and the place of the next song in a number field, both reached through this. next gives back the song at that place and moves the place on, to 0 after the last."

Hint 2 (the worked example): "Songs a and b, place 0. next gives a, and the place becomes 1. next gives b. 2 is past the last song, so the place goes back to 0. next gives a again."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| fields declared with a type and a starting value | p1 (`size = 1`), the Trace (`total = 0`) |
| a field made by `public` on a constructor parameter | w1, p2 |
| changing a field through `this`, not a local copy | w1, the Trace, the Fix |
| going back to the first with `%` | plain use (Java) |

---

### T12 · `typescript-s01-l12` · Callbacks and the event loop

- **Concept.** Java runs one line after another and a call blocks until it returns. JavaScript has one thread and an event loop: `setTimeout(f, ms)` queues `f` and returns at once, and queued callbacks run only once the script (and each callback before them) has finished, never in the middle of other code. Timers run by delay; equal delays run in the order they were set; a delay of 0 still waits for the script to end. A function that gets its result later takes a callback and calls it with the result; the code that needs the result goes inside the callback. This is the base of promises (T13) and await (T14).
- **Goal.** "Predict when a setTimeout callback runs, and put the code that must wait inside it."
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: `setTimeout`, the event loop (call stack, timer queue), callbacks for later results. Known: arrow functions and closures (T7, T8). The event-loop visualizer is first used here.
- **Warm-up.** `typescript-s01-l08` item `p1` (T8: a closure reads the variable itself, not its value when it was made).
- **Takeaways.**
  1. "setTimeout(f, ms) queues f and goes on at once. f runs later, never in the middle of other code."
  2. "Queued callbacks run only after the script has finished: timers by delay, ties in the order they were set."
  3. "Code that needs a later result goes inside the callback that receives it."

**Watch**

Watch 1 · `w1` · setTimeout runs its callback later (10 steps). Viz: eventLoop, stackFrames.

```typescript
console.log("one");
setTimeout(() => console.log("two"), 0);
console.log("three");
```

Output:

```text
one
three
two
```

Notes:
- line 2, hit 1: "setTimeout hands the arrow to the event loop and goes on at once. Nothing waits here."
- line 3, hit 1, event Print: "three comes before two: a queued callback runs only once the script has finished."
- line 2, hit 1, event Print: "Now the call stack is empty, so the loop runs the callback, even with a delay of 0."

Watch 2 · `w2` · Timers run in order of their delay (19 steps). Viz: eventLoop, stackFrames.

```typescript
setTimeout(() => console.log("slow"), 30);
setTimeout(() => console.log("fast"), 10);
setTimeout(() => console.log("now"), 0);
console.log("set");
```

Output:

```text
set
now
fast
slow
```

Notes:
- line 4, hit 1, event Print: "All three timers are set, and none has run: the script runs to its end first."
- line 3, hit 1, event Print: "Then the timers run by delay, 0 first, not in the order they were set."
- line 1, hit 1, event Print: "The 30 ms timer is last."

Watch 3 · `w3` · A callback gets the result later (15 steps). Viz: eventLoop, stackFrames.

```typescript
function load(name: string, done: (text: string) => void): void {
  setTimeout(() => done("page " + name), 10);
}
console.log("a");
load("home", (text) => {
  console.log(text);
  console.log("c");
});
console.log("b");
```

Output:

```text
a
b
page home
c
```

Notes:
- line 1, hit 1, event Call: "load sets a timer and returns at once. It gives back no page: the page goes to done later."
- line 9, hit 1, event Print: "b prints before the page. The script does not wait for load."
- line 6, hit 1, event Print: "The timer fired and called done with the text. Code that needs the page goes inside done."

**Predict**

`p1` · "In which order are the letters printed?" Asks the output; input `choice`, review `w2`, `warmupOk: true`; 15 steps. Viz: eventLoop, stackFrames.

```typescript
console.log("A");
setTimeout(() => console.log("B"), 20);
setTimeout(() => console.log("C"), 5);
console.log("D");
```

Answer:

```text
A
D
C
B
```

Wrong answer 1: 

```text
A
B
C
D
```

Why: "setTimeout does not wait. It queues the callback and the script goes on to D." Replay line 2, hit 1.

Wrong answer 2: 

```text
A
D
B
C
```

Why: "Timers run by delay, not by the order they were set: 5 ms comes before 20 ms." Replay line 3, hit 1, event Print.

`p2` · "What does this print?" Asks the output; input `choice`, review `w1`, `warmupOk: true`; 15 steps. Viz: eventLoop, stackFrames.

```typescript
let status = "idle";
setTimeout(() => {
  status = "ready";
}, 0);
console.log(status);
setTimeout(() => console.log(status), 0);
```

Answer:

```text
idle
ready
```

Wrong answer 1: 

```text
ready
ready
```

Why: "Line 5 runs while the script is still going, before any callback. status is still idle." Replay line 5, hit 1, event Print.

Wrong answer 2: 

```text
idle
idle
```

Why: "The first callback ran before the second, so status was ready by then." Replay line 3, hit 1, event Assign.

`p3` · "In which order are the letters printed?" Asks the output; input `grid`, review `w2`; 18 steps. Viz: eventLoop, stackFrames.

```typescript
setTimeout(() => console.log("x"), 10);
setTimeout(() => console.log("y"), 10);
setTimeout(() => console.log("z"), 0);
```

Answer:

```text
z
x
y
```

Wrong answer 1: 

```text
x
y
z
```

Why: "z has the shortest delay, so it runs first." Replay line 3, hit 1, event Print.

Wrong answer 2: 

```text
z
y
x
```

Why: "x and y have the same delay. Then the one set first runs first." Replay line 1, hit 1, event Print.

**Trace table**

`t1` · "One row each time line 4 runs, in the order it runs." Rows: each time line 4 runs (`line`) (3 rows, 30 steps). Columns: `i`, `wait`. Given: row 1 `wait`. Viz: eventLoop, stackFrames.

```typescript
for (let i = 1; i <= 3; i++) {
  const wait = 40 - 10 * i;
  setTimeout(() => {
    console.log(i, wait);
  }, wait);
}
console.log("loop done");
```

| i | wait |
|---|---|
| `3` | `10` |
| `2` | `20` |
| `1` | `30` |

Column why: `i`: "Each round has its own i and wait, kept by its callback. The callbacks run by delay, so i = 3 comes first." `wait`: "i = 3 waits 40 - 30 = 10 ms, the shortest. i = 1 waits 30 ms and runs last."

**Planted bug (Fix)**

Story: "report should print its line only after save has printed: save calls done when it is finished." Viz: eventLoop, stackFrames.

Code given (`functions` mode: the learner edits these functions; each test's driver comes after them):

```typescript
function save(name: string, done: () => void): void {
  setTimeout(() => {
    console.log("saved " + name);
    done();
  }, 10);
}

function report(name: string): void {
  save(name, () => {});
  console.log("report " + name);
}
```

Fixed: lines 9 and 10 (`save(name, () => {});`, `console.log("report " + name);`) become one line, `save(name, () => console.log("report " + name));`.

The fixed code:

```typescript
function save(name: string, done: () => void): void {
  setTimeout(() => {
    console.log("saved " + name);
    done();
  }, 10);
}

function report(name: string): void {
  save(name, () => console.log("report " + name));
}
```

bugWhy: "save only starts a timer, so report printed before anything was saved. What must come after goes in the callback."

Tests:

Fix test 1: `report("a"), then asked`. Driver:

```typescript
report("a");
console.log("asked");
```

Expected:

```text
asked
saved a
report a
```

The planted bug prints

```text
report a
asked
saved a
```

Fix test 2: `report("x"), report("y")` [edge: two reports]. Driver:

```typescript
report("x");
report("y");
```

Expected:

```text
saved x
report x
saved y
report y
```

The planted bug prints

```text
report x
report y
saved x
saved y
```

**From scratch** (`functions`). Viz: eventLoop, stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a function named later. It is given an
array of words and a number ms. Each word is
printed after a wait of its length times ms.
Then done is printed, after every word.
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1: `later([ccc, a, bb], 10)` [example]. Driver:

```typescript
later(["ccc", "a", "bb"], 10);
console.log("waiting");
```

Expected:

```text
waiting
a
bb
ccc
done
```

Test 2: `later([], 10)` [edge: no words]. Driver:

```typescript
later([], 10);
console.log("waiting");
```

Expected:

```text
waiting
done
```

Test 3: `later([to, be], 10)` [edge: same lengths]. Driver:

```typescript
later(["to", "be"], 10);
console.log("waiting");
```

Expected:

```text
waiting
to
be
done
```

Test 4: `later([hello, hi], 5)`. Driver:

```typescript
later(["hello", "hi"], 5);
console.log("waiting");
```

Expected:

```text
waiting
hi
hello
done
```

Test 5: `later([ab], 10), later([c], 10)` [edge: two calls]. Driver:

```typescript
later(["ab"], 10);
later(["c"], 10);
console.log("waiting");
```

Expected:

```text
waiting
c
done
ab
done
```

Test 6: `later([a], 30)`. Driver:

```typescript
later(["a"], 30);
console.log("waiting");
```

Expected:

```text
waiting
a
done
```

Reference solution (the largest run is 38 steps):

```typescript
function later(words: string[], ms: number): void {
  let longest = 0;
  for (const w of words) {
    setTimeout(() => console.log(w), w.length * ms);
    longest = Math.max(longest, w.length);
  }
  setTimeout(() => console.log("done"), longest * ms);
}
```

Mutants (line numbers count the solution's lines from 1):

- `done-now`: line 7: `setTimeout(() => console.log("done"), longest * ms);` → `console.log("done");`. Fails tests 1, 2, 3, 4, 5, 6. Why: "done printed before any word: it did not wait. Give done a timer too, as long as the longest word's."
- `prints-now`: line 4: `setTimeout(() => console.log(w), w.length * ms);` → `console.log(w);`. Fails tests 1, 3, 4, 5, 6. Why: "The words printed at once, before waiting. Each word needs its own timer."
- `same-delay`: line 4: `w.length * ms` → `ms`. Fails tests 1, 4, 5. Why: "Every word waited the same time, so they printed in the order given. Wait length times ms."
- `last-not-longest`: line 5: `Math.max(longest, w.length)` → `w.length`. Fails tests 1, 4. Why: "done came before a longer word: it waited as long as the last word, not the longest."

Hint 1: "Give each word its own setTimeout, with a delay of its length times ms. done needs a timer too: as long as the longest word's, and set after the words' timers so it comes after them."

Hint 2 (the worked example): "Words ccc, a and bb with ms 10: timers of 30, 10 and 20 ms. The longest word has 3 letters, so done waits 30 ms as well. a prints at 10, bb at 20, ccc at 30, then done."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| one timer per item, with a delay computed from it | the Trace (`40 - 10 * i`) |
| each callback keeps its own loop variable | the Trace, T8 |
| timers run by delay, not by the order set | w2, p1 |
| equal delays run in the order they were set | p3 |
| what must come later goes in a callback | w3, the Fix |
| the longest of several lengths | plain use (Java) |

---

### T13 · `typescript-s01-l13` · Promises

- **Concept.** A `Promise<T>` is an object for a value that arrives later, the nearest Java thing being `CompletableFuture<T>`. `new Promise((resolve, reject) => ...)` runs its arrow at once; the promise is pending until `resolve(value)` or `reject(error)` is called, and settles only once. `.then(f)` passes the value to `f` and gives a new promise of what `f` returns (a returned promise is waited for); `.catch(f)` gets the error, and a rejection skips the `then` callbacks before it. Callbacks never run at once: they are microtasks, run as soon as the current code ends and before any timer. Printing a promise shows `Promise { 5 }`, not `5`.
- **Goal.** "Make a promise with new Promise and read its value or error with then and catch."
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: `Promise<T>`, `new Promise`, `resolve`, `reject`, `Promise.resolve`, `.then`, `.catch`, chains, microtasks. Known: callbacks and timers (T12), `Error` and `.message` as in Java's exceptions.
- **Warm-up.** `typescript-s01-l12` item `p1` (T12: timers run by delay once the script has finished).
- **Takeaways.**
  1. "A Promise holds a value that comes later: pending, then fulfilled with a value or rejected with an error."
  2. ".then(f) passes the value to f, and what f returns to the next then. .catch(f) gets an error."
  3. "then and catch callbacks are microtasks: they run as soon as the current code ends, before any timer."

**Watch**

Watch 1 · `w1` · A promise is a value that comes later (20 steps). Viz: eventLoop, stackFrames.

```typescript
const p = new Promise<number>((resolve) => {
  setTimeout(() => resolve(42), 10);
});
console.log("waiting");
p.then((v) => console.log("got " + v));
console.log("then is set");
```

Output:

```text
waiting
then is set
got 42
```

Notes:
- line 1, hit 1, event Call: "new Promise runs this arrow at once. It starts a timer and keeps resolve for later."
- line 5, hit 1, event Op: "then only stores the callback. p is still pending, so nothing runs yet."
- line 5, hit 1, event Print: "After 10 ms the timer called resolve(42). p is fulfilled, and the then callback got 42."

Watch 2 · `w2` · then callbacks go before timers (16 steps). Viz: eventLoop, stackFrames.

```typescript
setTimeout(() => console.log("timer"), 0);
Promise.resolve("value").then((v) => console.log("then " + v));
console.log("script");
```

Output:

```text
script
then value
timer
```

Notes:
- line 2, hit 2: "Promise.resolve gives a promise that is already fulfilled. then queues its callback but does not run it yet."
- line 2, hit 1, event Print: "A then callback is a microtask. It runs as soon as the script ends, before any timer, even one of 0 ms."

Watch 3 · `w3` · reject, and catch the error (31 steps). Viz: eventLoop, stackFrames.

```typescript
function check(n: number): Promise<number> {
  return new Promise<number>((resolve, reject) => {
    if (n < 0) {
      reject(new Error("negative"));
    } else {
      resolve(n);
    }
  });
}
check(5).then((v) => console.log("ok " + v));
check(-1)
  .then((v) => console.log("ok " + v))
  .catch((e) => console.log("failed: " + e.message));
```

Output:

```text
ok 5
failed: negative
```

Notes:
- line 10, hit 1, event Print: "check(5) was fulfilled with 5, so then got the value."
- line 3, hit 2, event Condition: "For -1, n < 0 is true, so this promise is rejected with an Error instead."
- line 13, hit 1, event Print: "A rejected promise skips the then callbacks and goes to catch, which gets the error."

**Predict**

`p1` · "In which order are the numbers printed?" Asks the output; input `choice`, review `w2`, `warmupOk: true`; 17 steps. Viz: eventLoop, stackFrames.

```typescript
console.log("1");
setTimeout(() => console.log("2"), 0);
Promise.resolve().then(() => console.log("3"));
console.log("4");
```

Answer:

```text
1
4
3
2
```

Wrong answer 1: 

```text
1
4
2
3
```

Why: "The timer was set first, but a then callback is a microtask: it runs before any timer." Replay line 3, hit 1, event Print.

Wrong answer 2: 

```text
1
3
4
2
```

Why: "then never runs its callback at once, even for a promise that is already fulfilled." Replay line 4, hit 1, event Print.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 22 steps. Viz: eventLoop, stackFrames.

```typescript
Promise.resolve(5)
  .then((n) => n * 2)
  .then((n) => n + 30)
  .then((n) => console.log(n));
```

Answer: `40`.

Wrong answer 1: `35` Why: "Each then gets what the one before gave back: 10, not 5." Replay line 3, hit 1, event Call.

Wrong answer 2: `5` Why: "Each then callback gives back a new value for the next one: 5, then 10, then 40." Replay line 2, hit 1, event Return.

`p3` · "What does this print?" Asks the output; input `choice`, review `w1`; 12 steps. Viz: eventLoop, stackFrames.

```typescript
const p = Promise.resolve(5);
console.log(p);
p.then((v) => console.log(v));
```

Answer:

```text
Promise { 5 }
5
```

Wrong answer 1: 

```text
5
5
```

Why: "p is the promise, not its value. Only then gets the value out." Replay line 2, hit 1, event Print.

Wrong answer 2: 

```text
Promise { <pending> }
5
```

Why: "Promise.resolve(5) is fulfilled at once. Printing shows the value inside, but the code still gets it only through then." Replay line 2, hit 1, event Print.

**Trace table**

`t1` · "One row each time line 4 runs. Write the values right after it runs." Rows: each time line 4 runs (`line`) (3 rows, 60 steps). Columns: `ms`, `v`. Given: row 1 `ms`, row 1 `v`. Viz: eventLoop, stackFrames.

```typescript
function delay(ms: number, v: number): Promise<number> {
  return new Promise<number>((resolve) => {
    setTimeout(() => {
      console.log(ms + " ms: " + v);
      resolve(v);
    }, ms);
  });
}
delay(20, 1)
  .then((n) => delay(10, n + 2))
  .then((n) => delay(5, n * 2))
  .then((n) => console.log("got " + n));
```

| ms | v |
|---|---|
| `20` | `1` |
| `10` | `3` |
| `5` | `6` |

Column why: `ms`: "When a then callback gives back a promise, the next then waits for it. So the delays run one after another: 20, 10, 5." `v`: "Each delay is called with what the promise before it was fulfilled with: 1, then 1 + 2, then 3 * 2."

**Planted bug (Fix)**

Story: "addTax should give back a promise of the price plus a tenth of it." Viz: eventLoop, stackFrames.

Code given (`functions` mode: the learner edits these functions; each test's driver comes after them):

```typescript
function addTax(price: Promise<number>) {
  return price.then((p) => {
    const tax = p / 10;
    p + tax;
  });
}
```

Fixed: line 4 (`p + tax;`) becomes `return p + tax;`.

The fixed code:

```typescript
function addTax(price: Promise<number>) {
  return price.then((p) => {
    const tax = p / 10;
    return p + tax;
  });
}
```

bugWhy: "A then callback with braces gives back only what return gives back. Without return, the next then got undefined."

Tests:

Fix test 1: `addTax of a promise of 50`. Driver:

```typescript
addTax(Promise.resolve(50)).then((v) => console.log(v));
```

Expected: `55`.

The planted bug prints `undefined`.

Fix test 2: `addTax of a promise of 0` [edge: a price of 0]. Driver:

```typescript
addTax(Promise.resolve(0)).then((v) => console.log(v));
```

Expected: `0`.

The planted bug prints `undefined`.

Fix test 3: `addTax of a promise of 8`. Driver:

```typescript
addTax(Promise.resolve(8)).then((v) => console.log(v));
```

Expected: `8.8`.

The planted bug prints `undefined`.

**From scratch** (`functions`). Viz: eventLoop, stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a function named check. It is given a
number n and gives back a promise. For n above
0 it is fulfilled with ok n after n times 10 ms.
Else it is rejected at once with Error bad n.
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1: `check(3)` [example]. Driver:

```typescript
check(3).then((v) => console.log(v));
console.log("asked");
```

Expected:

```text
asked
ok 3
```

Test 2: `check(0)` [edge: zero]. Driver:

```typescript
check(0)
  .then((v) => console.log(v))
  .catch((e) => console.log(e.message));
```

Expected: `bad 0`.

Test 3: `check(-2)` [edge: below zero]. Driver:

```typescript
check(-2)
  .then((v) => console.log(v))
  .catch((e) => console.log(e.message));
```

Expected: `bad -2`.

Test 4: `check(5), check(1)`. Driver:

```typescript
check(5).then((v) => console.log(v));
check(1).then((v) => console.log(v));
```

Expected:

```text
ok 1
ok 5
```

Test 5: `check(2), check(-1)` [edge: rejected before fulfilled]. Driver:

```typescript
check(2).then((v) => console.log(v));
check(-1).catch((e) => console.log(e.message));
```

Expected:

```text
bad -1
ok 2
```

Test 6: `check(1), then add !`. Driver:

```typescript
check(1).then((v) => console.log(v + "!"));
```

Expected: `ok 1!`.

Reference solution (the largest run is 37 steps):

```typescript
function check(n: number): Promise<string> {
  return new Promise<string>((resolve, reject) => {
    if (n <= 0) {
      reject(new Error("bad " + n));
    } else {
      setTimeout(() => resolve("ok " + n), n * 10);
    }
  });
}
```

Mutants (line numbers count the solution's lines from 1):

- `resolve-at-once`: line 6: `setTimeout(() => resolve("ok " + n), n * 10);` → `resolve("ok " + n);`. Fails tests 4, 5. Why: "Each promise was fulfilled at once, so the calls' order decided. Call resolve from a timer of n times 10 ms."
- `zero-ok`: line 3: `n <= 0` → `n < 0`. Fails test 2. Why: "check(0) was fulfilled. 0 is not above 0, so it must be rejected."
- `returns-not-resolves`: line 6: `resolve("ok " + n)` → `"ok " + n`. Fails tests 1, 4, 5, 6. Why: "The timer's arrow gave back the text, but nothing reads it. Only calling resolve fulfils the promise."
- `text-not-error`: line 4: `reject(new Error("bad " + n));` → `reject("bad " + n);`. Fails tests 2, 3, 5. Why: "It was rejected with a plain text, so e.message was undefined. Reject with new Error(...)."

Hint 1: "Give back a new Promise. Its arrow gets resolve and reject. For n of 0 or below, call reject with a new Error at once. Else start a timer of n times 10 ms that calls resolve with the text."

Hint 2 (the worked example): "check(3): 3 is above 0, so a 30 ms timer starts. When it fires, resolve gets ok 3, and the then callback prints it. check(0): 0 is not above 0, so reject gets the error bad 0 at once."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `new Promise` with `resolve` called from a timer | w1, the Trace |
| `reject` with `new Error(...)`, read in `catch` as `e.message` | w3 |
| a promise settles when its timer fires, so timers decide the order | the Trace, T12 |
| a then callback gives its value to the next one | p2, the Fix |

---

### T14 · `typescript-s01-l14` · async and await

- **Concept.** `async` and `await` write promise code as straight lines, the way Playwright tests are written. Calling an `async` function runs it at once up to its first `await`; `await p` then pauses that function only (not its caller, not the program) until `p` settles, and gives `p`'s value, so no `then` is needed. The function always gives back a promise, fulfilled with what it returns. Inside one function, awaits run one after another; while it is paused, other code (the caller, other async functions) runs. Without `await`, a call gives the promise, not its value. Nothing in Java works like this: a Java call blocks its thread.
- **Goal.** "Write async functions that await promises in turn, and know what the caller sees."
- **Length.** About 30 minutes: 3 Watch segments, 4 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: `async function`, `await`, an async function's promise, sequential awaits in a loop, the `wait(ms)` helper used from here on. Known: promises and microtasks (T13), timers (T12).
- **Warm-up.** `typescript-s01-l13` item `p2` (T13: each `then` passes what it gives back to the next).
- **Takeaways.**
  1. "await p pauses the async function until p settles, then gives its value. The caller goes on meanwhile."
  2. "An async function always gives back a promise, fulfilled with what it returns."
  3. "Inside one function, awaits run one after another. While it is paused, other code runs."

**Watch**

Watch 1 · `w1` · await pauses only its own function (20 steps). Viz: eventLoop, stackFrames.

```typescript
function wait(ms: number): Promise<void> {
  return new Promise<void>((resolve) => setTimeout(resolve, ms));
}
async function load(): Promise<void> {
  console.log("start");
  await wait(10);
  console.log("end");
}
load();
console.log("after the call");
```

Output:

```text
start
after the call
end
```

Notes:
- line 6, hit 1: "await pauses load until the promise from wait is fulfilled. The caller goes on."
- line 10, hit 1, event Print: "The script did not wait for load: after the call prints while load is paused."
- line 7, hit 1, event Print: "After 10 ms the promise is fulfilled, and load goes on from where it paused."

Watch 2 · `w2` · await gives the value; async gives a promise (43 steps). Viz: eventLoop, stackFrames.

```typescript
function priceOf(item: string): Promise<number> {
  return new Promise<number>((resolve) => {
    setTimeout(() => resolve(item.length * 2), 10);
  });
}
async function total(): Promise<number> {
  const a = await priceOf("tea");
  const b = await priceOf("cake");
  return a + b;
}
const p = total();
console.log(p);
p.then((t) => console.log("total " + t));
```

Output:

```text
Promise { <pending> }
total 14
```

Notes:
- line 12, hit 1, event Print: "An async function always gives back a promise. total is paused, so p is still pending."
- line 7, hit 1, event Declare: "await gives the value the promise was fulfilled with: a is 6. No then is needed."
- line 9, hit 1, event Return: "return a + b fulfils p with 14. That is what then gets."

Watch 3 · `w3` · Two async functions take turns (69 steps). Viz: eventLoop, stackFrames.

```typescript
function wait(ms: number): Promise<void> {
  return new Promise<void>((resolve) => setTimeout(resolve, ms));
}
async function worker(name: string, ms: number): Promise<void> {
  for (let i = 1; i <= 2; i++) {
    await wait(ms);
    console.log(name + " " + i);
  }
}
worker("a", 10);
worker("b", 15);
```

Output:

```text
a 1
b 1
a 2
b 2
```

Notes:
- line 4, hit 2, event Call: "worker b starts while a is paused at its await. Now both are waiting."
- line 7, hit 2, event Print: "b 1 at 15 ms comes between a's lines, at 10 and 20 ms. Each await lets other code go first."

**Predict**

`p1` · "In which order are the numbers printed?" Asks the output; input `choice`, review `w1`, `warmupOk: true`; 14 steps. Viz: eventLoop, stackFrames.

```typescript
async function f(): Promise<void> {
  console.log("1");
  await Promise.resolve();
  console.log("3");
}
f();
console.log("2");
```

Answer:

```text
1
2
3
```

Wrong answer 1: 

```text
1
3
2
```

Why: "await pauses f even for a promise that is already fulfilled, and the caller goes on first." Replay line 7, hit 1, event Print.

Wrong answer 2: 

```text
2
1
3
```

Why: "Calling f runs it at once, up to its first await." Replay line 2, hit 1, event Print.

`p2` · "What does this print?" Asks the output; input `choice`, review `w2`, `warmupOk: true`; 19 steps. Viz: eventLoop, stackFrames.

```typescript
async function double(n: number): Promise<number> {
  return n * 2;
}
async function main(): Promise<void> {
  const a = await double(5);
  const b = double(5);
  console.log(a, b);
}
main();
```

Answer: `10 Promise { 10 }`.

Wrong answer 1: `10 10` Why: "Without await, b is the promise that double gives back, not its value." Replay line 7, hit 1, event Print.

Wrong answer 2: `Promise { 10 } Promise { 10 }` Why: "With await, a is the value itself: 10." Replay line 5, hit 1, event Declare.

`p3` · "In which order are the words printed?" Asks the output; input `grid`, review `w3`; 34 steps. Viz: eventLoop, stackFrames.

```typescript
function wait(ms: number): Promise<void> {
  return new Promise<void>((resolve) => setTimeout(resolve, ms));
}
async function say(word: string, ms: number): Promise<void> {
  await wait(ms);
  console.log(word);
}
say("late", 20);
say("soon", 10);
console.log("now");
```

Answer:

```text
now
soon
late
```

Wrong answer 1: 

```text
late
soon
now
```

Why: "say pauses itself at await, not its caller. The script prints now first." Replay line 10, hit 1, event Print.

Wrong answer 2: 

```text
now
late
soon
```

Why: "Both are waiting at the same time, so the shorter wait ends first." Replay line 6, hit 1, event Print.

`p4` · "In which order are the lines printed?" Asks the output; input `choice`, review `w1`; 36 steps. Viz: eventLoop, stackFrames.

```typescript
function wait(ms: number): Promise<void> {
  return new Promise<void>((resolve) => setTimeout(resolve, ms));
}
async function run(): Promise<void> {
  for (const ms of [30, 10]) {
    await wait(ms);
    console.log("waited " + ms);
  }
  console.log("end");
}
run();
```

Answer:

```text
waited 30
waited 10
end
```

Wrong answer 1: 

```text
waited 10
waited 30
end
```

Why: "In one function, the 30 ms wait ends before the 10 ms wait even starts." Replay line 7, hit 1, event Print.

Wrong answer 2: 

```text
end
waited 30
waited 10
```

Why: "The loop awaits each wait, so end comes only after the loop." Replay line 9, hit 1, event Print.

**Trace table**

`t1` · "One row each time line 8 runs. Write the values right after it runs." Rows: each time line 8 runs (`line`) (3 rows, 57 steps). Columns: `ms`, `total`. Given: row 1 `ms`. Viz: eventLoop, stackFrames.

```typescript
function wait(ms: number): Promise<void> {
  return new Promise<void>((resolve) => setTimeout(resolve, ms));
}
async function walk(steps: number[]): Promise<number> {
  let total = 0;
  for (const ms of steps) {
    await wait(ms);
    total = total + ms;
  }
  return total;
}
walk([20, 5, 10]).then((t) => console.log("took " + t));
```

| ms | total |
|---|---|
| `20` | `20` |
| `5` | `25` |
| `10` | `35` |

Column why: `ms`: "The loop waits at each await before it goes on, so the steps come one after another, in order." `total`: "After each wait the time so far grows: 20, then 25, then 35."

**Planted bug (Fix)**

Story: "fillForm should print open, wait 10 ms, print fill, then print submit." Viz: eventLoop, stackFrames.

Code given (`functions` mode: the learner edits these functions; each test's driver comes after them):

```typescript
function wait(ms: number): Promise<void> {
  return new Promise<void>((resolve) => setTimeout(resolve, ms));
}

async function fillForm(): Promise<void> {
  console.log("open");
  setTimeout(() => console.log("fill"), 10);
  console.log("submit");
}
```

Fixed: line 7 (`setTimeout(() => console.log("fill"), 10);`) become `await wait(10);`, `console.log("fill");`.

The fixed code:

```typescript
function wait(ms: number): Promise<void> {
  return new Promise<void>((resolve) => setTimeout(resolve, ms));
}

async function fillForm(): Promise<void> {
  console.log("open");
  await wait(10);
  console.log("fill");
  console.log("submit");
}
```

bugWhy: "setTimeout only queued the print, and the function went on to submit at once. await wait(10) pauses the function itself."

Tests:

Fix test 1: `fillForm()`. Driver:

```typescript
fillForm();
```

Expected:

```text
open
fill
submit
```

The planted bug prints

```text
open
submit
fill
```

Fix test 2: `fillForm(), then done`. Driver:

```typescript
fillForm().then(() => console.log("done"));
```

Expected:

```text
open
fill
submit
done
```

The planted bug prints

```text
open
submit
done
fill
```

Fix test 3: `fillForm(), then started` [edge: the caller goes on]. Driver:

```typescript
fillForm();
console.log("started");
```

Expected:

```text
open
started
fill
submit
```

The planted bug prints

```text
open
submit
started
fill
```

**From scratch** (`functions`). Viz: eventLoop, stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a wait function as in the lesson, and an
async function named typeSlowly. It is given a
word and ms. It prints each letter after waiting
ms, then gives back the word's length.
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1: `typeSlowly("hi", 10)` [example]. Driver:

```typescript
typeSlowly("hi", 10).then((n) => console.log("typed " + n));
console.log("typing");
```

Expected:

```text
typing
h
i
typed 2
```

Test 2: `typeSlowly("", 10)` [edge: an empty word]. Driver:

```typescript
typeSlowly("", 10).then((n) => console.log("typed " + n));
console.log("typing");
```

Expected:

```text
typing
typed 0
```

Test 3: `typeSlowly("ab", 10), typeSlowly("cd", 15)` [edge: two at once]. Driver:

```typescript
typeSlowly("ab", 10);
typeSlowly("cd", 15);
```

Expected:

```text
a
c
b
d
```

Test 4: `typeSlowly("abc", 0)` [edge: ms of 0]. Driver:

```typescript
typeSlowly("abc", 0).then((n) => console.log("typed " + n));
console.log("typing");
```

Expected:

```text
typing
a
b
c
typed 3
```

Test 5: `await typeSlowly("ok", 5)`. Driver:

```typescript
async function run(): Promise<void> {
  const n = await typeSlowly("ok", 5);
  console.log("then " + n);
}
run();
```

Expected:

```text
o
k
then 2
```

Test 6: `typeSlowly("xy", 20), typeSlowly("z", 30)`. Driver:

```typescript
typeSlowly("xy", 20);
typeSlowly("z", 30);
```

Expected:

```text
x
z
y
```

Reference solution (the largest run is 67 steps):

```typescript
function wait(ms: number): Promise<void> {
  return new Promise<void>((resolve) => setTimeout(resolve, ms));
}

async function typeSlowly(word: string, ms: number): Promise<number> {
  for (const letter of word) {
    await wait(ms);
    console.log(letter);
  }
  return word.length;
}
```

Mutants (line numbers count the solution's lines from 1):

- `waits-after`: line 7: `await wait(ms);` → `console.log(letter);`; line 8: `console.log(letter);` → `await wait(ms);`. Fails tests 1, 4. Why: "The first letter came before typing: it printed before any wait. Wait first, then print."
- `not-awaited`: line 7: `await wait(ms);` → `wait(ms);`. Fails tests 1, 3, 4, 6. Why: "Without await, wait(ms) only made a promise and the loop went on at once. await it."
- `timer-print`: line 7: `await wait(ms);` → `setTimeout(() => console.log(letter), ms);`; line 8: `console.log(letter);` → removed. Fails tests 1, 3, 4, 5, 6. Why: "The letters went to timers, so the function finished before any was printed. await a wait instead."

Hint 1: "wait(ms) gives back a promise that a timer fulfils after ms. In typeSlowly, loop over the letters: await wait(ms), then print the letter. After the loop, give back the length."

Hint 2 (the worked example): "Word hi, ms 10: the function pauses 10 ms and prints h, pauses 10 ms more and prints i, then gives back 2. The caller printed typing while the function was paused, so typing comes first."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the `wait(ms)` helper: a promise a timer fulfils | w1, p3, p4, the Trace, the Fix |
| await inside a loop runs the steps one after another | p4, the Trace |
| the caller goes on while the async function is paused | w1, p1, p3, the Fix (f3) |
| an async function's return fulfils its promise | w2, the Trace |
| two async functions waiting at once take turns | w3, p3 |

---

### T15 · `typescript-s01-l15` · Errors in async code

- **Concept.** Errors cross `await` the way exceptions cross calls in Java: a `throw` inside an async function rejects its promise, and `await` on a rejected promise throws the error at that line, where `try`/`catch`/`finally` handle it as in Java. The difference is that `try` only covers what it awaits: a call without `await` (or `return save(x)` without `await` inside a `try`) lets the rejection escape, and a rejection nobody handles ends the run as an uncaught error, which is how Playwright reports a missed `await`. In strict TypeScript the `catch` variable has type `unknown`, so the message is read as `(e as Error).message`; `.catch(e => ...)` on a promise gives `e` as `any`.
- **Goal.** "Catch async errors with try and catch around await, and spot a missing await."
- **Length.** About 30 minutes: 3 Watch segments, 4 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: `throw` in an async function, rejection through `await`, `return await` in `try`, unhandled rejections, `catch (e)` with `unknown` and `e as Error`. Known: `try`/`catch`/`finally` (Java), promises and `catch` (T13), `await` (T14).
- **Warm-up.** `typescript-s01-l14` item `p1` (T14: `await` pauses its function and the caller goes on).
- **Takeaways.**
  1. "In an async function, throw rejects its promise, and await on a rejected promise throws. try and catch work as in Java."
  2. "try only catches what it awaits. A promise nobody awaits or catches ends the run with an uncaught error."
  3. "In catch, e has type unknown. Read the message as (e as Error).message."

**Watch**

Watch 1 · `w1` · await throws a rejection; catch gets it (41 steps). Viz: eventLoop, stackFrames.

```typescript
function login(user: string): Promise<string> {
  return new Promise<string>((resolve, reject) => {
    setTimeout(() => {
      if (user === "") {
        reject(new Error("no user"));
      } else {
        resolve("welcome " + user);
      }
    }, 10);
  });
}
async function start(user: string): Promise<void> {
  try {
    const text = await login(user);
    console.log(text);
  } catch (e) {
    console.log("caught: " + (e as Error).message);
  }
}
start("ann");
start("");
```

Output:

```text
welcome ann
caught: no user
```

Notes:
- line 14, hit 1, event Declare: "The promise was fulfilled, so await gave its value: text is welcome ann."
- line 16, hit 1, event Catch: "This promise was rejected, so await threw its error, like a Java exception. catch got it."
- line 17, hit 1, event Print: "In TypeScript e has type unknown. e as Error says it is an Error, so .message can be read."

Watch 2 · `w2` · Without await, the error escapes (12 steps). Viz: eventLoop, stackFrames. Ends: `crash:Error`.

```typescript
async function check(n: number): Promise<number> {
  if (n < 0) {
    throw new Error("negative " + n);
  }
  return n;
}
async function main(): Promise<void> {
  try {
    check(-1);
    console.log("no error seen");
  } catch (e) {
    console.log("caught");
  }
}
main();
```

Output:

```text
no error seen
```

Then the run ends with an uncaught `Error`: negative -1.

Notes:
- line 3, hit 1, event Throw: "A throw in an async function does not leave the call. It rejects the function's promise."
- line 10, hit 1, event Print: "No error was seen: nobody awaited the promise, so the try had nothing to catch."

Watch 3 · `w3` · catch on the promise works too (24 steps). Viz: eventLoop, stackFrames.

```typescript
async function check(n: number): Promise<number> {
  if (n < 0) {
    throw new Error("negative " + n);
  }
  return n;
}
check(-1).catch((e) => console.log("caught: " + e.message));
check(4).then((v) => console.log("ok " + v));
```

Output:

```text
caught: negative -1
ok 4
```

Notes:
- line 7, hit 1, event Print: "The throw rejected check's promise, so its catch callback got the error."
- line 8, hit 1, event Print: "A return fulfils the promise as usual."

**Predict**

`p1` · "In which order are the lines printed?" Asks the output; input `choice`, review `w1`, `warmupOk: true`; 28 steps. Viz: eventLoop, stackFrames.

```typescript
async function step(ok: boolean): Promise<void> {
  try {
    if (!ok) {
      throw new Error("broke");
    }
    console.log("worked");
  } catch (e) {
    console.log("caught");
  } finally {
    console.log("cleanup");
  }
}
step(false).then(() => step(true));
```

Answer:

```text
caught
cleanup
worked
cleanup
```

Wrong answer 1: 

```text
caught
worked
cleanup
```

Why: "finally runs every time: after the catch on the first call too." Replay line 10, hit 1, event Print.

Wrong answer 2: 

```text
caught
cleanup
worked
```

Why: "The second call runs its finally too, as in Java." Replay line 10, hit 2, event Print.

`p2` · "What does this print?" Asks the output; input `choice`, review `w3`, `warmupOk: true`; 23 steps. Viz: eventLoop, stackFrames.

```typescript
async function inner(): Promise<void> {
  throw new Error("x");
}
async function outer(): Promise<void> {
  try {
    await inner();
  } finally {
    console.log("outer done");
  }
}
outer().catch((e) => console.log("main caught " + e.message));
```

Answer:

```text
outer done
main caught x
```

Wrong answer 1: 

```text
main caught x
outer done
```

Why: "finally runs before the error leaves outer." Replay line 8, hit 1, event Print.

Wrong answer 2: `outer done` Why: "finally does not catch. The error goes on and rejects outer's promise, so catch gets it." Replay line 11, hit 1, event Print.

`p3` · "What does this print?" Asks the output; input `choice`, review `w2`; 10 steps. Viz: eventLoop, stackFrames.

```typescript
async function name(): Promise<string> {
  return "Ann";
}
async function greet(): Promise<void> {
  const n = name();
  console.log("hi " + n);
}
greet();
```

Answer: `hi [object Promise]`.

Wrong answer 1: `hi Ann` Why: "Without await, n is the promise, and a promise turns into the text [object Promise]." Replay line 6, hit 1, event Print.

Wrong answer 2: `hi Promise { 'Ann' }` Why: "console.log shows a promise that way only when given the promise itself. + turns it into [object Promise]." Replay line 6, hit 1, event Print.

`p4` · "What does this print?" Asks the output; input `grid`, review `w1`; 23 steps. Viz: eventLoop, stackFrames.

```typescript
async function fail(): Promise<void> {
  throw new Error("boom");
}
async function run(): Promise<void> {
  try {
    await fail();
    console.log("after");
  } catch (e) {
    console.log("caught " + (e as Error).message);
  }
}
run().then(() => console.log("run done"));
```

Answer:

```text
caught boom
run done
```

Wrong answer 1: `caught boom` Why: "run caught the error itself, so its own promise is fulfilled and then runs." Replay line 12, hit 1, event Print.

Wrong answer 2: 

```text
after
run done
```

Why: "await fail() threw, so the rest of the try was skipped." Replay line 9, hit 1, event Print.

**Trace table**

`t1` · "One row each time line 13 or 15 runs. Write the values right after it runs." Rows: each time line 13 or 15 runs (`lines`) (3 rows, 45 steps). Columns: `n`, `ok`, `bad`. Given: row 1 `n`, row 2 `n`. Viz: eventLoop, stackFrames.

```typescript
async function load(n: number): Promise<number> {
  if (n % 2 === 0) {
    throw new Error("even " + n);
  }
  return n;
}
async function count(items: number[]): Promise<void> {
  let ok = 0;
  let bad = 0;
  for (const n of items) {
    try {
      await load(n);
      ok++;
    } catch (e) {
      bad++;
    }
  }
  console.log(ok, bad);
}
count([1, 4, 5]);
```

| n | ok | bad |
|---|---|---|
| `1` | `1` | `0` |
| `4` | `1` | `1` |
| `5` | `2` | `1` |

Column why: `n`: "The loop awaits each load, so the numbers come in order: 1, 4, 5." `ok`: "ok++ runs only when the await did not throw: for 1 and 5." `bad`: "load(4) was rejected, so await threw, ok++ was skipped and catch counted it."

**Planted bug (Fix)**

Story: "safeSave should give back saved and the name, or not saved and the reason when save fails." Viz: eventLoop, stackFrames.

Code given (`functions` mode: the learner edits these functions; each test's driver comes after them):

```typescript
function save(name: string): Promise<string> {
  return new Promise<string>((resolve, reject) => {
    if (name === "") {
      reject(new Error("empty name"));
    } else {
      resolve("saved " + name);
    }
  });
}

async function safeSave(name: string): Promise<string> {
  try {
    return save(name);
  } catch (e) {
    return "not saved: " + (e as Error).message;
  }
}
```

Fixed: line 13 (`return save(name);`) becomes `return await save(name);`.

The fixed code:

```typescript
function save(name: string): Promise<string> {
  return new Promise<string>((resolve, reject) => {
    if (name === "") {
      reject(new Error("empty name"));
    } else {
      resolve("saved " + name);
    }
  });
}

async function safeSave(name: string): Promise<string> {
  try {
    return await save(name);
  } catch (e) {
    return "not saved: " + (e as Error).message;
  }
}
```

bugWhy: "return save(name) handed the promise out of the try before it was rejected, so catch never saw the error. return await waits inside the try."

Tests:

Fix test 1: `safeSave("a")`. Driver:

```typescript
safeSave("a").then((r) => console.log(r));
```

Expected: `saved a`.

The planted bug passes this test.

Fix test 2: `safeSave("")` [edge: an empty name]. Driver:

```typescript
safeSave("").then((r) => console.log(r));
```

Expected: `not saved: empty name`.

The planted bug prints nothing. It ends with an uncaught `Error`: empty name.

Fix test 3: `safeSave(""), safeSave("b")`. Driver:

```typescript
safeSave("").then((r) => console.log(r));
safeSave("b").then((r) => console.log(r));
```

Expected:

```text
not saved: empty name
saved b
```

The planted bug prints `saved b`. It ends with an uncaught `Error`: empty name.

**From scratch** (`functions`). Viz: eventLoop, stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write an async function named attempt, given an
async function task and a number tries. It runs
task up to tries times, printing try i: message
on errors. It gives back the result or gave up.
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1: `fails 2 times; tries 5` [example]. Driver:

```typescript
let calls = 0;
async function flaky(): Promise<string> {
  calls++;
  if (calls <= 2) {
    throw new Error("busy " + calls);
  }
  return "data " + calls;
}
attempt(flaky, 5).then((r) => console.log(r));
```

Expected:

```text
try 1: busy 1
try 2: busy 2
data 3
```

Test 2: `works at once; tries 3` [edge: works at once]. Driver:

```typescript
attempt(async () => "fine", 3).then((r) => console.log(r));
```

Expected: `fine`.

Test 3: `always fails; tries 2` [edge: never works]. Driver:

```typescript
async function down(): Promise<string> {
  throw new Error("down");
}
attempt(down, 2).then((r) => console.log(r));
```

Expected:

```text
try 1: down
try 2: down
gave up
```

Test 4: `tries 0` [edge: no tries]. Driver:

```typescript
async function task(): Promise<string> {
  console.log("called");
  return "x";
}
attempt(task, 0).then((r) => console.log(r));
```

Expected: `gave up`.

Test 5: `fails 2 times; tries 2` [edge: fails every try]. Driver:

```typescript
let calls = 0;
async function flaky(): Promise<string> {
  calls++;
  if (calls <= 2) {
    throw new Error("busy " + calls);
  }
  return "data " + calls;
}
attempt(flaky, 2).then((r) => console.log(r));
```

Expected:

```text
try 1: busy 1
try 2: busy 2
gave up
```

Test 6: `await attempt(works, 1)`. Driver:

```typescript
async function main(): Promise<void> {
  const r = await attempt(async () => "ok", 1);
  console.log("got " + r);
}
main();
```

Expected: `got ok`.

Reference solution (the largest run is 53 steps):

```typescript
async function attempt(task: () => Promise<string>, tries: number): Promise<string> {
  for (let i = 1; i <= tries; i++) {
    try {
      return await task();
    } catch (e) {
      console.log("try " + i + ": " + (e as Error).message);
    }
  }
  return "gave up";
}
```

Mutants (line numbers count the solution's lines from 1):

- `one-short`: line 2: `i <= tries` → `i < tries`. Fails tests 3, 5, 6. Why: "It tried one time too few. i runs from 1 up to tries."
- `gives-up-early`: line 6: `(e as Error).message);` → `(e as Error).message); return "gave up";`. Fails tests 1, 3, 5. Why: "It gave up after the first error. Give up only once every try has failed."
- `from-zero`: line 2: `let i = 1` → `let i = 0`. Fails tests 1, 3, 4, 5. Why: "The tries were counted from 0, and one try too many ran. Count from 1."
- `whole-error`: line 6: `(e as Error).message` → `e`. Fails tests 1, 3, 5. Why: "The whole Error was printed, as Error: busy 1. Print only its message."

Hint 1: "Loop i from 1 to tries. Inside the loop, try to give back await task(). If it throws, catch prints the try number and the message, and the loop goes on. After the loop, give back gave up."

Hint 2 (the worked example): "The task fails twice, then gives data 3, and tries is 5. Try 1 fails: print try 1: busy 1. Try 2 fails: print try 2: busy 2. Try 3 works, so attempt gives back data 3 with tries to spare."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `try`/`catch` around an awaited call | w1, p4, the Trace |
| `return await` inside a `try` | the Fix |
| reading `(e as Error).message` | w1, p4, the Fix |
| a loop that goes on after a caught error | the Trace |
| give up after the loop | plain use (Java) |

---

### T16 · `typescript-s01-l16` · One after another, or together

- **Concept.** Playwright tests mostly await one step after another, but sometimes start several things at once. Awaiting calls in turn adds their waits up; `Promise.all([p1, p2])` waits for all of them at the same time and gives an array of their values in the order of the array, not the order they finished, so `const [a, b] = await Promise.all([...])` reads them back. If any is rejected, `Promise.all` is rejected with that error (the others still run on). `array.forEach(async ...)` starts every callback and does not wait for any of them, so a loop whose steps must be awaited is written with `for...of`. The lesson's `wait` moves a clock `now`, so each program can print when it finished.
- **Goal.** "Choose between awaiting in turn and Promise.all, and await every step of a loop."
- **Length.** About 30 minutes: 3 Watch segments, 4 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: `Promise.all`, array destructuring of its result, `forEach` with an async callback, the clock helper `now`. Known: `await` (T14), errors through `await` (T15), `map` and `reduce` (T10).
- **Warm-up.** `typescript-s01-l14` item `p2` (T14: without `await`, a call gives a promise, not its value).
- **Takeaways.**
  1. "Awaiting one call, then the next, adds the waits up. Promise.all([...]) runs them at the same time."
  2. "Promise.all gives the results in the order of the calls. If one is rejected, it is rejected with that error."
  3. "forEach does not wait for an async callback. To await each step of a loop, use for...of."

**Watch**

Watch 1 · `w1` · Awaiting in turn: the waits add up (54 steps). Viz: eventLoop, stackFrames.

```typescript
let now = 0;
function wait(ms: number): Promise<void> {
  const due = now + ms;
  return new Promise<void>((resolve) => setTimeout(() => {
    now = due;
    resolve();
  }, ms));
}
async function load(name: string, ms: number): Promise<string> {
  await wait(ms);
  return name;
}
async function main(): Promise<void> {
  const a = await load("users", 20);
  const b = await load("orders", 30);
  console.log(a, b, "done at " + now);
}
main();
```

Output:

```text
users orders done at 50
```

Notes:
- line 1, hit 1, event Declare: "now is a clock for the lesson: wait moves it on when its timer fires."
- line 15, hit 1, event Declare: "The second load starts only now, after the first has finished at 20 ms."
- line 16, hit 1, event Print: "20 ms and then 30 ms: done at 50."

Watch 2 · `w2` · Promise.all: both at once (55 steps). Viz: eventLoop, stackFrames.

```typescript
let now = 0;
function wait(ms: number): Promise<void> {
  const due = now + ms;
  return new Promise<void>((resolve) => setTimeout(() => {
    now = due;
    resolve();
  }, ms));
}
async function load(name: string, ms: number): Promise<string> {
  await wait(ms);
  return name;
}
async function main(): Promise<void> {
  const [a, b] = await Promise.all([load("users", 20), load("orders", 30)]);
  console.log(a, b, "done at " + now);
}
main();
```

Output:

```text
users orders done at 30
```

Notes:
- line 9, hit 2, event Call: "Both loads have started before anything is awaited. Their timers run at the same time."
- line 15, hit 1, event Print: "Promise.all waits for the slower one only: done at 30, not 50."

Watch 3 · `w3` · Results come in the order asked (56 steps). Viz: eventLoop, stackFrames.

```typescript
let now = 0;
function wait(ms: number): Promise<void> {
  const due = now + ms;
  return new Promise<void>((resolve) => setTimeout(() => {
    now = due;
    resolve();
  }, ms));
}
async function load(name: string, ms: number): Promise<string> {
  await wait(ms);
  console.log("finished " + name);
  return name;
}
async function main(): Promise<void> {
  const names = await Promise.all([load("slow", 30), load("fast", 10)]);
  console.log(names);
}
main();
```

Output:

```text
finished fast
finished slow
[ 'slow', 'fast' ]
```

Notes:
- line 11, hit 1, event Print: "fast finishes first."
- line 16, hit 1, event Print: "Still, the results are in the order of the calls, not the order they finished."

**Predict**

`p1` · "What does this print?" Asks the output; input `choice`, review `w2`, `warmupOk: true`; 54 steps. Viz: eventLoop, stackFrames.

```typescript
let now = 0;
function wait(ms: number): Promise<void> {
  const due = now + ms;
  return new Promise<void>((resolve) => setTimeout(() => {
    now = due;
    resolve();
  }, ms));
}
async function main(): Promise<void> {
  await wait(10);
  await Promise.all([wait(20), wait(5)]);
  console.log("done at " + now);
}
main();
```

Answer: `done at 30`.

Wrong answer 1: `done at 35` Why: "The waits of 20 and 5 run at the same time, so the longer one, 20, decides: 10 + 20." Replay line 12, hit 1, event Print.

Wrong answer 2: `done at 20` Why: "The first wait of 10 ms ends before Promise.all starts: 10 + 20." Replay line 11, hit 1.

`p2` · "What does this print?" Asks the output; input `choice`, review `w3`, `warmupOk: true`; 32 steps. Viz: eventLoop, stackFrames.

```typescript
async function get(n: number): Promise<number> {
  if (n === 2) {
    throw new Error("no " + n);
  }
  return n * 10;
}
async function main(): Promise<void> {
  try {
    const all = await Promise.all([get(1), get(2), get(3)]);
    console.log(all);
  } catch (e) {
    console.log("failed: " + (e as Error).message);
  }
}
main();
```

Answer: `failed: no 2`.

Wrong answer 1: `[ 10, 30 ]` Why: "Promise.all does not skip a failure: one rejection rejects the whole." Replay line 12, hit 1, event Print.

Wrong answer 2: `[ 10, undefined, 30 ]` Why: "get(2) was rejected, so Promise.all was rejected too and await threw." Replay line 11, hit 1, event Catch.

`p3` · "In which order are the lines printed?" Asks the output; input `choice`, review `w3`; 75 steps. Viz: eventLoop, stackFrames.

```typescript
let now = 0;
function wait(ms: number): Promise<void> {
  const due = now + ms;
  return new Promise<void>((resolve) => setTimeout(() => {
    now = due;
    resolve();
  }, ms));
}
async function load(name: string, ms: number): Promise<string> {
  await wait(ms);
  console.log("got " + name);
  return name;
}
Promise.all([load("a", 30), load("b", 10), load("c", 20)]).then((r) => console.log(r));
```

Answer:

```text
got b
got c
got a
[ 'a', 'b', 'c' ]
```

Wrong answer 1: 

```text
got a
got b
got c
[ 'a', 'b', 'c' ]
```

Why: "The loads run at the same time, so they finish by their waits: b, c, a." Replay line 11, hit 1, event Print.

Wrong answer 2: 

```text
got b
got c
got a
[ 'b', 'c', 'a' ]
```

Why: "The results come in the order of the calls, not the order they finished." Replay line 14, hit 1, event Print.

`p4` · "In which order are the lines printed?" Asks the output; input `choice`, review `w1`; 46 steps. Viz: eventLoop, stackFrames.

```typescript
let now = 0;
function wait(ms: number): Promise<void> {
  const due = now + ms;
  return new Promise<void>((resolve) => setTimeout(() => {
    now = due;
    resolve();
  }, ms));
}
async function main(): Promise<void> {
  [30, 10].forEach(async (ms) => {
    await wait(ms);
    console.log("waited " + ms);
  });
  console.log("done at " + now);
}
main();
```

Answer:

```text
done at 0
waited 10
waited 30
```

Wrong answer 1: 

```text
waited 30
waited 10
done at 40
```

Why: "forEach calls the async callback and goes on. It does not wait for the promises it gives back." Replay line 14, hit 1, event Print.

Wrong answer 2: 

```text
done at 0
waited 30
waited 10
```

Why: "Both callbacks wait at the same time, so the 10 ms one finishes first." Replay line 12, hit 1, event Print.

**Trace table**

`t1` · "One row each time line 11 runs, in the order it runs." Rows: each time line 11 runs (`line`) (3 rows, 82 steps). Columns: `name`, `ms`. Given: row 3 `ms`. Viz: eventLoop, stackFrames.

```typescript
let now = 0;
function wait(ms: number): Promise<void> {
  const due = now + ms;
  return new Promise<void>((resolve) => setTimeout(() => {
    now = due;
    resolve();
  }, ms));
}
async function load(name: string, ms: number): Promise<string> {
  await wait(ms);
  console.log(name + " ready");
  return name;
}
const jobs = [{ name: "x", ms: 25 }, { name: "y", ms: 5 }, { name: "z", ms: 15 }];
Promise.all(jobs.map((j) => load(j.name, j.ms))).then((r) => console.log(r));
```

| name | ms |
|---|---|
| `"y"` | `5` |
| `"z"` | `15` |
| `"x"` | `25` |

Column why: `name`: "map started every load at once, so each finishes after its own wait: y first, x last." `ms`: "The shortest wait ends first: 5, then 15, then 25."

**Planted bug (Fix)**

Story: "sendAll should send the items one by one, 10 ms each, then print all sent with the time." Viz: eventLoop, stackFrames.

Code given (`functions` mode: the learner edits these functions; each test's driver comes after them):

```typescript
let now = 0;
function wait(ms: number): Promise<void> {
  const due = now + ms;
  return new Promise<void>((resolve) => setTimeout(() => {
    now = due;
    resolve();
  }, ms));
}

async function sendAll(items: string[]): Promise<void> {
  items.forEach(async (item) => {
    await wait(10);
    console.log("sent " + item);
  });
  console.log("all sent at " + now);
}
```

Fixed: line 11 (`items.forEach(async (item) => {`) becomes `for (const item of items) {`; line 12 (`await wait(10);`) becomes `await wait(10);`; line 13 (`console.log("sent " + item);`) becomes `console.log("sent " + item);`; line 14 (`});`) becomes `}`.

The fixed code:

```typescript
let now = 0;
function wait(ms: number): Promise<void> {
  const due = now + ms;
  return new Promise<void>((resolve) => setTimeout(() => {
    now = due;
    resolve();
  }, ms));
}

async function sendAll(items: string[]): Promise<void> {
  for (const item of items) {
    await wait(10);
    console.log("sent " + item);
  }
  console.log("all sent at " + now);
}
```

bugWhy: "forEach called the async callback for each item and went straight on. for...of with await waits for each send."

Tests:

Fix test 1: `sendAll([a, b])`. Driver:

```typescript
sendAll(["a", "b"]);
```

Expected:

```text
sent a
sent b
all sent at 20
```

The planted bug prints

```text
all sent at 0
sent a
sent b
```

Fix test 2: `sendAll([])` [edge: no items]. Driver:

```typescript
sendAll([]);
```

Expected: `all sent at 0`.

The planted bug passes this test.

Fix test 3: `sendAll([x]), then the time`. Driver:

```typescript
sendAll(["x"]).then(() => console.log("then " + now));
```

Expected:

```text
sent x
all sent at 10
then 10
```

The planted bug prints

```text
all sent at 0
then 0
sent x
```

**From scratch** (`functions`). Viz: eventLoop, stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write an async function named totalPrice, given
names and priceOf, an async function giving one
name's price. Ask for all prices at once. Give
back their sum, or -1 if any request fails.
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1: `tea, cake` [example]. Driver:

```typescript
async function priceOf(name: string): Promise<number> {
  console.log("ask " + name);
  await new Promise<void>((r) => setTimeout(r, name.length * 10));
  console.log("got " + name);
  return name.length;
}
totalPrice(["tea", "cake"], priceOf).then((t) => console.log(t));
```

Expected:

```text
ask tea
ask cake
got tea
got cake
7
```

Test 2: `no names` [edge: no names]. Driver:

```typescript
async function priceOf(name: string): Promise<number> {
  console.log("ask " + name);
  await new Promise<void>((r) => setTimeout(r, name.length * 10));
  console.log("got " + name);
  return name.length;
}
totalPrice([], priceOf).then((t) => console.log(t));
```

Expected: `0`.

Test 3: `tea, out, pie; out fails` [edge: one fails]. Driver:

```typescript
async function priceOf(name: string): Promise<number> {
  console.log("ask " + name);
  if (name === "out") {
    throw new Error("no price");
  }
  await new Promise<void>((r) => setTimeout(r, name.length * 10));
  console.log("got " + name);
  return name.length;
}
totalPrice(["tea", "out", "pie"], priceOf).then((t) => console.log(t));
```

Expected:

```text
ask tea
ask out
ask pie
-1
got tea
got pie
```

Test 4: `a`. Driver:

```typescript
async function priceOf(name: string): Promise<number> {
  console.log("ask " + name);
  await new Promise<void>((r) => setTimeout(r, name.length * 10));
  console.log("got " + name);
  return name.length;
}
totalPrice(["a"], priceOf).then((t) => console.log(t));
```

Expected:

```text
ask a
got a
1
```

Test 5: `cake, tea`. Driver:

```typescript
async function priceOf(name: string): Promise<number> {
  console.log("ask " + name);
  await new Promise<void>((r) => setTimeout(r, name.length * 10));
  console.log("got " + name);
  return name.length;
}
totalPrice(["cake", "tea"], priceOf).then((t) => console.log(t));
```

Expected:

```text
ask cake
ask tea
got tea
got cake
7
```

Test 6: `out; it fails` [edge: only a failure]. Driver:

```typescript
async function priceOf(name: string): Promise<number> {
  console.log("ask " + name);
  if (name === "out") {
    throw new Error("no price");
  }
  await new Promise<void>((r) => setTimeout(r, name.length * 10));
  console.log("got " + name);
  return name.length;
}
totalPrice(["out"], priceOf).then((t) => console.log(t));
```

Expected:

```text
ask out
-1
```

Reference solution (the largest run is 67 steps):

```typescript
async function totalPrice(names: string[], priceOf: (name: string) => Promise<number>): Promise<number> {
  try {
    const prices = await Promise.all(names.map((n) => priceOf(n)));
    return prices.reduce((sum, p) => sum + p, 0);
  } catch (e) {
    return -1;
  }
}
```

Mutants (line numbers count the solution's lines from 1):

- `one-by-one`: line 3: `const prices = await Promise.all(names.map((n) => priceOf(n)));` → `const prices: number[] = []; for (const n of names) prices.push(await priceOf(n));`. Fails tests 1, 3, 5. Why: "Each price was asked for only after the last one came: the waits added up. Ask for all at once with Promise.all."
- `zero-on-fail`: line 6: `return -1;` → `return 0;`. Fails tests 3, 6. Why: "A failed request gave 0. Give back -1 when any request fails."
- `counts`: line 4: `sum + p` → `sum + 1`. Fails tests 1, 5. Why: "It counted the prices instead of adding them up."

Hint 1: "names.map can call priceOf for every name at once, giving an array of promises. await Promise.all of that array gives the prices; add them up. Put it all in a try, and give back -1 from the catch."

Hint 2 (the worked example): "Names tea and cake: both requests start at once. tea's price, 3, comes after 30 ms and cake's, 4, after 40 ms. Promise.all gives 3 and 4, so the total is 7, after 40 ms, not 70."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `Promise.all` over `names.map(...)` | w2, the Trace |
| results in the order of the calls | w3, p3 |
| one rejection rejects `Promise.all`, caught by `try` | p2 |
| the waits run at the same time, so the longest decides | w2, p1, the Trace |
| the sum with `reduce` and a start of 0 | T10 |

---

### T17 · `typescript-s01-l17` · Finale: a Playwright-shaped test

- **Concept.** The course ends where Playwright starts. A Playwright test is an async function that awaits each page action (`fill`, `click`) in turn and then checks the page; a check (`expect`) throws when it fails, and the runner catches the error and reports the test as failed with its message. Every idea is from T11 to T16: a class with async methods stands for the page, `await` keeps the test in step with it, a missing `await` lets the test read too early or lets a failure escape, `try`/`catch` turns a thrown check into a report. The Write is a whole file with top-level inputs, the first file-mode Write of the track.
- **Goal.** "Write a whole test file: async steps awaited in turn, a failure caught and reported."
- **Length.** About 30 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: nothing in the language. The shape of a test: page object, awaited actions, `expect`, a runner. Known: everything since T11.
- **Warm-up.** `typescript-s01-l16` item `p2` (T16: one rejection rejects `Promise.all`).
- **Takeaways.**
  1. "A test is an async function that awaits every action in turn: fill, click, then check."
  2. "A missing await lets the test run ahead of the page: it reads too early or misses a failure."
  3. "A check throws when it fails; the runner catches the error and reports FAIL with its message."

**Watch**

Watch 1 · `w1` · A test drives a page, one await at a time (57 steps). Viz: eventLoop, stackFrames, heapGraph.

```typescript
function wait(ms: number): Promise<void> {
  return new Promise<void>((resolve) => setTimeout(resolve, ms));
}
class Page {
  private title = "";
  async fill(field: string, text: string): Promise<void> {
    await wait(10);
    console.log("fill " + field + " with " + text);
  }
  async click(button: string): Promise<void> {
    await wait(20);
    this.title = button === "login" ? "Welcome" : "Error";
    console.log("click " + button);
  }
  async titleText(): Promise<string> {
    return this.title;
  }
}
async function loginTest(page: Page): Promise<void> {
  await page.fill("user", "ann");
  await page.click("login");
  const t = await page.titleText();
  console.log(t === "Welcome" ? "PASS" : "FAIL");
}
loginTest(new Page());
```

Output:

```text
fill user with ann
click login
PASS
```

Notes:
- line 21, hit 1: "Each action of the page is async. The test awaits it before the next, as a Playwright test does."
- line 12, hit 1, event Assign: "The click changes the page's title, 20 ms later."
- line 23, hit 1, event Print: "The title was read after the click had finished, so the test passes."

Watch 2 · `w2` · One missing await, and the test fails (53 steps). Viz: eventLoop, stackFrames, heapGraph.

```typescript
function wait(ms: number): Promise<void> {
  return new Promise<void>((resolve) => setTimeout(resolve, ms));
}
class Page {
  private title = "";
  async fill(field: string, text: string): Promise<void> {
    await wait(10);
    console.log("fill " + field + " with " + text);
  }
  async click(button: string): Promise<void> {
    await wait(20);
    this.title = button === "login" ? "Welcome" : "Error";
    console.log("click " + button);
  }
  async titleText(): Promise<string> {
    return this.title;
  }
}
async function loginTest(page: Page): Promise<void> {
  await page.fill("user", "ann");
  page.click("login");
  const t = await page.titleText();
  console.log(t === "Welcome" ? "PASS" : "FAIL");
}
loginTest(new Page());
```

Output:

```text
fill user with ann
FAIL
click login
```

Notes:
- line 10, hit 1, event Call: "click is called but not awaited: it starts its 20 ms wait, and the test goes straight on."
- line 23, hit 1, event Print: "The title is read before the click has changed it, so the test fails."
- line 13, hit 1, event Print: "The click finishes only after the test has ended."

Watch 3 · `w3` · A test runner: PASS, or FAIL with the reason (44 steps). Viz: eventLoop, stackFrames.

```typescript
function expect(actual: string, wanted: string): void {
  if (actual !== wanted) {
    throw new Error("expected " + wanted + ", got " + actual);
  }
}
async function test(name: string, body: () => Promise<void>): Promise<void> {
  try {
    await body();
    console.log("PASS " + name);
  } catch (e) {
    console.log("FAIL " + name + ": " + (e as Error).message);
  }
}
async function main(): Promise<void> {
  await test("title", async () => expect("Home", "Home"));
  await test("count", async () => expect("2", "3"));
}
main();
```

Output:

```text
PASS title
FAIL count: expected 3, got 2
```

Notes:
- line 3, hit 1, event Throw: "expect throws when the values differ, so the rest of the test body is skipped."
- line 11, hit 1, event Print: "test catches the error and reports it, then the next test runs."

**Predict**

`p1` · "In which order are the lines printed?" Asks the output; input `choice`, review `w2`, `warmupOk: true`; 60 steps. Viz: eventLoop, stackFrames.

```typescript
function wait(ms: number): Promise<void> {
  return new Promise<void>((resolve) => setTimeout(resolve, ms));
}
async function step(name: string, ms: number): Promise<void> {
  await wait(ms);
  console.log(name);
}
async function run(): Promise<void> {
  await step("open", 10);
  step("type", 30);
  await step("send", 10);
  console.log("end");
}
run();
```

Answer:

```text
open
send
end
type
```

Wrong answer 1: 

```text
open
type
send
end
```

Why: "step("type") is not awaited, so run went on to send while type was still waiting." Replay line 4, hit 2, event Call.

Wrong answer 2: 

```text
open
send
type
end
```

Why: "run awaits send, not type, so end comes as soon as send is done." Replay line 12, hit 1, event Print.

`p2` · "What does this print?" Asks the output; input `choice`, review `w3`, `warmupOk: true`; 15 steps. Viz: eventLoop, stackFrames.

```typescript
function expect(actual: number, wanted: number): void {
  if (actual !== wanted) {
    throw new Error("expected " + wanted + ", got " + actual);
  }
}
async function check(): Promise<void> {
  try {
    expect(1 + 1, 2);
    console.log("first ok");
    expect(2 * 2, 5);
    console.log("second ok");
  } catch (e) {
    console.log((e as Error).message);
  }
}
check();
```

Answer:

```text
first ok
expected 5, got 4
```

Wrong answer 1: 

```text
first ok
expected 5, got 4
second ok
```

Why: "The throw skips the rest of the try: second ok is never reached." Replay line 13, hit 1, event Print.

Wrong answer 2: `expected 5, got 4` Why: "The first check passed and printed first ok before the second failed." Replay line 9, hit 1, event Print.

**Trace table**

`t1` · "One row each time line 16 or 18 runs. Write the values right after it runs." Rows: each time line 16 or 18 runs (`lines`) (4 rows, 68 steps). Columns: `n`, `passed`, `failed`. Given: row 1 `n`, row 1 `passed`, row 1 `failed`. Viz: eventLoop, stackFrames.

```typescript
async function double(n: number): Promise<number> {
  if (n < 0) {
    throw new Error("negative");
  }
  return n * 2;
}
async function runAll(cases: number[][]): Promise<void> {
  let passed = 0;
  let failed = 0;
  for (const [n, wanted] of cases) {
    try {
      const got = await double(n);
      if (got !== wanted) {
        throw new Error("expected " + wanted);
      }
      passed++;
    } catch (e) {
      failed++;
    }
  }
  console.log(passed, failed);
}
runAll([[1, 2], [3, 5], [-1, 0], [4, 8]]);
```

| n | passed | failed |
|---|---|---|
| `1` | `1` | `0` |
| `3` | `1` | `1` |
| `-1` | `1` | `2` |
| `4` | `2` | `2` |

Column why: `n`: "The loop awaits each case before the next, so the cases come in order." `passed`: "passed++ runs only when double gave the wanted value: for 1 and 4." `failed`: "For 3 the check threw; for -1 double was rejected and await threw. Both go to catch."

**Planted bug (Fix)**

Story: "check should print PASS when the texts match, and FAIL with the reason when they differ." Viz: eventLoop, stackFrames.

Code given (`functions` mode: the learner edits these functions; each test's driver comes after them):

```typescript
function wait(ms: number): Promise<void> {
  return new Promise<void>((resolve) => setTimeout(resolve, ms));
}

async function expectText(actual: string, wanted: string): Promise<void> {
  await wait(10);
  if (actual !== wanted) {
    throw new Error("expected " + wanted + ", got " + actual);
  }
}

async function check(actual: string, wanted: string): Promise<void> {
  try {
    expectText(actual, wanted);
    console.log("PASS");
  } catch (e) {
    console.log("FAIL: " + (e as Error).message);
  }
}
```

Fixed: line 14 (`expectText(actual, wanted);`) becomes `await expectText(actual, wanted);`.

The fixed code:

```typescript
function wait(ms: number): Promise<void> {
  return new Promise<void>((resolve) => setTimeout(resolve, ms));
}

async function expectText(actual: string, wanted: string): Promise<void> {
  await wait(10);
  if (actual !== wanted) {
    throw new Error("expected " + wanted + ", got " + actual);
  }
}

async function check(actual: string, wanted: string): Promise<void> {
  try {
    await expectText(actual, wanted);
    console.log("PASS");
  } catch (e) {
    console.log("FAIL: " + (e as Error).message);
  }
}
```

bugWhy: "expectText was not awaited, so PASS printed before the check had run, and its error escaped the try."

Tests:

Fix test 1: `check("Home", "Home")`. Driver:

```typescript
check("Home", "Home");
```

Expected: `PASS`.

The planted bug passes this test.

Fix test 2: `check("Home", "Shop")` [edge: texts differ]. Driver:

```typescript
check("Home", "Shop");
```

Expected: `FAIL: expected Shop, got Home`.

The planted bug prints `PASS`. It ends with an uncaught `Error`: expected Shop, got Home.

Fix test 3: `check("a", "b"), then checked`. Driver:

```typescript
check("a", "b").then(() => console.log("checked"));
```

Expected:

```text
FAIL: expected b, got a
checked
```

The planted bug prints

```text
PASS
checked
```

It ends with an uncaught `Error`: expected b, got a.

**From scratch** (`file`). Viz: eventLoop, stackFrames.

Prompt (one line each, at most 50 characters):

```text
The file starts with steps, an array of texts,
and broken, a text. Wait 10 ms before each step,
then print it, or stop with failed at it if it is
broken. Print running, then passed in N ms.
```

Tests (expected outputs from the reference solution, run with Node.js; trailing spaces are not shown):

Test 1: `steps = ["open", "fill", "click"], broken = ""` [example].

Expected:

```text
running
open
fill
click
passed in 30 ms
```

Test 2: `steps = ["open", "fill", "click"], broken = "open"` [edge: the first step is broken].

Expected:

```text
running
failed at open
```

Test 3: `steps = ["open", "fill", "click"], broken = "click"`.

Expected:

```text
running
open
fill
failed at click
```

Test 4: `steps = ["go"], broken = ""` [edge: one step].

Expected:

```text
running
go
passed in 10 ms
```

Test 5: `steps = ["a", "b"], broken = "z"` [edge: broken is not a step].

Expected:

```text
running
a
b
passed in 20 ms
```

Test 6: `steps = ["x", "y", "z", "w"], broken = "w"`.

Expected:

```text
running
x
y
z
failed at w
```

Reference solution (the largest run is 103 steps):

```typescript
const steps = ["open", "fill", "click"];
const broken = "";

function wait(ms: number): Promise<void> {
  return new Promise<void>((resolve) => setTimeout(resolve, ms));
}

async function step(name: string): Promise<void> {
  await wait(10);
  if (name === broken) {
    throw new Error("failed at " + name);
  }
  console.log(name);
}

async function run(): Promise<void> {
  let ms = 0;
  try {
    for (const s of steps) {
      await step(s);
      ms = ms + 10;
    }
    console.log("passed in " + ms + " ms");
  } catch (e) {
    console.log((e as Error).message);
  }
}

run();
console.log("running");
```

Mutants (line numbers count the solution's lines from 1):

- `passed-after-fail`: line 23: `console.log("passed in " + ms + " ms");` → removed; line 25: `console.log((e as Error).message);` → `console.log((e as Error).message); } finally { console.log("passed in " + ms + " ms");`. Fails tests 2, 3, 6. Why: "passed was printed after a failure too. Print it inside the try, after the loop."
- `prints-before-check`: line 10: `if (name === broken) {` → `console.log(name); if (name === broken) {`; line 13: `console.log(name);` → removed. Fails tests 2, 3, 6. Why: "The broken step was printed as if it worked. Check first, then print."
- `waits-after-print`: line 9: `await wait(10);` → removed; line 13: `console.log(name);` → `console.log(name); await wait(10);`. Fails tests 1, 3, 4, 5, 6. Why: "The first step printed before running: it did not wait first. Wait 10 ms, then print."
- `keeps-going`: line 20: `await step(s);` → `try { await step(s); } catch (e) { console.log((e as Error).message); }`. Fails tests 2, 3, 6. Why: "It went on after a failure. A broken step ends the run: stop at the first error."

Hint 1: "Write wait as in the lesson. An async step waits 10 ms, then throws an Error if it is broken, else prints its name. An async run awaits each step in a try, counting 10 ms each; catch prints the message. Call run, then print running."

Hint 2 (the worked example): "Steps open, fill and click, and broken is fill. running prints at once. After 10 ms open prints. After 10 ms more fill is broken, so its step throws, run's catch prints failed at fill, and click never runs."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a helper `wait` and an async step that awaits it first | p1, the Fix |
| throw an Error when a step or check fails | w3, p2, the Trace |
| await each step of a loop inside one try | the Trace |
| the caller prints at once while run is paused | p1, T14 |
| stop at the first failure and print its message | p2, the Trace |
## TypeScript Writes

These are added to the table of Writes used in `CURRICULUM.md`, as a TypeScript section of their own.

| Lessons | Writes used |
|---|---|
| T1 to T5 | the sum of the first n odd numbers, printed once after the loop (kept from TS3); the average of the whole numbers a to b, then that average rounded down (`1, 4` → `2.5 2`); `empty`, `right` or `wrong` for what was typed (a text or a number) against a number answer, with `===`; marks given, missing (`null`) and their total, with 0 a real mark (`given 3, missing 1, total 16`); one line per room, with its host or `nobody` (`?.`, `??`) and its seats or 2, 0 kept, then the total |
| T6 to T11 | an `interface` Item whose price is a number or a text, and the total of an array of Items; `countWhere`: how many numbers pass a test function; `makeLimiter`: a function that answers `true` for its first `limit` calls, each limiter with its own count; `older`: a new array of new people, each `years` older, the given people unchanged; `stockReport`: `in stock 2, total 5` with `filter` and `reduce`; a `Playlist` class whose `next()` goes round the songs, or `none` |
| T12 to T17 | `later`: each word printed after its length times `ms` by `setTimeout`, then `done` after the longest; `check(n)`: a promise fulfilled with `ok n` after `n` times 10 ms, or rejected at once with `Error("bad n")`; `wait` and `typeSlowly`: an async function that prints a word's letters one by one, awaiting `ms` before each, and gives back its length; `attempt(task, tries)`: retry an async task, printing `try i: message` on each error, then the result or `gave up`; `totalPrice`: all prices asked for at once with `Promise.all`, their sum, or -1 if one request fails; a whole test file: steps awaited in turn, 10 ms each, `failed at x` or `passed in N ms` (`file`) |

## Where this differs from `CURRICULUM.md`

The 17 titles of the TypeScript table in `CURRICULUM.md` are kept, and so are their ideas, in the same order.

- **T1** is the lesson TS3 built (`typescript-s01-l01.json`). Its entry describes the file as it is. It meets the rules above, including hint 2's worked example with numbers, so nothing in it changes.
- **T3** (`==` against `===`): the coercion table is not taught as a table. Watch 2 shows the surprises (`0 == ""` and `null == undefined` are true, with `===` false). The Write takes what a person typed, which may be a text or a number, as a form field gives it.
- **T6** (types checked, then erased): `any` is used where a value crosses from outside (a typed text), because that is where Playwright code meets it. The Write's price is a union `number | string`, made a number with `Number(...)` (Day 3); `typeof` narrowing is Watch 3 and `p3`.
- **T9** (references as in Java): the Write asks for new objects. Changing the given ones is the mutant `changes-given`, and the bug in the Fix copies the arrow (`copy = item`), not the object.
- **T10** (the stream pipeline, eager and built in): Watch 2 shows that `map` runs over the whole array before `filter` starts, which is where a Java stream (lazy, one element at a time) differs. The Write, a stock report, is nearest to the Java course's Day 148 (a report on a list of Orders). It differs in what it reports (a count and a total of the items in stock), in its tools (`filter` and `reduce`, not `Collectors`), and in its size (one function).
- **T11** (what is the same, what is not): parameter properties (`constructor(public owner: string)`), `this` being required, and a class type that a plain object fits are the differences. Overriding and `super` are shown once (Watch 3, `p3`) as "the same as Java".
- **T12** (run-to-completion, the task queue): taught with `setTimeout`, the only task source a Playwright test meets directly. `setInterval` is not supported by the interpreter and not needed.
- **T13** (pending, fulfilled, rejected; `then` and the microtask queue): `Promise.resolve`, `new Promise` and chains. A `then` callback with braces and no `return` is the Fix, a common mistake in promise chains.
- **T14** (a function that pauses and resumes): the `wait` helper is introduced here and used to the end of the course.
- **T15** (`try`/`catch` with `await`; a forgotten `await`): a forgotten `await` is Watch 2 (an uncaught error ends the run, as Playwright reports it), `p3` (`hi [object Promise]`) and the Fix (`return` without `await` inside `try`). `catch (e)` with `e as Error` is taught here because strict TypeScript makes `e` `unknown`.
- **T16** (awaits in sequence against `Promise.all`): `forEach` with an async callback, which does not wait, is `p4` and the Fix. The lesson's `wait` moves a clock `now`, so that a program can show the time it took (`done at 30` against `done at 50`).
- **T17** (awaited steps in order, in `file` mode): the Watches use a small page class with `fill`, `click` and `titleText`, in the shape of Playwright's `page`. A test runner with `expect` and `test` shows how a failed check is reported. No Playwright API is imitated beyond these names: the lesson teaches the shape of a test, not a library.

The course is separate from the Java course, so its Writes are compared among themselves (item 7 and "No repeated Write" above). None is a Java Write with only the syntax changed. The nearest are T2 (the Java course's averages are of three numbers, Day 3, and of an array, Day 84, with no rounding down) and T10 (see above).
