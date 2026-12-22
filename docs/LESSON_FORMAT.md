# Lesson Format

A lesson is one JSON file in `app/src/main/assets/lessons/<language>/`. Nothing about a lesson is written in Kotlin. This document defines the files, every field, the rules the validator enforces, and one complete lesson that sets the quality bar.

Contents: 1 Files · 2 Lesson · 3 Shared shapes · 4 Warm-up · 5 Watch · 6 Predict · 7 Trace · 8 Fix · 9 Write · 10 Generic feedback file · 11 Validator rules · 12 Quality bar · 13 Complete example

The core idea: **a lesson file never states an answer the interpreter can compute.** The author writes programs, questions, wrong answers and short explanations. Correct answers, trace-table cells and expected test outputs are derived by running the programs.

---

## 1. Files

```
assets/lessons/java/course.json
assets/lessons/java/s01/java-s01-l01.json
assets/lessons/java/s02/java-s02-l15.json
assets/feedback/generic_java.json
```

Lesson id: `<language>-s<stage, 2 digits>-l<lesson number in the stage, 2 digits>`. The file name is the id plus `.json`, in a folder named after the stage.

### `course.json`

```json
{
  "schema": 1,
  "language": "java",
  "title": "Java",
  "stages": [
    { "id": "s01", "number": 1, "title": "Foundations", "lessons": ["java-s01-l01", "java-s01-l02"] },
    { "id": "s02", "number": 2, "title": "Loops", "lessons": ["java-s02-l01"] }
  ]
}
```

The order of `stages` and `lessons` is the unlock order. Only lessons listed here exist for the app and for the validator. A lesson file that is not listed is ignored.

**Development lessons (since M25).** `lessons/<language>/course-dev.json` has the same shape and lists lessons that exist to try the app's own features, kept out of `course.json`. It holds two lessons: `java-s00-l01` (stage 0, day 0: the first lesson in `functions` mode) and, since M39, `java-s00-l02` (stage 0, day 1: the first in `types` mode, validated by `TypesModeLessonTest`). The first is validated by `FunctionsModeLessonTest` against the same rules, and the learner never sees either: `LessonRepository` appends the stage only in a verification build (`-PunlockAll=true`, the check app), after the stages of the course.

Parsing is strict: an unknown key anywhere is an error.

---

## 2. Lesson

| Field | Type | Required | Meaning |
|---|---|---|---|
| `schema` | int | yes | `1` |
| `id` | string | yes | must match the file name |
| `language` | string | yes | `"java"`; must match the course |
| `stage` | int | yes | stage number |
| `day` | int | yes | day number across the whole course; strictly increasing in course order |
| `title` | string | yes | at most 60 characters |
| `goal` | string | yes | one sentence, at most 90 characters, starts with a verb |
| `minutes` | int | yes | 20 to 30 |
| `warmup` | WarmupRef | yes, except the first lesson of the course | section 4 |
| `watch` | list of WatchSegment | yes | 2 to 4 segments |
| `takeaways` | list of string | yes | 2 or 3, each at most 120 characters. Shown after Watch |
| `predict` | list of PredictItem | yes | 2 to 4 items |
| `trace` | list of TraceItem | yes | 1 or 2 items |
| `fix` | FixPhase | yes | section 8 |
| `write` | WritePhase | yes | section 9 |

---

## 3. Shared shapes

### Program

```json
{ "frame": "body", "code": ["int n = 3;", "System.out.println(n);"] }
```

| Field | Required | Meaning |
|---|---|---|
| `frame` | yes | `"body"`: the code is the inside of `main` and the app adds the wrapper. `"file"`: the code is a complete file |
| `code` | yes | list of lines, written without the wrapper's indentation. At most 30 lines for `body`, 40 for `file` (the body limit was 15 until M20; the code pane scrolls to the current line) |
| `ends` | no | how the run is expected to end. `"normal"` (default); `"crash:ArithmeticException"` for a program that is meant to stop with that uncaught exception; `"limit"` for a program that is meant to loop forever (it is run with a limit of 200 steps and must reach it) |

A program takes at most 200 steps when run.

**Line numbers.** Every line number in a lesson file refers to the *assembled* program, the one the learner sees. With `frame: "body"` in Java, `code[0]` is line 3, because lines 1 and 2 are `public class Main {` and `public static void main(String[] args) {`.

### StepRef

Points at steps of a program's trace.

```json
{ "line": 5, "event": "Condition", "hit": 4 }
```

| Field | Meaning |
|---|---|
| `line` | assembled line number |
| `lines` | instead of `line`, only in `trace.rows`: a list of line numbers. A step on any of them matches. Used for tables over straight-line code |
| `event` | optional: `Declare`, `Assign`, `Condition`, `Switch`, `Jump`, `Print`, `Call`, `Return`, `New`, `Op`, `Hash`, `Pipe`, `Throw`, `Unwind`, `Catch`, `Finally` |
| `hit` | optional. The n-th matching step, counted from 1. `"last"` is allowed. Where exactly one step is needed and `hit` is omitted, it means 1 |

`{ "step": "first" }` and `{ "step": "last" }` are also StepRefs.

### VizSpec

