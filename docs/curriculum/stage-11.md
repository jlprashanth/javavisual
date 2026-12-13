# Stage 11: Java 8 (Days 139 to 148)

The full specification of the 10 Stage 11 lessons, written by P11 (2026-12-11) for the lesson milestones M53 (Days 139 to 143) and M54 (Days 144 to 148), which build on M50 (level J11a: lambdas), M51 (level J11b: streams and `Optional`) and M52 (the stream pipeline visualizer). It follows "P milestones: the rules" in `MILESTONES.md` and has the form of `docs/curriculum/stage-10.md`: every program, note, answer and text is given in full, so that a lesson file can be written from its entry without new decisions.

**Written ahead of the interpreter.** By the user's decision (2026-12-10), the P milestones run ahead of their stages' build milestones. The interpreter at commit `39684bd` implements levels J1a, J1b and J2, which Stages 1 to 4 use. It runs no method other than `main` (J5, M24), no class but `Main` (J8a and J8b), no collection (J9a and J9b), no lambda (J11a, M50) and no stream (J11b, M51). `types` mode (M39), the heap graph (M34b) and the stream pipeline visualizer (M52) do not exist yet. So P11 could not check these lessons on it. Every expected output here was produced and checked with the JDK only. The comparison with the interpreter, the lesson validator and `QualityBarTest` on real lesson files come in the build milestones: M50 and M51 run the catalog's J11a and J11b cases, and M53 and M54 write these lessons as files and run every check on them. A difference found there is a mismatch to be fixed under their rules, and listed in `PROGRESS.md`.

## How the entries were made and checked

Every program in this file was compiled and run with the JDK (OpenJDK 21.0.13.1, Temurin): every Watch, Predict and Trace program, the Fix's code and fixed code with each Fix test, and the Write's reference solution and every mutant with each Write test. That is 455 runs: 60 Watch, Predict and Trace programs, 60 Fix runs, 62 reference runs and 273 mutant runs. `types`-mode programs were assembled as `INTERPRETER_SPEC.md` section 10.1 does: the classes, a blank line, `public class Main {`, `main` with the test's driver lines. Day 148's Write is in `file` mode: each test replaces the initializer of `orders` (`inputOverrides`). Every output in this file is the JDK's, and so is the one exception type and message (`NoSuchElementException`, `No value present`).

**Step counts without the interpreter.** Step counts and step references (note positions, replays, trace rows) need a trace, and no J11 trace exists yet. As in P5 to P10, they were counted by a second run of every program with a counter added at each place where `INTERPRETER_SPEC.md` section 4 puts a step. P11 wrote a new counter, which reads each program's syntax tree with the JDK's own parser and adds the counter's calls there. The rules of `stage-09.md` and `stage-10.md` are kept (`Start` and `End`; one step per statement after its effect; a `Condition` per check; a for-each's `Condition` and `Declare` per value and a last `Condition`; `Call` and `Return`; `New` and the constructor's `Call` and `Return`; an `Op` step for a library call that changes a collection; `Throw` and one `Unwind` per frame for an uncaught exception, with no `End`), with these for Stage 11 (rules 4.3 and 4.10):

- **A lambda.** Making a lambda, a method reference or an anonymous class object gives no step of its own: it is part of the statement that stores or passes it. Each run of a lambda is a call: a `Call` step on the lambda's line (where its parameters are), then its body's steps, then a `Return` step: on the `return` line of a lambda with a body, on the closing brace of a body with no `return`, and on the lambda's own line for a lambda with no body (`n -> n > 10`). The frame is named `lambda`. A lambda with no body that prints (`s -> System.out.println(s)`) gives `Call`, `Print` and `Return`, all on its line.
- **A method reference** to a method of the learner's own (`Main::cost`, `Pet::age`, `Book::pages`) runs that method: its `Call` and `Return`, as a call written out. A method reference to a library method (`String::length`, `Integer::compare`) and the library's own comparators (`Comparator.comparing`, `reversed`, `thenComparing`, `naturalOrder`, `reverseOrder`) give no step of their own; a user method they call gives its `Call` and `Return` each time they call it.
- **An anonymous class.** `new Rule() { ... }` gives a `New` step (the class has no constructor written, so no `Call` or `Return` follows); its method gives `Call` and `Return` when it runs.
- **A sort given a comparator** (`list.sort(...)`) gives one `Op` step after the sort, and before it the `Call` and `Return` steps of each comparison that runs code of the learner's own. The comparisons are the JDK's, in the JDK's order (see "Interpreter features", point 5).
- **A stream** (rule 4.10). Making a stream and adding stages give no step. When the last stage runs, each value gives one `Pipe` step at each stage it reaches, on that stage's line: `filter` (passes or drops), `map`, `mapToInt` and `boxed` (sends on a new value), `distinct`, `skip` and `limit` (pass or drop), `sorted` (holds), and the last stage (`toList`, `collect`, `forEach`, `reduce`, `count`, `sum`, `max`, `anyMatch`, `findFirst`), which takes the value in. A stage with a lambda gives the lambda's `Call`, body and `Return` first and its `Pipe` after them. A stage given a method reference gives its `Pipe` first, then the referenced method's `Call` and `Return` (see "Interpreter features", point 4). `sorted` gives one `Pipe` (hold) per value as it arrives and none when it sends the values on; the next stage's steps follow, in sorted order. When a stage stops the stream early (`limit` with its n values, `anyMatch` with a yes, `findFirst` with a value) and values are still waiting at the source, or still held by `sorted`, one more `Pipe` step (stop) on that stage's line ends the stream. Then the statement's own step (`Declare`, `Assign`, `Print`) follows.
- **An `Optional`** is an object of the library: `Optional.of`, `orElse`, `get`, `isPresent` and `map` give no step of their own; `map` gives its lambda's `Call` and `Return` when the box holds a value, and nothing when it is empty. `get()` on an empty box is an uncaught `NoSuchElementException`: `Throw` on its line, then `Unwind`.

The counter was first checked against the catalog. Every step check of the catalog cases it can run matches: 54 checks (`steps`, `count` and `events line=`) in J1a, J2, J5, J6, J7, J8a, J8b, J9a and J11b, among them TC-L04's 8 `Pipe` steps (4 for `filter`, 2 for `map`, 2 for `collect`), the only step check of J11a and J11b. 13 checks of six cases did not count the same: each is on a line with `++` inside an expression (TC-A05, TC-A06, TC-A11, TC-A17, TC-D07, TC-G13), which the new counter does not split into its own `Assign`; TC-A03 (`int a = 7, b = 2;`) does not compile with it. The other cases use styles the counter refuses (`try`, `switch`, `do`, labels, an `if` without braces, a `for` with two variables). No program in this file uses any of these styles: no `++` inside an expression, one variable per declaration, braces on every `if`, no `try`. A check run on every program of this file confirmed it. The counted run printed exactly what the plain run printed, and ended the same way, in all 455 runs.

These counts follow the specification's rules as the counter reads them; the interpreter has not produced them. M53 and M54 check every count and every step reference again on the interpreter's traces. Rule 4.10 leaves some of the stream steps open; "Interpreter features", points 3 to 7, lists them, and which counts and references would change.

The script that ran the programs also checked the rules that `stage-10.md` lists:

- **Counts and lengths.**
  - 2 to 4 Watch segments, with 1 to 4 notes of at most 120 characters each, no two on the same step.
  - Segment titles of at most 60 characters, Predict prompts of at most 120.
  - Each `why` at most 160 characters; the Fix story and `bugWhy` at most 160.
  - Two hints of at most 240 characters.
  - At most 4 Write prompt lines of at most 50 characters each.
  - 4 to 8 Write tests, with one example and at least two edge tests whose labels have at most 40 characters; 3 to 6 mutants. 2 to 4 Fix tests.
  - At most 40 lines in a program, and no code line longer than 80 characters (a driver line counted with the 8 spaces it gets in `main`). Day 148's Write test inputs are longer; see "Where this differs".
- **Step references.** Every note, replay and trace row names a step that exists in that program's counted trace.
- **Step limits.**
  - Every Watch, Predict and Trace program stays within 200 steps. The largest is 72, Day 146's Trace.
  - Every reference run stays within 2000 steps. The largest is 67, Day 148's test 5.
- **Endings.** One program ends with a crash, and says so (`ends`): Day 146's Watch 3 (`NoSuchElementException`). Every other Watch, Predict and Trace program ends normally. Each wrong answer differs from the answer.
- **Trace tables.** Each table has 3 to 12 rows. Each column is a variable that exists at every row; the first row is given, and at least half the cells are blank.
- **The Fix.** The code and the fixed code differ in one or two lines, the code fails at least one Fix test, and the fixed code passes every one.
- **Mutants.** Each mutant:
  - changes at most two lines, with `find` occurring once on its line;
  - compiles with `javac`;
  - fails at least one test;
  - never reaches 20,000 steps and never crashes;
  - gives outputs different from every other mutant.
- **Item 7, as `QualityBarTest` checks it.** With numbers and input names blanked, no Write's solution is the program of any Watch, Predict, Trace or Fix of its lesson, nor another lesson's Write.
- **Hint 2** has numbers and none of the code marks `; { } System == <= >= ++ -- += -= && || !=`. Hint 1 has none of them either.
- **V35.** No prompt line contains the header of a method or class of the solution.
- **One `warmupOk` item per lesson.**

Three rules were checked by hand, because no test reads them:

- **Item 11.** Every idea a Write needs is practised in a Predict, the Trace or the Fix of the same lesson before the Write, not in a Watch alone. Each entry ends with the table of these ideas and where each is practised. Every row was checked against the items of its lesson. "Plain use" marks an idea of an earlier lesson used as it was there.
- **No later Write.** Stage 11 is the last stage of `CURRICULUM.md`, so no later stage plans a problem.
- **No repeated Write.** No Write repeats a Write of Days 1 to 138 (the table in `CURRICULUM.md`). Day 141's comes nearest to Day 130's; see "Where this differs".

**Not checked here.** These need the J11 interpreter, `types` mode or the lesson files:

- V10: the interpreter's own checker accepts every program. `javac` accepted them.
- V11 to V13: the interpreter's outcomes and its differential check against the JDK.
- V21: visualizer lines against the interpreter's loop lines.
- `LessonValidator` and `QualityBarTest` on the files.
- `noTwoLessonsOfTheCourseShareAWarmUpItem`. The warm-ups were checked by hand against `stage-08.md`, `stage-09.md` and `stage-10.md`.

## Rules for the whole stage

- **Mode.**
  - **Write:** `types` for Days 139 to 147; `file` for Day 148 (input `List<Order> orders`).
  - **Fix:** `types` on every day.
- **Programs.**
  - Every Watch, Predict and Trace program is a whole file (`"frame": "file"`). `Main` comes first, any other class or interface below it after a blank line.
  - A program starts with the imports it needs and a blank line: `import java.util.*;` for a collection, `import java.util.function.*;` for `Predicate`, `Function`, `Consumer` or `Supplier`, `import java.util.stream.*;` for `Collectors` or `IntStream`. Day 139's programs need none.
  - `types`-mode code is the learner's classes alone; each test's driver is the body of `main` (`LESSON_FORMAT.md` section 9). The Fix's code and the Write's solution start with the imports the code or the drivers need, and a blank line, because the assembled program starts with the code (as in `stage-09.md`; see "Interpreter features", point 1).
  - The 60 Watch, Predict and Trace programs have 9 to 31 lines, and the median is 13. The longest are Day 148's, which write a `Book` class beside `Main`. No code line is longer than 80 characters.
- **The ramp of the stage.**
  - Day 139 turns an interface with one method (Day 118) into an anonymous class, then into a lambda, and passes it to a method.
  - Day 140 uses Java's own interfaces for lambdas, and lambdas that capture a value, made by a method.
  - Day 141 gives a sort a comparator, then builds it with `comparing`, a method reference, `reversed` and `thenComparing`.
  - Days 142 to 145 are streams: the pipeline one value at a time (142), the order of stages and stopping early (143), down to one value (144), and collectors (145).
  - Day 146 is `Optional`, which Day 144's `max` and Day 145's absence of a value lead to.
  - Day 147 rewrites loops as streams, and counts with `IntStream.range`.
  - Day 148 puts it together on a list of objects of the learner's own.
- **The ramp of the Writes** (the learner's weak spots are loops, methods and the blank page). Each Write is one or two small classes, and adds one thing to what the learner types:
  - Day 139: an interface with one method, and a method that calls two of them and keeps the lower answer (14 lines).
  - Day 140: a method that gives back a lambda, and a loop that asks it (17 lines with the imports).
  - Day 141: a method of one's own, used as a method reference in a sort of a copy (14 lines).
  - Day 142: the first stream: `filter`, `map`, `toList` (10 lines).
  - Day 143: a stream with `distinct`, `sorted` and `limit` (11 lines).
  - Day 144: a `reduce` whose lambda keeps one of two words (8 lines).
  - Day 145: a `groupingBy` with `counting` after a `filter` (11 lines).
  - Day 146: `max`, then `map` and `orElse` on the box (10 lines).
  - Day 147: a stream of the places of a list (11 lines).
  - Day 148: a whole program in `file` mode: a class, a total and a filtered, sorted line of names (32 lines).
- **No signature in a prompt.** Every prompt names the classes and methods and says in words what they are given and what they give back. No prompt shows a parameter type or a return type.
- **Visualizers.**
  - `stackFrames` on every program with a lambda, a method or an anonymous class: a lambda's run is a frame named `lambda`.
  - `streamPipeline` (`VISUALIZERS.md` section 14) on every program with a stream, first.
  - `heapGraph` where an object or a list matters as an object: Day 141 (the list a sort changes) and Day 146's Watch 1 (the `Optional` boxes, with `showStrings`).
  - `iterationTable` for a Trace or a Watch whose rows are a loop's rounds (Days 139 to 141 and Day 147's Watch 1). A Trace whose rows are a lambda's runs inside a stream has no loop line, and no `iterationTable`.
  - `exceptionUnwind` on Day 146's Watch 3, which ends with `NoSuchElementException`.
- **Predict input.**
  - Every answer is one line, so every item is `text`.
  - Day 144's `p2` asks how many times a lambda runs (`ask.kind = count`, line and event `Call`).
  - Each lesson has exactly one item with `warmupOk: true`.
- **Length.**
  - About 25 minutes: Days 139 to 147.
  - About 30 minutes: Day 148.
  - Every lesson has 3 Watch segments and 2 Predict items.
- **Nothing beyond J11a and J11b.** No `var`, no `record`, no `Stream.iterate` or `generate`, no `flatMap`, no `parallel`, no `peek` (it is in J11b, but a program that prints inside a stage does it in a lambda with a body), no `Collectors.toMap`, no `Optional.ifPresent`, no `mapToObj`. No `System.out::println` method reference: a print in a lambda is written out (`s -> System.out.println(s)`), so its `Print` step has a line of its own (see "Interpreter features", point 9).
- **Nothing whose order the JDK does not fix.** No program prints a `HashMap` or `HashSet` with `String` keys, whose order depends on hash codes. Day 145's `groupingBy` maps have small `Integer` keys, which the JDK prints in increasing order; its Fix reads its `String`-keyed map with `get` and `size` only. `count()` comes only after a `filter`: on a stream that knows its size, the JDK counts without running the stages (see "Interpreter features", point 6).
- **Nothing `javac` rejects for its types.** A comparator chain starts with a method reference (`Comparator.comparing(Pet::age).reversed()`), never with a lambda: `javac` cannot work out the type of `comparing(n -> n % 10).thenComparing(...)`. Day 141's Write asks for a method `last` for that reason (see "Interpreter features", point 10).

## Notation

The notation of `stage-10.md` is kept, with these changes:

- **Line numbers of Watch, Predict and Trace programs** are the file's own: line 1 is the first import when the program has one, and `public class Main {` when it has not (Day 139's).
- **Fix and Write code** in `types` mode is the classes alone, starting with their imports. The assembled program starts with them, so code line N is line N of the assembled program; the driver comes after them. Mutant line numbers count the solution's lines from 1, which are the same lines. A mutant of two edits lists both, separated by `;`.
- **Events** named in notes and replays include `Pipe` (rule 4.10). "line L, hit H, event Pipe" counts the `Pipe` steps on line L, the line of one stage, whatever their action; a stop is the last `Pipe` of its stage's line.
- **Predict items that count.** "Asks how many steps match line L, event E" is `ask.kind = count` with that line and event.
- **Visualizers.** `streamPipeline` is `{ "type": "streamPipeline" }`. `heapGraph(showStrings)` is `{ "type": "heapGraph", "showStrings": true }`. `stackFrames`, `heapGraph`, `exceptionUnwind` and `iterationTable(line L: x, y)` are as in `stage-10.md`.
- **Outputs.** Blocks show each line on its own line. Trailing spaces are not shown.

## Warm-ups

| Day | Warm-up item | Its idea |
|---|---|---|
| 139 | `java-s08-l14` `p1` | Day 120: the object's own method runs, chosen by which class was made; a running total |
| 140 | `java-s11-l01` `p2` | Day 139: a method calls the lambda it is given twice, the second time on its own answer |
| 141 | `java-s09-l10` `p2` | Day 130: a `Comparator` class passed to a sort; ties keep the order they had |
| 142 | `java-s11-l02` `p2` | Day 140: each lambda made by `times(k)` keeps its own k |
| 143 | `java-s11-l04` `p1` | Day 142: `map` before `filter`, so `filter` is given the new values |
| 144 | `java-s11-l05` `p2` | Day 143: `limit` before `sorted` takes the first values, not the smallest |
| 145 | `java-s09-l11` `p1` | Day 131: a `TreeMap`; a key put a second time is still one key |
| 146 | `java-s11-l06` `p1` | Day 144: `reduce` of an empty list gives back the start value |
| 147 | `java-s11-l07` `p2` | Day 145: `groupingBy` by length; each group keeps the order its values came in |
| 148 | `java-s11-l09` `p2` | Day 147: a stream of the places of a list; the answer holds places, not values |

