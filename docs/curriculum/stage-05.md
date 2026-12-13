# Stage 5: Methods and recursion (Days 63 to 82)

The full specification of the 20 Stage 5 lessons, written by P5 (2026-12-10) for the lesson milestones M26 to M29, which build on M24 (level J5) and M25 (the stack frames and call tree visualizers, and `functions` mode). It follows "P milestones: the rules" in `MILESTONES.md` and has the form of `docs/curriculum/stage-04.md`: every program, note, answer and text is given in full, so that a lesson file can be written from its entry without new decisions.

**Written ahead of the interpreter.** By the user's decision (2026-12-10), the P milestones now run ahead of their stages' build milestones. The interpreter at commit `51a917a` implements levels J1 to J4 and cannot run a method other than `main` (J5 is M24's), so P5 could not check these lessons on it as P4 checked Stage 4. Every expected output here was produced and checked with the JDK only. The comparison with the interpreter, the lesson validator and `QualityBarTest` on real lesson files come in the build milestones: M24 runs the catalog's J5 cases, and M26 to M29 write these lessons as files and run every check on them. A difference found there is a mismatch to be fixed under their rules, and listed in `PROGRESS.md`.

## How the entries were made and checked

Every program in this file was compiled and run with the JDK (OpenJDK 21.0.13.1, Temurin): every Watch, Predict and Trace program, the Fix's code and fixed code with each Fix test, and the Write's reference solution and every mutant with each Write test. That is 876 runs. `functions`-mode programs were assembled as `INTERPRETER_SPEC.md` section 10.1 does: `public class Main {`, the code, a blank line, `main` with the test's driver lines. Day 69's Fix and Day 82's Write are in `file` mode: each test replaces the initializer of `n` (`inputOverrides`). Every output in this file is the JDK's.

**Step counts without the interpreter.** Step counts and step references (note positions, replays, trace rows, `count` answers) need a trace, and no J5 trace exists yet. They were counted by a second run of every program with a counter added at each place where `INTERPRETER_SPEC.md` section 4 puts a step:

- `Start` (step 0) and `End`.
- One step per statement, after its effect.
- One `Condition` per check of an `if`, `while` or `for`.
- One step each for a `for` loop's init and its update.
- A `Call` step on the method's declaration line.
- A `Return` step on the `return` line, after its value is worked out, or on the closing brace of a `void` method that runs off its end.
- No step for a statement that is only a call.

The counted run printed exactly what the plain run printed in all 875 runs that end. The one that does not end is Day 78's Watch 2, which stops at the step limit. The counter gives 8 steps for Day 65's Watch 1, the program of the catalog's TC-D01, as section 4.4's worked example does.

These counts follow the specification's rules; the interpreter has not produced them. M26 to M29 check every count and every step reference again on the interpreter's traces.

**M26 (Days 63 to 67) did that recount.** All 30 Watch, Predict and Trace programs of these five days take exactly the number of steps given here on the interpreter's real traces (the counter's rules and the interpreter's agree, including `Call` on the declaration line, `Return` on the `return` line or on a `void` method's closing brace, and no step for a statement that is only a call). Every note, replay and trace row was read against the step it lands on; `Stage5Days63To67Test` pins each landing. Two changes came out of it:

- Day 67, Watch 3, first note: it said "6 % 2 == 0 is true" on the `Call` step of `isEven(6)`, before the check is worked out. It is on the `Return` step now (line 3, hit 1, was line 2, hit 1); the text is the same.
- Day 67, Write test 6: its driver stores the two fares in `double` variables (`double day = fare(4, false);` and `double night = fare(4, true);`, then prints their sum) instead of printing the sum of the two calls. A driver that only prints takes any kind of value, so a method that returns a `String` (`return "" + cost;`) passed every test; the typed lines make the run tell the learner the return type is wrong (`wrong-return-type`). Days 65 and 66 already had such a line (`int s = ...`, `int z = ...`); Days 63 and 64 are `void`. The expected output is the same, `25.0`, and so are the tests each mutant fails.

**M27 (Days 68 to 72) did the same.** All 30 Watch, Predict and Trace programs of these five days take exactly the number of steps given here on the interpreter's real traces, and every note (31) and replay (19) lands on the step it describes, so none was moved; `Stage5Days68To72Test` pins each landing. One change came out of it, for the driver rule M26 found:

- Day 70 test 7, Day 71 test 7 and Day 72 test 6: the driver stores each value in a variable of its type (`int s = digitSquares(5);` and `boolean h = isHappy(20);`; `boolean a = isIncreasing(21);` and `boolean b = isIncreasing(12);`; `int a = sumOf(3);` and `int b = sumOf(4, 6);`), then prints, so a method of the wrong return type is told `wrong-return-type` and not only a wrong output. The expected outputs (`25 false`, `false true`, `21`) and the tests every mutant fails are unchanged. Days 68 and 69 already had a typed line (`int p = digitProduct(n);`, `int f = firstDigit(n);`).

**M28 (Days 73 to 77) did the same.** All 30 Watch, Predict and Trace programs of these five days take exactly the number of steps given here on the interpreter's real traces (the counts of Day 74's Write are the wallet's, below), and every note (28) and replay (19) was read against the step it lands on; `Stage5Days73To77Test` pins each landing. Three changes came out of M28:

- Day 77, Watch 3, first note ("Three frames wait at their calls. Nothing after a call has run yet."): it was on the third print before the call (line 6, hit 3), where only two frames wait and the third is about to call. It is on the check of the call with n = 0 now (line 3, hit 4), where three frames wait and nothing after a call has run; the text is the same.
- Day 76, Write test 6: its driver stores the two products in `int` variables (`int a = multiply(2, 3);` and `int b = multiply(3, 2);`, then prints `a + b`) instead of printing the sum of the two calls, so a method of the wrong return type is told `wrong-return-type`. The output (`12`) and the tests every mutant fails are unchanged. Days 73, 75 and 77 print and give nothing back; Day 74's new Write stores every value in a typed variable.
- Day 74, Write: replaced, by the user's decision of 2026-12-13. The first Write (`add` and `average` over two static fields) overlapped Stage 6's Day 84, whose Write is the sum and the average of an array. The new Write is a wallet: `spend(price)` takes the price off 100 coins kept in a static field if there are enough and answers whether it did, and `left()` gives back the coins that are left. It is a different problem of the same size: two methods and a static field that both use, a check before the field changes, and a `boolean` answer, with no `double`. Its ideas are practised in the same lesson (see the table in the entry). The Write's prompt, six tests, reference solution, four mutants and two hints are rewritten, and the Fix, the Watch, Predict and Trace items of Day 74 are unchanged. `QualityBarTest` item 7 holds: the solution is no program of the lesson's own items.

**M29 (Days 78 to 82) did the same.** All 29 Watch, Predict and Trace programs of these five days take exactly the number of steps given here on the interpreter's real traces (Day 78's Watch 2 stops at the 200-step limit with 68 frames, `main` included, as `ends: "limit"` says), and every note (25) and replay (19) was read against the step it lands on; `Stage5Days78To82Test` pins each landing. Changes that came out of M29:

- Day 80, Watch 2, first note ("fib(4) is done with its 9 calls. Now fib(3) is worked out all over again."): it was on line 2, hit 9, which is inside fib(4) (hit 1 is fib(5), and fib(4) makes calls 2 to 10). It is on line 2, hit 11, the first call of fib(3) after fib(4) has finished, now; the text is the same.
- Day 78 test 6, Day 79 test 7, Day 80 test 7 and Day 81 test 6: the driver stores each value in a variable of its type (`int s = stepsToZero(100);`; `int a = maxDigit(12);` and `int b = maxDigit(340);`; `int p = paths(4, 4);`; `boolean a = isPowLoop(96);` and `boolean b = isPowRec(96);`), then prints, so a method of the wrong return type is told `wrong-return-type`. The outputs and the tests every mutant fails are unchanged. Day 82 is a whole program and gives nothing back.
- Day 79 has no `digitPeel`: by the user's decision (2026-12-13) the digits passed to a new call are seen in the Stack tab, where each frame holds its own `n` (472, 47, 4, 0), not in the Digits tab. Every `digitPeel(n)` of Day 79's `Viz:` lines is gone; `stackFrames` and `callTree` stay.
- Day 78's Watch 2 stays as specified (`ends: "limit"`, last note says what Java does when the stack is full), and `LESSON_LIMITS` is not changed: the learner meets `StackOverflowError` in the Fix.
- `QualityBarTest` compares a `file` Write without the class line and `main`'s own frame, wherever `main` is (user decision, 2026-12-13), so Day 82's `isPrime` and `reverse` are part of what is compared.

The script that ran the programs also checked the rules that `stage-03.md` lists:

- **Counts and lengths.**
  - 2 or 3 Watch segments, with 1 to 4 notes of at most 120 characters each.
  - Segment titles of at most 60 characters, Predict prompts of at most 120.
  - Each `why` at most 160 characters; the Fix story and `bugWhy` at most 160.
  - Two hints of at most 240 characters.
  - At most 4 Write prompt lines of at most 50 characters each.
  - 4 to 8 Write tests, with one example and at least two edge tests; 3 to 6 mutants.
- **Step references.** Every note, replay, trace row and `count` question names a step that exists in that program's counted trace.
- **Step limits.**
  - Every Watch, Predict and Trace program stays within 200 steps. The largest is 131, Day 82's Trace. The exception is Day 78's Watch 2, which ends at the limit (`ends: "limit"`).
  - Every reference run stays within 2000 steps. The largest is 1437, Day 82's test 6.
  - No program that ends goes deeper than 12 frames, main included.
- **Trace tables.** Each table has 3 to 12 rows. Each column is a variable of the frame that is running at every row, or a static field.
- **The Fix.** The code and the fixed code differ in one or two lines, and the code fails at least one Fix test.
- **Mutants.** Each mutant:
  - changes at most two lines, with `find` occurring once on its line;
  - compiles with `javac`;
  - fails at least one test;
  - never reaches 20,000 steps and never crashes;
  - gives outputs different from every other mutant.
- **Item 7, as `QualityBarTest` checks it.** With numbers and input names blanked, the Write's solution is not the program of any Watch, Predict, Trace or Fix of its lesson, nor another Stage 5 Write. No Stage 5 solution can match a Write of Stages 1 to 4, because those have no methods. The problems themselves were compared by hand with the table of Writes in `CURRICULUM.md` (see "Where this differs").
- **Hint 2** has numbers and none of the code marks `; { } System == <= >= ++ -- += -= && || !=`.
- **V35.** No prompt line contains the header of a method of the solution.

Three rules were checked by hand, because no test reads them:

- **Item 11.** Every idea a Write needs is practised in a Predict, the Trace or the Fix of the same lesson before the Write, not in a Watch alone. Each entry ends with the table of these ideas and where each is practised. Every row was checked against the items of its lesson.
- **No later Write.** No Write is a problem that a later stage plans as its own. Stage 6 (arrays): sum and average, largest and smallest, search, counting, reverse, two pointers, sorts, binary search, 2D. Stage 7 (strings): palindromes, vowels, case, words, anagrams, compression. Stages 8 to 11: objects, collections, exceptions, Java 8.
- **No repeated Write.** No Write repeats a Write of Days 1 to 62 (the table in `CURRICULUM.md`), nor one of the Stage 4 Writes that `stage-04.md` lists for P5.

**Not checked here.** These need the J5 interpreter or the lesson files:

- V10: the interpreter's own checker accepts every program. `javac` accepted them.
- V11 to V13: the interpreter's outcomes and its differential check against the JDK.
- V21: visualizer lines against the interpreter's loop lines.
- `LessonValidator` and `QualityBarTest` on the files.
- `noTwoLessonsOfTheCourseShareAWarmUpItem`. The warm-ups were checked by hand against the lesson files of Stages 1 to 3 and the Days 51 to 56 files, and against `stage-04.md` for Days 57 to 62.

## Rules for the whole stage

- **Mode.**
  - **Write:** `functions` for Days 63 to 81; `file` for Day 82 (input `int n`).
  - **Fix:** `functions`, except Day 69, which is in `file` mode (input `int n`). Its bug, a returned value that `main` does not store, can only be fixed in `main`, and in `functions` mode `main` is the read-only driver.