One of the visualizer specs from `VISUALIZERS.md` section 16, for example `{ "type": "counterGrid", "outerLine": 4, "innerLine": 5 }`. A `viz` list holds 1 to 3 specs; the first is shown first.

### Text

All text is plain. No markdown, no HTML. Sentences are short and concrete. The limits in each table are enforced by the validator.

---

## 4. Warm-up

```json
"warmup": { "lesson": "java-s02-l12", "item": "p1" }
```

Names a predict item of an earlier lesson. That item must have `warmupOk: true`. The item is asked once at the start of this lesson. If the answer is wrong, the app shows the item's feedback and replay, then plays the watch segment named by the item's `review` field (in the earlier lesson), then starts this lesson.

Choose the warm-up for what this lesson builds on, not at random.

**No two lessons of a course use the same warm-up item** (the same earlier lesson and the same item id). A learner who meets one item as a warm-up on Day 9 must not meet it again on Day 10. If the lesson CURRICULUM names has no unused `warmupOk` item left, mark another predict item of that lesson `warmupOk: true` (it needs a `choice` or `text` input and a `review`), or take an unused item from the nearest earlier lesson that has one, and list the change in `PROGRESS.md`. `LessonAssetsTest.noTwoLessonsOfTheCourseShareAWarmUpItem` checks this for the real course; it is not a per-lesson validator rule because it compares lessons.

---

## 5. Watch

```json
{
  "id": "w1",
  "title": "A square: the inner limit is fixed",
  "program": { "frame": "body", "code": ["..."] },
  "viz": [ { "type": "counterGrid", "outerLine": 4, "innerLine": 5 }, { "type": "charGrid" } ],
  "notes": [ { "at": { "line": 5, "event": "Condition", "hit": 4 }, "text": "j is 4. 4 <= 3 is false, so the inner loop ends." } ],
  "detail": []
}
```

| Field | Required | Meaning |
|---|---|---|
| `id` | yes | `w1`, `w2`, ... unique in the lesson |
| `title` | yes | at most 60 characters |
| `program` | yes | Program |
| `viz` | yes | visualizers for this segment |
| `notes` | yes | 1 to 4 notes. Each: `at` (a StepRef naming exactly one step) and `text` (at most 120 characters). The player shows the note at that step and pauses auto-play there |
| `detail` | no | list of run options. The only value is `"hash"` (turns on `RunOptions.hashSteps`) |

A segment shows one idea. The second segment should usually be the first with one thing changed, so the difference is the lesson.

---

## 6. Predict

```json
{
  "id": "p1",
  "prompt": "What does this print?",
  "program": { "frame": "body", "code": ["..."] },
  "ask": { "kind": "output" },
  "input": "choice",
  "wrong": [
    { "answer": "1\n12\n123", "why": "That would be print(j). This prints i.", "replay": { "line": 5, "hit": 3 } }
  ],
  "viz": [ { "type": "charGrid" } ],
  "review": "w2",
  "warmupOk": true
}
```

| Field | Required | Meaning |
|---|---|---|
| `id` | yes | `p1`, `p2`, ... |
| `prompt` | yes | the question, at most 120 characters |
| `program` | yes | Program |
| `ask` | yes | what is being asked (below) |
| `input` | yes | `"choice"`, `"text"` or `"grid"` |
| `wrong` | yes | 2 or 3 wrong answers for `choice`; 1 to 3 for `text` and `grid` |
| `viz` | yes | visualizers used in the replay |
| `review` | yes | id of the watch segment of this lesson that teaches this item |
| `warmupOk` | yes | whether later lessons may reuse this item as a warm-up. `choice` and `text` items only |

`ask`:

| `kind` | Other fields | The derived answer is |
|---|---|---|
| `output` | none | the program's whole output |
| `variable` | `name`, optional `at` (StepRef, default last step) | that variable's displayed value after that step |
| `count` | `line`, optional `event` | how many steps match |

`input`:

| Value | The learner | Use for |
|---|---|---|
| `choice` | picks one option. Options are the `wrong` answers plus the derived answer, in an order fixed by the item id | most items |
| `text` | types one line | numbers and single values |
| `grid` | types into a character grid with the dots toggle | pattern output, where spaces and line breaks are the point |

`wrong` entries:

| Field | Meaning |
|---|---|
| `answer` | a wrong answer the learner is likely to give. It must differ from the derived answer |
| `why` | the misconception behind that answer, at most 160 characters. Address the learner as "you" or describe the code; never just say "wrong" |
| `replay` | StepRef naming exactly one step: the step that shows where that thinking breaks |

Output answers are compared after normalizing (trailing spaces on each line and trailing empty lines are ignored). An answer that matches no `wrong` entry gets automatic feedback: a replay at the step that printed the first differing character.

---

## 7. Trace

The learner fills a dry-run table by hand.

```json
{
  "id": "t1",
  "prompt": "One row each time line 6 runs. Write the values right after it runs.",
  "program": { "frame": "body", "code": ["..."] },
  "rows": { "line": 6 },
  "columns": [ { "var": "i" }, { "var": "j" }, { "var": "count" } ],
  "given": [ [0, 0], [0, 1], [0, 2] ],
  "columnWhy": { "j": "j goes back to 1 each time i changes." },
  "viz": [ { "type": "counterGrid", "outerLine": 4, "innerLine": 5 } ]
}
```