Seven warm-ups are Stage 11 items, each marked `warmupOk: true` in its entry below. Three are earlier items, each marked `warmupOk: true` already and left unused by `stage-10.md`, each the item whose idea its day builds on:

- **Day 139: `java-s08-l14` `p1`** (a subclass picked by a letter; the object's own method runs). A lambda is the same idea with no class written: the object passed in decides what runs.
- **Day 141: `java-s09-l10` `p2`** (a `Comparator` class given to a sort). Day 141 writes the same comparator as a lambda, then with `comparing`.
- **Day 145: `java-s09-l11` `p1`** (a `TreeMap`; a key put again is still one key). `groupingBy` makes a map in which every value with the same key lands under one key.

Stage 11 is the last stage of the course, so the items marked and not used stay unused: Day 141's `p1`, Day 146's `p1` and Day 148's `p2` of this stage, Day 132's `p1` (Stage 9), Day 135's `p2`, Day 136's `p1` and Day 138's `p1` (Stage 10), and those that `stage-03.md` to `stage-08.md` leave.

## Interpreter features

Levels J11a and J11b (`INTERPRETER_SPEC.md` section 6) cover what Stage 11 uses: lambdas with and without a body, interfaces of the learner's own with one method, `Predicate`, `Function`, `Consumer`, `Supplier`, `Comparator`, anonymous classes, method references (`Type::staticMethod`, `Type::instanceMethod`), captured variables that never change, `Iterable.forEach`, `List.sort`, `Comparator.comparing`, `thenComparing`, `reversed`, `reverseOrder`, `naturalOrder`; `stream()`, `IntStream.range` and `rangeClosed`, `filter`, `map`, `mapToInt`, `boxed`, `sorted` (with and without a comparator), `distinct`, `limit`, `skip`, `forEach`, `collect`, `reduce` with a start value, `count`, `sum`, `max`, `anyMatch`, `findFirst`, `toList`, `Collectors.toList`, `joining`, `groupingBy` (one argument, and with `counting`), `Optional.of`, `empty`, `isPresent`, `get`, `orElse` and `map`. From J1 to J10 it uses classes with fields, constructors and methods, `List` and `ArrayList`, `List.of`, `Map.get` and `size`, `String` methods (`length`, `toUpperCase`, `toLowerCase`, `charAt`, `contains`, `compareTo`), and the ternary operator.

Points that need the interpreter's milestones to confirm or decide. None is assumed by the entries below beyond what they say:

1. **Imports (M50, M51, M39).** J1a accepts and ignores `import java.util.*;` and single-class imports. Stage 11 also has `import java.util.function.*;` (Days 140 and 141) and `import java.util.stream.*;` (Days 145, 147 and 148), wildcard imports of other packages; the interpreter must accept and ignore them too. In `types` mode the learner's code comes first (section 10.1), so the imports must be the code's, not the driver's: Day 140's and Day 141's drivers use `List.of`, Day 145's Fix drivers `Map`. As under `stage-09.md`'s point 1, if `types` mode adds imports itself, those lines can go, and every Fix line, mutant line and code reference of those days moves up by the lines removed.
2. **An anonymous class (M50).** Day 139's Watch 1 makes one: the counter gave it a `New` step and, as it has no constructor written, no constructor `Call` or `Return`. Rule 4.5 does not say whether a class with no constructor written gets the default constructor's `Call` and `Return`; `stage-08.md` decides it for named classes, and M50 must do the same for an anonymous one. No note or replay is on that step. The counter also placed `New` after the constructor's steps; for the learner's named classes (Days 141 and 148) only the order of steps changes if `New` comes first, and no note or replay is on a `New`.
3. **What a `Pipe` step's action is for the stages rule 4.10 does not name (M51).** `PipeAction` has `PASS`, `DROP`, `MAP`, `HOLD`, `COLLECT` and `STOP`. The counter gave one `Pipe` per value at each of `distinct`, `skip`, `limit` and `boxed`, and one at the last stage for each value that reaches it, including `count`, `sum`, `max`, `anyMatch` and `reduce`. Which action each has (`PASS` or `DROP` for `distinct`, `skip` and `limit`; `MAP` for `boxed`; `COLLECT` for a value `anyMatch` says no to) is for M51. The notes name only the event, so they hold whatever the action is.
4. **The `Pipe` step of a stage given a method reference (M51).** Rule 4.10 puts a lambda's `Pipe` after its `Return`. The counter put the `Pipe` of a stage given a method reference to the learner's own method (`mapToInt(Book::pages)` in Day 148's Watch 1 and `p2`, `mapToInt(Order::cost)` in its Write, `mapToInt(Ticket::cost)` in its Fix, `max(Comparator.comparing(Book::pages))` in its Watch 3) before that method's `Call`, not after its `Return`. If M51 puts it after, only the order of steps changes: hits count the steps of one line and one event, so every note and replay holds.
5. **`STOP` (M51).** Rule 4.10 gives one `STOP` "on short-circuit (limit, findFirst, anyMatch)". The counter gave it only when values were still waiting at the source or held by `sorted` when the stage stopped (the programs of Days 143, 144 and 146 with `limit`, `anyMatch` or `findFirst`), and after the last stage's own `Pipe` for the last value taken; a `findFirst` whose value is the last of the source (Day 146's Watch 2, the `Cy` stream) gives none. Day 143's Watch 2 and 3 and Day 144's Watch 3 have a note, and Day 143's `p2` a replay, on the stop step (the last `Pipe` of the stage's line). If M51 always gives a `STOP`, or gives it before the last value's `Pipe` at the last stage, the counts of the programs concerned change by one and those four references must be checked again.
6. **The JDK's own shortcuts (M51, V13).** The JDK skips work in some streams: `count()` on a stream that knows its size runs none of its stages (`List.of(1, 2).stream().map(...).count()` never calls the lambda), and `sorted` and `distinct` on an `IntStream.range` do nothing. No program here meets these: every `count()` follows a `filter`, and no `IntStream` is sorted. The interpreter must still behave as the JDK in such cases, or the differential check finds it; that is for M51.
7. **`sorted` before `limit` (M51, M52).** When `sorted` has sent on enough values for a later `limit`, the JDK stops sending (Day 143's Trace: `map` runs 4 times, not 5). The counter shows what the JDK does; rule 4.10 and the stream pipeline view ("a `sorted` box holds tokens until the source is empty, then releases them in order") must stop the release there too.
8. **Comparisons the JDK makes (M50).** A sort with a comparator (`List.sort`, Day 141) and `max` with a comparator call the comparator in an order and a number of times the JDK fixes (`List.sort` on fewer than 32 values is a binary insertion sort; `max` compares each value with the largest so far). When the comparator runs code of the learner's own (Day 141's Watch 1 lambda, `Pet::age` and `Pet::name` in the Fix, `Nums::last` in the Write; `Book::pages` in Day 148's Watch 3), each comparison gives `Call` and `Return` steps, so the step counts depend on that order. The interpreter's sort and `max` must make the JDK's comparisons. On a tie, `max` keeps the first value (Day 146's Write test 4 ties, and gives the same text either way).
9. **A lambda's steps on one line (M50).** A lambda with no body gives `Call` and `Return` on its line, and one that prints gives `Call`, `Print` and `Return` there (Day 140's Watch 1 `shout`, Day 148's Watch 1 `forEach`). A void lambda with no body has no `return`; the counter put its `Return` on the lambda's line. Notes on such lines name the event (`Call`), so they hold if M50 words the `Return` another way.
10. **A comparator chain that starts with a lambda (M50, section 9).** `javac` rejects `Comparator.comparing(n -> n % 10).thenComparing(...)` ("bad operand types", because it types `n` as `Object`), while a chain that starts with a method reference compiles. Every program here starts with a method reference. A learner's Write might start with a lambda (Day 141): the interpreter's checker must reject it as `javac` does, with words that say what to do (write `(Integer n) -> ...` or a method reference), or it would run on the phone and fail the JDK. Section 9 has no code for it yet; M50 decides.
11. **A for-each variable captured by a lambda (M50, E024).** Day 146's Trace captures `len`, the variable of a for-each, in a lambda. It never changes inside one round, so `javac` accepts it. E024 ("a lambda can only use local variables that never change", TC-E29) must not report it. A counter of a `for (int i = ...; ...; i++)` loop would be reported, as `javac` does.
12. **`Optional` (M51).** `Optional` is a `BoxObj`, printed `Optional[Cy]` and `Optional.empty` (Day 146's Watch 2 and `p1`). `get()` on an empty box throws `NoSuchElementException` with the message `No value present` (TC-L08's `outcome`; Day 146's Watch 3 and the Fix's planted bug). `max` on an empty stream gives an empty box (Day 146's `p1` and Write). `Optional.map` runs its lambda only on a full box (Day 146's Watch 3 and `p2`).
13. **`groupingBy` (M51).** `Collectors.groupingBy` gives a `HashMap` (a `HashObj`) whose values are `ArrayList`s in the order the values came, or `Long` counts with `counting()`. With small `Integer` keys the JDK prints them in increasing order (Day 145's Watch 2 and 3, `p2`, Write); the interpreter's `HashObj` must hash as the JDK does. `Map<String, Long>` in Day 145's Fix is read with `get` and `size` only, and `get` of a missing key gives `null` (`null 1`, the planted bug's output).
14. **`Stream.toList()` and `Collectors.toList()`** both appear (Days 142 to 147, Day 145's Watch 1). The JDK's `toList()` gives a list that cannot change; no program changes one.
15. **`file` mode with a list of the learner's own objects (M54).** Day 148's Write replaces `List<Order> orders = new ArrayList<>();` with `List.of(new Order(...), ...)` initializers, including `List.of()`. The initializers make objects of a class the learner writes, so the test fails to compile if the learner's `Order` constructor takes other parameters, or in another order: the prompt says "a name, a quantity and a price", in that order. Earlier `file` Writes had arrays and numbers as inputs.

Visualizers: all those named exist in `VISUALIZERS.md` (sections 8, 10, 11, 13 and 14). In code, `streamPipeline` is built by M52, `heapGraph` by M34b, `exceptionUnwind` by M48; the others exist. The milestone order gives each lesson what it needs: M53 and M54 come after M50, M51 and M52. Three things the stage shows have no view of their own, and the entries do not rely on one:

- An `Optional` is drawn by `heapGraph` with `showStrings` (a `BoxObj`), only in Day 146's Watch 1; elsewhere it shows as a value in the variables panel (`Optional[Cy]`).
- A map made by `groupingBy` shows as a value (`{0=3, 1=1, 2=2}`) in the variables panel; the stream pipeline view shows it in its result area, which section 14 does not describe for a map, a number (`sum`, `count`, `reduce`) or a text (`joining`). M52 decides what the result area shows for each last stage.
- A lambda's captured variables (`FuncObj.captured`) are shown by no view named here; Day 140's notes say in words what a lambda keeps.

---

### Day 139 · `java-s11-l01` · From anonymous class to lambda

- **Concept.** An interface with exactly one method to write (Day 118) can be supplied in three ways: a named class that implements it, a class with no name written right where the object is made (an anonymous class), or a lambda. A lambda is that one method written as a value: the parameters, an arrow, and what it gives back (`n -> n > 10`). Making a lambda runs nothing; it runs, in a frame of its own named lambda, each time the interface's method is called on it. So a method can be given a lambda as a parameter and call it, and the same method does something different for each lambda it is given.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Lambdas and streams.** New: an anonymous class, a lambda with one parameter, a lambda stored in a variable of an interface type, a lambda passed to a method, the lambda's own frame. Known: interfaces with one method and `implements` (Day 118), an object's own method runs (Days 115 and 120), `int[]` and for-each (Days 83 and 84), static methods with parameters (Day 64).
- **Warm-up.** `java-s08-l14` item `p1` (Day 120: the object's own method runs, chosen by which class was made; a running total).

**Watch**

Watch 1 · `w1` · A class with no name, written where it is used (37 steps). Viz: stackFrames.

```java
public class Main {
    static int count(int[] a, Rule r) {
        int c = 0;
        for (int x : a) {
            if (r.ok(x)) {
                c++;
            }
        }
        return c;
    }

    public static void main(String[] args) {
        int[] a = {4, 15, 8, 23, 6};
        Rule big = new Rule() {
            public boolean ok(int n) {
                return n > 10;
            }
        };
        System.out.println(count(a, big));
    }
}

interface Rule {
    boolean ok(int n);
}
```

Output:

```text
2
```

Notes:
- line 14, hit 1, event Declare: "big is an object of a class with no name, written right here. Its ok answers n > 10."
- line 15, hit 1, event Call: "count calls r.ok(4). r is big, so big's own ok runs, with n = 4."
- line 19, hit 1, event Print: "2 numbers pass: 15 and 23. count never saw the rule; it only called r.ok."

Watch 2 · `w2` · One change: the whole class becomes a lambda (36 steps). Viz: stackFrames.

```java
public class Main {
    static int count(int[] a, Rule r) {
        int c = 0;
        for (int x : a) {
            if (r.ok(x)) {
                c++;
            }
        }
        return c;
    }

    public static void main(String[] args) {
        int[] a = {4, 15, 8, 23, 6};
        Rule big = n -> n > 10;
        System.out.println(count(a, big));
    }
}

interface Rule {
    boolean ok(int n);
}
```

Output:

```text
2
```

Notes:
- line 14, hit 1, event Declare: "The class became n -> n > 10: the parameter, an arrow, and what ok gives back."
- line 14, hit 1, event Call: "r.ok(4) runs the lambda in a frame of its own, with n = 4. It gives back false."
- line 15, hit 1, event Print: "The same 2. A lambda can stand for any interface with exactly one method to write."

Watch 3 · `w3` · The same method, given two different lambdas (69 steps). Viz: stackFrames.

```java
public class Main {
    static int count(int[] a, Rule r) {
        int c = 0;
        for (int x : a) {
            if (r.ok(x)) {
                c++;
            }
        }
        return c;
    }

    public static void main(String[] args) {
        int[] a = {4, 15, 8, 23, 6};
        Rule big = n -> n > 10;
        Rule even = n -> n % 2 == 0;
        System.out.println(count(a, big) + " " + count(a, even));
    }
}

interface Rule {
    boolean ok(int n);
}
```

Output:

```text
2 3
```

Notes:
- line 15, hit 1, event Declare: "A second rule. Making a lambda runs nothing: it is only stored in even."
- line 15, hit 1, event Call: "Now count runs with r = even: the same loop, another rule. 4 % 2 is 0."
- line 16, hit 1, event Print: "2 numbers above 10, and 3 even ones: 4, 8 and 6."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`; 11 steps. Viz: stackFrames. Practises: a lambda stored in a variable runs when the interface's method is called on it; the value passed in becomes its parameter; an inner call runs first.

```java
public class Main {
    public static void main(String[] args) {
        Calc twice = x -> x * 2;
        Calc next = x -> x + 1;
        System.out.println(twice.run(5) + " " + next.run(twice.run(3)));
    }
}

interface Calc {
    int run(int x);
}
```

Answer: `10 7`.

Wrong answer 1: `10 8`. Why: "The inner call runs first: twice.run(3) gives 6, and next gets 6: 6 + 1 = 7." Replay line 4, hit 1, event Return.

Wrong answer 2: `10 4`. Why: "next is given what twice.run(3) gave back, 6, not the 3." Replay line 4, hit 1, event Call.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 17 steps. Viz: stackFrames. Practises: a method that calls the method of the interface it is given; what one call gives back can be given to the next.

```java
public class Main {
    static int twice(int x, Calc f) {
        int once = f.run(x);
        return f.run(once);
    }

    public static void main(String[] args) {
        System.out.println(twice(3, x -> x + 4) + " " + twice(3, x -> x * x));
    }
}

interface Calc {
    int run(int x);
}
```

Answer: `11 81`.

Wrong answer 1: `7 9`. Why: "twice calls f two times, the second time on what the first gave: 3 + 4 = 7, then 7 + 4 = 11." Replay line 4, hit 1, event Return.

Wrong answer 2: `14 18`. Why: "twice does not double the answer. It gives f its own answer back: 3 + 4 = 7, then 7 + 4 = 11." Replay line 3, hit 1, event Declare.

**Trace table**

`t1` · "One row each time line 5 runs. Write x and t right after it runs." Rows: each time line 5 runs (`line`) (4 rows, 28 steps). Columns: `x`, `t`. Given: the first row. Viz: stackFrames, iterationTable(line 4: x, t).

```java
public class Main {
    static int total(int[] a, Calc f) {
        int t = 0;
        for (int x : a) {
            t = t + f.run(x);
        }
        return t;
    }

    public static void main(String[] args) {
        int[] a = {3, 5, 2, 4};
        System.out.println(total(a, x -> x * x));
    }
}

interface Calc {
    int run(int x);
}
```

| x | t |
|---|---|
| `3` | `9` |
| `5` | `34` |
| `2` | `38` |
| `4` | `54` |

Column why: `x`: "x is the value of this round: 3, then 5, 2 and 4." `t`: "f.run(x) runs the lambda passed in, x * x: t grows by 9, 25, 4 and 16."

**Planted bug (Fix)**

Story: "Club.count(ages, rule) gives back how many of the ages the rule says yes to." Viz: stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
interface Rule {
    boolean ok(int n);
}

class Club {
    static int count(int[] ages, Rule r) {
        int c = 0;
        for (int a : ages) {
            if (a >= 18) {
                c++;
            }
        }
        return c;
    }
}
```

Fixed: line 9 (`if (a >= 18) {`) becomes `if (r.ok(a)) {`.

The fixed code:

```java
interface Rule {
    boolean ok(int n);
}

class Club {
    static int count(int[] ages, Rule r) {
        int c = 0;
        for (int a : ages) {
            if (r.ok(a)) {
                c++;
            }
        }
        return c;
    }
}
```

bugWhy: "count never asked the rule: it always counted 18 and over. Call r.ok(a), so the rule it is given decides."

Tests:
Fix test 1: `Club.count({12, 30, 18, 7}, a -> a >= 18)`. Driver:

```java
int[] ages = {12, 30, 18, 7};
System.out.println(Club.count(ages, a -> a >= 18));
```

Expected: `2`.
The planted bug passes this test.

Fix test 2: `Club.count({12, 30, 18, 7}, a -> a < 10)`. Driver:

```java
int[] ages = {12, 30, 18, 7};
System.out.println(Club.count(ages, a -> a < 10));
```

Expected: `1`.
The planted bug prints `2`.

Fix test 3: `Club.count({12, 30, 18, 7}, a -> true)` [edge: a rule that says yes to all]. Driver:

```java
int[] ages = {12, 30, 18, 7};
System.out.println(Club.count(ages, a -> true));
```

Expected: `4`.
The planted bug prints `2`.

**From scratch** (`types`). Viz: stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write an interface named Deal: given a price,
it gives back a new price. Write a class Till
with a method best: given a price and two
Deals, it gives back the lower new price.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Till.best(100, p -> p - 15, p -> p * 80 / 100)` [example]. Driver:

```java
System.out.println(Till.best(100, p -> p - 15, p -> p * 80 / 100));
```

Expected: `80`.

Test 2: `Till.best(50, p -> p - 15, p -> p * 80 / 100)`. Driver:

```java
System.out.println(Till.best(50, p -> p - 15, p -> p * 80 / 100));
```

Expected: `35`.

Test 3: `Till.best(60, p -> p - 12, p -> p * 80 / 100)` [edge: both deals give the same]. Driver:

```java
System.out.println(Till.best(60, p -> p - 12, p -> p * 80 / 100));
```

Expected: `48`.

Test 4: `Till.best(30, p -> p, p -> p + 5)` [edge: a deal that changes nothing]. Driver:

```java
System.out.println(Till.best(30, p -> p, p -> p + 5));
```

Expected: `30`.

Test 5: `Till.best(200, p -> p / 2, p -> p - 90)`. Driver:

```java
System.out.println(Till.best(200, p -> p / 2, p -> p - 90));
```

Expected: `100`.

Test 6: `Till.best(0, p -> p * 2, p -> p + 1)` [edge: a price of 0]. Driver:

```java
System.out.println(Till.best(0, p -> p * 2, p -> p + 1));
```

Expected: `0`.

Reference solution (the largest run is 12 steps):

```java
interface Deal {
    int apply(int price);
}

class Till {
    static int best(int price, Deal a, Deal b) {
        int x = a.apply(price);
        int y = b.apply(price);
        if (x < y) {
            return x;
        }
        return y;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `higher`: line 9: `x < y` → `x > y`. Fails tests 1, 2, 4, 5, 6. Why: "The higher new price came back. Compare the two answers and give back the lower one."
- `one-after-other`: line 8: `b.apply(price)` → `b.apply(x)`. Fails tests 1, 2, 3, 5. Why: "The second deal was given what the first gave back. Each deal is given the price itself."
- `first-only`: line 12: `return y;` → `return x;`. Fails test 1. Why: "The first deal's price always came back, even when the second was lower."
- `second-only`: line 10: `return x;` → `return y;`. Fails tests 2, 4, 5, 6. Why: "The second deal's price always came back, even when the first was lower."

Hint 1: "Give each Deal the price by calling its one method, then give back the smaller of the two answers."

Hint 2 (the worked example): "The price is 100. The first deal takes 15 off: 85. The second keeps 80 of every 100: 80. 80 is lower than 85, so give back 80."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| an interface with one method, given a whole number and giving one back | read in p1, p2 and the Trace (`Calc`) and the Fix (`Rule`); writing one is plain use (Day 118) |
| a parameter whose type is the interface, and its method called on a value | the Fix (`r.ok(a)`), p2 (`f.run(x)`), the Trace |
| a lambda written in the call runs each time that method is called, with the value given | p1, p2, the Trace |
| the smaller of two values | plain use (Days 7 and 8) |

---

### Day 140 · `java-s11-l02` · Functional interfaces

- **Concept.** Java has ready-made interfaces for the usual shapes of lambda, so a program rarely writes its own: `Predicate<T>` answers yes or no (`test`), `Function<T, R>` turns a value into another (`apply`), `Consumer<T>` takes a value and gives nothing back (`accept`), and `Supplier<T>` takes nothing and gives one back (`get`). They live in `java.util.function`, so the file starts with `import java.util.function.*;`. A lambda can read a variable of the method it is written in (it captures it), as long as that variable is never changed. A method can give back a lambda made from its own parameter: each call makes a new lambda that keeps its own value.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Lambdas and streams.** New: `Predicate`, `Function`, `Consumer`, `Supplier` and their one method each, `import java.util.function.*;`, a lambda with no parameter (`() -> 7`), a captured variable, a method that gives back a lambda. Known: a lambda stored in a variable and passed to a method (Day 139), `List` and for-each over it (Day 121).
- **Warm-up.** Day 139's item `p2` (`java-s11-l01`: a method calls the lambda it is given twice, on its own answer).

**Watch**

Watch 1 · `w1` · Four ready-made interfaces (17 steps). Viz: stackFrames.

```java
import java.util.function.*;

public class Main {
    public static void main(String[] args) {
        Predicate<Integer> big = n -> n > 10;
        Function<Integer, Integer> half = n -> n / 2;
        Consumer<String> shout = s -> System.out.println(s + "!");
        Supplier<Integer> seven = () -> 7;
        System.out.println(big.test(15) + " " + half.apply(9));
        shout.accept("hi");
        System.out.println(seven.get());
    }
}
```

Output:

```text
true 4
hi!
7
```

Notes:
- line 5, hit 1, event Declare: "A Predicate answers yes or no. Its one method is test."
- line 6, hit 1, event Declare: "A Function turns one value into another. Integer in, Integer out; its method is apply."
- line 7, hit 1, event Call: "A Consumer takes a value and gives nothing back; here it prints. Its method is accept."
- line 8, hit 1, event Call: "A Supplier takes nothing, so its lambda starts with (). get gives back 7."

Watch 2 · `w2` · A lambda can read the method's variables (28 steps). Viz: stackFrames.

```java
import java.util.function.*;

public class Main {
    public static void main(String[] args) {
        int limit = 10;
        Predicate<Integer> big = n -> n > limit;
        int[] a = {4, 15, 8, 23};
        for (int x : a) {
            if (big.test(x)) {
                System.out.println(x + " passes");
            }
        }
    }
}
```

Output:

```text
15 passes
23 passes
```

Notes:
- line 6, hit 1, event Declare: "The lambda uses limit, a variable of main. It keeps limit's value: it has captured it."
- line 6, hit 2, event Call: "Each test runs the lambda with a new n; limit is still 10."
- line 10, hit 2, event Print: "A captured variable must never change. Writing limit = 20 later would not compile."

Watch 3 · `w3` · A method that gives back a lambda (13 steps). Viz: stackFrames.

```java
import java.util.function.*;

public class Main {
    static Predicate<Integer> over(int k) {
        return n -> n > k;
    }

    public static void main(String[] args) {
        Predicate<Integer> big = over(10);
        Predicate<Integer> huge = over(20);
        System.out.println(big.test(15) + " " + huge.test(15));
    }
}
```

Output:

```text
true false
```

Notes:
- line 5, hit 1, event Return: "over gives back a lambda that has captured its k, 10. Nothing has been tested yet."
- line 10, hit 1, event Declare: "A second call makes a second lambda, which keeps k = 20. big still keeps 10."
- line 11, hit 1, event Print: "15 > 10 is true; 15 > 20 is false."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 18 steps. Viz: stackFrames. Practises: `Supplier.get`, `Function.apply` and `Consumer.accept`; a lambda reads a captured variable; an inner call runs first.

```java
import java.util.function.*;

public class Main {
    public static void main(String[] args) {
        int bonus = 2;
        Supplier<Integer> start = () -> 10;
        Function<Integer, Integer> add = n -> n + bonus;
        Consumer<Integer> show = n -> System.out.print("[" + n + "]");
        show.accept(add.apply(start.get()));
        show.accept(add.apply(4));
    }
}
```

Answer: `[12][6]`.

Wrong answer 1: `[10][4]`. Why: "show is given what add gave back, and add adds bonus, 2: 10 + 2 = 12." Replay line 7, hit 1, event Return.

Wrong answer 2: `[12][12]`. Why: "start is not called the second time: add is given 4, so 4 + 2 = 6." Replay line 7, hit 2, event Call.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 17 steps. Viz: stackFrames. Practises: a method that gives back a lambda made from its parameter; each lambda keeps its own captured value; one lambda's answer given to another.

```java
import java.util.function.*;

public class Main {
    static Function<Integer, Integer> times(int k) {
        return n -> n * k;
    }

    public static void main(String[] args) {
        Function<Integer, Integer> f = times(3);
        Function<Integer, Integer> g = times(5);
        int a = f.apply(2);
        int b = g.apply(2);
        System.out.println(a + " " + b + " " + g.apply(a));
    }
}
```

Answer: `6 10 30`.

Wrong answer 1: `10 10 50`. Why: "times(5) made a second lambda. f still keeps its own k, 3: 2 * 3 = 6." Replay line 5, hit 1, event Return.

Wrong answer 2: `6 10 10`. Why: "The last call gives g the value of a, 6, not 2: 6 * 5 = 30." Replay line 5, hit 3, event Call.

**Trace table**

`t1` · "One row each time line 16 runs. Write s and hits right after it runs." Rows: each time line 16 runs (`line`) (5 rows, 41 steps). Columns: `s`, `hits`. Given: the first row. Viz: stackFrames, iterationTable(line 12: s, hits).

```java
import java.util.function.*;

public class Main {
    static Predicate<Integer> near(int target) {
        return n -> n >= target - 2 && n <= target + 2;
    }

    public static void main(String[] args) {
        Predicate<Integer> close = near(10);
        int[] shots = {7, 9, 12, 15, 11};
        int hits = 0;
        for (int s : shots) {
            if (close.test(s)) {
                hits++;
            }
            System.out.println(s + " " + hits);
        }
    }
}
```

| s | hits |
|---|---|
| `7` | `0` |
| `9` | `1` |
| `12` | `2` |
| `15` | `2` |
| `11` | `3` |

Column why: `s`: "s is the shot of this round: 7, 9, 12, 15, then 11." `hits`: "close keeps target = 10, so it says yes from 8 to 12: 9, 12 and 11 pass; 7 and 15 do not."

**Planted bug (Fix)**

Story: "Tax.add(pct) gives back a Function that adds pct percent to a price." Viz: stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.function.*;

class Tax {
    static Function<Integer, Integer> add(int pct) {
        return p -> p + p * 10 / 100;
    }
}
```

Fixed: line 5 (`return p -> p + p * 10 / 100;`) becomes `return p -> p + p * pct / 100;`.

The fixed code:

```java
import java.util.function.*;

class Tax {
    static Function<Integer, Integer> add(int pct) {
        return p -> p + p * pct / 100;
    }
}
```

bugWhy: "The lambda always added 10 percent. It must use pct, the value add was given, so each call keeps its own pct."

Tests:
Fix test 1: `Tax.add(10).apply(200)`. Driver:

```java
System.out.println(Tax.add(10).apply(200));
```

Expected: `220`.
The planted bug passes this test.

Fix test 2: `Tax.add(20).apply(50)`. Driver:

```java
System.out.println(Tax.add(20).apply(50));
```

Expected: `60`.
The planted bug prints `55`.

Fix test 3: `Tax.add(0).apply(80)` [edge: no tax]. Driver:

```java
System.out.println(Tax.add(0).apply(80));
```

Expected: `80`.
The planted bug prints `88`.

**From scratch** (`types`). Viz: stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a class Digits. endsIn, given a digit d,
gives back a Predicate: does a number end in d?
first, given a list and a Predicate, gives back
the first number it accepts, or -1.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Digits.first(List.of(14, 23, 7, 33), Digits.endsIn(3))` [example]. Driver:

```java
System.out.println(Digits.first(List.of(14, 23, 7, 33), Digits.endsIn(3)));
```

Expected: `23`.

Test 2: `Digits.first(List.of(), Digits.endsIn(3))` [edge: an empty list]. Driver:

```java
System.out.println(Digits.first(List.of(), Digits.endsIn(3)));
```

Expected: `-1`.

Test 3: `Digits.first(List.of(5, 40, 70), Digits.endsIn(0))` [edge: the digit 0]. Driver:

```java
System.out.println(Digits.first(List.of(5, 40, 70), Digits.endsIn(0)));
```

Expected: `40`.

Test 4: `Digits.first(List.of(12, 22, 32), Digits.endsIn(5))` [edge: no number ends in it]. Driver:

```java
System.out.println(Digits.first(List.of(12, 22, 32), Digits.endsIn(5)));
```

Expected: `-1`.

Test 5: `Digits.endsIn(4).test(24)` and `.test(42)`. Driver:

```java
System.out.println(Digits.endsIn(4).test(24) + " " + Digits.endsIn(4).test(42));
```

Expected: `true false`.

Test 6: `Digits.first(List.of(8, 15, 31, 26), n -> n > 20)`. Driver:

```java
System.out.println(Digits.first(List.of(8, 15, 31, 26), n -> n > 20));
```

Expected: `31`.

Test 7: `Digits.first(List.of(9, 19), Digits.endsIn(9))` [edge: the first number passes]. Driver:

```java
System.out.println(Digits.first(List.of(9, 19), Digits.endsIn(9)));
```

Expected: `9`.

Reference solution (the largest run is 23 steps):

```java
import java.util.*;
import java.util.function.*;

class Digits {
    static Predicate<Integer> endsIn(int d) {
        return n -> n % 10 == d;
    }

    static int first(List<Integer> nums, Predicate<Integer> rule) {
        for (int n : nums) {
            if (rule.test(n)) {
                return n;
            }
        }
        return -1;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `first-digit`: line 6: `n % 10 == d` → `n / 10 == d`. Fails tests 1, 3, 5, 7. Why: "n / 10 drops the last digit. The last digit is what is left over: n % 10."
- `always-three`: line 6: `n % 10 == d` → `n % 10 == 3`. Fails tests 3, 5, 7. Why: "The rule always looked for a 3. It must use d, the digit endsIn was given."
- `zero-not-found`: line 15: `return -1;` → `return 0;`. Fails tests 2, 4. Why: "When no number is accepted, first must give back -1."
- `rejected`: line 11: `if (rule.test(n)) {` → `if (!rule.test(n)) {`. Fails tests 1, 3, 4, 6, 7. Why: "The first number the rule said no to came back. Give back the first it says yes to."

Hint 1: "endsIn gives back a lambda that uses d. first goes through the list, calls test on each number, and gives back the first yes."

Hint 2 (the worked example): "Say d is 3 and the list is 14, 23, 7, 33. 14 ends in 4: no. 23 ends in 3: yes, so give back 23 at once. If no number ends in 3, give back -1."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `Predicate<Integer>` as a type, and `test` called on it | the Trace (`close.test(s)`) |
| a method that gives back a lambda made from its parameter | p2 (`times(k)`), the Trace (`near(target)`), the Fix (`add(pct)`) |
| the lambda reads that parameter, and each call keeps its own | p2, the Trace, the Fix |
| the last digit, `n % 10` | plain use (Day 51) |
| give back the first that passes, or -1 when none does | plain use (Day 87) |

---

### Day 141 · `java-s11-l03` · Method references and comparators

- **Concept.** `list.sort` is given a `Comparator`: a lambda of two values that gives back a negative number when the first goes first, a positive one when it goes second, and 0 when they tie; values that tie keep their order. `Comparator.comparing(what)` builds one from what to compare by, so a program says what to sort by instead of how to compare. When a lambda only calls one method, a method reference names that method instead: `String::length` is `s -> s.length()`, and `Main::cost` is `s -> Main.cost(s)`. `reversed()` turns an order round, and `thenComparing` gives the order for values that tie.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Lambdas and streams.** New: `list.sort` with a lambda of two values, `Comparator.comparing`, method references (`String::length`, `Main::cost`, `Pet::age`), `reversed()`, `thenComparing`, `Comparator.naturalOrder()`, a `Comparator` stored in a variable. Known: `Function` and `apply` (Day 140), a sorted order by a `compareTo` that gives back a negative number, 0 or a positive one (Day 130), `new ArrayList<>(List.of(...))` (Day 121).
- **Warm-up.** `java-s09-l10` item `p2` (Day 130: a `Comparator` class given to a sort, most points first).

**Watch**

Watch 1 · `w1` · A sort given a lambda of two values (15 steps). Viz: stackFrames, heapGraph.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> w = new ArrayList<>(
                List.of("pear", "fig", "banana", "kiwi"));
        w.sort((a, b) -> a.length() - b.length());
        System.out.println(w);
    }
}
```

Output:

```text
[fig, pear, kiwi, banana]
```

Notes:
- line 7, hit 1, event Call: "sort calls the lambda with two words. A negative answer means a goes first."
- line 7, hit 1, event Return: "fig is 3 long, pear 4: 3 - 4 is -1, so fig goes before pear."
- line 8, hit 1, event Print: "Shortest first. pear and kiwi tie at 4: they keep the order they had."

Watch 2 · `w2` · Say what to sort by: `comparing` and a method reference (5 steps). Viz: stackFrames, heapGraph.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> w = new ArrayList<>(
                List.of("pear", "fig", "banana", "kiwi"));
        w.sort(Comparator.comparing(String::length));
        System.out.println(w);
    }
}
```

Output:

```text
[fig, pear, kiwi, banana]
```

Notes:
- line 7, hit 1, event Op: "String::length means s -> s.length(). comparing sorts the words by that number."
- line 8, hit 1, event Print: "The same order as before, and no subtraction to get right."

Watch 3 · `w3` · A second order for the ties: `thenComparing` (6 steps). Viz: stackFrames, heapGraph.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> w = new ArrayList<>(
                List.of("pear", "fig", "banana", "kiwi"));
        Comparator<String> byLen = Comparator.comparing(String::length);
        w.sort(byLen.thenComparing(Comparator.naturalOrder()));
        System.out.println(w);
    }
}
```

Output:

```text
[fig, kiwi, pear, banana]
```

Notes:
- line 7, hit 1, event Declare: "A Comparator can be kept in a variable like any other lambda."
- line 8, hit 1, event Op: "Words of the same length are then put A to Z: naturalOrder is the order of compareTo."
- line 9, hit 1, event Print: "kiwi now comes before pear: both are 4 long, and k comes before p."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 5 steps. Viz: stackFrames, heapGraph. Practises: `comparing` with a method reference; `reversed()` turns the order round; `thenComparing(Comparator.naturalOrder())` puts ties A to Z, and `reversed()` written before it does not touch the ties.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> w = new ArrayList<>(List.of("ox", "cow", "bee", "ant"));
        w.sort(Comparator.comparing(String::length).reversed()
                .thenComparing(Comparator.naturalOrder()));
        System.out.println(w);
    }
}
```

Answer: `[ant, bee, cow, ox]`.

Wrong answer 1: `[ox, ant, bee, cow]`. Why: "reversed turns the length order round: the longest words come first, and ox, the shortest, last." Replay line 6, hit 1, event Op.

Wrong answer 2: `[cow, bee, ant, ox]`. Why: "reversed comes before thenComparing, so only the lengths are turned round. Ties still go A to Z." Replay line 8, hit 1, event Print.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`; 5 steps. Viz: stackFrames. Practises: a method reference stands for a lambda that calls that one method on the value given.

```java
import java.util.function.*;

public class Main {
    public static void main(String[] args) {
        Function<String, Integer> len = String::length;
        Function<String, String> up = String::toUpperCase;
        System.out.println(len.apply("kiwi") + " " + up.apply("ok"));
    }
}
```

Answer: `4 OK`.

Wrong answer 1: `4 ok`. Why: "up is String::toUpperCase: apply calls toUpperCase on the text it is given, so ok becomes OK." Replay line 7, hit 1, event Print.

Wrong answer 2: `kiwi OK`. Why: "len is String::length: it gives back how long the text is, 4, not the text." Replay line 7, hit 1, event Print.

**Trace table**

`t1` · "One row each time line 13 runs. Write s and total right after it runs." Rows: each time line 13 runs (`line`) (4 rows, 26 steps). Columns: `s`, `total`. Given: the first row. Viz: stackFrames, iterationTable(line 12: s, total).

```java
import java.util.*;
import java.util.function.*;

public class Main {
    static int cost(String item) {
        return item.length() * 3;
    }

    public static void main(String[] args) {
        Function<String, Integer> price = Main::cost;
        int total = 0;
        for (String s : List.of("tea", "bread", "egg", "jam")) {
            total = total + price.apply(s);
        }
        System.out.println(total);
    }
}
```

| s | total |
|---|---|
| `tea` | `9` |
| `bread` | `24` |
| `egg` | `33` |
| `jam` | `42` |

Column why: `s`: "s is the item of this round: tea, bread, egg, then jam." `total`: "price is Main::cost, so apply runs cost: 3 for each letter. bread adds 15, egg and jam 9 each."

**Planted bug (Fix)**

Story: "Vet.order puts the oldest pets first. Pets of the same age go A to Z by name." Viz: stackFrames, heapGraph.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Pet {
    String name;
    int age;

    Pet(String name, int age) {
        this.name = name;
        this.age = age;
    }

    int age() {
        return age;
    }

    String name() {
        return name;
    }
}

class Vet {
    static void order(List<Pet> pets) {
        pets.sort(Comparator.comparing(Pet::age)
                .thenComparing(Pet::name).reversed());
    }
}
```

Fixed: line 23 (`pets.sort(Comparator.comparing(Pet::age)`) becomes `pets.sort(Comparator.comparing(Pet::age).reversed()`, and line 24 (`.thenComparing(Pet::name).reversed());`) becomes `.thenComparing(Pet::name));`.

The fixed code:

```java
import java.util.*;

class Pet {
    String name;
    int age;

    Pet(String name, int age) {
        this.name = name;
        this.age = age;
    }

    int age() {
        return age;
    }

    String name() {
        return name;
    }
}

class Vet {
    static void order(List<Pet> pets) {
        pets.sort(Comparator.comparing(Pet::age).reversed()
                .thenComparing(Pet::name));
    }
}
```

bugWhy: "reversed at the end turned the whole order round, names too: Z to A. Turn only the age order round, then add the names."

Tests:
Fix test 1: `Rex 3, Bo 5, Ace 3`. Driver:

```java
List<Pet> p = new ArrayList<>();
p.add(new Pet("Rex", 3));
p.add(new Pet("Bo", 5));
p.add(new Pet("Ace", 3));
Vet.order(p);
for (Pet x : p) {
    System.out.print(x.name + " ");
}
```

Expected: `Bo Ace Rex`.
The planted bug prints `Bo Rex Ace`.

Fix test 2: `Max 2, Kit 4`. Driver:

```java
List<Pet> p = new ArrayList<>();
p.add(new Pet("Max", 2));
p.add(new Pet("Kit", 4));
Vet.order(p);
for (Pet x : p) {
    System.out.print(x.name + " ");
}
```

Expected: `Kit Max`.
The planted bug passes this test.

Fix test 3: `Zed 1, Amy 1, Lu 1` [edge: all of the same age]. Driver:

```java
List<Pet> p = new ArrayList<>();
p.add(new Pet("Zed", 1));
p.add(new Pet("Amy", 1));
p.add(new Pet("Lu", 1));
Vet.order(p);
for (Pet x : p) {
    System.out.print(x.name + " ");
}
```

Expected: `Amy Lu Zed`.
The planted bug prints `Zed Lu Amy`.

**From scratch** (`types`). Viz: stackFrames, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write a class Nums. last gives back the last
digit of a number. byLast gives back a new list
of the numbers, by last digit, smallest first;
the same last digit: the smaller number first.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Nums.byLast([31, 18, 22, 11, 7, 40])` [example]. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(31, 18, 22, 11, 7, 40));
System.out.println(Nums.byLast(a));
System.out.println(a);
```

Expected:

```text
[40, 11, 31, 22, 7, 18]
[31, 18, 22, 11, 7, 40]
```

Test 2: `Nums.byLast([])` [edge: an empty list]. Driver:

```java
List<Integer> a = new ArrayList<>();
System.out.println(Nums.byLast(a));
System.out.println(a);
```

Expected:

```text
[]
[]
```

Test 3: `Nums.byLast([19, 9, 29])` [edge: every last digit the same]. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(19, 9, 29));
System.out.println(Nums.byLast(a));
System.out.println(a);
```

Expected:

```text
[9, 19, 29]
[19, 9, 29]
```

Test 4: `Nums.byLast([3, 12, 21, 30])`. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(3, 12, 21, 30));
System.out.println(Nums.byLast(a));
System.out.println(a);
```

Expected:

```text
[30, 21, 12, 3]
[3, 12, 21, 30]
```

Test 5: `Nums.byLast([5])` [edge: one number]. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(5));
System.out.println(Nums.byLast(a));
System.out.println(a);
```

