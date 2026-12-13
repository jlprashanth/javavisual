# Stage 10: Exceptions (Days 133 to 138)

The full specification of the 6 Stage 10 lessons, written by P10 (2026-12-11) for the lesson milestone M49, which builds on M48 (level J10 and the exception unwinding visualizer). It follows "P milestones: the rules" in `MILESTONES.md` and has the form of `docs/curriculum/stage-09.md`: every program, note, answer and text is given in full, so that a lesson file can be written from its entry without new decisions.

**Written ahead of the interpreter.** By the user's decision (2026-12-10), the P milestones run ahead of their stages' build milestones. The interpreter at commit `937f02c` implements levels J1a, J1b and J2, which Stages 1 to 4 use. It runs no method other than `main` (J5, M24), no array (J6, M30), no class but `Main` (J8a and J8b, M37 and M38) and no `try`, `throw` or exception class (J10, M48). `types` mode (M39), the heap graph (M34b) and the exception unwinding visualizer (M48) do not exist yet. So P10 could not check these lessons on it. Every expected output here was produced and checked with the JDK only. The comparison with the interpreter, the lesson validator and `QualityBarTest` on real lesson files come in the build milestones: M48 runs the catalog's J10 cases, and M49 writes these lessons as files and runs every check on them. A difference found there is a mismatch to be fixed under their rules, and listed in `PROGRESS.md`.

## How the entries were made and checked

Every program in this file was compiled and run with the JDK (OpenJDK 21.0.13.1, Temurin): every Watch, Predict and Trace program, the Fix's code and fixed code with each Fix test, and the Write's reference solution and every mutant with each Write test. That is 282 runs: 35 Watch, Predict and Trace programs, 42 Fix runs, 41 reference runs and 164 mutant runs. `types`-mode programs were assembled as `INTERPRETER_SPEC.md` section 10.1 does: the classes, a blank line, `public class Main {`, `main` with the test's driver lines. Day 138's Write is in `file` mode: each test replaces the initializer of `texts` (`inputOverrides`). Every output in this file is the JDK's, and so is every exception type and message.