| Field | Required | Meaning |
|---|---|---|
| `id` | yes | `t1`, `t2` |
| `prompt` | yes | says what a row is, at most 120 characters |
| `program` | yes | Program |
| `rows` | yes | a StepRef without `hit` (with `line` or `lines`). Every matching step is one row, in execution order. Must give 3 to 12 rows |
| `columns` | yes | 2 to 4 columns. `{ "var": "name" }` is a variable's value after the row's step. `{ "out": "line" }` is the text of the current output line after the row's step. `{ "out": "all" }` is the whole output so far |
| `given` | yes | cells shown already filled, as `[row, column]` pairs counted from 0. Fill in the first row so the learner sees the form. At least half of all cells must be left blank |
| `columnWhy` | no | per column (variable name, or `out`): a one-sentence reminder shown when the first wrong cell is in that column, at most 120 characters |
| `viz` | yes | visualizers for the replay |

Cells are compared as text after trimming. Quotes around strings and chars are optional. The first wrong cell in reading order decides the feedback: the replay opens on that row's step.

---

## 8. Fix

A program with one planted bug.

```json
"fix": {
  "story": "This should print a triangle: 1 star, then 2, up to n. It prints something else.",
  "mode": "body",
  "code": ["..."],
  "fixed": ["..."],
  "tests": [ { "id": "f1", "given": ["int n = 4;"] } ],
  "bugWhy": "j started at i and ran up to n, so the rows got shorter.",
  "viz": [ { "type": "charGrid" } ]
}
```

| Field | Required | Meaning |
|---|---|---|
| `story` | yes | what the code is meant to do, at most 160 characters. Never says where the bug is |
| `mode` | yes | write mode (section 9.1) |
| `code` | yes | the buggy code. The learner edits this |
| `fixed` | yes | the corrected code. It differs from `code` by at most 2 lines (changed, added or removed) |
| `tests` | yes | 2 to 4 test cases (section 9.2). The buggy code must fail at least one; `fixed` defines the expected output of each |
| `bugWhy` | yes | shown after the learner's fix passes, at most 160 characters |
| `viz` | yes | visualizers for the first run of the buggy code |
| `strictWhitespace` | no | default `false` |
| `feedback` | no | the lesson's own words for the way the planted bug fails, in place of the shared text (Fix-up B). A list of `{ "rule", "why", "replay" }`: `rule` is an id of section 10 (`output-too-long`, `case-only`, `crash-index`, `infinite-loop`, ...) that the planted bug itself gives; `why` is at most 160 characters and replaces that rule's shared sentence in the failure screen; `replay`, optional, is a `StepRef` (one `line`, an optional `event` and `hit`, in the lines the learner sees) naming the step of the learner's own run that the replay opens on, in place of the step where the output first differs. A `replay` the learner's run never reaches falls back to that step. The entry is used when a failed run is of that kind and for no other (V37) |

The bug must be a *thinking* error that belongs to this lesson's concept (a wrong bound, a wrong start, a misplaced statement). Never a typo, a missing semicolon, or anything the checker would reject.

---

## 9. Write

The from-scratch problem. Passing every test here is the only thing that unlocks the next lesson.

```json
"write": {
  "mode": "body",
  "prompt": ["Print a number triangle with n rows.", "Row i shows the numbers 1 to i,", "with one space between them."],
  "tests": [
    { "id": "t1", "given": ["int n = 3;"], "example": true },
    { "id": "t4", "given": ["int n = 0;"], "edge": "zero rows prints nothing" }
  ],
  "solution": ["..."],
  "mutants": [
    { "id": "inner-limit-n", "line": 2, "find": "j <= i", "replace": "j <= n", "why": "Every row shows all n numbers. The inner limit must be i." }
  ],
  "hints": ["approach in one line", "one example worked through with real numbers"],
  "viz": [ { "type": "charGrid" } ]
}
```

| Field | Required | Meaning |
|---|---|---|
| `mode` | yes | section 9.1 |
| `prompt` | yes | 1 to 4 lines, each at most 100 characters (the validator). States the task and the output format exactly. Since M17 a line is kept to 50 characters or fewer: a 56-character line ran to a second line on the Pixel 6 (Day 25). `Stage2Days30To32Test` checks this for Stage 2; write later lessons the same way |
| `tests` | yes | 4 to 8 test cases, exactly one with `example: true`, at least two with `edge` |
| `solution` | yes | the reference solution. Defines every expected output. Never shown before the lesson is passed |
| `mutants` | yes | 3 to 6 (section 9.3) |
| `hints` | yes | exactly two: `hints[0]` is the approach in one sentence; `hints[1]` works one example through with real numbers, in plain words (section 12, item 12); `\n` line breaks are allowed. Each at most 240 characters. Neither contains Java code |
| `viz` | yes | visualizers for hint 3 (a run of `solution`). Line numbers refer to the assembled reference program |
| `strictWhitespace` | no | default `false` |

Hint 3 is not written in the file: the app runs `solution` on the test the learner is currently failing and shows it with the source hidden.