Expected:

```text
[5]
[5]
```

Test 6: `Nums.last(57)` and `Nums.last(60)`. Driver:

```java
System.out.println(Nums.last(57) + " " + Nums.last(60));
```

Expected: `7 0`.

Reference solution (the largest run is 53 steps):

```java
import java.util.*;

class Nums {
    static int last(int n) {
        return n % 10;
    }

    static List<Integer> byLast(List<Integer> nums) {
        List<Integer> out = new ArrayList<>(nums);
        out.sort(Comparator.comparing(Nums::last)
                .thenComparing(Comparator.naturalOrder()));
        return out;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `no-tie-order`: line 10: `out.sort(Comparator.comparing(Nums::last)` → `out.sort(Comparator.comparing(Nums::last));`; line 11: `.thenComparing(Comparator.naturalOrder()));` removed. Fails tests 1, 3. Why: "Numbers with the same last digit kept their old order. thenComparing puts the smaller first."
- `larger-first`: line 11: `naturalOrder()` → `reverseOrder()`. Fails tests 1, 3. Why: "On the same last digit the larger came first. naturalOrder puts the smaller first."
- `first-digit`: line 5: `n % 10` → `n / 10`. Fails tests 1, 4, 6. Why: "n / 10 drops the last digit. The last digit is what is left over: n % 10."
- `sorts-given`: line 9: `new ArrayList<>(nums)` → `nums`. Fails tests 1, 3, 4. Why: "The given list was sorted too. Copy it into a new list first and sort the copy."
- `largest-digit-first`: line 10: `comparing(Nums::last)` → `comparing(Nums::last).reversed()`. Fails tests 1, 4. Why: "The largest last digit came first. Without reversed, comparing puts the smallest first."

Hint 1: "Copy the list into a new ArrayList. Sort the copy with comparing(Nums::last), then thenComparing for the ties."

Hint 2 (the worked example): "Say the list is 31, 18, 22, 11. The last digits are 1, 8, 2 and 1. 31 and 11 both end in 1, so they come first, the smaller, 11, before 31. Then 22, then 18: 11, 31, 22, 18."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `sort` given a comparator built with `Comparator.comparing` | p1, the Fix |
| a method reference to a method of one's own class (`Main::cost`, `Pet::age`) | the Trace, the Fix |
| `thenComparing` for values that tie | p1, the Fix |
| `Comparator.naturalOrder()` for the ties | p1 |
| the last digit, `n % 10` | plain use (Day 51) |
| a new list made from another, `new ArrayList<>(list)` | plain use (Day 121) |

---

### Day 142 · `java-s11-l04` · Streams: the pipeline

- **Concept.** A stream sends the values of a list, one at a time, through a row of stages. `list.stream()` is the source. `filter(rule)` lets a value go on only when the rule says yes; `map(f)` sends on `f` of the value instead; `toList()` at the end collects what reaches it into a new list. Each value goes through every stage before the next value starts, and stages run in the order they are written. A stream never changes the list it came from: the answer is the new list that `toList()` gives back.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Lambdas and streams.** New: `stream()`, `filter`, `map`, `toList()`, the pipeline drawn as stages, one value at a time, a lambda with a body of several lines that gives back a value with `return`. Known: `Predicate` and `Function` lambdas (Day 140), `List.of` (Day 121), `length()` (Day 97) and `toUpperCase` (Day 98).
- **Warm-up.** Day 140's item `p2` (`java-s11-l02`: each lambda made by `times(k)` keeps its own k).

**Watch**

Watch 1 · `w1` · Source, filter, map, collect (26 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> nums = List.of(3, 8, 5, 6);
        List<Integer> out = nums.stream()
                .filter(n -> n % 2 == 0)
                .map(n -> n * 10)
                .toList();
        System.out.println(out);
        System.out.println(nums);
    }
}
```