**Step counts without the interpreter.** Step counts and step references (note positions, replays, trace rows) need a trace, and no J10 trace exists yet. As in P5 to P9, they were counted by a second run of every program with a counter added at each place where `INTERPRETER_SPEC.md` section 4 puts a step. The rules of `stage-09.md` are kept (`Start` and `End`; one step per statement after its effect; a `Condition` per check; a `for` loop's init and update; a for-each's `Condition` and `Declare` per value and a last `Condition`; `Call` and `Return`; `New`, field starting values and the constructor's `Call` and `Return`), with these for Stage 10 (rule 4.7):

- **A throw.** A `Throw` step on the line where the exception happens: the `throw` statement's line, or the line of the operation or library call that throws (`/`, `a[i]`, `Integer.parseInt`). Nothing of the statement that threw is stored: no `Assign`, `Declare` or `Print` follows it.
- **Unwinding.** With no matching catch in a frame, one `Unwind` step for that frame, on the line it was executing (for `main`, the line of the call that threw into it). A frame whose `try` has a `finally` runs it first: a `Finally` step on the `finally` line, its body's steps, then the frame's `Unwind` (see "Interpreter features", point 6).
- **A catch.** A `Catch` step on the `catch` line of the frame that handles it, then the catch body's steps.
- **`finally`.** A `Finally` step on the `finally` line, then its body, whether `try` ended normally, a catch ran, or the exception goes on. After a `return` inside `try` or a catch: the `Return` step on the `return` line when its value is picked, then the `Finally` step and its body, then the caller's next step (see "Interpreter features", point 3).
- **An exception object made with `new`.** An exception class of the learner's own is an object like any other: `New`, then the constructor's `Call` and `Return` (`super(message)` gives no step), then the `Throw`. A library exception (`new IOException("...")`, `new IllegalArgumentException("...")`) appears with no step of its own, as a library collection does in `stage-09.md` (rule 4.5; see "Interpreter features", point 2).
- **An uncaught exception.** After the `Unwind` of `main` the trace ends; there is no `End` step.

The counter was first checked against the catalog. Every step check of the catalog cases it can run matches: 41 checks (`steps`, `count` and `events line=`) in J1a, J2, J5, J8a, J8b and J10, among them TC-X01's `Return | Throw | Unwind` on one line, TC-X02's `Throw`, `Catch` and `Finally` lines, TC-X04's 2 `Unwind` steps, TC-X08's 2 `Finally` steps and TC-X10's 3. Three cases ran but did not count the same as the JDK printed: TC-C15 is the step-limit test, TC-D12's stack overflow comes at another depth with the counter's frames, and TC-O10's `NullPointerException` message differs (only the type is compared). The other cases use styles no program here uses (a `++` inside an expression, an `if` without braces, `switch`, labels, `this(...)`) and the counter refuses them. A check run on every program of this file refuses those styles too. The counted run printed exactly what the plain run printed, and ended the same way, in all 282 runs.

These counts follow the specification's rules; the interpreter has not produced them. M49 checks every count and every step reference again on the interpreter's traces.

The script that ran the programs also checked the rules that `stage-09.md` lists:

- **Counts and lengths.**
  - 2 to 4 Watch segments, with 1 to 4 notes of at most 120 characters each, no two on the same step.
  - Segment titles of at most 60 characters, Predict prompts of at most 120.
  - Each `why` at most 160 characters; the Fix story and `bugWhy` at most 160.
  - Two hints of at most 240 characters.
  - At most 4 Write prompt lines of at most 50 characters each.
  - 4 to 8 Write tests, with one example and at least two edge tests whose labels have at most 40 characters; 3 to 6 mutants. 2 to 4 Fix tests.
  - At most 40 lines in a program, and no code line longer than 80 characters (a driver line counted with the 8 spaces it gets in `main`).
- **Step references.** Every note, replay and trace row names a step that exists in that program's counted trace.
- **Step limits.**
  - Every Watch, Predict and Trace program stays within 200 steps. The largest is 54, Day 136's Trace.
  - Every reference run stays within 2000 steps. The largest is 42, Day 138's test 1.
- **Endings.** Six programs end with a crash, and say so (`ends`): Day 133's Watch 1, 2 and 3 (`ArithmeticException`), `p1` (`ArrayIndexOutOfBoundsException`) and `p2` (`NumberFormatException`), and Day 136's Watch 2 (`IOException`). Every other Watch, Predict and Trace program ends normally. Each wrong answer differs from the answer.
- **Trace tables.** Each table has 3 to 12 rows. Each column is a variable that exists at every row; the first row is given, and at least half the cells are blank.
- **The Fix.** The code and the fixed code differ in one or two lines, the code fails at least one Fix test, and the fixed code passes every one.
- **Mutants.** Each mutant:
  - changes at most two lines, with `find` occurring once on its line;
  - compiles with `javac`;
  - fails at least one test;
  - never reaches 20,000 steps and never crashes (an exception that leaves the learner's code would get the generic crash feedback first, before any mutant is matched);
  - gives outputs different from every other mutant.
- **Item 7, as `QualityBarTest` checks it.** With numbers and input names blanked, no Write's solution is the program of any Watch, Predict, Trace or Fix of its lesson, nor another lesson's Write.
- **Hint 2** has numbers and none of the code marks `; { } System == <= >= ++ -- += -= && || !=`. Hint 1 has none of them either.
- **V35.** No prompt line contains the header of a method or class of the solution.
- **One `warmupOk` item per lesson.**

Three rules were checked by hand, because no test reads them:

- **Item 11.** Every idea a Write needs is practised in a Predict, the Trace or the Fix of the same lesson before the Write, not in a Watch alone. Each entry ends with the table of these ideas and where each is practised. Every row was checked against the items of its lesson. "Plain use" marks an idea of an earlier lesson used as it was there.
- **No later Write.** No Write is a problem that a later stage plans as its own: lambdas and functional interfaces (Days 139 and 140), comparators built with `comparing` (Day 141), streams, `filter`, `map`, `sorted`, `reduce`, `count`, `sum`, `max`, `anyMatch` and collectors (Days 142 to 145), `Optional` (Day 146), loops rewritten as streams (Day 147), and a report from a list of objects (Day 148). Day 138 comes close to Day 144 (a count and a sum); see "Where this differs".
- **No repeated Write.** No Write repeats a Write of Days 1 to 132 (the table in `CURRICULUM.md`).

**Not checked here.** These need the J10 interpreter, `types` mode or the lesson files:

- V10: the interpreter's own checker accepts every program. `javac` accepted them.
- V11 to V13: the interpreter's outcomes and its differential check against the JDK.
- V21: visualizer lines against the interpreter's loop lines.
- `LessonValidator` and `QualityBarTest` on the files.
- `noTwoLessonsOfTheCourseShareAWarmUpItem`. The warm-ups were checked by hand against `stage-05.md`, `stage-08.md` and `stage-09.md`.

## Rules for the whole stage

- **Mode.**
  - **Write:** `types` for Days 133 to 137; `file` for Day 138 (input `String[] texts`).
  - **Fix:** `types` on every day.
- **Programs.**
  - Every Watch, Predict and Trace program is a whole file (`"frame": "file"`). `Main` comes first, any other class below it after a blank line. Day 136's programs throw an `IOException`, so each starts with `import java.io.IOException;` and a blank line, and `public class Main {` is line 3.
  - `types`-mode code is the learner's classes alone; each test's driver is the body of `main` (`LESSON_FORMAT.md` section 9). Day 136's Fix code and Write solution start with `import java.io.IOException;` and a blank line, because the code throws one and the drivers catch it, and the assembled program starts with the code (see "Interpreter features", point 1).
  - The 35 Watch, Predict and Trace programs have 9 to 30 lines, and the median is 18. The longest are Day 137's, which write an exception class beside `Main`. No code line is longer than 80 characters.
- **The ramp of the stage.**
  - Day 133 shows what an exception does with no `try` at all: where it is thrown, the frames it leaves, the crash. The way out is to check before the operation.
  - Days 134 and 135 handle it: `try` and `catch`, then `finally`.
  - Day 136 sorts exceptions into checked and unchecked. A checked one needs a method that throws it, so `throw` comes here, with the built-in `IOException` and `IllegalArgumentException`.
  - Day 137 makes exception classes of the learner's own, and throws one instead of quietly ignoring a value.
  - Day 138 puts it together on input that can be wrong in two ways.
- **The ramp of the Writes** (the learner's weak spots are loops, methods and the blank page). Each Write is one method, or one or two small classes, and adds one thing to what the learner types:
  - Day 133: a count in a loop, with a check before the division (11 lines, no `try`).
  - Day 134: a `try` with two catches, each with its own `return` (12 lines).
  - Day 135: a `try` with a `finally` and no catch (12 lines).
  - Day 136: two methods: one that throws a checked exception and says `throws`, one that catches it in a loop (22 lines with the import).
  - Day 137: an exception class and a class that throws it (22 lines, most of them what any class needs).
  - Day 138: a whole program in `file` mode: a method that throws, a loop with a `try` and two catches, and an exception class (32 lines).
- **No signature in a prompt.** Every prompt names the classes and methods and says in words what they are given and what they give back. No prompt shows a parameter type or a return type.
- **Visualizers.**
  - `exceptionUnwind` (`VISUALIZERS.md` section 13) on every program where something is thrown, and on every Fix and Write. It is the stack-frames view with handler badges and the exception token, so `stackFrames` is not named beside it.
  - `indexedBoxes` for an array whose boxes matter (Days 133 to 136), with a marker for the index variable.
  - `heapGraph` on Day 137, where the object that refuses a value keeps its field.
  - `iterationTable` for every Trace's loop.
  - Two programs throw nothing and have no `exceptionUnwind`: Day 133's Trace (the check that avoids the throw) and Day 137's Watch 1 (the quiet guard before the exception).
- **Predict input.**
  - Every answer is one line, so every item is `text`.
  - Day 133's `p1` and `p2` crash (`ends`), and ask what is printed before the crash: `ask.kind = output` derives the whole output, which is what was printed (see "Interpreter features", point 10).
  - Each lesson has exactly one item with `warmupOk: true`.
- **Length.**
  - About 20 minutes: Day 133.
  - About 25 minutes: Days 134 to 137.
  - About 30 minutes: Day 138.
  - Every lesson has 3 Watch segments and 2 Predict items, except Day 138 (2 Watch).
- **Nothing beyond J10.** No try-with-resources, no `catch (Throwable ...)` or `Error`, no `printStackTrace`, no rethrow inside a catch, no lambda or stream (Stage 11), no `var`.
- **Nothing the interpreter words its own way.** No program prints an exception object itself (`System.out.println(e)` prints `java.lang.ArithmeticException: / by zero` in the JDK); programs print only `e.getMessage()`. No program throws `NullPointerException` or `ClassCastException`, whose messages the interpreter words its own way. The JDK messages that appear are `/ by zero`, `For input string: "abc"` (printed by Day 136's Watch 3), `For input string: "x"` and `For input string: ""` (planted bugs), and `Index 3 out of bounds for length 3` (Day 133's `p1`, in the crash banner only); see "Interpreter features", point 7.
- **Class names.** The learner's exception classes (`TooHeavy`, `BadPin`, `Full`, `Shortage`, `NoFunds`, `Spill`, `NoSeat`, `BadMark`) have no name of a `java.lang` class (`Short` was avoided for that reason).

## Notation

The notation of `stage-09.md` is kept, with these changes:

- **Line numbers of Watch, Predict and Trace programs** are the file's own: line 1 is `import java.io.IOException;` when the program has it (Day 136's), and `public class Main {` when it has not.
- **Fix and Write code** in `types` mode is the classes alone. The assembled program starts with them, so code line N is line N of the assembled program; the driver comes after them. Mutant line numbers count the solution's lines from 1, which are the same lines.
- **`ends`.** A Watch or Predict that crashes says so in its heading (`ends`: `crash:ArithmeticException`), and below its output which exception stops it, on which line it was thrown and on which line `main` stops.
- **Events** named in notes and replays include `Throw`, `Unwind`, `Catch` and `Finally` (`INTERPRETER_SPEC.md` section 4.7). "line L, hit H, event Unwind" counts the `Unwind` steps on line L, whichever frame they belong to.
- **Visualizers.** `exceptionUnwind` is `{ "type": "exceptionUnwind" }`. `indexedBoxes(a; i)`, `heapGraph`, `stackFrames` and `iterationTable(line L: x, y)` are as in `stage-09.md`.
- **Outputs.** Blocks show each line on its own line. Trailing spaces are not shown. "Output: nothing" means the program prints nothing before it stops.

## Warm-ups

| Day | Warm-up item | Its idea |
|---|---|---|
| 133 | `java-s05-l20` `p1` | Day 82: a helper called in a loop by another method, three frames at once |
| 134 | `java-s08-l10` `p2` | Day 116: `instanceof` is true for the object's class and every class above it, as a catch is |
| 135 | `java-s10-l02` `p1` | Day 134: a throw skips the rest of `try`; the catch runs, then the line after the whole `try` |
| 136 | `java-s10-l01` `p2` | Day 133: an exception leaves the method and goes to its caller |
| 137 | `java-s08-l06` `p1` | Day 112: a method that adds 1 only while the value is below a limit, and quietly does nothing above it |
| 138 | `java-s10-l05` `p1` | Day 137: a checked exception of your own, with its message built from a value |

Three warm-ups are Stage 10 items, each marked `warmupOk: true` in its entry below. Three are earlier items, each marked `warmupOk: true` already and left for later stages by `stage-05.md` and `stage-08.md`, each the item whose idea its day builds on:

- **Day 133: `java-s05-l20` `p1`** (`sumSquares` calls `square` in a loop: three frames at once). An exception leaves frames one by one, so Day 133 starts from a stack of three.
- **Day 134: `java-s08-l10` `p2`** (`instanceof` against a class and its parents). A catch matches its type and every type below it, the same test.
- **Day 137: `java-s08-l06` `p1`** (a volume that goes up only while it is below 10). Day 137's Watch 1 is that guard, and the lesson replaces the quiet guard with an exception.

Of the Stage 10 items marked, Day 135's `p2`, Day 136's `p1` and Day 138's `p1` are left for later stages, as are the earlier items still unused: Day 130's `p2`, Day 131's `p1` and Day 132's `p1` (Stage 9), Day 120's `p1` (Stage 8), and those that `stage-03.md` to `stage-07.md` leave.

## Interpreter features

Level J10 (`INTERPRETER_SPEC.md` section 6) covers what Stage 10 uses: `try`, `catch`, `finally`, multi-catch `A | B`, `throw`, `throws`, checked-exception checking, the hierarchy, `ArithmeticException`, `ArrayIndexOutOfBoundsException`, `NumberFormatException`, `IllegalArgumentException`, `IOException`, exception classes of the learner's own, and `getMessage()`. From J1 to J8 it uses `int[]` and `String[]`, `Integer.parseInt`, `isEmpty`, for-each, static methods, classes with fields and constructors, and `extends` with `super(...)`.

Points that need the interpreter's milestones to confirm or decide. None is assumed by the entries below beyond what they say:

1. **`import java.io.IOException;` (M48, M39).** Day 136's programs, Fix code and Write solution start with it, as Java needs. The interpreter accepts and ignores imports (J1a); `IOException` must then resolve to J10's built-in checked type whether the line is there or not. In `types` mode the learner's code comes first (section 10.1), so the import must be the code's, not the driver's: Day 136's Write drivers catch `IOException`. As under `stage-09.md`'s point 1, if `types` mode adds imports itself, the two lines can go, and every Fix line, mutant line and code reference of Day 136 moves up by 2.
2. **A library exception made with `new` (M48).** Rule 4.5 says exceptions "created by the runtime appear on the heap silently". The counter read this as every library class, as `stage-09.md` did for `new ArrayList<>()`: `throw new IOException("...")` gives a `Throw` and no `New`. The learner's own classes get `New`, `Call` and `Return` (Day 137, Day 138's Watch 2). If M48 gives a library exception made by the learner's `new` a `New` step, each such throw adds one step: Day 136's Watch 1 to 3, `p1`, `p2`, Trace, Fix and Write, and Day 138's `p1`, `p2` and Trace. No note or replay is on such a step, and no note without an event is on a line that throws, so only the step counts change.
3. **`Return` and `Finally` in order (M48).** After `return x;` inside a `try` with a `finally`, the counter gives the `Return` step on the `return` line when its value is picked, then `Finally` and its body, then the caller's next step. Section 4 does not say which comes first, and TC-X03 checks only the output. Days 135's Watch 3, `p1`, `p2` and Write have it. Every note and replay there is on a `Finally` step or a later one, so only the order of steps changes if M48 puts the `Return` after the `finally` block.
4. **Checked-exception checking (M48).** Every program here compiles with `javac`, so the checker must accept: `main` declared `throws IOException` (Day 136's Watch 2); a checked exception passed on through a method that says `throws` (Day 136's `p1`); a multi-catch of a checked and an unchecked type (Day 136's Trace and Fix); catches of the learner's own checked classes (Days 137 and 138). Two `javac` errors have no code in section 9, though a learner's Write can meet them: a catch of a checked exception that the `try` cannot throw ("exception IOException is never thrown in body of corresponding try statement"), and a multi-catch whose types are parent and child (`NumberFormatException | IllegalArgumentException`). No lesson program has either. M48 decides whether E022 and E023 cover them or new codes are needed; until then, such a Write runs on the phone and would not compile with the JDK.
5. **"Must return on every path" and `try` (E006, M48).** Methods whose paths all end in a `return` inside `try` or a catch, with no `return` after the `try` statement: Day 134's `p2`, Fix and Write; Day 135's Watch 3, `p1`, `p2` and Write (a `try` with only a `finally`). E006 must see that such a `try` cannot complete normally, as `javac` does.
6. **`Finally` before the frame's `Unwind` (M48).** When an exception leaves a frame whose `try` has a `finally` (Day 135's Watch 2 and `p2`), the counter gives `Throw`, `Finally`, the `finally` body, then that frame's `Unwind`, on the line the frame was executing (the throw's line). Rule 4.7.2 says the `finally` blocks run "in between" without fixing whether that is before or after the frame's own `Unwind`. The notes and replays are on the `Finally` steps and the `Catch`, so they hold either way.
7. **Exception messages (M48, V13).** The JDK 21 messages these lessons show: `ArithmeticException` `/ by zero` (printed by Day 134's Watch 1 and 3); `NumberFormatException` `For input string: "abc"` (printed by Day 136's Watch 3), `For input string: "x"` and `For input string: ""` (planted bugs, Days 134 and 136); `ArrayIndexOutOfBoundsException` `Index 3 out of bounds for length 3` (Day 133's `p1`, in the banner only). The interpreter must word these as the JDK does. An exception made with no message has `getMessage()` `null`; two mutants (`message-lost`, Days 137 and 138) print it, and `"105: " + null` must give `105: null`.
8. **The learner's exception classes (M48).** Each has a constructor that calls `super(message)` on `Exception` or `RuntimeException`, except Day 137's Trace, whose `Shortage` has an `int` field and a constructor with no `super` call (the parent's constructor with no message runs). `getMessage()` gives back what reached `super`. Catches match them by class, through `extends`.
9. **`file` mode with a `String[]` input (M49).** Day 138's Write replaces `String[] texts = {"70", "x", "105", "88"};` with `new String[] {...}` initializers, including an empty one (`new String[] {}`). Earlier `file` Writes had `int[]`, `int` and `String` inputs.
10. **A Predict whose program crashes (M49).** Day 133's `p1` and `p2` have `ends: "crash:..."` and ask for the output (`ask.kind = output`). `LESSON_FORMAT.md` allows `ends` on any program, and the derived answer is the program's whole output, which is what it printed before the crash. No earlier stage has such a Predict, so M49 checks that the item, its wrong answers and its replays work as for a program that ends normally.

All the visualizers named exist in `VISUALIZERS.md` (sections 4, 8, 10, 11 and 13). In code, `exceptionUnwind` is built by M48 and `heapGraph` by M34b; the others exist. The milestone order gives each lesson what it needs: M49 comes after M48.

---

### Day 133 · `java-s10-l01` · What an exception does

- **Concept.** Some operations have no answer: a whole number divided by 0, a box number outside the array, `Integer.parseInt` of a text that is not a whole number. At that step Java throws an exception: an object that names the problem, with a type (`ArithmeticException`, `ArrayIndexOutOfBoundsException`, `NumberFormatException`) and a message (`/ by zero`). The statement stops there: no value is stored, and nothing after it in the method runs. The method's frame is thrown away and the exception lands in the caller, on the line of the call, which stops too, frame by frame down to `main`. When it falls out of `main`, the program stops; what was printed before stays printed. Until `catch` (Day 134), the way not to crash is to check the value before the operation, and `&&` helps: it skips its right side when its left side is false.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Exceptions.** New: the throw point, an exception's type and message, frames thrown away down to `main`, a crash after some output, checking a value before the operation. Known: calls and frames (Days 63 and 70), a helper called by another method (Day 82), `&&` skipping its right side (Day 7), boxes 0 to `length - 1` and going past the end (Days 83 and 87), `Integer.parseInt` (Day 11).
- **Warm-up.** `java-s05-l20` item `p1` (Day 82: a helper called in a loop by another method, three frames at once).

**Watch**

Watch 1 · `w1` · 10 / 0 stops the program (6 steps; `ends`: `crash:ArithmeticException`). Viz: exceptionUnwind.

```java
public class Main {
    public static void main(String[] args) {
        int total = 10;
        int people = 0;
        System.out.println("start");
        int each = total / people;
        System.out.println("each " + each);
    }
}
```

Output:

```text
start
```

It stops with `ArithmeticException: / by zero` on line 6.

Notes:
- line 5, hit 1: "start is printed. Whatever happens later, it stays printed."
- line 6, hit 1, event Throw: "total / people is 10 / 0, which has no answer. Java throws an ArithmeticException."
- line 6, hit 1, event Unwind: "Nothing handles it, so main stops on line 6. each is never made; line 7 never runs."

Watch 2 · `w2` · The same 10 / 0, inside a method (6 steps; `ends`: `crash:ArithmeticException`). Viz: exceptionUnwind.

```java
public class Main {
    static int share(int total, int people) {
        int each = total / people;
        return each;
    }

    public static void main(String[] args) {
        System.out.println("start");
        int each = share(10, 0);
        System.out.println("each " + each);
    }
}
```

Output:

```text
start
```

It stops with `ArithmeticException: / by zero`, thrown on line 3; `main` stops on line 9.

Notes:
- line 3, hit 1, event Throw: "10 / 0 throws inside share. Line 4 never runs, so share has nothing to give back."
- line 3, hit 1, event Unwind: "share's frame is thrown away. The exception lands in main, on line 9, the call."
- line 9, hit 1, event Unwind: "main gets no value for each, so it stops too. The program ends here."

Watch 3 · `w3` · Three frames deep: the loop never finishes (23 steps; `ends`: `crash:ArithmeticException`). Viz: exceptionUnwind, indexedBoxes(a; i).

```java
public class Main {
    static int part(int[] a, int i) {
        return 100 / a[i];
    }

    static int sum(int[] a) {
        int s = 0;
        for (int i = 0; i < a.length; i++) {
            s = s + part(a, i);
            System.out.println("s " + s);
        }
        return s;
    }

    public static void main(String[] args) {
        int[] a = {50, 20, 0, 25};
        System.out.println(sum(a));
        System.out.println("end");
    }
}
```

Output:

```text
s 2
s 7
```

It stops with `ArithmeticException: / by zero`, thrown on line 3; `main` stops on line 17.

Notes:
- line 3, hit 1, event Throw: "a[2] is 0, so 100 / 0 throws in part, three frames deep."
- line 3, hit 1, event Unwind: "part's frame is thrown away. The exception lands in sum, on line 9."
- line 9, hit 1, event Unwind: "s does not change, and the loop never reaches box 3: sum's frame goes too."
- line 17, hit 1, event Unwind: "main stops as well: end is never printed. s 2 and s 7 stay printed."

**Predict**

`p1` · "What does this print before the program stops?" Asks the output; input `text`, review `w3`; 15 steps; `ends`: `crash:ArrayIndexOutOfBoundsException`. Viz: exceptionUnwind, indexedBoxes(a; i). Practises: `a[i]` throws when i is `a.length`, the box after the last; what was printed stays.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {4, 7, 9};
        for (int i = 0; i <= a.length; i++) {
            System.out.print(a[i] + " ");
        }
        System.out.println("done");
    }
}
```

Answer: `4 7 9` (what is printed before the crash; then it stops with `ArrayIndexOutOfBoundsException: Index 3 out of bounds for length 3` on line 5).

Wrong answer 1: `4 7 9 done`. Why: "i <= 3 lets i reach 3, and a has no box 3: a[3] throws. The program stops before done." Replay line 5, hit 1, event Throw.

Wrong answer 2: `4 7`. Why: "a[2] is 9, the last box, and it is printed. Box 3, after it, is the one that throws." Replay line 5, hit 3, event Print.

`p2` · "What does this print before the program stops?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 23 steps; `ends`: `crash:NumberFormatException`. Viz: exceptionUnwind. Practises: `Integer.parseInt` throws for a text that is not a whole number; the exception leaves `twice` and then `main`, so the rest of the loop and the last line never run.

```java
public class Main {
    static int twice(String s) {
        int n = Integer.parseInt(s);
        return n * 2;
    }

