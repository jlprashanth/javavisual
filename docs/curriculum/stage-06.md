# Stage 6: Arrays (Days 83 to 96)

The full specification of the 14 Stage 6 lessons, written by P6 (2026-12-10) for the lesson milestones M31 to M33, which build on M30 (level J6 and the indexed boxes visualizer). It follows "P milestones: the rules" in `MILESTONES.md` and has the form of `docs/curriculum/stage-05.md`: every program, note, answer and text is given in full, so that a lesson file can be written from its entry without new decisions.

**Written ahead of the interpreter.** By the user's decision (2026-12-10), the P milestones run ahead of their stages' build milestones. The interpreter at commit `6200274` implements levels J1 to J4. It can run neither a method other than `main` (J5, M24) nor an array (J6, M30), so P6 could not check these lessons on it. Every expected output here was produced and checked with the JDK only. The comparison with the interpreter, the lesson validator and `QualityBarTest` on real lesson files come in the build milestones: M30 runs the catalog's J6 cases, and M31 to M33 write these lessons as files and run every check on them. A difference found there is a mismatch to be fixed under their rules, and listed in `PROGRESS.md`.

## How the entries were made and checked

Every program in this file was compiled and run with the JDK (OpenJDK 21.0.13.1, Temurin): every Watch, Predict and Trace program, the Fix's code and fixed code with each Fix test, and the Write's reference solution and every mutant with each Write test. That is 593 runs: 88 Watch, Predict and Trace programs, 90 Fix runs, 83 reference runs and 332 mutant runs. `functions`-mode programs were assembled as `INTERPRETER_SPEC.md` section 10.1 does: `public class Main {`, the code, a blank line, `main` with the test's driver lines. Day 96's Write is in `file` mode: each test replaces the initializers of `a` and `k` (`inputOverrides`). Every output in this file is the JDK's, and so is every exception type and message.

**Step counts without the interpreter.** Step counts and step references (note positions, replays, trace rows, `count` answers) need a trace, and no J6 trace exists yet. As in P5, they were counted by a second run of every program with a counter added at each place where `INTERPRETER_SPEC.md` section 4 puts a step:

- `Start` (step 0) and `End`.
- One step per statement, after its effect.
- One `Condition` per check of an `if`, `while` or `for`.
- One step each for a `for` loop's init and its update.
- For an enhanced `for`: a `Condition` (true) and a `Declare` of the loop variable for each element, then a `Condition` (false).
- A `Call` step on the method's declaration line, a `Return` step on the `return` line or on the closing brace of a `void` method, and no step for a statement that is only a call.
- On a crash, a `Throw` step on the line that throws.

The counter was first checked against the catalog. Of the 42 step checks (`steps` and `count`) of the J1a, J2, J5 and J6 cases, 33 match. The other 9 use a style that no program here uses: a `++` inside an expression (TC-A03, A05), an `if` without braces (TC-B03), a one-line `if (...) continue;` or a label (TC-C07, C10 to C13), and TC-C15, a step-limit test. A check run on every program of this file refuses those styles. The counted run printed exactly what the plain run printed in all 593 runs.

These counts follow the specification's rules; the interpreter has not produced them. M31 to M33 check every count and every step reference again on the interpreter's traces.

The script that ran the programs also checked the rules that `stage-05.md` lists:

- **Counts and lengths.**
  - 2 to 4 Watch segments, with 1 to 4 notes of at most 120 characters each.
  - Segment titles of at most 60 characters, Predict prompts of at most 120.
  - Each `why` at most 160 characters; the Fix story and `bugWhy` at most 160.
  - Two hints of at most 240 characters.
  - At most 4 Write prompt lines of at most 50 characters each.
  - 4 to 8 Write tests, with one example and at least two edge tests whose labels have at most 40 characters; 3 to 6 mutants.
- **Step references.** Every note, replay, trace row and `count` question names a step that exists in that program's counted trace.
- **Step limits.**
  - Every Watch, Predict and Trace program stays within 200 steps. The largest is 57, Day 91's Watch 2.
  - Every reference run stays within 2000 steps. The largest is 88, Day 91's test 6.
- **Endings.** One Watch ends with a crash, and says so (`ends`): Day 87's Watch 3. No Predict or Trace program crashes. Each wrong answer differs from the answer.
- **Trace tables.** Each table has 3 to 12 rows. Each column is a variable that exists at every row; the first row is given.
- **The Fix.** The code and the fixed code differ in one or two lines, and the code fails at least one Fix test.
- **Mutants.** Each mutant:
  - changes at most two lines, with `find` occurring once on its line;
  - compiles with `javac`;
  - fails at least one test;
  - never reaches 20,000 steps and never crashes;
  - gives outputs different from every other mutant.
- **Item 7, as `QualityBarTest` checks it.** With numbers and input names blanked, the Write's solution is not the program of any Watch, Predict, Trace or Fix of its lesson, nor another Stage 6 Write. The problems themselves were compared by hand with the table of Writes in `CURRICULUM.md` and with the later stages' day lists (see "Where this differs").
- **Hint 2** has numbers and none of the code marks `; { } System == <= >= ++ -- += -= && || !=`.
- **V35.** No prompt line contains the header of a method of the solution.
- **One `warmupOk` item per lesson.**

Three rules were checked by hand, because no test reads them:

- **Item 11.** Every idea a Write needs is practised in a Predict, the Trace or the Fix of the same lesson before the Write, not in a Watch alone. Each entry ends with the table of these ideas and where each is practised. Every row was checked against the items of its lesson. "Plain use" marks an idea of an earlier lesson used as it was there.
- **No later Write.** No Write is a problem that a later stage plans as its own: palindromes of text and counting letters (Stage 7, Days 101 and 102), two-sum with a map (Day 132), frequencies and the most common value (Day 129), and sorting with `Comparable` (Day 130).
- **No repeated Write.** No Write repeats a Write of Days 1 to 82 (the table in `CURRICULUM.md`).

**Not checked here.** These need the J6 interpreter or the lesson files:

- V10: the interpreter's own checker accepts every program. `javac` accepted them.
- V11 to V13: the interpreter's outcomes and its differential check against the JDK, including the exception messages.
- V21: visualizer lines against the interpreter's loop lines.
- `LessonValidator` and `QualityBarTest` on the files.
- `noTwoLessonsOfTheCourseShareAWarmUpItem`. The warm-ups were checked by hand against the lesson files of Stages 1 to 4 (Days 1 to 56) and against `stage-04.md` and `stage-05.md`.

## Rules for the whole stage

- **Mode.**
  - **Write:** `functions` for Days 83 to 95; `file` for Day 96 (inputs `int[] a`, `int k`).
  - **Fix:** `functions` on every day.
- **Programs.**
  - Every Watch, Predict and Trace program is a whole file (`"frame": "file"`), as in Stage 5. A program that prints an array with `Arrays.toString` or `Arrays.deepToString` starts with `import java.util.Arrays;` and a blank line.
  - `functions`-mode code has no `import` line (section 10.1 adds none), so no Fix code, Write solution or driver uses `Arrays`. Drivers print an array with a loop, one value and a space at a time; the expected outputs leave out the trailing space, as before.
  - Programs are kept short to read on a phone. The 88 Watch, Predict and Trace programs have 6 to 20 lines, and the median is 12. The longest are Day 93's binary searches (20 lines).
- **The ramp of the stage.**
  - Days 83 to 85 are one array at a time: making it, walking it, and the best value in it.
  - Days 86 and 87: what an array variable holds, and searching, with the first crash past the end.
  - Days 88 to 90 use the index itself: a box per value, two pointers moving in, two pointers on sorted data.
  - Days 91 to 93 are ordering: three sorts and the search that sorted data allows.
  - Days 94 and 95 are grids; Day 96 puts `%` and a second array together.
- **The ramp of the Writes** (the learner's weak spots are loops, methods and the blank page). Each Write adds one thing to what the learner types:
  - Day 83: a method that makes an array and fills it in one loop (7 lines).
  - Days 84 and 85: one walk over the array, with a sum or a running best. Day 86: writing into the caller's array. Day 87: a loop that goes down.
  - Day 88: two loops, the second with a loop inside. Day 89: a swap inside a `while`. Day 90: two arrays at once.
  - Days 91 to 93: the sort and search patterns, each with one change from what the lesson showed (counting swaps, inserting into a new array, the first box at or above x).
  - Days 94 and 95: nested loops over a grid. Day 96: a whole program, in `file` mode.
- **No signature in a prompt.** Every prompt names the method and says in words what it is given and what it gives back or prints, as in Stage 5. No prompt shows a parameter type or a return type. "An array of whole numbers" and "a grid of whole numbers" name the parameters' kind in words.
- **Visualizers.**
  - `indexedBoxes` on every program. Pointer variables (`i`, `j`, `lo`, `hi`, `mid`, `at`, `min`, `r`, `c`) are named after the arrays.
  - `stackFrames` on every program with a method besides `main`: every Fix and every `functions`-mode Write, and Day 83 `p2`, Day 86 Watch 3, `p2` and `p3`, and Day 87 Watch 1 and 2, `p1` and `p2`.
  - `iterationTable` where the rounds of a loop matter; `counterGrid` where a loop runs inside another (Days 88, 91, 92, 94, 95).
- **Predict input.**
  - Every answer is one line, so every item is `text`.
  - A question about how many times a line runs is `text` with `ask: count` on that line (Days 89, 91 and 93, each on a `Declare` line).
  - Each lesson has exactly one item with `warmupOk: true`.
- **Length.**
  - About 20 minutes: Days 84 and 85.
  - About 25 minutes: Days 83, 86 to 91, 93 and 94.
  - About 30 minutes: Days 92, 95 and 96.
  - Every lesson has 3 Watch segments and 2 or 3 Predict items.
- **Nothing beyond J6.** No `String` methods (Stage 7), no `ArrayList` (Stage 9), no `long` (no value comes near the `int` limit). Doubles appear only in Day 84, where every printed value is short and the same on every JVM (`4.0`, `2.5`, `2.8`, `-3.5`).

## Notation

The notation of `stage-05.md` is kept, with these additions for arrays:

- **Line numbers of Watch, Predict and Trace programs** are the file's own: line 1 is `public class Main {`, or `import java.util.Arrays;` when the program has it.
- **Fix and Write code** in `functions` mode is the methods alone; their line numbers count that code from 1. Code line N is line N + 1 of the assembled program. The visualizer lines of Fix and Write in this file are already lines of the assembled program; mutant line numbers count the solution's lines from 1. Day 96's Write is in `file` mode: its lines are the file's.
- **"line L, hit H[, event E]"** is a step reference `{ "line": L, "hit": H }`, with `"event": "E"` when it is given. "hit last" is `"hit": "last"`. On a `for` header the steps are the init (`Declare`), the checks (`Condition`) and the updates (`Assign`); on an enhanced `for` header they are the checks and the `Declare` of the loop variable. A note or replay on such a line names its event.
- **Visualizers.**
  - `indexedBoxes(a, b; i, j)` is `{ "type": "indexedBoxes", "vars": ["a", "b"], "pointers": ["i", "j"] }`; `indexedBoxes(a)` has no pointers.
  - `stackFrames`, `iterationTable(line L: x, y)` are as in `stage-05.md`. `counterGrid(L1, L2)` is `{ "type": "counterGrid", "outerLine": L1, "innerLine": L2 }`.
- **Tests.** A `functions` test is named by its `show` text, in backticks, and gives its `driver` lines, the body of `main`. The `show` text writes an array as `{1, 2, 3}` for reading; the driver declares it. A `file` test gives its inputs. Fix and Write tests are numbered in the order they go in the lesson file, and mutants list the tests they fail by these numbers.
- **Outputs.** Blocks show each line on its own line. Trailing spaces are not shown. "Nothing" is an empty output.

## Warm-ups

| Day | Warm-up item | Its idea |
|---|---|---|
| 83 | `java-s02-l04` `p2` | Day 16: the rounds of a loop from 0 in steps of 4 |
| 84 | `java-s06-l01` `p1` | Day 83: a box never written holds 0; `length` against the last box |
| 85 | `java-s06-l02` `p1` | Day 84: the box number against the value in the box |
| 86 | `java-s05-l07` `p1` | Day 69: changing a parameter changes only the copy |
| 87 | `java-s06-l03` `p2` | Day 85: the box of the smallest, kept in at |
| 88 | `java-s02-l08` `p2` | Day 20: a count and a flag in one loop |
| 89 | `java-s06-l04` `p2` | Day 86: a method that changes the caller's array |
| 90 | `java-s06-l05` `p3` | Day 87: a loop down from the last box |
| 91 | `java-s06-l07` `p2` | Day 89: how many swaps reverse seven boxes |
| 92 | `java-s06-l09` `p2` | Day 91: the swaps of a whole bubble sort |
| 93 | `java-s06-l08` `p2` | Day 90: the loop stops at the first pair that differs |
| 94 | `java-s02-l14` `p2` | Day 26: a total over every run of a nested loop |
| 95 | `java-s06-l12` `p2` | Day 94: one column, read from every row |
| 96 | `java-s06-l10` `p2` | Day 92: shifting from the front copies one value over and over |

The three Stage 2 items are marked `warmupOk: true` in their lesson files, and no lesson or spec uses them yet (Stages 3 and 4 use `p1` of `java-s02-l08` and `java-s02-l14`). Day 69's only `warmupOk` item, `p2`, is Day 70's warm-up, so none is left for Day 86. As `LESSON_FORMAT.md` section 4 and the P rules say for that case, Day 69's `p1` (`choice`, review `w2`) is marked `warmupOk: true` as well: M27 writes Day 69 with two marked items, an exception to Stage 5's rule of one (see "Interpreter features", point 6). Each Stage 6 source item is marked `warmupOk: true` in its entry below. Of the Stage 6 items marked, Day 88 `p1`, Day 93 `p2`, Day 95 `p2` and Day 96 `p1` are left for later stages, as are the Stage 5 and Stage 4 items that `stage-05.md` leaves.

## Interpreter features

Level J6 (`INTERPRETER_SPEC.md` section 6) covers what Stage 6 uses:

- `int[]`, `boolean[]` (Day 83) and `int[][]`, with initializers, `{}` (an empty array: Days 87 and 88), `new int[n]`, `new int[r][c]` and `new int[] {...}` (in drivers and Day 96's inputs);
- `length` of an array and of a row (`g[r].length`), rows of different lengths (Day 94);
- index read and write, `count[r]++` and `count[x - 1]++` as statements (Day 88), an index worked out from an expression (`b[(i + k) % n]`);
- the enhanced `for` over `int[]` and over `int[][]` (`for (int[] row : t)` in Day 95's Fix drivers);
- two variables for one array (Day 86), an array passed to a method and changed there, an array given back (Days 83, 92, 94, 95);
- `ArrayIndexOutOfBoundsException`, with the JDK's message, for example "Index 3 out of bounds for length 3";
- `Arrays.toString`, `Arrays.deepToString` (Day 95) and `Arrays.copyOf` (Day 86), only in whole-file programs that import `java.util.Arrays`.

From J1 to J5 it also uses `(double)` before a division (Day 84), `&&` that stops early to guard an index (Days 87, 90, 92), and static methods with parameters and return values.

Points that need the interpreter's milestones to confirm or decide. None is assumed by the entries below beyond what they say:

1. **No `import` in `functions` mode.** Section 10.1 assembles `functions`-mode code without an `import` line, and section 6 says imports are "accepted and ignored". If the interpreter knows `Arrays` without an import, a learner who types `Arrays.toString(a)` in a Fix or Write gets it accepted on the phone though `javac` would refuse it. No program here relies on either behaviour: every `functions`-mode program avoids `Arrays`. M30 or M25 decides whether `functions` mode adds `import java.util.Arrays;` (and the line numbers stay as they are, since the class line is the one above the code), or whether `Arrays` without an import is reported.
2. **The exception message (V13).** Days 83, 85, 87, 88 and 95 have Fix bugs that stop with `ArrayIndexOutOfBoundsException`, and Day 87's Watch 3 ends with it. The JDK's messages are given with each. The interpreter's must match them for V13, which compares messages.
3. **A `return` inside a loop body.** Day 87's `p2` has `return -1;` as the last statement of a `for` body, so the loop's update can never run. `javac` accepts that (an unreachable `for` update is not an error). Two mutants do the same (Day 87's `early-minus-1`, Day 95's `early-true`). M24's flow check must accept it too, and give the trace the JDK's behaviour: the method returns in the first round.
4. **The heap is not shown in Stage 6.** Day 86 is about two variables for one array. `indexedBoxes(a, b)` draws two rows of boxes; section 10 does not say whether two variables that hold the same array are drawn as one row with two names or as two rows that change together. Either teaches the lesson only if the learner can see that they are the same array. M30 decides; the heap graph (section 11) comes in M34b, after this stage.
5. **Pointers on a 2D array.** Section 10 says a 2D array is a grid "with row and column markers". The entries name the pointers in order, row first (`indexedBoxes(g; r, c)`), and Day 95's multiplication names `r, c, k` over three arrays, where k is a column of `a` and a row of `b`. M30 decides how a pointer is matched to rows or columns; this file assumes the first pointer named is the row.
6. **Day 86's warm-up, for M27.** `java-s05-l07` `p1` (Day 69: changing a parameter changes only the copy) is the item whose idea Day 86 builds on. `stage-05.md` marks only Day 69's `p2`, which Day 70 uses. So M27, when it writes Day 69, marks `p1` `warmupOk: true` too, as `LESSON_FORMAT.md` section 4 allows. `stage-05.md` is not changed by P6; this note and `PROGRESS.md` carry the change.

All the visualizers named exist in `VISUALIZERS.md` (sections 4, 5, 8 and 10). `indexedBoxes` does not exist in code yet: M30 builds it.

---

### Day 83 · `java-s06-l01` · Array basics

- **Concept.** `new int[4]` makes an array of 4 boxes, numbered 0 to 3, each holding 0 at first (`false` in a `boolean` array, `null` in a `String` array). `a[2] = 7` writes box 2 and `a[2]` reads it. `a.length` is the number of boxes, so the last box is `a[a.length - 1]`. `{6, 2, 9}` makes an array that holds those values. A method can be given an array and can give one back.
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Arrays.** New: making an array, indexes from 0, `length`, default values, writing the boxes in a loop, an array as a parameter and as a returned value. Known: loops (Stage 2), methods (Stage 5).
- **Warm-up.** `java-s02-l04` item `p2` (Day 16: the rounds of a loop from 0 in steps of 4).

**Watch**

Watch 1 · `w1` · Four boxes, numbered from 0 (8 steps). Viz: indexedBoxes(a).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] a = new int[4];
        System.out.println(Arrays.toString(a));
        a[0] = 5;
        a[3] = 8;
        System.out.println(Arrays.toString(a));
        System.out.println(a.length + " " + a[3]);
    }
}
```

Output:

```text
[0, 0, 0, 0]
[5, 0, 0, 8]
4 8
```

Notes:
- line 5, hit 1: "new int[4] makes 4 boxes, numbered 0 to 3. Each box starts at 0."
- line 7, hit 1: "a[0] = 5 writes 5 into box 0, the first box."
- line 8, hit 1: "Box 3 is the last of the 4 boxes, because the numbers start at 0."
- line 10, hit 1: "a.length is 4, the number of boxes. a[3] reads box 3: 8."

Watch 2 · `w2` · One change: boxes of boolean (8 steps). Viz: indexedBoxes(seen).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        boolean[] seen = new boolean[4];
        System.out.println(Arrays.toString(seen));
        seen[0] = true;
        seen[3] = true;
        System.out.println(Arrays.toString(seen));
        System.out.println(seen.length + " " + seen[3]);
    }
}
```

Output:

```text
[false, false, false, false]
[true, false, false, true]
4 true
```

Notes:
- line 5, hit 1: "A boolean box starts as false. A double box starts as 0.0, and a String box as null."
- line 10, hit 1: "Still 4 boxes: only the type of the boxes changed."

Watch 3 · `w3` · Filling the boxes in a loop (22 steps). Viz: indexedBoxes(sq; i), iterationTable(line 6: i).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] sq = new int[5];
        for (int i = 0; i < sq.length; i++) {
            sq[i] = i * i;
        }
        System.out.println(Arrays.toString(sq));
        System.out.println(sq[sq.length - 1]);
    }
}
```

Output:

```text
[0, 1, 4, 9, 16]
16
```

Notes:
- line 6, hit 1: "i starts at 0, the first box, and goes up while it is below sq.length, 5."
- line 7, hit 3: "i is 2, so box 2 gets 2 x 2 = 4: the box number comes from i."
- line 6, hit last, event Condition: "i is 5, and 5 < 5 is false: there is no box 5, so the loop stops."
- line 10, hit 1: "The last box is sq.length - 1, box 4. It holds 16."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 6 steps. Viz: indexedBoxes(a). Practises: default values, writing and reading a box, `length` against the last index.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = new int[5];
        a[1] = 4;
        a[2] = a[1] + 3;
        System.out.println(a[2] + " " + a[3] + " " + a.length);
    }
}
```

Answer: `7 0 5`.

Wrong answer 1: `3 0 5`. Why: "Box 1 got 4 on the line before, so a[1] + 3 is 4 + 3 = 7." Replay line 5, hit 1.

Wrong answer 2: `7 0 4`. Why: "a.length is the number of boxes, 5. The last box is number 4." Replay line 6, hit 1.

Wrong answer 3: `7 null 5`. Why: "Box 3 was never written. An int box starts at 0, not null." Replay line 6, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 9 steps. Viz: stackFrames, indexedBoxes(a). Practises: an array given to a method; the last box is `a.length - 1` for any length.