Output:

```text
[80, 60]
[3, 8, 5, 6]
```

Notes:
- line 7, hit 1, event Pipe: "3 is odd: filter drops it. Only now does the next value, 8, start."
- line 8, hit 1, event Pipe: "8 passed the filter and went straight on to map: 8 * 10 is 80."
- line 9, hit 1, event Pipe: "80 reaches toList and goes into the new list. Then 5 starts."
- line 11, hit 1, event Print: "The stream made a new list. nums itself never changed."

Watch 2 · `w2` · The same stages, the other way round (33 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> nums = List.of(3, 8, 5, 6);
        List<Integer> out = nums.stream()
                .map(n -> n * 10)
                .filter(n -> n % 2 == 0)
                .toList();
        System.out.println(out);
    }
}
```

Output:

```text
[30, 80, 50, 60]
```

Notes:
- line 7, hit 1, event Pipe: "Now map comes first: 3 becomes 30 before any filter sees it."
- line 8, hit 1, event Pipe: "filter is given 30, not 3. 30 is even, so it passes."
- line 10, hit 1, event Print: "Every value times 10 is even, so all four pass. Stages run in the order written."

Watch 3 · `w3` · One value at a time, seen in the output (21 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> out = List.of(3, 8, 5).stream()
                .filter(n -> {
                    System.out.println("filter " + n);
                    return n % 2 == 0;
                })
                .map(n -> {
                    System.out.println("map " + n);
                    return n * 10;
                })
                .toList();
        System.out.println(out);
    }
}
```

Output:

```text
filter 3
filter 8
map 8
filter 5
[80]
```

Notes:
- line 6, hit 1, event Call: "A lambda can have a body of several lines. It gives back its value with return."
- line 11, hit 1, event Print: "map 8 comes before filter 5: 8 finishes every stage before 5 starts."
- line 15, hit 1, event Print: "Only 8 passed the filter, so the new list holds one value, 80."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 30 steps. Viz: streamPipeline, stackFrames. Practises: stages run in the order written; `filter` is given what `map` sent on; `toList()` collects what passes.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> out = List.of(4, 7, 10, 3).stream()
                .map(n -> n + 1)
                .filter(n -> n % 2 == 0)
                .toList();
        System.out.println(out);
    }
}
```

Answer: `[8, 4]`.

Wrong answer 1: `[5, 11]`. Why: "map comes first: 4, 7, 10, 3 become 5, 8, 11, 4. filter keeps the even ones of those: 8 and 4." Replay line 7, hit 1, event Pipe.

Wrong answer 2: `[7, 3]`. Why: "The list holds what map sent on, 8 and 4, not the values that went in." Replay line 8, hit 1, event Pipe.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 28 steps. Viz: streamPipeline, stackFrames. Practises: one value goes through every stage before the next starts; lambdas with a body of several lines.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List.of(1, 2, 3).stream()
                .map(n -> {
                    System.out.print("m" + n + " ");
                    return n * 2;
                })
                .filter(n -> {
                    System.out.print("f" + n + " ");
                    return n > 2;
                })
                .toList();
    }
}
```

Answer: `m1 f2 m2 f4 m3 f6`.

Wrong answer 1: `m1 m2 m3 f2 f4 f6`. Why: "1 goes through map and filter before 2 starts, so f2 comes right after m1." Replay line 11, hit 1, event Print.

Wrong answer 2: `m1 f1 m2 f2 m3 f3`. Why: "filter is given what map gave back: 1 * 2 is 2, so it prints f2." Replay line 11, hit 1, event Print.

**Trace table**

`t1` · "One row each time line 9 runs. Write p and cut right after it runs." Rows: each time line 9 runs (`line`) (4 rows, 43 steps). Columns: `p`, `cut`. Given: the first row. Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> prices = List.of(40, 12, 20, 36, 8, 100);
        List<Integer> sale = prices.stream()
                .filter(p -> p >= 20)
                .map(p -> {
                    int cut = p - p / 4;
                    return cut;
                })
                .toList();
        System.out.println(sale);
    }
}
```

| p | cut |
|---|---|
| `40` | `30` |
| `20` | `15` |
| `36` | `27` |
| `100` | `75` |

Column why: `p`: "12 and 8 are below 20, so filter drops them: map never sees them." `cut`: "A quarter comes off: 40 / 4 is 10, so 30. 36 / 4 is 9, so 27."

**Planted bug (Fix)**

Story: "Clean.positive(nums) gives back the numbers above 0, in their order." Viz: streamPipeline, stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Clean {
    static List<Integer> positive(List<Integer> nums) {
        nums.stream().filter(n -> n > 0).toList();
        return nums;
    }
}
```

Fixed: line 5 (`nums.stream().filter(n -> n > 0).toList();`) becomes `List<Integer> out = nums.stream().filter(n -> n > 0).toList();`, and line 6 (`return nums;`) becomes `return out;`.

The fixed code:

```java
import java.util.*;

class Clean {
    static List<Integer> positive(List<Integer> nums) {
        List<Integer> out = nums.stream().filter(n -> n > 0).toList();
        return out;
    }
}
```

bugWhy: "A stream never changes its list; toList makes a new one. Keep the list toList gives back, and give that back."

Tests:
Fix test 1: `Clean.positive([3, -1, 4])`. Driver:

```java
System.out.println(Clean.positive(List.of(3, -1, 4)));
```

Expected: `[3, 4]`.
The planted bug prints `[3, -1, 4]`.

Fix test 2: `Clean.positive([5, 2])`. Driver:

```java
System.out.println(Clean.positive(List.of(5, 2)));
```

Expected: `[5, 2]`.
The planted bug passes this test.

Fix test 3: `Clean.positive([-2, 0, -7])` [edge: nothing above 0]. Driver:

```java
System.out.println(Clean.positive(List.of(-2, 0, -7)));
```

Expected: `[]`.
The planted bug prints `[-2, 0, -7]`.

**From scratch** (`types`). Viz: streamPipeline, stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a class Tags. make is given a list of
words and gives back a new list: each word of
3 letters or more, in capitals, with # before
it: cat becomes #CAT. Shorter words are left out.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Tags.make([cat, ox, tiger, emu])` [example]. Driver:

```java
System.out.println(Tags.make(List.of("cat", "ox", "tiger", "emu")));
```

Expected: `[#CAT, #TIGER, #EMU]`.