### 9.1 Modes

| `mode` | The learner types | Used for | A test supplies |
|---|---|---|---|
| `body` | the statements inside `main`; the wrapper and the input variables are shown read-only | daily lessons of stages 1 to 4 | `given`: declaration lines for the inputs |
| `functions` | one or more complete methods, including their signatures, and the `static` fields they use (before, between or after the methods: Day 74's code starts with two) | daily lessons of stages 5 to 7 | `driver`: the body of `main` that calls them |
| `types` | one or more complete classes | daily lessons of stages 8 to 11 | `driver`: the body of `main` |
| `file` | the whole file, from an empty editor | the last lesson of every stage | `inputs`: values for variables the learner declares in `main` |

Rules for `functions` and `types` prompts: **name the method or class and describe inputs and outputs in words. Never give the signature, the parameter types or the return type.** Choosing them is the exercise. Example: "Write a method named isPrime. It is given one whole number and answers whether that number is prime." The tests then call `isPrime(7)`. If the learner's method is void, non-static, or takes other parameters, or (in `types` mode) a class, method, field or constructor the driver uses is missing, private, or of another kind, the app explains that specifically (section 10).

Rules for `file` prompts: name each input variable and its type in words ("main starts with a whole number named n"). Tests replace the initializer of that declaration (`inputOverrides`), so the learner's own starting value does not matter.

### 9.2 Test case

| Field | Modes | Meaning |
|---|---|---|
| `id` | all | unique in the phase |
| `given` | `body` | lines declaring the inputs, for example `["int n = 3;"]`. The same variable names in every test |
| `driver` | `functions`, `types` | lines for the body of `main`. They must print what is being checked, for example `["System.out.println(isPrime(7));"]` |
| `inputs` | `file` | map of variable name to initializer text, for example `{ "n": "5" }` |
| `show` | required for `functions` and `types`, optional otherwise | how the test is named in the list, for example `isPrime(7)`. Default for `body` and `file`: the inputs as `n = 3` |
| `example` | all | `true` on exactly one test. It is shown inside the problem statement with its expected output |
| `edge` | all | a short label, at most 40 characters. An edge test is listed by its label only; its input is revealed the first time it fails |

There is no expected-output field. The expected output of a test is whatever the reference code (`solution` or `fixed`) prints for it.

### 9.3 Mutants

A mutant is the reference solution with one realistic mistake. If the learner's outputs on all tests equal a mutant's outputs, the learner sees that mutant's `why`.

One mistake changes one line, or two. Two lines are for a mistake that is one thought and needs two edits: two limits swapped, a statement moved to another place. This is the same size as a planted bug (section 8: at most 2 lines).

| Field | Meaning |
|---|---|
| `id` | short kebab-case name of the mistake |
| `line` | 1-based index into `solution` |
| `find` | text that occurs exactly once on that line |
| `replace` | its replacement (may be empty) |
| `also` | optional. The second edit of a two-line mutant: an object with `line`, `find` and `replace`, with the same meaning as above. Its `line` is a different line of `solution` |
| `why` | the misconception, at most 160 characters. Describes what the output shows and what must change, without giving the corrected code |

```json
{ "id": "limits-swapped", "line": 1, "find": "i <= rows", "replace": "i <= cols",
  "also": { "line": 2, "find": "j <= cols", "replace": "j <= rows" },
  "why": "Rows and columns are swapped. The outer loop counts the rows." }
```

Both edits are made on the unchanged `solution`. A statement is moved by emptying its line (`find` = the whole statement, `replace` = `""`) and adding it to the other line (`find` = text on that line, `replace` = that text with the statement after or before it).

Each mutant must compile, must fail at least one test, and must produce a set of outputs different from every other mutant. Write mutants for the mistakes this lesson's concept invites: the wrong bound, the wrong counter, the missing line break, the off-by-one.

---

## 10. Generic feedback file

`assets/feedback/generic_<language>.json` holds the text for mistakes that are not specific to one lesson. The detection logic is in `:lesson` (`Misconceptions.kt`); the wording is here.

```json
{
  "schema": 1,
  "language": "java",
  "rules": [
    { "id": "infinite-loop", "text": "{condition} never becomes false. Nothing in the loop changes it." }
  ]
}
```

Every id below must be present. Text is at most 160 characters. Placeholders in braces are filled by the app. A rule may also have a `loopText` (same limits): it replaces `text` when the learner's own lines have a `for`, `while` or `do` (not a word in a text or a comment), so that the sentence names a loop only where there is one. `output-too-long` has one (Fix-up C).

| Id | Detected when | Placeholders |
|---|---|---|
| `crash-arithmetic` | run ended with `ArithmeticException` | none |
| `crash-index` | an index-out-of-bounds exception | `{index}`, `{last}` |
| `crash-null` | `NullPointerException` | `{name}` |
| `crash-stack` | `StackOverflowError` | `{function}` |
| `crash-other` | any other uncaught exception | `{exception}` |
| `infinite-loop` | step limit reached | `{condition}` |
| `nothing-printed` | actual output empty, expected not | none |
| `output-stops-early` | actual is a proper prefix of expected | none |
| `output-too-long` | expected is a proper prefix of actual (`loopText` when the learner's program has a loop) | none |
| `extra-line-breaks` | equal once all line breaks are removed; actual has more | none |
| `missing-line-breaks` | equal once all line breaks are removed; actual has fewer | none |
| `spacing-only` | equal once all spaces are removed | none |
| `case-only` | equal when case is ignored | none |
| `integer-division` | expected has a number with a fraction where actual has the same number truncated | none |
| `prints-instead-of-returns` | `functions`/`types`: error E008 on a driver line | `{call}` |
| `no-such-function` | E010 on a driver line | `{call}` |
| `wrong-parameters` | E009 on a driver line (a method; in `types` mode also a method of a class) | `{call}` |
| `not-static` | E011 on a driver line | `{call}` |
| `wrong-return-type` | E002, E003 or E027 on a driver line | `{call}` |
| `input-variable-missing` | H001 | `{name}` |
| `no-such-method` | E018 on a driver line, "has no method named" (M39) | `{call}` |
| `no-such-field` | E018 on a driver line, "has no field named" (M39) | `{call}` |
| `no-such-class` | E026 on a driver line (M39; before it was `no-such-function`) | `{call}` |
| `wrong-constructor` | E009 on a driver line whose message names a class of the program: "No version of Dog takes ()" (M39) | `{call}` |
| `private-member` | E019 on a driver line: `Main` is another class, so it cannot reach a `private` member (M39) | `{call}` |
| `not-a-kind-of` | E003 on a driver line between two classes of the program: `Animal a = new Dog();` when Dog does not extend Animal (M39) | `{call}` |

**TypeScript (TS8).** The codes above are Java's. A TypeScript lesson in `functions` or `types` mode gets the same rules from the TypeScript compiler's codes (`TypeScriptDriverRules`; the language of the lesson picks the table, the Java table is unchanged): `no-such-function` TS2304/TS2552 on a driver line where the name is called; `no-such-class` the same where the name follows `new` or is a type; `no-such-method` / `no-such-field` TS2339/TS2551 on a type of the program, a method when it is called; `wrong-parameters` TS2554/TS2555 and TS2345 (and TS2353/TS2741/TS2739/TS2740 for data that does not fit the learner's types) on a call of the learner's function or method; `wrong-constructor` the same codes in a `new` of the program's class; `private-member` TS2341/TS2445; `not-a-kind-of` a value of one class of the program where another is needed (TS2322, TS2345, or TS2741 on an assignment); `wrong-return-type` TS2322 on an assignment, TS2345 on the result of the learner's function given to another call, TS2339/TS7053 on a value that is not of a type of the program; `prints-instead-of-returns` a `void` value used (`TS1345`, or `void` in a TS2322/TS2345) and, on the learner's own lines, TS2355 on a function whose body has `console.log` and no `return`. `not-static` has no TypeScript form. A function that logs and has no written return type runs (it gives `undefined`), so it is a wrong output, not a rejection. Any other diagnostic stays the compiler's own message.

Order of precedence when several match: crashes, `infinite-loop`, the driver-line rules, lesson mutants, then the output-shape rules in the order listed.

---

## 11. Validator rules

`LessonValidator` returns a list of problems; `LessonAssetsTest` fails if any lesson listed in `course.json` has one. Rule ids appear in the failure message.

Structure

- **V01** The file parses strictly; `schema` is 1; `id` matches the file name; `language` and `stage` match the course entry.
- **V02** `day` is strictly greater than the previous lesson's.
- **V03** All counts and text lengths are within the limits in sections 2 to 9.
- **V04** Ids are unique within their list (`watch`, `predict`, `trace`, tests, mutants).
- **V05** Every lesson except the first in the course has a `warmup`; it names a lesson earlier in the course and a predict item there with `warmupOk: true`.
- **V06** Every predict item's `review` names a watch segment of the same lesson.

Programs

- **V10** Every program (watch, predict, trace, `fix.code` and `fix.fixed` with each test, `write.solution` with each test, every mutant with each test) is accepted by the runtime: no diagnostics of any kind.
- **V11** Every watch, predict and trace program ends the way its `ends` field says: `Outcome.Normal`, `Outcome.Uncaught` with the named type, or `LimitHit(STEPS)` at 200 steps.
- **V12** No watch, predict or trace program exceeds 200 steps. No reference run (`fix.fixed`, `write.solution`) exceeds 2,000 steps, and every reference run ends normally.
- **V13** Differential check: every program that passes V10, except those with `ends: "limit"` and buggy or mutant programs that hit the step limit, prints exactly the same output under the real JDK and ends the same way (test time only).

References into traces

- **V20** Every `StepRef` that must name one step (`notes[].at`, `wrong[].replay`, `ask.at`) matches at least `hit` steps.
- **V21** Every `viz` spec refers to lines that hold what it needs: `loopLine`, `outerLine`, `innerLine` are lines of loops in the assembled program; named variables exist in the program.
- **V22** `trace.rows` matches 3 to 12 steps; every `var` column names a variable visible at every row step; `given` cells are inside the table; at least half the cells are blank.

Answers

- **V30** No `wrong[].answer` equals the derived answer (after normalizing).
- **V31** For `ask.kind = count` the derived answer is at least 1. The derived answer of a `text` item is one line (its field holds one line; more lines need `grid`).
- **V32** `fix`: a line diff between `code` and `fixed` has 1 or 2 changed, added or removed lines; `code` fails at least one test (a wrong output, a crash or the step limit all count); `fixed` ends normally on every test.
- **V33** `write`: exactly one `example` test; at least two `edge` tests; the reference outputs of the tests are not all identical.
- **V34** Each mutant's `find` occurs exactly once on its line; the same holds for `also`, and `also.line` is not `line`; the mutant fails at least one test; no two mutants have identical outputs on all tests.
- **V35** `functions` and `types` modes: no `prompt` line contains the header text of a method in `solution` (the text before its `{`).
- **V36** `file` mode: every key of every test's `inputs` is declared with an initializer directly in `main` of `solution`.

- **V37** `fix.feedback`: each `rule` is an id of section 10, written once, and is a rule the planted bug itself gives on at least one test (a crash, a loop that never ends, or the shape of the wrong output); `why` is at most 160 characters; a `replay` is one `line` and matches a step in a failed run of the buggy code.

Generic feedback

- **V40** `generic_<language>.json` contains every id of section 10 and nothing else; each text is within the limit and uses only its allowed placeholders.

---

## 12. Quality bar

A lesson is ready when all of these are true. The validator checks what it can; the author checks the rest.

1. **One idea.** The title names it. Every segment, question, the bug and the problem are about that idea.
2. **Seen before said.** The first thing in the lesson is a running program. The only explanations are notes of one sentence, shown at the step they describe, and two or three takeaways.
3. **Contrast.** At least one watch segment is the previous one with a single change, so the learner sees what that change does.
4. **Wrong answers are real.** Each `wrong` answer and each mutant is a mistake a person would plausibly make, with a `why` that names the thought behind it and a `replay` step where that thought visibly fails.
5. **The table is short and honest.** 3 to 12 rows. The first row is given. The columns are the variables that carry the idea.
6. **The bug is a thinking error** from this lesson's idea, fixable by changing, adding or removing one or two lines.
7. **The from-scratch problem is new.** It needs this lesson's idea but is not a program the learner has already seen in the lesson. It can be solved in about 5 to 10 lines. A `types`-mode Write is a class, and the fields, the constructors that only store their parameters and the braces do not count: it counts only the lines that solve the problem (an `if`, a loop, an assignment that works something out), which stay about 5 to 10.
8. **Edge cases are tested**: the smallest input, zero or empty if it makes sense, and a boundary of the idea (first row, last row, equal values).
9. **Plain words.** Short sentences. No "simply", no "obviously", no jargon the course has not introduced. Nothing longer than two lines on screen.
10. **Twenty to thirty minutes**: 2 to 4 segments, 2 to 4 predict items, 1 or 2 tables, one bug, one problem.
11. **Practised before the Write.** Every idea the Write needs is practised in an earlier phase of the same lesson, in a different problem: the learner answers it in Predict, fills it in in Trace or fixes it in Fix (seeing it in Watch alone is not practice). An idea here is any step of the solution that is more than a plain use of what earlier lessons practised. For example, Day 4's Write needs `% 26` to go on from a after z, so wrapping around with `%` must be practised in Day 4 first, for example as a clock in the Fix. A gap is closed by adding practice before the Write (a predict item, a table or the Fix), never by making the Write easier.
12. **Hint 2 works one example through.** It takes one input, usually the example test, and goes through it step by step with real numbers to the answer, in plain words and without code. For Day 4: "y is 24. 24 + 3 = 27, and 27 % 26 = 1, so the answer is b." Hint 1 stays the approach in one sentence.

---

## 13. Complete example

`assets/lessons/java/s02/java-s02-l15.json`: Stage 2, lesson 15, Day 27. Every program in it was run with JDK 21 and every rule above was checked. This is the bar every lesson must meet.

What the derived answers are, for the reader of this document (the file does not contain them):

| Item | Derived answer |
|---|---|
| p1 | `1` / `22` / `333` on three lines |
| p2 | `10` |
| p3 | an empty line, then `*`, `**`, `***` |
| t1 | six rows of (i, j, count): (1,1,1) (2,1,2) (2,2,3) (3,1,4) (3,2,5) (3,3,6) |
| fix, n = 4 | expected `*`, `**`, `***`, `****`; the buggy code prints `****`, `***`, `**`, `*` |
| write, n = 3 | `1` / `1 2` / `1 2 3` |

```json
{
  "schema": 1,
  "id": "java-s02-l15",
  "language": "java",
  "stage": 2,
  "day": 27,
  "title": "The inner limit can be the outer counter",
  "goal": "Write j <= i so that row i does exactly i inner steps.",
  "minutes": 25,
  "warmup": { "lesson": "java-s02-l12", "item": "p1" },

  "watch": [
    {
      "id": "w1",
      "title": "A square: the inner limit is fixed",
      "program": {
        "frame": "body",
        "code": [
          "int n = 3;",
          "for (int i = 1; i <= n; i++) {",
          "    for (int j = 1; j <= n; j++) {",
          "        System.out.print(\"*\");",
          "    }",
          "    System.out.println();",
          "}"
        ]
      },
      "viz": [
        { "type": "counterGrid", "outerLine": 4, "innerLine": 5 },
        { "type": "charGrid" }
      ],
      "notes": [
        { "at": { "line": 5, "event": "Condition", "hit": 4 }, "text": "j is 4. 4 <= 3 is false, so the inner loop ends. Row 1 is done." },
        { "at": { "line": 5, "event": "Declare", "hit": 2 }, "text": "New row. j starts again at 1." },
        { "at": { "line": 8, "hit": 3 }, "text": "Every row had 3 stars, because the inner limit n never changed." }
      ]
    },
    {
      "id": "w2",
      "title": "One change: the limit n becomes i",
      "program": {
        "frame": "body",
        "code": [
          "int n = 3;",
          "for (int i = 1; i <= n; i++) {",
          "    for (int j = 1; j <= i; j++) {",
          "        System.out.print(\"*\");",
          "    }",
          "    System.out.println();",
          "}"
        ]
      },
      "viz": [
        { "type": "counterGrid", "outerLine": 4, "innerLine": 5 },
        { "type": "charGrid" }
      ],
      "notes": [
        { "at": { "line": 5, "event": "Condition", "hit": 2 }, "text": "i is 1, so 2 <= 1 is false. Row 1 gets one star." },
        { "at": { "line": 5, "event": "Condition", "hit": 5 }, "text": "i is 2 now. The same inner loop ran twice this time." },
        { "at": { "line": 8, "hit": 3 }, "text": "Row i got i stars. The outer counter set the inner limit." }
      ]
    },
    {
      "id": "w3",
      "title": "Counting the inner steps",
      "program": {
        "frame": "body",
        "code": [
          "int count = 0;",
          "for (int i = 1; i <= 4; i++) {",
          "    for (int j = 1; j <= i; j++) {",
          "        count++;",
          "    }",
          "}",
          "System.out.println(count);"
        ]
      },
      "viz": [
        { "type": "counterGrid", "outerLine": 4, "innerLine": 5 },
        { "type": "iterationTable", "loopLine": 5, "columns": ["i", "j", "count"] }
      ],
      "notes": [
        { "at": { "line": 9, "hit": 1 }, "text": "1 + 2 + 3 + 4 = 10 inner steps, not 4 x 4 = 16." }
      ]
    }
  ],

  "takeaways": [
    "The outer loop picks the row. The inner loop does that row's work.",
    "j <= n: every row is the same length. j <= i: row i has length i.",
    "j restarts at 1 every time i moves on."
  ],

  "predict": [
    {
      "id": "p1",
      "prompt": "What does this print?",
      "program": {
        "frame": "body",
        "code": [
          "for (int i = 1; i <= 3; i++) {",
          "    for (int j = 1; j <= i; j++) {",
          "        System.out.print(i);",
          "    }",
          "    System.out.println();",
          "}"
        ]
      },
      "ask": { "kind": "output" },
      "input": "choice",
      "wrong": [
        {
          "answer": "1\n12\n123",
          "why": "That would be print(j). This prints i, and i stays the same for a whole row.",
          "replay": { "line": 5, "hit": 3 }
        },
        {
          "answer": "111\n222\n333",
          "why": "That needs j <= 3. Here the limit is i, so row 1 stops after one step.",
          "replay": { "line": 4, "event": "Condition", "hit": 2 }
        },
        {
          "answer": "123\n123\n123",
          "why": "The inner loop prints i, not j, and it runs only i times.",
          "replay": { "line": 5, "hit": 1 }
        }
      ],
      "viz": [
        { "type": "counterGrid", "outerLine": 3, "innerLine": 4 },
        { "type": "charGrid" }
      ],
      "review": "w2",
      "warmupOk": true
    },
    {
      "id": "p2",
      "prompt": "How many stars does this print in total?",
      "program": {
        "frame": "body",
        "code": [
          "int n = 4;",
          "for (int i = 1; i <= n; i++) {",
          "    for (int j = 1; j <= i; j++) {",
          "        System.out.print(\"*\");",
          "    }",
          "    System.out.println();",
          "}"
        ]
      },
      "ask": { "kind": "count", "line": 6 },
      "input": "text",
      "wrong": [
        {
          "answer": "16",
          "why": "16 is 4 x 4, a full square. Row i has only i stars: 1 + 2 + 3 + 4.",
          "replay": { "line": 5, "event": "Condition", "hit": 2 }
        },
        {
          "answer": "4",
          "why": "4 is the number of rows. Each row prints more than one star, except the first.",
          "replay": { "line": 6, "hit": 2 }
        }
      ],
      "viz": [
        { "type": "counterGrid", "outerLine": 4, "innerLine": 5 },
        { "type": "charGrid" }
      ],
      "review": "w3",
      "warmupOk": true
    },
    {
      "id": "p3",
      "prompt": "Look closely at the inner condition. What does this print?",
      "program": {
        "frame": "body",
        "code": [
          "for (int i = 1; i <= 4; i++) {",
          "    for (int j = 1; j < i; j++) {",
          "        System.out.print(\"*\");",
          "    }",
          "    System.out.println();",
          "}"
        ]
      },
      "ask": { "kind": "output" },
      "input": "grid",
      "wrong": [
        {
          "answer": "*\n**\n***\n****",
          "why": "With j < i, row 1 checks 1 < 1. That is false, so row 1 has no stars.",
          "replay": { "line": 4, "event": "Condition", "hit": 1 }
        },
        {
          "answer": "*\n**\n***",
          "why": "Row 1 is not skipped. It prints no stars but still ends its line, so the output starts with an empty line.",
          "replay": { "line": 7, "hit": 1 }
        }
      ],
      "viz": [
        { "type": "counterGrid", "outerLine": 3, "innerLine": 4 },
        { "type": "charGrid" }
      ],
      "review": "w2",
      "warmupOk": false
    }
  ],

  "trace": [
    {
      "id": "t1",
      "prompt": "One row each time line 6 runs. Write the values right after it runs.",
      "program": {
        "frame": "body",
        "code": [
          "int count = 0;",
          "for (int i = 1; i <= 3; i++) {",
          "    for (int j = 1; j <= i; j++) {",
          "        count++;",
          "    }",
          "}",
          "System.out.println(count);"
        ]
      },
      "rows": { "line": 6 },
      "columns": [ { "var": "i" }, { "var": "j" }, { "var": "count" } ],
      "given": [ [0, 0], [0, 1], [0, 2] ],
      "columnWhy": {
        "i": "i changes only after the inner loop has finished.",
        "j": "j goes back to 1 each time i changes.",
        "count": "count goes up once per inner step, not once per row."
      },
      "viz": [
        { "type": "counterGrid", "outerLine": 4, "innerLine": 5 },
        { "type": "iterationTable", "loopLine": 5, "columns": ["i", "j", "count"] }
      ]
    }
  ],

  "fix": {
    "story": "This should print a triangle: 1 star, then 2, up to n. It prints something else.",
    "mode": "body",
    "code": [
      "for (int i = 1; i <= n; i++) {",
      "    for (int j = i; j <= n; j++) {",
      "        System.out.print(\"*\");",
      "    }",
      "    System.out.println();",
      "}"
    ],
    "fixed": [
      "for (int i = 1; i <= n; i++) {",
      "    for (int j = 1; j <= i; j++) {",
      "        System.out.print(\"*\");",
      "    }",
      "    System.out.println();",
      "}"
    ],
    "tests": [
      { "id": "f1", "given": ["int n = 4;"] },
      { "id": "f2", "given": ["int n = 3;"] },
      { "id": "f3", "given": ["int n = 1;"], "edge": "one row" }
    ],
    "bugWhy": "j started at i and ran up to n, so the rows got shorter. Start j at 1 and stop it at i.",
    "viz": [
      { "type": "counterGrid", "outerLine": 4, "innerLine": 5 },
      { "type": "charGrid" }
    ]
  },

  "write": {
    "mode": "body",
    "prompt": [
      "Print a number triangle with n rows.",
      "Row i shows the numbers 1 to i,",
      "with one space between them."
    ],
    "tests": [
      { "id": "t1", "given": ["int n = 3;"], "example": true },
      { "id": "t2", "given": ["int n = 5;"] },
      { "id": "t3", "given": ["int n = 1;"], "edge": "one row" },
      { "id": "t4", "given": ["int n = 0;"], "edge": "zero rows prints nothing" },
      { "id": "t5", "given": ["int n = 10;"], "edge": "two-digit numbers" }
    ],
    "solution": [
      "for (int i = 1; i <= n; i++) {",
      "    for (int j = 1; j <= i; j++) {",
      "        System.out.print(j + \" \");",
      "    }",
      "    System.out.println();",
      "}"
    ],
    "mutants": [
      {
        "id": "inner-limit-n",
        "line": 2, "find": "j <= i", "replace": "j <= n",
        "why": "Every row shows all n numbers. The inner limit must be i, the row number."
      },
      {
        "id": "prints-i",
        "line": 3, "find": "print(j +", "replace": "print(i +",
        "why": "You printed the row number. j is the counter that goes 1, 2, 3 across a row."
      },
      {
        "id": "inner-stops-early",
        "line": 2, "find": "j <= i", "replace": "j < i",
        "why": "Each row is one number short and row 1 is empty. j must be allowed to reach i."
      },
      {
        "id": "no-line-break",
        "line": 5, "find": "System.out.println();", "replace": "",
        "why": "All the rows ran together on one line. Call println once after each inner loop."
      },
      {
        "id": "outer-stops-early",
        "line": 1, "find": "i <= n", "replace": "i < n",
        "why": "The last row is missing. i must be allowed to reach n."
      }
    ],
    "hints": [
      "Outer loop: which row am I on? Inner loop: print that row's numbers.",
      "n is 3. Row 1 shows 1 to 1: 1. Row 2 shows 1 to 2: 1 2. Row 3 shows 1 to 3: 1 2 3. So the inner loop stops at the row number, and each row ends its line."
    ],
    "viz": [
      { "type": "counterGrid", "outerLine": 4, "innerLine": 5 },
      { "type": "charGrid" }
    ]
  }
}
```