```java
public class Main {
    static int last(int[] a) {
        return a[a.length - 1];
    }

    public static void main(String[] args) {
        int[] x = {6, 2, 9};
        int[] y = {4};
        System.out.println(last(x) + last(y));
    }
}
```

Answer: `13`.

Wrong answer 1: `10`. Why: "a.length - 1 is the last box. For x it is box 2, which holds 9. y has one box, box 0, with 4. 9 + 4 = 13." Replay line 3, hit 1.

Wrong answer 2: `94`. Why: "last gives back whole numbers, so + adds them: 9 + 4 = 13." Replay line 9, hit 1.

`p3` · "What does this print?" Asks the output; input `text`, review `w3`; 24 steps. Viz: indexedBoxes(a; i). Practises: a box filled from a rule of its index, with `%` to start again.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = new int[6];
        for (int i = 0; i < a.length; i++) {
            a[i] = i % 4;
        }
        System.out.println(a[3] + " " + a[5]);
    }
}
```

Answer: `3 1`.

Wrong answer 1: `3 5`. Why: "Box 5 got 5 % 4, the remainder of 5 divided by 4: 1." Replay line 5, hit 6.

Wrong answer 2: `2 0`. Why: "Box 3 is where i was 3, so it holds 3 % 4 = 3. Box numbers start at 0." Replay line 5, hit 4.

**Trace table**

`t1` · "One row each time line 7 runs. Write i and v right after it runs." Rows: each time line 7 runs (`line`) (4 rows, 23 steps). Columns: `i`, `v`. Given: the first row. Viz: indexedBoxes(c; i).

```java
public class Main {
    public static void main(String[] args) {
        int[] c = new int[4];
        int v = 10;
        for (int i = 0; i < c.length; i++) {
            c[i] = v;
            v = v - 3;
        }
        System.out.println(c[0] + " " + c[3]);
    }
}
```

| i | v |
|---|---|
| `0` | `7` |
| `1` | `4` |
| `2` | `1` |
| `3` | `-2` |

Column why: `i`: "i is the box number. It goes 0, 1, 2, 3: one round for each box." `v`: "v goes down by 3 each round, after it is written into box i."

**Planted bug (Fix)**

Story: "squares(n) should give back an array of the n squares 1, 4, 9 ... up to n x n. It stops with an error." Viz: stackFrames, indexedBoxes(a; i).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int[] squares(int n) {
    int[] a = new int[n];
    for (int i = 1; i <= n; i++) {
        a[i] = i * i;
    }
    return a;
}
```

Fixed: line 4 (`a[i] = i * i;`) becomes `a[i - 1] = i * i;`.

The fixed code:

```java
static int[] squares(int n) {
    int[] a = new int[n];
    for (int i = 1; i <= n; i++) {
        a[i - 1] = i * i;
    }
    return a;
}
```

bugWhy: "An array of n has boxes 0 to n - 1. Box n does not exist, so a[n] stopped the run. Square i goes in box i - 1."

Tests:
Fix test 1: `squares(3)`. Driver:

```java
int[] s = squares(3);
for (int i = 0; i < s.length; i++) {
    System.out.print(s[i] + " ");
}
```

Expected: `1 4 9`.
The planted bug stops with `ArrayIndexOutOfBoundsException` ("Index 3 out of bounds for length 3").

Fix test 2: `squares(1)` [edge: n is 1]. Driver:

```java
int[] s = squares(1);
for (int i = 0; i < s.length; i++) {
    System.out.print(s[i] + " ");
}
```

Expected: `1`.
The planted bug stops with `ArrayIndexOutOfBoundsException` ("Index 1 out of bounds for length 1").

Fix test 3: `squares(0)` [edge: n is 0]. Driver:

```java
int[] s = squares(0);
for (int i = 0; i < s.length; i++) {
    System.out.print(s[i] + " ");
}
```

Expected: nothing.
The planted bug passes this test.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(a; i), iterationTable(line 4: i).

Prompt (one line each, at most 50 characters):

```text
Write a method named cycle. It is given two
whole numbers n and k, and gives back a new array
of n boxes that count 0, 1, ... up to k - 1 and
start again at 0: 0 1 2 0 1 2 0 for n 7, k 3.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `cycle(7, 3)` [example]. Driver:

```java
int[] c = cycle(7, 3);
for (int i = 0; i < c.length; i++) {
    System.out.print(c[i] + " ");
}
```

Expected: `0 1 2 0 1 2 0`.

Test 2: `cycle(3, 5)` [edge: n is below k]. Driver:

```java
int[] c = cycle(3, 5);
for (int i = 0; i < c.length; i++) {
    System.out.print(c[i] + " ");
}
```

Expected: `0 1 2`.

Test 3: `cycle(0, 3)` [edge: n is 0: no boxes]. Driver:

```java
int[] c = cycle(0, 3);
for (int i = 0; i < c.length; i++) {
    System.out.print(c[i] + " ");
}
```

Expected: nothing.

Test 4: `cycle(4, 1)` [edge: k is 1]. Driver:

```java
int[] c = cycle(4, 1);
for (int i = 0; i < c.length; i++) {
    System.out.print(c[i] + " ");
}
```

Expected: `0 0 0 0`.

Test 5: `cycle(6, 2)`. Driver:

```java
int[] c = cycle(6, 2);
for (int i = 0; i < c.length; i++) {
    System.out.print(c[i] + " ");
}
```

Expected: `0 1 0 1 0 1`.

Test 6: `cycle(5, 5)`. Driver:

```java
int[] c = cycle(5, 5);
for (int i = 0; i < c.length; i++) {
    System.out.print(c[i] + " ");
}
```

Expected: `0 1 2 3 4`.

Reference solution (the largest run is 52 steps):

```java
static int[] cycle(int n, int k) {
    int[] a = new int[n];
    for (int i = 0; i < n; i++) {
        a[i] = i % k;
    }
    return a;
}
```

Mutants (line numbers count the solution's lines from 1):

- `starts-at-1`: line 4: `i % k` → `i % k + 1`. Fails tests 1, 2, 4, 5, 6. Why: "Each box is one too big: 1 2 3 1 2 3 1. The count starts at 0."
- `divides`: line 4: `i % k` → `i / k`. Fails tests 1, 2, 4, 5, 6. Why: "0 0 0 1 1 1 2: i / k counts the whole rounds. The remainder of i divided by k goes 0 to k - 1."
- `one-short`: line 3: `i < n` → `i < n - 1`. Fails tests 2, 5, 6. Why: "The last box keeps its 0: the loop stops one box early. The boxes are 0 to n - 1."
- `mod-n`: line 4: `i % k` → `i % n`. Fails tests 1, 4, 5. Why: "The boxes count 0, 1, 2 ... up to n - 1 and never start again. Start again after k - 1."

Hint 1: "Make an array of n boxes. In a loop over the boxes, put the remainder of i divided by k in box i. Then give the array back."

Hint 2 (the worked example): "n is 7, k is 3. Box 0 gets 0 % 3 = 0, box 1 gets 1, box 2 gets 2, box 3 gets 3 % 3 = 0, box 4 gets 1, box 5 gets 2, box 6 gets 0. Give back 0 1 2 0 1 2 0."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a new array of n boxes, made inside a method, filled in a loop and given back | the Fix (`squares`); its header shows an array as the return type |
| the boxes are 0 to n - 1: start at 0, stop before n | p1, p3, the Fix |
| each box's value from a rule of its index, with % to start again | p3 (`i % 4`); `%` to go round is Day 4's |
| a loop that fills one box per round | p3, the Trace |

---

### Day 84 · `java-s06-l02` · Walking an array

- **Concept.** A loop over the indexes, `for (int i = 0; i < a.length; i++)`, visits every box once: `a[i]` is the value, `i` only its number. The for-each loop, `for (int x : a)`, gives the values one by one, without an index; x is a copy, so changing x does not change the array. A sum starts at 0 and adds each value; the average divides the sum by `a.length`, made a `double` first.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Arrays.** New: a loop over every box, for-each, the sum of an array, `(double)` before dividing by `a.length`. Known: making and filling arrays (Day 83), the cast `(double)` (Day 4), `int / int` drops the fraction (Day 3).
- **Warm-up.** `java-s06-l01` item `p1` (Day 83: a box never written holds 0; `length` against the last box).

**Watch**

Watch 1 · `w1` · Adding up every box (19 steps). Viz: indexedBoxes(pts; i), iterationTable(line 5: i, sum).

```java
public class Main {
    public static void main(String[] args) {
        int[] pts = {4, 7, 2, 5};
        int sum = 0;
        for (int i = 0; i < pts.length; i++) {
            sum = sum + pts[i];
        }
        System.out.println(sum);
    }
}
```

Output:

```text
18
```

Notes:
- line 6, hit 1: "i is 0, so pts[i] is the value in box 0: sum = 0 + 4 = 4."
- line 6, hit 4: "i is 3, the last box: sum = 13 + 5 = 18."
- line 5, hit last, event Condition: "i is 4, which is pts.length: every box was read once."

Watch 2 · `w2` · One change: for-each (18 steps). Viz: indexedBoxes(pts), iterationTable(line 5: x, sum).

```java
public class Main {
    public static void main(String[] args) {
        int[] pts = {4, 7, 2, 5};
        int sum = 0;
        for (int x : pts) {
            sum = sum + x;
        }
        System.out.println(sum);
    }
}
```

Output:

```text
18
```

Notes:
- line 5, hit 1, event Declare: "x takes the value of each box in turn, from box 0 on. First x is 4."
- line 6, hit 2: "No index here: x is 7, the value in box 1."
- line 5, hit last, event Condition: "No box is left, so the loop ends. The sum is 18 again."

Watch 3 · `w3` · for-each gives copies (26 steps). Viz: indexedBoxes(a; i).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] a = {4, 7, 2};
        for (int x : a) {
            x = x * 2;
        }
        System.out.println(Arrays.toString(a));
        for (int i = 0; i < a.length; i++) {
            a[i] = a[i] * 2;
        }
        System.out.println(Arrays.toString(a));
    }
}
```

Output:

```text
[4, 7, 2]
[8, 14, 4]
```

Notes:
- line 7, hit 1: "x is a copy of the value in box 0. Doubling x does not touch the box."
- line 9, hit 1: "The array is unchanged: 4, 7, 2."
- line 11, hit 1: "a[i] = ... writes into box i itself."
- line 13, hit 1: "To change the boxes, use the index loop: 8, 14, 4."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 16 steps. Viz: indexedBoxes(a; i), iterationTable(line 5: i, s). Practises: the box number `i` against the value `a[i]`; a loop that stops at `a.length`.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {3, 8, 6};
        int s = 0;
        for (int i = 0; i < a.length; i++) {
            s = s + i;
        }
        System.out.println(s);
    }
}
```

Answer: `3`.

Wrong answer 1: `17`. Why: "s adds i, the box number: 0 + 1 + 2 = 3. The value in box i is a[i]." Replay line 6, hit 3.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`; 16 steps. Viz: indexedBoxes(a). Practises: a sum by for-each; a whole number divided by a whole number drops the fraction, even when it is stored in a `double`.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {4, 1, 4};
        int sum = 0;
        for (int x : a) {
            sum = sum + x;
        }
        double half = sum / 2;
        System.out.println(half);
    }
}
```

Answer: `4.0`.

Wrong answer 1: `4.5`. Why: "sum / 2 divides two whole numbers: 9 / 2 = 4. The fraction is gone before half gets it." Replay line 8, hit 1.

Wrong answer 2: `4`. Why: "half is a double, so it holds 4.0 and prints as 4.0." Replay line 8, hit 1.

**Trace table**

`t1` · "One row each time line 7 runs. Write x and sum right after it runs." Rows: each time line 7 runs (`line`) (4 rows, 21 steps). Columns: `x`, `sum`. Given: the first row. Viz: indexedBoxes(t).

```java
public class Main {
    public static void main(String[] args) {
        int[] t = {5, -2, 9, 0};
        int sum = 0;
        for (int x : t) {
            sum = sum + x;
            System.out.print(sum + " ");
        }
    }
}
```

| x | sum |
|---|---|
| `5` | `5` |
| `-2` | `3` |
| `9` | `12` |
| `0` | `12` |

Column why: `x`: "x is the value of the next box: 5, then -2, 9 and 0." `sum`: "sum adds x each round: 5 + -2 = 3."

**Planted bug (Fix)**

Story: "sumAbove(a, limit) should give back the sum of the values above limit: 15 for 4, 9, 2, 6 and limit 5. It gives back 4." Viz: stackFrames, indexedBoxes(a; i).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int sumAbove(int[] a, int limit) {
    int sum = 0;
    for (int i = 0; i < a.length; i++) {
        if (a[i] > limit) {
            sum = sum + i;
        }
    }
    return sum;
}
```

Fixed: line 5 (`sum = sum + i;`) becomes `sum = sum + a[i];`.

The fixed code:

```java
static int sumAbove(int[] a, int limit) {
    int sum = 0;
    for (int i = 0; i < a.length; i++) {
        if (a[i] > limit) {
            sum = sum + a[i];
        }
    }
    return sum;
}
```

bugWhy: "i is the box number, not the value in it. The test used a[i], but the sum added i: add a[i]."

Tests:
Fix test 1: `sumAbove({4, 9, 2, 6}, 5)`. Driver:

```java
int[] a = {4, 9, 2, 6};
System.out.println(sumAbove(a, 5));
```

Expected: `15`.
The planted bug prints `4`.

Fix test 2: `sumAbove({1, 2}, 5)` [edge: nothing above the limit]. Driver:

```java
int[] a = {1, 2};
System.out.println(sumAbove(a, 5));
```

Expected: `0`.
The planted bug passes this test.

Fix test 3: `sumAbove({7, 8, 9}, 0)`. Driver:

```java
int[] a = {7, 8, 9};
System.out.println(sumAbove(a, 0));
```

Expected: `24`.
The planted bug prints `3`.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(a), iterationTable(line 4: x, sum).

Prompt (one line each, at most 50 characters):

```text
Write a method named stats. It is given an array
of whole numbers (at least one). It prints their
sum and their average on one line, the average
with its fraction: 10 2.5 for 1, 2, 3 and 4.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `stats({1, 2, 3, 4})` [example]. Driver:

```java
int[] a = {1, 2, 3, 4};
stats(a);
```

Expected: `10 2.5`.

Test 2: `stats({7})` [edge: one value]. Driver:

```java
int[] a = {7};
stats(a);
```

Expected: `7 7.0`.

Test 3: `stats({-3, 3})` [edge: the sum is 0]. Driver:

```java
int[] a = {-3, 3};
stats(a);
```

Expected: `0 0.0`.

Test 4: `stats({4, 6, 9, 1})`. Driver:

```java
int[] a = {4, 6, 9, 1};
stats(a);
```

Expected: `20 5.0`.

Test 5: `stats({3, 1, 4, 1, 5})`. Driver:

```java
int[] a = {3, 1, 4, 1, 5};
stats(a);
```

Expected: `14 2.8`.

Test 6: `stats({-5, -2})` [edge: values below 0]. Driver:

```java
int[] a = {-5, -2};
stats(a);
```

Expected: `-7 -3.5`.

Reference solution (the largest run is 24 steps):

```java
static void stats(int[] a) {
    int sum = 0;
    for (int x : a) {
        sum = sum + x;
    }
    double avg = (double) sum / a.length;
    System.out.println(sum + " " + avg);
}
```

Mutants (line numbers count the solution's lines from 1):

- `int-division`: line 6: `(double) sum` → `sum`. Fails tests 1, 5, 6. Why: "The average lost its fraction: 10 / 4 is 2 for two whole numbers. Make the sum a double before dividing."
- `one-less`: line 6: `a.length` → `(a.length - 1)`. Fails tests 1, 2, 4, 5, 6. Why: "The average divides by one too few. There are a.length values; a.length - 1 is the number of the last box."
- `last-only`: line 4: `sum + x` → `x`. Fails tests 1, 3, 4, 5, 6. Why: "Only the last value is kept, because each round replaces the sum. Add each value to the sum."
- `first-twice`: line 2: `int sum = 0` → `int sum = a[0]`. Fails tests 1, 2, 3, 4, 5, 6. Why: "The first value is counted twice: the loop adds it as well. The sum starts at 0."

Hint 1: "Add every value to a sum that starts at 0. Then divide the sum, made a double, by the number of values, and print the sum and the average."

Hint 2 (the worked example): "The values are 1, 2, 3, 4. The sum goes 1, 3, 6, 10. There are 4 values, and 10.0 / 4 = 2.5. Print 10 2.5."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a loop that visits every value of the array | p1, the Trace, the Fix |
| a sum that starts at 0 and adds each value | the Trace, the Fix |
| the number of values is a.length | p1 (the loop stops at `a.length`); Day 83's `p1` |
| a whole number divided by a whole number drops the fraction; `(double)` first keeps it | p2 |
| two values printed on one line | plain use (Stage 1) |

---

### Day 85 · `java-s06-l03` · Largest and smallest

- **Concept.** To find the largest value, keep the largest seen so far in a variable. It starts as the first value, `a[0]`, not 0, because every value might be below 0. Each later value that is larger replaces it. `<` finds the smallest the same way. To know where the best value is, keep its index too and change both together; `>` keeps the first of two equal values, `>=` the last.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Arrays.** New: a running best that starts at `a[0]`, keeping its index, `>` against `>=` for equal values. Known: walking an array (Day 84), the largest of three (Day 9).
- **Warm-up.** `java-s06-l02` item `p1` (Day 84: the box number against the value in the box).

**Watch**

Watch 1 · `w1` · The largest so far (17 steps). Viz: indexedBoxes(a; i), iterationTable(line 5: i, best).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {3, 9, 2, 7};
        int best = a[0];
        for (int i = 1; i < a.length; i++) {
            if (a[i] > best) {
                best = a[i];
            }
        }
        System.out.println(best);
    }
}
```

Output:

```text
9
```

Notes:
- line 4, hit 1: "best starts as the first value, 3: the largest seen so far."
- line 7, hit 1: "9 > 3, so best becomes 9."
- line 6, hit 2: "2 > 9 is false: best stays 9."
- line 6, hit 3: "7 > 9 is false too. After the last box, best is the largest: 9."

Watch 2 · `w2` · One change: < keeps the smallest (17 steps). Viz: indexedBoxes(a; i), iterationTable(line 5: i, best).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {3, 9, 2, 7};
        int best = a[0];
        for (int i = 1; i < a.length; i++) {
            if (a[i] < best) {
                best = a[i];
            }
        }
        System.out.println(best);
    }
}
```

Output:

```text
2
```

Notes:
- line 6, hit 1: "9 < 3 is false: with < only a smaller value replaces best."
- line 7, hit 1: "2 < 3, so best becomes 2, the smallest so far."

Watch 3 · `w3` · Where the largest is (19 steps). Viz: indexedBoxes(a; i, at).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {3, 9, 2, 9};
        int best = a[0];
        int at = 0;
        for (int i = 1; i < a.length; i++) {
            if (a[i] > best) {
                best = a[i];
                at = i;
            }
        }
        System.out.println(best + " at " + at);
    }
}
```

Output:

```text
9 at 1
```

Notes:
- line 5, hit 1: "at keeps the box of best. best is a[0], so at starts at 0."
- line 9, hit 1: "best and at change together: 9 is in box 1."
- line 7, hit 3: "9 > 9 is false, so the first 9 stays: at is still 1."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 15 steps. Viz: indexedBoxes(t). Practises: the start of a running largest: 0 is wrong when every value is below 0.

```java
public class Main {
    public static void main(String[] args) {
        int[] t = {-5, -2, -8};
        int best = 0;
        for (int x : t) {
            if (x > best) {
                best = x;
            }
        }
        System.out.println(best);
    }
}
```

Answer: `0`.

Wrong answer 1: `-2`. Why: "No value is above 0, so best never moves from its start, 0. Start best at the first value instead." Replay line 6, hit 2.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 18 steps. Viz: indexedBoxes(a; i, at). Practises: keeping only the index of the smallest, `a[at]`; `<=` moves to the last of two equal values.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {4, 1, 4, 1};
        int at = 0;
        for (int i = 1; i < a.length; i++) {
            if (a[i] <= a[at]) {
                at = i;
            }
        }
        System.out.println(at);
    }
}
```

Answer: `3`.

Wrong answer 1: `1`. Why: "<= also moves at when the value equals the smallest so far: 1 <= 1, so at becomes 3." Replay line 7, hit 2.

Wrong answer 2: `0`. Why: "a[1] is 1, and 1 <= 4, so at moves to box 1 in the first round." Replay line 7, hit 1.

**Trace table**

`t1` · "One row each time line 11 runs. Write i, min and at right after it runs." Rows: each time line 11 runs (`line`) (4 rows, 27 steps). Columns: `i`, `min`, `at`. Given: the first row. Viz: indexedBoxes(a; i, at).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {6, 8, 3, 5, 1};
        int min = a[0];
        int at = 0;
        for (int i = 1; i < a.length; i++) {
            if (a[i] < min) {
                min = a[i];
                at = i;
            }
            System.out.print(min + " ");
        }
    }
}
```

| i | min | at |
|---|---|---|
| `1` | `6` | `0` |
| `2` | `3` | `2` |
| `3` | `3` | `2` |
| `4` | `1` | `4` |

Column why: `i`: "i starts at 1: box 0 is already in min." `min`: "min changes only when a[i] is smaller: 8 is not, 3 is." `at`: "at is the box of min, so it changes when min does."

**Planted bug (Fix)**