Test 2: `Tags.make([])` [edge: an empty list]. Driver:

```java
System.out.println(Tags.make(List.of()));
```

Expected: `[]`.

Test 3: `Tags.make([go, at])` [edge: every word too short]. Driver:

```java
System.out.println(Tags.make(List.of("go", "at")));
```

Expected: `[]`.

Test 4: `Tags.make([Sun, mOOn])`. Driver:

```java
System.out.println(Tags.make(List.of("Sun", "mOOn")));
```

Expected: `[#SUN, #MOON]`.

Test 5: `Tags.make([abc, ab])` [edge: exactly 3 letters]. Driver:

```java
System.out.println(Tags.make(List.of("abc", "ab")));
```

Expected: `[#ABC]`.

Test 6: `Tags.make([zebra])`. Driver:

```java
System.out.println(Tags.make(List.of("zebra")));
```

Expected: `[#ZEBRA]`.

Test 7: `Tags.make([a, hi, sea])` [edge: a word of one letter]. Driver:

```java
System.out.println(Tags.make(List.of("a", "hi", "sea")));
```

Expected: `[#SEA]`.

Reference solution (the largest run is 29 steps):

```java
import java.util.*;

class Tags {
    static List<String> make(List<String> words) {
        return words.stream()
                .filter(w -> w.length() >= 3)
                .map(w -> "#" + w.toUpperCase())
                .toList();
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `more-than-three`: line 6: `>= 3` → `> 3`. Fails tests 1, 4, 5, 7. Why: "Words of exactly 3 letters were left out. 3 letters or more is >= 3."
- `no-hash`: line 7: `"#" + w.toUpperCase()` → `w.toUpperCase()`. Fails tests 1, 4, 5, 6, 7. Why: "The # was missing. map must send on # followed by the word in capitals."
- `no-capitals`: line 7: `w.toUpperCase()` → `w`. Fails tests 1, 4, 5, 6, 7. Why: "The words kept their small letters. toUpperCase gives the word in capitals."
- `keeps-short`: line 6: `.filter(w -> w.length() >= 3)` → `.filter(w -> w.length() >= 0)`. Fails tests 1, 3, 5, 7. Why: "Short words were kept. The filter must drop words of fewer than 3 letters."
- `map-first`: line 6: `.filter(w -> w.length() >= 3)` → `.map(w -> "#" + w.toUpperCase())`; line 7: `.map(w -> "#" + w.toUpperCase())` → `.filter(w -> w.length() >= 3)`. Fails tests 1, 3, 5, 7. Why: "map came first, so the # was counted: #OX has 3 characters and passed. Filter first, then map."

Hint 1: "Make a stream of the words. filter keeps the long enough ones. map makes each into # and its capitals. toList collects them."

Hint 2 (the worked example): "Say the words are cat, ox, tiger. cat has 3 letters, so it passes and becomes #CAT. ox has 2: filter drops it. tiger becomes #TIGER. The new list is #CAT, #TIGER."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `list.stream()` ... `toList()` gives back a new list | p1, the Trace, the Fix |
| `filter` with a rule, before `map` | the Trace, the Fix |
| `map` sends on a new value made from each | p1, p2, the Trace |
| stages run in the order written | p1, p2 |
| a word's length and its capitals, `length()` and `toUpperCase()` | plain use (Days 97 and 98) |

---

### Day 143 · `java-s11-l05` · Order of operations

- **Concept.** More stages: `distinct()` drops a value it has already let through; `sorted()` puts the values in order (or in the order of a comparator it is given), and so must hold all of them before it sends any on; `limit(n)` lets the first n through and then stops the whole stream; `skip(n)` drops the first n. Because each value goes through the stages in the order they are written, the order of the stages changes the answer: `limit(2)` before a `filter` takes the first two values, after it the first two that pass. And once `limit` has its n, the values not yet started never run at all.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Lambdas and streams.** New: `distinct()`, `sorted()` and `sorted(Comparator.reverseOrder())`, the largest first, `limit`, `skip`, a stream that stops early. Known: `stream()`, `filter`, `map`, `toList()`, one value at a time, stages in the order written (Day 142), `Comparator.naturalOrder()` and `reversed()` (Day 141).
- **Warm-up.** Day 142's item `p1` (`java-s11-l04`: `map` before `filter`, so `filter` is given the new values).

**Watch**

Watch 1 · `w1` · No repeats, then in order, either way round (23 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> out = List.of(5, 3, 5, 1, 3).stream()
                .distinct()
                .sorted()
                .toList();
        System.out.println(out);
        List<Integer> down = List.of(5, 1, 3).stream()
                .sorted(Comparator.reverseOrder())
                .toList();
        System.out.println(down);
    }
}
```

Output:

```text
[1, 3, 5]
[5, 3, 1]
```

Notes:
- line 6, hit 3, event Pipe: "5 again: distinct has already let a 5 through, so it drops this one."
- line 7, hit 1, event Pipe: "sorted holds 5. It cannot send anything on before it has seen every value."
- line 8, hit 1, event Pipe: "All are in, so sorted sends them on, smallest first: 1 reaches toList."
- line 13, hit 1, event Print: "Given Comparator.reverseOrder(), sorted sends the largest first."

Watch 2 · `w2` · Only the first two: `limit` (17 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> out = List.of(5, 3, 5, 1, 3).stream()
                .distinct()
                .sorted()
                .limit(2)
                .toList();
        System.out.println(out);
    }
}
```

Output:

```text
[1, 3]
```

Notes:
- line 8, hit 1, event Pipe: "limit(2) lets the first two values that reach it through: 1, then 3."
- line 8, hit 3, event Pipe: "limit has its two, so the stream stops. 5 is never sent on."
- line 10, hit 1, event Print: "The two smallest different values."

Watch 3 · `w3` · Stopping early: the rest never run (21 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> out = List.of(4, 9, 6, 8, 2).stream()
                .filter(n -> {
                    System.out.println("check " + n);
                    return n % 2 == 0;
                })
                .limit(2)
                .toList();
        System.out.println(out);
    }
}
```

Output:

```text
check 4
check 9
check 6
[4, 6]
```

Notes:
- line 10, hit 2, event Pipe: "6 is the second even value to reach limit. That is all limit wants."
- line 10, hit 3, event Pipe: "The stream stops at once: 8 and 2 are never even checked."
- line 12, hit 1, event Print: "Only three checks were printed, for five values."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`; 16 steps. Viz: streamPipeline, stackFrames. Practises: `distinct`, then `skip`, then `limit`, each on what the stage before sent on.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> out = List.of(4, 1, 4, 6, 1, 8).stream()
                .distinct()
                .skip(1)
                .limit(2)
                .toList();
        System.out.println(out);
    }
}
```

Answer: `[1, 6]`.

Wrong answer 1: `[1, 4]`. Why: "distinct comes first and drops the second 4. What reaches skip is 4, 1, 6, 8: skip drops 4." Replay line 6, hit 3, event Pipe.

Wrong answer 2: `[4, 1]`. Why: "skip(1) drops the first value to reach it, 4. limit then takes the next two: 1 and 6." Replay line 7, hit 1, event Pipe.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 11 steps. Viz: streamPipeline, stackFrames. Practises: `limit` before `sorted` takes the first values, not the smallest; the order of the stages.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> out = List.of(8, 3, 9, 1).stream()
                .limit(2)
                .sorted()
                .toList();
        System.out.println(out);
    }
}
```

Answer: `[3, 8]`.

Wrong answer 1: `[1, 3]`. Why: "limit comes first: only 8 and 3 go on. sorted puts just those two in order." Replay line 6, hit 3, event Pipe.

Wrong answer 2: `[8, 3]`. Why: "sorted still runs after limit: it puts 8 and 3 in order, 3 first." Replay line 8, hit 1, event Pipe.

**Trace table**

`t1` · "One row each time line 9 runs. Write n and half right after it runs." Rows: each time line 9 runs (`line`) (4 rows, 38 steps). Columns: `n`, `half`. Given: the first row. Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> out = List.of(14, 30, 9, 22, 5).stream()
                .sorted(Comparator.reverseOrder())
                .map(n -> {
                    System.out.println("map " + n);
                    int half = n / 2;
                    return half;
                })
                .limit(4)
                .toList();
        System.out.println(out);
    }
}
```

| n | half |
|---|---|
| `30` | `15` |
| `22` | `11` |
| `14` | `7` |
| `9` | `4` |

Column why: `n`: "reverseOrder sends the largest first: 30, 22, 14, 9. 5 never reaches map: limit already had 4." `half`: "n / 2 drops what is left over: 9 / 2 is 4."

**Planted bug (Fix)**

Story: "Evens.firstTwo(nums) gives back the first two even numbers of the list, or fewer if it has fewer." Viz: streamPipeline, stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Evens {
    static List<Integer> firstTwo(List<Integer> nums) {
        return nums.stream()
                .limit(2)
                .filter(n -> n % 2 == 0)
                .toList();
    }
}
```

Fixed: line 6 (`.limit(2)`) becomes `.filter(n -> n % 2 == 0)`, and line 7 (`.filter(n -> n % 2 == 0)`) becomes `.limit(2)`.

The fixed code:

```java
import java.util.*;

class Evens {
    static List<Integer> firstTwo(List<Integer> nums) {
        return nums.stream()
                .filter(n -> n % 2 == 0)
                .limit(2)
                .toList();
    }
}
```

bugWhy: "limit came first, so only the first two numbers were looked at. Filter first, then take two of those that pass."

Tests:
Fix test 1: `Evens.firstTwo([3, 4, 6, 8])`. Driver:

```java
System.out.println(Evens.firstTwo(List.of(3, 4, 6, 8)));
```

Expected: `[4, 6]`.
The planted bug prints `[4]`.

Fix test 2: `Evens.firstTwo([2, 4, 7])`. Driver:

```java
System.out.println(Evens.firstTwo(List.of(2, 4, 7)));
```

Expected: `[2, 4]`.
The planted bug passes this test.

Fix test 3: `Evens.firstTwo([1, 3, 5, 10])` [edge: only one even number]. Driver:

```java
System.out.println(Evens.firstTwo(List.of(1, 3, 5, 10)));
```

Expected: `[10]`.
The planted bug prints `[]`.

**From scratch** (`types`). Viz: streamPipeline, stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a class Board. top is given a list of
scores and a number k. It gives back the k
highest different scores, highest first, or
all of them if there are fewer than k.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Board.top([50, 80, 70, 80, 60], 3)` [example]. Driver:

```java
System.out.println(Board.top(List.of(50, 80, 70, 80, 60), 3));
```

Expected: `[80, 70, 60]`.

Test 2: `Board.top([10, 20], 5)` [edge: fewer than k scores]. Driver:

```java
System.out.println(Board.top(List.of(10, 20), 5));
```

Expected: `[20, 10]`.

Test 3: `Board.top([], 2)` [edge: no scores]. Driver:

```java
System.out.println(Board.top(List.of(), 2));
```

Expected: `[]`.

Test 4: `Board.top([7, 7, 7], 2)` [edge: every score the same]. Driver:

```java
System.out.println(Board.top(List.of(7, 7, 7), 2));
```

Expected: `[7]`.

Test 5: `Board.top([3, 9, 1], 0)` [edge: k is 0]. Driver:

```java
System.out.println(Board.top(List.of(3, 9, 1), 0));
```

Expected: `[]`.

Test 6: `Board.top([40, 90, 40, 10], 1)`. Driver:

```java
System.out.println(Board.top(List.of(40, 90, 40, 10), 1));
```

Expected: `[90]`.

Reference solution (the largest run is 21 steps):

```java
import java.util.*;

class Board {
    static List<Integer> top(List<Integer> scores, int k) {
        return scores.stream()
                .distinct()
                .sorted(Comparator.reverseOrder())
                .limit(k)
                .toList();
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `no-distinct`: line 6: `.distinct()` removed. Fails tests 1, 4. Why: "80 came twice. distinct drops a score already let through, so each score counts once."
- `lowest-first`: line 7: `.sorted(Comparator.reverseOrder())` → `.sorted()`. Fails tests 1, 2, 6. Why: "The lowest scores came first. reverseOrder sends the highest first."
- `limit-first`: line 6: `.distinct()` → `.limit(k)`; line 8: `.limit(k)` → `.distinct()`. Fails tests 1, 6. Why: "limit came first, so only the first k scores were looked at, not the highest."
- `not-sorted`: line 7: `.sorted(Comparator.reverseOrder())` removed. Fails tests 1, 2, 6. Why: "The scores kept the list's order. Sort them, highest first, before taking k."
- `one-more`: line 8: `.limit(k)` → `.limit(k + 1)`. Fails tests 1, 5, 6. Why: "One score too many came back. limit(k) lets exactly k through."

Hint 1: "Use a stream: drop repeated scores, sort them highest first, then let only the first k through."

Hint 2 (the worked example): "Say the scores are 50, 80, 70, 80, 60 and k is 3. The different ones are 50, 80, 70, 60. Highest first: 80, 70, 60, 50. Keep the first 3: 80, 70, 60."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `distinct()` drops a value already let through | p1 |
| `sorted(Comparator.reverseOrder())`, the largest first | the Trace |
| `limit(n)` lets only the first n through | p1, p2, the Trace, the Fix |
| the order of the stages changes the answer | p1, p2, the Fix |
| `stream()` ... `toList()` | p1, p2, the Trace, the Fix (and Day 142) |

---

### Day 144 · `java-s11-l06` · Down to one value

- **Concept.** Some last stages give back one value instead of a list. `reduce(start, (a, b) -> ...)` starts from `start` and folds each value in: `a` is the answer so far, `b` the next value, and what the lambda gives back is the new answer so far; an empty stream gives back `start`. `count()` says how many values reached it (as a `long`). `mapToInt(n -> n)` makes a stream of `int`, which has `sum()`. `anyMatch(rule)` asks whether any value passes, and stops at the first that does.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Lambdas and streams.** New: `reduce` with a start value, a lambda of two values in a stream, `count()`, `mapToInt` and `sum()`, `max(Integer::compare).get()` (Watch only), `anyMatch` and its early stop. Known: the pipeline, one value at a time, stopping early (Days 142 and 143), the ternary operator (Day 11), a running total in a loop (Day 14).
- **Warm-up.** Day 143's item `p2` (`java-s11-l05`: `limit` before `sorted` takes the first values, not the smallest).

**Watch**

Watch 1 · `w1` · Folding a list into one value: `reduce` (16 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        int total = List.of(4, 7, 2, 9).stream()
                .reduce(0, (a, b) -> a + b);
        System.out.println(total);
    }
}
```

Output:

```text
22
```

Notes:
- line 6, hit 1, event Call: "reduce starts from 0. a is the answer so far, 0; b is the first value, 4."
- line 6, hit 2, event Call: "The lambda gave back 4, so now a is 4 and b is 7."
- line 7, hit 1, event Print: "0 + 4 + 7 + 2 + 9: the same running total a loop would make."

Watch 2 · `w2` · Ready-made answers: `sum` and `count` (36 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> nums = List.of(4, 7, 2, 9);
        int sum = nums.stream().mapToInt(n -> n).sum();
        long big = nums.stream().filter(n -> n > 5).count();
        System.out.println(sum + " " + big);
    }
}
```

Output:

```text
22 2
```

Notes:
- line 6, hit 1, event Declare: "mapToInt makes a stream of int values, which has sum: the total, 22."
- line 7, hit 1, event Declare: "count says how many values reached it: 7 and 9. It gives back a long."
- line 8, hit 1, event Print: "Two answers, and no loop and no counter written."

Watch 3 · `w3` · The largest, and is there any? (19 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> nums = List.of(4, 7, 2, 9);
        int top = nums.stream().max(Integer::compare).get();
        boolean any = nums.stream().anyMatch(n -> {
            System.out.println("test " + n);
            return n > 5;
        });
        System.out.println(top + " " + any);
    }
}
```

Output:

```text
test 4
test 7
9 true
```

Notes:
- line 6, hit 1, event Declare: "max gives back a box that holds the largest; get takes it out. Day 146 is about the box."
- line 7, hit 3, event Pipe: "7 > 5: anyMatch has its answer, true, so it stops. 2 and 9 are never tested."
- line 11, hit 1, event Print: "Only two tests ran, for four values."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 15 steps. Viz: streamPipeline, stackFrames. Practises: `reduce` from a start value with a lambda of two values; an empty stream gives back the start value.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> none = new ArrayList<>();
        int a = List.of(4, 1, 3).stream().reduce(1, (p, q) -> p * q);
        int b = none.stream().reduce(1, (p, q) -> p * q);
        System.out.println(a + " " + b);
    }
}
```

Answer: `12 1`.

Wrong answer 1: `12 0`. Why: "With no values, the lambda never runs, and reduce gives back where it started: 1." Replay line 7, hit 1, event Declare.

Wrong answer 2: `9 1`. Why: "The lambda multiplies: 1 * 4 is 4, 4 * 1 is 4, 4 * 3 is 12." Replay line 6, hit 3, event Call.

`p2` · "How many times does the lambda run?" Asks how many steps match line 6, event Call; input `text`, review `w3`; 14 steps. Viz: streamPipeline, stackFrames. Practises: `anyMatch` stops at the first value that passes.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        boolean even = List.of(3, 5, 8, 10, 1).stream()
                .anyMatch(n -> n % 2 == 0);
        System.out.println(even);
    }
}
```

Answer: `3`.

Wrong answer 1: `5`. Why: "anyMatch stops at the first yes: 8 is even, so 10 and 1 are never tested." Replay line 6, hit 3, event Call.

Wrong answer 2: `2`. Why: "3 and 5 are odd, so the lambda runs a third time, for 8, before anyMatch has its yes." Replay line 6, hit 3, event Call.

**Trace table**