    public static void main(String[] args) {
        String[] in = {"4", "10", "x", "3"};
        int total = 0;
        for (int i = 0; i < in.length; i++) {
            total = total + twice(in[i]);
            System.out.print(total + " ");
        }
        System.out.println("total " + total);
    }
}
```

Answer: `8 28` (what is printed before the crash; then it stops with `NumberFormatException: For input string: "x"` on line 3).

Wrong answer 1: `8 28 34 total 34`. Why: "x is not a whole number, so parseInt throws. Nothing skips it: box 3 and the last line never run." Replay line 3, hit 1, event Throw.

Wrong answer 2: `8 28 total 28`. Why: "The exception does not only end the loop. It leaves main too, so the last line never runs." Replay line 11, hit 1, event Unwind.

**Trace table**

`t1` · "One row each time line 11 runs. Write i, ok and sum right after it runs." Rows: each time line 11 runs (`line`) (4 rows, 27 steps). Columns: `i`, `ok`, `sum`. Given: the first row. Viz: indexedBoxes(d; i), iterationTable(line 6: i, ok, sum).

```java
public class Main {
    public static void main(String[] args) {
        int[] d = {5, 0, 2, 0};
        int ok = 0;
        int sum = 0;
        for (int i = 0; i < d.length; i++) {
            if (d[i] != 0) {
                sum = sum + 20 / d[i];
                ok = ok + 1;
            }
            System.out.println(i + " " + ok + " " + sum);
        }
    }
}
```

| i | ok | sum |
|---|---|---|
| `0` | `1` | `4` |
| `1` | `1` | `4` |
| `2` | `2` | `14` |
| `3` | `2` | `14` |

Column why: `i`: "i is the box of this round: 0 to 3." `ok`: "ok grows only when d[i] is not 0, the rounds where 20 / d[i] is safe." `sum`: "A box holding 0 is skipped before the division, so nothing throws and sum stays."

**Planted bug (Fix)**

Story: "Stock.enough(items, boxes) answers whether each box gets at least 3 items: 12 items in 4 boxes is true. With 0 boxes the answer is false." Viz: exceptionUnwind.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Stock {
    static boolean enough(int items, int boxes) {
        return items / boxes >= 3 && boxes > 0;
    }
}
```

Fixed: line 3 (`return items / boxes >= 3 && boxes > 0;`) becomes `return boxes > 0 && items / boxes >= 3;`.

The fixed code:

```java
class Stock {
    static boolean enough(int items, int boxes) {
        return boxes > 0 && items / boxes >= 3;
    }
}
```

bugWhy: "items / boxes ran first, so 5 / 0 threw. && skips its right side only when the left side is false: put boxes > 0 first."

Tests:
Fix test 1: `Stock.enough(12, 4)`. Driver:

```java
System.out.println(Stock.enough(12, 4));
```

Expected: `true`.
The planted bug passes this test.

Fix test 2: `Stock.enough(5, 0)` [edge: no boxes]. Driver:

```java
System.out.println(Stock.enough(5, 0));
```

Expected: `false`.
The planted bug stops with `ArithmeticException` (`/ by zero`).

Fix test 3: `Stock.enough(7, 3)`. Driver:

```java
System.out.println(Stock.enough(7, 3));
```

Expected: `false`.
The planted bug passes this test.

Fix test 4: `Stock.enough(0, 0)` [edge: no items and no boxes]. Driver:

```java
System.out.println(Stock.enough(0, 0));
```

Expected: `false`.
The planted bug stops with `ArithmeticException` (`/ by zero`).

**From scratch** (`types`). Viz: exceptionUnwind, indexedBoxes(km; i).

Prompt (one line each, at most 50 characters):

```text
Write a class named Trips with a method named
fast. It is given two arrays, km and hours, one
box per trip. It gives back how many trips have
km / hours of 50 or more, leaving out 0 hours.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Trips.fast({120, 90, 50, 200}, {2, 2, 0, 3})` [example]. Driver:

```java
int[] km = {120, 90, 50, 200};
int[] hours = {2, 2, 0, 3};
System.out.println(Trips.fast(km, hours));
```

Expected: `2`.

Test 2: `Trips.fast({}, {})` [edge: no trips]. Driver:

```java
int[] km = {};
int[] hours = {};
System.out.println(Trips.fast(km, hours));
```

Expected: `0`.

Test 3: `Trips.fast({100}, {2})` [edge: exactly 50]. Driver:

```java
int[] km = {100};
int[] hours = {2};
System.out.println(Trips.fast(km, hours));
```

Expected: `1`.

Test 4: `Trips.fast({80, 30}, {0, 0})` [edge: every trip has 0 hours]. Driver:

```java
int[] km = {80, 30};
int[] hours = {0, 0};
System.out.println(Trips.fast(km, hours));
```

Expected: `0`.

Test 5: `Trips.fast({99, 150, 60}, {2, 3, 1})`. Driver:

```java
int[] km = {99, 150, 60};
int[] hours = {2, 3, 1};
System.out.println(Trips.fast(km, hours));
```

Expected: `2`.

Test 6: `Trips.fast({500, 40}, {10, 0})`. Driver:

```java
int[] km = {500, 40};
int[] hours = {10, 0};
System.out.println(Trips.fast(km, hours));
```

Expected: `1`.

Test 7: `Trips.fast({10, 300}, {1, 5})`. Driver:

```java
int[] km = {10, 300};
int[] hours = {1, 5};
System.out.println(Trips.fast(km, hours));
```

Expected: `1`.

Reference solution (the largest run is 24 steps):

```java
class Trips {
    static int fast(int[] km, int[] hours) {
        int count = 0;
        for (int i = 0; i < km.length; i++) {
            if (hours[i] != 0 && km[i] / hours[i] >= 50) {
                count++;
            }
        }
        return count;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `more-than`: line 5: `>= 50` → `> 50`. Fails tests 3, 5, 6. Why: "A trip of exactly 50 was left out. 100 km in 2 hours is 50, and 50 or more counts."
- `starts-at-1`: line 4: `int i = 0` → `int i = 1`. Fails tests 1, 3, 6. Why: "The first trip was never looked at. Box 0 is a trip too: start at 0."
- `last-left-out`: line 4: `i < km.length` → `i < km.length - 1`. Fails tests 1, 3, 5, 7. Why: "The last trip was never looked at. i < km.length already stops before the end."
- `counts-zero-hours`: line 5: `hours[i] != 0 && ` → `hours[i] == 0 || `. Fails tests 1, 4, 6. Why: "Trips of 0 hours were counted. Leave them out: count only when hours are not 0 and the speed is 50 or more."

Hint 1: "Walk the trips with one counter. Count a trip only when its hours are not 0 and km divided by hours is 50 or more, checked in that order."

Hint 2 (the worked example): "120 km in 2 hours: 120 / 2 = 60, count 1. 90 in 2: 45, too slow. 50 in 0 hours: the hours are 0, so skip it before dividing. 200 in 3: 66, count 2. Give back 2."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a trip of 0 hours would make `km[i] / hours[i]` throw: check the hours first | the Trace (`d[i] != 0` before `20 / d[i]`), the Fix |
| `&&` skips its right side when its left side is false, so the check goes on the left | the Fix |
| a count kept in a loop | plain use (Day 20) |
| whole-number division: 99 / 2 is 49 | plain use (Day 2) |
| one box number for two arrays; `int[]` parameters | plain use (Days 84 and 90) |

---

### Day 134 · `java-s10-l02` · try and catch

- **Concept.** `try { ... } catch (ArithmeticException e) { ... }`: when a statement inside `try` throws, the rest of `try` is skipped and control jumps to the first `catch` whose type matches; after the catch, the program goes on after the whole `try`. When nothing throws, every catch is skipped. `e` is the exception object, and `e.getMessage()` its message. A catch matches its own type and every type below it, as `instanceof` does: `RuntimeException` catches `ArithmeticException` and `NumberFormatException`. Several catches are tried from the top, and the first that matches wins, so a parent type comes after its children (the other way round does not compile). A `try` in a caller catches what a method it calls throws: the frames between are thrown away.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Exceptions.** New: `try` and `catch`, the jump to the first catch that matches, the rest of `try` skipped, going on after the catch, `e.getMessage()`, several catches, `RuntimeException` as the parent of the others, a `return` inside `try` and inside a catch. Known: what an exception does (Day 133), `instanceof` up the class tree (Day 116), `Integer.parseInt` (Day 11).
- **Warm-up.** `java-s08-l10` item `p2` (Day 116: `instanceof` is true for the object's class and every class above it, as a catch is).

**Watch**

Watch 1 · `w1` · try and catch: the jump (9 steps). Viz: exceptionUnwind.

```java
public class Main {
    public static void main(String[] args) {
        int total = 10;
        int people = 0;
        try {
            System.out.println("start");
            int each = total / people;
            System.out.println("each " + each);
        } catch (ArithmeticException e) {
            System.out.println("caught " + e.getMessage());
        }
        System.out.println("end");
    }
}
```

Output:

```text
start
caught / by zero
end
```

Notes:
- line 7, hit 1, event Throw: "10 / 0 throws, as on Day 133. But this line is inside try."
- line 9, hit 1, event Catch: "The rest of try is skipped: line 8 never runs. Control jumps to the catch for ArithmeticException."
- line 10, hit 1: "e is the exception object. e.getMessage() is its message: / by zero."
- line 12, hit 1: "After the catch the program goes on, and end is printed. No crash."

Watch 2 · `w2` · One change: people is 2, nothing throws (8 steps). Viz: exceptionUnwind.

```java
public class Main {
    public static void main(String[] args) {
        int total = 10;
        int people = 2;
        try {
            System.out.println("start");
            int each = total / people;
            System.out.println("each " + each);
        } catch (ArithmeticException e) {
            System.out.println("caught " + e.getMessage());
        }
        System.out.println("end");
    }
}
```

Output:

```text
start
each 5
end
```

Notes:
- line 8, hit 1: "Nothing threw, so try runs to its end."
- line 12, hit 1: "The catch was skipped: it runs only when something in try throws."

Watch 3 · `w3` · Several catches: the first that matches wins (27 steps). Viz: exceptionUnwind.

```java
public class Main {
    static int per(String total, int people) {
        int t = Integer.parseInt(total);
        return t / people;
    }