Story: "whereMax(a) should give back the box of the largest value: 1 for 2, 5, 1. It stops with an error." Viz: stackFrames, indexedBoxes(a; i, at).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int whereMax(int[] a) {
    int at = 0;
    for (int i = 1; i < a.length; i++) {
        if (a[i] > a[at]) {
            at = a[i];
        }
    }
    return at;
}
```

Fixed: line 5 (`at = a[i];`) becomes `at = i;`.

The fixed code:

```java
static int whereMax(int[] a) {
    int at = 0;
    for (int i = 1; i < a.length; i++) {
        if (a[i] > a[at]) {
            at = i;
        }
    }
    return at;
}
```

bugWhy: "at = a[i] kept the value, not its box, and a[at] then read a box that is not there. at keeps the box: at = i."

Tests:
Fix test 1: `whereMax({2, 5, 1})`. Driver:

```java
int[] a = {2, 5, 1};
System.out.println(whereMax(a));
```

Expected: `1`.
The planted bug stops with `ArrayIndexOutOfBoundsException` ("Index 5 out of bounds for length 3").

Fix test 2: `whereMax({1, 2, 0})`. Driver:

```java
int[] a = {1, 2, 0};
System.out.println(whereMax(a));
```

Expected: `1`.
The planted bug prints `2`.

Fix test 3: `whereMax({7})` [edge: one value]. Driver:

```java
int[] a = {7};
System.out.println(whereMax(a));
```

Expected: `0`.
The planted bug passes this test.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(a), iterationTable(line 5: x, max, min).

Prompt (one line each, at most 50 characters):

```text
Write a method named spread. It is given an
array of whole numbers (at least one) and gives
back the largest value minus the smallest:
7 for 3, 9, 2 and 5.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `spread({3, 9, 2, 5})` [example]. Driver:

```java
int[] a = {3, 9, 2, 5};
System.out.println(spread(a));
```

Expected: `7`.

Test 2: `spread({4})` [edge: one value]. Driver:

```java
int[] a = {4};
System.out.println(spread(a));
```

Expected: `0`.

Test 3: `spread({-6, -1, -9})` [edge: every value below 0]. Driver:

```java
int[] a = {-6, -1, -9};
System.out.println(spread(a));
```

Expected: `8`.

Test 4: `spread({5, 5, 5})` [edge: all the same]. Driver:

```java
int[] a = {5, 5, 5};
System.out.println(spread(a));
```

Expected: `0`.

Test 5: `spread({1, 2, 3, 10})`. Driver:

```java
int[] a = {1, 2, 3, 10};
System.out.println(spread(a));
```

Expected: `9`.

Test 6: `spread({10, 8, 3, 2})`. Driver:

```java
int[] a = {10, 8, 3, 2};
System.out.println(spread(a));
```

Expected: `8`.

Reference solution (the largest run is 28 steps):

```java
static int spread(int[] a) {
    int max = a[0];
    int min = a[0];
    for (int x : a) {
        if (x > max) {
            max = x;
        }
        if (x < min) {
            min = x;
        }
    }
    return max - min;
}
```

Mutants (line numbers count the solution's lines from 1):

- `max-starts-at-0`: line 2: `int max = a[0]` → `int max = 0`. Fails test 3. Why: "With every value below 0 the largest stays 0. Start the largest at the first value."
- `min-starts-at-0`: line 3: `int min = a[0]` → `int min = 0`. Fails tests 1, 2, 4, 5, 6. Why: "With every value above 0 the smallest stays 0. Start the smallest at the first value."
- `swapped`: line 12: `max - min` → `min - max`. Fails tests 1, 3, 5, 6. Why: "The answer is below 0: it is the smallest minus the largest. Take the largest minus the smallest."
- `min-uses-greater`: line 8: `x < min` → `x > min`. Fails tests 1, 3, 5, 6. Why: "The smallest follows the larger values, so the answer is often 0. The smallest changes when x is smaller."

Hint 1: "Keep the largest and the smallest seen so far, both starting at the first value. Check every value against both, then give back largest minus smallest."

Hint 2 (the worked example): "The values are 3, 9, 2, 5. Both start at 3. 9 is larger: the largest is 9. 2 is smaller: the smallest is 2. 5 changes neither. 9 - 2 = 7, so give back 7."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a running largest that starts at the first value, not 0 | p1, the Fix |
| a running smallest with < | the Trace |
| two values kept in one loop, each changed by its own test | the Trace (min and at change in one loop); two tests in one loop is Day 20's |
| the answer worked out after the loop and given back | plain use (Day 65) |

---

### Day 86 · `java-s06-l04` · Arrays are references

- **Concept.** An array variable holds an arrow to the array, not the boxes. `int[] b = a;` copies the arrow: a and b are two names for one array, and a change made through b is seen through a. `Arrays.copyOf(a, a.length)` makes a second array. A method given an array gets a copy of the arrow, so it can change the caller's boxes; pointing the parameter at a new array does not change the caller's variable.
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Arrays.** New: two names for one array, a real copy with `Arrays.copyOf`, a method that changes the caller's array, a parameter pointed at a new array. Known: a parameter is a copy (Day 69), walking with the index loop (Day 84).
- **Warm-up.** `java-s05-l07` item `p1` (Day 69: changing a parameter changes only the copy).

**Watch**

Watch 1 · `w1` · Two names, one array (6 steps). Viz: indexedBoxes(a, b).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] a = {1, 2, 3};
        int[] b = a;
        b[0] = 99;
        System.out.println(Arrays.toString(a));
    }
}
```

Output:

```text
[99, 2, 3]
```

Notes:
- line 6, hit 1: "b = a copies the arrow, not the boxes: a and b are two names for one array."
- line 7, hit 1: "b[0] = 99 changes that one array."
- line 8, hit 1: "So a shows the 99 too: [99, 2, 3]."

Watch 2 · `w2` · One change: a real copy (6 steps). Viz: indexedBoxes(a, b).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] a = {1, 2, 3};
        int[] b = Arrays.copyOf(a, a.length);
        b[0] = 99;
        System.out.println(Arrays.toString(a));
    }
}
```

Output:

```text
[1, 2, 3]
```

Notes:
- line 6, hit 1: "Arrays.copyOf makes a new array with the same values: now there are two arrays."
- line 8, hit 1: "b[0] = 99 changed only the copy. a is still [1, 2, 3]."

Watch 3 · `w3` · An array passed to a method (9 steps). Viz: stackFrames, indexedBoxes(box, b).

```java
public class Main {
    static void bump(int x, int[] box) {
        x = x + 1;
        box[0] = box[0] + 1;
    }

    public static void main(String[] args) {
        int n = 5;
        int[] b = {5};
        bump(n, b);
        System.out.println(n + " " + b[0]);
    }
}
```

Output:

```text
5 6
```

Notes:
- line 2, hit 1: "x gets a copy of 5. box gets a copy of the arrow, so it points at main's array."
- line 3, hit 1: "x changes, but x is bump's own copy. n in main is still 5."
- line 4, hit 1: "box[0] = 6 writes into main's array: there is only one."
- line 11, hit 1: "n is 5 and b[0] is 6: the method changed the array, not the int."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 7 steps. Viz: indexedBoxes(p, q). Practises: two names for one array: a change through either name is seen through both.

```java
public class Main {
    public static void main(String[] args) {
        int[] p = {4, 5};
        int[] q = p;
        q[1] = q[0] + 10;
        p[0] = 0;
        System.out.println(q[0] + " " + p[1]);
    }
}
```

Answer: `0 14`.

Wrong answer 1: `4 5`. Why: "q = p makes one array with two names. q[1] = 14 and p[0] = 0 both change it." Replay line 5, hit 1.

Wrong answer 2: `4 14`. Why: "p[0] = 0 changes the same array, so q[0] is 0 as well." Replay line 6, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 8 steps. Viz: stackFrames, indexedBoxes(a, v). Practises: a method that changes the caller's array through its parameter.

```java
public class Main {
    static void zeroFirst(int[] a) {
        a[0] = 0;
    }

    public static void main(String[] args) {
        int[] v = {7, 3, 9};
        zeroFirst(v);
        int sum = v[0] + v[1] + v[2];
        System.out.println(sum);
    }
}
```

Answer: `12`.

Wrong answer 1: `19`. Why: "a points at v's array, so a[0] = 0 changes v[0]: 0 + 3 + 9 = 12." Replay line 3, hit 1.

`p3` · "What does this print?" Asks the output; input `text`, review `w3`; 8 steps. Viz: stackFrames, indexedBoxes(a, v). Practises: a parameter pointed at a new array no longer reaches the caller's array.

```java
public class Main {
    static void reset(int[] a) {
        a = new int[3];
        a[0] = 5;
    }

    public static void main(String[] args) {
        int[] v = {1, 2, 3};
        reset(v);
        System.out.println(v[0]);
    }
}
```

Answer: `1`.

Wrong answer 1: `5`. Why: "a = new int[3] points a at a new array, and a[0] = 5 changes that one. main's v still points at the old array." Replay line 3, hit 1.

Wrong answer 2: `0`. Why: "v was not replaced: only a, reset's copy of the arrow, points at the new array." Replay line 10, hit 1.

**Trace table**

`t1` · "One row each time line 8 runs. Write i and total right after it runs." Rows: each time line 8 runs (`line`) (4 rows, 24 steps). Columns: `i`, `total`. Given: the first row. Viz: indexedBoxes(a, b; i).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {2, 4, 6, 8};
        int[] b = a;
        int total = 0;
        for (int i = 0; i < a.length; i++) {
            b[i] = b[i] / 2;
            total = total + a[i];
        }
        System.out.println(total);
    }
}
```

| i | total |
|---|---|
| `0` | `1` |
| `1` | `3` |
| `2` | `6` |
| `3` | `10` |

Column why: `i`: "i goes over the boxes, 0 to 3." `total`: "b[i] was just halved, and a is the same array: a[i] is the halved value."

**Planted bug (Fix)**

Story: "addAll(a, k) should add k to every value of the array it is given: 5, 8 with k 2 become 7, 10. The array stays as it was." Viz: stackFrames, indexedBoxes(a).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static void addAll(int[] a, int k) {
    for (int x : a) {
        x = x + k;
    }
}
```

Fixed: lines 2 and 3 (`for (int x : a) {` and `x = x + k;`) become `for (int i = 0; i < a.length; i++) {` and `a[i] = a[i] + k;`.

The fixed code:

```java
static void addAll(int[] a, int k) {
    for (int i = 0; i < a.length; i++) {
        a[i] = a[i] + k;
    }
}
```

bugWhy: "x was a copy of each value, so adding to x changed nothing in the array. Write into the boxes by index: a[i] = a[i] + k."

Tests:
Fix test 1: `addAll({5, 8}, 2)`. Driver:

```java
int[] a = {5, 8};
addAll(a, 2);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `7 10`.
The planted bug prints `5 8`.

Fix test 2: `addAll({0}, 0)` [edge: adding 0]. Driver:

```java
int[] a = {0};
addAll(a, 0);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `0`.
The planted bug passes this test.

Fix test 3: `addAll({1, 2, 3}, -1)`. Driver:

```java
int[] a = {1, 2, 3};
addAll(a, -1);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `0 1 2`.
The planted bug prints `1 2 3`.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(a; i), iterationTable(line 4: i, count).

Prompt (one line each, at most 50 characters):

```text
Write a method named cap. It is given an array
of whole numbers and a limit. It changes each
value above the limit to the limit, in that same
array, and gives back how many it changed.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `cap({5, 12, 7, 20}, 10)` [example]. Driver:

```java
int[] a = {5, 12, 7, 20};
int c = cap(a, 10);
System.out.print(c + ": ");
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `2: 5 10 7 10`.

Test 2: `cap({1, 2}, 5)` [edge: nothing above the limit]. Driver:

```java
int[] a = {1, 2};
int c = cap(a, 5);
System.out.print(c + ": ");
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `0: 1 2`.

Test 3: `cap({10, 10}, 10)` [edge: values equal to the limit]. Driver:

```java
int[] a = {10, 10};
int c = cap(a, 10);
System.out.print(c + ": ");
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `0: 10 10`.

Test 4: `cap({9, 4}, 0)`. Driver:

```java
int[] a = {9, 4};
int c = cap(a, 0);
System.out.print(c + ": ");
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `2: 0 0`.

Test 5: `cap({-3, 8, -1}, -2)`. Driver:

```java
int[] a = {-3, 8, -1};
int c = cap(a, -2);
System.out.print(c + ": ");
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `2: -3 -2 -2`.

Test 6: `cap({30}, 7)` [edge: one value]. Driver:

```java
int[] a = {30};
int c = cap(a, 7);
System.out.print(c + ": ");
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `1: 7`.

Reference solution (the largest run is 39 steps):

```java
static int cap(int[] a, int limit) {
    int count = 0;
    for (int i = 0; i < a.length; i++) {
        if (a[i] > limit) {
            a[i] = limit;
            count++;
        }
    }
    return count;
}
```

Mutants (line numbers count the solution's lines from 1):

- `at-least`: line 4: `a[i] > limit` → `a[i] >= limit`. Fails test 3. Why: "A value equal to the limit is counted as changed, but 10 is not above 10. Change only the values above the limit."
- `wrong-way`: line 5: `a[i] = limit` → `limit = a[i]`. Fails tests 1, 4, 5, 6. Why: "The array did not change: limit = a[i] changes the limit. The box gets the limit, so a[i] goes on the left."
- `below`: line 4: `a[i] > limit` → `a[i] < limit`. Fails tests 1, 2, 4, 5, 6. Why: "The small values were changed, not the large ones. Change the values above the limit."
- `no-count`: line 6: `count++;` → nothing (the text is removed). Fails tests 1, 4, 5, 6. Why: "The array is right, but the count is always 0: add one for each value you change."

Hint 1: "Go over the boxes by their index. When a box holds more than the limit, write the limit into it and count it. Give back the count."

Hint 2 (the worked example): "The values are 5, 12, 7, 20 and the limit is 10. 5 stays. 12 is above 10: it becomes 10, count 1. 7 stays. 20 becomes 10, count 2. The array is now 5 10 7 10. Give back 2."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a method that changes the caller's array | p2, the Fix |
| writing into a box needs the index loop: for-each gives copies | the Fix |
| change a box only when it is above the limit, and count each change | plain use: a test and a count in one loop (Day 20) |
| give back a count while the array is changed as well | plain use: a returned value (Day 65), next to p2's change |

---

### Day 87 · `java-s06-l05` · Linear search

- **Concept.** Linear search looks at the boxes one by one from box 0. At the first box that holds the value, `return i` gives back its number and ends the method. Only after the loop has looked at every box does the method give back -1, which means "not there". A loop that reads `a[i]` when i is `a.length` has gone past the end: Java stops the program with ArrayIndexOutOfBoundsException.
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Arrays.** New: giving back a box number or -1, `return` inside the loop, going past the end and its exception, a loop that goes down from the last box. Known: walking an array (Day 84), `return` ends the method (Day 65), `&&` (Day 7).
- **Warm-up.** `java-s06-l03` item `p2` (Day 85: the box of the smallest, kept in at).

**Watch**

Watch 1 · `w1` · Search from box 0 (15 steps). Viz: stackFrames, indexedBoxes(a; i).

```java
public class Main {
    static int find(int[] a, int x) {
        for (int i = 0; i < a.length; i++) {
            if (a[i] == x) {
                return i;
            }
        }
        return -1;
    }

    public static void main(String[] args) {
        int[] a = {4, 8, 15, 16};
        System.out.println(find(a, 15));
    }
}
```

Output:

```text
2
```

Notes:
- line 4, hit 1: "Box 0 holds 4, not 15: go on to the next box."
- line 5, hit 1: "Box 2 holds 15. return 2 gives back the box number and ends find at once."

Watch 2 · `w2` · One change: a value that is not there (20 steps). Viz: stackFrames, indexedBoxes(a; i).

```java
public class Main {
    static int find(int[] a, int x) {
        for (int i = 0; i < a.length; i++) {
            if (a[i] == x) {
                return i;
            }
        }
        return -1;
    }

    public static void main(String[] args) {
        int[] a = {4, 8, 15, 16};
        System.out.println(find(a, 23));
    }
}
```

Output:

```text
-1
```

Notes:
- line 4, hit 4: "Box 3 holds 16, not 23, and no box is left after it."
- line 3, hit last, event Condition: "i is 4, which is a.length: every box was checked."
- line 8, hit 1: "Only now, after the loop, does find give back -1: not there."

Watch 3 · `w3` · Going past the end (11 steps). Viz: indexedBoxes(a; i). Ends with `ArrayIndexOutOfBoundsException`: "Index 3 out of bounds for length 3" (`ends: "crash:ArrayIndexOutOfBoundsException"`).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {4, 8, 15};
        int i = 0;
        while (a[i] != 23) {
            i++;
        }
        System.out.println(i);
    }
}
```

Output:

Nothing.

Notes:
- line 5, hit 3, event Condition: "Box 2 holds 15, not 23, so i becomes 3."
- line 5, hit 1, event Throw: "a[3] does not exist: the boxes are 0 to 2. Java stops the run with this exception."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 12 steps. Viz: stackFrames, indexedBoxes(a; i). Practises: `return i` gives back the first box that matches and ends the search.

```java
public class Main {
    static int find(int[] a, int x) {
        for (int i = 0; i < a.length; i++) {
            if (a[i] == x) {
                return i;
            }
        }
        return -1;
    }

    public static void main(String[] args) {
        int[] a = {3, 7, 2, 7};
        System.out.println(find(a, 7));
    }
}
```

Answer: `1`.

Wrong answer 1: `3`. Why: "return ends find at the first 7, in box 1. The loop never gets to box 3." Replay line 5, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`; 9 steps. Viz: stackFrames, indexedBoxes(a; i). Practises: -1 only after the loop: a `return -1` inside the loop gives up after the first box.

```java
public class Main {
    static int find(int[] a, int x) {
        for (int i = 0; i < a.length; i++) {
            if (a[i] == x) {
                return i;
            }
            return -1;
        }
        return -1;
    }

    public static void main(String[] args) {
        int[] a = {3, 8, 5};
        System.out.println(find(a, 5));
    }
}
```

Answer: `-1`.

Wrong answer 1: `2`. Why: "In the first round box 0 holds 3, not 5, so return -1 ends find. Boxes 1 and 2 are never checked." Replay line 7, hit 1.

`p3` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 13 steps. Viz: indexedBoxes(a; i). Practises: a loop from the last box, `a.length - 1`, down; `i > 0` leaves out box 0.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {6, 1, 9};
        int sum = 0;
        for (int i = a.length - 1; i > 0; i--) {
            sum = sum + a[i];
        }
        System.out.println(sum);
    }
}
```

Answer: `10`.

Wrong answer 1: `16`. Why: "i > 0 stops before box 0: only boxes 2 and 1 are added, 9 + 1. Box 0 needs i >= 0." Replay line 5, hit last, event Condition.

**Trace table**

`t1` · "One row each time line 10 runs. Write i and found right after it runs." Rows: each time line 10 runs (`line`) (3 rows, 17 steps). Columns: `i`, `found`. Given: the first row. Viz: indexedBoxes(a; i).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {9, 4, 12, 7};
        int i = 0;
        int found = -1;
        while (i < a.length && found == -1) {
            if (a[i] > 10) {
                found = i;
            }
            i++;
        }
        System.out.println(found);
    }
}
```

| i | found |
|---|---|
| `1` | `-1` |
| `2` | `-1` |
| `3` | `2` |

Column why: `i`: "i moves on by one after each box is checked." `found`: "found stays -1 until a box holds more than 10: box 2, with 12."

**Planted bug (Fix)**

Story: "find(a, x) should give back the box that holds x, or -1 if none does. Looking for a value that is not there stops with an error." Viz: stackFrames, indexedBoxes(a; i).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int find(int[] a, int x) {
    for (int i = 0; i <= a.length; i++) {
        if (a[i] == x) {
            return i;
        }
    }
    return -1;
}
```

Fixed: line 2 (`i <= a.length`) becomes `i < a.length`.

The fixed code:

```java
static int find(int[] a, int x) {
    for (int i = 0; i < a.length; i++) {
        if (a[i] == x) {
            return i;
        }
    }
    return -1;
}
```

bugWhy: "i <= a.length let i reach a.length, and that box does not exist. The last box is a.length - 1: go on while i < a.length."

Tests:
Fix test 1: `find({4, 8, 15}, 8)`. Driver:

```java
int[] a = {4, 8, 15};
System.out.println(find(a, 8));
```

Expected: `1`.
The planted bug passes this test.

Fix test 2: `find({4, 8, 15}, 5)` [edge: not there]. Driver:

```java
int[] a = {4, 8, 15};
System.out.println(find(a, 5));
```

Expected: `-1`.
The planted bug stops with `ArrayIndexOutOfBoundsException` ("Index 3 out of bounds for length 3").

Fix test 3: `find({}, 5)` [edge: no boxes]. Driver:

```java
int[] a = {};
System.out.println(find(a, 5));
```

Expected: `-1`.
The planted bug stops with `ArrayIndexOutOfBoundsException` ("Index 0 out of bounds for length 0").

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(a; i).

Prompt (one line each, at most 50 characters):

```text
Write a method named lastIndex. It is given an
array of whole numbers and a value x. It gives
back the box of the last x, or -1 if no box
holds x: 3 for 7, 2, 9, 7 and x = 7.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `lastIndex({7, 2, 9, 7}, 7)` [example]. Driver:

```java
int[] a = {7, 2, 9, 7};
System.out.println(lastIndex(a, 7));
```