- **Programs.**
  - Every Watch, Predict and Trace program is a whole file (`"frame": "file"`, as Day 12's programs already are): the methods first, a blank line between them, then `main`.
  - A method is declared `static` without `public`; only `main` keeps `public static void main(String[] args)`.
  - Programs are kept short to read on a phone: most have 10 to 16 lines, and the median is 13. The longest are Day 82's Trace (25 lines, two methods and a loop in `main`) and the programs of Days 70 and 73 that need the 9-line `printRow` or three methods (22 lines).
- **The ramp of the stage.**
  - Days 63 to 67 take one method apart: the call, parameters, the returned value, returning instead of printing, and the types of the header.
  - Days 68 and 69 are about frames: whose variable is whose, and why a parameter is a copy.
  - Days 70 to 74 put several methods together: a method that calls a method, `boolean` answers, overloading, a helper for a pattern, and a field the methods share.
  - Days 75 to 81 are recursion: the base case, values coming back, before or after the call, a base case that is missed, digits, two calls, and the same job by a loop.
  - Day 82 is a whole file of methods.
- **The ramp of the Writes** (the learner's weak spots are loops, methods and the blank page). Each Write adds one thing to what the learner types:
  - Day 63: a method of six lines with no parameters.
  - Day 64: parameters. Day 65: a return type and `return`. Day 66: returning without printing. Day 67: a type other than `int`.
  - Day 70: the first Write with two methods. On Day 70 the Fix has two methods too, and on Day 73 the helper is the one from that lesson's Watch, `p1`, `p2`, the Trace and the Fix. Day 74's second method only reads the fields. On Day 81 the two methods do the same job, which Watches 1 and 2 and `p1` and `p2` show both ways.
  - The recursion Writes (Days 75 to 80) are 6 to 11 lines each.
- **No signature in a prompt.** Every prompt names the method and says in words what it is given and what it gives back or prints. "Gives back" is always said for a returned value, "prints" for printed output, and "answers whether" for a `boolean`. No prompt shows a parameter type or a return type. Day 67's prompt says that the fare can have a fraction, and Day 74's says "answers whether" and "gives back the coins", so the return types are the learner's choice from the sentences.
- **Visualizers.**
  - `stackFrames` on every program from Day 63 on.
  - `callTree` on every program that calls itself (Days 75 to 81), except Day 78's Fix: its planted bug calls itself until the stack is full, and a call tree of 200 calls in one line shows nothing the stack frames do not.
  - `iterationTable` where the rounds of a loop matter.
  - `digitPeel` where a number is taken apart digit by digit.
  - `charGrid` on Day 73's patterns.
- **Predict input.**
  - An answer of one line is `text`; an output of several lines is `choice`. Day 78's two items are `choice` although their answers are one line, because one option of each is `StackOverflowError`: the learner chooses whether the run ends at all, which a typed answer would not ask so plainly.
  - A question about how many calls are made is `text` with `ask: count` on the method's declaration line and `event: Call` (Days 73, 75 and 80).
  - Each lesson has exactly one item with `warmupOk: true`.
- **Length.**
  - About 20 minutes: Days 63 to 69, 72, 74, 75, 77 and 80.
  - About 25 minutes: Days 70, 71, 73, 76, 78, 79 and 81.
  - About 30 minutes: Day 82.
  - No lesson has more than 3 Watch segments or 3 Predict items.
- **Nothing beyond J5.** No arrays, no `Math` methods, no `String` methods, no `long` (no value comes near the `int` limit).

## Notation

The notation of `stage-04.md` is kept, with these changes for methods:

- **Line numbers of Watch, Predict and Trace programs** are the file's own: line 1 is `public class Main {`. They need no change when the lesson file is written. That covers note positions, replays, trace rows, `ask` positions, visualizer lines, and the words "line N" in Predict and Trace prompts.
- **Fix and Write code** in `functions` mode is the methods alone; their line numbers count that code from 1. The assembled program puts `public class Main {` above the code, so code line N is line N + 1 of the assembled program.
  - The visualizer lines (`iterationTable`) of Fix and Write in this file are already lines of the assembled program (code line + 1).
  - Mutant line numbers count the solution's lines from 1, as `LESSON_FORMAT.md` section 9.3 does, and need no change.
  - Day 69's Fix and Day 82's Write are in `file` mode: their lines are the file's.
- **"line L, hit H"** is a step reference `{ "line": L, "hit": H }`: the H-th step on that line. "hit last" is `"hit": "last"`. On a method's declaration line every step is a `Call`, so hit H is the H-th call of that method.
- **Visualizers.**
  - `stackFrames` is `{ "type": "stackFrames" }`.
  - `callTree` is `{ "type": "callTree" }`. Each recursive program has one method that calls itself, so no `function` is named.
  - `iterationTable(line L: x, y)`, `digitPeel(n)`, `digitPeel(n, d)` and `charGrid` are as in `stage-04.md`.
- **Tests.** A `functions` test is named by its `show` text, in backticks, and gives its `driver` lines, the body of `main`. A `file` test gives its inputs. Fix and Write tests are numbered in the order they go in the lesson file, and mutants list the tests they fail by these numbers.
- **Outputs.** Blocks show each line on its own line. Trailing spaces are not shown. "Nothing" is an empty output.
- **Times in texts.** Notes, whys and hints write a product of numbers as `2 x 3`; code writes `*`.
- **Ideas table.** The last table of each entry lists every idea the Write needs and where it is practised (item 11). "Plain use" means an idea of an earlier lesson used as it was there.

## Warm-ups

| Day | Warm-up item | Its idea |
|---|---|---|
| 63 | `java-s04-l12` `p1` | Day 62: a second digit loop on a copy of n |
| 64 | `java-s05-l01` `p2` | Day 63: print in a method called twice does not end the line |
| 65 | `java-s05-l02` `p1` | Day 64: arguments go by position |
| 66 | `java-s05-l03` `p2` | Day 65: `return` inside a loop ends the method |
| 67 | `java-s05-l04` `p2` | Day 66: a returned value that is not stored is lost |
| 68 | `java-s05-l05` `p1` | Day 67: a `double` return value keeps its fraction |
| 69 | `java-s05-l06` `p1` | Day 68: the same name in two frames |
| 70 | `java-s05-l07` `p2` | Day 69: only the variable that stores the returned value changes |
| 71 | `java-s05-l08` `p2` | Day 70: a value given back to the calling method |
| 72 | `java-s05-l09` `p2` | Day 71: comparing the last two digits |
| 73 | `java-s05-l10` `p2` | Day 72: Java picks the method by the type of the value |
| 74 | `java-s05-l11` `p2` | Day 73: a helper called in a loop, once per row |
| 75 | `java-s05-l12` `p1` | Day 74: a static field keeps its value between calls |
| 76 | `java-s04-l09` `p1` | Day 59: 20! fits in a `long` |
| 77 | `java-s05-l14` `p2` | Day 76: values come back from the deepest call first |
| 78 | `java-s05-l15` `p1` | Day 77: before the call on the way down, after it on the way back |
| 79 | `java-s05-l16` `p2` | Day 78: whether the steps land on the base case |
| 80 | `java-s04-l10` `p2` | Day 60: odd and even Fibonacci numbers |
| 81 | `java-s04-l11` `p1` | Day 61: Euclid's method by a loop |
| 82 | `java-s05-l19` `p1` | Day 81: a loop that changes n in place |

The four Stage 4 items are marked `warmupOk: true` in `stage-04.md`, which leaves them for later stages, and no lesson uses them yet. Each Stage 5 source item is marked `warmupOk: true` in its entry below. M28 marked Day 74's `p2` too (Day 109 uses it, as `stage-08.md` asks), so Day 74 has two marked items. Of the Stage 5 items marked, Day 75 `p2`, Day 79 `p1`, Day 80 `p2` and Day 82 `p1` are left for later stages, as is Stage 4's Day 58 `p2`.

## Interpreter features

Level J5 (`INTERPRETER_SPEC.md` section 6) covers what Stage 5 uses:

- static methods with parameters, `void` and return values;
- overloading by the number of parameters (Days 72 and 73) and by `int` against `double` (Day 72);
- recursion: Days 75 to 81, at most 11 frames deep besides `main` in a reference run;
- static fields with initializers: Day 74, where the Fix's fixed code and the Write's solution declare a field above their methods;
- `StackOverflowError` at the depth limit: Day 78's Fix.

From J1 to J4 it also uses:

- `double`, `boolean` and `String` as parameter and return types (Day 67);
- `!` before a call (Day 82's Fix);
- `&&` and `||` in conditions.

Four points needed the interpreter's milestones to confirm or decide; M29 settled the last open ones (see "M29 did the same", above). None is assumed by the entries below beyond what they say:

1. **Day 78 cannot show `StackOverflowError` in a Watch.** Watch, Predict and Trace programs run under `LESSON_LIMITS` (`Programs.kt`: 200 steps) with the default call-depth limit of 200 frames, `main` included (`INTERPRETER_SPEC.md` sections 3 and 4.8). Every call makes at least one step, its `Call`. So a runaway recursion reaches 200 steps long before it reaches 200 frames, and no Watch can end with the exception. Watch 2 therefore ends at the step limit (`ends: "limit"`) with 68 frames on the stack, `main` included, and its last note says what Java does when the stack is full. The learner meets `StackOverflowError` itself in the Fix, where the planted bug crashes under `LEARNER_LIMITS` and the generic `crash-stack` feedback explains it. If the user wants the Watch itself to end with `StackOverflowError`, lesson programs need a lower call-depth limit, for example `maxCallDepth` of about 30 in `LESSON_LIMITS`, or a limit set per program. That is a change to `LESSON_LIMITS` in `Programs.kt` (the `Limits` class already has `maxCallDepth`), for the user to decide; this file does not assume it.
2. **Day 78's Fix and V13.** The planted bug crashes with `StackOverflowError` on Fix tests 1 and 3, and prints nothing before it. V13 compares buggy programs with the JDK too; it leaves out only runs that hit the step limit. The JDK's stack overflows after thousands of frames and the interpreter's after 200, but the run ends the same way, with the same exception and the same (empty) output.
   - The JDK's `StackOverflowError` has no message. If V13 compares messages, the interpreter's must be null too, or V13 must leave this exception's message out.
   - M24 should make sure such a run passes V13. TC-D12 in the catalog covers the depth limit itself.
3. **A static field in `functions`-mode code.** Day 74's Fix fixed code starts with a field (`static int number = 100;`) and its Write solution with one (`static int coins = 100;`, M28's wallet; the first Write had two fields), before the methods. Section 10.1 places the code as it is inside the class, so this compiles. The `functions`-mode checks (M25) must accept a field as well as methods, and must not report it as a misplaced statement.
4. **`QualityBarTest` and `file` mode with methods.** `noWriteIsAProgramShownEarlierInItsLesson` and `noWriteRepeatsAnotherLessonsWrite` drop the first two and the last two lines of a `file` solution, which assumes `main` is the only method. Day 82's solution starts with `isPrime`, so the comparison drops its header line instead of `main`'s. That still compares the programs, but M29 may want the test to drop only the class line and `main`'s frame.

The stack frames and call tree visualizers (`VISUALIZERS.md` sections 8 and 9) do not exist yet: M25 creates them. Everything else named in the `Viz:` lines exists.

One visualizer question, for M25 or M27 to decide: **digit peeling inside recursion (Day 79).** Seven of Day 79's programs ask for `digitPeel(n)` next to `callTree`. Section 7 drives digit peeling from the executing frame's variables and animates on `Assign` and `Declare`. In a recursive digit method n is never assigned: each call gets a shorter n as a new parameter, and on the way back the longer n of the caller is shown again. Read by the letter, the boxes then change without the drop animation, and grow again as the calls return. That still shows each call's number, which is what Day 79 teaches, but the section does not say so. Either section 7 adds that a parameter of a new frame counts as the number changing (and a return shows the caller's number again), or Day 79 leaves `digitPeel` out and relies on the call tree, whose labels (`digitSum(47)`) show the same numbers.

**Decided (user, 2026-12-13, built in M29):** Day 79 leaves `digitPeel` out. The digits passed to a new call are seen in the Stack tab, where each frame holds its own `n`, and the labels of the call tree (`digitSum(47)`) show them too.

---

### Day 63 · `java-s05-l01` · Calling a method

- **Concept.** A method is a named group of statements. `static void greet() { ... }` declares it; `greet();` in main runs it. The call jumps to the method, runs its lines from the top, and comes back to the line after the call. Each call puts a frame on the stack, and the frame is removed when the method ends.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: declaring a method with no parameters, calling it, the frame of a call. Known: everything inside the method (prints and loops of Stages 1 and 2).
- **Warm-up.** `java-s04-l12` item `p1` (Day 62: a second digit loop on a copy of n).

**Watch**

Watch 1 · `w1` · main calls greet, then goes on (8 steps). Viz: stackFrames.

```java
public class Main {
    static void greet() {
        System.out.println("Hello");
        System.out.println("Welcome");
    }

    public static void main(String[] args) {
        System.out.println("Start");
        greet();
        System.out.println("End");
    }
}
```

Output:

```text
Start
Hello
Welcome
End
```

Notes:
- line 8, hit 1: "The program starts in main. greet is written above it, but it waits until it is called."
- line 2, hit 1: "greet(); calls greet: a new frame for greet goes on the stack, and its first line runs."
- line 5, hit 1: "greet is finished. Its frame is removed, and main goes on after the call."
- line 10, hit 1: "main carries on with the line after greet();."

Watch 2 · `w2` · One change: greet is called twice (12 steps). Viz: stackFrames.

```java
public class Main {
    static void greet() {
        System.out.println("Hello");
        System.out.println("Welcome");
    }

    public static void main(String[] args) {
        System.out.println("Start");
        greet();
        greet();
        System.out.println("End");
    }
}
```

Output:

```text
Start
Hello
Welcome
Hello
Welcome
End
```

Notes:
- line 2, hit 2: "The second call runs greet again from its first line, in a new frame."
- line 5, hit 2: "Written once, run twice: each call runs the whole method."

Watch 3 · `w3` · One change: no call, so greet never runs (4 steps). Viz: stackFrames.

```java
public class Main {
    static void greet() {
        System.out.println("Hello");
        System.out.println("Welcome");
    }

    public static void main(String[] args) {
        System.out.println("Start");
        System.out.println("End");
    }
}
```

Output:

```text
Start
End
```

Notes:
- line 9, hit 1: "Only Start and End. greet is declared but never called, so its lines never run."

**Predict**

`p1` · "What does this print?" Asks the output; input `choice`, review `w2`; 10 steps. Viz: stackFrames. Practises: a call runs the method's lines at that point and comes back; each call runs them again.

```java
public class Main {
    static void line() {
        System.out.println("---");
    }

    public static void main(String[] args) {
        System.out.println("A");
        line();
        System.out.println("B");
        line();
    }
}
```

Answer:

```text
A
---
B
---
```


Wrong answer 1:

```text
---
A
B
```

Why: "line is written first, but nothing in it runs until main calls it. Each call prints --- where the call is." Replay line 7, hit 1.

Wrong answer 2:

```text
A
B
---
---
```

Why: "A call runs the method right away, then main goes on. The first --- comes before B." Replay line 3, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 9 steps. Viz: stackFrames. Practises: print in a method does not end the line, so the next output goes on the same line.

```java
public class Main {
    static void dots() {
        System.out.print("..");
    }

    public static void main(String[] args) {
        dots();
        dots();
        System.out.println("!");
    }
}
```

Answer: `....!`.

Wrong answer 1: `..!`. Why: "dots is called twice, so .. is printed twice before the !." Replay line 3, hit 2.

Wrong answer 2: `.. ..!`. Why: "print adds no space and no line end: the second .. follows the first directly." Replay line 3, hit 2.

**Trace table**

`t1` · "One row each time line 5 runs. Write i and total right after it runs." Rows: each time line 5 runs (`line`) (6 rows, 32 steps). Columns: `i`, `total`. Given: the first row. Viz: stackFrames, iterationTable(line 4: i, total).

```java
public class Main {
    static void tally() {
        int total = 0;
        for (int i = 1; i <= 3; i++) {
            total = total + i;
        }
        System.out.println(total);
    }

    public static void main(String[] args) {
        tally();
        tally();
    }
}
```

| i | total |
|---|---|
| `1` | `1` |
| `2` | `3` |
| `3` | `6` |
| `1` | `1` |
| `2` | `3` |
| `3` | `6` |

Column why: `i`: "i goes 1, 2, 3, then starts at 1 again: the second call has its own i." `total`: "total starts at 0 in each call, so both calls end with 6."

**Planted bug (Fix)**

Story: "hr() should print a rule of four dashes on its own line. Called between headings, the next heading lands on the rule." Viz: stackFrames.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static void hr() {
    System.out.print("----");
}
```

Fixed: line 2: `System.out.println("----");`.

The fixed code:

```java
static void hr() {
    System.out.println("----");
}
```

bugWhy: "print does not end the line, so whatever came next went on the same line. The method must end its own line."

Tests:
Fix test 1: `Name, hr(), Age, hr()`. Driver: `System.out.println("Name"); hr(); System.out.println("Age"); hr();`. Expected:

```text
Name
----
Age
----
```

The planted bug prints:

```text
Name
----Age
----
```


Fix test 2: `hr()` [edge: one call]. Driver: `hr();`. Expected: `----`.
The planted bug passes this test.

Fix test 3: `hr() three times`. Driver: `hr(); hr(); hr();`. Expected:

```text
----
----
----
```

The planted bug prints `------------`.

**From scratch** (`functions`). Viz: stackFrames, iterationTable(line 3: i).

Prompt (one line each, at most 50 characters):

```text
Write a method named odds. Each time it is
called, it prints the odd numbers from 1 to 15
on one line, with a space between them, and
then ends the line.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `odds()` [example]. Driver: `odds();` → `1 3 5 7 9 11 13 15`

Test 2: `odds() twice` [edge: called twice]. Driver:

```java
odds();
odds();
```

Expected:

```text
1 3 5 7 9 11 13 15
1 3 5 7 9 11 13 15
```


Test 3: `text, then odds()` [edge: text before the call]. Driver:

```java
System.out.print("Odd: ");
odds();
```

Expected: `Odd: 1 3 5 7 9 11 13 15`.

Test 4: `odds(), then text`. Driver:

```java
odds();
System.out.println("done");
```

Expected:

```text
1 3 5 7 9 11 13 15
done
```


Test 5: `text, then odds() three times`. Driver:

```java
System.out.println("go");
odds();
odds();
odds();
```

Expected:

```text
go
1 3 5 7 9 11 13 15
1 3 5 7 9 11 13 15
1 3 5 7 9 11 13 15
```


Reference solution (the largest run is 90 steps):

```java
static void odds() {
    for (int i = 1; i <= 15; i += 2) {
        System.out.print(i + " ");
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `no-line-end`: line 5: `System.out.println();` → nothing (the text is removed). Fails tests 2, 4, 5. Why: "The calls run together on one line. print never ends the line: end it once, after the loop."
- `println-each`: line 3: `print(` → `println(`. Fails tests 1, 2, 3, 4, 5. Why: "Each number is on its own line. Print the numbers with print, then end the line once."
- `stops-at-13`: line 2: `i <= 15` → `i < 15`. Fails tests 1, 2, 3, 4, 5. Why: "15 is missing. i < 15 stops before 15, and 15 is odd too."
- `every-number`: line 2: `i += 2` → `i++`. Fails tests 1, 2, 3, 4, 5. Why: "The even numbers appear too. Count up by 2 from 1 to get only the odd ones."
- `starts-at-0`: line 2: `int i = 1` → `int i = 0`. Fails tests 1, 2, 3, 4, 5. Why: "The numbers are 0 2 4 and so on: starting at 0 and adding 2 gives the even ones."

Hint 1: "Write the header, then a loop from 1 to 15 that goes up by 2 and prints each number with print. End the line after the loop."

Hint 2 (the worked example): "The test calls odds twice. The first call prints 1, then 3, 5 and so on up to 15, all on one line, and then ends the line. The second call starts again at 1, on the next line."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a method with no parameters that only prints, and that each call runs again from its first line | p1, the Trace |
| a loop inside a method: it starts fresh on every call | the Trace |
| print inside the method, then one line end, so the next output starts a new line | p2, the Fix |
| counting up by 2 from 1 | plain use (Day 16) |
| typing the header `static void odds() {` | seen in Watch 1 to 3, p1, p2 and the Trace, and edited in the Fix; not typed before the Write (see "Unsure" in `PROGRESS.md`) |

---

### Day 64 · `java-s05-l02` · Parameters

- **Concept.** A parameter is a variable of the method that gets its value from the call. `static void stars(int n)` declares it; `stars(3)` starts the method with n = 3 in its new frame. With two parameters, the values go by position: the first value to the first parameter. The names in main do not matter.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: parameters, arguments matched by position, an expression as an argument. Known: calling a method (Day 63).
- **Warm-up.** `java-s05-l01` item `p2` (Day 63: print in a method called twice does not end the line).

**Watch**

Watch 1 · `w1` · A parameter takes its value from the call (36 steps). Viz: stackFrames, iterationTable(line 3: i).

```java
public class Main {
    static void stars(int n) {
        for (int i = 0; i < n; i++) {
            System.out.print("*");
        }
        System.out.println();
    }

    public static void main(String[] args) {
        stars(3);
        stars(5);
    }
}
```

Output:

```text
***
*****
```

Notes:
- line 2, hit 1: "stars(3) starts stars with n = 3. The parameter n is a variable in the new frame."
- line 6, hit 1: "The loop ran n = 3 times. Then the line ends."
- line 2, hit 2: "stars(5): the same code, now with n = 5 in a new frame."

Watch 2 · `w2` · Two parameters: the first value goes first (8 steps). Viz: stackFrames.

```java
public class Main {
    static void gap(int a, int b) {
        int d = a - b;
        System.out.println(a + " - " + b + " = " + d);
    }

    public static void main(String[] args) {
        int x = 9;
        int y = 4;
        gap(x, y);
    }
}
```

Output:

```text
9 - 4 = 5
```

Notes:
- line 2, hit 1: "The first value goes to the first parameter: a = 9, b = 4."
- line 3, hit 1: "d is gap's own variable: 9 - 4 = 5."

Watch 3 · `w3` · One change: the arguments swapped (8 steps). Viz: stackFrames.

```java
public class Main {
    static void gap(int a, int b) {
        int d = a - b;
        System.out.println(a + " - " + b + " = " + d);
    }

    public static void main(String[] args) {
        int x = 9;
        int y = 4;
        gap(y, x);
    }
}
```

Output:

```text
4 - 9 = -5
```

Notes:
- line 2, hit 1: "Now y comes first, so a = 4 and b = 9. Values go by position, not by name."
- line 4, hit 1: "4 - 9 = -5: swapping the arguments changed the answer."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 7 steps. Viz: stackFrames. Practises: arguments go to the parameters by position; the names in main do not matter.

```java
public class Main {
    static void show(int a, int b) {
        System.out.println(a - b);
    }

    public static void main(String[] args) {
        int a = 2;
        int b = 10;
        show(b, a);
    }
}
```

Answer: `8`.

Wrong answer 1: `-8`. Why: "Values go by position, not by name: show(b, a) puts 10 into a and 2 into b." Replay line 2, hit 1.

`p2` · "What does this print?" Asks the output; input `choice`, review `w1`; 27 steps. Viz: stackFrames. Practises: the parameter sets the number of rounds; an expression argument is worked out first.

```java
public class Main {
    static void count(int n) {
        for (int i = 1; i <= n; i++) {
            System.out.print(i);
        }
        System.out.println();
    }

    public static void main(String[] args) {
        count(2);
        count(2 + 1);
    }
}
```

Answer:

```text
12
123
```


Wrong answer 1:

```text
12
12
```

Why: "2 + 1 is worked out before the call, so n is 3 in the second call." Replay line 2, hit 2.

Wrong answer 2: `12123`. Why: "count ends its line after the loop, so each call prints its own line." Replay line 6, hit 1.

**Trace table**

`t1` · "One row each time area starts (line 2). Write w and h as that call gives them." Rows: each time line 2 runs (`line`) (4 rows, 15 steps). Columns: `w`, `h`. Given: the first row. Viz: stackFrames.

```java
public class Main {
    static void area(int w, int h) {
        System.out.println(w * h);
    }

    public static void main(String[] args) {
        area(2, 3);
        area(4, 1);
        int s = 5;
        area(s, s - 1);
        area(1 + 2, 2);
    }
}
```

| w | h |
|---|---|
| `2` | `3` |
| `4` | `1` |
| `5` | `4` |
| `3` | `2` |

Column why: `w`: "w gets the first value of each call: 2, 4, then s = 5, then 1 + 2 = 3." `h`: "h gets the second value. s - 1 is worked out first, so it is 4."

**Planted bug (Fix)**

Story: "dashes(n) should print a line of n dashes. Every call prints 5, whatever n is." Viz: stackFrames, iterationTable(line 3: i).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static void dashes(int n) {
    for (int i = 0; i < 5; i++) {
        System.out.print("-");
    }
    System.out.println();
}
```

Fixed: line 2: `for (int i = 0; i < n; i++) {`.

The fixed code:

```java
static void dashes(int n) {
    for (int i = 0; i < n; i++) {
        System.out.print("-");
    }
    System.out.println();
}
```

bugWhy: "The loop counted to 5, not to n, so the value passed in was never used. Use the parameter where the number changes."

Tests:
Fix test 1: `dashes(3)`. Driver: `dashes(3);`. Expected: `---`.
The planted bug prints `-----`.

Fix test 2: `dashes(5)`. Driver: `dashes(5);`. Expected: `-----`.
The planted bug passes this test.

Fix test 3: `dashes(1), dashes(2)` [edge: one dash]. Driver: `dashes(1); dashes(2);`. Expected:

```text
-
--
```

The planted bug prints:

```text
-----
-----
```


**From scratch** (`functions`). Viz: stackFrames, iterationTable(line 3: i).

Prompt (one line each, at most 50 characters):

```text
Write a method named multiples. It is given a
number n and a count, and prints the first
count multiples of n on one line. For 3 and 4
it prints 3 6 9 12.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `multiples(3, 4)` [example]. Driver: `multiples(3, 4);` → `3 6 9 12`

Test 2: `multiples(5, 1)` [edge: one multiple]. Driver: `multiples(5, 1);` → `5`

Test 3: `multiples(7, 0)` [edge: a count of 0]. Driver: `multiples(7, 0);` → nothing

Test 4: `multiples(4, 3)`. Driver: `multiples(4, 3);` → `4 8 12`

Test 5: `multiples(1, 6)`. Driver: `multiples(1, 6);` → `1 2 3 4 5 6`

Test 6: `multiples(2, 3), multiples(10, 2)`. Driver:

```java
multiples(2, 3);
multiples(10, 2);
```

Expected:

```text
2 4 6
10 20
```


Reference solution (the largest run is 27 steps):

```java
static void multiples(int n, int count) {
    for (int i = 1; i <= count; i++) {
        System.out.print(n * i + " ");
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `swapped`: line 1: `int n, int count` → `int count, int n`. Fails tests 1, 2, 3, 4, 5, 6. Why: "multiples(3, 4) printed 4 8 12. The first value is n and the second the count: keep the parameters in that order."
- `one-short`: line 2: `i <= count` → `i < count`. Fails tests 1, 2, 4, 5, 6. Why: "One multiple is missing. Count from 1 up to and including count."
- `adds`: line 3: `n * i` → `n + i`. Fails tests 1, 2, 4, 5, 6. Why: "The numbers go up by 1. A multiple of n is n times 1, n times 2, and so on."
- `from-zero`: line 2: `int i = 1` → `int i = 0`. Fails tests 1, 2, 3, 4, 5, 6. Why: "The list starts with 0 and has one number too many. The first multiple is n itself, n times 1."
- `no-line-end`: line 5: `System.out.println();` → nothing (the text is removed). Fails test 6. Why: "Two calls ran together on one line. End the line once, after the loop."

Hint 1: "The header has two parameters, n first and the count second. A loop runs count times and prints n times the round number."

Hint 2 (the worked example): "n is 3 and the count is 4. Round 1 prints 3 x 1 = 3, round 2 prints 6, round 3 prints 9 and round 4 prints 12. Then the line ends: 3 6 9 12."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a method with two parameters, in the order the prompt names them | p1, the Trace |
| the parameter as the number of rounds | the Fix, p2 |
| n times the round number | plain use (Day 15) |
| print in the loop and one line end after it, inside the method | plain use (Day 63) |

---

### Day 65 · `java-s05-l03` · Return values

- **Concept.** `static int square(int x)` gives back a whole number: `return x * x;` hands the value to the caller, and the call is replaced by it. `return` also ends the method at once, so a `return` inside a loop stops the loop too.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: a return type, `return` with a value, a call used as a value, `return` ending the method. Known: parameters (Day 64).
- **Warm-up.** `java-s05-l02` item `p1` (Day 64: arguments go by position).

**Watch**

Watch 1 · `w1` · square gives back a value (8 steps). Viz: stackFrames.

```java
public class Main {
    static int square(int x) {
        int result = x * x;
        return result;
    }

    public static void main(String[] args) {
        int a = 3;
        int b = square(a);
        System.out.println(b);
    }
}
```

Output:

```text
9
```

Notes:
- line 2, hit 1: "square(a) starts square with x = 3. int before square means it gives back a whole number."
- line 4, hit 1: "return hands 9 back to main, and square's frame is removed."
- line 9, hit 1: "The call is replaced by the value that came back: b = 9."

Watch 2 · `w2` · One change: two calls in one line (11 steps). Viz: stackFrames.

```java
public class Main {
    static int square(int x) {
        int result = x * x;
        return result;
    }

    public static void main(String[] args) {
        int a = 3;
        int b = square(a) + square(2);
        System.out.println(b);
    }
}
```

Output:

```text
13
```

Notes:
- line 2, hit 2: "square(2) starts only after square(3) has given back 9."
- line 9, hit 1: "b = 9 + 4 = 13: each call is replaced by its value."

Watch 3 · `w3` · return ends the method (10 steps). Viz: stackFrames.

```java
public class Main {
    static int bigger(int a, int b) {
        if (a > b) {
            return a;
        }
        return b;
    }

    public static void main(String[] args) {
        System.out.println(bigger(7, 3));
        System.out.println(bigger(2, 8));
    }
}
```

Output:

```text
7
8
```

Notes:
- line 4, hit 1: "7 > 3, so return a gives back 7. The method ends here: return b never runs."
- line 6, hit 1: "2 > 8 is false, so it goes on to return b and gives back 8."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`; 9 steps. Viz: stackFrames. Practises: a returned value stored in a variable and passed on to the next call.

```java
public class Main {
    static int twice(int n) {
        return n * 2;
    }

    public static void main(String[] args) {
        int x = twice(3);
        int y = twice(x);
        System.out.println(x + y);
    }
}
```

Answer: `18`.

Wrong answer 1: `12`. Why: "y = twice(x) is given x, which is 6 by then. So y is 12, and 6 + 12 = 18." Replay line 2, hit 2.

Wrong answer 2: `6`. Why: "6 is x alone. y = twice(6) is 12, and x + y adds both." Replay line 9, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 11 steps. Viz: stackFrames. Practises: `return` inside a loop ends the loop and the method.

```java
public class Main {
    static int first(int n) {
        for (int d = 2; d <= n; d++) {
            if (n % d == 0) {
                return d;
            }
        }
        return n;
    }

    public static void main(String[] args) {
        System.out.println(first(15));
    }
}
```

Answer: `3`.

Wrong answer 1: `5`. Why: "return ends the method at the first d that divides 15. That is 3; the loop never gets to 5." Replay line 5, hit 1.

Wrong answer 2: `15`. Why: "The last line runs only if no d divides n. 3 divides 15, so return d ends the method first." Replay line 5, hit 1.

**Trace table**

`t1` · "One row each time line 4 runs. Write price and tax just before it gives back price + tax." Rows: each time line 4 runs (`line`) (4 rows, 20 steps). Columns: `price`, `tax`. Given: the first row. Viz: stackFrames.

```java
public class Main {
    static int addTax(int price) {
        int tax = price / 10;
        return price + tax;
    }

    public static void main(String[] args) {
        int p = 100;
        p = addTax(p);
        p = addTax(p);
        p = addTax(p);
        p = addTax(p);
        System.out.println(p);
    }
}
```

| price | tax |
|---|---|
| `100` | `10` |
| `110` | `11` |
| `121` | `12` |
| `133` | `13` |

Column why: `price`: "price is what main passed: the value the last call gave back, stored in p." `tax`: "tax is price / 10 without the fraction: 121 / 10 is 12."

**Planted bug (Fix)**

Story: "countEven(n) should give back how many of the numbers 1 to n are even: 3 for 6. It gives back 1." Viz: stackFrames, iterationTable(line 4: i, count).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int countEven(int n) {
    int count = 0;
    for (int i = 1; i <= n; i++) {
        if (i % 2 == 0) {
            count = count + 1;
            return count;
        }
    }
    return count;
}
```

Fixed: line 6 (`return count;`) is removed.

The fixed code:

```java
static int countEven(int n) {
    int count = 0;
    for (int i = 1; i <= n; i++) {
        if (i % 2 == 0) {
            count = count + 1;
        }
    }
    return count;
}
```

bugWhy: "return ends the method at once, so it stopped at the first even number. Give the count back once, after the loop."

Tests:
Fix test 1: `countEven(6)`. Driver: `System.out.println(countEven(6));`. Expected: `3`.
The planted bug prints `1`.

Fix test 2: `countEven(1)` [edge: no even number]. Driver: `System.out.println(countEven(1));`. Expected: `0`.
The planted bug passes this test.

Fix test 3: `countEven(9) + countEven(4)`. Driver: `System.out.println(countEven(9) + countEven(4));`. Expected: `6`.
The planted bug prints `2`.

**From scratch** (`functions`). Viz: stackFrames, iterationTable(line 4: i, sum).

Prompt (one line each, at most 50 characters):

```text
Write a method named sumOfSquares. It is given
a whole number n and gives back
1 x 1 + 2 x 2 + ... + n x n, so 14 for 3.
It prints nothing.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `sumOfSquares(3)` [example]. Driver: `System.out.println(sumOfSquares(3));` → `14`

Test 2: `sumOfSquares(1)` [edge: n is 1]. Driver: `System.out.println(sumOfSquares(1));` → `1`

Test 3: `sumOfSquares(0)` [edge: n is 0]. Driver: `System.out.println(sumOfSquares(0));` → `0`

Test 4: `sumOfSquares(5)`. Driver: `System.out.println(sumOfSquares(5));` → `55`

Test 5: `sumOfSquares(2) + sumOfSquares(3)`. Driver: `System.out.println(sumOfSquares(2) + sumOfSquares(3));` → `19`

Test 6: `sumOfSquares(4) x 2`. Driver:

```java
int s = sumOfSquares(4);
System.out.println(s * 2);
```

Expected: `60`.

Reference solution (the largest run is 28 steps):

```java
static int sumOfSquares(int n) {
    int sum = 0;
    for (int i = 1; i <= n; i++) {
        sum = sum + i * i;
    }
    return sum;
}
```

Mutants (line numbers count the solution's lines from 1):

- `return-in-loop`: line 4: `i * i;` → `i * i; return sum;`. Fails tests 1, 4, 5, 6. Why: "It gives back 1 for every n above 0. return ends the method in the first round: give the sum back after the loop."
- `no-square`: line 4: `i * i` → `i`. Fails tests 1, 4, 5, 6. Why: "It gives back 1 + 2 + 3 for 3. Add the square of each number, i times i."
- `assign`: line 4: `sum = sum + i * i` → `sum = i * i`. Fails tests 1, 4, 5, 6. Why: "Only the last square comes back. Add each square to the sum; do not replace it."
- `one-short`: line 3: `i <= n` → `i < n`. Fails tests 1, 2, 4, 5, 6. Why: "The last square is missing: 3 gives back 5. Go up to and including n."

Hint 1: "Start a sum at 0, add the square of each number from 1 to n in a loop, and give the sum back after the loop."

Hint 2 (the worked example): "n is 3. The sum starts at 0. Add 1 x 1 to get 1, then 2 x 2 to get 5, then 3 x 3 to get 14. The loop is over, so give back 14."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a method that gives back a whole number: int in the header, return with the value | p1, the Trace, the Fix |
| return once, after the loop; a return inside the loop ends it early | p2, the Fix |
| the caller uses the value in an expression or stores it | p1, the Trace |
| a running sum of i x i | plain use (Day 14's running sum, Day 23's `i * i`) |

---

### Day 66 · `java-s05-l04` · Printing is not returning

- **Concept.** A method that prints shows a value on the screen but gives nothing back: main cannot use it. A method that returns gives the value to main, which can store it, compute with it or print it. A method that returns should not print as well: its caller decides what is shown. A returned value that the caller does not store is lost.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: `void` that prints against `int` that returns; a value thrown away by the caller. Known: return values (Day 65).
- **Warm-up.** `java-s05-l03` item `p2` (Day 65: return inside a loop ends the method).

**Watch**

Watch 1 · `w1` · A void method prints; main gets nothing (8 steps). Viz: stackFrames.

```java
public class Main {
    static void showDouble(int n) {
        System.out.println(n * 2);
    }

    public static void main(String[] args) {
        showDouble(5);
        showDouble(7);
    }
}
```

Output:

```text
10
14
```

Notes:
- line 3, hit 1: "showDouble prints 10 on the screen. void: nothing is given back to main."
- line 4, hit 2: "main has no value from either call. It could not add 1 to them."

Watch 2 · `w2` · A method that returns; main uses the value (6 steps). Viz: stackFrames.

```java
public class Main {
    static int doubled(int n) {
        return n * 2;
    }

    public static void main(String[] args) {
        int d = doubled(5);
        System.out.println(d + 1);
    }
}
```

Output:

```text
11
```

Notes:
- line 3, hit 1: "doubled gives 10 back to main and prints nothing."
- line 8, hit 1: "main has the value, so it can add 1 before printing: 11."

Watch 3 · `w3` · One change: the method prints too (7 steps). Viz: stackFrames.

```java
public class Main {
    static int doubled(int n) {
        System.out.println(n * 2);
        return n * 2;
    }

    public static void main(String[] args) {
        int d = doubled(5);
        System.out.println(d + 1);
    }
}
```

Output:

```text
10
11
```

Notes:
- line 3, hit 1: "Now the method prints 10 as well. main did not ask for that line."
- line 9, hit 1: "The output is 10 and 11. A method that gives back a value leaves printing to its caller."

**Predict**

`p1` · "What does this print?" Asks the output; input `choice`, review `w3`; 7 steps. Viz: stackFrames. Practises: a method that prints and returns shows its value as well as giving it back.

```java
public class Main {
    static int add(int a, int b) {
        System.out.println(a + b);
        return a + b;
    }

    public static void main(String[] args) {
        int s = add(2, 3);
        System.out.println(s * 10);
    }
}
```

Answer:

```text
5
50
```


Wrong answer 1: `50`. Why: "add prints a + b itself before it returns, so 5 comes out first." Replay line 3, hit 1.

Wrong answer 2:

```text
50
5
```

Why: "add runs before s is set, so its print comes before main's." Replay line 3, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 6 steps. Viz: stackFrames. Practises: a returned value that the caller does not store is lost.

```java
public class Main {
    static int triple(int n) {
        return n * 3;
    }

    public static void main(String[] args) {
        int x = 4;
        triple(x);
        System.out.println(x);
    }
}
```

Answer: `4`.

Wrong answer 1: `12`. Why: "triple gives back 12, but main does not store it anywhere. x is still 4." Replay line 9, hit 1.

**Trace table**

`t1` · "One row each time line 4 runs. Write n and h just before half gives h back." Rows: each time line 4 runs (`line`) (3 rows, 15 steps). Columns: `n`, `h`. Given: the first row. Viz: stackFrames.

```java
public class Main {
    static int half(int n) {
        int h = n / 2;
        return h;
    }

    public static void main(String[] args) {
        int x = half(50);
        int y = half(x);
        int z = half(x + y);
        System.out.println(x + y + z);
    }
}
```

| n | h |
|---|---|
| `50` | `25` |
| `25` | `12` |
| `37` | `18` |

Column why: `n`: "n is what the call passed: 50, then x = 25, then x + y = 37." `h`: "h is n / 2 without the fraction: 25 / 2 is 12."

**Planted bug (Fix)**

Story: "minutes(hours) should give back the minutes in that many hours, for main to use. Extra numbers appear in the output." Viz: stackFrames.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int minutes(int hours) {
    int m = hours * 60;
    System.out.println(m);
    return m;
}
```

Fixed: line 3 (`System.out.println(m);`) is removed.

The fixed code:

```java
static int minutes(int hours) {
    int m = hours * 60;
    return m;
}
```

bugWhy: "The method printed its result as well as giving it back. main prints what it needs; the method only returns the value."

Tests:
Fix test 1: `minutes(2) + 30`. Driver: `System.out.println(minutes(2) + 30);`. Expected: `150`.
The planted bug prints:

```text
120
150
```


Fix test 2: `minutes(3) - minutes(1)`. Driver: `int a = minutes(1); int b = minutes(3); System.out.println(b - a);`. Expected: `120`.
The planted bug prints:

```text
60
180
120
```


Fix test 3: `minutes(5), value not used` [edge: nothing printed]. Driver: `minutes(5);`. Expected: nothing.
The planted bug prints `300`.

**From scratch** (`functions`). Viz: stackFrames, digitPeel(n).

Prompt (one line each, at most 50 characters):

```text
Write a method named trailingZeros. It is given
a whole number above 0 and gives back how many
zeros it ends with: 2 for 1200. It prints
nothing.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `trailingZeros(1200)` [example]. Driver: `System.out.println(trailingZeros(1200));` → `2`

Test 2: `trailingZeros(7)` [edge: no zeros]. Driver: `System.out.println(trailingZeros(7));` → `0`

Test 3: `trailingZeros(1000)` [edge: only zeros after the 1]. Driver: `System.out.println(trailingZeros(1000));` → `3`

Test 4: `trailingZeros(40100)` [edge: a zero in the middle]. Driver: `System.out.println(trailingZeros(40100));` → `2`

Test 5: `trailingZeros(5) + trailingZeros(90)`. Driver: `System.out.println(trailingZeros(5) + trailingZeros(90));` → `1`

Test 6: `trailingZeros(250000) x 10`. Driver:

```java
int z = trailingZeros(250000);
System.out.println(z * 10);
```

Expected: `40`.

Reference solution (the largest run is 20 steps):

```java
static int trailingZeros(int n) {
    int count = 0;
    while (n % 10 == 0) {
        count = count + 1;
        n = n / 10;
    }
    return count;
}
```

Mutants (line numbers count the solution's lines from 1):

- `prints-too`: line 7: `return count;` → `System.out.println(count); return count;`. Fails tests 1, 2, 3, 4, 5, 6. Why: "Each count is shown twice. The method should only give the count back; the caller prints it."
- `if-once`: line 3: `while` → `if`. Fails tests 1, 3, 4, 6. Why: "No answer is above 1. if checks only once; keep going while the last digit is 0."
- `every-digit`: line 3: `n % 10 == 0` → `n > 0`. Fails tests 1, 2, 3, 4, 5, 6. Why: "It counts every digit, not only the zeros at the end. Go on only while the last digit is 0."
- `count-from-1`: line 2: `int count = 0` → `int count = 1`. Fails tests 1, 2, 3, 4, 5, 6. Why: "Every answer is 1 too many. Start the count at 0."

Hint 1: "While the last digit is 0, count it and drop it. Give the count back after the loop; do not print it."

Hint 2 (the worked example): "n is 1200. Its last digit is 0, so the count is 1 and n becomes 120. The last digit is 0 again: the count is 2 and n is 12. The last digit is 2, so stop and give back 2."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| give the value back and print nothing in the method | p1, the Fix |
| the caller uses the value; a value it does not store is lost | p2, the Trace |
| a loop while the last digit is 0, dropping it each round | plain use (Day 52's `n % 10` and `n / 10` in a loop) |

---

### Day 67 · `java-s05-l05` · Choosing a signature

- **Concept.** The header says what goes in and what comes out. The return type comes from the answer: `int` for a whole number, `double` when it can have a fraction, `boolean` for yes or no, `String` for text, `void` when the method only prints. The parameter types come from the inputs. A `double` return type does not save a fraction that int division has already dropped.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: `double`, `boolean` and `String` as return types, a `boolean` parameter. Known: `int` return values (Day 65), int division and `2.0` (Day 4).
- **Warm-up.** `java-s05-l04` item `p2` (Day 66: a returned value that is not stored is lost).

**Watch**

Watch 1 · `w1` · double: an answer with a fraction (5 steps). Viz: stackFrames.

```java
public class Main {
    static double average(int a, int b) {
        return (a + b) / 2.0;
    }

    public static void main(String[] args) {
        System.out.println(average(3, 4));
    }
}
```

Output:

```text
3.5
```

Notes:
- line 2, hit 1: "double before average: it gives back a number that can have a fraction."
- line 3, hit 1: "(3 + 4) / 2.0 is 3.5. Dividing by 2.0 keeps the fraction."

Watch 2 · `w2` · One change: / 2 instead of / 2.0 (5 steps). Viz: stackFrames.

```java
public class Main {
    static double average(int a, int b) {
        return (a + b) / 2;
    }

    public static void main(String[] args) {
        System.out.println(average(3, 4));
    }
}
```

Output:

```text
3.0
```

Notes:
- line 3, hit 1: "(3 + 4) / 2 is int division: 3. The double return type cannot bring the .5 back."
- line 7, hit 1: "It prints 3.0: the right type, but the fraction was lost before it."

Watch 3 · `w3` · boolean for yes or no, String for text (14 steps). Viz: stackFrames.

```java
public class Main {
    static boolean isEven(int n) {
        return n % 2 == 0;
    }

    static String size(int n) {
        if (n < 10) {
            return "small";
        }
        return "big";
    }

    public static void main(String[] args) {
        System.out.println(isEven(6) + " " + isEven(7));
        System.out.println(size(4) + " " + size(40));
    }
}
```

Output:

```text
true false
small big
```

Notes:
- line 3, hit 1: "boolean: the answer is true or false. 6 % 2 == 0 is true."
- line 6, hit 1: "String: the answer is a piece of text, "small" or "big"."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 8 steps. Viz: stackFrames. Practises: a double return value keeps its fraction when the division is by a double.

```java
public class Main {
    static double half(int n) {
        return n / 2.0;
    }

    public static void main(String[] args) {
        double h = half(7);
        System.out.println(h + half(1));
    }
}
```

Answer: `4.0`.

Wrong answer 1: `3.0`. Why: "n / 2.0 keeps the fraction: 3.5 and 0.5, so the sum is 4.0." Replay line 3, hit 1.

Wrong answer 2: `4`. Why: "Adding two doubles gives a double, and a double prints with .0: 4.0." Replay line 8, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 9 steps. Viz: stackFrames. Practises: a boolean parameter, tested with if.

```java
public class Main {
    static int price(int n, boolean member) {
        if (member) {
            return n * 8;
        }
        return n * 10;
    }

    public static void main(String[] args) {
        System.out.println(price(3, true) + " " + price(3, false));
    }
}
```

Answer: `24 30`.

Wrong answer 1: `30 24`. Why: "true goes to member in the first call, so it takes the member price: 3 x 8 = 24." Replay line 4, hit 1.

Wrong answer 2: `24 24`. Why: "In the second call member is false, so the if is skipped and it gives back 3 x 10." Replay line 6, hit 1.

**Trace table**

`t1` · "One row each time line 4 runs. Write km, days and avg just before avg is given back." Rows: each time line 4 runs (`line`) (3 rows, 13 steps). Columns: `km`, `days`, `avg`. Given: the first row. Viz: stackFrames.

```java
public class Main {
    static double perDay(int km, int days) {
        double avg = km * 1.0 / days;
        return avg;
    }

    public static void main(String[] args) {
        double total = perDay(10, 4) + perDay(9, 3) + perDay(7, 2);
        System.out.println(total);
    }
}
```

| km | days | avg |
|---|---|---|
| `10` | `4` | `2.5` |
| `9` | `3` | `3.0` |
| `7` | `2` | `3.5` |

Column why: `km`: "km gets the first value of each call: 10, 9, 7." `days`: "days gets the second: 4, 3, 2." `avg`: "km * 1.0 is a double first, so the division keeps the fraction: 10 / 4 gives 2.5."

**Planted bug (Fix)**

Story: "average(a, b, c) should give back the average of three whole numbers, with its fraction. For 1, 1 and 2 it gives back 1.0." Viz: stackFrames.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static double average(int a, int b, int c) {
    double avg = (a + b + c) / 3;
    return avg;
}
```

Fixed: line 2: `double avg = (a + b + c) / 3.0;`.

The fixed code:

```java
static double average(int a, int b, int c) {
    double avg = (a + b + c) / 3.0;
    return avg;
}
```

bugWhy: "a + b + c and 3 are both int, so / dropped the fraction before it was stored in the double. Divide by 3.0."

Tests:
Fix test 1: `average(1, 1, 2)`. Driver: `System.out.println(average(1, 1, 2));`. Expected: `1.3333333333333333`.
The planted bug prints `1.0`.

Fix test 2: `average(2, 4, 6)` [edge: a whole average]. Driver: `System.out.println(average(2, 4, 6));`. Expected: `4.0`.
The planted bug passes this test.

Fix test 3: `average(1, 2, 4)`. Driver: `System.out.println(average(1, 2, 4));`. Expected: `2.3333333333333335`.
The planted bug prints `2.0`.

**From scratch** (`functions`). Viz: stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a method named fare. It is given a
distance in whole km and whether it is night,
and gives back the taxi fare: 2.5 per km, and
1.5 times that at night.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `fare(10, true)` [example]. Driver: `System.out.println(fare(10, true));` → `37.5`

Test 2: `fare(10, false)`. Driver: `System.out.println(fare(10, false));` → `25.0`

Test 3: `fare(0, true)` [edge: no distance]. Driver: `System.out.println(fare(0, true));` → `0.0`

Test 4: `fare(3, false)` [edge: an odd number of km]. Driver: `System.out.println(fare(3, false));` → `7.5`

Test 5: `fare(1, true)`. Driver: `System.out.println(fare(1, true));` → `3.75`

Test 6: `fare(4, false) + fare(4, true)`. Driver:

```java
double day = fare(4, false);
double night = fare(4, true);
System.out.println(day + night);
```

Expected: `25.0`.

Reference solution (the largest run is 12 steps):

```java
static double fare(int km, boolean night) {
    double cost = km * 2.5;
    if (night) {
        cost = cost * 1.5;
    }
    return cost;
}
```

Mutants (line numbers count the solution's lines from 1):

- `int-division`: line 2: `km * 2.5` → `km * 5 / 2`. Fails tests 4, 5. Why: "Odd distances lose their half: 3 km gave 7.0. km * 5 / 2 is int division; multiply by 2.5."
- `night-adds`: line 4: `cost * 1.5` → `cost + 1.5`. Fails tests 1, 3, 5, 6. Why: "At night the fare is 1.5 times as much, not 1.5 more."
- `night-inverted`: line 3: `if (night)` → `if (!night)`. Fails tests 1, 2, 4, 5. Why: "The higher fare came out by day. It is for the calls where night is true."
- `night-per-km`: line 4: `cost * 1.5` → `km * 1.5`. Fails tests 1, 5, 6. Why: "At night the fare became 1.5 per km. It is the day fare, km x 2.5, times 1.5."

Hint 1: "The answer can have a fraction, so the method gives back a double; the night input is true or false. Work out km x 2.5, and at night multiply that by 1.5."

Hint 2 (the worked example): "The distance is 10 and it is night. 10 x 2.5 = 25.0. At night that is 25.0 x 1.5 = 37.5, so give back 37.5."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a double return type, chosen because the answer can have a fraction | p1, the Trace, the Fix |
| int division drops the fraction; multiply or divide by a double | the Fix, the Trace |
| a boolean parameter, tested with if | p2 |
| the parameter types from the inputs: a whole number and a yes or no | p2, the Trace |

---

### Day 68 · `java-s05-l06` · Scope

- **Concept.** A variable lives in the frame of the method that declares it. main cannot see a method's variables, and the method cannot see main's, so both can have a variable named `total` without touching each other. A variable declared inside a loop's braces lives only for one round: each round makes it again. A method's variables start again on every call.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: each frame has its own variables; the same name in two methods; a variable declared inside a loop is made again each round. Known: return values (Day 65), storing a returned value (Day 66).
- **Warm-up.** `java-s05-l05` item `p1` (Day 67: a double return value keeps its fraction).

**Watch**

Watch 1 · `w1` · Two variables named total (7 steps). Viz: stackFrames.

```java
public class Main {
    static int bonus(int score) {
        int total = score + 50;
        return total;
    }

    public static void main(String[] args) {
        int total = 100;
        bonus(total);
        System.out.println(total);
    }
}
```

Output:

```text
100
```

Notes:
- line 2, hit 1: "bonus has its own frame. Its score and total are not main's."
- line 3, hit 1: "This total is bonus's own: 150. main's total, in the frame below, is still 100."
- line 10, hit 1: "bonus's total went with its frame, and the 150 was not stored. main prints 100."

Watch 2 · `w2` · One change: main stores what comes back (8 steps). Viz: stackFrames.

```java
public class Main {
    static int bonus(int score) {
        int total = score + 50;
        return total;
    }

    public static void main(String[] args) {
        int total = 100;
        total = bonus(total);
        System.out.println(total);
    }
}
```

Output:

```text
150
```

Notes:
- line 9, hit 1: "main stores the value that came back. A method passes a value out with return."

Watch 3 · `w3` · A variable declared inside the loop starts again (22 steps). Viz: stackFrames, iterationTable(line 3: i, count).

```java
public class Main {
    static void tick(int times) {
        for (int i = 0; i < times; i++) {
            int count = 0;
            count = count + 1;
            System.out.print(count + " ");
        }
        System.out.println();
    }

    public static void main(String[] args) {
        tick(3);
    }
}
```

Output:

```text
1 1 1
```

Notes:
- line 4, hit 2: "count is declared inside the loop, so each round makes a new count at 0."
- line 8, hit 1: "It printed 1 1 1. After the loop, count and i are gone: they live only inside its braces."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 8 steps. Viz: stackFrames. Practises: the same name in two frames: two different variables.

```java
public class Main {
    static int square(int n) {
        int result = n * n;
        return result;
    }

    public static void main(String[] args) {
        int result = 7;
        int n = square(3);
        System.out.println(result + " " + n);
    }
}
```

Answer: `7 9`.

Wrong answer 1: `9 9`. Why: "square's result is its own variable. main's result is still 7." Replay line 10, hit 1.

Wrong answer 2: `7 3`. Why: "main's n gets what square gives back, 9. The n = 3 was square's own." Replay line 9, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 15 steps. Viz: stackFrames. Practises: a method's variables start again on every call.

```java
public class Main {
    static int next() {
        int c = 0;
        c = c + 1;
        return c;
    }

    public static void main(String[] args) {
        System.out.println(next() + next() + next());
    }
}
```

Answer: `3`.

Wrong answer 1: `6`. Why: "c does not remember: each call makes a new c that starts at 0, so every call gives back 1." Replay line 3, hit 2.

**Trace table**

`t1` · "One row each time line 5 runs. Write the i and p of powerOfTwo right after it runs." Rows: each time line 5 runs (`line`) (4 rows, 22 steps). Columns: `i`, `p`. Given: the first row. Viz: stackFrames, iterationTable(line 4: i, p).

```java
public class Main {
    static int powerOfTwo(int k) {
        int p = 1;
        for (int i = 1; i <= k; i++) {
            p = p * 2;
        }
        return p;
    }

    public static void main(String[] args) {
        int i = 9;
        int p = powerOfTwo(4);
        System.out.println(i + " " + p);
    }
}
```

| i | p |
|---|---|
| `1` | `2` |
| `2` | `4` |
| `3` | `8` |
| `4` | `16` |

Column why: `i`: "This i is the loop's, in powerOfTwo's frame. main's i stays 9 all along." `p`: "This p doubles each round. main's p gets a value only when 16 comes back."

**Planted bug (Fix)**

Story: "runningTotals(n) should print the running sums of 1 to n: 1 3 6 10 for 4. It prints 1 2 3 4." Viz: stackFrames, iterationTable(line 3: i, sum).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static void runningTotals(int n) {
    for (int i = 1; i <= n; i++) {
        int sum = 0;
        sum = sum + i;
        System.out.print(sum + " ");
    }
    System.out.println();
}
```

Fixed: a new line after line 1: `int sum = 0;`; line 3 (`int sum = 0;`) is removed.

The fixed code:

```java
static void runningTotals(int n) {
    int sum = 0;
    for (int i = 1; i <= n; i++) {
        sum = sum + i;
        System.out.print(sum + " ");
    }
    System.out.println();
}
```

bugWhy: "sum was declared inside the loop, so each round made a new sum at 0. Declare it before the loop so it lives through every round."

Tests:
Fix test 1: `runningTotals(4)`. Driver: `runningTotals(4);`. Expected: `1 3 6 10`.
The planted bug prints `1 2 3 4`.

Fix test 2: `runningTotals(1)` [edge: one number]. Driver: `runningTotals(1);`. Expected: `1`.
The planted bug passes this test.

Fix test 3: `runningTotals(6)`. Driver: `runningTotals(6);`. Expected: `1 3 6 10 15 21`.
The planted bug prints `1 2 3 4 5 6`.

**From scratch** (`functions`). Viz: stackFrames, digitPeel(n).

Prompt (one line each, at most 50 characters):

```text
Write a method named digitProduct. It is given
a whole number above 0 and gives back the
product of its digits: 24 for 234 (2 x 3 x 4).
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `digitProduct(234)` [example]. Driver: `System.out.println(digitProduct(234));` → `24`

Test 2: `digitProduct(7)` [edge: one digit]. Driver: `System.out.println(digitProduct(7));` → `7`

Test 3: `digitProduct(105)` [edge: a zero digit]. Driver: `System.out.println(digitProduct(105));` → `0`

Test 4: `digitProduct(1111)`. Driver: `System.out.println(digitProduct(1111));` → `1`

Test 5: `digitProduct(99)`. Driver: `System.out.println(digitProduct(99));` → `81`

Test 6: `digitProduct(n), then n`. Driver:

```java
int n = 352;
int p = digitProduct(n);
System.out.println(p + " " + n);
```

Expected: `30 352`.

Reference solution (the largest run is 19 steps):

```java
static int digitProduct(int n) {
    int product = 1;
    while (n > 0) {
        product = product * (n % 10);
        n = n / 10;
    }
    return product;
}
```

Mutants (line numbers count the solution's lines from 1):

- `starts-at-0`: line 2: `int product = 1` → `int product = 0`. Fails tests 1, 2, 4, 5, 6. Why: "Every answer is 0. A product starts at 1; starting at 0 keeps it at 0."
- `no-brackets`: line 4: `product * (n % 10)` → `product * n % 10`. Fails tests 1, 5, 6. Why: "product * n % 10 multiplies by all of n first, then keeps the last digit. Put n % 10 in brackets."
- `adds`: line 4: `product * (n % 10)` → `product + (n % 10)`. Fails tests 1, 2, 3, 4, 5, 6. Why: "It adds the digits to 1: 234 gave back 10. Multiply the product by each digit."
- `skips-first`: line 3: `n > 0` → `n > 9`. Fails tests 1, 2, 5, 6. Why: "The first digit is left out. Go on while n is above 0."

Hint 1: "Start the product at 1. While n is above 0, multiply the product by the last digit and drop that digit. Give the product back."

Hint 2 (the worked example): "n is 234. The product starts at 1. The last digit is 4: 1 x 4 = 4, and n becomes 23. Then 4 x 3 = 12, and n is 2. Then 12 x 2 = 24, and n is 0. Give back 24."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a running value declared before the loop, so it lasts through every round | the Fix, p2 |
| the parameter n is the method's own: taking it apart leaves main's n as it was | p1, the Trace |
| a product that starts at 1 | plain use (Day 22), the Trace |
| peeling digits with `n % 10` and `n / 10` | plain use (Day 52) |

---

### Day 69 · `java-s05-l07` · Pass-by-value

- **Concept.** A call copies the value of each argument into the parameter. The method can change its parameter, but that changes only the copy: main's variable keeps its value. So a swap method cannot swap main's variables. To change main's variable, the method returns the new value and main stores it: `k = addOne(k);`.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: a parameter is a copy; changing it does not change the caller's variable; `k = f(k);` to change it. Known: scope (Day 68).
- **Warm-up.** `java-s05-l06` item `p1` (Day 68: the same name in two frames).

**Watch**

Watch 1 · `w1` · swap swaps only its copies (11 steps). Viz: stackFrames.

```java
public class Main {
    static void swap(int a, int b) {
        int t = a;
        a = b;
        b = t;
        System.out.println("in swap: " + a + " " + b);
    }

    public static void main(String[] args) {
        int x = 1;
        int y = 2;
        swap(x, y);
        System.out.println("in main: " + x + " " + y);
    }
}
```

Output:

```text
in swap: 2 1
in main: 1 2
```

Notes:
- line 2, hit 1: "The call copies the values: a = 1 and b = 2. a and b are new variables, not x and y."
- line 5, hit 1: "a and b are swapped, inside swap's frame."
- line 13, hit 1: "swap's frame is gone. x and y were never touched: still 1 and 2."

Watch 2 · `w2` · Changing a parameter leaves main's variable (7 steps). Viz: stackFrames.

```java
public class Main {
    static int addOne(int n) {
        n = n + 1;
        return n;
    }

    public static void main(String[] args) {
        int k = 5;
        addOne(k);
        System.out.println(k);
    }
}
```

Output:

```text
5
```

Notes:
- line 3, hit 1: "n is a copy of k. Changing n to 6 leaves k at 5."
- line 10, hit 1: "k is still 5: the 6 came back, but nothing stored it."

Watch 3 · `w3` · One change: main stores the new value (8 steps). Viz: stackFrames.

```java
public class Main {
    static int addOne(int n) {
        n = n + 1;
        return n;
    }

    public static void main(String[] args) {
        int k = 5;
        k = addOne(k);
        System.out.println(k);
    }
}
```

Output:

```text
6
```

Notes:
- line 9, hit 1: "To change k, main stores the value that comes back: k = 6."

**Predict**

`p1` · "What does this print?" Asks the output; input `choice`, review `w2`; 8 steps. Viz: stackFrames. Practises: changing a parameter changes only the copy.

```java
public class Main {
    static void triple(int n) {
        n = n * 3;
        System.out.println(n);
    }

    public static void main(String[] args) {
        int n = 4;
        triple(n);
        System.out.println(n);
    }
}
```

Answer:

```text
12
4
```


Wrong answer 1:

```text
12
12
```

Why: "triple changed its own n, a copy. main's n is still 4." Replay line 10, hit 1.

Wrong answer 2:

```text
4
4
```

Why: "Inside triple, n is 4 x 3 = 12 by the time it is printed." Replay line 4, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 12 steps. Viz: stackFrames. Practises: only the variable that stores the returned value changes.

```java
public class Main {
    static int grow(int a) {
        a = a + 10;
        return a;
    }

    public static void main(String[] args) {
        int a = 1;
        int b = grow(a);
        b = grow(b);
        System.out.println(a + " " + b);
    }
}
```

Answer: `1 21`.

Wrong answer 1: `21 21`. Why: "grow changes its own a, a copy. main's a stays 1." Replay line 11, hit 1.

Wrong answer 2: `11 21`. Why: "main's a is never assigned: only b stores what grow gives back." Replay line 11, hit 1.

**Trace table**

`t1` · "One row each time line 9, 11, 12 or 13 runs. Write main's x and y right after it runs." Rows: each time line 9, 11, 12 or 13 runs (`lines`) (4 rows, 23 steps). Columns: `x`, `y`. Given: the first row. Viz: stackFrames.

```java
public class Main {
    static int bump(int v) {
        v = v + 5;
        return v;
    }

    public static void main(String[] args) {
        int x = 1;
        int y = bump(x);
        bump(y);
        x = bump(y);
        y = bump(x);
        x = bump(x + y);
        System.out.println(x + " " + y);
    }
}
```

| x | y |
|---|---|
| `1` | `6` |
| `11` | `6` |
| `11` | `16` |
| `32` | `16` |

Column why: `x`: "x changes only when main stores a value in it. bump(y) on its own line changes nothing." `y`: "y = bump(x) takes x as it is then: 11 + 5 = 16."

**Planted bug (Fix)**

Story: "This should drop the last two digits of n and print what is left: 40 for 4096. It prints n unchanged." Viz: stackFrames.

Code given (`file` mode: the whole file; each test replaces the initializer of `n`):

```java
public class Main {
    static int dropLast(int n) {
        n = n / 10;
        return n;
    }

    public static void main(String[] args) {
        int n = 4096;
        dropLast(n);
        dropLast(n);
        System.out.println(n);
    }
}
```

Fixed: line 9: `n = dropLast(n);`; line 10: `n = dropLast(n);`.

bugWhy: "dropLast changed its own copy of n. main's n changes only when main stores the value that comes back."

Tests:
Fix test 1: `n = 4096`. Expected: `40`.
The planted bug prints `4096`.

Fix test 2: `n = 57` [edge: two digits]. Expected: `0`.
The planted bug prints `57`.

Fix test 3: `n = 123456`. Expected: `1234`.
The planted bug prints `123456`.

**From scratch** (`functions`). Viz: stackFrames, digitPeel(n).

Prompt (one line each, at most 50 characters):

```text
Write a method named firstDigit. It is given a
whole number above 0 and gives back its first
digit: 4 for 4096.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `firstDigit(4096)` [example]. Driver: `System.out.println(firstDigit(4096));` → `4`

Test 2: `firstDigit(7)` [edge: one digit]. Driver: `System.out.println(firstDigit(7));` → `7`

Test 3: `firstDigit(10)` [edge: ends in 0]. Driver: `System.out.println(firstDigit(10));` → `1`

Test 4: `firstDigit(999)`. Driver: `System.out.println(firstDigit(999));` → `9`

Test 5: `firstDigit(n), then n`. Driver:

```java
int n = 582;
int f = firstDigit(n);
System.out.println(f + " " + n);
```

Expected: `5 582`.

Test 6: `firstDigit(30000) + firstDigit(65)`. Driver: `System.out.println(firstDigit(30000) + firstDigit(65));` → `9`

Reference solution (the largest run is 19 steps):

```java
static int firstDigit(int n) {
    while (n >= 10) {
        n = n / 10;
    }
    return n;
}
```

Mutants (line numbers count the solution's lines from 1):

- `over-10`: line 2: `n >= 10` → `n > 10`. Fails test 3. Why: "10 gave back 10. A number with two digits is 10 or more: keep dropping while n >= 10."
- `to-zero`: line 2: `n >= 10` → `n > 0`. Fails tests 1, 2, 3, 4, 5, 6. Why: "It gives back 0: the loop dropped the first digit too. Stop when one digit is left."
- `last-digit`: line 3: `n / 10` → `n % 10`. Fails tests 1, 3, 5, 6. Why: "It gives back the last digit. / 10 drops the last digit; % 10 keeps only it."
- `two-left`: line 2: `n >= 10` → `n >= 100`. Fails tests 1, 3, 4, 5, 6. Why: "Two digits are left. Drop digits until n is below 10."

Hint 1: "Drop the last digit again and again while n has two digits or more. The one digit left is the answer."

Hint 2 (the worked example): "n is 4096. It has two digits or more, so drop the last: 409. Again: 40, then 4. Now n is below 10, so give back 4."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| changing the parameter inside the method is safe: main's variable keeps its value | p1, p2, the Fix |
| main sees the answer only by storing or printing the returned value | p2, the Trace, the Fix |
| dropping digits while n is 10 or more | plain use (Day 17's `n / 10` loop) |

---

### Day 70 · `java-s05-l08` · Methods calling methods

- **Concept.** A method can call another method. The stack grows a frame for each call that has not finished: main, then a, then b. Only the top frame runs; the ones below wait at their calls. When a method returns, it goes back to the method that called it, which carries on from there.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write (two methods).
- **Methods.** New: a call inside a method, several frames waiting, a return going back to its caller, writing two methods in one answer. Known: parameters and return values (Days 64, 65).
- **Warm-up.** `java-s05-l07` item `p2` (Day 69: only the variable that stores the returned value changes).

**Watch**

Watch 1 · `w1` · a calls b, b calls c (14 steps). Viz: stackFrames.

```java
public class Main {
    static void c() {
        System.out.println("in c");
    }

    static void b() {
        System.out.println("b starts");
        c();
        System.out.println("b ends");
    }

    static void a() {
        System.out.println("a starts");
        b();
        System.out.println("a ends");
    }

    public static void main(String[] args) {
        a();
        System.out.println("main ends");
    }
}
```

Output:

```text
a starts
b starts
in c
b ends
a ends
main ends
```

Notes:
- line 3, hit 1: "Four frames: main, a, b and c. Only c runs; the others wait at their calls."
- line 4, hit 1: "c is finished. Back to b, the method that called it, not to main."
- line 15, hit 1: "b has finished too. a goes on after its call of b."

Watch 2 · `w2` · One change: a calls c (10 steps). Viz: stackFrames.

```java
public class Main {
    static void c() {
        System.out.println("in c");
    }

    static void b() {
        System.out.println("b starts");
        c();
        System.out.println("b ends");
    }

    static void a() {
        System.out.println("a starts");
        c();
        System.out.println("a ends");
    }

    public static void main(String[] args) {
        a();
        System.out.println("main ends");
    }
}
```

Output:

```text
a starts
in c
a ends
main ends
```

Notes:
- line 2, hit 1: "Now a calls c directly. Three frames: main, a and c."
- line 20, hit 1: "b is never called, so none of its lines run."

Watch 3 · `w3` · A value comes back through two frames (9 steps). Viz: stackFrames.

```java
public class Main {
    static int square(int x) {
        return x * x;
    }

    static int cube(int x) {
        int s = square(x);
        return s * x;
    }

    public static void main(String[] args) {
        int c = cube(3);
        System.out.println(c);
    }
}
```

Output:

```text
27
```

Notes:
- line 2, hit 1: "cube waits at its call while square runs. Each frame has its own x, both 3."
- line 3, hit 1: "square gives 9 back to cube, the method that called it, not to main."
- line 8, hit 1: "cube gives back 9 x 3 = 27 to main."

**Predict**

`p1` · "What does this print?" Asks the output; input `choice`, review `w1`; 12 steps. Viz: stackFrames. Practises: a call inside a method runs at that point; then the caller goes on.

```java
public class Main {
    static void inner() {
        System.out.println("2");
    }

    static void outer() {
        System.out.println("1");
        inner();
        System.out.println("3");
    }

    public static void main(String[] args) {
        outer();
        inner();
    }
}
```

Answer:

```text
1
2
3
2
```


Wrong answer 1:

```text
1
3
2
2
```

Why: "inner runs at the moment outer calls it, between 1 and 3." Replay line 3, hit 1.

Wrong answer 2:

```text
1
2
3
```

Why: "main calls inner again after outer is done, so 2 is printed once more." Replay line 3, hit 2.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 9 steps. Viz: stackFrames. Practises: a value given back by one method is used by the method that called it.

```java
public class Main {
    static int twice(int n) {
        return n * 2;
    }

    static int quad(int n) {
        return twice(twice(n));
    }

    public static void main(String[] args) {
        System.out.println(quad(3) + 1);
    }
}
```

Answer: `13`.

Wrong answer 1: `7`. Why: "twice(twice(3)) is twice(6) = 12: the inner call's answer goes into the outer one." Replay line 2, hit 2.

Wrong answer 2: `12`. Why: "quad gives back 12, then main adds 1." Replay line 11, hit 1.

**Trace table**

`t1` · "One row each time line 4 runs. Write the w, h and a of area just before it gives a back." Rows: each time line 4 runs (`line`) (3 rows, 17 steps). Columns: `w`, `h`, `a`. Given: the first row. Viz: stackFrames.

```java
public class Main {
    static int area(int w, int h) {
        int a = w * h;
        return a;
    }

    static int boxArea(int w, int h, int d) {
        int top = area(w, h);
        int side = area(w, d);
        int end = area(h, d);
        return 2 * (top + side + end);
    }

    public static void main(String[] args) {
        System.out.println(boxArea(2, 3, 4));
    }
}
```

| w | h | a |
|---|---|---|
| `2` | `3` | `6` |
| `2` | `4` | `8` |
| `3` | `4` | `12` |

Column why: `w`: "area's w is the first value boxArea passes: its w, its w, then its h." `h`: "area's h is the second value: boxArea's h, then d, then d." `a`: "a is w x h in area's own frame: 6, 8, 12."

**Planted bug (Fix)**

Story: "minutesBetween should give back the minutes from h1:m1 to h2:m2: 90 from 9:30 to 11:00. The answers are far off." Viz: stackFrames.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int toMinutes(int h, int m) {
    return h * 60 + m;
}

static int minutesBetween(int h1, int m1, int h2, int m2) {
    int start = toMinutes(m1, h1);
    int end = toMinutes(h2, m2);
    return end - start;
}
```

Fixed: line 6: `int start = toMinutes(h1, m1);`.

The fixed code:

```java
static int toMinutes(int h, int m) {
    return h * 60 + m;
}

static int minutesBetween(int h1, int m1, int h2, int m2) {
    int start = toMinutes(h1, m1);
    int end = toMinutes(h2, m2);
    return end - start;
}
```

bugWhy: "toMinutes takes the hours first, then the minutes. start passed them the other way round, so 9:30 became 30 hours and 9 minutes."

Tests:
Fix test 1: `minutesBetween(9, 30, 11, 0)`. Driver: `System.out.println(minutesBetween(9, 30, 11, 0));`. Expected: `90`.
The planted bug prints `-1149`.

Fix test 2: `minutesBetween(0, 0, 1, 0)` [edge: from midnight]. Driver: `System.out.println(minutesBetween(0, 0, 1, 0));`. Expected: `60`.
The planted bug passes this test.

Fix test 3: `minutesBetween(8, 15, 8, 45)`. Driver: `System.out.println(minutesBetween(8, 15, 8, 45));`. Expected: `30`.
The planted bug prints `-383`.

**From scratch** (`functions`). Viz: stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write digitSquares: given n, it gives back the
sum of the squares of its digits (130 for 97).
Write isHappy: replace n by its digitSquares
until n is 1 or 4, and answer whether it is 1.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `isHappy(7)` [example]. Driver: `System.out.println(isHappy(7));` → `true`

Test 2: `isHappy(1)` [edge: already 1]. Driver: `System.out.println(isHappy(1));` → `true`

Test 3: `isHappy(4)` [edge: already 4]. Driver: `System.out.println(isHappy(4));` → `false`

Test 4: `digitSquares(97)`. Driver: `System.out.println(digitSquares(97));` → `130`

Test 5: `isHappy(2)`. Driver: `System.out.println(isHappy(2));` → `false`

Test 6: `isHappy(19)`. Driver: `System.out.println(isHappy(19));` → `true`

Test 7: `digitSquares(5), isHappy(20)`. Driver:

```java
int s = digitSquares(5);
boolean h = isHappy(20);
System.out.println(s + " " + h);
```

Expected: `25 false`.

Reference solution (the largest run is 76 steps):

```java
static int digitSquares(int n) {
    int sum = 0;
    while (n > 0) {
        int d = n % 10;
        sum = sum + d * d;
        n = n / 10;
    }
    return sum;
}

static boolean isHappy(int n) {
    while (n != 1 && n != 4) {
        n = digitSquares(n);
    }
    return n == 1;
}
```

Mutants (line numbers count the solution's lines from 1):

- `if-once`: line 12: `while` → `if`. Fails tests 1, 6. Why: "isHappy stopped after one step. Keep replacing n until it is 1 or 4."
- `inverted`: line 15: `n == 1` → `n == 4`. Fails tests 1, 2, 3, 5, 6, 7. Why: "The answers are the wrong way round. A number is happy when the steps reach 1."
- `assign`: line 5: `sum = sum + d * d` → `sum = d * d`. Fails test 4. Why: "digitSquares(97) gave back 81, one square only. Add each square to the sum."
- `doubles`: line 5: `d * d` → `d * 2`. Fails tests 1, 4, 6, 7. Why: "digitSquares(97) gave back 32: d * 2 doubles a digit. Square it, d times d."

Hint 1: "digitSquares peels the digits and adds each one squared. isHappy calls digitSquares on n again and again while n is neither 1 nor 4."

Hint 2 (the worked example): "n is 7. 7 x 7 = 49. Then 4 x 4 + 9 x 9 = 97, then 81 + 49 = 130, then 1 + 9 + 0 = 10, then 1 + 0 = 1. n is 1, so 7 is happy: true."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| one method calling another and using the value it gives back | p2, the Trace, the Fix |
| the arguments passed on to the helper in the order it expects | the Fix, the Trace |
| two methods in one answer, each with its own header | the Fix (two methods to read and change); see "Unsure" in `PROGRESS.md` |
| the sum of the squares of the digits | plain use (Day 52's peel, Day 65's sum of squares) |
| a loop that goes on while n is not 1 and not 4 | plain use (Stage 2's `while` with `&&`) |
| a boolean answer, `n == 1` | plain use (Day 67) |

---

### Day 71 · `java-s05-l09` · boolean methods and early return

- **Concept.** A method that answers yes or no returns `boolean`, and the caller can put the call straight into an `if`. It can `return false` as soon as one check fails, but it may `return true` only after every check has passed, after the loop. An `else { return true; }` inside the loop answers after the first check.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: `isPrime` and `isPalindrome` as methods, `return false` inside a loop and `return true` after it, a boolean call as a condition. Known: `boolean` return values (Day 67), the prime test (Day 57), reversing (Day 53).
- **Warm-up.** `java-s05-l08` item `p2` (Day 70: a value given back to the calling method).

**Watch**

Watch 1 · `w1` · isPrime(9): a no comes early (12 steps). Viz: stackFrames, iterationTable(line 6: d).

```java
public class Main {
    static boolean isPrime(int n) {
        if (n < 2) {
            return false;
        }
        for (int d = 2; d * d <= n; d++) {
            if (n % d == 0) {
                return false;
            }
        }
        return true;
    }

    public static void main(String[] args) {
        System.out.println(isPrime(9));
    }
}
```

Output:

```text
false
```

Notes:
- line 8, hit 1: "9 % 3 == 0, so the answer is known: return false ends the method at once."

Watch 2 · `w2` · One change: isPrime(11), a yes only at the end (14 steps). Viz: stackFrames, iterationTable(line 6: d).

```java
public class Main {
    static boolean isPrime(int n) {
        if (n < 2) {
            return false;
        }
        for (int d = 2; d * d <= n; d++) {
            if (n % d == 0) {
                return false;
            }
        }
        return true;
    }

    public static void main(String[] args) {
        System.out.println(isPrime(11));
    }
}
```

Output:

```text
true
```

Notes:
- line 6, hit last: "d is 4 and 4 x 4 > 11: no d has divided 11, and the loop is over."
- line 11, hit 1: "Only after the loop can the answer be true."

Watch 3 · `w3` · isPalindrome as the condition of an if (22 steps). Viz: stackFrames, digitPeel(m).

```java
public class Main {
    static boolean isPalindrome(int n) {
        int rev = 0;
        int m = n;
        while (m > 0) {
            rev = rev * 10 + m % 10;
            m = m / 10;
        }
        return rev == n;
    }

    public static void main(String[] args) {
        int n = 1221;
        if (isPalindrome(n)) {
            System.out.println(n + " reads the same both ways");
        }
    }
}
```

Output:

```text
1221 reads the same both ways
```

Notes:
- line 9, hit 1: "rev == n is a boolean, true for 1221, and it is given back as the answer."
- line 14, hit 1: "main uses the answer as the if's condition: no == true is needed."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`; 26 steps. Viz: stackFrames. Practises: return as soon as the answer is known; the other answer only after the loop.

```java
public class Main {
    static boolean anyMultiple(int a, int b, int k) {
        for (int i = a; i <= b; i++) {
            if (i % k == 0) {
                return true;
            }
        }
        return false;
    }

    public static void main(String[] args) {
        boolean x = anyMultiple(11, 13, 4);
        boolean y = anyMultiple(13, 15, 4);
        System.out.println(x + " " + y);
    }
}
```

Answer: `true false`.

Wrong answer 1: `true true`. Why: "13, 14 and 15 are not multiples of 4. Only after trying all three does it give back false." Replay line 8, hit 1.

Wrong answer 2: `false false`. Why: "12 is a multiple of 4, so the first call gives back true as soon as i is 12." Replay line 5, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 12 steps. Viz: stackFrames. Practises: comparing the digit before the last, `n / 10 % 10`, with the last, `n % 10`.

```java
public class Main {
    static boolean lastTwoUp(int n) {
        return n / 10 % 10 < n % 10;
    }

    public static void main(String[] args) {
        boolean a = lastTwoUp(358);
        boolean b = lastTwoUp(853);
        boolean c = lastTwoUp(77);
        System.out.println(a + " " + b + " " + c);
    }
}
```

Answer: `true false false`.

Wrong answer 1: `true false true`. Why: "7 < 7 is false: the digits must go up, and equal digits do not." Replay line 3, hit 3.

Wrong answer 2: `false true false`. Why: "n / 10 % 10 is the tens digit, n % 10 the last. For 358: 5 < 8 is true." Replay line 3, hit 1.

**Trace table**

`t1` · "One row each time line 5 runs. Write n and d just before the check." Rows: each time line 5 runs (`line`) (6 rows, 32 steps). Columns: `n`, `d`. Given: the first row. Viz: stackFrames, digitPeel(n, d).

```java
public class Main {
    static boolean allOdd(int n) {
        while (n > 0) {
            int d = n % 10;
            if (d % 2 == 0) {
                return false;
            }
            n = n / 10;
        }
        return true;
    }

    public static void main(String[] args) {
        System.out.println(allOdd(7531));
        System.out.println(allOdd(3749));
    }
}
```

| n | d |
|---|---|
| `7531` | `1` |
| `753` | `3` |
| `75` | `5` |
| `7` | `7` |
| `3749` | `9` |
| `374` | `4` |

Column why: `n`: "n loses its last digit each round. In the second call it stops at 374." `d`: "d is the last digit. 4 is even, so allOdd(3749) gives back false at once."

**Planted bug (Fix)**

Story: "isPrime(n) should answer whether n, 2 or more, is prime. It says 9 is prime." Viz: stackFrames, iterationTable(line 3: d).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static boolean isPrime(int n) {
    for (int d = 2; d * d <= n; d++) {
        if (n % d == 0) {
            return false;
        } else {
            return true;
        }
    }
    return true;
}
```

Fixed: line 5 (`} else {`) is removed; line 6 (`return true;`) is removed.

The fixed code:

```java
static boolean isPrime(int n) {
    for (int d = 2; d * d <= n; d++) {
        if (n % d == 0) {
            return false;
        }
    }
    return true;
}
```

bugWhy: "It answered after trying only d = 2. A no can come early, but a yes only after every d has been tried, after the loop."

Tests:
Fix test 1: `isPrime(9)`. Driver: `System.out.println(isPrime(9));`. Expected: `false`.
The planted bug prints `true`.

Fix test 2: `isPrime(7)`. Driver: `System.out.println(isPrime(7));`. Expected: `true`.
The planted bug passes this test.

Fix test 3: `isPrime(4), isPrime(25)` [edge: squares]. Driver: `System.out.println(isPrime(4) + " " + isPrime(25));`. Expected: `false false`.
The planted bug prints `false true`.

**From scratch** (`functions`). Viz: stackFrames, digitPeel(n).

Prompt (one line each, at most 50 characters):

```text
Write a method named isIncreasing. It is given
a whole number above 0 and answers whether each
digit is smaller than the next: true for 1357,
false for 1337.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `isIncreasing(1357)` [example]. Driver: `System.out.println(isIncreasing(1357));` → `true`

Test 2: `isIncreasing(7)` [edge: one digit]. Driver: `System.out.println(isIncreasing(7));` → `true`

Test 3: `isIncreasing(1337)` [edge: two equal digits]. Driver: `System.out.println(isIncreasing(1337));` → `false`

Test 4: `isIncreasing(4321)`. Driver: `System.out.println(isIncreasing(4321));` → `false`

Test 5: `isIncreasing(1289)`. Driver: `System.out.println(isIncreasing(1289));` → `true`

Test 6: `isIncreasing(10)` [edge: ends in 0]. Driver: `System.out.println(isIncreasing(10));` → `false`

Test 7: `isIncreasing(21), isIncreasing(12)`. Driver:

```java
boolean a = isIncreasing(21);
boolean b = isIncreasing(12);
System.out.println(a + " " + b);
```

Expected: `false true`.

Reference solution (the largest run is 15 steps):

```java
static boolean isIncreasing(int n) {
    while (n >= 10) {
        if (n / 10 % 10 >= n % 10) {
            return false;
        }
        n = n / 10;
    }
    return true;
}
```

Mutants (line numbers count the solution's lines from 1):

- `allows-equal`: line 3: `>= n % 10` → `> n % 10`. Fails test 3. Why: "1337 counted as increasing. Equal digits do not go up: stop at a digit that is not smaller than the next."
- `decreasing`: line 3: `>= n % 10` → `<= n % 10`. Fails tests 1, 4, 5, 6, 7. Why: "It answers for digits that go down. Each digit must be smaller than the one after it."
- `whole-rest`: line 3: `n / 10 % 10` → `n / 10`. Fails tests 1, 5. Why: "It compared the last digit with all the digits before it. The digit before the last is n / 10 % 10."
- `answer-false`: line 8: `return true;` → `return false;`. Fails tests 1, 2, 5, 7. Why: "Every answer is false. A yes comes after the loop, when every pair of digits has gone up."

Hint 1: "Look at the last two digits. If they do not go up, answer false at once. Otherwise drop the last digit and look again. With one digit left, answer true."

Hint 2 (the worked example): "n is 1357. 5 is below 7, so drop the 7: 135. 3 is below 5, so drop the 5: 13. 1 is below 3, so drop the 3: 1. One digit is left and nothing failed, so the answer is true."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a boolean answer: false as soon as one check fails, true only after the loop | the Fix, the Trace, p1 |
| the digit before the last, `n / 10 % 10`, compared with the last, `n % 10` | p2 |
| dropping a digit while n has two or more | plain use (Day 69) |

---

### Day 72 · `java-s05-l10` · Overloading

- **Concept.** Two methods can have the same name if their parameter lists differ: a different number of parameters, or different types. Java picks the one that matches the values in the call. One version often calls the other, so the work is written once.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write (two methods).
- **Methods.** New: two methods with one name, chosen by the number and the types of the values. Known: methods calling methods (Day 70), int and double division (Day 67).
- **Warm-up.** `java-s05-l09` item `p2` (Day 71: comparing the last two digits).

**Watch**

Watch 1 · `w1` · add with two values and with three (8 steps). Viz: stackFrames.

```java
public class Main {
    static int add(int a, int b) {
        return a + b;
    }

    static int add(int a, int b, int c) {
        return a + b + c;
    }

    public static void main(String[] args) {
        System.out.println(add(2, 3));
        System.out.println(add(2, 3, 4));
    }
}
```

Output:

```text
5
9
```

Notes:
- line 2, hit 1: "Two values in the call: Java picks the add with two parameters."
- line 6, hit 1: "Three values: the other add runs. Same name, different parameter lists."

Watch 2 · `w2` · One change: the three-value add calls the two-value add (10 steps). Viz: stackFrames.

```java
public class Main {
    static int add(int a, int b) {
        return a + b;
    }

    static int add(int a, int b, int c) {
        return add(a, b) + c;
    }

    public static void main(String[] args) {
        System.out.println(add(2, 3));
        System.out.println(add(2, 3, 4));
    }
}
```

Output:

```text
5
9
```

Notes:
- line 2, hit 2: "add(a, b) inside the three-value add has two values, so it calls the two-value add."
- line 7, hit 1: "The two-value add gave back 5, so this one gives back 5 + 4 = 9."

Watch 3 · `w3` · The type of the value picks the method (8 steps). Viz: stackFrames.

```java
public class Main {
    static void show(int n) {
        System.out.println("int " + n);
    }

    static void show(double n) {
        System.out.println("double " + n);
    }

    public static void main(String[] args) {
        show(7 / 2);
        show(7 / 2.0);
    }
}
```

Output:

```text
int 3
double 3.5
```

Notes:
- line 2, hit 1: "7 / 2 is an int, 3, so show(int n) runs."
- line 6, hit 1: "7 / 2.0 is a double, 3.5, so the double version runs."

**Predict**

`p1` · "What does this print?" Asks the output; input `choice`, review `w1`; 11 steps. Viz: stackFrames. Practises: Java picks the method by the number of values in the call.

```java
public class Main {
    static void hi(int n) {
        System.out.println("one " + n);
    }

    static void hi(int a, int b) {
        System.out.println("two " + a + " " + b);
    }

    public static void main(String[] args) {
        hi(5);
        hi(5, 6);
        hi(5 + 6);
    }
}
```

Answer:

```text
one 5
two 5 6
one 11
```


Wrong answer 1:

```text
one 5
two 5 6
two 5 6
```

Why: "5 + 6 is worked out first: one value, 11, so the one-value hi runs." Replay line 2, hit 2.

Wrong answer 2:

```text
one 5
one 6
one 11
```

Why: "hi(5, 6) passes two values, so the two-value hi runs." Replay line 6, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 7 steps. Viz: stackFrames. Practises: Java picks the method by the type of the value.

```java
public class Main {
    static int half(int n) {
        return n / 2;
    }

    static double half(double n) {
        return n / 2;
    }

    public static void main(String[] args) {
        System.out.println(half(9) + " " + half(9.0));
    }
}
```

Answer: `4 4.5`.

Wrong answer 1: `4.5 4.5`. Why: "9 is an int, so half(int n) runs, and int division gives 4." Replay line 3, hit 1.

Wrong answer 2: `4 4`. Why: "9.0 is a double, so the double half runs: 9.0 / 2 is 4.5." Replay line 7, hit 1.

**Trace table**

`t1` · "One row each time line 13, 14, 15 or 16 runs. Write x and y right after it runs." Rows: each time line 13, 14, 15 or 16 runs (`lines`) (4 rows, 21 steps). Columns: `x`, `y`. Given: the first row. Viz: stackFrames.

```java
public class Main {
    static int pay(int hours) {
        return hours * 10;
    }

    static int pay(int hours, int extra) {
        return pay(hours) + extra * 15;
    }

    public static void main(String[] args) {
        int x = 0;
        int y = 0;
        x = pay(4);
        y = pay(4, 2);
        x = pay(y / 10);
        y = pay(x / 10, 1);
        System.out.println(x + y);
    }
}
```

| x | y |
|---|---|
| `40` | `0` |
| `40` | `70` |
| `70` | `70` |
| `70` | `85` |

Column why: `x`: "pay with one value runs the one-parameter pay: 4 x 10 = 40, then 7 x 10 = 70." `y`: "pay with two values runs the other, which calls the first: pay(4) + 2 x 15 = 70."

**Planted bug (Fix)**

Story: "max with three values should give back the largest of the three. max(2, 5, 9) gives back 5." Viz: stackFrames.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int max(int a, int b) {
    if (a > b) {
        return a;
    }
    return b;
}

static int max(int a, int b, int c) {
    return max(a, b);
}
```

Fixed: line 9: `return max(max(a, b), c);`.

The fixed code:

```java
static int max(int a, int b) {
    if (a > b) {
        return a;
    }
    return b;
}

static int max(int a, int b, int c) {
    return max(max(a, b), c);
}
```

bugWhy: "The three-value max passed only a and b on, so c was never looked at. Take the larger of a and b, then compare it with c."

Tests:
Fix test 1: `max(2, 5, 9)`. Driver: `System.out.println(max(2, 5, 9));`. Expected: `9`.
The planted bug prints `5`.

Fix test 2: `max(9, 5, 2)` [edge: the largest first]. Driver: `System.out.println(max(9, 5, 2));`. Expected: `9`.
The planted bug passes this test.

Fix test 3: `max(4, 7), max(1, 2, 3)`. Driver: `System.out.println(max(4, 7) + " " + max(1, 2, 3));`. Expected: `7 3`.
The planted bug prints `7 2`.

**From scratch** (`functions`). Viz: stackFrames, iterationTable(line 4: i, sum).

Prompt (one line each, at most 50 characters):

```text
Write two methods, both named sumOf. Given a
and b, sumOf gives back a + (a + 1) + ... + b,
or 0 if a is above b. Given only n, it gives
back 1 + 2 + ... + n.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `sumOf(3, 5)` [example]. Driver: `System.out.println(sumOf(3, 5));` → `12`

Test 2: `sumOf(4)`. Driver: `System.out.println(sumOf(4));` → `10`

Test 3: `sumOf(5, 5)` [edge: a equals b]. Driver: `System.out.println(sumOf(5, 5));` → `5`

Test 4: `sumOf(6, 2)` [edge: a above b]. Driver: `System.out.println(sumOf(6, 2));` → `0`

Test 5: `sumOf(0)` [edge: n is 0]. Driver: `System.out.println(sumOf(0));` → `0`

Test 6: `sumOf(3) + sumOf(4, 6)`. Driver:

```java
int a = sumOf(3);
int b = sumOf(4, 6);
System.out.println(a + b);
```

Expected: `21`.

Test 7: `sumOf(10)`. Driver: `System.out.println(sumOf(10));` → `55`

Reference solution (the largest run is 40 steps):

```java
static int sumOf(int a, int b) {
    int sum = 0;
    for (int i = a; i <= b; i++) {
        sum = sum + i;
    }
    return sum;
}

static int sumOf(int n) {
    return sumOf(1, n);
}
```

Mutants (line numbers count the solution's lines from 1):

- `one-short`: line 3: `i <= b` → `i < b`. Fails tests 1, 2, 3, 6, 7. Why: "b is missing from every sum. Go up to and including b."
- `from-one`: line 3: `int i = a` → `int i = 1`. Fails tests 1, 3, 4, 6. Why: "sumOf(3, 5) added 1 and 2 as well. The loop starts at a."
- `starts-at-a`: line 2: `int sum = 0` → `int sum = a`. Fails tests 1, 2, 3, 4, 5, 6, 7. Why: "a is counted twice: the sum starts at a and the loop adds a again. Start the sum at 0."
- `n-minus-1`: line 10: `sumOf(1, n)` → `sumOf(1, n - 1)`. Fails tests 2, 6, 7. Why: "sumOf(4) gave back 6: 4 is missing. The one-value sumOf adds from 1 up to and including n."

Hint 1: "Write the two-value sumOf with a loop from a to b. The one-value sumOf can call it with 1 and n."

Hint 2 (the worked example): "For 3 and 5 the loop adds 3, then 4, then 5: 3 + 4 + 5 = 12. For n = 4, the one-value sumOf asks the other one for 1 to 4 and gives back 10."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| two methods with the same name and different parameter lists | p1, the Trace |
| Java picking the method by the values in the call | p1, p2, the Trace |
| one version calling the other | the Trace, the Fix |
| a loop from a to b that adds nothing when a is above b | plain use (Day 13's loop, Day 14's running sum) |

---

### Day 73 · `java-s05-l11` · Splitting a problem into methods

- **Concept.** A big job is easier as small jobs with names. `printRow(spaces, stars)` prints one row and nothing else; another method decides how many spaces and stars each row gets and calls it once per row. Each method does one thing, and the helper ends its own row.
- **Length.** About 25 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write (two methods).
- **Methods.** New: a helper method that does one step of a pattern, called in a loop by another method. Known: patterns by rows (Stage 3), methods calling methods (Day 70).
- **Warm-up.** `java-s05-l10` item `p2` (Day 72: Java picks the method by the type of the value).

**Watch**

Watch 1 · `w1` · printRow makes each row; main decides the numbers (58 steps). Viz: stackFrames, charGrid.

```java
public class Main {
    static void printRow(int spaces, int stars) {
        for (int i = 0; i < spaces; i++) {
            System.out.print(" ");
        }
        for (int i = 0; i < stars; i++) {
            System.out.print("*");
        }
        System.out.println();
    }

    public static void main(String[] args) {
        for (int r = 1; r <= 3; r++) {
            printRow(3 - r, r);
        }
    }
}
```

Output:

```text
  *
 **
***
```

Notes:
- line 2, hit 1: "Row 1: main passes 3 - 1 = 2 spaces and 1 star. printRow does one row and nothing else."
- line 9, hit 3: "Each call ends its own row. main only works out the spaces and stars of each row."

Watch 2 · `w2` · One change: no spaces, so the rows line up on the left (49 steps). Viz: stackFrames, charGrid.

```java
public class Main {
    static void printRow(int spaces, int stars) {
        for (int i = 0; i < spaces; i++) {
            System.out.print(" ");
        }
        for (int i = 0; i < stars; i++) {
            System.out.print("*");
        }
        System.out.println();
    }

    public static void main(String[] args) {
        for (int r = 1; r <= 3; r++) {
            printRow(0, r);
        }
    }
}
```

Output:

```text
*
**
***
```

Notes:
- line 2, hit 3: "Row 3: 0 spaces and 3 stars. Only the numbers main passes have changed."
- line 9, hit 3: "The same helper, a new shape: printRow itself did not change at all."

**Predict**

`p1` · "What does this print?" Asks the output; input `choice`, review `w1`; 50 steps. Viz: stackFrames, charGrid. Practises: the helper's two values: spaces first, then stars.

```java
public class Main {
    static void printRow(int spaces, int stars) {
        for (int i = 0; i < spaces; i++) {
            System.out.print(" ");
        }
        for (int i = 0; i < stars; i++) {
            System.out.print("*");
        }
        System.out.println();
    }

    public static void main(String[] args) {
        printRow(0, 3);
        printRow(2, 1);
        printRow(1, 2);
    }
}
```

Answer:

```text
***
  *
 **
```


Wrong answer 1:

```text
***
*
**
```

Why: "printRow(2, 1) prints 2 spaces before its star: the first value is the spaces." Replay line 2, hit 2.

Wrong answer 2:

```text
***
 **
  *
```

Why: "The first value is the number of spaces and the second the stars: printRow(2, 1) is two spaces and one star." Replay line 2, hit 2.

`p2` · "How many times does printRow start (line 2)?" Asks how many `Call` steps there are on line 2 (`ask`: `count`, `line` 2, `event` `Call`); input `text`, review `w1`, `warmupOk: true`; 94 steps. Viz: stackFrames. Practises: a method that calls the helper in a loop, once per row.

```java
public class Main {
    static void printRow(int spaces, int stars) {
        for (int i = 0; i < spaces; i++) {
            System.out.print(" ");
        }
        for (int i = 0; i < stars; i++) {
            System.out.print("*");
        }
        System.out.println();
    }

    static void triangle(int n) {
        for (int r = 1; r <= n; r++) {
            printRow(n - r, r);
        }
    }

    public static void main(String[] args) {
        triangle(2);
        triangle(3);
    }
}
```

Answer: `5`.

Wrong answer 1: `3`. Why: "triangle is called twice: 2 rows, then 3 rows. Each row is one call of printRow." Replay line 2, hit 4.

Wrong answer 2: `2`. Why: "triangle calls printRow once per row, in its loop, not once per call of triangle." Replay line 2, hit 2.

**Trace table**

`t1` · "One row each time printRow starts (line 2). Write spaces and stars as that call gives them." Rows: each time line 2 runs (`line`) (5 rows, 109 steps). Columns: `spaces`, `stars`. Given: the first row. Viz: stackFrames, charGrid.

```java
public class Main {
    static void printRow(int spaces, int stars) {
        for (int i = 0; i < spaces; i++) {
            System.out.print(" ");
        }
        for (int i = 0; i < stars; i++) {
            System.out.print("*");
        }
        System.out.println();
    }

    static void slant(int h, int w) {
        for (int r = 1; r <= h; r++) {
            printRow(h - r, w);
        }
    }

    public static void main(String[] args) {
        slant(3, 4);
        slant(2, 1);
    }
}
```

| spaces | stars |
|---|---|
| `2` | `4` |
| `1` | `4` |
| `0` | `4` |
| `1` | `1` |
| `0` | `1` |

Column why: `spaces`: "slant passes h - r: 3 - 1 = 2 first, then 1 and 0. The second slant has h = 2." `stars`: "slant passes w on unchanged: 4 in the first slant, 1 in the second."

**Planted bug (Fix)**

Story: "slope(n) should print n rows of stars that get shorter, lined up on the right. There is an empty line after every row." Viz: stackFrames, charGrid.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static void printRow(int spaces, int stars) {
    for (int i = 0; i < spaces; i++) {
        System.out.print(" ");
    }
    for (int i = 0; i < stars; i++) {
        System.out.print("*");
    }
    System.out.println();
}

static void slope(int n) {
    for (int r = n; r >= 1; r--) {
        printRow(n - r, r);
        System.out.println();
    }
}
```

Fixed: line 14 (`System.out.println();`) is removed.

The fixed code:

```java
static void printRow(int spaces, int stars) {
    for (int i = 0; i < spaces; i++) {
        System.out.print(" ");
    }
    for (int i = 0; i < stars; i++) {
        System.out.print("*");
    }
    System.out.println();
}

static void slope(int n) {
    for (int r = n; r >= 1; r--) {
        printRow(n - r, r);
    }
}
```

bugWhy: "printRow already ends its row. The extra line end in slope printed an empty line after each one."

Tests:
Fix test 1: `slope(3)`. Driver: `slope(3);`. Expected:

```text
***
 **
  *
```

The planted bug prints:

```text
***

 **

  *
```


Fix test 2: `slope(1)` [edge: one row]. Driver: `slope(1);`. Expected: `*`.
The planted bug passes this test.

Fix test 3: `slope(2), slope(1)`. Driver: `slope(2); slope(1);`. Expected:

```text
**
 *
*
```

The planted bug prints:

```text
**

 *

*
```


**From scratch** (`functions`). Viz: stackFrames, charGrid.

Prompt (one line each, at most 50 characters):

```text
Write printRow: given a number of spaces and of
stars, it prints that row. Write tree: given n,
it prints a centred pyramid of n rows, then two
rows of one star, under the top star.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `tree(3)` [example]. Driver: `tree(3);`. Expected:

```text
  *
 ***
*****
  *
  *
```


Test 2: `tree(1)` [edge: one row]. Driver: `tree(1);`. Expected:

```text
*
*
*
```


Test 3: `printRow(2, 3)`. Driver: `printRow(2, 3);` → `  ***`

Test 4: `printRow(0, 4)` [edge: no spaces]. Driver: `printRow(0, 4);` → `****`

Test 5: `tree(2)`. Driver: `tree(2);`. Expected:

```text
 *
***
 *
 *
```


Test 6: `printRow(3, 0), printRow(1, 1)` [edge: no stars]. Driver:

```java
printRow(3, 0);
printRow(1, 1);
```

Expected:

```text

 *
```


Test 7: `tree(4)`. Driver: `tree(4);`. Expected:

```text
   *
  ***
 *****
*******
   *
   *
```


Reference solution (the largest run is 146 steps):

```java
static void printRow(int spaces, int stars) {
    for (int i = 0; i < spaces; i++) {
        System.out.print(" ");
    }
    for (int i = 0; i < stars; i++) {
        System.out.print("*");
    }
    System.out.println();
}

static void tree(int n) {
    for (int r = 1; r <= n; r++) {
        printRow(n - r, 2 * r - 1);
    }
    printRow(n - 1, 1);
    printRow(n - 1, 1);
}
```

Mutants (line numbers count the solution's lines from 1):

- `trunk-shift`: line 15: `n - 1` → `n` and line 16: `n - 1` → `n`. Fails tests 1, 2, 5, 7. Why: "The trunk is one place right of the top star. The top row has n - 1 spaces before its star; so does the trunk."
- `even-rows`: line 13: `2 * r - 1` → `2 * r`. Fails tests 1, 2, 5, 7. Why: "The rows have 2, 4, 6 stars, so the pyramid has no single top star. Row r has 2 x r - 1 stars."
- `spaces-grow`: line 13: `n - r` → `r - 1`. Fails tests 1, 5, 7. Why: "The rows move right as they grow. The spaces shrink as r goes up: n - r."
- `no-line-end`: line 8: `System.out.println();` → nothing (the text is removed). Fails tests 1, 2, 5, 6, 7. Why: "Everything came out on one line. printRow must end its own row."
- `one-trunk-row`: line 16: `printRow(n - 1, 1);` → nothing (the text is removed). Fails tests 1, 2, 5, 7. Why: "The trunk is one row short: it has two rows of one star."

Hint 1: "printRow prints the spaces, then the stars, then ends the row. tree calls it once per row: row r has n - r spaces and 2 x r - 1 stars. The trunk rows have n - 1 spaces."

Hint 2 (the worked example): "n is 3. Row 1: 2 spaces and 1 star. Row 2: 1 space and 3 stars. Row 3: no spaces and 5 stars. Then the trunk, twice: 2 spaces and 1 star, under the top star."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a helper that prints one row from two numbers, spaces first | p1, the Trace, the Fix |
| a method that calls the helper in a loop, with numbers worked out from r | p2, the Trace, the Fix |
| the helper ends its own row; the caller adds no line end | the Fix |
| row r of a centred pyramid: n - r spaces and 2 x r - 1 stars | plain use (Day 39) |
| two methods in one answer | plain use (Day 70) |

---

### Day 74 · `java-s05-l12` · Static fields and hiding

- **Concept.** A static field is declared in the class, outside every method. Every method sees the same one, and it keeps its value between calls, unlike a method's own variables, which start again on every call. A local variable or a parameter with the same name hides the field inside that method.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: `static int calls = 0;` outside the methods, a field that keeps its value, a local or parameter that hides it. Known: a method's variables start again on every call (Day 68).
- **Warm-up.** `java-s05-l11` item `p2` (Day 73: a helper called in a loop, once per row).

**Watch**

Watch 1 · `w1` · A field counts the calls (15 steps). Viz: stackFrames.

```java
public class Main {
    static int calls = 0;

    static void hello() {
        calls = calls + 1;
        System.out.println("hello " + calls);
    }

    public static void main(String[] args) {
        hello();
        hello();
        hello();
        System.out.println(calls);
    }
}
```

Output:

```text
hello 1
hello 2
hello 3
3
```

Notes:
- line 5, hit 1: "calls is a static field: declared in the class, outside every method. It is not in hello's frame."
- line 5, hit 3: "calls kept its value between calls: 2 becomes 3. A variable of hello would start again."
- line 13, hit 1: "main sees the same field: 3."

Watch 2 · `w2` · One change: a local calls hides the field (18 steps). Viz: stackFrames.

```java
public class Main {
    static int calls = 0;

    static void hello() {
        int calls = 0;
        calls = calls + 1;
        System.out.println("hello " + calls);
    }

    public static void main(String[] args) {
        hello();
        hello();
        hello();
        System.out.println(calls);
    }
}
```

Output:

```text
hello 1
hello 1
hello 1
0
```

Notes:
- line 5, hit 1: "This local calls hides the field: inside hello, calls now means the local."
- line 14, hit 1: "The field was never changed, so main prints 0."

Watch 3 · `w3` · Two methods share one field (11 steps). Viz: stackFrames.

```java
public class Main {
    static int total = 0;

    static void add(int n) {
        total = total + n;
    }

    static void show() {
        System.out.println("total " + total);
    }

    public static void main(String[] args) {
        add(5);
        add(7);
        show();
    }
}
```

Output:

```text
total 12
```

Notes:
- line 5, hit 2: "add changes the field itself, not a copy: 5 + 7 = 12."
- line 9, hit 1: "show reads the same field: every method of the class can."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 18 steps. Viz: stackFrames. Practises: a static field keeps its value between calls, and every method changes the same one.

```java
public class Main {
    static int count = 10;

    static int next() {
        count = count + 1;
        return count;
    }

    static void reset() {
        count = 0;
    }

    public static void main(String[] args) {
        int a = next();
        int b = next();
        reset();
        int c = next();
        System.out.println(a + " " + b + " " + c);
    }
}
```

Answer: `11 12 1`.

Wrong answer 1: `11 11 1`. Why: "count keeps its value between calls: the second call starts from 11 and gives back 12." Replay line 5, hit 2.

Wrong answer 2: `11 12 13`. Why: "reset set the same field to 0, so the next call gives back 1." Replay line 10, hit 1.

`p2` · "What does this print?" Asks the output; input `choice`, review `w2`, `warmupOk: true`; 7 steps. Viz: stackFrames. Practises: a parameter with the field's name hides the field.

```java
public class Main {
    static int x = 1;

    static void show(int x) {
        x = x + 1;
        System.out.println(x);
    }

    public static void main(String[] args) {
        show(5);
        System.out.println(x);
    }
}
```

Answer:

```text
6
1
```


Wrong answer 1:

```text
6
2
```

Why: "The parameter x hides the field inside show: x = x + 1 changes the parameter. The field stays 1." Replay line 5, hit 1.

Wrong answer 2:

```text
2
2
```

Why: "show(5) makes its parameter x 5; that x, not the field, is changed and printed." Replay line 4, hit 1.

**Trace table**

`t1` · "One row each time line 5 runs. Write n and the field best just before the check." Rows: each time line 5 runs (`line`) (5 rows, 21 steps). Columns: `n`, `best`. Given: the first row. Viz: stackFrames.

```java
public class Main {
    static int best = 0;

    static void offer(int n) {
        if (n > best) {
            best = n;
        }
    }

    public static void main(String[] args) {
        offer(4);
        offer(9);
        offer(2);
        offer(9);
        offer(11);
        System.out.println(best);
    }
}
```

| n | best |
|---|---|
| `4` | `0` |
| `9` | `4` |
| `2` | `9` |
| `9` | `9` |
| `11` | `9` |

Column why: `n`: "n is the value of this call." `best`: "best is the field: it keeps the largest n so far from one call to the next."

**Planted bug (Fix)**

Story: "Each call of ticket() should give back the next number: 101, then 102, then 103. Every call gives back 101." Viz: stackFrames.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int ticket() {
    int number = 100;
    number = number + 1;
    return number;
}
```

Fixed: a new line after line 0: `static int number = 100;`; line 2 (`int number = 100;`) is removed.

The fixed code:

```java
static int number = 100;
static int ticket() {
    number = number + 1;
    return number;
}
```

bugWhy: "number was a local, so every call made a new one at 100. A static field, outside the method, keeps its value between calls."

Tests:
Fix test 1: `ticket() three times`. Driver: `System.out.println(ticket()); System.out.println(ticket()); System.out.println(ticket());`. Expected:

```text
101
102
103
```

The planted bug prints:

```text
101
101
101
```


Fix test 2: `ticket() once` [edge: one call]. Driver: `System.out.println(ticket());`. Expected: `101`.
The planted bug passes this test.

Fix test 3: `ticket() - ticket()`. Driver: `int a = ticket(); int b = ticket(); System.out.println(b - a);`. Expected: `1`.
The planted bug prints `0`.

**From scratch** (`functions`). Viz: stackFrames.

(M28, by the user's decision of 2026-12-13: this Write replaces the first one, `add` and `average` over two static fields, which overlapped Stage 6's Day 84 "sum and average". `stage-06.md` keeps Day 84's Write. The wallet below is a static field that two methods share, as the lesson's idea needs, with a check before the field changes and a `boolean` answer.)

Prompt (one line each, at most 50 characters):

```text
Write two methods. A wallet starts with 100 coins.
spend is given a price. It takes the price off
if there are enough coins, and answers whether
it did. left gives back the coins that are left.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown). Every test stores each value in a variable of its type, so a method of the wrong return type is told so:

Test 1: `spend(30), left()` [example]. Driver:

```java
boolean ok = spend(30);
int c = left();
System.out.println(ok + " " + c);
```

Expected: `true 70`.

Test 2: `left()` [edge: nothing spent]. Driver:

```java
int c = left();
System.out.println(c);
```

Expected: `100`.

Test 3: `spend(150), left()` [edge: more than the wallet holds]. Driver:

```java
boolean ok = spend(150);
int c = left();
System.out.println(ok + " " + c);
```

Expected: `false 100`.

Test 4: `spend(100), left()` [edge: exactly what is left]. Driver:

```java
boolean ok = spend(100);
int c = left();
System.out.println(ok + " " + c);
```

Expected: `true 0`.

Test 5: `spend(60) twice, left()`. Driver:

```java
boolean a = spend(60);
boolean b = spend(60);
int c = left();
System.out.println(a + " " + b + " " + c);
```

Expected: `true false 40`.

Test 6: `spend(10), spend(20), spend(30), left()`. Driver:

```java
boolean a = spend(10);
boolean b = spend(20);
boolean c = spend(30);
int d = left();
System.out.println(a + " " + b + " " + c + " " + d);
```

Expected: `true true true 40`.

Reference solution (the largest run is 33 steps):

```java
static int coins = 100;

static boolean spend(int price) {
    if (price > coins) {
        return false;
    }
    coins = coins - price;
    return true;
}

static int left() {
    return coins;
}
```

Mutants (line numbers count the solution's lines from 1):

- `strict`: line 4: `price > coins` → `price >= coins`. Fails test 4. Why: "Spending exactly what is left was refused. Only a price above the coins is too much."
- `inverted`: line 4: `price > coins` → `price < coins`. Fails tests 1, 3, 5, 6. Why: "It refuses what the wallet can pay and accepts what it cannot. The price is too much when it is more than the coins."
- `local-coins`: line 7: `coins = coins - price;` → `int coins = 100 - price;`. Fails tests 1, 4, 5, 6. Why: "The coins never go down: the coins declared inside spend hide the field. Change the field itself."
- `adds`: line 7: `coins - price` → `coins + price`. Fails tests 1, 4, 5, 6. Why: "The wallet got fuller when it spent. Spending takes the price off the coins."

Hint 1: "Keep the coins in a static field that starts at 100. spend changes nothing and gives back false if the price is more than the coins; otherwise it takes the price off and gives back true. left gives back the field."

Hint 2 (the worked example): "You have 100 coins. spend 30: the price is not more than 100, so 70 are left and the answer is true. left then gives back 70."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a static field that starts at a value and keeps its changes between calls | p1, the Fix, the Trace |
| two methods that change and read the same field | p1 |
| the field changes only if a check passes, as in `offer` | the Trace |
| a local variable with the field's name hides the field | p2 |
| a method that answers `true` or `false`, ending early with `return false` | plain use (Day 71) |

---

### Day 75 · `java-s05-l13` · Recursion: a method that calls itself

- **Concept.** A method can call itself. Each call gets its own frame with its own n, so the frames pile up: countdown(3), countdown(2), countdown(1), countdown(0). The base case is the call that does not call again; every other call passes a value closer to it. Check the base case first, before doing anything else.
- **Length.** About 20 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: a method that calls itself, the base case, one frame per call of the same method. Known: frames and returns (Days 63 to 70).
- **Warm-up.** `java-s05-l12` item `p1` (Day 74: a static field keeps its value between calls).

**Watch**

Watch 1 · `w1` · countdown calls itself until n is 0 (18 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static void countdown(int n) {
        if (n == 0) {
            System.out.println("Go!");
            return;
        }
        System.out.println(n);
        countdown(n - 1);
    }

    public static void main(String[] args) {
        countdown(3);
    }
}
```

Output:

```text
3
2
1
Go!
```

Notes:
- line 2, hit 1: "main calls countdown with n = 3."
- line 2, hit 2: "countdown(n - 1) calls the same method: a new frame with n = 2. The frame with n = 3 waits."
- line 4, hit 1: "n is 0: the base case. It prints Go! and does not call again."
- line 9, hit 1: "Now the frames come off one by one: each waiting call has nothing left to do."

Watch 2 · `w2` · One change: the base case only stops (17 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static void countdown(int n) {
        if (n == 0) {
            return;
        }
        System.out.println(n);
        countdown(n - 1);
    }

    public static void main(String[] args) {
        countdown(3);
    }
}
```

Output:

```text
3
2
1
```

Notes:
- line 4, hit 1: "The base case only stops the calls. Without it, n would go on to -1, -2 and on."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 22 steps. Viz: stackFrames, callTree. Practises: each call passes a value closer to the base case; the base case does the last job.

```java
public class Main {
    static void down(int n) {
        if (n < 1) {
            System.out.println("|");
            return;
        }
        System.out.print(n + " ");
        down(n - 2);
    }

    public static void main(String[] args) {
        down(7);
    }
}
```

Answer: `7 5 3 1 |`.

Wrong answer 1: `7 5 3 1 -1 |`. Why: "When n is -1, n < 1 is true: the base case prints | and stops before -1 is printed." Replay line 3, hit 5.

Wrong answer 2: `7 6 5 4 3 2 1 |`. Why: "Each call passes n - 2, so n goes 7, 5, 3, 1." Replay line 2, hit 2.

`p2` · "How many times does countdown start (line 2)?" Asks how many `Call` steps there are on line 2 (`ask`: `count`, `line` 2, `event` `Call`); input `text`, review `w2`, `warmupOk: true`; 21 steps. Viz: stackFrames, callTree. Practises: one call per value of n, the base case included.

```java
public class Main {
    static void countdown(int n) {
        if (n == 0) {
            return;
        }
        System.out.println(n);
        countdown(n - 1);
    }

    public static void main(String[] args) {
        countdown(4);
    }
}
```

Answer: `5`.

Wrong answer 1: `4`. Why: "The call with n = 0 is a call too: it is the one that stops." Replay line 2, hit 5.

Wrong answer 2: `1`. Why: "countdown calls itself: each call with n above 0 makes one more call." Replay line 2, hit 2.

**Trace table**

`t1` · "One row each time meet starts (line 2). Write a and b for that call." Rows: each time line 2 runs (`line`) (5 rows, 22 steps). Columns: `a`, `b`. Given: the first row. Viz: stackFrames, callTree.

```java
public class Main {
    static void meet(int a, int b) {
        if (a >= b) {
            return;
        }
        System.out.print(a + "-" + b + " ");
        meet(a + 1, b - 1);
    }

    public static void main(String[] args) {
        meet(1, 9);
        System.out.println();
    }
}
```

| a | b |
|---|---|
| `1` | `9` |
| `2` | `8` |
| `3` | `7` |
| `4` | `6` |
| `5` | `5` |

Column why: `a`: "Each call passes a + 1: 1, 2, 3, 4, 5." `b`: "Each call passes b - 1. With 5 and 5, a >= b: the base case, and nothing more is printed."

**Planted bug (Fix)**

Story: "countdown(n) should print n down to 1, one per line, and nothing at all for 0. It prints a 0 at the end." Viz: stackFrames, callTree.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static void countdown(int n) {
    System.out.println(n);
    if (n == 0) {
        return;
    }
    countdown(n - 1);
}
```

Fixed: line 2 (`System.out.println(n);`) is removed; a new line after line 5: `System.out.println(n);`.

The fixed code:

```java
static void countdown(int n) {
    if (n == 0) {
        return;
    }
    System.out.println(n);
    countdown(n - 1);
}
```

bugWhy: "The print came before the check, so the call with n = 0 printed 0 before it stopped. Check the base case first."

Tests:
Fix test 1: `countdown(3)`. Driver: `countdown(3);`. Expected:

```text
3
2
1
```

The planted bug prints:

```text
3
2
1
0
```


Fix test 2: `countdown(0)` [edge: n is 0]. Driver: `countdown(0);`. Expected: nothing.
The planted bug prints `0`.

Fix test 3: `countdown(1), then end`. Driver: `countdown(1); System.out.println("end");`. Expected:

```text
1
end
```

The planted bug prints:

```text
1
0
end
```


**From scratch** (`functions`). Viz: stackFrames, callTree.

Prompt (one line each, at most 50 characters):

```text
Write a method named doubling. It is given n and
a limit, and prints n, 2n, 4n ... on one line
while they are at most the limit, then ends the
line. It calls itself instead of using a loop.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `doubling(3, 50)` [example]. Driver: `doubling(3, 50);` → `3 6 12 24 48`

Test 2: `doubling(1, 1)` [edge: n equals the limit]. Driver: `doubling(1, 1);` → `1`

Test 3: `doubling(10, 5)` [edge: n above the limit]. Driver: `doubling(10, 5);` → nothing

Test 4: `doubling(1, 100)`. Driver: `doubling(1, 100);` → `1 2 4 8 16 32 64`

Test 5: `doubling(5, 40)` [edge: ends exactly at the limit]. Driver: `doubling(5, 40);` → `5 10 20 40`

Test 6: `doubling(1, 4), doubling(2, 8)`. Driver:

```java
doubling(1, 4);
doubling(2, 8);
```

Expected:

```text
1 2 4
2 4 8
```


Reference solution (the largest run is 34 steps):

```java
static void doubling(int n, int limit) {
    if (n > limit) {
        System.out.println();
        return;
    }
    System.out.print(n + " ");
    doubling(n * 2, limit);
}
```

Mutants (line numbers count the solution's lines from 1):

- `base-equal`: line 2: `n > limit` → `n >= limit`. Fails tests 2, 5, 6. Why: "A number equal to the limit is missing: 5 10 20 for 40. Stop only when n is above the limit."
- `no-line-end`: line 3: `System.out.println();` → nothing (the text is removed). Fails test 6. Why: "Two calls ran together on one line. The base case is the last call: let it end the line."
- `adds`: line 7: `n * 2` → `n + 2`. Fails tests 1, 4, 5, 6. Why: "The numbers go up by 2. Each call passes on twice n."
- `print-after`: line 6: `System.out.print(n + " ");` → nothing (the text is removed) and line 7: `doubling(n * 2, limit);` → `doubling(n * 2, limit); System.out.print(n + " ");`. Fails tests 1, 2, 4, 5, 6. Why: "The numbers come out largest first, after the line end. Print n before the call, on the way down."

Hint 1: "Base case: n is above the limit, so end the line and stop. Otherwise print n, then call doubling with 2 x n and the same limit."

Hint 2 (the worked example): "n is 3 and the limit 50. Print 3, then the call with 6 prints 6, then 12, 24 and 48. The call with 96 is above 50: it ends the line and stops."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a method that calls itself with a value closer to the base case | p1, p2, the Trace |
| the base case checked first, before anything is printed | the Fix |
| the base case doing the last job, here ending the line | p1 |
| a call that passes two values on, one of them changed | the Trace |

---

### Day 76 · `java-s05-l14` · Recursion: values coming back

- **Concept.** A recursive method can give back a value. The base case gives back an answer it knows; every other call takes what the smaller call gives back and adds its own part: `n + sum(n - 1)`. The values come back from the deepest call first. The base value must fit: 0 for a sum, 1 for a product.
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: `return n + f(n - 1)`, the base value of a sum and of a product, values coming back in reverse order. Known: the base case (Day 75), factorial and sums by loops (Days 14, 59).
- **Warm-up.** `java-s04-l09` item `p1` (Day 59: 20! fits in a long).

**Watch**

Watch 1 · `w1` · f(n) = n + f(n - 1), base 0: a sum (18 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static int f(int n) {
        if (n == 0) {
            return 0;
        }
        return n + f(n - 1);
    }

    public static void main(String[] args) {
        System.out.println(f(4));
    }
}
```

Output:

```text
10
```

Notes:
- line 4, hit 1: "The base case: f(0) gives back 0 without calling again."
- line 6, hit 1: "f(1) gets 0 back and gives back 1 + 0 = 1 to the frame below it."
- line 6, hit 4: "The last frame, n = 4, gives back 4 + 6 = 10 to main."

Watch 2 · `w2` · One change: n * f(n - 1), still base 0 (18 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static int f(int n) {
        if (n == 0) {
            return 0;
        }
        return n * f(n - 1);
    }

    public static void main(String[] args) {
        System.out.println(f(4));
    }
}
```

Output:

```text
0
```

Notes:
- line 4, hit 1: "The base case still gives back 0."
- line 6, hit 4: "Every product has that 0 in it: 4 x 3 x 2 x 1 x 0 = 0."

Watch 3 · `w3` · One change: base 1, a product: 4! (18 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static int f(int n) {
        if (n == 0) {
            return 1;
        }
        return n * f(n - 1);
    }

    public static void main(String[] args) {
        System.out.println(f(4));
    }
}
```

Output:

```text
24
```

Notes:
- line 4, hit 1: "Now the base case gives back 1, which does not change a product."
- line 6, hit 4: "4 x 6 = 24: this is 4!, the factorial."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w3`; 15 steps. Viz: stackFrames, callTree. Practises: each call uses what the smaller call gave back.

```java
public class Main {
    static int f(int n) {
        if (n == 1) {
            return 2;
        }
        return 2 * f(n - 1);
    }

    public static void main(String[] args) {
        System.out.println(f(4));
    }
}
```

Answer: `16`.

Wrong answer 1: `8`. Why: "f(1) already gives back 2, and the three calls above it double it: 4, 8, 16." Replay line 6, hit 3.

`p2` · "What does this print?" Asks the output; input `choice`, review `w1`, `warmupOk: true`; 20 steps. Viz: stackFrames, callTree. Practises: values come back from the deepest call first.

```java
public class Main {
    static int sum(int n) {
        if (n == 0) {
            return 0;
        }
        int s = n + sum(n - 1);
        System.out.println(s);
        return s;
    }

    public static void main(String[] args) {
        sum(3);
    }
}
```

Answer:

```text
1
3
6
```


Wrong answer 1:

```text
6
3
1
```

Why: "Each print waits until the call below has given back. The deepest call with a sum, n = 1, prints first." Replay line 7, hit 1.

Wrong answer 2:

```text
3
2
1
```

Why: "s is not n: it is n plus what the smaller call gave back, 2 + 1 = 3." Replay line 7, hit 2.

`p3` · "What does this print?" Asks the output; input `text`, review `w2`; 15 steps. Viz: stackFrames, callTree. Practises: the base value is part of the answer: 0 for a sum.

```java
public class Main {
    static int total(int n) {
        if (n == 0) {
            return 1;
        }
        return n + total(n - 1);
    }

    public static void main(String[] args) {
        System.out.println(total(3));
    }
}
```

Answer: `7`.

Wrong answer 1: `6`. Why: "The base case gives back 1, and it is added too: 3 + 2 + 1 + 1 = 7." Replay line 4, hit 1.

**Trace table**

`t1` · "One row each time line 7 runs. Write n and r just before r is given back." Rows: each time line 7 runs (`line`) (4 rows, 22 steps). Columns: `n`, `r`. Given: the first row. Viz: stackFrames, callTree.

```java
public class Main {
    static int fact(int n) {
        if (n == 1) {
            return 1;
        }
        int r = n * fact(n - 1);
        return r;
    }

    public static void main(String[] args) {
        System.out.println(fact(5));
    }
}
```

| n | r |
|---|---|
| `2` | `2` |
| `3` | `6` |
| `4` | `24` |
| `5` | `120` |

Column why: `n`: "The frames give back in the reverse order of their calls: n = 2 first, n = 5 last." `r`: "r is n times what fact(n - 1) gave back: 3 x 2 = 6."

**Planted bug (Fix)**

Story: "sum(n) should give back 1 + 2 + ... + n: 10 for 4. It gives back 4." Viz: stackFrames, callTree.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int sum(int n) {
    if (n == 0) {
        return 0;
    }
    sum(n - 1);
    return n;
}
```

Fixed: line 5 (`sum(n - 1);`) is removed; line 6 (`return n;`) is removed; a new line after line 6: `return n + sum(n - 1);`.

The fixed code:

```java
static int sum(int n) {
    if (n == 0) {
        return 0;
    }
    return n + sum(n - 1);
}
```

bugWhy: "The smaller call's answer was thrown away. Each call must use what the call below gives back: n plus it."

Tests:
Fix test 1: `sum(4)`. Driver: `System.out.println(sum(4));`. Expected: `10`.
The planted bug prints `4`.

Fix test 2: `sum(0), sum(1)` [edge: n is 0 or 1]. Driver: `System.out.println(sum(0) + " " + sum(1));`. Expected: `0 1`.
The planted bug passes this test.

Fix test 3: `sum(3) x 2`. Driver: `System.out.println(sum(3) * 2);`. Expected: `12`.
The planted bug prints `6`.

**From scratch** (`functions`). Viz: stackFrames, callTree.

Prompt (one line each, at most 50 characters):

```text
Write a method named multiply. It is given a and
b (b is 0 or more) and gives back a times b,
using only + and calls to itself: no loop.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `multiply(4, 3)` [example]. Driver: `System.out.println(multiply(4, 3));` → `12`

Test 2: `multiply(7, 0)` [edge: b is 0]. Driver: `System.out.println(multiply(7, 0));` → `0`

Test 3: `multiply(0, 5)` [edge: a is 0]. Driver: `System.out.println(multiply(0, 5));` → `0`

Test 4: `multiply(6, 1)`. Driver: `System.out.println(multiply(6, 1));` → `6`

Test 5: `multiply(1, 9)`. Driver: `System.out.println(multiply(1, 9));` → `9`

Test 6: `multiply(2, 3) + multiply(3, 2)`. Driver:

```java
int a = multiply(2, 3);
int b = multiply(3, 2);
System.out.println(a + b);
```

Expected: `12`.

Reference solution (the largest run is 33 steps):

```java
static int multiply(int a, int b) {
    if (b == 0) {
        return 0;
    }
    return a + multiply(a, b - 1);
}
```

Mutants (line numbers count the solution's lines from 1):

- `base-one`: line 3: `return 0;` → `return 1;`. Fails tests 1, 2, 3, 4, 5, 6. Why: "Every answer is 1 too many. a times 0 is 0: nothing has been added yet."
- `base-a`: line 3: `return 0;` → `return a;`. Fails tests 1, 2, 4, 5, 6. Why: "One a too many: multiply(4, 3) gave back 16. With b equal to 0 there are no a's to add."
- `adds-b`: line 5: `return a + multiply` → `return b + multiply`. Fails tests 1, 3, 4, 5, 6. Why: "It added b, b times. Each call adds a and leaves one fewer to add."
- `drops-a`: line 5: `return a + multiply` → `return multiply`. Fails tests 1, 4, 5, 6. Why: "Every answer is 0: each call passes on what the smaller call gave back without adding a."

Hint 1: "Base case: b is 0, so give back 0. Otherwise give back a plus what multiply gives back for a and one less than b."

Hint 2 (the worked example): "a is 4 and b is 3. The call with b equal to 0 gives back 0. Then b equal to 1 gives back 4 + 0 = 4, b equal to 2 gives back 4 + 4 = 8, and b equal to 3 gives back 4 + 8 = 12."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the base case gives back a value that fits: 0 for adding | p3 |
| each call uses the value the smaller call gives back | p1, p2, the Fix, the Trace |
| one value made smaller in each call and the other passed on | plain use (Day 75's Trace) |
| values come back from the deepest call first | p2, the Trace |

---

### Day 77 · `java-s05-l15` · Before or after the call

- **Concept.** In a recursive method, the lines before the call run on the way down, the largest n first. The lines after the call run on the way back up, when the call below has finished: the smallest n first. Moving a print to after the call turns the order round.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: work after the recursive call, done on the way back up. Known: recursion (Days 75, 76), halving (Day 21).
- **Warm-up.** `java-s05-l14` item `p2` (Day 76: values come back from the deepest call first).

**Watch**

Watch 1 · `w1` · Print before the call: on the way down (17 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static void show(int n) {
        if (n == 0) {
            return;
        }
        System.out.println(n);
        show(n - 1);
    }

    public static void main(String[] args) {
        show(3);
    }
}
```

Output:

```text
3
2
1
```

Notes:
- line 6, hit 1: "The print comes before the call, so it runs on the way down: 3 first."

Watch 2 · `w2` · One change: print after the call (17 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static void show(int n) {
        if (n == 0) {
            return;
        }
        show(n - 1);
        System.out.println(n);
    }

    public static void main(String[] args) {
        show(3);
    }
}
```

Output:

```text
1
2
3
```

Notes:
- line 7, hit 1: "The print waits until the call below is done. The deepest call with a print, n = 1, goes first."
- line 7, hit 3: "On the way back up: 1, 2, then 3 in the first frame."

Watch 3 · `w3` · Both: down, then up (20 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static void show(int n) {
        if (n == 0) {
            return;
        }
        System.out.println("down " + n);
        show(n - 1);
        System.out.println("up " + n);
    }

    public static void main(String[] args) {
        show(3);
    }
}
```

Output:

```text
down 3
down 2
down 1
up 1
up 2
up 3
```

Notes:
- line 3, hit 4: "Three frames wait at their calls. Nothing after a call has run yet."
- line 8, hit 1: "The frame with n = 1 has finished its call: its line after the call runs first."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 21 steps. Viz: stackFrames, callTree. Practises: before the call on the way down, after the call on the way back.

```java
public class Main {
    static void f(int n) {
        if (n == 0) {
            return;
        }
        System.out.print(n);
        f(n - 1);
        System.out.print(n);
    }

    public static void main(String[] args) {
        f(3);
        System.out.println();
    }
}
```

Answer: `321123`.

Wrong answer 1: `321321`. Why: "The second print runs as each frame finishes, deepest first: 1, 2, 3." Replay line 8, hit 1.

Wrong answer 2: `123321`. Why: "The first print is before the call, so it runs on the way down: 3 first." Replay line 6, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`; 22 steps. Viz: stackFrames, callTree. Practises: a print after the call: the smallest n first.

```java
public class Main {
    static void f(int n) {
        if (n == 0) {
            return;
        }
        f(n - 1);
        System.out.print(n * n + " ");
    }

    public static void main(String[] args) {
        f(4);
        System.out.println();
    }
}
```

Answer: `1 4 9 16`.

Wrong answer 1: `16 9 4 1`. Why: "The print is after the call, so f(1) prints first, on the way back up." Replay line 7, hit 1.

**Trace table**

`t1` · "One row each time line 7 runs. Write n and depth just before it prints." Rows: each time line 7 runs (`line`) (4 rows, 21 steps). Columns: `n`, `depth`. Given: the first row. Viz: stackFrames, callTree.

```java
public class Main {
    static void walk(int n, int depth) {
        if (n == 0) {
            return;
        }
        walk(n / 3, depth + 1);
        System.out.println(depth + ": " + n);
    }

    public static void main(String[] args) {
        walk(45, 1);
    }
}
```

| n | depth |
|---|---|
| `1` | `4` |
| `5` | `3` |
| `15` | `2` |
| `45` | `1` |

Column why: `n`: "The prints run on the way back: the deepest frame with a print, n = 1, first." `depth`: "depth counts the frames: 1 for main's call, one more for each call below it."

**Planted bug (Fix)**

Story: "upTo(n) should print 1 to n on one line, smallest first. It prints them largest first." Viz: stackFrames, callTree.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static void upTo(int n) {
    if (n == 0) {
        return;
    }
    System.out.print(n + " ");
    upTo(n - 1);
}
```

Fixed: a new line after line 4: `upTo(n - 1);`; line 6 (`upTo(n - 1);`) is removed.

The fixed code:

```java
static void upTo(int n) {
    if (n == 0) {
        return;
    }
    upTo(n - 1);
    System.out.print(n + " ");
}
```

bugWhy: "The print came before the call, so it ran on the way down, largest first. Print after the call to get the smallest first."

Tests:
Fix test 1: `upTo(3)`. Driver: `upTo(3); System.out.println();`. Expected: `1 2 3`.
The planted bug prints `3 2 1`.

Fix test 2: `upTo(1)` [edge: one number]. Driver: `upTo(1); System.out.println();`. Expected: `1`.
The planted bug passes this test.

Fix test 3: `upTo(5)`. Driver: `upTo(5); System.out.println();`. Expected: `1 2 3 4 5`.
The planted bug prints `5 4 3 2 1`.

**From scratch** (`functions`). Viz: stackFrames, callTree.

Prompt (one line each, at most 50 characters):

```text
Write a method named binary. It is given a whole
number above 0 and prints it in base 2, without
ending the line: 110 for 6. It calls itself.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `binary(6)` [example]. Driver:

```java
binary(6);
System.out.println();
```

Expected: `110`.

Test 2: `binary(1)` [edge: n is 1]. Driver:

```java
binary(1);
System.out.println();
```

Expected: `1`.

Test 3: `binary(8)` [edge: a power of 2]. Driver:

```java
binary(8);
System.out.println();
```

Expected: `1000`.

Test 4: `binary(13)`. Driver:

```java
binary(13);
System.out.println();
```

Expected: `1101`.

Test 5: `binary(255)`. Driver:

```java
binary(255);
System.out.println();
```

Expected: `11111111`.

Test 6: `binary(5), binary(2)`. Driver:

```java
binary(5);
System.out.print(" ");
binary(2);
System.out.println();
```

Expected: `101 10`.

Reference solution (the largest run is 38 steps):

```java
static void binary(int n) {
    if (n == 0) {
        return;
    }
    binary(n / 2);
    System.out.print(n % 2);
}
```

Mutants (line numbers count the solution's lines from 1):

- `before`: line 5: `binary(n / 2);` → `System.out.print(n % 2);` and line 6: `System.out.print(n % 2);` → `binary(n / 2);`. Fails tests 1, 3, 4, 6. Why: "The bits come out backwards: 6 gave 011. Print after the call, so the first bit comes out first."
- `prints-n`: line 6: `n % 2` → `n`. Fails tests 1, 3, 4, 5, 6. Why: "It printed the halves, 1 3 6, not the bits. Each call prints n % 2, the last bit of its n."
- `base-1`: line 2: `n == 0` → `n == 1`. Fails tests 1, 2, 3, 4, 5, 6. Why: "The first 1 is missing. Stop at 0, so that the call with n = 1 prints its 1."
- `line-each`: line 6: `print(` → `println(`. Fails tests 1, 3, 4, 5, 6. Why: "Each bit is on its own line. Print the bits with print, on one line."

Hint 1: "Base case: n is 0, so stop. Otherwise call binary with half of n first, then print the remainder of n by 2, after the call."

Hint 2 (the worked example): "n is 6. The call with 3 runs first, inside it the call with 1, and inside that the call with 0, which stops. On the way back, 1 prints 1, 3 prints 1 and 6 prints 0: 110."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| what comes after the call runs on the way back, the deepest call first | p1, p2, the Trace, the Fix |
| halving n until it is 0 | plain use (Day 21), the Trace (dividing by 3) |
| the last bit, the remainder by 2 | plain use (Day 20) |

---

### Day 78 · `java-s05-l16` · When the base case is wrong

- **Concept.** Every call must get closer to a base case and reach it. If the steps can jump over it, as n - 2 from an odd n jumps over 0, the calls never stop: the frames pile up until the stack is full, and Java stops the program with `StackOverflowError`. A base case such as `n <= 0` catches every value at or past the end.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: calls that never reach the base case, `StackOverflowError`, a base case that catches every value past the end, two recursive cases chosen by an if. Known: the base case (Day 75), values coming back (Day 76).
- **Warm-up.** `java-s05-l15` item `p1` (Day 77: before the call on the way down, after it on the way back).

**Watch**

Watch 1 · `w1` · Steps of 2 from 6 land on 0 (18 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static void skip(int n) {
        if (n == 0) {
            return;
        }
        System.out.print(n + " ");
        skip(n - 2);
    }

    public static void main(String[] args) {
        skip(6);
        System.out.println();
    }
}
```

Output:

```text
6 4 2
```

Notes:
- line 4, hit 1: "6, 4, 2, then 0: steps of 2 from 6 land exactly on the base case."

Watch 2 · `w2` · One change: from 5 the calls never stop (ends at the step limit, 200 steps: `ends: "limit"`). Viz: stackFrames, callTree.

```java
public class Main {
    static void skip(int n) {
        if (n == 0) {
            return;
        }
        System.out.print(n + " ");
        skip(n - 2);
    }

    public static void main(String[] args) {
        skip(5);
        System.out.println();
    }
}
```

Output in the first 200 steps (it goes on in the same way; a trailing space is not shown):

```text
5 3 1 -1 -3 -5 -7 -9 -11 -13 -15 -17 -19 -21 -23 -25 -27 -29 -31 -33 -35 -37 -39 -41 -43 -45 -47 -49 -51 -53 -55 -57 -59 -61 -63 -65 -67 -69 -71 -73 -75 -77 -79 -81 -83 -85 -87 -89 -91 -93 -95 -97 -99 -101 -103 -105 -107 -109 -111 -113 -115 -117 -119 -121 -123 -125
```

Notes:
- line 3, hit 3: "n is 1, and 1 is not 0, so it calls again with -1."
- line 2, hit 4: "n is -1: the calls have jumped over 0. n == 0 will never be true now."
- line 2, hit last: "The frames keep piling up. Java stops a run like this with StackOverflowError when the stack is full."

Watch 3 · `w3` · One change: n <= 0 catches -1 (18 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static void skip(int n) {
        if (n <= 0) {
            return;
        }
        System.out.print(n + " ");
        skip(n - 2);
    }

    public static void main(String[] args) {
        skip(5);
        System.out.println();
    }
}
```

Output:

```text
5 3 1
```

Notes:
- line 4, hit 1: "n is -1, and -1 <= 0 is true. n <= 0 catches 0 and every number below it."

**Predict**

`p1` · "What does this print?" Asks the output; input `choice`, review `w3`; 18 steps. Viz: stackFrames, callTree. Practises: a base case that catches the value past the end.

```java
public class Main {
    static int f(int n) {
        if (n <= 0) {
            return 0;
        }
        return n + f(n - 2);
    }

    public static void main(String[] args) {
        System.out.println(f(7));
    }
}
```

Answer: `16`.

Wrong answer 1: `StackOverflowError`. Why: "n <= 0 is true for -1 as well, so the calls stop at f(-1), which gives back 0." Replay line 4, hit 1.

Wrong answer 2: `15`. Why: "7 + 5 + 3 + 1 = 16, and f(-1) adds 0." Replay line 6, hit 4.

`p2` · "What does this print?" Asks the output; input `choice`, review `w1`, `warmupOk: true`; 18 steps. Viz: stackFrames, callTree. Practises: whether the steps land on the base case.

```java
public class Main {
    static int g(int n) {
        if (n == 0) {
            return 0;
        }
        return 1 + g(n - 2);
    }

    public static void main(String[] args) {
        System.out.println(g(8));
    }
}
```

Answer: `4`.

Wrong answer 1: `StackOverflowError`. Why: "8, 6, 4, 2, 0: steps of 2 from an even number land on 0, so the base case is reached." Replay line 4, hit 1.

Wrong answer 2: `20`. Why: "Each call adds 1, not n: one for each of 8, 6, 4 and 2." Replay line 6, hit 4.

**Trace table**

`t1` · "One row each time path starts (line 2). Write n and step for that call." Rows: each time line 2 runs (`line`) (7 rows, 30 steps). Columns: `n`, `step`. Given: the first row. Viz: stackFrames, callTree.

```java
public class Main {
    static void path(int n, int step) {
        if (n == 1) {
            System.out.println(step + " steps");
            return;
        }
        if (n % 2 == 0) {
            path(n / 2, step + 1);
        } else {
            path(n + 1, step + 1);
        }
    }

    public static void main(String[] args) {
        path(11, 0);
    }
}
```

| n | step |
|---|---|
| `11` | `0` |
| `12` | `1` |
| `6` | `2` |
| `3` | `3` |
| `4` | `4` |
| `2` | `5` |
| `1` | `6` |

Column why: `n`: "An even n is halved, an odd n goes up by 1: 11, 12, 6, 3, 4, 2, 1." `step`: "step goes up by 1 in each call, whichever of the two calls is made."

**Planted bug (Fix)**

Story: "sumDown(n) should give back n + (n - 2) + (n - 4) + ... while the numbers are above 0: 9 for 5. For an odd n it crashes." Viz: stackFrames.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int sumDown(int n) {
    if (n == 0) {
        return 0;
    }
    return n + sumDown(n - 2);
}
```

Fixed: line 2: `if (n <= 0) {`.

The fixed code:

```java
static int sumDown(int n) {
    if (n <= 0) {
        return 0;
    }
    return n + sumDown(n - 2);
}
```

bugWhy: "From an odd n, n - 2 goes from 1 to -1 and never hits 0. n <= 0 stops at 0 and at every number below it."

Tests:
Fix test 1: `sumDown(5)`. Driver: `System.out.println(sumDown(5));`. Expected: `9`.
The planted bug crashes with `StackOverflowError` and prints nothing.

Fix test 2: `sumDown(6)` [edge: an even n]. Driver: `System.out.println(sumDown(6));`. Expected: `12`.
The planted bug passes this test.

Fix test 3: `sumDown(1)` [edge: n is 1]. Driver: `System.out.println(sumDown(1));`. Expected: `1`.
The planted bug crashes with `StackOverflowError` and prints nothing.

**From scratch** (`functions`). Viz: stackFrames, callTree.

Prompt (one line each, at most 50 characters):

```text
Write a method named stepsToZero. It is given n
(0 or more) and gives back how many steps take
n to 0: halve n if it is even, else take away 1.
It calls itself.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `stepsToZero(14)` [example]. Driver: `System.out.println(stepsToZero(14));` → `6`

Test 2: `stepsToZero(0)` [edge: already 0]. Driver: `System.out.println(stepsToZero(0));` → `0`

Test 3: `stepsToZero(1)` [edge: one step]. Driver: `System.out.println(stepsToZero(1));` → `1`

Test 4: `stepsToZero(8)`. Driver: `System.out.println(stepsToZero(8));` → `4`

Test 5: `stepsToZero(15)`. Driver: `System.out.println(stepsToZero(15));` → `7`

Test 6: `stepsToZero(100)`. Driver: `int s = stepsToZero(100);` and `System.out.println(s);` → `9`

Reference solution (the largest run is 42 steps):

```java
static int stepsToZero(int n) {
    if (n == 0) {
        return 0;
    }
    if (n % 2 == 0) {
        return 1 + stepsToZero(n / 2);
    }
    return 1 + stepsToZero(n - 1);
}
```

Mutants (line numbers count the solution's lines from 1):

- `base-one`: line 3: `return 0;` → `return 1;`. Fails tests 1, 2, 3, 4, 5, 6. Why: "Every answer is 1 too many. At 0 no steps are left, so the base case gives back 0."
- `halve-always`: line 8: `n - 1` → `n / 2`. Fails tests 1, 5, 6. Why: "Odd numbers were halved too: 15 went to 7. An odd number takes away 1."
- `swapped`: line 5: `n % 2 == 0` → `n % 2 == 1`. Fails test 5. Why: "The two cases are swapped: odd numbers were halved. Halve n when it is even; take away 1 when it is odd."
- `halving-not-counted`: line 6: `return 1 + stepsToZero` → `return stepsToZero`. Fails tests 1, 4, 5, 6. Why: "The halvings were not counted. Every step, halving or taking away 1, adds 1."

Hint 1: "Base case: n is 0, so no steps are left. Otherwise count 1 step and add what stepsToZero gives back for n halved, or for n - 1 when n is odd."

Hint 2 (the worked example): "n is 14, even: halve to 7. 7 is odd: take away 1, 6. Halve to 3, take away 1 to 2, halve to 1, take away 1 to 0. That is 6 steps, so give back 6."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a base case that every path reaches | p1, p2, the Fix, the Trace |
| two recursive cases, chosen by an if | the Trace |
| each call adds 1 to what the smaller call gives back | plain use (Day 76), p2 |
| even or odd with `% 2` | plain use (Day 20) |

---

### Day 79 · `java-s05-l17` · Recursion on digits

- **Concept.** `n % 10` is the last digit and `n / 10` is the rest of the number: a smaller problem of the same kind. digitSum(n) is the last digit plus digitSum of the rest; with no digits left, n is 0, the sum is 0. A power works the same way: b to the e is b times b to the e - 1, and b to the 0 is 1.
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: recursion on `n / 10`, the answer for the rest combined with the last digit, a power by recursion, a reverse print. Known: peeling digits (Day 52), values coming back (Day 76).
- **Warm-up.** `java-s05-l16` item `p2` (Day 78: whether the steps land on the base case).

**Watch**

Watch 1 · `w1` · digitSum: the last digit plus the sum of the rest (15 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static int digitSum(int n) {
        if (n == 0) {
            return 0;
        }
        return n % 10 + digitSum(n / 10);
    }

    public static void main(String[] args) {
        System.out.println(digitSum(472));
    }
}
```

Output:

```text
13
```

Notes:
- line 2, hit 2: "digitSum(n / 10) works on 47, the number without its last digit: a smaller problem."
- line 4, hit 1: "No digits are left: n is 0, and the sum of no digits is 0."
- line 6, hit 3: "472 % 10 = 2, plus 11 from digitSum(47): 13."

Watch 2 · `w2` · One change: count the digits (15 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static int digitSum(int n) {
        if (n == 0) {
            return 0;
        }
        return 1 + digitSum(n / 10);
    }

    public static void main(String[] args) {
        System.out.println(digitSum(472));
    }
}
```

Output:

```text
3
```

Notes:
- line 6, hit 3: "Each call now adds 1 for its digit, not the digit itself: 472 has 3 digits."

Watch 3 · `w3` · A power: b times b to the e - 1 (21 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static int power(int b, int e) {
        if (e == 0) {
            return 1;
        }
        return b * power(b, e - 1);
    }

    public static void main(String[] args) {
        System.out.println(power(2, 5));
    }
}
```

Output:

```text
32
```

Notes:
- line 4, hit 1: "b to the power 0 is 1: the base case of a product."
- line 6, hit 5: "2 x 16 = 32. b is passed on unchanged; only e gets smaller."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 15 steps. Viz: stackFrames, callTree. Practises: recursion on the rest of the number; a base case of one digit.

```java
public class Main {
    static int f(int n) {
        if (n < 10) {
            return n;
        }
        return f(n / 10);
    }

    public static void main(String[] args) {
        System.out.println(f(5832));
    }
}
```

Answer: `5`.

Wrong answer 1: `2`. Why: "f passes n / 10 on: 583, 58, then 5, which is below 10 and comes back unchanged." Replay line 4, hit 1.

Wrong answer 2: `0`. Why: "The base case is n < 10, so the call with 5 gives back 5 before n gets to 0." Replay line 4, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 18 steps. Viz: stackFrames, callTree. Practises: a power by recursion, base value 1.

```java
public class Main {
    static int power(int b, int e) {
        if (e == 0) {
            return 1;
        }
        return b * power(b, e - 1);
    }

    public static void main(String[] args) {
        System.out.println(power(3, 4));
    }
}
```

Answer: `81`.

Wrong answer 1: `12`. Why: "3 x 4 is 12. power multiplies 3 by itself 4 times: 3 x 3 x 3 x 3 = 81." Replay line 6, hit 4.

Wrong answer 2: `27`. Why: "power(3, 0) gives back 1, and four calls multiply by 3: 81." Replay line 4, hit 1.

`p3` · "What does this print?" Asks the output; input `text`, review `w1`; 22 steps. Viz: stackFrames, callTree. Practises: the last digit first, then the rest.

```java
public class Main {
    static void rev(int n) {
        if (n == 0) {
            return;
        }
        System.out.print(n % 10);
        rev(n / 10);
    }

    public static void main(String[] args) {
        rev(1472);
        System.out.println();
    }
}
```

Answer: `2741`.

Wrong answer 1: `1472`. Why: "The last digit is printed first, before the call: 2, then 7, 4, 1." Replay line 6, hit 1.

**Trace table**

`t1` · "One row each time line 6 finishes. Write n and rest right after it." Rows: each time line 6 runs (`line`) (4 rows, 26 steps). Columns: `n`, `rest`. Given: the first row. Viz: stackFrames, callTree.

```java
public class Main {
    static int big(int n) {
        if (n == 0) {
            return 0;
        }
        int rest = big(n / 10);
        if (n % 10 >= 5) {
            return rest + 1;
        }
        return rest;
    }

    public static void main(String[] args) {
        System.out.println(big(6271));
    }
}
```

| n | rest |
|---|---|
| `6` | `0` |
| `62` | `1` |
| `627` | `1` |
| `6271` | `2` |

Column why: `n`: "The deepest frame finishes first: n = 6, then 62, 627, 6271." `rest`: "rest is how many digits of n / 10 are 5 or more. The last digit decides whether to add 1."

**Planted bug (Fix)**

Story: "digitSum(n) should give back the sum of the digits of n: 13 for 472. It gives back 9." Viz: stackFrames, callTree.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int digitSum(int n) {
    if (n < 10) {
        return 0;
    }
    return n % 10 + digitSum(n / 10);
}
```

Fixed: line 3: `return n;`.

The fixed code:

```java
static int digitSum(int n) {
    if (n < 10) {
        return n;
    }
    return n % 10 + digitSum(n / 10);
}
```

bugWhy: "With one digit left, n < 10, that digit is the sum of what is left. Giving back 0 dropped the first digit."

Tests:
Fix test 1: `digitSum(472)`. Driver: `System.out.println(digitSum(472));`. Expected: `13`.
The planted bug prints `9`.

Fix test 2: `digitSum(7)` [edge: one digit]. Driver: `System.out.println(digitSum(7));`. Expected: `7`.
The planted bug prints `0`.

Fix test 3: `digitSum(1000) + digitSum(55)`. Driver: `System.out.println(digitSum(1000) + digitSum(55));`. Expected: `11`.
The planted bug prints `5`.

**From scratch** (`functions`). Viz: stackFrames, callTree.

Prompt (one line each, at most 50 characters):

```text
Write a method named maxDigit. It is given a
whole number, 0 or more, and gives back its
largest digit: 9 for 3829. It calls itself.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `maxDigit(3829)` [example]. Driver: `System.out.println(maxDigit(3829));` → `9`

Test 2: `maxDigit(7)` [edge: one digit]. Driver: `System.out.println(maxDigit(7));` → `7`

Test 3: `maxDigit(1000)` [edge: zeros after the first digit]. Driver: `System.out.println(maxDigit(1000));` → `1`

Test 4: `maxDigit(46)`. Driver: `System.out.println(maxDigit(46));` → `6`

Test 5: `maxDigit(909)`. Driver: `System.out.println(maxDigit(909));` → `9`

Test 6: `maxDigit(2718)`. Driver: `System.out.println(maxDigit(2718));` → `8`

Test 7: `maxDigit(12) + maxDigit(340)`. Driver: `int a = maxDigit(12);`, `int b = maxDigit(340);` and `System.out.println(a + b);` → `6`

Reference solution (the largest run is 27 steps):

```java
static int maxDigit(int n) {
    if (n < 10) {
        return n;
    }
    int rest = maxDigit(n / 10);
    int last = n % 10;
    if (last > rest) {
        return last;
    }
    return rest;
}
```

Mutants (line numbers count the solution's lines from 1):

- `smallest`: line 7: `last > rest` → `last < rest`. Fails tests 1, 3, 4, 5, 6, 7. Why: "It gives back the smallest digit. Keep the larger of the last digit and the largest digit of the rest."
- `last-only`: line 10: `return rest;` → `return last;`. Fails tests 3, 7. Why: "It gives back the last digit. When the last digit is not larger, the answer is the largest digit of the rest."
- `base-zero`: line 3: `return n;` → `return 0;`. Fails tests 2, 3. Why: "1000 gave back 0: the first digit was dropped. With one digit left, that digit is the largest of what is left."
- `rest-as-number`: line 5: `maxDigit(n / 10)` → `n / 10`. Fails tests 1, 3, 5, 6, 7. Why: "It compared the last digit with the rest as a number, 382. Ask maxDigit for the largest digit of the rest."

Hint 1: "Base case: one digit, below 10, is its own largest digit. Otherwise ask maxDigit about n without its last digit, and give back the larger of that answer and the last digit."

Hint 2 (the worked example): "n is 3829. First the largest digit of 382 comes back: for 38 it is 8, and 2 is smaller, so 8. The last digit of 3829 is 9, larger than 8, so give back 9."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| recursion on n without its last digit, with a one-digit base case | p1, the Fix, the Trace |
| the answer for the rest combined with the last digit | the Trace |
| the larger of two values | plain use (Day 9) |
| the last digit, `n % 10` | plain use (Day 2) |

---

### Day 80 · `java-s05-l18` · Tree recursion

- **Concept.** A method that calls itself twice makes a tree of calls: fib(n) is fib(n - 1) + fib(n - 2). Each call finishes its first call completely before it starts the second. The same small calls are made again and again, so the number of calls grows fast.
- **Length.** About 20 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Methods.** New: two recursive calls in one method, the call tree, repeated calls. Known: Fibonacci by a loop (Day 60), values coming back (Day 76).
- **Warm-up.** `java-s04-l10` item `p2` (Day 60: odd and even Fibonacci numbers).

**Watch**

Watch 1 · `w1` · fib(4): a tree of 9 calls (30 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static int fib(int n) {
        if (n <= 1) {
            return n;
        }
        return fib(n - 1) + fib(n - 2);
    }

    public static void main(String[] args) {
        System.out.println(fib(4));
    }
}
```

Output:

```text
3
```

Notes:
- line 2, hit 2: "fib(4) calls fib(3) first. Its second call, fib(2), waits until fib(3) is completely done."
- line 4, hit 1: "fib(1) is a base case and gives back 1."
- line 6, hit last: "fib(4) = fib(3) + fib(2) = 2 + 1 = 3. The call tree has 9 calls."

Watch 2 · `w2` · One change: fib(5) takes 15 calls (48 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static int fib(int n) {
        if (n <= 1) {
            return n;
        }
        return fib(n - 1) + fib(n - 2);
    }

    public static void main(String[] args) {
        System.out.println(fib(5));
    }
}
```

Output:

```text
5
```

Notes:
- line 2, hit 11: "fib(4) is done with its 9 calls. Now fib(3) is worked out all over again."
- line 6, hit last: "fib(5) = 5 took 15 calls: fib(3) was worked out twice and fib(2) three times."

**Predict**

`p1` · "How many times does fib start (line 2) for fib(4)?" Asks how many `Call` steps there are on line 2 (`ask`: `count`, `line` 2, `event` `Call`); input `text`, review `w1`; 30 steps. Viz: stackFrames, callTree. Practises: two calls per call: the call tree.

```java
public class Main {
    static int fib(int n) {
        if (n <= 1) {
            return n;
        }
        return fib(n - 1) + fib(n - 2);
    }

    public static void main(String[] args) {
        System.out.println(fib(4));
    }
}
```

Answer: `9`.

Wrong answer 1: `4`. Why: "fib(4) calls fib(3) and fib(2), and fib(3) calls fib(2) again: the calls branch. Count them in the call tree." Replay line 2, hit 9.

Wrong answer 2: `5`. Why: "The base cases are calls too: fib(1) starts 3 times and fib(0) twice. With the 4 others that is 9." Replay line 4, hit 5.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 96 steps. Viz: stackFrames, callTree. Practises: adding the answers of two calls.

```java
public class Main {
    static int g(int n) {
        if (n == 0) {
            return 1;
        }
        return g(n - 1) + g(n - 1);
    }

    public static void main(String[] args) {
        System.out.println(g(4));
    }
}
```

Answer: `16`.

Wrong answer 1: `8`. Why: "Each call adds the answers of two calls: 1, 2, 4, 8, then 16 for g(4)." Replay line 6, hit last.

**Trace table**

`t1` · "One row each time fib starts (line 2). Write n and depth for that call." Rows: each time line 2 runs (`line`) (9 rows, 38 steps). Columns: `n`, `depth`. Given: the first row. Viz: stackFrames, callTree.

```java
public class Main {
    static int fib(int n, int depth) {
        if (n <= 1) {
            return n;
        }
        int a = fib(n - 1, depth + 1);
        int b = fib(n - 2, depth + 1);
        return a + b;
    }

    public static void main(String[] args) {
        System.out.println(fib(4, 0));
    }
}
```

| n | depth |
|---|---|
| `4` | `0` |
| `3` | `1` |
| `2` | `2` |
| `1` | `3` |
| `0` | `3` |
| `1` | `2` |
| `2` | `1` |
| `1` | `2` |
| `0` | `2` |

Column why: `n`: "Each call makes its n - 1 call and finishes it completely before its n - 2 call." `depth`: "depth is how far down the tree this call is: 0 for fib(4), 3 at the bottom."

**Planted bug (Fix)**

Story: "ways(n) counts the ways to climb n stairs, 1 or 2 stairs at a time: 5 for 4. It gives back 8." Viz: stackFrames, callTree.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int ways(int n) {
    if (n <= 1) {
        return 1;
    }
    return ways(n - 1) + ways(n - 1);
}
```

Fixed: line 5: `return ways(n - 1) + ways(n - 2);`.

The fixed code:

```java
static int ways(int n) {
    if (n <= 1) {
        return 1;
    }
    return ways(n - 1) + ways(n - 2);
}
```

bugWhy: "Both calls took one stair. The first move is 1 stair or 2: add the ways for n - 1 and for n - 2."

Tests:
Fix test 1: `ways(4)`. Driver: `System.out.println(ways(4));`. Expected: `5`.
The planted bug prints `8`.

Fix test 2: `ways(1), ways(2)` [edge: one or two stairs]. Driver: `System.out.println(ways(1) + " " + ways(2));`. Expected: `1 2`.
The planted bug passes this test.

Fix test 3: `ways(6)`. Driver: `System.out.println(ways(6));`. Expected: `13`.
The planted bug prints `32`.

**From scratch** (`functions`). Viz: stackFrames, callTree.

Prompt (one line each, at most 50 characters):

```text
Write a method named paths. It is given r and c
(0 or more) and gives back how many ways lead r
steps down and c steps right, one step at a
time, in any order. It calls itself.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `paths(2, 2)` [example]. Driver: `System.out.println(paths(2, 2));` → `6`

Test 2: `paths(0, 5)` [edge: no steps down]. Driver: `System.out.println(paths(0, 5));` → `1`

Test 3: `paths(3, 0)` [edge: no steps right]. Driver: `System.out.println(paths(3, 0));` → `1`

Test 4: `paths(1, 1)`. Driver: `System.out.println(paths(1, 1));` → `2`

Test 5: `paths(2, 3)`. Driver: `System.out.println(paths(2, 3));` → `10`

Test 6: `paths(3, 1)`. Driver: `System.out.println(paths(3, 1));` → `4`

Test 7: `paths(4, 4)`. Driver: `int p = paths(4, 4);` and `System.out.println(p);` → `70`

Reference solution (the largest run is 420 steps):

```java
static int paths(int r, int c) {
    if (r == 0 || c == 0) {
        return 1;
    }
    return paths(r - 1, c) + paths(r, c - 1);
}
```

Mutants (line numbers count the solution's lines from 1):

- `base-zero`: line 3: `return 1;` → `return 0;`. Fails tests 1, 2, 3, 4, 5, 6, 7. Why: "Every answer is 0. When r or c is 0 there is exactly one way: straight along the edge."
- `one-way`: line 5: `paths(r - 1, c) + paths(r, c - 1)` → `paths(r - 1, c)`. Fails tests 1, 4, 5, 6, 7. Why: "Every answer is 1. The first step is down or right: add the ways after each."
- `down-twice`: line 5: `paths(r, c - 1)` → `paths(r - 1, c)`. Fails tests 1, 5, 6, 7. Why: "It counted a step down twice. The second call is for a step right: c - 1."
- `plus-one`: line 5: `paths(r, c - 1);` → `paths(r, c - 1) + 1;`. Fails tests 1, 4, 5, 6, 7. Why: "The answers are too large: each call added 1 more. Only the base case counts a way."

Hint 1: "If r or c is 0 there is one way: straight. Otherwise the first step is down or right: add the ways for r - 1 and c, and for r and c - 1."

Hint 2 (the worked example): "r and c are both 2. A step down first leaves 1 and 2, which has 3 ways. A step right first leaves 2 and 1, also 3 ways. 3 + 3 = 6."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a method that calls itself twice and adds the two answers | p1, p2, the Fix, the Trace |
| the two calls are for two different smaller problems | the Fix |
| a base case that every path reaches | plain use (Day 78) |

---

### Day 81 · `java-s05-l19` · Loop or recursion

- **Concept.** What a loop repeats, recursion can do too, and the other way round. A loop changes its variables in place, in one frame; recursion passes the new values to a new frame each time. The loop's condition to go on becomes the base case the other way round: `while (n > 0)` becomes `if (n <= 0)`, stop.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write (two methods).
- **Methods.** New: the same job as a loop and as recursion, side by side. Known: loops (Stage 2), recursion (Days 75 to 80), Euclid's method (Day 61).
- **Warm-up.** `java-s04-l11` item `p1` (Day 61: Euclid's method by a loop).

**Watch**

Watch 1 · `w1` · Adding digits with a loop: one frame (19 steps). Viz: stackFrames, iterationTable(line 4: n, sum).

```java
public class Main {
    static int sumDigitsLoop(int n) {
        int sum = 0;
        while (n > 0) {
            sum = sum + n % 10;
            n = n / 10;
        }
        return sum;
    }

    public static void main(String[] args) {
        System.out.println(sumDigitsLoop(4096));
    }
}
```

Output:

```text
19
```

Notes:
- line 6, hit 4: "One frame did all the work: sum and n changed in place, round after round."
- line 8, hit 1: "4 + 0 + 9 + 6 = 19."

Watch 2 · `w2` · The same job by recursion: a frame per digit (18 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static int sumDigits(int n) {
        if (n == 0) {
            return 0;
        }
        return n % 10 + sumDigits(n / 10);
    }

    public static void main(String[] args) {
        System.out.println(sumDigits(4096));
    }
}
```

Output:

```text
19
```

Notes:
- line 2, hit 5: "Five frames: one for each digit and one for n = 0. The loop's n > 0 became the base case n == 0."
- line 6, hit 4: "19 again. The loop changed n; here each frame has its own n."

Watch 3 · `w3` · One change: a longer number, more frames (33 steps). Viz: stackFrames, callTree.

```java
public class Main {
    static int sumDigits(int n) {
        if (n == 0) {
            return 0;
        }
        return n % 10 + sumDigits(n / 10);
    }

    public static void main(String[] args) {
        System.out.println(sumDigits(123456789));
    }
}
```

Output:

```text
45
```

Notes:
- line 4, hit 1: "Nine digits: ten frames at once. The loop would still use one."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 15 steps. Viz: stackFrames, iterationTable(line 3: n). Practises: a loop that changes n in place.

```java
public class Main {
    static void countBy(int n, int k) {
        while (n > 0) {
            System.out.print(n + " ");
            n = n - k;
        }
        System.out.println();
    }

    public static void main(String[] args) {
        countBy(10, 4);
    }
}
```

Answer: `10 6 2`.

Wrong answer 1: `10 6 2 -2`. Why: "When n is -2, n > 0 is false: the loop stops before printing it." Replay line 3, hit 4.

`p2` · "The same job as a method that calls itself. What does it print?" Asks the output; input `text`, review `w2`; 18 steps. Viz: stackFrames, callTree. Practises: the loop's condition turned round as the base case.

```java
public class Main {
    static void countBy(int n, int k) {
        if (n <= 0) {
            System.out.println();
            return;
        }
        System.out.print(n + " ");
        countBy(n - k, k);
    }

    public static void main(String[] args) {
        countBy(10, 4);
    }
}
```

Answer: `10 6 2`.

Wrong answer 1: `2 6 10`. Why: "The print comes before the call, as it did in the loop: on the way down, 10 first." Replay line 7, hit 1.

Wrong answer 2: `10 6 2 -2`. Why: "n <= 0 is the loop's n > 0 turned round: the call with -2 stops before it prints." Replay line 3, hit 4.

**Trace table**

`t1` · "One row each time gcd starts (line 2). Write a and b for that call." Rows: each time line 2 runs (`line`) (4 rows, 15 steps). Columns: `a`, `b`. Given: the first row. Viz: stackFrames, callTree.

```java
public class Main {
    static int gcd(int a, int b) {
        if (b == 0) {
            return a;
        }
        return gcd(b, a % b);
    }

    public static void main(String[] args) {
        System.out.println(gcd(48, 18));
    }
}
```

| a | b |
|---|---|
| `48` | `18` |
| `18` | `12` |
| `12` | `6` |
| `6` | `0` |

Column why: `a`: "Each call passes its b on as the new a." `b`: "The new b is a % b: 48 % 18 = 12. Day 61's loop did the same in one frame."

**Planted bug (Fix)**

Story: "digits(n) should give back how many digits n has, as the loop version does: 3 for 472. It gives back 2." Viz: stackFrames, callTree.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int digits(int n) {
    if (n < 10) {
        return 0;
    }
    return 1 + digits(n / 10);
}
```

Fixed: line 3: `return 1;`.

The fixed code:

```java
static int digits(int n) {
    if (n < 10) {
        return 1;
    }
    return 1 + digits(n / 10);
}
```

bugWhy: "A number below 10 still has one digit. The loop counted it in its last round; here the base case must give back 1."

Tests:
Fix test 1: `digits(472)`. Driver: `System.out.println(digits(472));`. Expected: `3`.
The planted bug prints `2`.

Fix test 2: `digits(5)` [edge: one digit]. Driver: `System.out.println(digits(5));`. Expected: `1`.
The planted bug prints `0`.

Fix test 3: `digits(10) + digits(99999)`. Driver: `System.out.println(digits(10) + digits(99999));`. Expected: `7`.
The planted bug prints `5`.

**From scratch** (`functions`). Viz: stackFrames, callTree.

Prompt (one line each, at most 50 characters):

```text
Write isPowLoop and isPowRec. Each is given a
whole number above 0 and answers whether it is
a power of 2 (1, 2, 4, 8 ...). isPowLoop uses a
loop; isPowRec calls itself.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `isPowLoop(8), isPowRec(8)` [example]. Driver: `System.out.println(isPowLoop(8) + " " + isPowRec(8));` → `true true`

Test 2: `isPowLoop(1), isPowRec(1)` [edge: n is 1]. Driver: `System.out.println(isPowLoop(1) + " " + isPowRec(1));` → `true true`

Test 3: `isPowLoop(12), isPowRec(12)`. Driver: `System.out.println(isPowLoop(12) + " " + isPowRec(12));` → `false false`

Test 4: `isPowLoop(3), isPowRec(3)` [edge: odd, above 1]. Driver: `System.out.println(isPowLoop(3) + " " + isPowRec(3));` → `false false`

Test 5: `isPowLoop(1024), isPowRec(1024)`. Driver: `System.out.println(isPowLoop(1024) + " " + isPowRec(1024));` → `true true`

Test 6: `isPowLoop(96), isPowRec(96)`. Driver: `boolean a = isPowLoop(96);`, `boolean b = isPowRec(96);` and `System.out.println(a + " " + b);` → `false false`

Reference solution (the largest run is 69 steps):

```java
static boolean isPowLoop(int n) {
    while (n % 2 == 0) {
        n = n / 2;
    }
    return n == 1;
}

static boolean isPowRec(int n) {
    if (n == 1) {
        return true;
    }
    if (n % 2 == 1) {
        return false;
    }
    return isPowRec(n / 2);
}
```

Mutants (line numbers count the solution's lines from 1):

- `loop-ends-0`: line 5: `n == 1` → `n == 0`. Fails tests 1, 2, 5. Why: "isPowLoop says false for every n. Halving a power of 2 ends at 1, not 0: ask whether 1 is left."
- `loop-odd-left`: line 5: `n == 1` → `n % 2 == 1`. Fails tests 3, 4, 6. Why: "isPowLoop says true for every n: after the loop n is always odd. Ask whether 1 is left."
- `rec-base-false`: line 10: `return true;` → `return false;`. Fails tests 1, 2, 5. Why: "isPowRec says false for every n. 1 is a power of 2, 2 to the 0: the base case answers true."
- `rec-even-false`: line 12: `n % 2 == 1` → `n % 2 == 0`. Fails tests 1, 4, 5. Why: "isPowRec turned down every even number. An odd number above 1 is the one that cannot be a power of 2."

Hint 1: "Halve n while it is even; if 1 is left, it is a power of 2. As recursion: 1 is the base case, true; an odd number above 1 is false; an even one asks about half of n."

Hint 2 (the worked example): "n is 8. 8 is even, so halve: 4, then 2, then 1. 1 is left, so true. By recursion: 8 asks about 4, 4 asks about 2, 2 asks about 1, and 1 answers true."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the same job as a loop and as recursion; the loop's condition turned round is the base case | p1, p2 |
| a loop changes n in one frame; recursion passes the new n to a new frame | p1, p2, the Trace |
| the base case answers what the loop's last round answers | the Fix |
| halving while n is even | plain use (Days 20, 21) |
| a false as soon as the answer is known | plain use (Day 71) |

---

### Day 82 · `java-s05-l20` · Stage 5 finale: a program of three methods

- **Concept.** A whole program from methods: each method does one job and has a name that says it, and main puts them together. Here `isPrime` and `reverse` are the jobs, and main tries each number of a range.
- **Length.** About 30 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write (`file`).
- **Methods.** New: nothing; everything of Days 63 to 81 in one file. Known: methods, return values, boolean methods, methods calling methods.
- **Warm-up.** `java-s05-l19` item `p1` (Day 81: a loop that changes n in place).

**Watch**

Watch 1 · `w1` · digitalRoot hands each round to digitSum (48 steps). Viz: stackFrames.

```java
public class Main {
    static int digitSum(int n) {
        int sum = 0;
        while (n > 0) {
            sum = sum + n % 10;
            n = n / 10;
        }
        return sum;
    }

    static int digitalRoot(int n) {
        while (n >= 10) {
            n = digitSum(n);
        }
        return n;
    }

    public static void main(String[] args) {
        System.out.println(digitalRoot(9875));
    }
}
```

Output:

```text
2
```

Notes:
- line 13, hit 1: "digitalRoot hands the job of adding digits to digitSum: 9875 becomes 29."
- line 13, hit 2: "29 becomes 11, still two digits, so once more."
- line 15, hit 1: "11 becomes 2, one digit: the root of 9875 is 2."

Watch 2 · `w2` · One change: one digit, no rounds (6 steps). Viz: stackFrames.

```java
public class Main {
    static int digitSum(int n) {
        int sum = 0;
        while (n > 0) {
            sum = sum + n % 10;
            n = n / 10;
        }
        return sum;
    }

    static int digitalRoot(int n) {
        while (n >= 10) {
            n = digitSum(n);
        }
        return n;
    }

    public static void main(String[] args) {
        System.out.println(digitalRoot(7));
    }
}
```

Output:

```text
7
```

Notes:
- line 15, hit 1: "7 has one digit: the loop does not run, and digitSum is never called."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 23 steps. Viz: stackFrames. Practises: a helper called in a loop by another method.

```java
public class Main {
    static int square(int n) {
        return n * n;
    }

    static int sumSquares(int a, int b) {
        int s = 0;
        for (int i = a; i <= b; i++) {
            s = s + square(i);
        }
        return s;
    }

    public static void main(String[] args) {
        System.out.println(sumSquares(2, 4));
    }
}
```

Answer: `29`.

Wrong answer 1: `9`. Why: "sumSquares adds square(i) for every i from 2 to 4: 4 + 9 + 16." Replay line 11, hit 1.

Wrong answer 2: `20`. Why: "2 to 4 includes 4: 4 + 9 + 16 = 29." Replay line 11, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`; 22 steps. Viz: stackFrames. Practises: a boolean helper used inside an if of another method.

```java
public class Main {
    static boolean isEven(int n) {
        return n % 2 == 0;
    }

    static int next(int n) {
        if (isEven(n)) {
            return n / 2;
        }
        return 3 * n + 1;
    }

    public static void main(String[] args) {
        int n = 6;
        n = next(n);
        n = next(n);
        n = next(n);
        System.out.println(n);
    }
}
```

Answer: `5`.

Wrong answer 1: `10`. Why: "Three calls: 6 becomes 3, 3 becomes 10, and 10 becomes 5." Replay line 17, hit 1.

Wrong answer 2: `3`. Why: "n stores each answer and passes it on: 6, 3, 10, then 5." Replay line 16, hit 1.

**Trace table**

`t1` · "One row each time line 20 runs. Write n and r right after it runs." Rows: each time line 20 runs (`line`) (6 rows, 131 steps). Columns: `n`, `r`. Given: the first row. Viz: stackFrames.

```java
public class Main {
    static int digitSum(int n) {
        int sum = 0;
        while (n > 0) {
            sum = sum + n % 10;
            n = n / 10;
        }
        return sum;
    }

    static int digitalRoot(int n) {
        while (n >= 10) {
            n = digitSum(n);
        }
        return n;
    }

    public static void main(String[] args) {
        for (int n = 16; n <= 21; n++) {
            int r = digitalRoot(n);
            System.out.print(r + " ");
        }
        System.out.println();
    }
}
```

| n | r |
|---|---|
| `16` | `7` |
| `17` | `8` |
| `18` | `9` |
| `19` | `1` |
| `20` | `2` |
| `21` | `3` |

Column why: `n`: "main tries each number from 16 to 21." `r`: "16 gives 1 + 6 = 7; 19 gives 10, then 1: digitSum is called twice."

**Planted bug (Fix)**

Story: "nextPrime(n) should give back the smallest prime above n: 11 for 7. For 7 it gives back 7." Viz: stackFrames.

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static boolean isPrime(int n) {
    if (n < 2) {
        return false;
    }
    for (int d = 2; d * d <= n; d++) {
        if (n % d == 0) {
            return false;
        }
    }
    return true;
}

static int nextPrime(int n) {
    int k = n;
    while (!isPrime(k)) {
        k = k + 1;
    }
    return k;
}
```

Fixed: line 14: `int k = n + 1;`.

The fixed code:

```java
static boolean isPrime(int n) {
    if (n < 2) {
        return false;
    }
    for (int d = 2; d * d <= n; d++) {
        if (n % d == 0) {
            return false;
        }
    }
    return true;
}

static int nextPrime(int n) {
    int k = n + 1;
    while (!isPrime(k)) {
        k = k + 1;
    }
    return k;
}
```

bugWhy: "k started at n, so a prime n gave back itself. The search for a prime above n starts at n + 1."

Tests:
Fix test 1: `nextPrime(7)`. Driver: `System.out.println(nextPrime(7));`. Expected: `11`.
The planted bug prints `7`.

Fix test 2: `nextPrime(8)` [edge: n is not prime]. Driver: `System.out.println(nextPrime(8));`. Expected: `11`.
The planted bug passes this test.

Fix test 3: `nextPrime(13), nextPrime(1)`. Driver: `System.out.println(nextPrime(13) + " " + nextPrime(1));`. Expected: `17 2`.
The planted bug prints `13 2`.

**From scratch** (`file`, input `int n`). Viz: stackFrames.

Prompt (one line each, at most 50 characters):

```text
main starts with a whole number named n. Print,
on one line, every emirp from 2 to n: a prime
whose reversed digits make a different prime
(13, because 31 is prime). Use methods.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 40` [example] → `13 17 31 37`

Test 2: `n = 12` [edge: below the first emirp] → nothing

Test 3: `n = 13` [edge: n is the first emirp] → `13`

Test 4: `n = 2` [edge: the smallest n] → nothing

Test 5: `n = 20` → `13 17`

Test 6: `n = 75` → `13 17 31 37 71 73`

Reference solution (the largest run is 1437 steps):

```java
public class Main {
    static boolean isPrime(int n) {
        if (n < 2) {
            return false;
        }
        for (int d = 2; d * d <= n; d++) {
            if (n % d == 0) {
                return false;
            }
        }
        return true;
    }

    static int reverse(int n) {
        int rev = 0;
        while (n > 0) {
            rev = rev * 10 + n % 10;
            n = n / 10;
        }
        return rev;
    }

    public static void main(String[] args) {
        int n = 40;
        for (int k = 2; k <= n; k++) {
            if (isPrime(k)) {
                int r = reverse(k);
                if (r != k && isPrime(r)) {
                    System.out.print(k + " ");
                }
            }
        }
        System.out.println();
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `palindromes-too`: line 28: `r != k && ` → nothing (the text is removed). Fails tests 1, 2, 3, 4, 5, 6. Why: "2, 3, 5, 7 and 11 are in the list: they read the same backwards. An emirp's reverse is a different number."
- `reverse-not-checked`: line 28: ` && isPrime(r)` → nothing (the text is removed). Fails tests 1, 5, 6. Why: "19 is in the list, but 91 = 7 x 13 is not prime. The reverse must be prime too."
- `one-short`: line 25: `k <= n` → `k < n`. Fails test 3. Why: "n itself is missing when it is an emirp. Go up to and including n."
- `divisor-1`: line 6: `int d = 2` → `int d = 1`. Fails tests 1, 3, 5, 6. Why: "Nothing is printed: every number divides by 1, so none counts as prime. Try divisors from 2."

Hint 1: "Write isPrime and reverse as methods. In main, for each k from 2 to n, print k if it is prime, its reverse is a different number, and the reverse is prime too."

Hint 2 (the worked example): "n is 40. 13 is prime, and its reverse 31 is different and prime: print 13. 11 is prime but reads 11 backwards: skip it. 19 is prime but 91 is 7 x 13: skip it. The list is 13 17 31 37."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a boolean helper used in an if, together with other conditions | the Fix, p2 |
| a helper's answer passed to another helper (reverse, then isPrime) | p1, the Trace |
| main trying each number of a range and calling the helpers for it | the Trace |
| isPrime as a method | plain use (Day 71), the Fix |
| reversing a number | plain use (Day 53) |
| a whole file with three methods | plain use (Day 62's `file` mode, Days 70 and 73) |

---
## Stage 5 Writes

These are added to the table of Writes used in `CURRICULUM.md`.

| Days | Writes used |
|---|---|
| 63 to 67 | a method that prints the odd numbers 1 to 15 on one line; the first `count` multiples of n on one line; 1 x 1 + 2 x 2 + ... + n x n given back; how many zeros a number ends with; a taxi fare with a night rate, as a `double` |
| 68 to 72 | the product of the digits; the first digit; happy numbers (the sum of the squares of the digits, repeated until 1 or 4); whether each digit is smaller than the next; the sum from a to b and from 1 to n, as two overloads |
| 73 to 77 | a centred pyramid with a trunk of two rows, from `printRow`; a wallet of 100 coins in a static field, `spend` answering whether it could and `left` giving back what is left; n, 2n, 4n ... up to a limit, by recursion; a times b with only `+`, by recursion; n in base 2, by recursion |
| 78 to 82 | the steps that take n to 0 (halve if even, else take away 1), by recursion; the largest digit, by recursion; the ways from one corner of a grid to the other (r steps down, c right), by two recursive calls; whether n is a power of 2, by a loop and by recursion; the emirps from 2 to n (`file`) |

## Where this differs from the day list in `CURRICULUM.md`

The titles and ideas of the day list are kept. The Writes avoid every Write of Stages 1 to 4 and the plain program of each lesson's own Watch, Predict, Trace and Fix. So several Writes take the day's idea to a problem other than the one the day list names:

- **Day 71** (`isPrime`, `isPalindrome`): whether the digits increase. `isPrime` is Watch 1 and 2 and the Fix, and `isPalindrome` is Watch 3. A palindrome number is part of Day 54's Write, and Stage 7 has palindromes of text.
- **Day 76** (factorial and sum): `multiply` with only `+`. The sum is Watch 1, a product Watch 2 and 3, and the factorial the Trace. The factorial is also Day 22's Fix and Day 59's Watch, and the sum 1 to n is part of Day 72's Write.
- **Day 79** (sum of digits, power, reverse): the largest digit. The digit sum is Watch 1 and the Fix, the power Watch 3 and `p2`, the reverse `p3`. Reversing is Days 53 and 54.
- **Day 80** (Fibonacci): the grid paths. Fibonacci is Watch 1 and 2 and the Trace, and Day 60's Write is the even Fibonacci sum. The grid paths show the same idea, two smaller calls added together.
- **Day 81** (the same problem both ways): whether n is a power of 2, by a loop and by recursion. The digit sum both ways is Watch 1 and 2, counting down by k both ways is `p1` and `p2`, and Euclid's method is the Trace.
- **Day 82** ("a program of three methods"): the emirps up to n. The program has three methods counting `main`: `isPrime`, `reverse` and `main`. A third helper would only split `main`'s loop, which the learner can do but no test can ask for. Primes up to n is Day 32's Write, and a number plus its reverse is part of Day 54's. An emirp needs both, and a check that the reverse is a different number.
- **Day 73** (`printRow`): a pyramid with a trunk. The right-aligned triangle is Watch 1, the left one Watch 2, a slope the Fix. The pyramids of Days 39 and 40 are of digits and `#`, upside down, without the helper.
- **Day 74** ("static fields and hiding"): a wallet. The day list gave no Write. The first one, an average kept in two static fields, was replaced by the user's decision of 2026-12-13 because Stage 6's Day 84 is "sum and average" of an array. A coin counter that changes only if a check passes, with a `boolean` answer, uses the lesson's idea (a field two methods share) and none of Stage 6's or of the earlier Writes' problems; the counter field of Watch 1, `ticket()` of the Fix and `offer` of the Trace are different programs.
- **Day 70** ("three frames deep"): happy numbers, which need `isHappy` to call `digitSquares` again and again. Watch 3 and `p2` are a method that calls another (`cube` calls `square`, `quad` calls `twice` twice), and the Trace and the Fix are three frames deep.

The other Writes are new problems on the day's idea. Some are close to an earlier program, and the closeness is chosen:

- **Day 63:** the body of `odds` is a Stage 2 loop, on purpose. The only new thing is the method around it, so on the first Write of the stage the learner types a header and nothing they have not typed before.
- **Day 64:** `multiples` is close to Day 15's multiplication table, but it prints on one line and is given both numbers. The table printed n x i = product on ten lines.
- **Day 75:** `doubling` is the doubling loop of Day 22's Watch 1, made recursive. Day 22's Write was the smallest square, so this does not repeat a Write.
- **Day 78:** `stepsToZero` halves and takes away 1. Day 21's Write only halves, and counts the halvings down to 1.

Two lessons differ from the day list in the program they show, not the Write:

- **Day 69**'s Fix is in `file` mode, not `functions`. Its bug, a returned value that `main` does not store, can only be fixed in `main`.
- **Day 78**'s Watch 2 ends at the step limit, not with `StackOverflowError` (see "Interpreter features", point 1). The exception itself is met in the Fix.

**For P6.** Stage 6 (arrays) meets several Stage 5 problems again with arrays: the largest of several values (Day 79's largest digit), an average (Day 74's first Write, since replaced), a sum over a range (Day 72). Those are new with arrays, but P6 must check its Writes against the Stage 5 Writes above and not repeat them. Day 74's Write is a wallet (M28; the first Write, an average of numbers given one at a time in two static fields, was replaced because it overlapped Day 84); Day 84's "sum and average" walks an array and keeps its Write. Digits stay Stage 4's and 5's: an array of the digits of a number would repeat Days 68 and 79.