    public static void main(String[] args) {
        String[] totals = {"12", "x", "8"};
        int[] people = {3, 2, 0};
        for (int i = 0; i < 3; i++) {
            try {
                System.out.println(per(totals[i], people[i]));
            } catch (NumberFormatException e) {
                System.out.println("not a number");
            } catch (RuntimeException e) {
                System.out.println("other: " + e.getMessage());
            }
        }
    }
}
```

Output:

```text
4
not a number
other: / by zero
```

Notes:
- line 3, hit 1, event Throw: "parseInt("x") throws a NumberFormatException inside per. per's frame is thrown away."
- line 13, hit 1, event Catch: "main's try catches it. The catches are tried from the top: the first one matches."
- line 10, hit 3, event Condition: "After the catch the loop goes on with the next round. The try is inside the loop."
- line 15, hit 1, event Catch: "8 / 0 is no NumberFormatException but is a RuntimeException: the second catch takes it. Parents go last."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 19 steps. Viz: exceptionUnwind, indexedBoxes(a; i). Practises: a throw skips the rest of `try`, the loop and the line after it included; the catch runs; then the line after the whole `try`.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {6, 4, 2};
        int sum = 0;
        try {
            for (int i = 0; i < 5; i++) {
                sum = sum + a[i];
            }
            sum = sum * 10;
        } catch (ArrayIndexOutOfBoundsException e) {
            sum = sum + 1;
        }
        System.out.println(sum);
    }
}
```

Answer: `13`.

Wrong answer 1: `121`. Why: "a[3] throws, so the rest of try is skipped: sum * 10 never runs. The catch adds 1 to 12." Replay line 10, hit 1, event Catch.

Wrong answer 2: `12`. Why: "The catch runs when a[3] throws: sum + 1 makes 13." Replay line 11, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 15 steps. Viz: exceptionUnwind. Practises: the first catch that matches wins; `NumberFormatException` is a `RuntimeException`; a `return` inside `try` and another inside each catch.

```java
public class Main {
    static int per(String s) {
        try {
            int n = Integer.parseInt(s);
            return 60 / n;
        } catch (ArithmeticException e) {
            return 0;
        } catch (RuntimeException e) {
            return -1;
        }
    }

    public static void main(String[] args) {
        System.out.println(per("4") + " " + per("0") + " " + per("z"));
    }
}
```

Answer: `15 0 -1`.

Wrong answer 1: `15 0 0`. Why: "A NumberFormatException is not an ArithmeticException, so the first catch does not match. The second does: -1." Replay line 8, hit 1, event Catch.

Wrong answer 2: `15 -1 -1`. Why: "60 / 0 throws an ArithmeticException, and the first catch matches it. The first match wins: 0." Replay line 6, hit 1, event Catch.

**Trace table**

`t1` · "One row each time line 13 runs. Write i, good and bad right after it runs." Rows: each time line 13 runs (`line`) (5 rows, 34 steps). Columns: `i`, `good`, `bad`. Given: the first row. Viz: exceptionUnwind, iterationTable(line 6: i, good, bad).

```java
public class Main {
    public static void main(String[] args) {
        String[] t = {"5", "a", "12", "b", "3"};
        int good = 0;
        int bad = 0;
        for (int i = 0; i < t.length; i++) {
            try {
                int n = Integer.parseInt(t[i]);
                good = good + n;
            } catch (NumberFormatException e) {
                bad = bad + 1;
            }
            System.out.println(i + " " + good + " " + bad);
        }
    }
}
```

| i | good | bad |
|---|---|---|
| `0` | `5` | `0` |
| `1` | `5` | `1` |
| `2` | `17` | `1` |
| `3` | `17` | `2` |
| `4` | `20` | `2` |

Column why: `i`: "i is the box of this round: 0 to 4." `good`: "good grows by the number only when parseInt worked; on a throw, line 9 is skipped." `bad`: "bad grows in the catch, once for each text that is not a whole number."

**Planted bug (Fix)**