Expected: `3`.

Test 2: `lastIndex({7, 2, 9}, 7)` [edge: only in box 0]. Driver:

```java
int[] a = {7, 2, 9};
System.out.println(lastIndex(a, 7));
```

Expected: `0`.

Test 3: `lastIndex({1, 2, 3}, 5)` [edge: not there]. Driver:

```java
int[] a = {1, 2, 3};
System.out.println(lastIndex(a, 5));
```

Expected: `-1`.

Test 4: `lastIndex({}, 4)` [edge: no boxes]. Driver:

```java
int[] a = {};
System.out.println(lastIndex(a, 4));
```

Expected: `-1`.

Test 5: `lastIndex({4, 4, 4}, 4)`. Driver:

```java
int[] a = {4, 4, 4};
System.out.println(lastIndex(a, 4));
```

Expected: `2`.

Test 6: `lastIndex({5, 8, 5, 1}, 5)`. Driver:

```java
int[] a = {5, 8, 5, 1};
System.out.println(lastIndex(a, 5));
```

Expected: `2`.

Reference solution (the largest run is 17 steps):

```java
static int lastIndex(int[] a, int x) {
    for (int i = a.length - 1; i >= 0; i--) {
        if (a[i] == x) {
            return i;
        }
    }
    return -1;
}
```

Mutants (line numbers count the solution's lines from 1):

- `skips-box-0`: line 2: `i >= 0` → `i > 0`. Fails test 2. Why: "A value only in box 0 is not found: the loop stops before box 0. Go down to box 0 as well."
- `forward`: line 2: `int i = a.length - 1; i >= 0; i--` → `int i = 0; i < a.length; i++`. Fails tests 1, 5, 6. Why: "It gives back the first x, not the last. Start at the last box and go down: the first match is then the last x."
- `early-minus-1`: line 5: `}` → `} return -1;`. Fails tests 2, 6. Why: "It gives up after the last box: -1 inside the loop ends the search. Give back -1 only after the loop."
- `value`: line 4: `return i;` → `return a[i];`. Fails tests 1, 2, 5, 6. Why: "It gives back the value, x itself, not the box it is in. Give back i."

Hint 1: "Look at the boxes from the last one down to box 0. At the first box that holds x, give back its number. After the loop, give back -1."

Hint 2 (the worked example): "The boxes are 7, 2, 9, 7 and x is 7. Start at the last box, box 3: it holds 7, so give back 3 at once. If no box held 7, the loop would end after box 0 and the answer would be -1."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a loop from the last box, a.length - 1, down to box 0 | p3 |
| i >= 0, so box 0 is checked too | p3 |
| give back i at the first match; return ends the method | p1 |
| -1 only after the loop | p2, the Trace (found starts at -1) |
| stay inside the boxes | the Fix |

---

### Day 88 · `java-s06-l06` · Counting with an array

- **Concept.** When the values are small whole numbers, an array can count them, with one box per value. `count[v]++` adds one to the box for v. The array needs a box for the largest value: values 0 to 5 need `new int[6]`. Values that start at 1 can use box v - 1, or one more box with box 0 unused. A loop over the boxes then reads every count.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Arrays.** New: an array of counts, `count[v]++`, the size of the count array, box `v - 1` for values that start at 1. Known: walking an array (Day 84), counting in a loop (Day 20), a row of stars (Stage 3).
- **Warm-up.** `java-s02-l08` item `p2` (Day 20: a count and a flag in one loop).

**Watch**

Watch 1 · `w1` · One box per value (21 steps). Viz: indexedBoxes(rolls, count).

```java
public class Main {
    public static void main(String[] args) {
        int[] rolls = {2, 0, 2, 1, 2};
        int[] count = new int[3];
        for (int r : rolls) {
            count[r]++;
        }
        System.out.println(count[0] + " " + count[1] + " " + count[2]);
    }
}
```

Output:

```text
1 1 3
```

Notes:
- line 4, hit 1: "count has one box for each value 0, 1 and 2. All start at 0."
- line 6, hit 1: "r is 2, so count[2]++ adds one to the box for 2."
- line 6, hit 3: "r is 2 again: the box for 2 now holds 2."
- line 8, hit 1: "Box v holds how many times v came up: three 2s."

Watch 2 · `w2` · One change: values from 1 (21 steps). Viz: indexedBoxes(rolls, count).

```java
public class Main {
    public static void main(String[] args) {
        int[] rolls = {3, 1, 3, 2, 3};
        int[] count = new int[3];
        for (int r : rolls) {
            count[r - 1]++;
        }
        System.out.println(count[0] + " " + count[1] + " " + count[2]);
    }
}
```

Output:

```text
1 1 3
```

Notes:
- line 6, hit 1: "r is 3, but the boxes are 0 to 2. The value 3 goes in box 3 - 1 = 2."
- line 8, hit 1: "Box 0 counts the 1s, box 1 the 2s, box 2 the 3s."

Watch 3 · `w3` · Reading the counts in a loop (31 steps). Viz: indexedBoxes(count; v).

```java
public class Main {
    public static void main(String[] args) {
        int[] rolls = {2, 0, 2, 1, 2};
        int[] count = new int[3];
        for (int r : rolls) {
            count[r]++;
        }
        for (int v = 0; v < count.length; v++) {
            System.out.println(v + ": " + count[v]);
        }
    }
}
```

Output:

```text
0: 1
1: 1
2: 3
```

Notes:
- line 8, hit 1: "A second loop goes over the boxes: v is a value, count[v] its count."
- line 9, hit 3: "The value 2 came up 3 times."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 21 steps. Viz: indexedBoxes(days, c). Practises: `c[d]++` counts each value in its own box.

```java
public class Main {
    public static void main(String[] args) {
        int[] c = new int[4];
        int[] days = {3, 1, 3, 0, 3};
        for (int d : days) {
            c[d]++;
        }
        System.out.println(c[3] + " " + c[2]);
    }
}
```

Answer: `3 0`.

Wrong answer 1: `0 3`. Why: "c[3] counts the value 3, which comes up three times. c[2] counts the 2s: there are none." Replay line 6, hit 5.

Wrong answer 2: `3 1`. Why: "No value is 2, so box 2 is still 0." Replay line 6, hit 5.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`; 18 steps. Viz: indexedBoxes(marks, c). Practises: values from 1 in boxes from 0: box `m - 1`.

```java
public class Main {
    public static void main(String[] args) {
        int[] marks = {4, 5, 4, 1};
        int[] c = new int[5];
        for (int m : marks) {
            c[m - 1]++;
        }
        System.out.println(c[3] + " " + c[4]);
    }
}
```

Answer: `2 1`.

Wrong answer 1: `0 2`. Why: "Mark 4 goes in box 4 - 1 = 3, and mark 5 in box 4. Box 3 counts the two 4s." Replay line 6, hit 1.

Wrong answer 2: `1 2`. Why: "Two marks are 4 and one is 5. c[3] counts the 4s: 2." Replay line 6, hit 3.

**Trace table**

`t1` · "One row each time line 8 runs. Write d and now right after it runs." Rows: each time line 8 runs (`line`) (5 rows, 30 steps). Columns: `d`, `now`. Given: the first row. Viz: indexedBoxes(days, c).

```java
public class Main {
    public static void main(String[] args) {
        int[] days = {1, 3, 1, 1, 0};
        int[] c = new int[4];
        for (int d : days) {
            c[d]++;
            int now = c[d];
            System.out.print(now + " ");
        }
    }
}
```

| d | now |
|---|---|
| `1` | `1` |
| `3` | `1` |
| `1` | `2` |
| `1` | `3` |
| `0` | `1` |

Column why: `d`: "d is the next value of days." `now`: "now is the count of d so far: the third 1 makes it 3."

**Planted bug (Fix)**

Story: "votes(v) should print how many votes each of the people 1, 2 and 3 got: 2 1 1 for 1, 3, 1, 2. It stops with an error." Viz: stackFrames, indexedBoxes(v, count).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static void votes(int[] v) {
    int[] count = new int[3];
    for (int x : v) {
        count[x]++;
    }
    for (int i = 0; i < count.length; i++) {
        System.out.print(count[i] + " ");
    }
    System.out.println();
}
```

Fixed: line 4 (`count[x]++;`) becomes `count[x - 1]++;`.

The fixed code:

```java
static void votes(int[] v) {
    int[] count = new int[3];
    for (int x : v) {
        count[x - 1]++;
    }
    for (int i = 0; i < count.length; i++) {
        System.out.print(count[i] + " ");
    }
    System.out.println();
}
```

bugWhy: "The votes are 1 to 3, but the boxes are 0 to 2, so count[3] does not exist. Vote x goes in box x - 1."

Tests:
Fix test 1: `votes({1, 3, 1, 2})`. Driver:

```java
int[] v = {1, 3, 1, 2};
votes(v);
```

Expected: `2 1 1`.
The planted bug stops with `ArrayIndexOutOfBoundsException` ("Index 3 out of bounds for length 3").

Fix test 2: `votes({2, 2})`. Driver:

```java
int[] v = {2, 2};
votes(v);
```

Expected: `0 2 0`.
The planted bug prints `0 0 2`.

Fix test 3: `votes({})` [edge: no votes]. Driver:

```java
int[] v = {};
votes(v);
```

Expected: `0 0 0`.
The planted bug passes this test.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(marks, count), counterGrid(7, 9).

Prompt (one line each, at most 50 characters):

```text
Write a method named chart. It is given an array
of marks from 1 to 5. It prints 5 lines: line m
shows m, a colon, a space, then one * for each
time m is in the array. See the example.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `chart({4, 2, 4, 5})` [example]. Driver:

```java
int[] m = {4, 2, 4, 5};
chart(m);
```

Expected:

```text
1:
2: *
3:
4: **
5: *
```

Test 2: `chart({})` [edge: no marks]. Driver:

```java
int[] m = {};
chart(m);
```

Expected:

```text
1:
2:
3:
4:
5:
```

Test 3: `chart({1, 1, 1})` [edge: one mark, three times]. Driver:

```java
int[] m = {1, 1, 1};
chart(m);
```

Expected:

```text
1: ***
2:
3:
4:
5:
```

Test 4: `chart({5})` [edge: only a 5]. Driver:

```java
int[] m = {5};
chart(m);
```

Expected:

```text
1:
2:
3:
4:
5: *
```

Test 5: `chart({3, 1, 2, 3, 5, 3})`. Driver:

```java
int[] m = {3, 1, 2, 3, 5, 3};
chart(m);
```

Expected:

```text
1: *
2: *
3: ***
4:
5: *
```

Reference solution (the largest run is 75 steps):

```java
static void chart(int[] marks) {
    int[] count = new int[6];
    for (int x : marks) {
        count[x]++;
    }
    for (int m = 1; m <= 5; m++) {
        System.out.print(m + ": ");
        for (int s = 0; s < count[m]; s++) {
            System.out.print("*");
        }
        System.out.println();
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `stars-for-m`: line 8: `s < count[m]` → `s < m`. Fails tests 1, 2, 3, 4, 5. Why: "Line m has m stars, whatever the marks are. The number of stars is the count of m."
- `no-line-break`: line 11: `System.out.println();` → nothing (the text is removed). Fails tests 1, 2, 3, 4, 5. Why: "Everything is on one line. End each line after its stars."
- `box-shift`: line 4: `count[x]++` → `count[x - 1]++`. Fails tests 1, 3, 4, 5. Why: "Each line shows the stars of the mark above it. With box 0 unused, mark x goes in box x."
- `one-short`: line 6: `m <= 5` → `m < 5`. Fails tests 1, 2, 3, 4, 5. Why: "Line 5 is missing: the marks go up to and including 5."

Hint 1: "First count each mark in an array with a box per mark. Then, for m from 1 to 5, print m and a colon, as many stars as the count of m, and end the line."

Hint 2 (the worked example): "The marks are 4, 2, 4, 5. The counts: 1 none, 2 once, 3 none, 4 twice, 5 once. So the lines are 1: then 2: * then 3: then 4: ** then 5: *."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a box per mark, and count[x]++ for each mark | p1, the Trace |
| a box for the largest mark: 6 boxes with box 0 unused, or box x - 1 | p2, the Fix |
| a second loop that reads each count | the Fix (its print loop) |
| a row of as many stars as a count, then the line break | plain use: a row of stars from a number (Day 33) and the line break after the row (Day 25) |

---

### Day 89 · `java-s06-l07` · Reversing in place

- **Concept.** Swapping two boxes needs a third variable: `int t = a[i];`, then `a[i] = a[j];`, then `a[j] = t;`. Without t, the first write loses a value. To reverse an array in place, lo starts at box 0 and hi at the last box; swap them, then move lo up and hi down. Stop when they meet (`lo < hi` is false), or the pairs are swapped back.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Arrays.** New: swapping two boxes with a third variable, two pointers that move towards each other, stopping where they meet. Known: a method that changes the caller's array (Day 86), swapping two variables (Day 21).
- **Warm-up.** `java-s06-l04` item `p2` (Day 86: a method that changes the caller's array).

**Watch**

Watch 1 · `w1` · Swapping two boxes (7 steps). Viz: indexedBoxes(a).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {4, 9};
        int t = a[0];
        a[0] = a[1];
        a[1] = t;
        System.out.println(a[0] + " " + a[1]);
    }
}
```

Output:

```text
9 4
```

Notes:
- line 4, hit 1: "t keeps 4, the value of box 0, before box 0 is written."
- line 5, hit 1: "Box 0 gets 9. The 4 is gone from the array, but t still has it."
- line 6, hit 1: "Box 1 gets t, the old box 0: the two values have swapped."

Watch 2 · `w2` · One change: no third variable (6 steps). Viz: indexedBoxes(a).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {4, 9};
        a[0] = a[1];
        a[1] = a[0];
        System.out.println(a[0] + " " + a[1]);
    }
}
```

Output:

```text
9 9
```

Notes:
- line 4, hit 1: "Box 0 gets 9, and the 4 is lost: nothing kept it."
- line 5, hit 1: "Box 1 gets box 0, which is already 9. Both boxes hold 9."

Watch 3 · `w3` · Reversing with lo and hi (19 steps). Viz: indexedBoxes(a; lo, hi).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] a = {1, 2, 3, 4, 5};
        int lo = 0;
        int hi = a.length - 1;
        while (lo < hi) {
            int t = a[lo];
            a[lo] = a[hi];
            a[hi] = t;
            lo++;
            hi--;
        }
        System.out.println(Arrays.toString(a));
    }
}
```

Output:

```text
[5, 4, 3, 2, 1]
```

Notes:
- line 7, hit 1: "lo is the first box and hi the last."
- line 9, hit 1: "lo is 0 and hi is 4: boxes 0 and 4 swap."
- line 8, hit 3, event Condition: "lo and hi meet at box 2. 2 < 2 is false: the middle box stays where it is."
- line 15, hit 1: "Two swaps reversed the five boxes."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w3`; 30 steps. Viz: indexedBoxes(a; i, j). Practises: stopping at the middle: going on swaps every pair back.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {1, 2, 3, 4};
        for (int i = 0; i < a.length; i++) {
            int j = a.length - 1 - i;
            int t = a[i];
            a[i] = a[j];
            a[j] = t;
        }
        System.out.println(a[0] + " " + a[3]);
    }
}
```

Answer: `1 4`.

Wrong answer 1: `4 1`. Why: "The loop goes past the middle: i = 2 and i = 3 swap the same pairs back. Stop where the two meet." Replay line 8, hit 3.

`p2` · "How many times does line 7 run?" Asks how many `Declare` steps there are on line 7 (`ask`: `count`, `line` 7, `event` `Declare`); input `text`, review `w3`, `warmupOk: true`; 24 steps. Viz: indexedBoxes(a; lo, hi). Practises: lo and hi move in one box each; `lo < hi` stops them where they meet.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {1, 2, 3, 4, 5, 6, 7};
        int lo = 0;
        int hi = a.length - 1;
        while (lo < hi) {
            int t = a[lo];
            a[lo] = a[hi];
            a[hi] = t;
            lo++;
            hi--;
        }
    }
}
```

Answer: `3`.

Wrong answer 1: `4`. Why: "After 3 swaps lo and hi are both 3, the middle box. 3 < 3 is false: the middle needs no partner." Replay line 6, hit last, event Condition.

Wrong answer 2: `7`. Why: "Each swap puts two boxes in place, one at each end: 3 swaps for 6 boxes, and the middle stays." Replay line 7, hit 3.

**Trace table**

`t1` · "One row each time line 11 runs. Write lo, hi and t right after it runs." Rows: each time line 11 runs (`line`) (3 rows, 24 steps). Columns: `lo`, `hi`, `t`. Given: the first row. Viz: indexedBoxes(a; lo, hi).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {10, 20, 30, 40, 50, 60};
        int lo = 0;
        int hi = a.length - 1;
        while (lo < hi) {
            int t = a[lo];
            a[lo] = a[hi];
            a[hi] = t;
            lo++;
            hi--;
        }
    }
}
```

| lo | hi | t |
|---|---|---|
| `1` | `4` | `10` |
| `2` | `3` | `20` |
| `3` | `2` | `30` |

Column why: `lo`: "lo moves up one box after each swap." `hi`: "hi moves down one box after each swap." `t`: "t holds the value box lo had before the swap."

**Planted bug (Fix)**

Story: "swapEnds(a) should swap the first and last values: 1, 2, 3 becomes 3, 2, 1. It gives 3, 2, 3." Viz: stackFrames, indexedBoxes(a; last).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static void swapEnds(int[] a) {
    int last = a.length - 1;
    a[0] = a[last];
    a[last] = a[0];
}
```

Fixed: a line `int t = a[0];` is added after line 2, and line 4 (`a[last] = a[0];`) becomes `a[last] = t;`.

The fixed code:

```java
static void swapEnds(int[] a) {
    int last = a.length - 1;
    int t = a[0];
    a[0] = a[last];
    a[last] = t;
}
```

bugWhy: "Box 0 was written first, so its old value was lost before the last box could get it. Keep it in t first."

Tests:
Fix test 1: `swapEnds({1, 2, 3})`. Driver:

```java
int[] a = {1, 2, 3};
swapEnds(a);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `3 2 1`.
The planted bug prints `3 2 3`.

Fix test 2: `swapEnds({7})` [edge: one value]. Driver:

```java
int[] a = {7};
swapEnds(a);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `7`.
The planted bug passes this test.

Fix test 3: `swapEnds({4, 9})`. Driver:

```java
int[] a = {4, 9};
swapEnds(a);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `9 4`.
The planted bug prints `9 9`.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(a; lo, hi).

Prompt (one line each, at most 50 characters):

```text
Write a method named reversePart. It is given an
array and two box numbers, from and to, with
from <= to. It reverses the boxes from to to in
that array and leaves the other boxes as they are.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `reversePart({1, 2, 3, 4, 5, 6}, 1, 4)` [example]. Driver:

```java
int[] a = {1, 2, 3, 4, 5, 6};
reversePart(a, 1, 4);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `1 5 4 3 2 6`.

Test 2: `reversePart({1, 2, 3, 4, 5, 6}, 0, 5)` [edge: the whole array]. Driver:

```java
int[] a = {1, 2, 3, 4, 5, 6};
reversePart(a, 0, 5);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `6 5 4 3 2 1`.

Test 3: `reversePart({1, 2, 3, 4, 5, 6}, 2, 2)` [edge: one box]. Driver:

```java
int[] a = {1, 2, 3, 4, 5, 6};
reversePart(a, 2, 2);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `1 2 3 4 5 6`.

Test 4: `reversePart({1, 2, 3, 4, 5, 6}, 0, 1)` [edge: the first two boxes]. Driver:

```java
int[] a = {1, 2, 3, 4, 5, 6};
reversePart(a, 0, 1);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `2 1 3 4 5 6`.

Test 5: `reversePart({9, 8, 7, 6, 5}, 1, 3)`. Driver:

```java
int[] a = {9, 8, 7, 6, 5};
reversePart(a, 1, 3);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `9 6 7 8 5`.

Test 6: `reversePart({3, 1, 4, 1, 5}, 3, 4)`. Driver:

```java
int[] a = {3, 1, 4, 1, 5};
reversePart(a, 3, 4);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `3 1 4 5 1`.

Reference solution (the largest run is 45 steps):