`t1` · "One row each time line 7 runs. Write a, b and keep right after it runs." Rows: each time line 7 runs (`line`) (5 rows, 24 steps). Columns: `a`, `b`, `keep`. Given: the first row. Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        int best = List.of(14, 22, 9, 22, 17).stream()
                .reduce(0, (a, b) -> {
                    int keep = b > a ? b : a;
                    return keep;
                });
        System.out.println(best);
    }
}
```

| a | b | keep |
|---|---|---|
| `0` | `14` | `14` |
| `14` | `22` | `22` |
| `22` | `9` | `22` |
| `22` | `22` | `22` |
| `22` | `17` | `22` |

Column why: `a`: "a is what the lambda gave back last time: the start, 0, then the larger so far." `b`: "b is the next value of the list: 14, 22, 9, 22, then 17." `keep`: "b is kept only when it is larger than a. 22 is not larger than 22, so a stays."

**Planted bug (Fix)**

Story: "Calc.product(nums) multiplies all the numbers of a list together. An empty list gives 1." Viz: streamPipeline, stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Calc {
    static int product(List<Integer> nums) {
        return nums.stream().reduce(0, (a, b) -> a * b);
    }
}
```

Fixed: line 5 (`return nums.stream().reduce(0, (a, b) -> a * b);`) becomes `return nums.stream().reduce(1, (a, b) -> a * b);`.

The fixed code:

```java
import java.util.*;

class Calc {
    static int product(List<Integer> nums) {
        return nums.stream().reduce(1, (a, b) -> a * b);
    }
}
```

bugWhy: "reduce started from 0, and 0 times anything is 0. A product must start from 1."

Tests:
Fix test 1: `Calc.product([2, 3, 4])`. Driver:

```java
System.out.println(Calc.product(List.of(2, 3, 4)));
```

Expected: `24`.
The planted bug prints `0`.

Fix test 2: `Calc.product([0, 7])`. Driver:

```java
System.out.println(Calc.product(List.of(0, 7)));
```

Expected: `0`.
The planted bug passes this test.

Fix test 3: `Calc.product([])` [edge: an empty list]. Driver:

```java
System.out.println(Calc.product(List.of()));
```

Expected: `1`.
The planted bug prints `0`.

**From scratch** (`types`). Viz: streamPipeline, stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a class Pick. longest is given a list of
words and gives back the longest, the first of
them on a tie, or "" if the list is empty.
Use reduce.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Pick.longest([fig, melon, kiwi, grape])` [example]. Driver:

```java
System.out.println("[" + Pick.longest(List.of("fig", "melon", "kiwi", "grape")) + "]");
```

Expected: `[melon]`.

Test 2: `Pick.longest([])` [edge: an empty list]. Driver:

```java
System.out.println("[" + Pick.longest(List.of()) + "]");
```

Expected: `[]`.

Test 3: `Pick.longest([a])` [edge: one word]. Driver:

```java
System.out.println("[" + Pick.longest(List.of("a")) + "]");
```

Expected: `[a]`.

Test 4: `Pick.longest([ab, cd, ef])` [edge: every word the same length]. Driver:

```java
System.out.println("[" + Pick.longest(List.of("ab", "cd", "ef")) + "]");
```

Expected: `[ab]`.

Test 5: `Pick.longest([hi, hello, hey])`. Driver:

```java
System.out.println("[" + Pick.longest(List.of("hi", "hello", "hey")) + "]");
```

Expected: `[hello]`.

Test 6: `Pick.longest([one, three, seven])`. Driver:

```java
System.out.println("[" + Pick.longest(List.of("one", "three", "seven")) + "]");
```

Expected: `[three]`.

Reference solution (the largest run is 17 steps):

```java
import java.util.*;