Story: "Shop.units(text, perBox) gives back the number in text times perBox, or 0 when text is not a whole number: "3" with 4 gives 12." Viz: exceptionUnwind.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Shop {
    static int units(String text, int perBox) {
        try {
            int boxes = Integer.parseInt(text);
            return boxes * perBox;
        } catch (ArithmeticException e) {
            return 0;
        }
    }
}
```

Fixed: line 6 (`} catch (ArithmeticException e) {`) becomes `} catch (NumberFormatException e) {`.

The fixed code:

```java
class Shop {
    static int units(String text, int perBox) {
        try {
            int boxes = Integer.parseInt(text);
            return boxes * perBox;
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
```

bugWhy: "parseInt throws a NumberFormatException. A catch takes only its own type and the types below it, and ArithmeticException is another branch."

Tests:
Fix test 1: `Shop.units("3", 4)`. Driver:

```java
System.out.println(Shop.units("3", 4));
```

Expected: `12`.
The planted bug passes this test.

Fix test 2: `Shop.units("x", 4)` [edge: not a number]. Driver:

```java
System.out.println(Shop.units("x", 4));
```

Expected: `0`.
The planted bug stops with `NumberFormatException` (`For input string: "x"`).

Fix test 3: `Shop.units("0", 9)` [edge: 0 boxes]. Driver:

```java
System.out.println(Shop.units("0", 9));
```

Expected: `0`.
The planted bug passes this test.

Fix test 4: `Shop.units("", 2)` [edge: an empty text]. Driver:

```java
System.out.println(Shop.units("", 2));
```

Expected: `0`.
The planted bug stops with `NumberFormatException` (`For input string: ""`).

**From scratch** (`types`). Viz: exceptionUnwind, indexedBoxes(dishes).

Prompt (one line each, at most 50 characters):

```text
Write a class named Menu with a method named
pick. It is given dish names and a text. It gives
back the dish with that number (the first is 1),
bad if it is not a number, none if no such dish.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Menu.pick({soup, rice, tea}, "2")` [example]. Driver:

```java
String[] d = {"soup", "rice", "tea"};
System.out.println(Menu.pick(d, "2"));
```

Expected: `rice`.

Test 2: `Menu.pick({soup, rice, tea}, "two")` [edge: not a number]. Driver:

```java
String[] d = {"soup", "rice", "tea"};
System.out.println(Menu.pick(d, "two"));
```

Expected: `bad`.

Test 3: `Menu.pick({soup, rice, tea}, "4")` [edge: one past the last dish]. Driver:

```java
String[] d = {"soup", "rice", "tea"};
System.out.println(Menu.pick(d, "4"));
```

Expected: `none`.

Test 4: `Menu.pick({soup, rice, tea}, "0")` [edge: 0 is no dish]. Driver:

```java
String[] d = {"soup", "rice", "tea"};
System.out.println(Menu.pick(d, "0"));
```

Expected: `none`.

Test 5: `Menu.pick({soup, rice, tea}, "3")`. Driver:

```java
String[] d = {"soup", "rice", "tea"};
System.out.println(Menu.pick(d, "3"));
```

Expected: `tea`.

Test 6: `Menu.pick({soup, rice, tea}, "1")`. Driver:

```java
String[] d = {"soup", "rice", "tea"};
System.out.println(Menu.pick(d, "1"));
```

Expected: `soup`.

Test 7: `Menu.pick({soup, rice, tea}, "")` [edge: an empty text]. Driver:

```java
String[] d = {"soup", "rice", "tea"};
System.out.println(Menu.pick(d, ""));
```

Expected: `bad`.

Test 8: `Menu.pick({soup, rice, tea}, "-1")`. Driver:

```java
String[] d = {"soup", "rice", "tea"};
System.out.println(Menu.pick(d, "-1"));
```

Expected: `none`.

Reference solution (the largest run is 9 steps):

```java
class Menu {
    static String pick(String[] dishes, String text) {
        try {
            int n = Integer.parseInt(text);
            return dishes[n - 1];
        } catch (NumberFormatException e) {
            return "bad";
        } catch (ArrayIndexOutOfBoundsException e) {
            return "none";
        }
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `box-n`: line 5: `dishes[n - 1]` → `dishes[n]`. Fails tests 1, 4, 5, 6. Why: "Dish 2 gave the third dish. The first dish is number 1 but sits in box 0: use the box n - 1."
- `answers-swapped`: line 7: `"bad"` → `"none"`; line 9: `"none"` → `"bad"`. Fails tests 2, 3, 4, 7, 8. Why: "The two answers are swapped. parseInt throws for a text that is not a number: bad. A missing box: none."
- `one-catch`: line 6: `NumberFormatException` → `RuntimeException`; line 8: `ArrayIndexOutOfBoundsException` → `Exception`. Fails tests 3, 4, 8. Why: "Every problem gave bad: the first catch took both kinds. Catch each type on its own, with its own answer."

Hint 1: "In a try, turn the text into a number and give back the dish in box number minus 1. Add one catch for a text that is not a number and one for a box that is not there."

Hint 2 (the worked example): "The dishes are soup, rice, tea and the text is 2. 2 is a number, and dish 2 sits in box 1: rice. With 4, box 3 is past tea, the last box: none. With two, it is not a number: bad."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `Integer.parseInt` throws a NumberFormatException for a text that is not a whole number | w3, p2, the Fix, the Trace |
| a box past the end throws an ArrayIndexOutOfBoundsException, and the rest of `try` is skipped | p1 |
| one catch for each type, each with its own answer; the first that matches runs | w3, p2 |
| a `return` inside `try`, and another inside a catch | p2, the Fix |
| dish n sits in box n - 1 | plain use (Day 83) |

---

### Day 135 · `java-s10-l03` · finally

- **Concept.** A `finally` block after `try` (and its catches) always runs: when `try` ends normally, after a catch, when nothing here catches the exception (`finally` runs, then the exception goes on to the caller), and even when `try` or a catch gives back a value with `return`: the value is picked first, `finally` runs, and only then does the method give it back. A `try` may have a `finally` and no catch. What must happen in every case (switching something off, a last line) goes in `finally`.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Exceptions.** New: `finally` after a normal end and after a catch, `finally` while the exception goes on to the caller, `try` with `finally` and no catch, `finally` after a `return`. Known: `try` and `catch`, the jump, a `return` in `try` and in a catch (Day 134).
- **Warm-up.** `java-s10-l02` item `p1` (Day 134: a throw skips the rest of `try`; the catch runs, then the line after the whole `try`).

**Watch**

Watch 1 · `w1` · finally runs in both cases (14 steps). Viz: exceptionUnwind.

```java
public class Main {
    static void cut(int cake, int people) {
        try {
            System.out.println("each " + cake / people);
        } catch (ArithmeticException e) {
            System.out.println("no one to share with");
        } finally {
            System.out.println("knife away");
        }
    }

    public static void main(String[] args) {
        cut(12, 4);
        cut(12, 0);
    }
}
```

Output:

```text
each 3
knife away
no one to share with
knife away
```

Notes:
- line 7, hit 1, event Finally: "try ended normally, and finally runs after it."
- line 5, hit 1, event Catch: "12 / 0 threw this time, and the catch takes it."
- line 7, hit 2, event Finally: "finally runs after the catch too: knife away is printed in both cases."

Watch 2 · `w2` · One change: no catch in cut (14 steps). Viz: exceptionUnwind.

```java
public class Main {
    static void cut(int cake, int people) {
        try {
            System.out.println("each " + cake / people);
        } finally {
            System.out.println("knife away");
        }
    }

    public static void main(String[] args) {
        try {
            cut(12, 4);
            cut(12, 0);
        } catch (ArithmeticException e) {
            System.out.println("main caught it");
        }
    }
}
```

Output:

```text
each 3
knife away
knife away
main caught it
```

Notes:
- line 4, hit 1, event Throw: "12 / 0 throws, and cut has no catch. A try may have only a finally."
- line 5, hit 2, event Finally: "finally still runs, before cut's frame is thrown away."
- line 14, hit 1, event Catch: "Then the exception goes on to main, which catches it."

Watch 3 · `w3` · finally runs even past a return (16 steps). Viz: exceptionUnwind.

```java
public class Main {
    static int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        } finally {
            System.out.println("checked " + s);
        }
    }

    public static void main(String[] args) {
        int a = parse("42");
        System.out.println("a is " + a);
        int b = parse("hi");
        System.out.println("b is " + b);
    }
}
```

Output:

```text
checked 42
a is 42
checked hi
b is -1
```

Notes:
- line 7, hit 1, event Finally: "return has picked 42, but the method does not leave yet: finally runs first."
- line 13, hit 1: "Only now does 42 reach main. checked 42 was printed before a is 42."
- line 7, hit 2, event Finally: "The catch's return -1 waits for finally too."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w3`; 12 steps. Viz: exceptionUnwind. Practises: `finally` runs after `return` picks the value and before the caller gets it, so its print comes first.

```java
public class Main {
    static int half(int n) {
        try {
            return n / 2;
        } finally {
            System.out.print("F ");
        }
    }

    public static void main(String[] args) {
        System.out.print(half(10) + " ");
        System.out.print(half(7) + " ");
    }
}
```

Answer: `F 5 F 3`.

Wrong answer 1: `5 F 3 F`. Why: "finally runs before half gives its value back, and main prints the value after that." Replay line 5, hit 1, event Finally.

Wrong answer 2: `5 3`. Why: "finally always runs, even when try gives back a value with return." Replay line 5, hit 1, event Finally.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 15 steps. Viz: exceptionUnwind, indexedBoxes(a). Practises: `try` with a `finally` and no catch; `finally` runs when nothing in `get` catches the exception, which then goes on to `main`.

```java
public class Main {
    static int get(int[] a, int i) {
        try {
            return a[i];
        } finally {
            System.out.print("[" + i + "] ");
        }
    }

    public static void main(String[] args) {
        int[] a = {7, 8};
        try {
            System.out.print(get(a, 1) + " ");
            System.out.print(get(a, 2) + " ");
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.print("none");
        }
    }
}
```

Answer: `[1] 8 [2] none`.

Wrong answer 1: `[1] 8 none`. Why: "a[2] throws, but finally still runs and prints [2] before get's frame is thrown away." Replay line 5, hit 2, event Finally.

Wrong answer 2: `8 [1] none`. Why: "finally runs before get gives back 8, so [1] comes before 8." Replay line 5, hit 1, event Finally.

**Trace table**

`t1` · "One row each time line 14 runs. Write i, sum and done right after it runs." Rows: each time line 14 runs (`line`) (4 rows, 35 steps). Columns: `i`, `sum`, `done`. Given: the first row. Viz: exceptionUnwind, iterationTable(line 6: i, sum, done).

```java
public class Main {
    public static void main(String[] args) {
        int[] d = {4, 0, 5, 0};
        int done = 0;
        int sum = 0;
        for (int i = 0; i < d.length; i++) {
            try {
                sum = sum + 20 / d[i];
            } catch (ArithmeticException e) {
                sum = sum - 1;
            } finally {
                done = done + 1;
            }
            System.out.println(i + " " + sum + " " + done);
        }
    }
}
```

| i | sum | done |
|---|---|---|
| `0` | `5` | `1` |
| `1` | `4` | `2` |
| `2` | `8` | `3` |
| `3` | `7` | `4` |

Column why: `i`: "i is the box of this round: 0 to 3." `sum`: "sum grows by 20 / d[i], or the catch takes 1 off when d[i] is 0." `done`: "finally runs every round, after try or after the catch: done grows by 1 each time."

**Planted bug (Fix)**

Story: "Oven.bake(mins, tray) prints bake and the minutes of that tray, or no tray and its number. It must print off at the end, in every case." Viz: exceptionUnwind, indexedBoxes(mins).

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Oven {
    static void bake(int[] mins, int tray) {
        try {
            System.out.println("bake " + mins[tray]);
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("no tray " + tray);
            System.out.println("off");
        }
    }
}
```

Fixed: a line `} finally {` is added after line 6, so `System.out.println("off");` is the finally block. One line differs.

The fixed code:

```java
class Oven {
    static void bake(int[] mins, int tray) {
        try {
            System.out.println("bake " + mins[tray]);
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("no tray " + tray);
        } finally {
            System.out.println("off");
        }
    }
}
```

bugWhy: "off was in the catch, so it was printed only when something went wrong. A finally block runs in every case."

Tests:
Fix test 1: `Oven.bake({20, 35}, 1)`. Driver:

```java
Oven.bake(new int[] {20, 35}, 1);
```

Expected:

```text
bake 35
off
```

The planted bug prints `bake 35`.

Fix test 2: `Oven.bake({20, 35}, 2)` [edge: no such tray]. Driver:

```java
Oven.bake(new int[] {20, 35}, 2);
```

Expected:

```text
no tray 2
off
```

The planted bug passes this test.

Fix test 3: `Oven.bake({40}, 0)` [edge: the only tray]. Driver:

```java
Oven.bake(new int[] {40}, 0);
```

Expected:

```text
bake 40
off
```

The planted bug prints `bake 40`.

**From scratch** (`types`). Viz: exceptionUnwind.

Prompt (one line each, at most 50 characters):

```text
Write a class named Pump with a method named run.
It is given a text. It prints on, then the number
in the text, then off, and gives the number back.
Not a number: still print off, and let it throw.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Pump.run("5"), then print got and the number` [example]. Driver:

```java
int n = Pump.run("5");
System.out.println("got " + n);
```

Expected:

```text
on
5
off
got 5
```

Test 2: `Pump.run("x") inside a try that catches` [edge: not a number]. Driver:

```java
try {
    Pump.run("x");
    System.out.println("no");
} catch (NumberFormatException e) {
    System.out.println("caught");
}
```

Expected:

```text
on
off
caught
```

Test 3: `Pump.run("12") and Pump.run("7"), then the sum`. Driver:

```java
int a = Pump.run("12");
int b = Pump.run("7");
System.out.println(a + b);
```

Expected:

```text
on
12
off
on
7
off
19
```

Test 4: `Pump.run("") inside a try that catches` [edge: an empty text]. Driver:

```java
try {
    Pump.run("");
    System.out.println("no");
} catch (NumberFormatException e) {
    System.out.println("caught");
}
```

Expected:

```text
on
off
caught
```

Test 5: `System.out.println(Pump.run("-3"))`. Driver:

```java
System.out.println(Pump.run("-3"));
```

Expected:

```text
on
-3
off
-3
```

Test 6: `System.out.println(Pump.run("0"))` [edge: 0]. Driver:

```java
System.out.println(Pump.run("0"));
```

Expected:

```text
on
0
off
0
```

Reference solution (the largest run is 19 steps):

```java
class Pump {
    static int run(String text) {
        System.out.println("on");
        try {
            int n = Integer.parseInt(text);
            System.out.println(n);
            return n;
        } finally {
            System.out.println("off");
        }
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `off-in-try`: line 6: `System.out.println(n);` → `System.out.println(n); System.out.println("off");`; line 9: `System.out.println("off");` removed. Fails tests 2, 4. Why: "off was printed only when the text was a number. In finally it is printed when parseInt throws too."
- `catches-it`: line 8: `} finally {` → `} catch (NumberFormatException e) { return -1; } finally {`. Fails tests 2, 4. Why: "The exception was caught inside run, so the caller never heard of it. Let it go on: finally needs no catch."
- `off-first`: line 3: `System.out.println("on");` → `System.out.println("on"); System.out.println("off");`; line 9: `System.out.println("off");` removed. Fails tests 1, 3, 5, 6. Why: "off came before the number. finally runs at the end of try, so the number comes first, then off."
- `number-not-printed`: line 6: `System.out.println(n);` removed. Fails tests 1, 3, 5, 6. Why: "The number must be printed between on and off: print it in try, after reading it."

Hint 1: "Print on first. In a try, read the number, print it and give it back. Print off in a finally block: it runs after the return, and when parseInt throws."

Hint 2 (the worked example): "With 5: print on. 5 is a number, so print 5, and the method is about to give 5 back. finally runs first: print off. Then 5 reaches the caller, which prints got 5."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `finally` runs after `try` picks a value to give back, before the caller gets it | w3, p1 |
| `finally` runs when nothing catches the exception, which then goes on to the caller | w2, p2 |
| a `try` with a `finally` and no catch | w2, p2 |
| what must happen in every case goes in `finally` | the Fix, the Trace |
| print, then `return`, inside `try` | p2 (`return a[i]` in `try`); plain use (Day 134) |

---

### Day 136 · `java-s10-l04` · Checked and unchecked

- **Concept.** Exceptions come in two kinds. Unchecked ones are `RuntimeException` and the classes below it (`ArithmeticException`, `NumberFormatException`, `ArrayIndexOutOfBoundsException`, `IllegalArgumentException`): mistakes in the program's own values, which any method may throw without saying so. Checked ones are the other `Exception`s, such as `IOException` (a file that cannot be read): problems outside the program. For a checked exception, Java insists that each method either catches it (handle it here) or says `throws IOException` in its header (pass it upward to the caller, which must then decide the same); otherwise the program does not compile. A method throws one itself with `throw new IOException("message")`. `IOException` lives in `java.io`, so the file starts with `import java.io.IOException;`.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Exceptions.** New: checked against unchecked, `throws` in a header, passing upward through a method, `throw new ...("...")` with a built-in type, `IOException` and its import, `IllegalArgumentException`, a catch of two types (`A | B`, in the Trace and the Fix). Known: the exception travels to the caller (Day 133), `try` and `catch` (Day 134), `RuntimeException` as a parent (Day 134).
- **Warm-up.** `java-s10-l01` item `p2` (Day 133: an exception leaves the method and goes to its caller).

**Watch**

Watch 1 · `w1` · A checked exception: caught by the caller (12 steps). Viz: exceptionUnwind.

```java
import java.io.IOException;

public class Main {
    static String read(String name) throws IOException {
        if (name.isEmpty()) {
            throw new IOException("no name");
        }
        return "text of " + name;
    }

    public static void main(String[] args) {
        try {
            System.out.println(read("a.txt"));
            System.out.println(read(""));
        } catch (IOException e) {
            System.out.println("could not read: " + e.getMessage());
        }
    }
}
```

Output:

```text
text of a.txt
could not read: no name
```

Notes:
- line 4, hit 1, event Call: "throws IOException in the header warns every caller: read may throw one."
- line 6, hit 1, event Throw: "throw new IOException(...) makes the exception and throws it, here, on purpose."
- line 15, hit 1, event Catch: "IOException is checked: main must catch it, as here, or say throws IOException itself."

Watch 2 · `w2` · main passes it on instead (10 steps; `ends`: `crash:IOException`). Viz: exceptionUnwind.

```java
import java.io.IOException;

public class Main {
    static String read(String name) throws IOException {
        if (name.isEmpty()) {
            throw new IOException("no name");
        }
        return "text of " + name;
    }

    public static void main(String[] args) throws IOException {
        System.out.println(read("a.txt"));
        System.out.println(read(""));
    }
}
```

Output:

```text
text of a.txt
```

It stops with `IOException: no name`, thrown on line 6; `main` stops on line 13.

Notes:
- line 11, hit 1, event Start: "main has no try. Its header says throws IOException: it passes the exception on."
- line 6, hit 1, event Throw: "read throws, as before, and its frame is thrown away."
- line 13, hit 1, event Unwind: "There is nobody below main, so the program stops. Passing on only moves the problem."

Watch 3 · `w3` · Unchecked: no throws needed (28 steps). Viz: exceptionUnwind.

```java
public class Main {
    static int age(String text) {
        int n = Integer.parseInt(text);
        if (n < 0) {
            throw new IllegalArgumentException("below 0");
        }
        return n;
    }

    public static void main(String[] args) {
        String[] in = {"30", "-2", "abc"};
        for (int i = 0; i < 3; i++) {
            try {
                System.out.println(age(in[i]));
            } catch (RuntimeException e) {
                System.out.println("bad: " + e.getMessage());
            }
        }
    }
}
```

Output:

```text
30
bad: below 0
bad: For input string: "abc"
```

Notes:
- line 5, hit 1, event Throw: "IllegalArgumentException is unchecked: age throws it with no throws in its header."
- line 15, hit 1, event Catch: "Unchecked exceptions may still be caught. RuntimeException is their parent."
- line 15, hit 2, event Catch: "parseInt's NumberFormatException is unchecked too, and this catch takes it."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 22 steps. Viz: exceptionUnwind. Practises: a checked exception passed upward through `both`, which says `throws`, to the catch in `main`; `both` gives back nothing.

```java
import java.io.IOException;

public class Main {
    static int open(int n) throws IOException {
        if (n > 2) {
            throw new IOException("too many");
        }
        return n * 10;
    }

    static int both(int a, int b) throws IOException {
        return open(a) + open(b);
    }

    public static void main(String[] args) {
        try {
            System.out.print(both(1, 2) + " ");
            System.out.print(both(2, 5) + " ");
        } catch (IOException e) {
            System.out.print(e.getMessage());
        }
    }
}
```

Answer: `30 too many`.

Wrong answer 1: `30 20 too many`. Why: "open(5) throws, so both never adds: open(2)'s 20 is lost with both's frame." Replay line 12, hit 1, event Unwind.

Wrong answer 2: `30 20`. Why: "both passes the exception on, and main's catch prints its message: too many." Replay line 19, hit 1, event Catch.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 13 steps. Viz: exceptionUnwind. Practises: `throw new IllegalArgumentException("no row " + row)` builds its message from a value; nothing after `throw` runs.

```java
public class Main {
    static int seat(int row) {
        if (row > 9) {
            throw new IllegalArgumentException("no row " + row);
        }
        System.out.print("row " + row + " ");
        return row * 4;
    }

    public static void main(String[] args) {
        try {
            System.out.print(seat(2) + " ");
            System.out.print(seat(12) + " ");
        } catch (IllegalArgumentException e) {
            System.out.print(e.getMessage());
        }
    }
}
```

Answer: `row 2 8 no row 12`.

Wrong answer 1: `row 2 8 row 12 no row 12`. Why: "throw ends seat at once: the print after it never runs for 12." Replay line 4, hit 1, event Throw.

Wrong answer 2: `row 2 8 no row`. Why: "The message is built when the exception is made: "no row " + 12." Replay line 4, hit 1, event Throw.

**Trace table**

`t1` · "One row each time line 20 runs. Write n, sum and lost right after it runs." Rows: each time line 20 runs (`line`) (6 rows, 54 steps). Columns: `n`, `sum`, `lost`. Given: the first row. Viz: exceptionUnwind, iterationTable(line 14: n, sum, lost).

```java
import java.io.IOException;

public class Main {
    static int load(int n) throws IOException {
        if (n % 3 == 0) {
            throw new IOException("bad " + n);
        }
        return 20 / (5 - n);
    }

    public static void main(String[] args) {
        int sum = 0;
        int lost = 0;
        for (int n = 1; n <= 6; n++) {
            try {
                sum = sum + load(n);
            } catch (IOException | ArithmeticException e) {
                lost = lost + 1;
            }
            System.out.println(n + " " + sum + " " + lost);
        }
    }
}
```

| n | sum | lost |
|---|---|---|
| `1` | `5` | `0` |
| `2` | `11` | `0` |
| `3` | `11` | `1` |
| `4` | `31` | `1` |
| `5` | `31` | `2` |
| `6` | `31` | `3` |

Column why: `n`: "n counts the rounds: 1 to 6." `sum`: "load gives back 20 / (5 - n). When load throws, line 16 never adds: sum stays." `lost`: "The catch takes either type: an IOException for 3 and 6, an ArithmeticException for 5, as 5 - 5 is 0."

**Planted bug (Fix)**

Story: "Loader.loadOr(text, other) gives back the number in text, or other when text is empty or is not a whole number." Viz: exceptionUnwind.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.io.IOException;

class Loader {
    static int load(String text) throws IOException {
        if (text.isEmpty()) {
            throw new IOException("empty");
        }
        return Integer.parseInt(text);
    }

    static int loadOr(String text, int other) {
        try {
            return load(text);
        } catch (IOException e) {
            return other;
        }
    }
}
```

Fixed: line 14 (`} catch (IOException e) {`) becomes `} catch (IOException | NumberFormatException e) {` (a catch of either type; `catch (Exception e)` also passes).

The fixed code:

```java
import java.io.IOException;

class Loader {
    static int load(String text) throws IOException {
        if (text.isEmpty()) {
            throw new IOException("empty");
        }
        return Integer.parseInt(text);
    }

    static int loadOr(String text, int other) {
        try {
            return load(text);
        } catch (IOException | NumberFormatException e) {
            return other;
        }
    }
}
```

bugWhy: "throws names only the checked IOException, but parseInt's unchecked NumberFormatException comes out too. Catch both, as the Trace did: A | B."

Tests:
Fix test 1: `Loader.loadOr("12", 0)`. Driver:

```java
System.out.println(Loader.loadOr("12", 0));
```

Expected: `12`.
The planted bug passes this test.

Fix test 2: `Loader.loadOr("", 5)` [edge: an empty text]. Driver:

```java
System.out.println(Loader.loadOr("", 5));
```

Expected: `5`.
The planted bug passes this test.

Fix test 3: `Loader.loadOr("x", 7)` [edge: not a number]. Driver:

```java
System.out.println(Loader.loadOr("x", 7));
```

Expected: `7`.
The planted bug stops with `NumberFormatException` (`For input string: "x"`).

Fix test 4: `Loader.loadOr("-4", 1)`. Driver:

```java
System.out.println(Loader.loadOr("-4", 1));
```

Expected: `-4`.
The planted bug passes this test.

**From scratch** (`types`). Viz: exceptionUnwind, indexedBoxes(sizes).

Prompt (one line each, at most 50 characters):

```text
Write a class Disk. size gets sizes and box k:
it gives back sizes[k] or throws an IOException
"no file k" when there is no box k. total gets
sizes and wanted boxes, adds up, prints misses.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Disk.total({40, 10, 25}, {1, 5, 0})` [example]. Driver:

```java
int[] s = {40, 10, 25};
System.out.println(Disk.total(s, new int[] {1, 5, 0}));
```

Expected:

```text
no file 5
50
```

Test 2: `Disk.total({40, 10, 25}, {0, 2})`. Driver:

```java
int[] s = {40, 10, 25};
System.out.println(Disk.total(s, new int[] {0, 2}));
```

Expected: `65`.

Test 3: `Disk.size({40, 10, 25}, 3), caught` [edge: one past the last box]. Driver:

```java
int[] s = {40, 10, 25};
try {
    System.out.println(Disk.size(s, 3));
} catch (IOException e) {
    System.out.println("caught " + e.getMessage());
}
```

Expected: `caught no file 3`.

Test 4: `Disk.size({40, 10, 25}, -1), caught` [edge: box -1]. Driver:

```java
int[] s = {40, 10, 25};
try {
    System.out.println(Disk.size(s, -1));
} catch (IOException e) {
    System.out.println("caught " + e.getMessage());
}
```

Expected: `caught no file -1`.

Test 5: `Disk.size({40, 10, 25}, 2), caught`. Driver:

```java
int[] s = {40, 10, 25};
try {
    System.out.println(Disk.size(s, 2));
} catch (IOException e) {
    System.out.println("caught " + e.getMessage());
}
```

Expected: `25`.

Test 6: `Disk.total({40, 10, 25}, {})` [edge: no boxes wanted]. Driver:

```java
int[] s = {40, 10, 25};
System.out.println(Disk.total(s, new int[] {}));
```

Expected: `0`.

Test 7: `Disk.total({40, 10, 25}, {2, 2, 9, -3})`. Driver:

```java
int[] s = {40, 10, 25};
System.out.println(Disk.total(s, new int[] {2, 2, 9, -3}));
```

Expected:

```text
no file 9
no file -3
50
```

Test 8: `Disk.size({40, 10, 25}, 0), caught` [edge: box 0]. Driver:

```java
int[] s = {40, 10, 25};
try {
    System.out.println(Disk.size(s, 0));
} catch (IOException e) {
    System.out.println("caught " + e.getMessage());
}
```

Expected: `40`.

Reference solution (the largest run is 36 steps):

```java
import java.io.IOException;

class Disk {
    static int size(int[] sizes, int k) throws IOException {
        if (k < 0 || k >= sizes.length) {
            throw new IOException("no file " + k);
        }
        return sizes[k];
    }

    static int total(int[] sizes, int[] wanted) {
        int sum = 0;
        for (int k : wanted) {
            try {
                sum = sum + size(sizes, k);
            } catch (IOException e) {
                System.out.println(e.getMessage());
            }
        }
        return sum;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `last-box-missing`: line 5: `k >= sizes.length` → `k >= sizes.length - 1`. Fails tests 2, 5, 7. Why: "The last box was called missing. Box sizes.length - 1 exists: only k at sizes.length or more is no file."
- `box-0-missing`: line 5: `k < 0` → `k <= 0`. Fails tests 1, 2, 8. Why: "Box 0 was called missing. 0 is the first box: only a k below 0 is no file."
- `no-number`: line 6: `"no file " + k` → `"no file"`. Fails tests 1, 3, 4, 7. Why: "The message must say which box: no file, a space, then k."
- `stops-at-miss`: line 17: `System.out.println(e.getMessage());` → `return sum;`. Fails tests 1, 7. Why: "The first miss ended total, so later boxes were not added. Print the message and let the loop go on."
- `miss-not-printed`: line 17: `System.out.println(e.getMessage());` removed. Fails tests 1, 7. Why: "Each miss must print the exception's message, no file and k, then the loop goes on."

Hint 1: "size checks k first and throws an IOException with the box number in its message, and its header says throws IOException. total calls size for each wanted box in a try, adds what comes back, and prints the message in the catch."

Hint 2 (the worked example): "Sizes 40, 10, 25 and boxes 1, 5, 0. Box 1 holds 10: the sum is 10. Box 5 is past the last box, 2, so size throws no file 5: print it and go on. Box 0 holds 40: 10 + 40 = 50. Give back 50."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `throw new IOException("no file " + k)`, with the box number in the message | p2 (`"no row " + row`), the Trace (`"bad " + n`), the Fix's code |
| `throws IOException` in the header of a method that throws one | w1, w2, p1, the Trace and the Fix's code; see "Interpreter features", point 4 |
| the caller catches the checked exception, and its loop goes on | the Trace, p1 |
| `e.getMessage()` printed in the catch | p1, p2 |
| box k is missing when k is below 0 or at `sizes.length` or more | plain use (Days 87 and 133) |
| `import java.io.IOException;` at the top | the Fix's code, p1, the Trace |

---

### Day 137 · `java-s10-l05` · throw and your own exceptions

- **Concept.** A class that extends `Exception` is a checked exception of your own; one that extends `RuntimeException` is unchecked. Its constructor hands the message to the parent with `super(message)`, so `getMessage()` gives it back; it may also have fields of its own. A method that meets a value it must refuse throws one, `throw new TooHeavy("over by 20")`, instead of quietly ignoring the value as Day 112's setter did. Check first and change nothing before the `throw`, so a refused call leaves the object as it was. Callers catch the exception by its own name, so they know exactly what went wrong.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Exceptions.** New: a class that extends `Exception` or `RuntimeException`, `super(message)` in its constructor, a field in an exception, throwing your own instead of ignoring a value, checking before changing a field. Known: `throw`, `throws`, checked and unchecked (Day 136), `extends` and `super(...)` (Day 114), a method that guards a field (Day 112).
- **Warm-up.** `java-s08-l06` item `p1` (Day 112: a method that adds 1 only while the value is below a limit, and quietly does nothing above it).

**Watch**

Watch 1 · `w1` · enter quietly ignores a load that is too heavy (13 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Lift lift = new Lift();
        lift.enter(120);
        lift.enter(100);
        System.out.println("load " + lift.load);
    }
}

class Lift {
    int load = 0;

    void enter(int kg) {
        if (load + kg <= 200) {
            load = load + kg;
        }
    }
}
```

Output:

```text
load 120
```

Notes:
- line 14, hit 2, event Condition: "120 + 100 is 220, over 200: enter does nothing, and says nothing."
- line 6, hit 1: "main cannot tell that the 100 kg never got in."

Watch 2 · `w2` · One change: enter throws an exception of your own (19 steps). Viz: exceptionUnwind, heapGraph.

```java
public class Main {
    public static void main(String[] args) {
        Lift lift = new Lift();
        try {
            lift.enter(120);
            lift.enter(100);
        } catch (TooHeavy e) {
            System.out.println(e.getMessage());
        }
        System.out.println("load " + lift.load);
    }
}

class TooHeavy extends Exception {
    TooHeavy(String message) {
        super(message);
    }
}

class Lift {
    int load = 0;

    void enter(int kg) throws TooHeavy {
        if (load + kg > 200) {
            throw new TooHeavy("over by " + (load + kg - 200));
        }
        load = load + kg;
    }
}
```

Output:

```text
over by 20
load 120
```

Notes:
- line 15, hit 1, event Call: "TooHeavy extends Exception: a checked exception of your own. super(message) keeps the message."
- line 25, hit 1, event Throw: "enter checks first and throws: load + kg is never stored, so load stays 120."
- line 7, hit 1, event Catch: "main catches it by its own name. getMessage() gives the text from super: over by 20."

Watch 3 · `w3` · One change: extends RuntimeException, no throws (19 steps). Viz: exceptionUnwind, heapGraph.

```java
public class Main {
    public static void main(String[] args) {
        Lift lift = new Lift();
        try {
            lift.enter(120);
            lift.enter(100);
        } catch (TooHeavy e) {
            System.out.println(e.getMessage());
        }
        System.out.println("load " + lift.load);
    }
}

class TooHeavy extends RuntimeException {
    TooHeavy(String message) {
        super(message);
    }
}

class Lift {
    int load = 0;

    void enter(int kg) {
        if (load + kg > 200) {
            throw new TooHeavy("over by " + (load + kg - 200));
        }
        load = load + kg;
    }
}
```

Output:

```text
over by 20
load 120
```

Notes:
- line 23, hit 1, event Call: "TooHeavy extends RuntimeException now: unchecked, so enter needs no throws."
- line 7, hit 1, event Catch: "It is caught the same way. Checked or not decides only whether throws must be written."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 15 steps. Viz: exceptionUnwind. Practises: a checked exception class of your own with `super(message)`; its message built with a value; caught by its own name.

```java
public class Main {
    static int check(int pin) throws BadPin {
        if (pin < 1000) {
            throw new BadPin("too short: " + pin);
        }
        return pin % 100;
    }

    public static void main(String[] args) {
        try {
            System.out.print(check(4321) + " ");
            System.out.print(check(77) + " ");
        } catch (BadPin e) {
            System.out.print(e.getMessage());
        }
    }
}

class BadPin extends Exception {
    BadPin(String message) {
        super(message);
    }
}
```

Answer: `21 too short: 77`.

Wrong answer 1: `21 BadPin`. Why: "getMessage gives the text handed to super(message), not the class name." Replay line 14, hit 1.

Wrong answer 2: `21 77 too short: 77`. Why: "check(77) throws before it gives anything back, so nothing is printed for it." Replay line 4, hit 1, event Throw.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 35 steps. Viz: exceptionUnwind. Practises: when `add` throws, `count = add(...)` never stores anything, so `count` stays; an unchecked exception of your own needs no `throws`.

```java
public class Main {
    static int add(int count, int n) {
        if (count + n > 10) {
            throw new Full("no room for " + n);
        }
        return count + n;
    }

    public static void main(String[] args) {
        int count = 0;
        for (int i = 0; i < 4; i++) {
            try {
                count = add(count, 3);
            } catch (Full e) {
                System.out.print(e.getMessage() + " ");
            }
        }
        System.out.print(count);
    }
}

class Full extends RuntimeException {
    Full(String message) {
        super(message);
    }
}
```

Answer: `no room for 3 9`.

Wrong answer 1: `no room for 3 12`. Why: "add throws before it gives back 12, so count = add(...) never stores: count stays 9." Replay line 4, hit 1, event Throw.

Wrong answer 2: `9`. Why: "The fourth round throws, and the catch prints the message first: no room for 3." Replay line 15, hit 1.

**Trace table**

`t1` · "One row each time line 19 runs. Write i, stock and missing right after it runs." Rows: each time line 19 runs (`line`) (4 rows, 41 steps). Columns: `i`, `stock`, `missing`. Given: the first row. Viz: exceptionUnwind, iterationTable(line 13: i, stock, missing).

```java
public class Main {
    static int take(int stock, int n) {
        if (n > stock) {
            throw new Shortage(n - stock);
        }
        return stock - n;
    }

    public static void main(String[] args) {
        int stock = 9;
        int missing = 0;
        int[] want = {4, 7, 3, 2};
        for (int i = 0; i < 4; i++) {
            try {
                stock = take(stock, want[i]);
            } catch (Shortage e) {
                missing = missing + e.need;
            }
            System.out.println(i + " " + stock + " " + missing);
        }
    }
}

class Shortage extends RuntimeException {
    int need;

    Shortage(int need) {
        this.need = need;
    }
}
```

| i | stock | missing |
|---|---|---|
| `0` | `5` | `0` |
| `1` | `5` | `2` |
| `2` | `2` | `2` |
| `3` | `0` | `2` |

Column why: `i`: "i is the round: 0 to 3." `stock`: "When take throws, stock = take(...) stores nothing, so stock stays as it was." `missing`: "The catch reads the exception's own field, need: how many were missing."

**Planted bug (Fix)**

Story: "Card.pay(amount) takes amount off the balance and gives back what is left. If that would go below 0, it throws NoFunds and changes nothing." Viz: exceptionUnwind, heapGraph.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class NoFunds extends Exception {
    NoFunds(String message) {
        super(message);
    }
}

class Card {
    int balance;

    Card(int balance) {
        this.balance = balance;
    }

    int pay(int amount) throws NoFunds {
        int left = balance - amount;
        balance = left;
        if (left < 0) {
            throw new NoFunds("short by " + (-left));
        }
        return left;
    }
}
```

Fixed: line 16 (`balance = left;`) moves after the `if`: it is taken out above the `if` and put back after its closing brace, so two lines differ.

The fixed code:

```java
class NoFunds extends Exception {
    NoFunds(String message) {
        super(message);
    }
}

class Card {
    int balance;

    Card(int balance) {
        this.balance = balance;
    }

    int pay(int amount) throws NoFunds {
        int left = balance - amount;
        if (left < 0) {
            throw new NoFunds("short by " + (-left));
        }
        balance = left;
        return left;
    }
}
```

bugWhy: "balance was changed before the check, so a refused payment still took the money. Check first, throw, and change balance only after."

Tests:
Fix test 1: `new Card(50), pay(80), then the balance`. Driver:

```java
Card c = new Card(50);
try {
    c.pay(80);
} catch (NoFunds e) {
    System.out.println(e.getMessage());
}
System.out.println(c.balance);
```

Expected:

```text
short by 30
50
```

The planted bug prints:

```text
short by 30
-30
```

Fix test 2: `new Card(50), pay(20), then the balance`. Driver:

```java
Card c = new Card(50);
try {
    System.out.println(c.pay(20));
} catch (NoFunds e) {
    System.out.println(e.getMessage());
}
System.out.println(c.balance);
```

Expected:

```text
30
30
```

The planted bug passes this test.

Fix test 3: `new Card(30), pay(30), pay(1), then the balance` [edge: the balance goes to exactly 0]. Driver:

```java
Card c = new Card(30);
try {
    System.out.println(c.pay(30));
    System.out.println(c.pay(1));
} catch (NoFunds e) {
    System.out.println(e.getMessage());
}
System.out.println(c.balance);
```

Expected:

```text
0
short by 1
0
```

The planted bug prints:

```text
0
short by 1
-1
```

**From scratch** (`types`). Viz: exceptionUnwind, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write a class Tank, made with a capacity. Its
method fill adds litres and gives back the level.
If they do not fit, it adds none and throws your
own checked Spill: "spill k", k litres too many.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `new Tank(100), fill(60), fill(50)` [example]. Driver:

```java
Tank t = new Tank(100);
try {
    System.out.println(t.fill(60));
    System.out.println(t.fill(50));
} catch (Spill e) {
    System.out.println(e.getMessage());
}
```

Expected:

```text
60
spill 10
```

Test 2: `new Tank(50), fill(80), then fill(50)` [edge: a spill changes nothing]. Driver:

```java
Tank t = new Tank(50);
try {
    t.fill(80);
} catch (Spill e) {
    System.out.println(e.getMessage());
}
try {
    System.out.println(t.fill(50));
} catch (Spill e) {
    System.out.println("again");
}
```

Expected:

```text
spill 30
50
```

Test 3: `new Tank(100), fill(100)` [edge: exactly the capacity]. Driver:

```java
Tank t = new Tank(100);
try {
    System.out.println(t.fill(100));
} catch (Spill e) {
    System.out.println(e.getMessage());
}
```

Expected: `100`.

Test 4: `new Tank(0), fill(1)` [edge: a tank of capacity 0]. Driver:

```java
Tank t = new Tank(0);
try {
    System.out.println(t.fill(1));
} catch (Spill e) {
    System.out.println(e.getMessage());
}
```

Expected: `spill 1`.

Test 5: `new Tank(100), fill(30) four times`. Driver:

```java
Tank t = new Tank(100);
try {
    System.out.println(t.fill(30));
    System.out.println(t.fill(30));
    System.out.println(t.fill(30));
    System.out.println(t.fill(30));
} catch (Spill e) {
    System.out.println(e.getMessage());
}
```

Expected:

```text
30
60
90
spill 20
```

Test 6: `new Tank(10), fill(0)` [edge: 0 litres]. Driver:

```java
Tank t = new Tank(10);
try {
    System.out.println(t.fill(0));
} catch (Spill e) {
    System.out.println(e.getMessage());
}
```

Expected: `0`.

Reference solution (the largest run is 32 steps):

```java
class Spill extends Exception {
    Spill(String message) {
        super(message);
    }
}

class Tank {
    int capacity;
    int level = 0;

    Tank(int capacity) {
        this.capacity = capacity;
    }

    int fill(int litres) throws Spill {
        if (level + litres > capacity) {
            throw new Spill("spill " + (level + litres - capacity));
        }
        level = level + litres;
        return level;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `adds-first`: line 16: `if (level + litres > capacity) {` → `level = level + litres; if (level > capacity) {`; line 19: `level = level + litres;` removed. Fails tests 1, 2, 4, 5. Why: "The litres were added before the check, so a spill still changed the level. Check first, and add only if they fit."
- `full-spills`: line 16: `> capacity` → `>= capacity`. Fails tests 2, 3. Why: "Filling to exactly the capacity was a spill. The litres fit when the level is at most the capacity."
- `spills-all`: line 17: `(level + litres - capacity)` → `litres`. Fails tests 1, 2, 5. Why: "The message gave all the litres. It says how many are too many: level plus litres minus the capacity."
- `message-lost`: line 3: `super(message);` removed. Fails tests 1, 2, 4, 5. Why: "getMessage() gave null: the message never reached Exception. Hand it on with super(message)."

Hint 1: "Write Spill like any exception of your own: it extends Exception and hands its message to super. In fill, check whether the level plus the litres passes the capacity: if so throw, else add."

Hint 2 (the worked example): "A tank of 100. fill 60: 0 + 60 = 60 fits, so the level is 60. fill 50: 60 + 50 = 110, over 100 by 10, so throw spill 10 and add nothing. The level stays 60."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a class of your own that extends `Exception`, with a constructor that calls `super(message)` | p1, the Fix's code; w2 |
| `throw new Spill("spill " + k)`, with k worked out | p1 (`"too short: " + pin`), p2, the Fix |
| check first and change nothing before the `throw` | the Fix, p2, the Trace |
| `throws Spill` in `fill`'s header (checked) | p1, the Fix's code; see "Interpreter features", point 4 |
| a constructor that stores the capacity; a field with a starting value | plain use (Days 109 and 107) |

---

### Day 138 · `java-s10-l06` · Stage 10 finale: validated input

- **Concept.** Input from outside is texts, and a text can be wrong in more than one way: not a whole number (`parseInt` throws `NumberFormatException`), or a number outside the rule (an exception of your own). One `try` for each input keeps one bad text from stopping the rest; one catch for each kind says what was wrong; and a count goes up only after the risky call has worked, inside `try`. The most exact type comes first: `NumberFormatException` is an `IllegalArgumentException`, so its catch goes above.
- **Length.** About 30 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Exceptions.** New: a whole program that checks every input, a count that grows only inside `try`, a rule of the program as its own exception. Known: everything of Days 133 to 137, `file` mode (Day 132), `String[]` and for-each (Days 84 and 104).
- **Warm-up.** `java-s10-l05` item `p1` (Day 137: a checked exception of your own, with its message built from a value).

**Watch**

Watch 1 · `w1` · One bad text does not stop the rest (23 steps). Viz: exceptionUnwind.

```java
public class Main {
    static int seat(String text) {
        int n = Integer.parseInt(text);
        return n;
    }

    public static void main(String[] args) {
        String[] tries = {"12", "40", "1x"};
        for (String t : tries) {
            try {
                System.out.println("seat " + seat(t));
            } catch (NumberFormatException e) {
                System.out.println(t + " is not a number");
            }
        }
    }
}
```

Output:

```text
seat 12
seat 40
1x is not a number
```

Notes:
- line 11, hit 2: "40 is a whole number, so parseInt takes it. But the seats are numbered 1 to 30."
- line 12, hit 1, event Catch: "1x throws, and the catch says what was wrong. The try is inside the loop."

Watch 2 · `w2` · One change: a rule of our own, as our own exception (30 steps). Viz: exceptionUnwind.

```java
public class Main {
    static int seat(String text) throws NoSeat {
        int n = Integer.parseInt(text);
        if (n < 1 || n > 30) {
            throw new NoSeat("no seat " + n);
        }
        return n;
    }

    public static void main(String[] args) {
        String[] tries = {"12", "40", "1x"};
        for (String t : tries) {
            try {
                System.out.println("seat " + seat(t));
            } catch (NumberFormatException e) {
                System.out.println(t + " is not a number");
            } catch (NoSeat e) {
                System.out.println(e.getMessage());
            }
        }
    }
}

class NoSeat extends Exception {
    NoSeat(String message) {
        super(message);
    }
}
```

Output:

```text
seat 12
no seat 40
1x is not a number
```

Notes:
- line 5, hit 1, event Throw: "40 is a number but breaks the rule, 1 to 30: seat throws a NoSeat of its own."
- line 17, hit 1, event Catch: "Each kind of problem has its own catch, and its own words."
- line 15, hit 1, event Catch: "1x fails earlier, in parseInt, so the rule is never checked."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 34 steps. Viz: exceptionUnwind. Practises: a range with both ends, 0 inside it; `NumberFormatException` is an `IllegalArgumentException`, so its catch comes first and wins.

```java
public class Main {
    static int floor(String t) {
        int f = Integer.parseInt(t);
        if (f < 0 || f > 9) {
            throw new IllegalArgumentException("no floor " + f);
        }
        return f;
    }

    public static void main(String[] args) {
        String[] go = {"3", "12", "up", "0"};
        for (String t : go) {
            try {
                System.out.print(floor(t) + " ");
            } catch (NumberFormatException e) {
                System.out.print("? ");
            } catch (IllegalArgumentException e) {
                System.out.print(e.getMessage() + " ");
            }
        }
    }
}
```

Answer: `3 no floor 12 ? 0`.

Wrong answer 1: `3 no floor 12 ?`. Why: "0 is inside the rule: 0 < 0 is false and 0 > 9 is false, so floor gives back 0." Replay line 7, hit 2, event Return.

Wrong answer 2: `3 no floor 12 For input string: "up" 0`. Why: "A NumberFormatException is also an IllegalArgumentException, but the first catch that matches wins: ?." Replay line 15, hit 1, event Catch.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`; 39 steps. Viz: exceptionUnwind. Practises: `ok++` after the call inside `try` counts only the texts that worked; one catch of the parent type takes both kinds.

```java
public class Main {
    static int get(String s) {
        int n = Integer.parseInt(s);
        if (n == 0) {
            throw new IllegalArgumentException("zero");
        }
        return n;
    }

    public static void main(String[] args) {
        String[] in = {"3", "0", "x", "4"};
        int ok = 0;
        int sum = 0;
        for (String s : in) {
            try {
                sum = sum + get(s);
                ok++;
            } catch (RuntimeException e) {
                sum = sum - 1;
            }
        }
        System.out.println(ok + " " + sum);
    }
}
```

Answer: `2 5`.

Wrong answer 1: `4 5`. Why: "ok++ is in try, after get. When get throws, ok++ is skipped: only 3 and 4 count." Replay line 18, hit 1, event Catch.

Wrong answer 2: `2 7`. Why: "Each catch takes 1 off: 3 - 1 - 1 + 4 = 5." Replay line 19, hit 1.

**Trace table**

`t1` · "One row each time line 20 runs. Write t, ok and bad right after it runs." Rows: each time line 20 runs (`line`) (5 rows, 45 steps). Columns: `t`, `ok`, `bad`. Given: the first row. Viz: exceptionUnwind, iterationTable(line 13: t, ok, bad).

```java
public class Main {
    static int check(int t) {
        if (t < -50 || t > 60) {
            throw new IllegalArgumentException("odd " + t);
        }
        return t;
    }

    public static void main(String[] args) {
        int[] temps = {21, -60, 35, 70, 18};
        int ok = 0;
        int bad = 0;
        for (int t : temps) {
            try {
                check(t);
                ok++;
            } catch (IllegalArgumentException e) {
                bad++;
            }
            System.out.println(t + " " + ok + " " + bad);
        }
    }
}
```

| t | ok | bad |
|---|---|---|
| `21` | `1` | `0` |
| `-60` | `1` | `1` |
| `35` | `2` | `1` |
| `70` | `2` | `2` |
| `18` | `3` | `2` |

Column why: `t`: "t is the temperature of this round." `ok`: "ok grows only when check gives back: -60 and 70 throw first, and ok++ is skipped." `bad`: "bad grows in the catch: below -50 or above 60 breaks the rule."

**Planted bug (Fix)**

Story: "Votes.count(votes) prints spoilt and the vote for each vote that is not a whole number, and gives back how many votes are numbers." Viz: exceptionUnwind.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Votes {
    static int count(String[] votes) {
        int valid = 0;
        for (String v : votes) {
            try {
                int n = Integer.parseInt(v);
            } catch (NumberFormatException e) {
                System.out.println("spoilt " + v);
            }
            valid++;
        }
        return valid;
    }
}
```

Fixed: line 10 (`valid++;`) moves into `try`, after line 6: it is taken out below the catch and put back after the `parseInt` line, so two lines differ.

The fixed code:

```java
class Votes {
    static int count(String[] votes) {
        int valid = 0;
        for (String v : votes) {
            try {
                int n = Integer.parseInt(v);
                valid++;
            } catch (NumberFormatException e) {
                System.out.println("spoilt " + v);
            }
        }
        return valid;
    }
}
```

bugWhy: "valid++ came after the whole try, so it ran for spoilt votes too. Put it in try after parseInt: it is skipped when parseInt throws."

Tests:
Fix test 1: `Votes.count({"1", "x", "2"})`. Driver:

```java
System.out.println(Votes.count(new String[] {"1", "x", "2"}));
```

Expected:

```text
spoilt x
2
```

The planted bug prints:

```text
spoilt x
3
```

Fix test 2: `Votes.count({"3", "3"})`. Driver:

```java
System.out.println(Votes.count(new String[] {"3", "3"}));
```

Expected: `2`.
The planted bug passes this test.

Fix test 3: `Votes.count({"no", ""})` [edge: no vote is a number]. Driver:

```java
System.out.println(Votes.count(new String[] {"no", ""}));
```

Expected:

```text
spoilt no
spoilt
0
```

The planted bug prints:

```text
spoilt no
spoilt
2
```

**From scratch** (`file`, input `String[] texts`). Viz: exceptionUnwind.

Prompt (one line each, at most 50 characters):

```text
main starts with texts, an array of texts. Each
should be a mark from 0 to 100. Print each bad
text with ": not a number" or ": out of range",
then "N marks, total T". Use your own exception.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `texts = new String[] {"70", "x", "105", "88"}` [example]:

Expected:

```text
x: not a number
105: out of range
2 marks, total 158
```

Test 2: `texts = new String[] {}` [edge: no texts]:

Expected: `0 marks, total 0`.

Test 3: `texts = new String[] {"0", "100"}` [edge: 0 and 100 are marks]:

Expected: `2 marks, total 100`.

Test 4: `texts = new String[] {"-1", "101"}` [edge: just outside: -1 and 101]:

Expected:

```text
-1: out of range
101: out of range
0 marks, total 0
```

Test 5: `texts = new String[] {"12", "3.5", "40"}`:

Expected:

```text
3.5: not a number
2 marks, total 52
```

Test 6: `texts = new String[] {"99", "99", "abc", "1"}`:

Expected:

```text
abc: not a number
3 marks, total 199
```

Reference solution (the largest run is 42 steps):

```java
public class Main {
    static int read(String text) throws BadMark {
        int n = Integer.parseInt(text);
        if (n < 0 || n > 100) {
            throw new BadMark("out of range");
        }
        return n;
    }

    public static void main(String[] args) {
        String[] texts = {"70", "x", "105", "88"};
        int count = 0;
        int total = 0;
        for (String t : texts) {
            try {
                total = total + read(t);
                count++;
            } catch (NumberFormatException e) {
                System.out.println(t + ": not a number");
            } catch (BadMark e) {
                System.out.println(t + ": " + e.getMessage());
            }
        }
        System.out.println(count + " marks, total " + total);
    }
}

class BadMark extends Exception {
    BadMark(String message) {
        super(message);
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `counts-bad-ones`: line 17: `count++;` removed; line 22: `}` → `} count++;`. Fails tests 1, 4, 5, 6. Why: "Bad texts were counted too: count grew after the whole try. Count inside try, after the mark was read."
- `100-out`: line 4: `n > 100` → `n >= 100`. Fails test 3. Why: "100 was called out of range. A mark goes from 0 to 100, both included."
- `no-low-end`: line 4: `n < 0 ||` removed. Fails test 4. Why: "-1 was taken as a mark. The rule has two ends: below 0 is out of range too."
- `message-lost`: line 30: `super(message);` removed. Fails tests 1, 4. Why: "The line said null: the message never reached Exception. Hand it on with super(message)."

Hint 1: "Write an exception class of your own and a method that reads one text, throwing yours outside 0 to 100. In main, for each text, add the mark and count it in a try, with one catch for not a number and one for yours."

Hint 2 (the worked example): "70, x, 105, 88: 70 is a mark, total 70, count 1. x is not a number: print x: not a number. 105 is a number but over 100: print 105: out of range. 88: total 158, count 2. Print 2 marks, total 158."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `parseInt` throws for a text that is not a number, and a rule of the program throws an exception of its own | w2, p1 |
| a count that grows inside `try`, after the risky call, so it is skipped on a throw | the Fix, p2, the Trace |
| a range with two ends, both included (`n < 0 \|\| n > 100`) | p1, the Trace |
| one catch for each kind, each printing its own line | w2, p1 |
| an exception class of your own with `super(message)` | plain use (Day 137) |
| a whole program with an input array in `main` | plain use (Day 132) |

---
## Stage 10 Writes

These are added to the table of Writes used in `CURRICULUM.md`.

| Days | Writes used |
|---|---|
| 133 to 135 | how many trips have km / hours of 50 or more, a trip of 0 hours left out by a check before the division; the dish whose number (from 1) is given as a text, `bad` for a text that is not a number and `none` for no such dish (two catches); a Pump that prints on, the number of a text, then off in `finally`, and gives the number back, letting the exception go on |
| 136 to 138 | a Disk: the size in box k or an `IOException` `no file k` (`throws`), and the total of the wanted boxes, each miss printed; a Tank with a capacity whose `fill` throws the learner's own checked `Spill` (`spill k`) and then changes nothing; marks from 0 to 100 read from texts, each bad one printed as not a number or out of range (an exception of the learner's own), then the count and the total (`file`) |

## Where this differs from the day list in `CURRICULUM.md`

The titles and ideas of the day list are kept. The Writes avoid every Write of Stages 1 to 9, the plain program of each lesson's own Watch, Predict, Trace and Fix, and the problems later stages plan:

- **Day 133** (throw point, unwinding, crash): how many trips are fast. A reference solution must end normally, so the Write cannot be a crash; it is the way not to crash before `try` exists: check the value first. The check is the Trace (`d[i] != 0`) and the Fix (`boxes > 0 &&` before the division).
- **Day 134** (control jumps; several catches; order): the dish with a number given as a text. Several catches are Watch 3 and `p2`; the Write's two catches are for types that are not parent and child, so it can put them in either order. The order rule (a parent after its children) is Watch 3, `p2` and the concept; the mutant `one-catch` shows what a parent type on top does.
- **Day 135** (`finally` always runs, even past a return): a Pump that switches off in `finally`. A `return` with a `finally` is Watch 3 and `p1`; a `finally` with no catch is Watch 2 and `p2`.
- **Day 136** (`throws`: handle here or pass upward): a Disk, whose `size` passes the exception upward and whose `total` handles it. **`throw` starts here, a day before the day list's Day 137 ("throw and your own exceptions"):** a checked exception needs a method that throws it, and no library call in J10 throws an `IOException` (there are no files), so Day 136 throws built-in types (`IOException`, `IllegalArgumentException`). Day 137 keeps its idea: making exception classes of one's own and throwing them instead of ignoring a value.
- **Day 137** (creating and raising one): a Tank that refuses what does not fit. Day 112's Write kept an Age from 0 to 130 by quietly ignoring other values, and Day 119's Cart held up to 10 Items; the Tank throws its own `Spill`, and its message says by how much. Watch 1 is Day 112's quiet guard, which the lesson replaces.
- **Day 138** (a custom exception in a small program, `file` mode): kept as the day list names it, with marks read from texts. Day 144 plans `count` and `sum` on streams: P11 should not take "the count and the total of the valid marks" as its Write, and Day 147 ("loops as streams") should not rewrite this program as its Write.

One rule of `LESSON_FORMAT.md` is stretched, as in `stage-08.md` and `stage-09.md`:

- **Item 7, "solved in about 5 to 10 lines".** Day 136's solution has 22 lines (two methods and the import), Day 137's 22 (two classes) and Day 138's 32 (a whole program with a method and an exception class). The lines that solve the problem are about 10, 6 and 12; the others are what any method, class or program needs (the import, headers, braces, fields, a constructor, an exception class of five lines). Each lesson shows those shapes first: Day 136's Trace and Fix have a method that throws and a caller that catches, Day 137's `p1` and Fix an exception class, Day 138's Watch 2 the whole program.