```java
static void reversePart(int[] a, int from, int to) {
    int lo = from;
    int hi = to;
    while (lo < hi) {
        int t = a[lo];
        a[lo] = a[hi];
        a[hi] = t;
        lo++;
        hi--;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `whole-array-end`: line 3: `int hi = to;` → `int hi = a.length - 1;`. Fails tests 1, 3, 4, 5. Why: "The boxes after to moved too: hi started at the last box. Start hi at to."
- `starts-at-0`: line 2: `int lo = from;` → `int lo = 0;`. Fails tests 1, 3, 5, 6. Why: "The boxes before from moved too: lo started at box 0. Start lo at from."
- `hi-stays`: line 9: `hi--;` → nothing (the text is removed). Fails tests 1, 2, 5. Why: "Every box was swapped with box to, so the values went round instead of reversing. Move hi down after each swap."
- `lost-value`: line 7: `a[hi] = t;` → `a[hi] = a[lo];`. Fails tests 1, 2, 4, 5, 6. Why: "Box hi got back the value it already had, so a value was lost. Box hi gets t, the old value of box lo."

Hint 1: "Start lo at from and hi at to. While lo is below hi, swap boxes lo and hi with a third variable, then move lo up and hi down."

Hint 2 (the worked example): "The array is 1 2 3 4 5 6, from is 1 and to is 4. Swap boxes 1 and 4: 1 5 3 4 2 6. Swap boxes 2 and 3: 1 5 4 3 2 6. Now lo is 3 and hi is 2, so stop."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| swap two boxes with a third variable | the Trace, the Fix |
| lo and hi move towards each other, one box each | p2, the Trace |
| stop when they meet, or pairs are swapped back | p1, p2 |
| lo and hi start at the given box numbers, not at the ends | plain use: a parameter as the starting value of a variable (Stage 5) |
| the method changes the caller's array | plain use (Day 86), the Fix |

---

### Day 90 · `java-s06-l08` · Two pointers on sorted data

- **Concept.** On an array sorted from small to large, two pointers can start at the two ends. To find two values with a given sum: if `a[lo] + a[hi]` is too small, a[lo] is too small for every partner left, so lo moves up; if it is too big, hi moves down. Each step rules out one box, and the search ends when they meet. Comparing `a[lo]` with `a[hi]` while both move in checks whether the array reads the same from both ends.
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Arrays.** New: moving one of two pointers by a comparison, sorted order as what makes that safe, a pointer in each of two arrays. Known: two pointers moving in (Day 89), `&&` to stay inside the boxes (Day 87).
- **Warm-up.** `java-s06-l05` item `p3` (Day 87: a loop down from the last box).

**Watch**

Watch 1 · `w1` · A pair with the sum 10 (21 steps). Viz: indexedBoxes(a; lo, hi).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {1, 3, 4, 6, 8, 11};
        int target = 10;
        int lo = 0;
        int hi = a.length - 1;
        while (lo < hi && a[lo] + a[hi] != target) {
            if (a[lo] + a[hi] < target) {
                lo++;
            } else {
                hi--;
            }
        }
        if (lo < hi) {
            System.out.println(a[lo] + " + " + a[hi]);
        } else {
            System.out.println("none");
        }
    }
}
```

Output:

```text
4 + 6
```

Notes:
- line 8, hit 1: "1 + 11 = 12 is too big. 11 is too big for any partner, so hi moves down."
- line 8, hit 2: "1 + 8 = 9 is too small. 1 is too small for any partner left, so lo moves up."
- line 7, hit last, event Condition: "4 + 6 = 10: found. Each step ruled out one box."

Watch 2 · `w2` · One change: no pair adds up to 13 (24 steps). Viz: indexedBoxes(a; lo, hi).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {1, 3, 4, 6, 8, 11};
        int target = 13;
        int lo = 0;
        int hi = a.length - 1;
        while (lo < hi && a[lo] + a[hi] != target) {
            if (a[lo] + a[hi] < target) {
                lo++;
            } else {
                hi--;
            }
        }
        if (lo < hi) {
            System.out.println(a[lo] + " + " + a[hi]);
        } else {
            System.out.println("none");
        }
    }
}
```

Output:

```text
none
```

Notes:
- line 8, hit 2: "3 + 11 = 14 is too big, so hi moves down."
- line 7, hit last, event Condition: "lo and hi meet at box 3. No two boxes add up to 13."

Watch 3 · `w3` · Does it read the same from both ends? (16 steps). Viz: indexedBoxes(a; lo, hi).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {2, 7, 5, 7, 2};
        int lo = 0;
        int hi = a.length - 1;
        boolean same = true;
        while (lo < hi && same) {
            if (a[lo] != a[hi]) {
                same = false;
            }
            lo++;
            hi--;
        }
        System.out.println(same);
    }
}
```

Output:

```text
true
```

Notes:
- line 8, hit 1: "Box 0 and the last box both hold 2: the ends match."
- line 7, hit last, event Condition: "lo and hi meet at the middle: every pair matched, so it reads the same both ways."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 10 steps. Viz: indexedBoxes(a; lo, hi). Practises: which pointer moves: too big moves hi down, too small moves lo up.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {2, 5, 6, 9, 12};
        int lo = 0;
        int hi = a.length - 1;
        while (a[lo] + a[hi] != 11) {
            if (a[lo] + a[hi] < 11) {
                lo++;
            } else {
                hi--;
            }
        }
        System.out.println(lo + " " + hi);
    }
}
```

Answer: `0 3`.

Wrong answer 1: `1 4`. Why: "2 + 12 = 14 is too big, so hi moves down, not lo. Then 2 + 9 = 11." Replay line 10, hit 1.

Wrong answer 2: `2 9`. Why: "This prints lo and hi, the box numbers, not the values in them." Replay line 6, hit last, event Condition.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 13 steps. Viz: indexedBoxes(a; lo, hi). Practises: both pointers move after each pair; the loop stops at the first pair that differs.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {3, 8, 2, 8, 5};
        int lo = 0;
        int hi = a.length - 1;
        boolean same = true;
        while (lo < hi && same) {
            if (a[lo] != a[hi]) {
                same = false;
            }
            lo++;
            hi--;
        }
        System.out.println(same + " " + lo);
    }
}
```

Answer: `false 1`.

Wrong answer 1: `true 2`. Why: "Box 0 holds 3 and the last box 5: they differ, so same is false after the first round." Replay line 8, hit 1.

Wrong answer 2: `false 2`. Why: "same becomes false in the first round, so the loop stops with lo at 1. The 8s are never compared." Replay line 8, hit 1.

`p3` · "What does this print?" Asks the output; input `text`, review `w1`; 27 steps. Viz: indexedBoxes(a, b; i, j). Practises: a pointer in each of two sorted arrays; the one at the smaller value moves; `&&` stops when either runs out.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {1, 4, 6};
        int[] b = {2, 3, 7};
        int i = 0;
        int j = 0;
        while (i < a.length && j < b.length) {
            if (a[i] < b[j]) {
                System.out.print(a[i] + " ");
                i++;
            } else {
                System.out.print(b[j] + " ");
                j++;
            }
        }
    }
}
```

Answer: `1 2 3 4 6`.

Wrong answer 1: `1 2 3 4 6 7`. Why: "The loop stops as soon as i reaches the end of a, after 6. 7 is still in b, but it is never printed." Replay line 7, hit last, event Condition.

Wrong answer 2: `1 4 6 2 3 7`. Why: "Each round prints only the smaller of a[i] and b[j], then moves only that pointer on." Replay line 7, hit 2, event Condition.

**Trace table**

`t1` · "One row each time line 13 runs. Write lo, hi and sum right after it runs." Rows: each time line 13 runs (`line`) (3 rows, 20 steps). Columns: `lo`, `hi`, `sum`. Given: the first row. Viz: indexedBoxes(a; lo, hi).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {1, 2, 4, 7, 11, 15};
        int lo = 0;
        int hi = a.length - 1;
        int sum = a[lo] + a[hi];
        while (sum != 9) {
            if (sum < 9) {
                lo++;
            } else {
                hi--;
            }
            sum = a[lo] + a[hi];
        }
        System.out.println(a[lo] + " + " + a[hi]);
    }
}
```

| lo | hi | sum |
|---|---|---|
| `0` | `4` | `12` |
| `0` | `3` | `8` |
| `1` | `3` | `9` |

Column why: `lo`: "lo moves up only when the sum was too small." `hi`: "hi moves down only when the sum was too big." `sum`: "sum is a[lo] + a[hi] for the new lo and hi."

**Planted bug (Fix)**

Story: "isMirror(a) should answer whether the array reads the same from both ends: true for 1, 2, 1. It answers false." Viz: stackFrames, indexedBoxes(a; lo, hi).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static boolean isMirror(int[] a) {
    int lo = 0;
    int hi = a.length - 1;
    while (lo < hi) {
        if (a[lo] != a[hi]) {
            return false;
        }
        lo++;
    }
    return true;
}
```

Fixed: a line `hi--;` is added after line 8 (`lo++;`).

The fixed code:

```java
static boolean isMirror(int[] a) {
    int lo = 0;
    int hi = a.length - 1;
    while (lo < hi) {
        if (a[lo] != a[hi]) {
            return false;
        }
        lo++;
        hi--;
    }
    return true;
}
```

bugWhy: "hi never moved, so every box was compared with the last one. After each pair both ends move in: lo up and hi down."

Tests:
Fix test 1: `isMirror({1, 2, 1})`. Driver:

```java
int[] a = {1, 2, 1};
System.out.println(isMirror(a));
```

Expected: `true`.
The planted bug prints `false`.

Fix test 2: `isMirror({5})` [edge: one value]. Driver:

```java
int[] a = {5};
System.out.println(isMirror(a));
```

Expected: `true`.
The planted bug passes this test.

Fix test 3: `isMirror({2, 7, 7, 2})`. Driver:

```java
int[] a = {2, 7, 7, 2};
System.out.println(isMirror(a));
```

Expected: `true`.
The planted bug prints `false`.

Fix test 4: `isMirror({3, 4})` [edge: the ends differ]. Driver:

```java
int[] a = {3, 4};
System.out.println(isMirror(a));
```

Expected: `false`.
The planted bug passes this test.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(a, b; i, j), iterationTable(line 6: i, j, count).

Prompt (one line each, at most 50 characters):

```text
Write a method named common. It is given two
arrays, each sorted from small to large with no
value twice. It gives back how many values are
in both arrays: 2 for 1, 3, 5, 8 and 3, 4, 8.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `common({1, 3, 5, 8}, {3, 4, 8})` [example]. Driver:

```java
int[] a = {1, 3, 5, 8};
int[] b = {3, 4, 8};
System.out.println(common(a, b));
```

Expected: `2`.

Test 2: `common({1, 2}, {3, 4})` [edge: no value in both]. Driver:

```java
int[] a = {1, 2};
int[] b = {3, 4};
System.out.println(common(a, b));
```

Expected: `0`.

Test 3: `common({}, {1, 2})` [edge: one array is empty]. Driver:

```java
int[] a = {};
int[] b = {1, 2};
System.out.println(common(a, b));
```

Expected: `0`.

Test 4: `common({2, 4, 6}, {2, 4, 6})` [edge: the same values]. Driver:

```java
int[] a = {2, 4, 6};
int[] b = {2, 4, 6};
System.out.println(common(a, b));
```

Expected: `3`.

Test 5: `common({4, 10}, {1, 2, 3, 4})`. Driver:

```java
int[] a = {4, 10};
int[] b = {1, 2, 3, 4};
System.out.println(common(a, b));
```

Expected: `1`.

Test 6: `common({0, 5, 9, 12, 20}, {-3, 5, 12, 30})`. Driver:

```java
int[] a = {0, 5, 9, 12, 20};
int[] b = {-3, 5, 12, 30};
System.out.println(common(a, b));
```

Expected: `2`.

Reference solution (the largest run is 37 steps):

```java
static int common(int[] a, int[] b) {
    int i = 0;
    int j = 0;
    int count = 0;
    while (i < a.length && j < b.length) {
        if (a[i] == b[j]) {
            count++;
            i++;
            j++;
        } else if (a[i] < b[j]) {
            i++;
        } else {
            j++;
        }
    }
    return count;
}
```

Mutants (line numbers count the solution's lines from 1):

- `moves-larger`: line 10: `a[i] < b[j]` → `a[i] > b[j]`. Fails tests 1, 5, 6. Why: "The pointer at the larger value moved, so it ran past values that were in both. Move on the one with the smaller value."
- `else-moves-i`: line 13: `j++;` → `i++;`. Fails tests 1, 5, 6. Why: "When b[j] is smaller, i moved on instead of j, so values of a were skipped. Move on in the array with the smaller value."
- `j-starts-at-1`: line 3: `int j = 0;` → `int j = 1;`. Fails tests 1, 4. Why: "The first value of the second array is never compared: both pointers start at box 0."
- `found-only`: line 7: `count++;` → `count = 1;`. Fails tests 1, 4, 6. Why: "It gives back 1 whenever some value is in both: count = 1 does not count. Add one for each value in both."

Hint 1: "Put i at box 0 of the first array and j at box 0 of the second. If the two values are equal, count one and move both on. If not, move on the one with the smaller value."

Hint 2 (the worked example): "1 3 5 8 and 3 4 8. 1 is below 3: move on in the first. 3 and 3 are equal: count 1, move both. 5 is above 4: move on in the second. 5 is below 8: move on in the first. 8 and 8: count 2. Give back 2."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a pointer in each array, each starting at box 0 | p3 |
| go on while both pointers are inside their arrays, with && | p3 |
| move the pointer at the smaller value | p3, p1, the Trace (lo or hi moves by a comparison) |
| on a match, count it and move both pointers on | the Fix (both ends move after each pair), p2 |

---

### Day 91 · `java-s06-l09` · Bubble sort

- **Concept.** Bubble sort compares neighbours, `a[j]` and `a[j + 1]`, and swaps them when the left one is larger. One pass along the array carries the largest value to the last box. Each pass puts one more value in its place at the end, so n - 1 passes sort n values, and pass i can stop i boxes early.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Arrays.** New: comparing neighbours, a pass, n - 1 passes, the inner limit `a.length - 1 - i`. Known: swapping with a third variable (Day 89), nested loops whose inner limit uses the outer counter (Day 27).
- **Warm-up.** `java-s06-l07` item `p2` (Day 89: how many swaps reverse seven boxes).

**Watch**

Watch 1 · `w1` · One pass: neighbours swap (24 steps). Viz: indexedBoxes(a; j).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] a = {5, 1, 4, 2};
        for (int j = 0; j < a.length - 1; j++) {
            if (a[j] > a[j + 1]) {
                int t = a[j];
                a[j] = a[j + 1];
                a[j + 1] = t;
            }
        }
        System.out.println(Arrays.toString(a));
    }
}
```

Output:

```text
[1, 4, 2, 5]
```

Notes:
- line 7, hit 1: "j is 0: 5 > 1, so the neighbours swap. The larger one moves right."
- line 10, hit 3: "5 keeps moving right, one swap at a time."
- line 6, hit last, event Condition: "j stops at 3 = a.length - 1, so a[j + 1] is always a box."
- line 13, hit 1: "One pass carried the largest, 5, to the end. The rest is not sorted yet."

Watch 2 · `w2` · One change: repeat the pass (57 steps). Viz: indexedBoxes(a; i, j), counterGrid(6, 7).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] a = {5, 1, 4, 2};
        for (int i = 0; i < a.length - 1; i++) {
            for (int j = 0; j < a.length - 1; j++) {
                if (a[j] > a[j + 1]) {
                    int t = a[j];
                    a[j] = a[j + 1];
                    a[j + 1] = t;
                }
            }
        }
        System.out.println(Arrays.toString(a));
    }
}
```

Output:

```text
[1, 2, 4, 5]
```

Notes:
- line 6, hit 1, event Declare: "The outer loop repeats the pass: 3 passes for 4 values."
- line 11, hit 4: "In the second pass 4 moves right, next to the 5."
- line 15, hit 1: "After 3 passes every value is in its place."

Watch 3 · `w3` · One change: each pass stops earlier (48 steps). Viz: indexedBoxes(a; i, j), counterGrid(6, 7).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] a = {5, 1, 4, 2};
        for (int i = 0; i < a.length - 1; i++) {
            for (int j = 0; j < a.length - 1 - i; j++) {
                if (a[j] > a[j + 1]) {
                    int t = a[j];
                    a[j] = a[j + 1];
                    a[j + 1] = t;
                }
            }
        }
        System.out.println(Arrays.toString(a));
    }
}
```

Output:

```text
[1, 2, 4, 5]
```

Notes:
- line 7, hit last, event Condition: "After pass i, the last i boxes are in place, so pass i stops i boxes earlier."
- line 15, hit 1: "The same result with 3 fewer checks: 3 + 2 + 1 instead of 3 + 3 + 3."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 36 steps. Viz: indexedBoxes(a; j). Practises: what one pass of neighbour swaps does.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {4, 3, 2, 1};
        for (int j = 0; j < a.length - 1; j++) {
            if (a[j] > a[j + 1]) {
                int t = a[j];
                a[j] = a[j + 1];
                a[j + 1] = t;
            }
        }
        for (int x : a) {
            System.out.print(x + " ");
        }
    }
}
```

Answer: `3 2 1 4`.

Wrong answer 1: `1 2 3 4`. Why: "One pass moves only the largest, 4, to the end. 3, 2 and 1 are still out of order." Replay line 8, hit 3.

Wrong answer 2: `1 3 2 4`. Why: "Only neighbours swap: 4 moves right one box at a time, and each other value moves left by one." Replay line 8, hit 1.

`p2` · "How many times does line 7 run, once for each swap?" Asks how many `Declare` steps there are on line 7 (`ask`: `count`, `line` 7, `event` `Declare`); input `text`, review `w3`, `warmupOk: true`; 31 steps. Viz: indexedBoxes(a; i, j). Practises: which comparisons lead to a swap, counted over a whole sort.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {3, 2, 1};
        for (int i = 0; i < a.length - 1; i++) {
            for (int j = 0; j < a.length - 1 - i; j++) {
                if (a[j] > a[j + 1]) {
                    int t = a[j];
                    a[j] = a[j + 1];
                    a[j + 1] = t;
                }
            }
        }
    }
}
```

Answer: `3`.

Wrong answer 1: `2`. Why: "3 and 2 swap, then 3 and 1, in the first pass. The second pass swaps 2 and 1: 3 swaps in all." Replay line 7, hit 3.

**Trace table**

`t1` · "One row each time line 9 runs: one row per swap. Write i, j and t right after it runs." Rows: each time line 9 runs (`line`) (5 rows, 50 steps). Columns: `i`, `j`, `t`. Given: the first row. Viz: indexedBoxes(a; i, j).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {4, 2, 3, 1};
        for (int i = 0; i < a.length - 1; i++) {
            for (int j = 0; j < a.length - 1 - i; j++) {
                if (a[j] > a[j + 1]) {
                    int t = a[j];
                    a[j] = a[j + 1];
                    a[j + 1] = t;
                }
            }
        }
    }
}
```

| i | j | t |
|---|---|---|
| `0` | `0` | `4` |
| `0` | `1` | `4` |
| `0` | `2` | `4` |
| `1` | `1` | `3` |
| `2` | `0` | `2` |

Column why: `i`: "i counts the passes: the first pass is i = 0." `j`: "j is the left box of the pair that swapped." `t`: "t is the larger value of the pair, which moves right."

**Planted bug (Fix)**

Story: "sort(a) should sort the array from small to large by bubble sort. 4, 3, 2, 1 comes out as 2, 1, 3, 4." Viz: stackFrames, indexedBoxes(a; i, j), counterGrid(3, 4).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static void sort(int[] a) {
    for (int i = 0; i < a.length - 2; i++) {
        for (int j = 0; j < a.length - 1 - i; j++) {
            if (a[j] > a[j + 1]) {
                int t = a[j];
                a[j] = a[j + 1];
                a[j + 1] = t;
            }
        }
    }
}
```

Fixed: line 2 (`i < a.length - 2`) becomes `i < a.length - 1`.

The fixed code:

```java
static void sort(int[] a) {
    for (int i = 0; i < a.length - 1; i++) {
        for (int j = 0; j < a.length - 1 - i; j++) {
            if (a[j] > a[j + 1]) {
                int t = a[j];
                a[j] = a[j + 1];
                a[j + 1] = t;
            }
        }
    }
}
```

bugWhy: "Each pass puts one value in its place at the end. 4 values need 3 passes, a.length - 1, but it made only 2."

Tests:
Fix test 1: `sort({4, 3, 2, 1})`. Driver:

```java
int[] a = {4, 3, 2, 1};
sort(a);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `1 2 3 4`.
The planted bug prints `2 1 3 4`.

Fix test 2: `sort({1, 3, 2})` [edge: one swap is enough]. Driver:

```java
int[] a = {1, 3, 2};
sort(a);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `1 2 3`.
The planted bug passes this test.

Fix test 3: `sort({2, 1})` [edge: two values]. Driver:

```java
int[] a = {2, 1};
sort(a);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `1 2`.
The planted bug prints `2 1`.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(a; i, j), counterGrid(4, 5).

Prompt (one line each, at most 50 characters):

```text
Write a method named swaps. It is given an array
of whole numbers. It sorts it from small to large
by swapping neighbours that are out of order, and
gives back how many swaps it made.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `swaps({3, 1, 2})` [example]. Driver:

```java
int[] a = {3, 1, 2};
int s = swaps(a);
System.out.print(s + ": ");
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `2: 1 2 3`.

Test 2: `swaps({1, 2, 3})` [edge: already sorted]. Driver:

```java
int[] a = {1, 2, 3};
int s = swaps(a);
System.out.print(s + ": ");
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `0: 1 2 3`.

Test 3: `swaps({7})` [edge: one value]. Driver:

```java
int[] a = {7};
int s = swaps(a);
System.out.print(s + ": ");
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `0: 7`.

Test 4: `swaps({4, 3, 2, 1})` [edge: largest first: every pair swaps]. Driver:

```java
int[] a = {4, 3, 2, 1};
int s = swaps(a);
System.out.print(s + ": ");
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `6: 1 2 3 4`.

Test 5: `swaps({2, 2, 1})` [edge: two equal values]. Driver:

```java
int[] a = {2, 2, 1};
int s = swaps(a);
System.out.print(s + ": ");
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `2: 1 2 2`.

Test 6: `swaps({5, 1, 4, 2, 8})`. Driver:

```java
int[] a = {5, 1, 4, 2, 8};
int s = swaps(a);
System.out.print(s + ": ");
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `4: 1 2 4 5 8`.

Reference solution (the largest run is 88 steps):

```java
static int swaps(int[] a) {
    int count = 0;
    for (int i = 0; i < a.length - 1; i++) {
        for (int j = 0; j < a.length - 1 - i; j++) {
            if (a[j] > a[j + 1]) {
                int t = a[j];
                a[j] = a[j + 1];
                a[j + 1] = t;
                count++;
            }
        }
    }
    return count;
}
```

Mutants (line numbers count the solution's lines from 1):

- `swaps-equal`: line 5: `a[j] > a[j + 1]` → `a[j] >= a[j + 1]`. Fails test 5. Why: "Equal neighbours were swapped and counted too. Swap only when the left one is larger."
- `counts-checks`: line 9: `count++;` → nothing (the text is removed); and line 10: `}` → `} count++;`. Fails tests 1, 2, 5, 6. Why: "It counts every check, not every swap. Count inside the if, where the swap is."
- `one-pass-short`: line 3: `i < a.length - 1` → `i < a.length - 2`. Fails tests 4, 5. Why: "Some arrays are not fully sorted: there are too few passes. n values need n - 1 passes."
- `largest-first`: line 5: `a[j] > a[j + 1]` → `a[j] < a[j + 1]`. Fails tests 1, 2, 4, 5, 6. Why: "It sorts from large to small. Swap when the left one is larger, so the larger moves right."

Hint 1: "Sort with passes of neighbour swaps, as bubble sort does, and add one to a count each time two neighbours swap. Give back the count."

Hint 2 (the worked example): "The array is 3 1 2. Pass 1: 3 and 1 swap, count 1, then 3 and 2 swap, count 2. Now it is 1 2 3. Pass 2: 1 and 2 stay. Give back 2."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| compare neighbours and swap them when the left one is larger | p1, the Trace |
| a.length - 1 passes | the Fix |
| count only the comparisons that swap | p2 (the swaps of a whole sort, counted) |
| the swap with a third variable | plain use (Day 89), the Trace |

---

### Day 92 · `java-s06-l10` · Selection sort and insertion sort

- **Concept.** Selection sort finds the smallest value from box i to the end and swaps it into box i; after round i, boxes 0 to i are in place. Insertion sort takes the value in box i out and shifts the larger values before it one box to the right, from the back, until there is room; then it puts the value in that gap. Shifting goes from the back, so no value is written over before it has moved.
- **Length.** About 30 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Arrays.** New: finding the box of the smallest from box i on, then one swap; shifting values one box right, from the back; putting a value into the gap. Known: the box of the smallest (Day 85), swapping (Day 89), passes of an outer loop (Day 91).
- **Warm-up.** `java-s06-l09` item `p2` (Day 91: the swaps of a whole bubble sort).

**Watch**

Watch 1 · `w1` · Selection: the smallest goes to the front (51 steps). Viz: indexedBoxes(a; i, j, min), counterGrid(6, 8).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] a = {5, 3, 8, 1};
        for (int i = 0; i < a.length - 1; i++) {
            int min = i;
            for (int j = i + 1; j < a.length; j++) {
                if (a[j] < a[min]) {
                    min = j;
                }
            }
            int t = a[i];
            a[i] = a[min];
            a[min] = t;
        }
        System.out.println(Arrays.toString(a));
    }
}
```

Output:

```text
[1, 3, 5, 8]
```

Notes:
- line 7, hit 1: "Round 0: min starts at box i, 0. It will become the box of the smallest from box 0 on."
- line 13, hit 1: "The smallest, 1, was in box 3. One swap puts it in box 0."
- line 13, hit 2: "Round 1 looks only from box 1 on: the smallest left, 3, is already in box 1."
- line 17, hit 1: "Each round put one value in its place at the front."

Watch 2 · `w2` · One change: > sorts from large to small (50 steps). Viz: indexedBoxes(a; i, j, min).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] a = {5, 3, 8, 1};
        for (int i = 0; i < a.length - 1; i++) {
            int min = i;
            for (int j = i + 1; j < a.length; j++) {
                if (a[j] > a[min]) {
                    min = j;
                }
            }
            int t = a[i];
            a[i] = a[min];
            a[min] = t;
        }
        System.out.println(Arrays.toString(a));
    }
}
```

Output:

```text
[8, 5, 3, 1]
```

Notes:
- line 10, hit 1: "With > the box of the largest is kept: 8 is in box 2."
- line 17, hit 1: "Now the largest goes to the front each round."

Watch 3 · `w3` · Insertion: shift, then put in (14 steps). Viz: indexedBoxes(a; j).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] a = {4, 6, 9, 5};
        int x = a[3];
        int j = 2;
        while (j >= 0 && a[j] > x) {
            a[j + 1] = a[j];
            j--;
        }
        a[j + 1] = x;
        System.out.println(Arrays.toString(a));
    }
}
```

Output:

```text
[4, 5, 6, 9]
```

Notes:
- line 6, hit 1: "x keeps 5, the value of box 3. Boxes 0 to 2 are already sorted."
- line 9, hit 1: "9 > 5: 9 moves one box right, into box 3. The old 5 is safe in x."
- line 8, hit 3, event Condition: "4 > 5 is false: the gap is box 1, right after the 4."
- line 12, hit 1: "x goes into the gap: 4, 5, 6, 9."

**Predict**

`p1` · "What does this print? It is one round of selection sort." Asks the output; input `text`, review `w1`; 32 steps. Viz: indexedBoxes(a; j, min). Practises: one round of selection: the box of the smallest, then one swap with box 0.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {3, 8, 1, 5};
        int min = 0;
        for (int j = 1; j < a.length; j++) {
            if (a[j] < a[min]) {
                min = j;
            }
        }
        int t = a[0];
        a[0] = a[min];
        a[min] = t;
        for (int x : a) {
            System.out.print(x + " ");
        }
    }
}
```

Answer: `1 8 3 5`.

Wrong answer 1: `1 3 5 8`. Why: "One round swaps only two boxes: box 0 and the box of the smallest. 8 and 5 do not move." Replay line 12, hit 1.

Wrong answer 2: `1 3 8 5`. Why: "Nothing shifts: only box 0 and the box of the smallest swap. 3 goes to box 2, where the 1 was, and 8 stays in box 1." Replay line 12, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 27 steps. Viz: indexedBoxes(a; k). Practises: shifting right from the front copies one value over and over; from the back nothing is lost.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {1, 2, 3, 0};
        for (int k = 0; k < 3; k++) {
            a[k + 1] = a[k];
        }
        for (int x : a) {
            System.out.print(x + " ");
        }
    }
}
```

Answer: `1 1 1 1`.

Wrong answer 1: `1 1 2 3`. Why: "Going from the front, box 1 gets 1 before the 2 has moved. Then box 2 copies that 1, and so on. Shifting right goes from the back." Replay line 5, hit 2.

**Trace table**

`t1` · "One row each time line 11 runs. Write i, x and j right after it runs." Rows: each time line 11 runs (`line`) (3 rows, 38 steps). Columns: `i`, `x`, `j`. Given: the first row. Viz: indexedBoxes(a; i, j).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {7, 2, 5, 1};
        for (int i = 1; i < a.length; i++) {
            int x = a[i];
            int j = i - 1;
            while (j >= 0 && a[j] > x) {
                a[j + 1] = a[j];
                j--;
            }
            a[j + 1] = x;
        }
    }
}
```

| i | x | j |
|---|---|---|
| `1` | `2` | `-1` |
| `2` | `5` | `0` |
| `3` | `1` | `-1` |

Column why: `i`: "i is the box whose value is put in this round: 1, 2, 3." `x`: "x is the value taken out of box i." `j`: "j stopped at the box before the gap: -1 when x went to the front."

**Planted bug (Fix)**

Story: "sort(a) should sort the array from small to large by selection sort. 3, 1, 2 comes out as 2, 3, 1." Viz: stackFrames, indexedBoxes(a; i, j, min).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static void sort(int[] a) {
    for (int i = 0; i < a.length - 1; i++) {
        int min = 0;
        for (int j = i + 1; j < a.length; j++) {
            if (a[j] < a[min]) {
                min = j;
            }
        }
        int t = a[i];
        a[i] = a[min];
        a[min] = t;
    }
}
```

Fixed: line 3 (`int min = 0;`) becomes `int min = i;`.

The fixed code:

```java
static void sort(int[] a) {
    for (int i = 0; i < a.length - 1; i++) {
        int min = i;
        for (int j = i + 1; j < a.length; j++) {
            if (a[j] < a[min]) {
                min = j;
            }
        }
        int t = a[i];
        a[i] = a[min];
        a[min] = t;
    }
}
```

bugWhy: "min started at box 0 every round, so the sorted value in box 0 could be taken back out. Each round looks from box i on: min starts at i."

Tests:
Fix test 1: `sort({3, 1, 2})`. Driver:

```java
int[] a = {3, 1, 2};
sort(a);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `1 2 3`.
The planted bug prints `3 1 2`.

Fix test 2: `sort({1, 2})` [edge: already sorted]. Driver:

```java
int[] a = {1, 2};
sort(a);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `1 2`.
The planted bug passes this test.

Fix test 3: `sort({4, 3, 2, 1})`. Driver:

```java
int[] a = {4, 3, 2, 1};
sort(a);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `1 2 3 4`.
The planted bug prints `2 1 3 4`.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(a, b; i, j), iterationTable(line 8: j).

Prompt (one line each, at most 50 characters):

```text
Write a method named insert. It is given an array
sorted from small to large and a value x. It gives
back a new array, one box longer, with x put in
its place: 1 4 5 9 for 1, 4, 9 and x = 5.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `insert({1, 4, 9}, 5)` [example]. Driver:

```java
int[] b = insert(new int[] {1, 4, 9}, 5);
for (int i = 0; i < b.length; i++) {
    System.out.print(b[i] + " ");
}
```

Expected: `1 4 5 9`.

Test 2: `insert({1, 4, 9}, 0)` [edge: x goes first]. Driver:

```java
int[] b = insert(new int[] {1, 4, 9}, 0);
for (int i = 0; i < b.length; i++) {
    System.out.print(b[i] + " ");
}
```

Expected: `0 1 4 9`.

Test 3: `insert({1, 4, 9}, 12)` [edge: x goes last]. Driver:

```java
int[] b = insert(new int[] {1, 4, 9}, 12);
for (int i = 0; i < b.length; i++) {
    System.out.print(b[i] + " ");
}
```

Expected: `1 4 9 12`.

Test 4: `insert({}, 7)` [edge: an empty array]. Driver:

```java
int[] b = insert(new int[] {}, 7);
for (int i = 0; i < b.length; i++) {
    System.out.print(b[i] + " ");
}
```

Expected: `7`.

Test 5: `insert({2, 6, 6}, 6)` [edge: x is already there]. Driver:

```java
int[] b = insert(new int[] {2, 6, 6}, 6);
for (int i = 0; i < b.length; i++) {
    System.out.print(b[i] + " ");
}
```

Expected: `2 6 6 6`.

Test 6: `insert({-5, -1, 3, 8}, 2)`. Driver:

```java
int[] b = insert(new int[] {-5, -1, 3, 8}, 2);
for (int i = 0; i < b.length; i++) {
    System.out.print(b[i] + " ");
}
```

Expected: `-5 -1 2 3 8`.

Reference solution (the largest run is 46 steps):

```java
static int[] insert(int[] a, int x) {
    int[] b = new int[a.length + 1];
    for (int i = 0; i < a.length; i++) {
        b[i] = a[i];
    }
    int j = a.length - 1;
    while (j >= 0 && b[j] > x) {
        b[j + 1] = b[j];
        j--;
    }
    b[j + 1] = x;
    return b;
}
```

Mutants (line numbers count the solution's lines from 1):

- `copies-short`: line 3: `i < a.length` → `i < a.length - 1`. Fails tests 1, 2, 3, 5, 6. Why: "The last value was not copied, so a 0 took its place. Copy every value of a first."
- `wrong-comparison`: line 7: `b[j] > x` → `b[j] < x`. Fails tests 1, 2, 3, 6. Why: "x went to the wrong place: the values that move right are the ones larger than x."
- `x-at-end`: line 11: `b[j + 1] = x;` → `b[a.length] = x;`. Fails tests 1, 2, 6. Why: "x always went into the last box, after the shifts. x goes into the gap, box j + 1."
- `stops-before-0`: line 7: `j >= 0` → `j > 0`. Fails test 2. Why: "A value smaller than every other did not go first: the loop stopped before box 0. Go on while j >= 0."

Hint 1: "Make an array one box longer and copy a into it. Then, as in insertion sort, start at the last value: while it is larger than x, move it one box right. Put x in the gap."

Hint 2 (the worked example): "a is 1 4 9 and x is 5. Copy: 1 4 9 0. Start at box 2: 9 > 5, so 9 moves right: 1 4 9 9. Box 1 holds 4, not larger than 5: stop. The gap is box 2: 1 4 5 9."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| shift values one box right from the back, while they are larger than x | p2, the Trace |
| j >= 0 && first, so the loop stops at the front | the Trace (x = 1 goes to the front) |
| put x into the gap, box j + 1 | the Trace |
| a new array one box longer, the values copied in a loop | plain use: making an array (Day 83) and Day 84's loop; Arrays.copyOf is in Day 86 |

---

### Day 93 · `java-s06-l11` · Binary search

- **Concept.** On a sorted array, binary search looks at the middle box, `mid = (lo + hi) / 2`. If the value there is too small, x can only be to the right: `lo = mid + 1`. If it is too large, x can only be to the left: `hi = mid - 1`. Each look halves the boxes left. When lo passes hi, no box is left and x is not there. The search goes on while `lo <= hi`, because when lo equals hi one box is still left to check.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Arrays.** New: the middle box, halving the boxes left, `lo <= hi`, finding where x would go. Known: two pointers that move in (Day 89), sorted order makes the moves safe (Day 90), giving back a box or -1 (Day 87).
- **Warm-up.** `java-s06-l08` item `p2` (Day 90: the loop stops at the first pair that differs).

**Watch**

Watch 1 · `w1` · Halving to find 23 (18 steps). Viz: indexedBoxes(a; lo, mid, hi).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {2, 5, 8, 12, 16, 23, 38};
        int x = 23;
        int lo = 0;
        int hi = a.length - 1;
        int at = -1;
        while (lo <= hi && at == -1) {
            int mid = (lo + hi) / 2;
            if (a[mid] == x) {
                at = mid;
            } else if (a[mid] < x) {
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }
        System.out.println(at);
    }
}
```

Output:

```text
5
```

Notes:
- line 9, hit 1: "lo is 0 and hi is 6: the middle is box 3, which holds 12."
- line 13, hit 1: "12 < 23, so 23 can only be to the right. Boxes 0 to 3 are ruled out."
- line 11, hit 1: "Box 5 holds 23: found after 2 looks, not 6."

Watch 2 · `w2` · One change: 9 is not there (24 steps). Viz: indexedBoxes(a; lo, mid, hi).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {2, 5, 8, 12, 16, 23, 38};
        int x = 9;
        int lo = 0;
        int hi = a.length - 1;
        int at = -1;
        while (lo <= hi && at == -1) {
            int mid = (lo + hi) / 2;
            if (a[mid] == x) {
                at = mid;
            } else if (a[mid] < x) {
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }
        System.out.println(at);
    }
}
```

Output:

```text
-1
```

Notes:
- line 15, hit 1: "12 > 9, so 9 can only be to the left: hi becomes 2."
- line 9, hit 3: "lo and hi are both 2: one box is still left, so lo <= hi goes on."
- line 8, hit last, event Condition: "lo is 3 and hi is 2: no box is left. 9 is not there."

Watch 3 · `w3` · The first of repeated values (24 steps). Viz: indexedBoxes(a; lo, mid, hi).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {1, 4, 4, 4, 7, 9};
        int lo = 0;
        int hi = a.length - 1;
        int at = -1;
        while (lo <= hi) {
            int mid = (lo + hi) / 2;
            if (a[mid] >= 4) {
                if (a[mid] == 4) {
                    at = mid;
                }
                hi = mid - 1;
            } else {
                lo = mid + 1;
            }
        }
        System.out.println(at);
    }
}
```

Output:

```text
1
```

Notes:
- line 11, hit 1: "Box 2 holds 4. It is kept in at, but an earlier 4 may be to the left."
- line 13, hit 1: "So the search goes on to the left of mid instead of stopping."
- line 11, hit 2: "Box 1 holds 4 as well: at moves to 1, the first 4."

**Predict**

`p1` · "How many times does line 8 run?" Asks how many `Declare` steps there are on line 8 (`ask`: `count`, `line` 8, `event` `Declare`); input `text`, review `w1`; 21 steps. Viz: indexedBoxes(a; lo, mid, hi). Practises: each look halves the boxes left: 7 boxes need at most 3 looks.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {3, 6, 9, 12, 15, 18, 21};
        int lo = 0;
        int hi = a.length - 1;
        int at = -1;
        while (lo <= hi && at == -1) {
            int mid = (lo + hi) / 2;
            if (a[mid] == 3) {
                at = mid;
            } else if (a[mid] < 3) {
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }
    }
}
```

Answer: `3`.

Wrong answer 1: `1`. Why: "The first look is the middle box, 3, which holds 12, not 3. 3 is at the front, so the search halves twice more." Replay line 8, hit 1.

Wrong answer 2: `7`. Why: "Each look rules out half of the boxes left: 7, then 3, then 1. Only 3 looks are needed." Replay line 8, hit 3.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 24 steps. Viz: indexedBoxes(a; lo, mid, hi). Practises: after a hit the search goes on to the left; at keeps the leftmost hit.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {2, 5, 5, 5, 8};
        int lo = 0;
        int hi = a.length - 1;
        int at = -1;
        while (lo <= hi) {
            int mid = (lo + hi) / 2;
            if (a[mid] >= 5) {
                if (a[mid] == 5) {
                    at = mid;
                }
                hi = mid - 1;
            } else {
                lo = mid + 1;
            }
        }
        System.out.println(at);
    }
}
```

Answer: `1`.

Wrong answer 1: `2`. Why: "Box 2 holds 5, but the search goes on to the left, and box 1 holds 5 too." Replay line 11, hit 2.

Wrong answer 2: `3`. Why: "The first look is box 2, not 3: (0 + 4) / 2 = 2." Replay line 11, hit 1.

**Trace table**

`t1` · "One row each time line 13 runs. Write lo, hi and mid right after it runs." Rows: each time line 13 runs (`line`) (3 rows, 21 steps). Columns: `lo`, `hi`, `mid`. Given: the first row. Viz: indexedBoxes(a; lo, mid, hi).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {1, 3, 4, 6, 8, 9, 11};
        int lo = 0;
        int hi = a.length - 1;
        while (lo <= hi) {
            int mid = (lo + hi) / 2;
            if (a[mid] < 7) {
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
            System.out.print(mid + " ");
        }
    }
}
```

| lo | hi | mid |
|---|---|---|
| `4` | `6` | `3` |
| `4` | `4` | `5` |
| `4` | `3` | `4` |

Column why: `lo`: "lo moves to mid + 1 when a[mid] is below 7." `hi`: "hi moves to mid - 1 when a[mid] is 7 or more." `mid`: "mid = (lo + hi) / 2 for the lo and hi before this round."

**Planted bug (Fix)**

Story: "find(a, x) should give back the box of x in the sorted array, or -1. find({1, 3, 5}, 5) gives back -1, but 5 is in box 2." Viz: stackFrames, indexedBoxes(a; lo, mid, hi).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int find(int[] a, int x) {
    int lo = 0;
    int hi = a.length - 1;
    while (lo < hi) {
        int mid = (lo + hi) / 2;
        if (a[mid] == x) {
            return mid;
        } else if (a[mid] < x) {
            lo = mid + 1;
        } else {
            hi = mid - 1;
        }
    }
    return -1;
}
```

Fixed: line 4 (`lo < hi`) becomes `lo <= hi`.

The fixed code:

```java
static int find(int[] a, int x) {
    int lo = 0;
    int hi = a.length - 1;
    while (lo <= hi) {
        int mid = (lo + hi) / 2;
        if (a[mid] == x) {
            return mid;
        } else if (a[mid] < x) {
            lo = mid + 1;
        } else {
            hi = mid - 1;
        }
    }
    return -1;
}
```

bugWhy: "When lo and hi were both 2, one box was still left, but lo < hi stopped the search before looking at it. Go on while lo <= hi."

Tests:
Fix test 1: `find({1, 3, 5}, 5)`. Driver:

```java
int[] a = {1, 3, 5};
System.out.println(find(a, 5));
```

Expected: `2`.
The planted bug prints `-1`.

Fix test 2: `find({1, 3, 5}, 3)`. Driver:

```java
int[] a = {1, 3, 5};
System.out.println(find(a, 3));
```

Expected: `1`.
The planted bug passes this test.

Fix test 3: `find({4}, 4)` [edge: one box]. Driver:

```java
int[] a = {4};
System.out.println(find(a, 4));
```

Expected: `0`.
The planted bug prints `-1`.

Fix test 4: `find({1, 3, 5}, 2)` [edge: not there]. Driver:

```java
int[] a = {1, 3, 5};
System.out.println(find(a, 2));
```

Expected: `-1`.
The planted bug passes this test.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(a; lo, mid, hi), iterationTable(line 6: lo, hi, at).

Prompt (one line each, at most 50 characters):

```text
Write a method named place. It is given a sorted
array and a value x. It gives back the first box
whose value is x or more, or a.length if there is
none: 2 for 1, 3, 5, 7 and x = 4.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `place({1, 3, 5, 7}, 4)` [example]. Driver:

```java
int[] a = {1, 3, 5, 7};
System.out.println(place(a, 4));
```

Expected: `2`.

Test 2: `place({1, 3, 5, 7}, 0)` [edge: x is below every value]. Driver:

```java
int[] a = {1, 3, 5, 7};
System.out.println(place(a, 0));
```

Expected: `0`.

Test 3: `place({1, 3, 5, 7}, 9)` [edge: x is above every value]. Driver:

```java
int[] a = {1, 3, 5, 7};
System.out.println(place(a, 9));
```

Expected: `4`.

Test 4: `place({2, 4, 4, 4, 6}, 4)` [edge: x is there three times]. Driver:

```java
int[] a = {2, 4, 4, 4, 6};
System.out.println(place(a, 4));
```

Expected: `1`.

Test 5: `place({}, 3)` [edge: an empty array]. Driver:

```java
int[] a = {};
System.out.println(place(a, 3));
```

Expected: `0`.

Test 6: `place({10, 20, 30, 40, 50, 60}, 50)`. Driver:

```java
int[] a = {10, 20, 30, 40, 50, 60};
System.out.println(place(a, 50));
```

Expected: `4`.

Reference solution (the largest run is 24 steps):

```java
static int place(int[] a, int x) {
    int lo = 0;
    int hi = a.length - 1;
    int at = a.length;
    while (lo <= hi) {
        int mid = (lo + hi) / 2;
        if (a[mid] >= x) {
            at = mid;
            hi = mid - 1;
        } else {
            lo = mid + 1;
        }
    }
    return at;
}
```

Mutants (line numbers count the solution's lines from 1):

- `first-above`: line 7: `a[mid] >= x` → `a[mid] > x`. Fails tests 4, 6. Why: "When x is in the array, it gives back the box after the last x. The first box with x or more may hold x itself."
- `none-is-minus-1`: line 4: `int at = a.length;` → `int at = -1;`. Fails tests 3, 5. Why: "When every value is below x, it gives back -1. x would go after the last box: give back a.length."
- `misses-last`: line 5: `lo <= hi` → `lo < hi`. Fails tests 2, 4. Why: "With one box left the search stops before looking at it. Go on while lo <= hi."
- `goes-right`: line 9: `hi = mid - 1;` → `lo = mid + 1;`. Fails tests 1, 2, 4, 6. Why: "After a box with x or more, the search went on to the right, so it found a later box. An earlier box may be first: go left."

Hint 1: "Search as in binary search. When a[mid] is x or more, keep mid as the answer so far and go on to the left of it, to look for an earlier one. When it is less, go right."

Hint 2 (the worked example): "a is 1 3 5 7 and x is 4. lo 0, hi 3: mid 1 holds 3, less, so lo is 2. mid 2 holds 5, 4 or more: keep 2, hi is 1. Now lo 2 is past hi 1: stop. Give back 2."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| mid = (lo + hi) / 2, and lo or hi moves past mid | p1, the Trace |
| go on while lo <= hi | the Fix |
| keep the box found so far and go on to the left of it | p2 |
| the answer starts as "none" and changes only when a[mid] is x or more | p2 (at starts at -1 and changes only on a hit), the Trace (`< 7` moves lo, the rest moves hi: the same split as `>= x`) |

---

### Day 94 · `java-s06-l12` · 2D arrays

- **Concept.** A 2D array is an array of rows, and each row is an array. `g[r][c]` is box c of row r. `g.length` is the number of rows and `g[r].length` the number of boxes in row r; rows may have different lengths. An outer loop goes over the rows and an inner loop over the boxes of one row. `new int[3][4]` makes 3 rows of 4 boxes, all 0.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Arrays.** New: `int[][]`, `g[r][c]`, `g.length` against `g[r].length`, rows of different lengths, `new int[rows][cols]`, a fixed column read over every row. Known: nested loops (Stage 3), walking an array (Day 84), a sum that starts again for each row (Day 45).
- **Warm-up.** `java-s02-l14` item `p2` (Day 26: a total over every run of a nested loop).

**Watch**

Watch 1 · `w1` · Rows of boxes (33 steps). Viz: indexedBoxes(g; r, c), counterGrid(4, 5).

```java
public class Main {
    public static void main(String[] args) {
        int[][] g = {{1, 2, 3}, {4, 5, 6}};
        for (int r = 0; r < g.length; r++) {
            for (int c = 0; c < g[r].length; c++) {
                System.out.print(g[r][c] + " ");
            }
            System.out.println();
        }
    }
}
```

Output:

```text
1 2 3
4 5 6
```

Notes:
- line 3, hit 1: "g is an array of 2 rows. Each row is an array of 3 boxes."
- line 4, hit 1, event Declare: "g.length is 2: the number of rows."
- line 6, hit 1: "g[0][0] is box 0 of row 0: 1."
- line 6, hit 6: "g[1][2] is box 2 of row 1: 6."

Watch 2 · `w2` · One change: rows of different lengths (38 steps). Viz: indexedBoxes(g; r, c).

```java
public class Main {
    public static void main(String[] args) {
        int[][] g = {{1, 2, 3}, {4}, {5, 6}};
        for (int r = 0; r < g.length; r++) {
            for (int c = 0; c < g[r].length; c++) {
                System.out.print(g[r][c] + " ");
            }
            System.out.println();
        }
    }
}
```

Output:

```text
1 2 3
4
5 6
```

Notes:
- line 3, hit 1: "Three rows, each with its own length: 3, 1 and 2 boxes."
- line 5, hit 5, event Condition: "Row 1 has one box, so g[1].length is 1 and the inner loop stops after it."

Watch 3 · `w3` · new int[3][4] (54 steps). Viz: indexedBoxes(g; r, c).

```java
public class Main {
    public static void main(String[] args) {
        int[][] g = new int[3][4];
        for (int r = 0; r < g.length; r++) {
            for (int c = 0; c < g[r].length; c++) {
                g[r][c] = r + c;
            }
        }
        System.out.println(g[2][3] + " " + g[0].length);
    }
}
```

Output:

```text
5 4
```

Notes:
- line 3, hit 1: "new int[3][4] makes 3 rows of 4 boxes, all 0."
- line 6, hit 5: "Row 1, box 0: 1 + 0 = 1. Row 0 is full."
- line 9, hit 1: "g[2][3] is 2 + 3 = 5. Each row has 4 boxes."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 4 steps. Viz: indexedBoxes(g). Practises: `g[r][c]` is row first, then box; `g.length` counts the rows.

```java
public class Main {
    public static void main(String[] args) {
        int[][] g = {{9, 8}, {7, 6, 5}, {3, 1}};
        System.out.println(g[0][0] + " " + g.length + " " + g[2][1]);
    }
}
```

Answer: `9 3 1`.

Wrong answer 1: `9 2 1`. Why: "g.length counts the rows: 3. Row 0 has 2 boxes, but that is g[0].length." Replay line 4, hit 1.

Wrong answer 2: `9 3 3`. Why: "g[2][1] is row 2, box 1. Row 2 is 3, 1, so its box 1 holds 1." Replay line 4, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 16 steps. Viz: indexedBoxes(g; r), iterationTable(line 5: r, sum). Practises: one column: the same box, `g[r][1]`, read from every row.

```java
public class Main {
    public static void main(String[] args) {
        int[][] g = {{4, 1}, {2, 6}, {3, 5}};
        int sum = 0;
        for (int r = 0; r < g.length; r++) {
            sum = sum + g[r][1];
        }
        System.out.println(sum);
    }
}
```

Answer: `12`.

Wrong answer 1: `9`. Why: "4 + 2 + 3 = 9 is column 0. g[r][1] is box 1 of each row: 1 + 6 + 5." Replay line 6, hit 1.

Wrong answer 2: `8`. Why: "Row 1 adds up to 8, but r goes over all three rows, and only box 1 of each is added." Replay line 6, hit 3.

**Trace table**

`t1` · "One row each time line 7 runs. Write r, c and total right after it runs." Rows: each time line 7 runs (`line`) (5 rows, 34 steps). Columns: `r`, `c`, `total`. Given: the first row. Viz: indexedBoxes(g; r, c).

```java
public class Main {
    public static void main(String[] args) {
        int[][] g = {{2, 3}, {4}, {1, 5}};
        int total = 0;
        for (int r = 0; r < g.length; r++) {
            for (int c = 0; c < g[r].length; c++) {
                total = total + g[r][c];
            }
        }
        System.out.println(total);
    }
}
```

| r | c | total |
|---|---|---|
| `0` | `0` | `2` |
| `0` | `1` | `5` |
| `1` | `0` | `9` |
| `2` | `0` | `10` |
| `2` | `1` | `15` |

Column why: `r`: "r is the row: it changes after the last box of a row." `c`: "c is the box within the row: it starts at 0 again in each row." `total`: "total adds g[r][c], every box of every row."

**Planted bug (Fix)**

Story: "rowSums(g) should print the sum of each row: 3 7 for the rows 1 2 and 3 4. It prints 3 10." Viz: stackFrames, indexedBoxes(g; r, c).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static void rowSums(int[][] g) {
    int sum = 0;
    for (int r = 0; r < g.length; r++) {
        for (int c = 0; c < g[r].length; c++) {
            sum = sum + g[r][c];
        }
        System.out.print(sum + " ");
    }
    System.out.println();
}
```

Fixed: line 2 (`int sum = 0;`) moves inside the outer loop, after line 3 (`for (int r = 0; ...) {`).

The fixed code:

```java
static void rowSums(int[][] g) {
    for (int r = 0; r < g.length; r++) {
        int sum = 0;
        for (int c = 0; c < g[r].length; c++) {
            sum = sum + g[r][c];
        }
        System.out.print(sum + " ");
    }
    System.out.println();
}
```

bugWhy: "sum started at 0 only once, so row 1 was added on top of row 0. Each row needs its own sum: start it at 0 inside the outer loop."

Tests:
Fix test 1: `rowSums({{1, 2}, {3, 4}})`. Driver:

```java
int[][] g = {{1, 2}, {3, 4}};
rowSums(g);
```

Expected: `3 7`.
The planted bug prints `3 10`.

Fix test 2: `rowSums({{5}})` [edge: one box]. Driver:

```java
int[][] g = {{5}};
rowSums(g);
```

Expected: `5`.
The planted bug passes this test.

Fix test 3: `rowSums({{1, 1, 1}, {2}, {0, 3}})`. Driver:

```java
int[][] g = {{1, 1, 1}, {2}, {0, 3}};
rowSums(g);
```

Expected: `3 2 3`.
The planted bug prints `3 5 8`.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(g, sums; r, c), counterGrid(4, 6).

Prompt (one line each, at most 50 characters):

```text
Write a method named columnSums. It is given a
grid of whole numbers, at least one row, every
row as long. It gives back an array with the sum
of each column: 5 7 9 for rows 1 2 3 and 4 5 6.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `columnSums({{1, 2, 3}, {4, 5, 6}})` [example]. Driver:

```java
int[][] g = {{1, 2, 3}, {4, 5, 6}};
int[] s = columnSums(g);
for (int i = 0; i < s.length; i++) {
    System.out.print(s[i] + " ");
}
```

Expected: `5 7 9`.

Test 2: `columnSums({{4, 8}})` [edge: one row]. Driver:

```java
int[][] g = {{4, 8}};
int[] s = columnSums(g);
for (int i = 0; i < s.length; i++) {
    System.out.print(s[i] + " ");
}
```

Expected: `4 8`.

Test 3: `columnSums({{1}, {2}, {3}})` [edge: one column]. Driver:

```java
int[][] g = {{1}, {2}, {3}};
int[] s = columnSums(g);
for (int i = 0; i < s.length; i++) {
    System.out.print(s[i] + " ");
}
```

Expected: `6`.

Test 4: `columnSums({{-1, 2}, {3, -4}, {5, 6}})`. Driver:

```java
int[][] g = {{-1, 2}, {3, -4}, {5, 6}};
int[] s = columnSums(g);
for (int i = 0; i < s.length; i++) {
    System.out.print(s[i] + " ");
}
```

Expected: `7 4`.

Test 5: `columnSums({{10, 20, 30, 40}, {1, 2, 3, 4}, {5, 5, 5, 5}})`. Driver:

```java
int[][] g = {{10, 20, 30, 40}, {1, 2, 3, 4}, {5, 5, 5, 5}};
int[] s = columnSums(g);
for (int i = 0; i < s.length; i++) {
    System.out.print(s[i] + " ");
}
```

Expected: `16 27 38 49`.

Reference solution (the largest run is 83 steps):

```java
static int[] columnSums(int[][] g) {
    int[] sums = new int[g[0].length];
    for (int c = 0; c < g[0].length; c++) {
        int sum = 0;
        for (int r = 0; r < g.length; r++) {
            sum = sum + g[r][c];
        }
        sums[c] = sum;
    }
    return sums;
}
```

Mutants (line numbers count the solution's lines from 1):

- `sum-not-reset`: line 4: `int sum = 0;` → nothing (the text is removed); and line 2: `int[] sums = new int[g[0].length];` → `int[] sums = new int[g[0].length]; int sum = 0;`. Fails tests 1, 2, 4, 5. Why: "Each column sum has the columns before it added on: the sum starts at 0 only once. Start it again for each column."
- `skips-last-row`: line 5: `r < g.length` → `r < g.length - 1`. Fails tests 1, 2, 3, 4, 5. Why: "The last row is left out of every sum. r goes over every row: r < g.length."
- `first-row-only`: line 6: `g[r][c]` → `g[0][c]`. Fails tests 1, 3, 4, 5. Why: "Every sum is row 0 added again and again. Read row r: g[r][c]."
- `all-in-box-0`: line 8: `sums[c] = sum;` → `sums[0] = sum;`. Fails tests 1, 2, 4, 5. Why: "Every column sum went into box 0, so only the last one is left there. The sum of column c goes in box c."

Hint 1: "Make an array with one box per column. For each column c, start a sum at 0, add g[r][c] for every row r, and put the sum in box c."

Hint 2 (the worked example): "The rows are 1 2 3 and 4 5 6. Column 0: 1 + 4 = 5. Column 1: 2 + 5 = 7. Column 2: 3 + 6 = 9. Give back 5 7 9."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| one column: g[r][c] for a fixed c, over every row r | p2 |
| g.length is the number of rows; a row's length is the number of columns | p1, the Trace |
| a sum that starts again at 0 for each column | the Fix (for each row) |
| an outer loop around an inner loop over a 2D array | the Trace |
| an array with a box per column, filled and given back | plain use (Day 83's Write) |

---

### Day 95 · `java-s06-l13` · Matrix operations

- **Concept.** A grid of numbers is a matrix. Its transpose turns rows into columns: `t[c][r] = g[r][c]`, so a grid of 2 rows and 3 columns gives one of 3 rows and 2 columns. In a square grid the main diagonal is `g[i][i]` and the other diagonal `g[i][n - 1 - i]`. Multiplying two matrices: box (r, c) of the product adds `a[r][k] * b[k][c]` over k, row r of a times column c of b.
- **Length.** About 30 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Arrays.** New: the transpose and its size, the two diagonals, matrix multiplication. Known: 2D arrays and `g[r][c]` (Day 94), reading a column (Day 94), a loop from the end, `n - 1 - i` (Day 89).
- **Warm-up.** `java-s06-l12` item `p2` (Day 94: one column, read from every row).

**Watch**

Watch 1 · `w1` · Rows become columns (33 steps). Viz: indexedBoxes(g, t; r, c).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[][] g = {{1, 2, 3}, {4, 5, 6}};
        int[][] t = new int[3][2];
        for (int r = 0; r < g.length; r++) {
            for (int c = 0; c < g[r].length; c++) {
                t[c][r] = g[r][c];
            }
        }
        System.out.println(Arrays.deepToString(t));
    }
}
```

Output:

```text
[[1, 4], [2, 5], [3, 6]]
```

Notes:
- line 6, hit 1: "g has 2 rows of 3. Its transpose has 3 rows of 2."
- line 9, hit 2: "g[0][1], row 0 box 1, goes to t[1][0], row 1 box 0."
- line 12, hit 1: "Row 0 of g, 1 2 3, is now column 0 of t."

Watch 2 · `w2` · The two diagonals (21 steps). Viz: indexedBoxes(g; i), iterationTable(line 7: i, down, other).

```java
public class Main {
    public static void main(String[] args) {
        int[][] g = {{2, 0, 1}, {4, 3, 6}, {7, 8, 5}};
        int n = g.length;
        int down = 0;
        int other = 0;
        for (int i = 0; i < n; i++) {
            down = down + g[i][i];
            other = other + g[i][n - 1 - i];
        }
        System.out.println(down + " " + other);
    }
}
```

Output:

```text
10 11
```

Notes:
- line 8, hit 1: "The main diagonal is g[i][i]: from the top left, 2, 3, 5."
- line 9, hit 1: "The other one starts at the top right: g[0][2] is 1."
- line 9, hit 3: "Row 2 gives g[2][0], 7: the column goes down as the row goes up."

Watch 3 · `w3` · Multiplying two matrices (56 steps). Viz: indexedBoxes(a, b, p; r, c, k).

```java
public class Main {
    public static void main(String[] args) {
        int[][] a = {{1, 2}, {3, 4}};
        int[][] b = {{5, 6}, {7, 8}};
        int[][] p = new int[2][2];
        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 2; c++) {
                for (int k = 0; k < 2; k++) {
                    p[r][c] = p[r][c] + a[r][k] * b[k][c];
                }
            }
        }
        System.out.println(p[0][0] + " " + p[1][1]);
    }
}
```

Output:

```text
19 50
```

Notes:
- line 9, hit 1: "Box (0, 0) of p: row 0 of a times column 0 of b. First 1 * 5."
- line 9, hit 2: "Then 2 * 7 is added: 5 + 14 = 19."
- line 9, hit 8: "Box (1, 1): 3 * 6 + 4 * 8 = 50."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 37 steps. Viz: indexedBoxes(g, t; r, c). Practises: the transpose: `t[c][r]` gets `g[r][c]`.

```java
public class Main {
    public static void main(String[] args) {
        int[][] g = {{1, 2}, {3, 4}, {5, 6}};
        int[][] t = new int[2][3];
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 2; c++) {
                t[c][r] = g[r][c];
            }
        }
        System.out.println(t[0][1] + " " + t[1][2]);
    }
}
```

Answer: `3 6`.

Wrong answer 1: `2 6`. Why: "t[0][1] got g[1][0], with row and column swapped: 3, not 2." Replay line 7, hit 3.

Wrong answer 2: `3 5`. Why: "t[1][2] got g[2][1], box 1 of the last row: 6." Replay line 7, hit 6.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 16 steps. Viz: indexedBoxes(g; i). Practises: the other diagonal: the column `2 - i` goes down as the row goes up.

```java
public class Main {
    public static void main(String[] args) {
        int[][] g = {{4, 0, 2}, {1, 6, 3}, {5, 9, 8}};
        int sum = 0;
        for (int i = 0; i < 3; i++) {
            sum = sum + g[i][2 - i];
        }
        System.out.println(sum);
    }
}
```

Answer: `13`.

Wrong answer 1: `18`. Why: "That is the main diagonal, g[i][i]. g[i][2 - i] starts at the top right: 2 + 6 + 5." Replay line 6, hit 1.

Wrong answer 2: `15`. Why: "Row 2 gives g[2][0], which is 5, not 9 or 8." Replay line 6, hit 3.

**Trace table**

`t1` · "One row each time line 8 runs. Write r, c and sum right after it runs." Rows: each time line 8 runs (`line`) (4 rows, 30 steps). Columns: `r`, `c`, `sum`. Given: the first row. Viz: indexedBoxes(a, b; r, c).

```java
public class Main {
    public static void main(String[] args) {
        int[][] a = {{1, 2}, {3, 4}};
        int[][] b = {{5, 6}, {7, 8}};
        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 2; c++) {
                int sum = a[r][0] * b[0][c] + a[r][1] * b[1][c];
                System.out.print(sum + " ");
            }
        }
    }
}
```

| r | c | sum |
|---|---|---|
| `0` | `0` | `19` |
| `0` | `1` | `22` |
| `1` | `0` | `43` |
| `1` | `1` | `50` |

Column why: `r`: "r is the row of a." `c`: "c is the column of b." `sum`: "Row r of a times column c of b: for r 0 and c 1, 1 * 6 + 2 * 8 = 22."

**Planted bug (Fix)**

Story: "transpose(g) should give back the grid with rows and columns swapped. For 2 rows of 3 it stops with an error." Viz: stackFrames, indexedBoxes(g, t; r, c).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int[][] transpose(int[][] g) {
    int[][] t = new int[g.length][g[0].length];
    for (int r = 0; r < g.length; r++) {
        for (int c = 0; c < g[0].length; c++) {
            t[c][r] = g[r][c];
        }
    }
    return t;
}
```

Fixed: line 2 (`new int[g.length][g[0].length]`) becomes `new int[g[0].length][g.length]`.

The fixed code:

```java
static int[][] transpose(int[][] g) {
    int[][] t = new int[g[0].length][g.length];
    for (int r = 0; r < g.length; r++) {
        for (int c = 0; c < g[0].length; c++) {
            t[c][r] = g[r][c];
        }
    }
    return t;
}
```

bugWhy: "t had as many rows as g, but the transpose has a row for each column of g: 3 rows of 2, not 2 rows of 3."

Tests:
Fix test 1: `transpose({{1, 2, 3}, {4, 5, 6}})`. Driver:

```java
int[][] g = {{1, 2, 3}, {4, 5, 6}};
int[][] t = transpose(g);
for (int[] row : t) {
    for (int x : row) {
        System.out.print(x + " ");
    }
    System.out.println();
}
```

Expected:

```text
1 4
2 5
3 6
```