class Pick {
    static String longest(List<String> words) {
        return words.stream()
                .reduce("", (a, b) -> b.length() > a.length() ? b : a);
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `last-on-tie`: line 6: `b.length() > a.length()` → `b.length() >= a.length()`. Fails tests 1, 4, 6. Why: "On a tie the later word won. Keep the new word only when it is longer, not as long."
- `shortest`: line 6: `b.length() > a.length()` → `b.length() < a.length()`. Fails tests 1, 3, 4, 5, 6. Why: "No word is shorter than the empty start, so "" always came back. Keep the longer one."
- `compares-text`: line 6: `b.length() > a.length()` → `b.compareTo(a) > 0`. Fails tests 4, 5. Why: "compareTo puts words in A to Z order. Compare their lengths instead."
- `last-word`: line 6: `? b : a` → `? b : b`. Fails tests 1, 4, 5, 6. Why: "The lambda always gave back b, so the last word came back. Give back a when b is not longer."

Hint 1: "reduce from the empty word. The lambda is given the longest so far and the next word, and gives back the one to keep."

Hint 2 (the worked example): "Say the words are fig, melon, kiwi, grape. Start from the empty word. fig is longer: keep fig. melon is longer: keep melon. kiwi is not. grape has 5 letters, as melon has: keep melon."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `reduce(start, (a, b) -> ...)`: a is the answer so far | p1, the Trace, the Fix |
| an empty stream gives back the start value | p1, the Fix (test 3) |
| the lambda gives back one of the two, `? b : a`, and keeps a on a tie | the Trace |
| a word's length, `length()` | plain use (Day 97) |

---

### Day 145 · `java-s11-l07` · Collectors

- **Concept.** `collect(...)` is the last stage that gathers the values into something, and a `Collector` says what. `Collectors.toList()` makes a list (as `toList()` does); `Collectors.joining(", ")` makes one text with `", "` between the values; `Collectors.groupingBy(key)` makes a map from each key to the list of values that gave that key; `groupingBy(key, Collectors.counting())` makes a map from each key to how many values gave it. The `Collectors` live in `java.util.stream`, so the file starts with `import java.util.stream.*;` as well.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Lambdas and streams.** New: `collect`, `Collectors.toList`, `Collectors.joining`, `Collectors.groupingBy` with a key lambda or a method reference, `Collectors.counting`, `import java.util.stream.*;`. Known: the pipeline, `filter`, `map`, `sorted` (Days 142 and 143), a map from a key to a count (Days 125 and 131), `Long` values (Day 144's `count`).
- **Warm-up.** `java-s09-l11` item `p1` (Day 131: a `TreeMap`; a key put a second time is still one key).

**Watch**

Watch 1 · `w1` · Collect into a list, or into one text (22 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;
import java.util.stream.*;

public class Main {
    public static void main(String[] args) {
        List<String> w = List.of("ant", "bee", "cat");
        List<String> big = w.stream()
                .map(s -> s.toUpperCase())
                .collect(Collectors.toList());
        String line = w.stream().collect(Collectors.joining(", "));
        System.out.println(big);
        System.out.println(line);
    }
}
```

Output:

```text
[ANT, BEE, CAT]
ant, bee, cat
```

Notes:
- line 9, hit 1, event Pipe: "collect is given a Collector that says what to gather into. toList makes a list."
- line 10, hit 1, event Declare: "joining makes one text, with a comma and a space only between the values."
- line 12, hit 1, event Print: "A text, not a list: no brackets around it."

Watch 2 · `w2` · Groups by a key: `groupingBy` (22 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;
import java.util.stream.*;

public class Main {
    public static void main(String[] args) {
        Map<Integer, List<Integer>> g = List.of(5, 12, 7, 15, 3, 8).stream()
                .collect(Collectors.groupingBy(n -> n % 3));
        System.out.println(g);
    }
}
```

Output:

```text
{0=[12, 15, 3], 1=[7], 2=[5, 8]}
```

Notes:
- line 7, hit 1, event Return: "The key lambda gives 5 % 3, 2. So 5 goes into the list for key 2."
- line 7, hit 2, event Return: "12 % 3 is 0: a new key, 0, with a list of its own."
- line 8, hit 1, event Print: "Each key with the list of values that gave it, in the order they came."

Watch 3 · `w3` · Not the values, only how many: `counting` (22 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;
import java.util.stream.*;

public class Main {
    public static void main(String[] args) {
        Map<Integer, Long> c = List.of(5, 12, 7, 15, 3, 8).stream()
                .collect(Collectors.groupingBy(n -> n % 3,
                        Collectors.counting()));
        System.out.println(c);
    }
}
```

Output:

```text
{0=3, 1=1, 2=2}
```

Notes:
- line 7, hit 1, event Pipe: "The same keys, but counting keeps only how many values gave each key."
- line 9, hit 1, event Print: "Three numbers leave 0 over, one leaves 1, two leave 2. The counts are Longs."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 19 steps. Viz: streamPipeline, stackFrames. Practises: `sorted`, then `map`, then `joining`, which puts its text only between values.

```java
import java.util.*;
import java.util.stream.*;

public class Main {
    public static void main(String[] args) {
        String s = List.of(3, 1, 2).stream()
                .sorted()
                .map(n -> "#" + n)
                .collect(Collectors.joining(", "));
        System.out.println(s);
    }
}
```

Answer: `#1, #2, #3`.

Wrong answer 1: `[#1, #2, #3]`. Why: "joining makes one text, not a list, so there are no brackets." Replay line 10, hit 1, event Print.

Wrong answer 2: `#3, #1, #2`. Why: "sorted comes before map, so the values reach joining smallest first." Replay line 8, hit 1, event Pipe.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 9 steps. Viz: streamPipeline, stackFrames. Practises: `groupingBy` with a method reference as the key; each group keeps the order its values came in.

```java
import java.util.*;
import java.util.stream.*;

public class Main {
    public static void main(String[] args) {
        List<String> w = List.of("ox", "cat", "be", "dog");
        Map<Integer, List<String>> g = w.stream()
                .collect(Collectors.groupingBy(String::length));
        System.out.println(g);
    }
}
```

Answer: `{2=[ox, be], 3=[cat, dog]}`.

Wrong answer 1: `{2=2, 3=2}`. Why: "Without counting, each key holds the list of the words that gave it." Replay line 9, hit 1, event Print.

Wrong answer 2: `{2=[be, ox], 3=[cat, dog]}`. Why: "A group keeps the order the words came in: ox came before be." Replay line 8, hit 3, event Pipe.

**Trace table**

`t1` · "One row each time line 8 runs. Write n and key right after it runs." Rows: each time line 8 runs (`line`) (5 rows, 24 steps). Columns: `n`, `key`. Given: the first row. Viz: streamPipeline, stackFrames.

```java
import java.util.*;
import java.util.stream.*;

public class Main {
    public static void main(String[] args) {
        Map<Integer, Long> m = List.of(14, 25, 7, 30, 21).stream()
                .collect(Collectors.groupingBy(n -> {
                    int key = n / 10;
                    return key;
                }, Collectors.counting()));
        System.out.println(m);
    }
}
```

| n | key |
|---|---|
| `14` | `1` |
| `25` | `2` |
| `7` | `0` |
| `30` | `3` |
| `21` | `2` |

Column why: `n`: "n is the value the key lambda is given: 14, 25, 7, 30, then 21." `key`: "n / 10 is the tens: 7 / 10 is 0. 25 and 21 give the same key, so key 2 counts 2."

**Planted bug (Fix)**

Story: "Votes.count(votes) counts each answer, however it was written: yes, Yes and YES are the same vote." Viz: streamPipeline, stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;
import java.util.stream.*;

class Votes {
    static Map<String, Long> count(List<String> votes) {
        return votes.stream()
                .collect(Collectors.groupingBy(v -> v,
                        Collectors.counting()));
    }
}
```

Fixed: line 7 (`.collect(Collectors.groupingBy(v -> v,`) becomes `.collect(Collectors.groupingBy(v -> v.toLowerCase(),`.

The fixed code:

```java
import java.util.*;
import java.util.stream.*;

class Votes {
    static Map<String, Long> count(List<String> votes) {
        return votes.stream()
                .collect(Collectors.groupingBy(v -> v.toLowerCase(),
                        Collectors.counting()));
    }
}
```

bugWhy: "The key was the vote as written, so YES and yes were two keys. Make the key the vote in small letters."

Tests:
Fix test 1: `yes, No, YES, no, yes`. Driver:

```java
Map<String, Long> m = Votes.count(List.of("yes", "No", "YES", "no", "yes"));
System.out.println(m.get("yes") + " " + m.get("no"));
```

Expected: `3 2`.
The planted bug prints `2 1`.

Fix test 2: `yes, no, no`. Driver:

```java
Map<String, Long> m = Votes.count(List.of("yes", "no", "no"));
System.out.println(m.get("yes") + " " + m.get("no"));
```

Expected: `1 2`.
The planted bug passes this test.

Fix test 3: `MAYBE` [edge: a vote only in capitals]. Driver:

```java
Map<String, Long> m = Votes.count(List.of("MAYBE"));
System.out.println(m.get("maybe") + " " + m.size());
```

Expected: `1 1`.
The planted bug prints `null 1`.

**From scratch** (`types`). Viz: streamPipeline, stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a class Bands. count is given marks
and gives back a map: band to how many marks
of 40 or more are in it. The band of a mark
is its tens: 47 is in band 4, 100 in band 10.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Bands.count([45, 72, 38, 49, 100])` [example]. Driver:

```java
System.out.println(Bands.count(List.of(45, 72, 38, 49, 100)));
```

Expected: `{4=2, 7=1, 10=1}`.

Test 2: `Bands.count([])` [edge: no marks]. Driver:

```java
System.out.println(Bands.count(List.of()));
```

Expected: `{}`.

Test 3: `Bands.count([12, 39])` [edge: every mark below 40]. Driver:

```java
System.out.println(Bands.count(List.of(12, 39)));
```

Expected: `{}`.

Test 4: `Bands.count([40, 49, 50])` [edge: 40 and 49, the ends of a band]. Driver:

```java
System.out.println(Bands.count(List.of(40, 49, 50)));
```

Expected: `{4=2, 5=1}`.

Test 5: `Bands.count([99, 91, 60, 65, 68])`. Driver:

```java
System.out.println(Bands.count(List.of(99, 91, 60, 65, 68)));
```

Expected: `{6=3, 9=2}`.

Test 6: `Bands.count([100, 100])`. Driver:

```java
System.out.println(Bands.count(List.of(100, 100)));
```

Expected: `{10=2}`.

Reference solution (the largest run is 35 steps):

```java
import java.util.*;
import java.util.stream.*;

class Bands {
    static Map<Integer, Long> count(List<Integer> marks) {
        return marks.stream()
                .filter(m -> m >= 40)
                .collect(Collectors.groupingBy(m -> m / 10,
                        Collectors.counting()));
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `above-forty`: line 7: `m >= 40` → `m > 40`. Fails test 4. Why: "A mark of exactly 40 was left out. 40 or more is >= 40."
- `units`: line 8: `m / 10` → `m % 10`. Fails tests 1, 4, 5, 6. Why: "m % 10 is the last digit. The band is the tens: m / 10."
- `no-filter`: line 7: `.filter(m -> m >= 40)` removed. Fails tests 1, 3. Why: "Marks below 40 were counted too. Filter them out before grouping."
- `times-ten`: line 8: `m / 10` → `m / 10 * 10`. Fails tests 1, 4, 5, 6. Why: "The key became 40, not 4. The band is m / 10 alone."

Hint 1: "Use a stream: filter keeps marks of 40 or more. collect with groupingBy, the band as the key, and counting."

Hint 2 (the worked example): "Say the marks are 45, 72, 38, 49. 38 is below 40: leave it out. 45 and 49 have 4 tens: band 4 counts 2. 72 is band 7: 1. The map is 4=2, 7=1."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `collect(Collectors.groupingBy(key, ...))` makes a map from each key | p2, the Trace, the Fix |
| `Collectors.counting()`: how many gave each key, as a `Long` | the Trace, the Fix |
| the key is a lambda of the value | the Trace (`n / 10`), the Fix |
| `filter` before the last stage | plain use (Day 142) |
| the tens of a number, `n / 10` | the Trace; plain use (Day 51) |

---

### Day 146 · `java-s11-l08` · Optional

- **Concept.** Some answers may not exist: the first long name of a list that has none, the largest value of an empty list. For those, Java gives back an `Optional`: a box that holds one value or is empty. `isPresent()` says whether it holds one; `orElse(x)` gives back the value, or x when the box is empty; `get()` gives back the value but stops the program with a `NoSuchElementException` when the box is empty; `map(f)` gives back a box holding `f` of the value, and an empty box stays empty without running `f`. `findFirst()` and `max(...)` at the end of a stream give back an `Optional`.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Lambdas and streams.** New: `Optional.of`, `Optional.empty()`, `isPresent`, `get`, `orElse`, `map` on an `Optional`, `findFirst()`, a printed box (`Optional[Cy]`, `Optional.empty`), `NoSuchElementException`. Known: `max(Integer::compare).get()` (Day 144's Watch 3), `filter` (Day 142), a lambda that reads a variable of its method (Day 140), `contains` (Day 99).
- **Warm-up.** Day 144's item `p1` (`java-s11-l06`: `reduce` of an empty list gives back the start value).

**Watch**

Watch 1 · `w1` · A box that holds a value, or not (6 steps). Viz: stackFrames, heapGraph(showStrings).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Optional<String> a = Optional.of("tea");
        Optional<String> b = Optional.empty();
        System.out.println(a.isPresent() + " " + b.isPresent());
        System.out.println(a.get() + " " + b.orElse("none"));
    }
}
```

Output:

```text
true false
tea none
```

Notes:
- line 5, hit 1, event Declare: "a is a box holding tea. b is an empty box: there is nothing in it."
- line 7, hit 1, event Print: "isPresent asks whether the box holds a value."
- line 8, hit 1, event Print: "get takes the value out. orElse gives back the value, or none for an empty box."

Watch 2 · `w2` · `findFirst` may find nothing (26 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> names = List.of("Ann", "Bob", "Cy");
        Optional<String> b = names.stream()
                .filter(s -> s.length() == 2)
                .findFirst();
        Optional<String> z = names.stream()
                .filter(s -> s.length() > 3)
                .findFirst();
        System.out.println(b + " " + z);
        System.out.println(b.orElse("nobody") + " " + z.orElse("nobody"));
    }
}
```

Output:

```text
Optional[Cy] Optional.empty
Cy nobody
```

Notes:
- line 6, hit 1, event Declare: "findFirst gives back a box: Cy, the first name of 2 letters."
- line 9, hit 1, event Declare: "No name is longer than 3 letters, so this box is empty."
- line 12, hit 1, event Print: "Printing a box shows Optional[...] or Optional.empty."

Watch 3 · `w3` · `map` on a box, and `get` on an empty one (9 steps; `ends`: `crash:NoSuchElementException`). Viz: stackFrames, exceptionUnwind.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Optional<Integer> a = Optional.of(7);
        Optional<Integer> e = Optional.empty();
        System.out.println(a.map(n -> n * 2).orElse(0));
        System.out.println(e.map(n -> n * 2).orElse(0));
        System.out.println(e.get());
    }
}
```

Output:

```text
14
0
```

Notes:
- line 7, hit 1, event Call: "map runs the lambda on the value in the box, 7, and gives back a box holding 14."
- line 8, hit 1, event Print: "e is empty, so map never ran its lambda. orElse gave back 0."
- line 9, hit 1, event Throw: "get on an empty box stops the program: No value present. orElse is the safe way."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 9 steps. Viz: streamPipeline, stackFrames. Practises: `max` gives back a box; a printed box; `orElse` on an empty box.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> none = new ArrayList<>();
        Optional<Integer> a = List.of(3, 11, 8).stream().max(Integer::compare);
        Optional<Integer> b = none.stream().max(Integer::compare);
        System.out.println(a + " " + b.orElse(-1));
    }
}
```

Answer: `Optional[11] -1`.

Wrong answer 1: `11 -1`. Why: "a is the box itself, so printing it shows Optional[11]. Only orElse or get takes the value out." Replay line 6, hit 1, event Declare.

Wrong answer 2: `Optional[11] Optional.empty`. Why: "b is empty, so b.orElse(-1) gives back -1, not the box." Replay line 7, hit 1, event Declare.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 9 steps. Viz: stackFrames. Practises: `map` on a box that holds a value and on an empty box; `orElse` after `map`.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Optional<String> a = Optional.of("kiwi");
        Optional<String> b = Optional.empty();
        int x = a.map(s -> s.length()).orElse(0);
        int y = b.map(s -> s.length()).orElse(0);
        System.out.println(x + " " + y);
    }
}
```

Answer: `4 0`.

Wrong answer 1: `kiwi 0`. Why: "map changes what is in the box: kiwi becomes its length, 4." Replay line 7, hit 1, event Return.

Wrong answer 2: `4 4`. Why: "b is empty: map does not run, the box stays empty, and orElse gives back 0." Replay line 8, hit 1, event Declare.

**Trace table**

`t1` · "One row each time line 11 runs. Write len and r right after it runs." Rows: each time line 11 runs (`line`) (5 rows, 72 steps). Columns: `len`, `r`. Given: the first row. Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> w = List.of("ox", "cat", "goat", "bee");
        for (int len : List.of(1, 2, 3, 4, 5)) {
            String r = w.stream()
                    .filter(s -> s.length() == len)
                    .findFirst()
                    .orElse("-");
            System.out.println(len + " " + r);
        }
    }
}
```

| len | r |
|---|---|
| `1` | `-` |
| `2` | `ox` |
| `3` | `cat` |
| `4` | `goat` |
| `5` | `-` |

Column why: `len`: "len is the length of this round, 1 to 5. The lambda reads it; each round has a new len." `r`: "The first word of that length. No word has 1 or 5 letters: the box is empty, so orElse gives -."

**Planted bug (Fix)**

Story: "Shelf.find(titles, word) gives back the first title that contains the word, or none if no title does." Viz: streamPipeline, stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Shelf {
    static String find(List<String> titles, String word) {
        return titles.stream()
                .filter(t -> t.contains(word))
                .findFirst()
                .get();
    }
}
```

Fixed: line 8 (`.get();`) becomes `.orElse("none");`.

The fixed code:

```java
import java.util.*;

class Shelf {
    static String find(List<String> titles, String word) {
        return titles.stream()
                .filter(t -> t.contains(word))
                .findFirst()
                .orElse("none");
    }
}
```

bugWhy: "get stops the program when the box is empty. orElse gives back what it is given instead: none."

Tests:
Fix test 1: `Shelf.find([Big Sea, Red Sky, Sea Air], "Sea")`. Driver:

```java
System.out.println(Shelf.find(List.of("Big Sea", "Red Sky", "Sea Air"), "Sea"));
```

Expected: `Big Sea`.
The planted bug passes this test.

Fix test 2: `Shelf.find([Big Sea, Red Sky, Sea Air], "Moon")` [edge: no title contains it]. Driver:

```java
System.out.println(Shelf.find(List.of("Big Sea", "Red Sky", "Sea Air"), "Moon"));
```

Expected: `none`.
The planted bug stops with `NoSuchElementException`.

Fix test 3: `Shelf.find([], "Sea")` [edge: no titles]. Driver:

```java
System.out.println(Shelf.find(List.of(), "Sea"));
```

Expected: `none`.
The planted bug stops with `NoSuchElementException`.

**From scratch** (`types`). Viz: streamPipeline, stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a class Scores. best is given a list of
scores and gives back best and the highest
score, as in best 92, or no scores if the list
is empty.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Scores.best([70, 92, 85])` [example]. Driver:

```java
System.out.println(Scores.best(List.of(70, 92, 85)));
```

Expected: `best 92`.

Test 2: `Scores.best([])` [edge: an empty list]. Driver:

```java
System.out.println(Scores.best(List.of()));
```

Expected: `no scores`.

Test 3: `Scores.best([50])` [edge: one score]. Driver:

```java
System.out.println(Scores.best(List.of(50)));
```

Expected: `best 50`.

Test 4: `Scores.best([8, 8])` [edge: two equal scores]. Driver:

```java
System.out.println(Scores.best(List.of(8, 8)));
```

Expected: `best 8`.

Test 5: `Scores.best([-3, -9])`. Driver:

```java
System.out.println(Scores.best(List.of(-3, -9)));
```

Expected: `best -3`.

Test 6: `Scores.best([0, 100, 99])`. Driver:

```java
System.out.println(Scores.best(List.of(0, 100, 99)));
```

Expected: `best 100`.

Reference solution (the largest run is 10 steps):

```java
import java.util.*;

class Scores {
    static String best(List<Integer> scores) {
        return scores.stream()
                .max(Integer::compare)
                .map(s -> "best " + s)
                .orElse("no scores");
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `lowest`: line 6: `.max(Integer::compare)` → `.min(Integer::compare)`. Fails tests 1, 5, 6. Why: "min gives the lowest score. The highest is max."
- `first-score`: line 6: `.max(Integer::compare)` → `.findFirst()`. Fails tests 1, 6. Why: "findFirst gives the first score, not the highest. max compares them all."
- `no-space`: line 7: `"best " + s` → `"best" + s`. Fails tests 1, 3, 4, 5, 6. Why: "There must be a space between best and the score."
- `empty-text`: line 8: `.orElse("no scores")` → `.orElse("")`. Fails test 2. Why: "An empty list must give back no scores: that is what orElse is for."

Hint 1: "max(Integer::compare) gives back a box. map turns the score in it into the text. orElse gives the text for an empty box."

Hint 2 (the worked example): "Say the scores are 70, 92, 85. max gives a box holding 92. map turns it into best 92. With no scores the box is empty: map does nothing, and orElse gives back no scores."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `max(Integer::compare)` gives back a box, empty for an empty list | p1 |
| `map` on a box; an empty box stays empty | p2 |
| `orElse` gives the value, or what is given for an empty box | p1, p2, the Trace, the Fix |
| a text made from words and a number | plain use (Stage 1) |

---

### Day 147 · `java-s11-l09` · Loops rewritten as streams

- **Concept.** Many loops of earlier stages are a stream in other words. The `if` that skips some values becomes `filter`; the value worked out from each becomes `map` (or `mapToInt`); the running total becomes `sum()`, the counter `count()`. A counting loop `for (int i = a; i < b; i++)` becomes `IntStream.range(a, b)`, which stops before b, and `IntStream.rangeClosed(a, b)` includes b. Over the places of a list, `IntStream.range(0, list.size())` gives 0, 1, 2 ... and the lambda reads `list.get(i)`. `boxed()` turns the `int` values into `Integer`s, so that `toList()` can collect them.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Lambdas and streams.** New: `IntStream.range`, `IntStream.rangeClosed`, `map` on an `IntStream`, `boxed()`, the places of a list as a stream. Known: `filter`, `mapToInt`, `sum`, `count`, `toList` (Days 142 to 144), the loop with an `if` and a running total (Day 14), the places of a list and `get(i)` (Day 121), `charAt` (Day 97).
- **Warm-up.** Day 145's item `p2` (`java-s11-l07`: `groupingBy` by length; each group keeps the order its values came in).

**Watch**

Watch 1 · `w1` · A loop from Stage 2: the squares of the even numbers, added (24 steps). Viz: stackFrames, iterationTable(line 7: n, total).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> nums = List.of(3, 8, 5, 6, 10);
        int total = 0;
        for (int n : nums) {
            if (n % 2 == 0) {
                total += n * n;
            }
        }
        System.out.println(total);
    }
}
```

Output:

```text
200
```

Notes:
- line 8, hit 1, event Condition: "The if skips the odd numbers."
- line 9, hit 1, event Assign: "Each even number adds its square to the running total."
- line 12, hit 1, event Print: "64 + 36 + 100 is 200."

Watch 2 · `w2` · The same problem as a stream (32 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> nums = List.of(3, 8, 5, 6, 10);
        int total = nums.stream()
                .filter(n -> n % 2 == 0)
                .mapToInt(n -> n * n)
                .sum();
        System.out.println(total);
    }
}
```

Output:

```text
200
```

Notes:
- line 7, hit 1, event Pipe: "The if became filter: 3 is dropped, as the if skipped it."
- line 8, hit 1, event Pipe: "n * n became mapToInt. The running total became sum, at the end."
- line 10, hit 1, event Print: "The same 200, with no counter and no total to set up."

Watch 3 · `w3` · Counting loops as streams: `range` and `rangeClosed` (42 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;
import java.util.stream.*;

public class Main {
    public static void main(String[] args) {
        int sq = IntStream.rangeClosed(1, 5).map(i -> i * i).sum();
        List<String> w = List.of("ant", "bee", "cow", "bat");
        List<Integer> at = IntStream.range(0, w.size())
                .filter(i -> w.get(i).charAt(0) == 'b')
                .boxed()
                .toList();
        System.out.println(sq + " " + at);
    }
}
```

Output:

```text
55 [1, 3]
```

Notes:
- line 6, hit 1, event Declare: "rangeClosed(1, 5) is 1 to 5, as the loop i = 1 to i <= 5: 1 + 4 + 9 + 16 + 25."
- line 9, hit 1, event Call: "range(0, 4) stops before 4: the places of w. The lambda reads w.get(i)."
- line 10, hit 1, event Pipe: "boxed turns the int 1 into an Integer, so that toList can collect it."
- line 12, hit 1, event Print: "The places of the words that start with b: 1 and 3."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w3`; 30 steps. Viz: streamPipeline, stackFrames. Practises: `range(a, b)` starts at a and stops before b; `boxed()` then `toList()`.

```java
import java.util.*;
import java.util.stream.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> out = IntStream.range(2, 8)
                .filter(i -> i % 3 != 0)
                .boxed()
                .toList();
        System.out.println(out);
    }
}
```

Answer: `[2, 4, 5, 7]`.

Wrong answer 1: `[2, 4, 5, 7, 8]`. Why: "range(2, 8) stops before 8: the last value is 7." Replay line 7, hit 6, event Pipe.

Wrong answer 2: `[1, 2, 4, 5, 7]`. Why: "range(2, 8) starts at 2, not at 1 or 0." Replay line 7, hit 1, event Pipe.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 21 steps. Viz: streamPipeline, stackFrames. Practises: a stream of the places of a list; the lambda reads the value at each place; the answer holds places, not values.

```java
import java.util.*;
import java.util.stream.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> v = List.of(5, 9, 2, 9);
        List<Integer> a = IntStream.range(0, v.size())
                .filter(i -> v.get(i) == 9)
                .boxed()
                .toList();
        System.out.println(a);
    }
}
```

Answer: `[1, 3]`.

Wrong answer 1: `[9, 9]`. Why: "The stream is of places, 0 to 3. filter keeps the places whose value is 9." Replay line 8, hit 2, event Pipe.

Wrong answer 2: `[2, 4]`. Why: "Places count from 0: 5 is at place 0, so the first 9 is at place 1." Replay line 8, hit 2, event Call.

**Trace table**

`t1` · "One row each time line 9 runs. Write i and t right after it runs." Rows: each time line 9 runs (`line`) (6 rows, 58 steps). Columns: `i`, `t`. Given: the first row. Viz: streamPipeline, stackFrames.

```java
import java.util.*;
import java.util.stream.*;

public class Main {
    public static void main(String[] args) {
        int total = IntStream.rangeClosed(1, 8)
                .filter(i -> i % 3 != 0)
                .map(i -> {
                    int t = i * i;
                    return t;
                })
                .sum();
        System.out.println(total);
    }
}
```

| i | t |
|---|---|
| `1` | `1` |
| `2` | `4` |
| `4` | `16` |
| `5` | `25` |
| `7` | `49` |
| `8` | `64` |

Column why: `i`: "rangeClosed(1, 8) includes 8. 3 and 6 are multiples of 3, so filter drops them." `t`: "t is the square of i."

**Planted bug (Fix)**

Story: "Mult.count(n, k) gives back how many of the numbers 1 to n are multiples of k." Viz: streamPipeline, stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.stream.*;

class Mult {
    static long count(int n, int k) {
        return IntStream.range(1, n)
                .filter(i -> i % k == 0)
                .count();
    }
}
```

Fixed: line 5 (`return IntStream.range(1, n)`) becomes `return IntStream.rangeClosed(1, n)`.

The fixed code:

```java
import java.util.stream.*;

class Mult {
    static long count(int n, int k) {
        return IntStream.rangeClosed(1, n)
                .filter(i -> i % k == 0)
                .count();
    }
}
```

bugWhy: "range(1, n) stops before n, so n itself was never counted. rangeClosed(1, n) includes it."

Tests:
Fix test 1: `Mult.count(10, 5)`. Driver:

```java
System.out.println(Mult.count(10, 5));
```

Expected: `2`.
The planted bug prints `1`.

Fix test 2: `Mult.count(7, 3)`. Driver:

```java
System.out.println(Mult.count(7, 3));
```

Expected: `2`.
The planted bug passes this test.

Fix test 3: `Mult.count(6, 6)` [edge: only n itself]. Driver:

```java
System.out.println(Mult.count(6, 6));
```

Expected: `1`.
The planted bug prints `0`.

**From scratch** (`types`). Viz: streamPipeline, stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a class Stock. low is given a list of
counts and a number min. It gives back a list
of the places (0 is the first) whose count is
below min.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Stock.low([5, 2, 9, 0, 3], 4)` [example]. Driver:

```java
System.out.println(Stock.low(List.of(5, 2, 9, 0, 3), 4));
```

Expected: `[1, 3, 4]`.

Test 2: `Stock.low([], 3)` [edge: an empty list]. Driver:

```java
System.out.println(Stock.low(List.of(), 3));
```

Expected: `[]`.

Test 3: `Stock.low([7, 8], 5)` [edge: no count below min]. Driver:

```java
System.out.println(Stock.low(List.of(7, 8), 5));
```

Expected: `[]`.

Test 4: `Stock.low([4, 1, 4], 4)` [edge: a count equal to min]. Driver:

```java
System.out.println(Stock.low(List.of(4, 1, 4), 4));
```

Expected: `[1]`.

Test 5: `Stock.low([0, 0], 1)` [edge: every count below min]. Driver:

```java
System.out.println(Stock.low(List.of(0, 0), 1));
```

Expected: `[0, 1]`.

Test 6: `Stock.low([10, 3, 6, 2], 7)`. Driver:

```java
System.out.println(Stock.low(List.of(10, 3, 6, 2), 7));
```

Expected: `[1, 2, 3]`.

Reference solution (the largest run is 26 steps):

```java
import java.util.*;
import java.util.stream.*;

class Stock {
    static List<Integer> low(List<Integer> counts, int min) {
        return IntStream.range(0, counts.size())
                .filter(i -> counts.get(i) < min)
                .boxed()
                .toList();
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `values`: line 8: `.boxed()` → `.map(i -> counts.get(i)).boxed()`. Fails tests 1, 5, 6. Why: "The counts came back, not their places. The stream is of places: keep them as they are."
- `at-most`: line 7: `counts.get(i) < min` → `counts.get(i) <= min`. Fails test 4. Why: "A count equal to min is not below it. Use <, not <=."
- `from-one`: line 6: `range(0, counts.size())` → `range(1, counts.size())`. Fails test 5. Why: "Place 0 was never looked at. The first place is 0."
- `one-short`: line 6: `counts.size())` → `counts.size() - 1)`. Fails tests 1, 5, 6. Why: "The last place was never looked at. range already stops before its end."

Hint 1: "Make a stream of the places with IntStream.range. filter keeps a place when the count there is below min. boxed, then toList."

Hint 2 (the worked example): "Say the counts are 5, 2, 9, 0, 3 and min is 4. Place 0 holds 5: not below 4. Place 1 holds 2: keep 1. Place 2 holds 9: no. Places 3 and 4 hold 0 and 3: keep both. The answer is 1, 3, 4."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `IntStream.range(0, list.size())`: the places, stopping before the size | p1, p2, the Fix |
| a filter that reads the value at place i, `get(i)` | p2 |
| the answer is the places, not the values | p2 |
| `boxed()` and then `toList()` | p1, p2 |
| below, not equal: `<` | plain use (Day 7) |

---

### Day 148 · `java-s11-l10` · Stage 11 finale: a report from a list of objects

- **Concept.** A report on a list of objects is a few streams, one for each line of the report. A method reference to the object's own method (`Book::pages`) says what to add up or compare; `filter` with a rule about each object picks some; `map(b -> b.title)` turns objects into their names; `sorted` and `joining` make the line. For an empty list, `sum()` gives 0, `joining` gives the empty text, and `max` gives an empty box.
- **Length.** About 30 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write (a whole file).
- **Lambdas and streams.** New: `forEach` on a list, `mapToInt` with a method reference to a class of one's own, `max(Comparator.comparing(...))` on objects. Known: classes with fields, a constructor and a method (Days 107 to 109), everything of Days 139 to 147.
- **Warm-up.** Day 147's item `p2` (`java-s11-l09`: a stream of the places of a list; the answer holds places, not values).

**Watch**

Watch 1 · `w1` · Each object, and the total (41 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Book> books = List.of(new Book("Ubik", 202), new Book("Emma", 160),
                new Book("Dune", 412));
        books.forEach(b -> System.out.println(b.title + " " + b.pages));
        int total = books.stream().mapToInt(Book::pages).sum();
        System.out.println(total + " pages");
    }
}

class Book {
    String title;
    int pages;

    Book(String title, int pages) {
        this.title = title;
        this.pages = pages;
    }

    int pages() {
        return pages;
    }
}
```

Output:

```text
Ubik 202
Emma 160
Dune 412
774 pages
```

Notes:
- line 7, hit 1, event Call: "forEach runs the lambda once for each book, in the list's order."
- line 22, hit 1, event Call: "Book::pages calls each book's own pages method."
- line 9, hit 1, event Print: "202 + 160 + 412: the total of the pages."

Watch 2 · `w2` · The long books, A to Z, on one line (39 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;
import java.util.stream.*;

public class Main {
    public static void main(String[] args) {
        List<Book> books = List.of(new Book("Ubik", 202), new Book("Emma", 160),
                new Book("Dune", 412));
        String thick = books.stream()
                .filter(b -> b.pages >= 200)
                .map(b -> b.title)
                .sorted()
                .collect(Collectors.joining(", "));
        System.out.println("long: " + thick);
    }
}

class Book {
    String title;
    int pages;

    Book(String title, int pages) {
        this.title = title;
        this.pages = pages;
    }
}
```

Output:

```text
long: Dune, Ubik
```

Notes:
- line 9, hit 2, event Pipe: "Emma has 160 pages: filter drops the whole book."
- line 10, hit 1, event Pipe: "map turns a book into its title. From here on, the values are texts."
- line 13, hit 1, event Print: "sorted put the titles A to Z, and joining made one line."

Watch 3 · `w3` · The thickest book, or none (37 steps). Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    static String thickest(List<Book> bs) {
        return bs.stream()
                .max(Comparator.comparing(Book::pages))
                .map(b -> b.title)
                .orElse("none");
    }

    public static void main(String[] args) {
        List<Book> books = List.of(new Book("Ubik", 202), new Book("Emma", 160),
                new Book("Dune", 412));
        System.out.println(thickest(books));
        System.out.println(thickest(new ArrayList<>()));
    }
}

class Book {
    String title;
    int pages;

    Book(String title, int pages) {
        this.title = title;
        this.pages = pages;
    }

    int pages() {
        return pages;
    }
}
```

Output:

```text
Dune
none
```

Notes:
- line 6, hit 1, event Pipe: "max compares the books by their pages and keeps the larger."
- line 7, hit 1, event Call: "max gave a box holding Dune's book. map turns it into the title."
- line 15, hit 1, event Print: "No books: max gives an empty box, and orElse gives none."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`; 51 steps. Viz: streamPipeline, stackFrames. Practises: `count` after a `filter` on objects; `map` to the title, `sorted`, `joining`.

```java
import java.util.*;
import java.util.stream.*;

public class Main {
    public static void main(String[] args) {
        List<Book> books = List.of(new Book("Odd", 96), new Book("Ubik", 202),
                new Book("Emma", 160));
        long n = books.stream().filter(b -> b.pages < 200).count();
        String t = books.stream()
                .filter(b -> b.pages < 200)
                .map(b -> b.title)
                .sorted()
                .collect(Collectors.joining("+"));
        System.out.println(n + " " + t);
    }
}

class Book {
    String title;
    int pages;

    Book(String title, int pages) {
        this.title = title;
        this.pages = pages;
    }
}
```

Answer: `2 Emma+Odd`.

Wrong answer 1: `2 Odd+Emma`. Why: "sorted puts the titles A to Z before joining: Emma before Odd." Replay line 13, hit 1, event Pipe.

Wrong answer 2: `1 Emma+Odd`. Why: "Odd has 96 pages and Emma 160: both are below 200, so count is 2." Replay line 8, hit 1, event Declare.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 26 steps. Viz: streamPipeline, stackFrames. Practises: a method that adds up a list of objects with `mapToInt(Book::pages).sum()`; the sum of an empty stream is 0.

```java
import java.util.*;

public class Main {
    static int total(List<Book> bs) {
        return bs.stream().mapToInt(Book::pages).sum();
    }

    public static void main(String[] args) {
        List<Book> a = List.of(new Book("Ubik", 202), new Book("Emma", 160));
        System.out.println(total(a) + " " + total(new ArrayList<>()));
    }
}

class Book {
    String title;
    int pages;

    Book(String title, int pages) {
        this.title = title;
        this.pages = pages;
    }

    int pages() {
        return pages;
    }
}
```

Answer: `362 0`.

Wrong answer 1: `2 0`. Why: "Book::pages gives each book's pages, and sum adds them: 202 + 160 is 362." Replay line 5, hit 1, event Return.

**Trace table**

`t1` · "One row each time line 11 runs. Write p and keep right after it runs." Rows: each time line 11 runs (`line`) (4 rows, 55 steps). Columns: `p`, `keep`. Given: the first row. Viz: streamPipeline, stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Book> books = List.of(new Book("Ubik", 202), new Book("Emma", 160),
                new Book("Dune", 412), new Book("Odd", 96));
        long n = books.stream()
                .filter(b -> {
                    int p = b.pages();
                    boolean keep = p >= 200;
                    return keep;
                })
                .count();
        System.out.println(n);
    }
}

class Book {
    String title;
    int pages;

    Book(String title, int pages) {
        this.title = title;
        this.pages = pages;
    }

    int pages() {
        return pages;
    }
}
```

| p | keep |
|---|---|
| `202` | `true` |
| `160` | `false` |
| `412` | `true` |
| `96` | `false` |

Column why: `p`: "p is the pages of the book the filter is given: Ubik, Emma, Dune, then Odd." `keep`: "keep is whether p is 200 or more. count counts the books kept: 2."

**Planted bug (Fix)**

Story: "Box.total(tickets) gives back what all the tickets cost together. A ticket costs its seats times its price." Viz: streamPipeline, stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Ticket {
    String show;
    int seats;
    int price;

    Ticket(String show, int seats, int price) {
        this.show = show;
        this.seats = seats;
        this.price = price;
    }

    int cost() {
        return seats * price;
    }
}

class Box {
    static int total(List<Ticket> tickets) {
        return tickets.stream().mapToInt(t -> t.price).sum();
    }
}
```

Fixed: line 21 (`return tickets.stream().mapToInt(t -> t.price).sum();`) becomes `return tickets.stream().mapToInt(Ticket::cost).sum();`.

The fixed code:

```java
import java.util.*;

class Ticket {
    String show;
    int seats;
    int price;

    Ticket(String show, int seats, int price) {
        this.show = show;
        this.seats = seats;
        this.price = price;
    }

    int cost() {
        return seats * price;
    }
}

class Box {
    static int total(List<Ticket> tickets) {
        return tickets.stream().mapToInt(Ticket::cost).sum();
    }
}
```

bugWhy: "Only the price of each ticket was added. Add what each costs, seats times price: the cost method."

Tests:
Fix test 1: `Box.total([Opera 1 x 30, Jazz 1 x 12])`. Driver:

```java
List<Ticket> t = List.of(new Ticket("Opera", 1, 30), new Ticket("Jazz", 1, 12));
System.out.println(Box.total(t));
```

Expected: `42`.
The planted bug passes this test.

Fix test 2: `Box.total([Opera 3 x 30, Jazz 2 x 12])`. Driver:

```java
List<Ticket> t = List.of(new Ticket("Opera", 3, 30), new Ticket("Jazz", 2, 12));
System.out.println(Box.total(t));
```

Expected: `114`.
The planted bug prints `42`.

Fix test 3: `Box.total([Play 4 x 10])` [edge: one ticket]. Driver:

```java
List<Ticket> t = List.of(new Ticket("Play", 4, 10));
System.out.println(Box.total(t));
```

Expected: `40`.
The planted bug prints `10`.

**From scratch** (`file`, input `List<Order> orders`). Viz: streamPipeline, stackFrames.

Prompt (one line each, at most 50 characters):

```text
Order has a name, a quantity and a price; it
costs quantity x price. main starts with orders,
a list of Orders. Print total and their cost,
then big: and the names costing 20+, A to Z.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `orders = List.of(new Order("tea", 4, 5), new Order("jam", 1, 6), new Order("rice", 3, 9))` [example]:

Expected:

```text
total 53
big: rice, tea
```

Test 2: `orders = List.of()` [edge: no orders]:

Expected:

```text
total 0
big:
```

Test 3: `orders = List.of(new Order("pen", 2, 10))` [edge: a cost of exactly 20]:

Expected:

```text
total 20
big: pen
```

Test 4: `orders = List.of(new Order("cup", 1, 19), new Order("mug", 19, 1))` [edge: every cost below 20]:

Expected:

```text
total 38
big:
```

Test 5: `orders = List.of(new Order("b", 5, 5), new Order("a", 1, 30), new Order("c", 2, 15))`:

Expected:

```text
total 85
big: a, b, c
```

Test 6: `orders = List.of(new Order("ink", 0, 50), new Order("map", 2, 12))`:

Expected:

```text
total 24
big: map
```

Reference solution (the largest run is 67 steps):

```java
import java.util.*;
import java.util.stream.*;

public class Main {
    public static void main(String[] args) {
        List<Order> orders = new ArrayList<>();
        int total = orders.stream().mapToInt(Order::cost).sum();
        String big = orders.stream()
                .filter(o -> o.cost() >= 20)
                .map(o -> o.name)
                .sorted()
                .collect(Collectors.joining(", "));
        System.out.println("total " + total);
        System.out.println("big: " + big);
    }
}

class Order {
    String name;
    int qty;
    int price;

    Order(String name, int qty, int price) {
        this.name = name;
        this.qty = qty;
        this.price = price;
    }

    int cost() {
        return qty * price;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `above-twenty`: line 9: `o.cost() >= 20` → `o.cost() > 20`. Fails tests 1, 3. Why: "An order of exactly 20 was left out. 20 or more is >= 20."
- `price-only`: line 7: `mapToInt(Order::cost)` → `mapToInt(o -> o.price)`. Fails tests 1, 3, 4, 5, 6. Why: "The total added the prices alone. Add what each order costs: quantity times price."
- `not-sorted`: line 11: `.sorted()` removed. Fails tests 1, 5. Why: "The names kept the list's order. sorted puts them A to Z before joining."
- `plus`: line 30: `qty * price` → `qty + price`. Fails tests 1, 3, 4, 5, 6. Why: "An order costs its quantity times its price, not the two added."
- `comma-only`: line 12: `joining(", ")` → `joining(",")`. Fails tests 1, 5. Why: "The names need a comma and a space between them."

Hint 1: "Write Order with a cost method. In main, one stream adds up the costs. Another keeps orders of 20 or more, takes their names, sorts and joins them."

Hint 2 (the worked example): "Say tea is 4 at 5, jam 1 at 6 and rice 3 at 9. They cost 20, 6 and 27: total 53. tea and rice cost 20 or more. A to Z that is rice, tea: print big: rice, tea."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a class with fields, a constructor and a method that works out a value | the Fix (`Ticket.cost`); plain use (Days 107 to 109) |
| `mapToInt(Type::method).sum()` over objects; 0 for an empty list | p2, the Fix |
| `filter` with a rule about each object's method | the Trace |
| `map` to a field, `sorted`, `joining` | p1 |

## Stage 11 Writes

These are added to the table of Writes used in `CURRICULUM.md`.

| Days | Writes used |
|---|---|
| 139 to 141 | an interface Deal (a price to a new price) and a Till whose `best` gives back the lower of two Deals' new prices; a Digits whose `endsIn(d)` gives back a Predicate (ends in d) and whose `first` gives back the first number of a list it accepts, or -1; a Nums whose `byLast` gives back a new list sorted by last digit, then smaller first (`comparing(Nums::last)`, `thenComparing`) |
| 142 to 144 | the words of 3 letters or more as `#` and capitals (`cat` → `#CAT`), with a stream; the k highest different scores, highest first (`distinct`, `sorted`, `limit`); the longest word of a list, the first on a tie, `""` for none, with `reduce` |
| 145 to 148 | how many marks of 40 or more in each band of ten (`groupingBy`, `counting`); `best 92` or `no scores` (`max`, `Optional.map`, `orElse`); the places of a list whose count is below min (`IntStream.range`); a report on a list of Orders: the total cost and the names of those costing 20 or more, A to Z (`file`) |

## Where this differs from the day list in `CURRICULUM.md`

The titles and ideas of the day list are kept. The Writes avoid every Write of Stages 1 to 10 and the plain program of each lesson's own Watch, Predict, Trace and Fix. Stage 11 is the last stage, so no later stage plans a problem.

- **Day 139** (a lambda is a method passed as a value): a Till that tries two Deals. The Deal interface is the learner's own, as Day 118's interfaces were; the lambdas come from the tests' drivers.
- **Day 140** (Predicate, Function, Consumer, Supplier; captured variables): `endsIn(d)` gives back a Predicate that captures d, the idea of `p2`, the Trace and the Fix; `first` is Day 87's linear search, given a rule instead of a value.
- **Day 141** (`Type::method`, `comparing`, `thenComparing`): numbers sorted by their last digit, then smaller first. It is nearest to Day 130's Write (Teams by points, most first, then by name, with `Comparable`), which sorts objects by two keys too; it differs in what is sorted (numbers, by a digit worked out by the learner's own method), in the tool (`comparing` with a method reference instead of `compareTo`), and in giving back a new list while the given one stays unchanged. The prompt names the method `last` because a chain that starts with a lambda does not compile with `javac` (see "Interpreter features", point 10).
- **Day 142** (source, filter, map, collect): tags from words. The Fix is Day 98's lesson again, for streams: a stream, like `toUpperCase`, makes a new value and changes nothing.
- **Day 143** (`sorted`, `distinct`, `limit`, `skip`; stopping early): the top k different scores. `skip` is practised in `p1` only; the Write does not need it.
- **Day 144** (`reduce`, `count`, `sum`, `max`, `anyMatch`): the longest word with `reduce`, as `stage-10.md` asked: not a count and a total, which are Day 138's Write. `max` appears in Watch 3 with `get()`, two days before `Optional` (Day 146), as a box whose value `get` takes out; Day 146's `p1` and Write use it with `orElse`.
- **Day 145** (`toList`, `joining`, `groupingBy`, `counting`): marks counted by band. Day 88's Write printed a chart of the marks 1 to 5 from an array of counts already made, and Day 131's totalled points by name with a `TreeMap`; Day 145 makes the counts itself, from the marks, with `groupingBy`.
- **Day 146** (a box that may be empty): `best 92` or `no scores`.
- **Day 147** (earlier problems, both ways): Watch 1 and 2 are the same problem as a loop and as a stream (a running total over the even values, close to Day 14's Write, the sum of the even numbers), and the Fix counts the multiples of k up to n, a stream form of Day 20's count. The Write is a new problem: the places of the counts below a limit. Rewriting an earlier Write as a stream would repeat it, which the rules forbid; Day 138's marks, which `stage-10.md` names, are not rewritten.
- **Day 148** (a report from a list of objects, `file` mode): kept as named. Its tests' inputs are longer than 80 characters (`orders = List.of(new Order("tea", 4, 5), new Order("jam", 1, 6), new Order("rice", 3, 9))`, 88), because each order is made with `new` in the initializer; earlier `file` inputs were arrays of numbers or texts. They are test inputs, not code lines of the program the learner reads, and the phone wraps them in the test list. If M54 finds them too long there, fewer orders per test, or shorter names, keep every test's point.

One rule of `LESSON_FORMAT.md` is stretched, as in `stage-08.md` to `stage-10.md`:

- **Item 7, "solved in about 5 to 10 lines".** Day 140's solution has 17 lines (two methods and two imports), Day 139's and Day 141's 14 (an interface or a helper method, and a class), and Day 148's 32 (a whole program with a class). The lines that solve the problem are about 8, 5, 5 and 9; the others are what any class, method or program needs (imports, headers, braces, fields, a constructor). Each lesson shows those shapes first: Day 139's Fix has an interface and a class that calls it, Day 140's `p2` and Fix a method that gives back a lambda, Day 141's Trace a method of one's own used as a method reference, Day 148's Fix a class with a constructor and a `cost` method.