The planted bug stops with `ArrayIndexOutOfBoundsException` ("Index 2 out of bounds for length 2").

Fix test 2: `transpose({{1, 2}, {3, 4}})` [edge: a square grid]. Driver:

```java
int[][] g = {{1, 2}, {3, 4}};
int[][] t = transpose(g);
for (int[] row : t) {
    for (int x : row) {
        System.out.print(x + " ");
    }
    System.out.println();
}
```

Expected:

```text
1 3
2 4
```

The planted bug passes this test.

Fix test 3: `transpose({{7, 8, 9}})` [edge: one row]. Driver:

```java
int[][] g = {{7, 8, 9}};
int[][] t = transpose(g);
for (int[] row : t) {
    for (int x : row) {
        System.out.print(x + " ");
    }
    System.out.println();
}
```

Expected:

```text
7
8
9
```

The planted bug stops with `ArrayIndexOutOfBoundsException` ("Index 1 out of bounds for length 1").

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(g; r, c), counterGrid(3, 4).

Prompt (one line each, at most 50 characters):

```text
Write a method named isSymmetric. It is given a
square grid of whole numbers. It answers true if
g[r][c] equals g[c][r] for every r and c, which
means the grid is the same as its transpose.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `isSymmetric({{1, 2}, {2, 5}})` [example]. Driver:

```java
int[][] g = {{1, 2}, {2, 5}};
System.out.println(isSymmetric(g));
```

Expected: `true`.

Test 2: `isSymmetric({{1, 2}, {3, 4}})`. Driver:

```java
int[][] g = {{1, 2}, {3, 4}};
System.out.println(isSymmetric(g));
```

Expected: `false`.

Test 3: `isSymmetric({{7}})` [edge: one box]. Driver:

```java
int[][] g = {{7}};
System.out.println(isSymmetric(g));
```

Expected: `true`.

Test 4: `isSymmetric({{1, 2, 3}, {2, 4, 5}, {3, 5, 6}})`. Driver:

```java
int[][] g = {{1, 2, 3}, {2, 4, 5}, {3, 5, 6}};
System.out.println(isSymmetric(g));
```

Expected: `true`.

Test 5: `isSymmetric({{1, 2, 3}, {2, 4, 5}, {3, 6, 7}})` [edge: differs away from row 0]. Driver:

```java
int[][] g = {{1, 2, 3}, {2, 4, 5}, {3, 6, 7}};
System.out.println(isSymmetric(g));
```

Expected: `false`.

Test 6: `isSymmetric({{0, 1, 0}, {1, 0, 1}, {0, 1, 0}})`. Driver:

```java
int[][] g = {{0, 1, 0}, {1, 0, 1}, {0, 1, 0}};
System.out.println(isSymmetric(g));
```

Expected: `true`.

Reference solution (the largest run is 47 steps):

```java
static boolean isSymmetric(int[][] g) {
    for (int r = 0; r < g.length; r++) {
        for (int c = 0; c < g.length; c++) {
            if (g[r][c] != g[c][r]) {
                return false;
            }
        }
    }
    return true;
}
```

Mutants (line numbers count the solution's lines from 1):

- `early-true`: line 6: `}` → `} return true;`. Fails tests 2, 5. Why: "It answers after the first box: return true inside the loop ends the method. Answer true only after every box was checked."
- `first-row-only`: line 2: `r < g.length` → `r < 1`. Fails test 5. Why: "Only row 0 is checked against column 0. A difference further in is missed: check every row."
- `swapped-answers`: line 5: `return false;` → `return true;`; and line 9: `return true;` → `return false;`. Fails tests 1, 2, 3, 4, 5, 6. Why: "The answers are the wrong way round. A box that differs from its mirror means false."
- `diagonal-only`: line 4: `g[r][c] != g[c][r]` → `g[r][r] != g[c][c]`. Fails tests 1, 4. Why: "It compares boxes of the main diagonal, not each box with its mirror. Compare g[r][c] with g[c][r]."

Hint 1: "Go over every row r and every column c. If g[r][c] differs from g[c][r], answer false at once. If no box differed, answer true after the loops."

Hint 2 (the worked example): "The rows are 1 2 and 2 5. g[0][1] is 2 and g[1][0] is 2: equal. g[1][0] and g[0][1]: equal. The diagonal always matches itself. Nothing differed, so answer true."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the mirror of g[r][c] is g[c][r] | p1, the Fix (`t[c][r] = g[r][c]`) |
| a nested loop over every row and column | the Trace, the Fix |
| answer false at the first difference, true only after the loops | plain use: Day 90's Fix (`isMirror`) and Day 87's p2 |
| the grid is square, so both loops go to g.length | plain use (Day 94) |

---

### Day 96 · `java-s06-l14` · Stage 6 finale: rotate an array by k

- **Concept.** Turning an array right by one place moves every value one box right, and the last one comes round to box 0. Shifting right goes from the back, so nothing is written over. The `%` operator wraps a box number round: `(i + k) % n` is i moved k boxes right, coming back to the front after the last box. With a second array, every value can go straight to its new box.
- **Length.** About 30 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Arrays.** New: turning an array by one place, `(i + k) % n` to wrap round, a second array that takes each value at its new box. Known: shifting from the back (Day 92), `%` (Day 2), a new array of the same length (Day 83).
- **Warm-up.** `java-s06-l10` item `p2` (Day 92: shifting from the front copies one value over and over).

**Watch**

Watch 1 · `w1` · Turning right by one (20 steps). Viz: indexedBoxes(a; i).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] a = {1, 2, 3, 4, 5};
        int last = a[a.length - 1];
        for (int i = a.length - 1; i > 0; i--) {
            a[i] = a[i - 1];
        }
        a[0] = last;
        System.out.println(Arrays.toString(a));
    }
}
```

Output:

```text
[5, 1, 2, 3, 4]
```

Notes:
- line 6, hit 1: "The last value, 5, is kept: its box is written first."
- line 8, hit 1: "From the back: box 4 gets box 3. Nothing is lost, because 5 is in last."
- line 10, hit 1: "The 5 comes round to box 0: 5, 1, 2, 3, 4."

Watch 2 · `w2` · One change: turning left by one (20 steps). Viz: indexedBoxes(a; i).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] a = {1, 2, 3, 4, 5};
        int first = a[0];
        for (int i = 0; i < a.length - 1; i++) {
            a[i] = a[i + 1];
        }
        a[a.length - 1] = first;
        System.out.println(Arrays.toString(a));
    }
}
```

Output:

```text
[2, 3, 4, 5, 1]
```

Notes:
- line 8, hit 1: "Going left, the shifting goes from the front: box 0 gets box 1."
- line 10, hit 1: "The first value comes round to the last box: 2, 3, 4, 5, 1."

Watch 3 · `w3` · Going round with % (26 steps). Viz: indexedBoxes(a; i, j), iterationTable(line 5: i, j).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {4, 8, 15, 16, 23};
        int start = 3;
        for (int i = 0; i < a.length; i++) {
            int j = (start + i) % a.length;
            System.out.print(a[j] + " ");
        }
    }
}
```

Output:

```text
16 23 4 8 15
```

Notes:
- line 6, hit 1: "j starts at box 3."
- line 6, hit 3: "3 + 2 = 5, and 5 % 5 is 0: after the last box, j comes back to box 0."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 19 steps. Viz: indexedBoxes(a, b; i). Practises: each value goes straight to box `(i + 1) % 4` of a second array.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {6, 7, 8, 9};
        int[] b = new int[4];
        for (int i = 0; i < 4; i++) {
            b[(i + 1) % 4] = a[i];
        }
        System.out.println(b[0] + " " + b[3]);
    }
}
```

Answer: `9 8`.

Wrong answer 1: `6 9`. Why: "a[i] goes to box (i + 1) % 4, one box right. 9, from box 3, wraps round to box 0." Replay line 6, hit 4.

Wrong answer 2: `0 8`. Why: "Box 0 is written last: (3 + 1) % 4 is 0, so it gets 9." Replay line 6, hit 4.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 17 steps. Viz: indexedBoxes(a; i, j). Practises: `% a.length` wraps a box number past the end back to the front.

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {10, 20, 30, 40};
        for (int i = 0; i < 3; i++) {
            int j = (2 + i) % a.length;
            System.out.print(a[j] + " ");
        }
    }
}
```

Answer: `30 40 10`.

Wrong answer 1: `30 40`. Why: "i goes 0, 1, 2: three values are printed. The third box is (2 + 2) % 4 = 0." Replay line 5, hit 3.

Wrong answer 2: `30 40 50`. Why: "There is no 50. After box 3, (2 + 2) % 4 = 0 wraps round to box 0, which holds 10." Replay line 5, hit 3.

**Trace table**

`t1` · "One row each time line 7 runs. Write i and j right after it runs." Rows: each time line 7 runs (`line`) (5 rows, 26 steps). Columns: `i`, `j`. Given: the first row. Viz: indexedBoxes(a, b; i, j).

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {5, 6, 7, 8, 9};
        int[] b = new int[5];
        for (int i = 0; i < a.length; i++) {
            int j = (i + 3) % a.length;
            b[j] = a[i];
        }
    }
}
```

| i | j |
|---|---|
| `0` | `3` |
| `1` | `4` |
| `2` | `0` |
| `3` | `1` |
| `4` | `2` |

Column why: `i`: "i is the box of a being moved." `j`: "j is its new box: i + 3, wrapped round by % 5."

**Planted bug (Fix)**

Story: "turnRight(a) should turn the array right by one place: 1, 2, 3, 4 becomes 4, 1, 2, 3. It gives 4, 1, 1, 1." Viz: stackFrames, indexedBoxes(a; i).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static void turnRight(int[] a) {
    int last = a[a.length - 1];
    for (int i = 1; i < a.length; i++) {
        a[i] = a[i - 1];
    }
    a[0] = last;
}
```

Fixed: line 3 (`for (int i = 1; i < a.length; i++) {`) becomes `for (int i = a.length - 1; i > 0; i--) {`.

The fixed code:

```java
static void turnRight(int[] a) {
    int last = a[a.length - 1];
    for (int i = a.length - 1; i > 0; i--) {
        a[i] = a[i - 1];
    }
    a[0] = last;
}
```

bugWhy: "Shifting from the front copied box 0 into every box: box 1 got 1 before the 2 had moved. Shift from the back."

Tests:
Fix test 1: `turnRight({1, 2, 3, 4})`. Driver:

```java
int[] a = {1, 2, 3, 4};
turnRight(a);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `4 1 2 3`.
The planted bug prints `4 1 1 1`.

Fix test 2: `turnRight({5})` [edge: one value]. Driver:

```java
int[] a = {5};
turnRight(a);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `5`.
The planted bug passes this test.

Fix test 3: `turnRight({7, 9})` [edge: two values]. Driver:

```java
int[] a = {7, 9};
turnRight(a);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `9 7`.
The planted bug passes this test.

Fix test 4: `turnRight({3, 1, 2})`. Driver:

```java
int[] a = {3, 1, 2};
turnRight(a);
for (int x : a) {
    System.out.print(x + " ");
}
```

Expected: `2 3 1`.
The planted bug prints `2 3 3`.

**From scratch** (`file`, inputs `int[] a`, `int k`). Viz: indexedBoxes(a, b; i), iterationTable(line 7: i).

Prompt (one line each, at most 50 characters):

```text
Write a program. It is given an array a with at
least one value and a number k, 0 or more. Print
a turned right by k places, the values that fall
off the end coming round to the front.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `a = new int[] {1, 2, 3, 4, 5}`, `k = 2` [example] → `4 5 1 2 3`

Test 2: `a = new int[] {1, 2, 3, 4, 5}`, `k = 0` [edge: k is 0] → `1 2 3 4 5`

Test 3: `a = new int[] {1, 2, 3, 4, 5}`, `k = 5` [edge: k is the length] → `1 2 3 4 5`

Test 4: `a = new int[] {1, 2, 3, 4, 5}`, `k = 7` [edge: k is more than the length] → `4 5 1 2 3`

Test 5: `a = new int[] {9}`, `k = 3` [edge: one value] → `9`

Test 6: `a = new int[] {10, 20, 30, 40}`, `k = 1` → `40 10 20 30`

Test 7: `a = new int[] {1, 2, 3, 4, 5, 6}`, `k = 4` → `3 4 5 6 1 2`

Reference solution (the largest run is 45 steps):

```java
public class Main {
    public static void main(String[] args) {
        int[] a = {1, 2, 3, 4, 5};
        int k = 2;
        int n = a.length;
        int[] b = new int[n];
        for (int i = 0; i < n; i++) {
            b[(i + k) % n] = a[i];
        }
        for (int x : b) {
            System.out.print(x + " ");
        }
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `left`: line 8: `b[(i + k) % n] = a[i];` → `b[i] = a[(i + k) % n];`. Fails tests 1, 4, 6, 7. Why: "The array turned left: box i took the value k boxes to its right. Put a[i] into box (i + k) % n instead."
- `prints-a`: line 10: `x : b` → `x : a`. Fails tests 1, 4, 6, 7. Why: "It prints a, which never changed. The turned values are in b."
- `one-place`: line 8: `(i + k) % n` → `(i + 1) % n`. Fails tests 1, 2, 3, 4, 7. Why: "It always turns by one place. Each value moves k boxes: (i + k) % n."
- `into-a`: line 8: `b[(i + k) % n]` → `a[(i + k) % n]`. Fails tests 1, 2, 3, 4, 5, 6, 7. Why: "The values went back into a, so b kept its zeros. Put each value into b."

Hint 1: "Make a second array b of the same length. Put each a[i] into box (i + k) % n of b, which wraps round after the last box. Then print b."

Hint 2 (the worked example): "a is 1 2 3 4 5 and k is 2, so n is 5. 1 goes to box 2, 2 to box 3, 3 to box 4. 4 goes to (3 + 2) % 5 = 0 and 5 to box 1. b is 4 5 1 2 3."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| each value goes straight to its new box in a second array | p1, the Trace |
| (i + k) % n wraps the box number round to the front | p1, p2, the Trace (4 + 3 = 7 becomes box 2) |
| k as big as n or bigger needs no extra code: % wraps it | the Trace (`i + 3` goes past 5) |
| a second array of the same length, then printed | plain use (Day 83), p1 |

---

## Stage 6 Writes

These are added to the table of Writes used in `CURRICULUM.md`.

| Days | Writes used |
|---|---|
| 83 to 87 | an array of n values `i % k` given back; the sum and the average of an array, printed; the largest minus the smallest; values above a limit changed to the limit in the caller's array, and the count given back; the box of the last x, or -1 |
| 88 to 92 | a chart of the marks 1 to 5, a `*` per mark, from an array of counts; the boxes from `from` to `to` reversed in place; how many values two sorted arrays share; bubble sort that gives back its number of swaps; a value put into a sorted array, given back as a new array one box longer |
| 93 to 96 | the first box of a sorted array whose value is x or more (or `a.length`); the sum of each column of a grid, given back; whether a square grid equals its transpose; an array turned right by k places (`file`) |

## Where this differs from the day list in `CURRICULUM.md`

The titles and ideas of the day list are kept. The Writes avoid every Write of Stages 1 to 5, the plain program of each lesson's own Watch, Predict, Trace and Fix, and the problems later stages plan. So several Writes take the day's idea to a problem other than the one the day list names:

- **Day 85** (a running best, and where it is): the largest minus the smallest. The largest is Watch 1 and `p1`, the smallest Watch 2 and the Trace, where it is Watch 3, `p2` and the Fix. Keeping two bests in one loop is the new step.
- **Day 86** (two names for one array, arrays passed to methods): `cap`, a method that changes the caller's array and gives back a count. Two names are Watch 1 and `p1`; a method that changes the caller's array is Watch 3, `p2` and the Fix.
- **Day 87** (found index or -1): the last x, searching down from the end. The first x is Watch 1 and 2, `p1`, `p2` and the Fix.
- **Day 88** (a slot per value): a chart of marks, with stars. Counting each value is Watch 1 and 2, `p1`, `p2`, the Trace and the Fix. Day 102 counts letters, and Day 129 counts with a map, so the Write is a count turned into rows of stars, not "a count per value" alone.
- **Day 89** (two pointers and a swap): reversing part of an array, from `from` to `to`. The whole array is Watch 3 and the Trace.
- **Day 90** (pair with a given sum, palindrome check): how many values two sorted arrays share. The pair is Watch 1 and 2, `p1` and the Trace; the palindrome check is Watch 3, `p2` and the Fix. Two-sum is Day 132's (with a map), and palindromes are Day 101's (text). `common` uses a pointer in each array, which `p3` (a merge) shows.
- **Day 91** (nested loops and swaps): bubble sort that counts its swaps. The sort itself is Watch 2 and 3, the Trace and the Fix.
- **Day 92** (two more ways to order): putting a value into a sorted array, as a new array. Selection sort is Watch 1 and 2, `p1` and the Fix; insertion sort is Watch 3 and the Trace. `insert` is insertion sort's inner step.
- **Day 93** (`lo`, `hi`, `mid` closing in): the first box at or above x (a lower bound). The plain search is Watch 1 and 2, `p1`, the Trace and the Fix; the first of repeated values is Watch 3 and `p2`.
- **Day 94** (rows of arrays, nested traversal): the sum of each column. Printing a grid is Watch 1 and 2, a total the Trace, the row sums the Fix, and one column `p2`.
- **Day 95** (transpose, diagonals, multiplication): whether a grid equals its transpose. The transpose is Watch 1, `p1` and the Fix, the diagonals Watch 2 and `p2`, and multiplication Watch 3 and the Trace. Multiplication is never a Write: three nested loops are more than one step past Day 94 on the learner's weak spot.
- **Day 96** (rotate an array by k): kept as the day list names it. Turning by one place is Watch 1 and 2 and the Fix; `% n` is Watch 3, `p1`, `p2` and the Trace. The Write turns by any k, with a second array.

The other Writes are new problems on the day's idea. Two are close to an earlier program, and the closeness is chosen:

- **Day 83:** `cycle(n, k)` fills an array by `i % k`. Watch 3 fills squares, and the Fix fills squares from 1, so the Write is the fill loop with a new expression.
- **Day 84:** `stats` prints the sum and the average of an array. Day 74's Write was an average too, kept in two static fields while numbers are given one at a time. By the user's decision (2026-12-10) Day 84 keeps this Write, and M28 replaced Day 74's Write on 2026-12-13 with a wallet (a static field of coins, `spend` and `left`), so the two Writes no longer overlap.

Two lessons differ from the day list in what they show, not the Write:

- **Day 86** does not show the heap. The heap graph is built in M34b, after this stage; Day 86 shows two names for one array with `indexedBoxes` only (see "Interpreter features", point 4).
- **Day 95** shows multiplication in a Watch and the Trace, with 2 by 2 matrices only.

## Built in M31 (Days 83 to 87)

- The five lessons are `java-s06-l01` to `l05`; `course.json` has a stage `s06` ("Arrays") with them.
- All 15 Watch, 13 Predict and 5 Trace programs take exactly the step counts given here (recounted on the interpreter's real traces); no note, replay or trace row had to move.
- **Typed driver lines.** Day 85's test 6 is `int[] a = {10, 8, 3, 2}; int s = spread(a); System.out.println(s);` and Day 87's test 6 is `int[] a = {5, 8, 5, 1}; int i = lastIndex(a, 5); System.out.println(i);`, so a method of another return type is told `wrong-return-type` on the driver line. Days 83 and 86 already type every driver line; Day 84's `stats` prints and gives nothing back. Outputs and the tests every mutant fails are as given above.
- **Day 86's warm-up.** `java-s05-l07` (Day 69) `p1` is now `warmupOk: true`, so Day 69 has two marked items (`p1` for Day 86, `p2` for Day 70), as point 6 of "Interpreter features" asked.

## Built in M32 (Days 88 to 92)

- The five lessons are `java-s06-l06` to `l10`; `course.json` holds them in the stage `s06`.
- All 15 Watch, 11 Predict and 5 Trace programs take exactly the step counts given here (recounted on the interpreter's real traces); no note, replay or trace row had to move.
- **Typed driver line.** Day 90's test 6 is `int[] a = {0, 5, 9, 12, 20}; int[] b = {-3, 5, 12, 30}; int c = common(a, b); System.out.println(c);`, so a method of another return type is told `wrong-return-type` on the driver line. Days 91 and 92 already type every test; Days 88 and 89 give nothing back. Outputs and the tests every mutant fails are as given above.
- Day 91's `counts-checks` has two edits on two lines (`also`), as given above.

## Built in M33 (Days 93 to 96)

- The four lessons are `java-s06-l11` to `l14`; `course.json` holds them in the stage `s06`, which now ends the course at Day 96.
- All 12 Watch, 8 Predict and 4 Trace programs take exactly the step counts given here (recounted on the interpreter's real traces). One note moved: Day 94 Watch 2's second note is on `line 5, hit 6, event Condition` (the check `1 < 1: false` that ends the inner loop), not `hit 5`, which is the first check of row 1.
- **Typed driver lines.** Day 93's test 6 is `int[] a = {10, 20, 30, 40, 50, 60}; int p = place(a, 50); System.out.println(p);` and Day 95's test 6 is `int[][] g = {{0, 1, 0}, {1, 0, 1}, {0, 1, 0}}; boolean s = isSymmetric(g); System.out.println(s);`, so a method of another return type is told `wrong-return-type` on the driver line. Day 94 already types every test; Day 96 is a whole program. Outputs and the tests every mutant fails are as given above.
- Day 94's `sum-not-reset` and Day 95's `swapped-answers` have two edits on two lines (`also`), as given above.

