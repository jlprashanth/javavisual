# Stage 7: Strings (Days 97 to 106)

The full specification of the 10 Stage 7 lessons, written by P7 (2026-12-11) for the lesson milestones M35 and M36, which build on M34 (level J7). It follows "P milestones: the rules" in `MILESTONES.md` and has the form of `docs/curriculum/stage-06.md`: every program, note, answer and text is given in full, so that a lesson file can be written from its entry without new decisions.

**Written ahead of the interpreter.** By the user's decision (2026-12-10), the P milestones run ahead of their stages' build milestones. The interpreter at commit `7adcdc1` implements levels J1 to J4. It can run neither a method other than `main` (J5, M24), nor an array (J6, M30), nor the String methods and `StringBuilder` of J7 (M34), so P7 could not check these lessons on it. Every expected output here was produced and checked with the JDK only. The comparison with the interpreter, the lesson validator and `QualityBarTest` on real lesson files come in the build milestones: M34 runs the catalog's J7 cases, and M35 and M36 write these lessons as files and run every check on them. A difference found there is a mismatch to be fixed under their rules, and listed in `PROGRESS.md`.

## How the entries were made and checked

Every program in this file was compiled and run with the JDK (OpenJDK 21.0.13.1, Temurin): every Watch, Predict and Trace program, the Fix's code and fixed code with each Fix test, and the Write's reference solution and every mutant with each Write test. That is 455 runs: 63 Watch, Predict and Trace programs, 66 Fix runs, 64 reference runs and 262 mutant runs. `functions`-mode programs were assembled as `INTERPRETER_SPEC.md` section 10.1 does: `public class Main {`, the code, a blank line, `main` with the test's driver lines. Day 106's Write is in `file` mode: each test replaces the initializer of `s` (`inputOverrides`). Every output in this file is the JDK's, and so is every exception type and message.

**Step counts without the interpreter.** Step counts and step references (note positions, replays, trace rows, `count` answers) need a trace, and no J7 trace exists yet. As in P5 and P6, they were counted by a second run of every program with a counter added at each place where `INTERPRETER_SPEC.md` section 4 puts a step:

- `Start` (step 0) and `End`.
- One step per statement, after its effect.
- One `Condition` per check of an `if`, `while` or `for`.
- One step each for a `for` loop's init and its update.
- A `Call` step on the method's declaration line, a `Return` step on the `return` line or on the closing brace of a `void` method, and no step for a statement that is only a call to a method of `Main`.
- For a library call (rule 4.6): one `Op` step for each call that changes a `StringBuilder` (`append`, `insert`, `reverse`, `setCharAt`, `deleteCharAt`), wherever it sits in its statement, and so two for `sb.append(c).append(n);`. `Arrays.sort` is an `Op` too. A statement that is only a call that reads, such as `s.toUpperCase();`, emits no step (rule 4.6 and section 7). See "Interpreter features", point 1: the catalog's TC-H02 says otherwise.
- On a crash, a `Throw` step on the line that throws.

The counter was first checked against the catalog. Of the 36 step checks (`steps` and `count`) of the J1a, J2, J1b, J5, J6 and J7 cases that the counter can run, 30 match. The other 6 use a style that no program here uses: a `++` inside an expression (TC-A03, A05), a one-line `if (...) continue;` (TC-C07, C10, C11), and TC-C15, a step-limit test. Cases with a label, an `if` without braces or a static field (TC-B03, C12, C13, C20, D11) were left out, as the counter does not handle them. A check run on every program of this file refuses those styles. The counted run printed exactly what the plain run printed in all 455 runs.

These counts follow the specification's rules; the interpreter has not produced them. M35 and M36 check every count and every step reference again on the interpreter's traces.

The script that ran the programs also checked the rules that `stage-06.md` lists:

- **Counts and lengths.**
  - 2 to 4 Watch segments, with 1 to 4 notes of at most 120 characters each.
  - Segment titles of at most 60 characters, Predict prompts of at most 120.
  - Each `why` at most 160 characters; the Fix story and `bugWhy` at most 160.
  - Two hints of at most 240 characters.
  - At most 4 Write prompt lines of at most 50 characters each.
  - 4 to 8 Write tests, with one example and at least two edge tests whose labels have at most 40 characters; 3 to 6 mutants.
- **Step references.** Every note, replay, trace row and `count` question names a step that exists in that program's counted trace.
- **Step limits.**
  - Every Watch, Predict and Trace program stays within 200 steps. The largest is 113, Day 105's Watch 2.
  - Every reference run stays within 2000 steps. The largest is 296, Day 102's test 2.
- **Endings.** Two Watches end with a crash, and say so (`ends`): Day 97's Watch 3 and Day 102's Watch 3. No Predict or Trace program crashes. Each wrong answer differs from the answer.
- **Trace tables.** Each table has 3 to 12 rows. Each column is a variable that exists at every row; the first row is given.
- **The Fix.** The code and the fixed code differ in one or two lines, and the code fails at least one Fix test.
- **Mutants.** Each mutant:
  - changes at most two lines, with `find` occurring once on its line;
  - compiles with `javac`;
  - fails at least one test;
  - never reaches 20,000 steps and never crashes;
  - gives outputs different from every other mutant.
- **Item 7, as `QualityBarTest` checks it.** With numbers and input names blanked, the Write's solution is not the program of any Watch, Predict, Trace or Fix of its lesson, nor another Stage 7 Write. The problems themselves were compared by hand with the table of Writes in `CURRICULUM.md` and with the later stages' day lists (see "Where this differs").
- **Hint 2** has numbers and none of the code marks `; { } System == <= >= ++ -- += -= && || !=`.
- **V35.** No prompt line contains the header of a method of the solution.
- **One `warmupOk` item per lesson.**

Three rules were checked by hand, because no test reads them:

- **Item 11.** Every idea a Write needs is practised in a Predict, the Trace or the Fix of the same lesson before the Write, not in a Watch alone. Each entry ends with the table of these ideas and where each is practised. Every row was checked against the items of its lesson. "Plain use" marks an idea of an earlier lesson used as it was there.
- **No later Write.** No Write is a problem that a later stage plans as its own: frequencies, the most common value and the first unique value with a map (Day 129), `toString` and `equals` of objects (Day 113), and counting and joining with streams (Days 144 and 145).
- **No repeated Write.** No Write repeats a Write of Days 1 to 96 (the table in `CURRICULUM.md`).

**Not checked here.** These need the J7 interpreter or the lesson files:

- V10: the interpreter's own checker accepts every program. `javac` accepted them.
- V11 to V13: the interpreter's outcomes and its differential check against the JDK, including the exception messages.
- V21: visualizer lines against the interpreter's loop lines.
- `LessonValidator` and `QualityBarTest` on the files.
- `noTwoLessonsOfTheCourseShareAWarmUpItem`. The warm-ups were checked by hand against the lesson files of Stages 1 to 4 (Days 1 to 56) and against `stage-05.md` and `stage-06.md`.

## Rules for the whole stage

- **Mode.**
  - **Write:** `functions` for Days 97 to 105; `file` for Day 106 (input `String s`).
  - **Fix:** `functions` on every day.
- **Programs.**
  - Every Watch, Predict and Trace program is a whole file (`"frame": "file"`), as in Stages 5 and 6. A program that uses `Arrays` starts with `import java.util.Arrays;` and a blank line (Day 105's Watch 1 and `p1`).
  - `functions`-mode code has no `import` line, so no Fix code, Write solution or driver uses `Arrays`.
  - Programs are kept short to read on a phone. The 63 Watch, Predict and Trace programs have 6 to 18 lines, and the median is 10. The longest are Day 105's two-pass programs (17 and 18 lines).
- **The ramp of the stage.**
  - Days 97 and 98 are what a String is: indexed characters, and an object that never changes.
  - Days 99 and 100 are the tools: the core String methods, and `StringBuilder` for text that changes.
  - Days 101 to 103 apply loops the learner knows from arrays to text: two pointers, a count per letter, characters as numbers.
  - Days 104 and 105 work on more than one character at once: words, then two classic problems.
  - Day 106 puts a run counter, `StringBuilder` and a whole program together.
- **The ramp of the Writes** (the learner's weak spots are loops, methods and the blank page). Each Write adds one thing to what the learner types:
  - Day 97: one loop over two Strings at once, with a count (8 lines).
  - Day 98: the same loop shape over an array of words, with `equals` in place of `==`.
  - Day 99: no loop at all: `indexOf` and two `substring`s in one `if`. Day 100: a `StringBuilder` changed in a loop that stops early.
  - Day 101: two places that move in, with a count. Day 102: two loops, the second over the 26 boxes.
  - Day 103: a number built from the digits of a text. Day 104: `split`, a change in each box, `join`.
  - Day 105: a `boolean` box per letter and a `return` inside the loop. Day 106: a whole program, in `file` mode.
- **No signature in a prompt.** Every prompt names the method and says in words what it is given and what it gives back, as in Stages 5 and 6. No prompt shows a parameter type or a return type. "A text", "a word", "a number" and "an array of words" name the parameters' kind in words.
- **Visualizers.**
  - `indexedBoxes` on every program but Day 98's identity programs and Day 103's single characters. A String and a `StringBuilder` are drawn as a row of character boxes (`VISUALIZERS.md` section 10). Pointer variables (`i`, `j`, `k`, `cut`) are named after the texts.
  - `heapGraph(showStrings)` on Day 98 (every Watch, `p1`, `p2`, the Trace and the Fix) and Day 100's Watch 1: which String object each variable points to. See "Interpreter features", point 3.
  - `charGrid` on Day 103's Watch 1, `p1` and `p2`: single characters and their codes.
  - `stackFrames` on every Fix and every `functions`-mode Write.
  - `iterationTable` where the rounds of a loop matter.
- **Predict input.**
  - Every answer is one line, so every item is `text`.
  - A question about how many times a line runs is `text` with `ask: count` on that line (Day 106's `p1`, on an `Assign` line).
  - Each lesson has exactly one item with `warmupOk: true`.
- **Length.**
  - About 20 minutes: Day 97.
  - About 25 minutes: Days 98 to 105.
  - About 30 minutes: Day 106.
  - Every lesson has 3 Watch segments and 2 or 3 Predict items.
- **Nothing beyond J7.** No `printf` or `String.format` (not needed by any lesson), no `ArrayList` or map (Stage 9), no class but `Main` (Stage 8). No `==` on the result of a String method (see "Interpreter features", point 2).

## Notation

The notation of `stage-06.md` is kept, with these additions for text:

- **Line numbers of Watch, Predict and Trace programs** are the file's own: line 1 is `public class Main {`, or `import java.util.Arrays;` when the program has it.
- **Fix and Write code** in `functions` mode is the methods alone; their line numbers count that code from 1. Code line N is line N + 1 of the assembled program. The visualizer lines of Fix and Write in this file are already lines of the assembled program; mutant line numbers count the solution's lines from 1. Day 106's Write is in `file` mode: its lines are the file's.
- **"line L, hit H[, event E]"** is a step reference `{ "line": L, "hit": H }`, with `"event": "E"` when it is given. "hit last" is `"hit": "last"`. On a `for` header the steps are the init (`Declare`), the checks (`Condition`) and the updates (`Assign`). A line with two `StringBuilder` calls has two `Op` steps: "line 7, hit 2" is the second.
- **Visualizers.**
  - `indexedBoxes(s, count; i, j)` is `{ "type": "indexedBoxes", "vars": ["s", "count"], "pointers": ["i", "j"] }`; `indexedBoxes(sb)` has no pointers. A String or a `StringBuilder` named in `vars` is drawn as its characters.
  - `heapGraph(showStrings)` is `{ "type": "heapGraph", "showStrings": true }`. `charGrid` is `{ "type": "charGrid" }`.
  - `stackFrames`, `iterationTable(line L: x, y)` are as in `stage-06.md`.
- **Trace rows.** "Rows: each time line L runs" is `"rows": { "line": L }`. Day 103's and Day 106's tables take a row when either of two lines runs: `"rows": { "lines": [L1, L2] }`, the `lines` form of a step reference in `LESSON_FORMAT.md`.
- **Tests.** A `functions` test is named by its `show` text, in backticks, and gives its `driver` lines, the body of `main`. The `show` text writes an array of words as `{"a", "b"}` for reading; the driver declares it. A `file` test gives its input. Fix and Write tests are numbered in the order they go in the lesson file, and mutants list the tests they fail by these numbers.
- **Outputs.** Blocks show each line on its own line. Trailing spaces are not shown. "Nothing" is an empty output: Day 100's test 5 prints one empty line, `hide("", 2)` being the empty text.

## Warm-ups

| Day | Warm-up item | Its idea |
|---|---|---|
| 97 | `java-s06-l01` `p2` | Day 83: the last box is `a.length - 1`, for an array of any length |
| 98 | `java-s01-l11` `p2` | Day 11: `==` on two Integer objects holding 100, and on two holding 1000 |
| 99 | `java-s07-l01` `p1` | Day 97: characters numbered from 0, and the last one |
| 100 | `java-s07-l02` `p1` | Day 98: replace gives back a new String, and w stays as it was |
| 101 | `java-s06-l07` `p1` | Day 89: the two pointers stop at the middle; going on swaps every pair back |
| 102 | `java-s06-l06` `p1` | Day 88: `c[d]++` counts each value in its own box |
| 103 | `java-s03-l16` `p2` | Day 48: `(char) ('A' + k - 1)`, a letter worked out from a number |
| 104 | `java-s07-l03` `p1` | Day 99: substring from a up to, not including, b |
| 105 | `java-s07-l06` `p2` | Day 102: `count[s.charAt(i) - 'a']++` counts each letter in its box |
| 106 | `java-s07-l04` `p1` | Day 100: append and insert change one StringBuilder |

Day 88's `p1` (`stage-06.md`) and Day 48's `p2` (`java-s03-l16.json`) are marked `warmupOk: true` already, and no lesson or spec uses them yet. Three items are not marked yet, and each is the item whose idea its day builds on:

- **Day 97: `java-s06-l01` `p2`.** `stage-06.md` marks Day 83's `p1`, which Day 84 uses. M31, when it writes Day 83, marks `p2` `warmupOk: true` too, as `LESSON_FORMAT.md` section 4 allows.
- **Day 101: `java-s06-l07` `p1`.** `stage-06.md` marks Day 89's `p2`, which Day 91 uses. M32, when it writes Day 89, marks `p1` too.
- **Day 98: `java-s01-l11` `p2`.** Day 11's lesson file exists and marks only `p1`. Day 11's `p2` (`choice`, review `w2`) asks what `==` says about two objects with equal values, which is what Day 98 builds on. M35 sets `"warmupOk": true` on it in `java-s01-l11.json`; nothing else in that file changes. Day 11's `p1` stays unused.

So Days 83, 89 and 11 each end with two marked items, an exception to the rule of one, as Day 69 is in `stage-06.md`. `stage-06.md` and Day 11's file are not changed by P7; this section and `PROGRESS.md` carry the changes. Each Stage 7 source item is marked `warmupOk: true` in its entry below. Of the Stage 7 items marked, Day 101's `p2`, Day 103's `p1`, Day 105's `p2` and Day 106's `p2` are left for later stages, as are the earlier items that `stage-06.md` leaves.

## Interpreter features

Level J7 (`INTERPRETER_SPEC.md` section 6) covers what Stage 7 uses:

- `String`: `length`, `charAt`, `substring` (1 and 2 arguments), `indexOf` (`char` and `String`), `lastIndexOf` (a mutant of Day 99), `contains`, `compareTo`, `equals`, `toUpperCase`, `replace` (char form), `split(" ")`, `toCharArray`, `String.join`, `new String(String)` (Day 98) and `new String(char[])` (Day 105);
- identity: two equal literals are one object, `new String(...)` and text joined at run time are new objects (Day 98);
- `StringBuilder`: the empty and the `String` constructors, `append` of a `String`, a `char` and an `int`, chained (`sb.append(c).append(n)`), `insert`, `setCharAt`, `deleteCharAt`, `reverse`, `charAt`, `length`, `toString`, and `println(sb)`;
- `Character`: `isDigit`, `isUpperCase`, `isLowerCase`, `toUpperCase`;
- `char` arithmetic (`c - 'a'`, `c - '0'`, `(char) ('a' + k)`, `c + 1` as an `int`), and `String + char`;
- `StringIndexOutOfBoundsException` with the JDK's message: "Index 4 out of bounds for length 4" (Day 97's Watch 3).

From J1 to J6 it also uses `int[]` and `boolean[]` boxes per letter (Days 102 and 105), `String[]` (Days 98 and 104), `Arrays.sort` and `Arrays.equals` on `char[]` (Day 105, whole files only), `ArrayIndexOutOfBoundsException` (Day 102's Watch 3: "Index -65 out of bounds for length 26"; Day 104's Fix: "Index 3 out of bounds for length 3" and "Index 4 out of bounds for length 4"), `System.out.print`, `&&` that stops early (Day 101), and static methods with parameters and return values.

Points that need the interpreter's milestones to confirm or decide. None is assumed by the entries below beyond what they say:

1. **A statement that is only a reading call (M34).** Rule 4.6 and section 7 say that `s.toUpperCase();` alone emits no step. The catalog's TC-H02 has exactly that statement on line 4 and checks `var line=4 hit=1 : s="java"`, a step that rule 4.6 does not make. The two documents contradict each other, and M34 must settle it before it runs the catalog. This file follows rule 4.6: Day 98's Watch 1, `p1` and Fix have such a statement (`s.toUpperCase();`, `w.replace('c', 'b');`), and no note, replay or trace row is put on it. If M34 decides that it does make a step, every count in Day 98 that runs one of those lines grows by one; no reference moves to another line.
2. **Identity of a method's result.** J7 says "anything built at run time is a new object". The JDK gives back the same object when nothing changes: `"OK".toUpperCase()`, `s.replace('x', 'y')` with no x, `s.substring(0)` and `s.trim()` of a text without spaces return `s` itself. So `==` on such a result is `true` on the JDK, and would be `false` in an interpreter that follows J7 to the letter; V13's differential check would catch it. No program here compares such a result with `==` (Day 98's Fix calls `shout("OK")` but compares nothing), so the entries do not depend on it. The heap graph of Day 98's Fix test 2 would draw a new object for `"OK".toUpperCase()` where the JDK has none; the notes do not mention it. M34 decides whether J7 follows the JDK here.
3. **`heapGraph(showStrings)` comes after Stage 7.** The day list names the heap graph with `showStrings` for Stage 7's identity, and `VISUALIZERS.md` section 11 describes it, but `MILESTONES.md` builds the heap graph in M39, after M35. Day 98 (and Day 100's Watch 1) need a picture of which String each variable points to. Either M34 or M35 builds `heapGraph` with `showStrings` early (a deviation from the milestone order that the user decides), or Day 98 is built with `indexedBoxes` and the narration of N33 ("x and y are the same String object" / "two different"). The notes of Day 98 say in words what the picture would show, so they are right either way.
4. **No `import` in `functions` mode.** As in Stage 6 (`stage-06.md`, "Interpreter features", point 1), only the whole-file programs of Day 105 use `Arrays`.
5. **The exception messages (V13).** Day 97's Watch 3 ends with `StringIndexOutOfBoundsException`, Day 102's Watch 3 with `ArrayIndexOutOfBoundsException` at index -65, and Day 104's planted bug stops with `ArrayIndexOutOfBoundsException` on tests 1 and 3. The JDK's messages are given with each. The interpreter's must match them for V13.
6. **`append` chooses by type.** Day 106's `p3` and its mutant `adds-codes` need `append` to pick the overload by the argument's static type: `sb.append(c)` with a `char` writes the letter, `sb.append(c + 1)` writes the number `121`, as in Java. Day 106's Watch 3 shows the same difference with `println(c + n)`.
7. **Two `Op` steps on one line.** `sb.append(c).append(n);` makes two `Op` steps (rule 4.6, "wherever it sits in the expression"), and Day 106's Watch 3 puts a note on the second (line 7, hit 2). `new StringBuilder(w[i]).reverse().toString()` (Day 104's Write) makes one `Op`, for `reverse`.

All the visualizers named exist in `VISUALIZERS.md` (sections 4, 5, 6, 10 and 11). In code, `indexedBoxes` is built by M30 and `heapGraph` by M39 (point 3); `charGrid` and the others exist.

---

### Day 97 · `java-s07-l01` · A String is indexed characters

- **Concept.** A String is a row of characters numbered from 0, like the boxes of an array. `s.length()` is the number of characters; it has brackets, where an array's `length` has none. `s.charAt(i)` reads character i, a `char`, so the last one is `s.charAt(s.length() - 1)`. A loop from 0 while `i < s.length()` visits every character once; one more step goes past the end and stops the run with `StringIndexOutOfBoundsException`. Two `char`s compare with `==` and `!=`.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Strings.** New: `length()`, `charAt`, characters numbered from 0, a loop over the characters, going one past the end. Known: arrays and their boxes from 0 (Day 83), `char` (Day 4), counting in a loop (Day 20), methods (Stage 5).
- **Warm-up.** `java-s06-l01` item `p2` (Day 83: the last box is `a.length - 1`, for an array of any length).

**Watch**

Watch 1 · `w1` · The characters of a word, numbered from 0 (8 steps). Viz: indexedBoxes(s).

```java
public class Main {
    public static void main(String[] args) {
        String s = "code";
        System.out.println(s.length());
        System.out.println(s.charAt(0));
        System.out.println(s.charAt(2));
        char last = s.charAt(s.length() - 1);
        System.out.println(last);
    }
}
```

Output:

```text
4
c
d
e
```

Notes:
- line 3, hit 1: "A String is a row of characters, numbered from 0 like the boxes of an array."
- line 4, hit 1: "s.length() is 4, the number of characters. For a String, length has brackets."
- line 5, hit 1: "s.charAt(0) reads character 0, the first one: 'c'."
- line 7, hit 1: "The last character is number s.length() - 1, which is 3: 'e'."

Watch 2 · `w2` · A loop visits every character (17 steps). Viz: indexedBoxes(s; i), iterationTable(line 4: i).

```java
public class Main {
    public static void main(String[] args) {
        String s = "code";
        for (int i = 0; i < s.length(); i++) {
            System.out.println(i + " " + s.charAt(i));
        }
    }
}
```

Output:

```text
0 c
1 o
2 d
3 e
```

Notes:
- line 4, hit 1, event Declare: "i starts at 0, the first character."
- line 5, hit 3: "i is 2, so s.charAt(i) reads character 2: 'd'."
- line 4, hit last, event Condition: "i is 4, and 4 < 4 is false. There is no character 4, so the loop stops."

Watch 3 · `w3` · One change: <= goes one past the end (18 steps; `ends`: `crash:StringIndexOutOfBoundsException`). Viz: indexedBoxes(s; i), iterationTable(line 4: i).

```java
public class Main {
    public static void main(String[] args) {
        String s = "code";
        for (int i = 0; i <= s.length(); i++) {
            System.out.println(i + " " + s.charAt(i));
        }
    }
}
```

Output, then the crash:

```text
0 c
1 o
2 d
3 e
```

It stops with `StringIndexOutOfBoundsException` ("Index 4 out of bounds for length 4") on line 5.

Notes:
- line 4, hit 5, event Condition: "i is 4, and 4 <= 4 is true, so the loop runs once more."
- line 5, hit 1, event Throw: "There is no character 4. charAt(4) stops the run with StringIndexOutOfBoundsException."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 6 steps. Viz: indexedBoxes(w). Practises: characters numbered from 0; `length()` against the last character.

```java
public class Main {
    public static void main(String[] args) {
        String w = "planet";
        char a = w.charAt(2);
        char b = w.charAt(w.length() - 1);
        System.out.println(w.length() + " " + a + b);
    }
}
```

Answer: `6 at`.

Wrong answer 1: `6 lt`. Why: "The characters are numbered from 0: p is 0, l is 1 and a is 2." Replay line 4, hit 1.

Wrong answer 2: `5 at`. Why: "length() counts the characters: there are 6. The last one is number 5." Replay line 6, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`; 37 steps. Viz: indexedBoxes(s; i), iterationTable(line 5: i, n). Practises: reading two characters in one round and comparing them with `==`; a loop that stops one before the end because it reads `i + 1`.

```java
public class Main {
    public static void main(String[] args) {
        String s = "bookkeeper";
        int n = 0;
        for (int i = 0; i < s.length() - 1; i++) {
            if (s.charAt(i) == s.charAt(i + 1)) {
                n++;
            }
        }
        System.out.println(n);
    }
}
```

Answer: `3`.

Wrong answer 1: `0`. Why: "charAt gives back a char, and == on two chars compares the letters: o and o are the same." Replay line 7, hit 1.

Wrong answer 2: `6`. Why: "Each round compares a letter with the next one. Only oo, kk and ee are two equal letters side by side." Replay line 10, hit 1.

**Trace table**

`t1` · "One row each time line 7 runs. Write i and r right after it runs." Rows: each time line 7 runs (`line`) (4 rows, 20 steps). Columns: `i`, `r`. Given: the first row. Viz: indexedBoxes(a, b; i).

```java
public class Main {
    public static void main(String[] args) {
        String a = "java";
        String b = "code";
        String r = "";
        for (int i = 0; i < a.length(); i++) {
            r = r + a.charAt(i) + b.charAt(i);
        }
        System.out.println(r);
    }
}
```

| i | r |
|---|---|
| `0` | `"jc"` |
| `1` | `"jcao"` |
| `2` | `"jcaovd"` |
| `3` | `"jcaovdae"` |

Column why: `i`: "i is the number of the character. It is the same for both words: 0, 1, 2, 3." `r`: "Each round adds character i of a, then character i of b, to the end of r."

**Planted bug (Fix)**

Story: "count(s, c) should give back how many times the character c is in s. Its answer is sometimes one short." Viz: stackFrames, indexedBoxes(s; i).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int count(String s, char c) {
    int n = 0;
    for (int i = 1; i < s.length(); i++) {
        if (s.charAt(i) == c) {
            n++;
        }
    }
    return n;
}
```

Fixed: line 3 (`for (int i = 1; i < s.length(); i++) {`) becomes `for (int i = 0; i < s.length(); i++) {`.

The fixed code:

```java
static int count(String s, char c) {
    int n = 0;
    for (int i = 0; i < s.length(); i++) {
        if (s.charAt(i) == c) {
            n++;
        }
    }
    return n;
}
```

bugWhy: "The characters are numbered from 0, so starting at 1 skipped the first one. The loop must start at 0."

Tests:
Fix test 1: `count("banana", 'b')`. Driver:

```java
System.out.println(count("banana", 'b'));
```

Expected: `1`.
The planted bug prints `0`.

Fix test 2: `count("level", 'l')`. Driver:

```java
System.out.println(count("level", 'l'));
```

Expected: `2`.
The planted bug prints `1`.

Fix test 3: `count("abc", 'x')` [edge: c is not in s]. Driver:

```java
System.out.println(count("abc", 'x'));
```

Expected: `0`.
The planted bug passes this test.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(a, b; i), iterationTable(line 4: i, count).

Prompt (one line each, at most 50 characters):

```text
Write a method named differ. It is given two
words of the same length and gives back at how
many places their letters differ: 3 for
karolin and kathrin.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `differ("karolin", "kathrin")` [example]. Driver:

```java
System.out.println(differ("karolin", "kathrin"));
```

Expected: `3`.

Test 2: `differ("same", "same")` [edge: the same word twice]. Driver:

```java
System.out.println(differ("same", "same"));
```

Expected: `0`.

Test 3: `differ("", "")` [edge: two empty words]. Driver:

```java
System.out.println(differ("", ""));
```

Expected: `0`.

Test 4: `differ("a", "b")` [edge: one letter each]. Driver:

```java
System.out.println(differ("a", "b"));
```

Expected: `1`.

Test 5: `differ("cat", "bat")` [edge: only the first letters differ]. Driver:

```java
System.out.println(differ("cat", "bat"));
```

Expected: `1`.

Test 6: `differ("cat", "car")` [edge: only the last letters differ]. Driver:

```java
System.out.println(differ("cat", "car"));
```

Expected: `1`.

Test 7: `differ("1011101", "1001001")`. Driver:

```java
System.out.println(differ("1011101", "1001001"));
```

Expected: `2`.

Reference solution (the largest run is 32 steps):

```java
static int differ(String a, String b) {
    int count = 0;
    for (int i = 0; i < a.length(); i++) {
        if (a.charAt(i) != b.charAt(i)) {
            count++;
        }
    }
    return count;
}
```

Mutants (line numbers count the solution's lines from 1):

- `counts-same`: line 4: `!=` → `==`. Fails tests 1, 2, 4, 5, 6, 7. Why: "This counts the places where the letters are the same. Count the places where they differ."
- `starts-at-1`: line 3: `int i = 0` → `int i = 1`. Fails tests 4, 5. Why: "The first letters are never compared: the letters are numbered from 0."
- `stops-early`: line 3: `i < a.length()` → `i < a.length() - 1`. Fails tests 4, 6. Why: "The last letters are never compared. The last place is a.length() - 1, so go on while i < a.length()."
- `one-word`: line 4: `b.charAt(i)` → `a.charAt(i)`. Fails tests 1, 4, 5, 6, 7. Why: "Each letter of a is compared with itself, so nothing ever differs. Compare letter i of a with letter i of b."

Hint 1: "Go through the places from 0 to the last. At each place read the letter of both words, and add 1 to a count when they differ. Give the count back."

Hint 2 (the worked example): "karolin and kathrin. Place 0: k and k, the same. Place 1: a and a. Place 2: r and t differ, count 1. Place 3: o and h, count 2. Place 4: l and r, count 3. Places 5 and 6 are the same. Give back 3."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a loop over the places, from 0 while i < a.length() | w2, w3 (one past the end), p2, the Fix (starting at 1 skips one) |
| the same place i read in two words | the Trace (`a.charAt(i)` and `b.charAt(i)`) |
| two characters compared | p2 (`==` between two letters), the Fix (`==` with c) |
| a count in a method, given back | the Fix; plain use of Days 20 and 65 |

---

### Day 98 · `java-s07-l02` · Strings never change

- **Concept.** A String never changes. A method such as `toUpperCase` or `replace` gives back a new String and leaves the old one as it was, so nothing changes unless the result is stored (`s = s.toUpperCase()`). `+` makes a new String too. `==` on two Strings asks whether they are the same object; `equals` compares their characters. Java keeps one object for each literal text, so two literals `"hi"` are one object, but `new String("hi")` and text joined while the program runs are new objects. So text is compared with `equals`.
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Strings.** New: methods give back a new String; `==` against `equals` on Strings; one object per literal text; `new String(...)`. Known: `==` against `equals` on Integer objects (Day 11), arrays (Stage 6), comparing a character with the one before it (Day 97).
- **Warm-up.** `java-s01-l11` item `p2` (Day 11: `==` on two Integer objects holding 100, and on two holding 1000. It is not marked `warmupOk` yet: M35 marks it, see "Warm-ups").

**Watch**

Watch 1 · `w1` · toUpperCase gives back a new String (7 steps). Viz: heapGraph(showStrings).

```java
public class Main {
    public static void main(String[] args) {
        String s = "java";
        s.toUpperCase();
        System.out.println(s);
        String t = s.toUpperCase();
        System.out.println(t);
        System.out.println(s);
    }
}
```

Output:

```text
java
JAVA
java
```

Notes:
- line 5, hit 1: "s still holds "java". toUpperCase made a new String, and nothing kept it."
- line 6, hit 1: "This time the new String, "JAVA", is kept in t."
- line 8, hit 1: "s is still "java": a String never changes. s = s.toUpperCase() would point s at the new one."

Watch 2 · `w2` · == asks: is it the same object? (7 steps). Viz: heapGraph(showStrings).

```java
public class Main {
    public static void main(String[] args) {
        String a = "hi";
        String b = "hi";
        String c = new String("hi");
        System.out.println(a == b);
        System.out.println(a == c);
    }
}
```

Output:

```text
true
false
```

Notes:
- line 4, hit 1: "Java keeps one object for each literal text, so a and b point to the same "hi"."
- line 5, hit 1: "new String makes a new object that holds the same characters."
- line 6, hit 1: "a == b is true: a and b are one object."
- line 7, hit 1: "a == c is false: c is another object, even though the text is the same."

Watch 3 · `w3` · One change: equals compares the characters (7 steps). Viz: heapGraph(showStrings).

```java
public class Main {
    public static void main(String[] args) {
        String a = "hi";
        String b = "hi";
        String c = new String("hi");
        System.out.println(a == b);
        System.out.println(a.equals(c));
    }
}
```

Output:

```text
true
true
```

Notes:
- line 7, hit 1: "equals compares the characters, h and i against h and i: true. Compare text with equals."

**Predict**

`p1` · "replace('c', 'b') gives back the text with each c turned into b. What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 5 steps. Viz: heapGraph(showStrings). Practises: a method gives back a new String; the old one is unchanged unless the result is stored.

```java
public class Main {
    public static void main(String[] args) {
        String w = "cat";
        w.replace('c', 'b');
        String v = w.replace('t', 'r');
        System.out.println(w + " " + v);
    }
}
```

Answer: `cat car`.

Wrong answer 1: `bat bar`. Why: "replace gives back a new String. Line 4 did not keep it, so w is still cat." Replay line 6, hit 1.

Wrong answer 2: `cat cat`. Why: "v keeps the new String that replace gave back on line 5: car." Replay line 5, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`; 6 steps. Viz: heapGraph(showStrings). Practises: text joined while the program runs is a new object: `==` is false, `equals` is true.

```java
public class Main {
    public static void main(String[] args) {
        String a = "sun";
        String b = "s";
        String c = b + "un";
        System.out.println((a == c) + " " + a.equals(c));
    }
}
```

Answer: `false true`.

Wrong answer 1: `true true`. Why: "c is joined while the program runs, so it is a new object. == asks for the same object: false." Replay line 6, hit 1.

Wrong answer 2: `false false`. Why: "equals compares the characters. Both are s, u, n, so it is true." Replay line 6, hit 1.

`p3` · "What does this print?" Asks the output; input `text`, review `w3`; 21 steps. Viz: indexedBoxes(w; i), iterationTable(line 5: i, out). Practises: each word compared with the word just before it, from box 1, with `equals`.

```java
public class Main {
    public static void main(String[] args) {
        String[] w = {"a", "a", "b", "b", "a"};
        String out = w[0];
        for (int i = 1; i < w.length; i++) {
            if (!w[i].equals(w[i - 1])) {
                out = out + w[i];
            }
        }
        System.out.println(out);
    }
}
```

Answer: `aba`.

Wrong answer 1: `ab`. Why: "Each word is compared only with the one just before it. The last a comes after a b, so it is kept." Replay line 7, hit 2.

Wrong answer 2: `aabba`. Why: "A word that equals the one before it is skipped: the second a and the second b." Replay line 6, hit 1, event Condition.

**Trace table**

`t1` · "One row each time line 6 runs. Write i, s and t right after it runs." Rows: each time line 6 runs (`line`) (3 rows, 16 steps). Columns: `i`, `s`, `t`. Given: the first row. Viz: heapGraph(showStrings), iterationTable(line 5: i, s, t).

```java
public class Main {
    public static void main(String[] args) {
        String s = "ab";
        String t = s;
        for (int i = 0; i < 3; i++) {
            s = s + i;
        }
        System.out.println(s + " " + t);
    }
}
```

| i | s | t |
|---|---|---|
| `0` | `"ab0"` | `"ab"` |
| `1` | `"ab01"` | `"ab"` |
| `2` | `"ab012"` | `"ab"` |

Column why: `i`: "i counts the rounds: 0, 1, 2." `s`: "Each round s points to a new String: the old text with i on the end." `t`: "t still points to "ab". s + i made new Strings for s; "ab" itself never changed."

**Planted bug (Fix)**

Story: "shout(s) should give back s in capital letters with ! on the end: shout("hi") is HI!. Its small letters stay small." Viz: stackFrames, heapGraph(showStrings).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static String shout(String s) {
    s.toUpperCase();
    return s + "!";
}
```

Fixed: line 2 (`s.toUpperCase();`) becomes `s = s.toUpperCase();`.

The fixed code:

```java
static String shout(String s) {
    s = s.toUpperCase();
    return s + "!";
}
```

bugWhy: "toUpperCase gives back a new String and does not change s. Store what it gives back: s = s.toUpperCase()."

Tests:
Fix test 1: `shout("hi")`. Driver:

```java
System.out.println(shout("hi"));
```

Expected: `HI!`.
The planted bug prints `hi!`.

Fix test 2: `shout("OK")` [edge: already in capitals]. Driver:

```java
System.out.println(shout("OK"));
```

Expected: `OK!`.
The planted bug passes this test.

Fix test 3: `shout("Go on")`. Driver:

```java
System.out.println(shout("Go on"));
```

Expected: `GO ON!`.
The planted bug prints `Go on!`.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(words; i).

Prompt (one line each, at most 50 characters):

```text
Write a method named repeats. It is given an
array of words and gives back how many words
are the same as the word just before them: 2
for go go stop stop.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `repeats({"go", "go", "stop", "stop"})` [example]. Driver:

```java
String[] w = {"go", "go", "stop", "stop"};
System.out.println(repeats(w));
```

Expected: `2`.

Test 2: `repeats({"hi"})` [edge: one word]. Driver:

```java
String[] w = {"hi"};
System.out.println(repeats(w));
```

Expected: `0`.

Test 3: `repeats({})` [edge: no words]. Driver:

```java
String[] w = {};
System.out.println(repeats(w));
```

Expected: `0`.

Test 4: `repeats({"ab", new String("ab"), new String("ab")})` [edge: words made while the program runs]. Driver:

```java
String[] w = {"ab", new String("ab"), new String("ab")};
System.out.println(repeats(w));
```

Expected: `2`.

Test 5: `repeats({"a", "b", "a", "b"})`. Driver:

```java
String[] w = {"a", "b", "a", "b"};
System.out.println(repeats(w));
```

Expected: `0`.

Test 6: `repeats({"x", "x", "x"})`. Driver:

```java
String[] w = {"x", "x", "x"};
System.out.println(repeats(w));
```

Expected: `2`.

Reference solution (the largest run is 20 steps):

```java
static int repeats(String[] words) {
    int n = 0;
    for (int i = 1; i < words.length; i++) {
        if (words[i].equals(words[i - 1])) {
            n++;
        }
    }
    return n;
}
```

Mutants (line numbers count the solution's lines from 1):

- `uses-==`: line 4: `words[i].equals(words[i - 1])` → `words[i] == words[i - 1]`. Fails test 4. Why: "== asks whether two words are one object, and words made while the program runs are new objects. Compare the text with equals."
- `compares-first`: line 4: `words[i - 1]` → `words[0]`. Fails tests 1, 5. Why: "Each word was compared with the first word. Compare it with the word just before it, in box i - 1."
- `stops-early`: line 3: `i < words.length` → `i < words.length - 1`. Fails tests 1, 4, 6. Why: "The last word was never compared with the one before it. Go on while i < words.length."
- `counts-different`: line 4: `if (words[i]` → `if (!words[i]`. Fails tests 1, 4, 5, 6. Why: "This counts the words that differ from the one before. Count the ones that are the same."

Hint 1: "Start at the second word. Compare each word with the one before it using equals, and add 1 to a count when they are the same. Give the count back."

Hint 2 (the worked example): "go go stop stop. Word 1, go, is the same as word 0, go: count 1. Word 2, stop, is not the same as go. Word 3, stop, is the same as stop: count 2. Give back 2."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the text of two words compared with `equals`, not `==` | w3, p2 (a word joined while the program runs), p3 |
| each word against the word just before it: from box 1, box i - 1 | p3 |
| a count over an array, given back | plain use (Days 84 and 88) |

---

### Day 99 · `java-s07-l03` · The core methods

- **Concept.** `s.substring(a, b)` gives back the characters from place a up to, but not including, place b: `b - a` of them. `s.substring(a)` goes from a to the end. `s.indexOf(x)` gives back the place of the first x, a char or a String, or -1 when x is not in s, and `contains` answers whether it is there. `a.compareTo(b)` compares two words letter by letter: below 0 when a comes first in a dictionary, 0 when they are equal, above 0 when a comes after.
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Strings.** New: `substring` with one and with two numbers, `indexOf` and its -1, `contains`, `compareTo`. Known: `charAt` and places from 0 (Day 97), a method gives back a new String (Day 98).
- **Warm-up.** `java-s07-l01` item `p1` (Day 97: characters numbered from 0, and the last one).

**Watch**

Watch 1 · `w1` · substring: from a up to, not including, b (8 steps). Viz: indexedBoxes(s; cut).

```java
public class Main {
    public static void main(String[] args) {
        String s = "sunflower";
        int cut = 3;
        String a = s.substring(0, cut);
        String b = s.substring(cut);
        System.out.println(a + " " + b);
        System.out.println(s.substring(3, 7).length());
    }
}
```

Output:

```text
sun flower
4
```

Notes:
- line 5, hit 1: "substring(0, 3) takes characters 0, 1 and 2: "sun". Place 3 is left out."
- line 6, hit 1: "substring(3) takes from character 3 to the end: "flower"."
- line 8, hit 1: "From 3 up to 7 is 7 - 3 = 4 characters: "flow"."

Watch 2 · `w2` · One change: indexOf finds the place to cut (8 steps). Viz: indexedBoxes(s; cut).

```java
public class Main {
    public static void main(String[] args) {
        String s = "sunflower";
        int cut = s.indexOf('f');
        String a = s.substring(0, cut);
        String b = s.substring(cut);
        System.out.println(a + " " + b);
        System.out.println(s.substring(3, 7).length());
    }
}
```

Output:

```text
sun flower
4
```

Notes:
- line 4, hit 1: "indexOf('f') looks for the first 'f' and gives back its place: 3."
- line 7, hit 1: "The same cut as before, but found, not typed in, so it works for other words too."

Watch 3 · `w3` · Not there, and dictionary order (8 steps). Viz: indexedBoxes(s).

```java
public class Main {
    public static void main(String[] args) {
        String s = "sunflower";
        System.out.println(s.indexOf('z'));
        System.out.println(s.contains("flow"));
        System.out.println("bat".compareTo("cat"));
        System.out.println("cat".compareTo("bat"));
        System.out.println("cat".compareTo("cat"));
    }
}
```

Output:

```text
-1
true
-1
1
0
```

Notes:
- line 4, hit 1: "There is no 'z' in s, so indexOf gives back -1. Check for -1 before using a place."
- line 5, hit 1: "contains answers true or false: "flow" is in s."
- line 6, hit 1: "compareTo is below 0: bat comes before cat in a dictionary."
- line 8, hit 1: "Equal words give 0."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 6 steps. Viz: indexedBoxes(s). Practises: `substring(a, b)` leaves place b out; `substring(a)` goes to the end.

```java
public class Main {
    public static void main(String[] args) {
        String s = "keyboard";
        String a = s.substring(2, 5);
        String b = s.substring(5);
        System.out.println(a + " " + b + " " + a.length());
    }
}
```

Answer: `ybo ard 3`.

Wrong answer 1: `yboa ard 4`. Why: "The end, 5, is left out: substring(2, 5) is characters 2, 3 and 4." Replay line 4, hit 1.

Wrong answer 2: `eyb ard 3`. Why: "The characters are numbered from 0: k is 0, e is 1 and y is 2." Replay line 4, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`; 7 steps. Viz: indexedBoxes(t; k). Practises: the part before a place found with `indexOf`, and the part after it with `k + 1`, which leaves the found character out.

```java
public class Main {
    public static void main(String[] args) {
        String t = "10:45";
        int k = t.indexOf(':');
        String h = t.substring(0, k);
        String m = t.substring(k + 1);
        System.out.println("[" + h + "][" + m + "]");
    }
}
```

Answer: `[10][45]`.

Wrong answer 1: `[10][:45]`. Why: "k is the place of the colon, 2. substring(k + 1) starts just after it." Replay line 6, hit 1.

Wrong answer 2: `[10:][45]`. Why: "substring(0, k) stops before place k, so the colon is left out." Replay line 5, hit 1.

`p3` · "What does this print?" Asks the output; input `text`, review `w3`; 6 steps. Viz: indexedBoxes(a, b). Practises: `compareTo` goes letter by letter, not by length.

```java
public class Main {
    public static void main(String[] args) {
        String a = "pear";
        String b = "peach";
        if (a.compareTo(b) < 0) {
            System.out.println(a);
        } else {
            System.out.println(b);
        }
    }
}
```

Answer: `peach`.

Wrong answer 1: `pear`. Why: "Words are compared letter by letter, not by length. At place 3, c comes before r, so peach comes first." Replay line 5, hit 1, event Condition.

**Trace table**

`t1` · "One row each time line 7 runs. Write s and k right after it runs." Rows: each time line 7 runs (`line`) (3 rows, 15 steps). Columns: `s`, `k`. Given: the first row. Viz: indexedBoxes(s; k), iterationTable(line 5: s, k).

```java
public class Main {
    public static void main(String[] args) {
        String s = "a,bb,ccc,d";
        int k = s.indexOf(',');
        while (k != -1) {
            s = s.substring(k + 1);
            k = s.indexOf(',');
        }
        System.out.println(s);
    }
}
```

| s | k |
|---|---|
| `"bb,ccc,d"` | `2` |
| `"ccc,d"` | `3` |
| `"d"` | `-1` |

Column why: `s`: "s.substring(k + 1) keeps what comes after the comma, so s loses its first part each round." `k`: "k is the place of the first comma in the new s, or -1 when none is left."

**Planted bug (Fix)**

Story: "before(s, c) should give back the part of s before the first c, or all of s when c is not in s." Viz: stackFrames, indexedBoxes(s; k).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static String before(String s, char c) {
    int k = s.indexOf(c);
    if (k > 0) {
        return s.substring(0, k);
    }
    return s;
}
```

Fixed: line 3 (`if (k > 0) {`) becomes `if (k >= 0) {`.

The fixed code:

```java
static String before(String s, char c) {
    int k = s.indexOf(c);
    if (k >= 0) {
        return s.substring(0, k);
    }
    return s;
}
```

bugWhy: "-1 means not there, but 0 is a real place: the first character. k > 0 missed it, so test k >= 0."

Tests:
Fix test 1: `before("ab-cd", '-')`. Driver:

```java
System.out.println("[" + before("ab-cd", '-') + "]");
```

Expected: `[ab]`.
The planted bug passes this test.

Fix test 2: `before("-x", '-')` [edge: c is the first character]. Driver:

```java
System.out.println("[" + before("-x", '-') + "]");
```

Expected: `[]`.
The planted bug prints `[-x]`.

Fix test 3: `before("abc", '-')` [edge: c is not in s]. Driver:

```java
System.out.println("[" + before("abc", '-') + "]");
```

Expected: `[abc]`.
The planted bug passes this test.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(s; k).

Prompt (one line each, at most 50 characters):

```text
Write a method named swap. It is given a text.
Give back the part after the first -, then -,
then the part before: ice-cream gives cream-ice.
A text with no - comes back as it is.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `swap("ice-cream")` [example]. Driver:

```java
System.out.println(swap("ice-cream"));
```

Expected: `cream-ice`.

Test 2: `swap("hello")` [edge: no dash]. Driver:

```java
System.out.println(swap("hello"));
```

Expected: `hello`.

Test 3: `swap("-up")` [edge: the dash comes first]. Driver:

```java
System.out.println(swap("-up"));
```

Expected: `up-`.

Test 4: `swap("up-")` [edge: the dash comes last]. Driver:

```java
System.out.println(swap("up-"));
```

Expected: `-up`.

Test 5: `swap("a-b-c")` [edge: two dashes]. Driver:

```java
System.out.println(swap("a-b-c"));
```

Expected: `b-c-a`.

Test 6: `swap("x-y")`. Driver:

```java
System.out.println(swap("x-y"));
```

Expected: `y-x`.

Reference solution (the largest run is 7 steps):

```java
static String swap(String s) {
    int k = s.indexOf('-');
    if (k >= 0) {
        return s.substring(k + 1) + "-" + s.substring(0, k);
    }
    return s;
}
```

Mutants (line numbers count the solution's lines from 1):

- `keeps-dash`: line 4: `s.substring(k + 1)` → `s.substring(k)`. Fails tests 1, 3, 4, 5, 6. Why: "The part after starts with the dash, so there are two dashes. Start one place after the dash: k + 1."
- `above-0`: line 3: `k >= 0` → `k > 0`. Fails test 3. Why: "A dash at place 0 was missed. -1 means no dash; 0 is the first place, so test k >= 0."
- `no-dash`: line 4: ` + "-" + ` → ` + `. Fails tests 1, 3, 4, 5, 6. Why: "The two parts came back with no dash between them. Put - between the part after and the part before."
- `last-dash`: line 2: `indexOf` → `lastIndexOf`. Fails test 5. Why: "The text was cut at the last dash. Cut it at the first one: indexOf."
- `same-order`: line 4: `s.substring(k + 1) + "-" + s.substring(0, k)` → `s.substring(0, k) + "-" + s.substring(k + 1)`. Fails tests 1, 3, 4, 5, 6. Why: "The parts came back in the same order, so nothing moved. The part after the dash goes first."

Hint 1: "Find the place of the first dash. If there is one, give back the part after it, a dash, then the part before it. If there is none, give back the text as it is."

Hint 2 (the worked example): "ice-cream: the dash is at place 3. The part before is places 0 to 2: ice. The part after starts at place 4: cream. Give back cream, a dash, then ice: cream-ice."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the place of the dash: `indexOf` | w2, p2, the Trace |
| the part before: `substring(0, k)`; the part after: `substring(k + 1)`, which leaves the dash out | p2 (`[10][45]`), the Trace (`substring(k + 1)`) |
| -1 when there is no dash, and 0 is a real place: test `k >= 0` | w3, the Fix (`k > 0` missed place 0), the Trace (k is -1 at the end) |
| the two parts joined in the other order | plain use (joining text with `+`, Stage 1) |

---

### Day 100 · `java-s07-l04` · StringBuilder

- **Concept.** A StringBuilder holds text that can change. `append(x)` adds x to the end, `insert(i, x)` puts x in at place i, `setCharAt(i, c)` changes character i, `deleteCharAt(i)` takes character i out, and `reverse()` turns the text round. `toString()` gives back its text as a String. Building text in a loop with `s = s + x` makes a new String every round; a StringBuilder changes one object.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Strings.** New: `StringBuilder`, `append`, `insert`, `setCharAt`, `deleteCharAt`, `reverse`, `toString`. Known: a String never changes (Day 98), `charAt` and `length()` (Day 97), a loop whose check is false at the start (Day 13).
- **Warm-up.** `java-s07-l02` item `p1` (Day 98: replace gives back a new String, and w stays as it was).

**Watch**

Watch 1 · `w1` · A String in a loop: a new String every round (18 steps). Viz: iterationTable(line 4: i, s), heapGraph(showStrings).

```java
public class Main {
    public static void main(String[] args) {
        String s = "";
        for (int i = 1; i <= 4; i++) {
            s = s + i;
        }
        System.out.println(s);
    }
}
```

Output:

```text
1234
```

Notes:
- line 5, hit 1: "s + i makes a new String, "1", and s now points to it."
- line 5, hit 2: "Another new String, "12". The String "1" is left behind, unused."
- line 7, hit 1: "Four rounds made four new Strings. Only the last one is kept."

Watch 2 · `w2` · One change: a StringBuilder changes in place (18 steps). Viz: indexedBoxes(sb), iterationTable(line 4: i).

```java
public class Main {
    public static void main(String[] args) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 4; i++) {
            sb.append(i);
        }
        System.out.println(sb);
    }
}
```

Output:

```text
1234
```

Notes:
- line 3, hit 1: "An empty StringBuilder: one object whose text can change."
- line 5, hit 1, event Op: "append(1) adds 1 to the end of the same StringBuilder. No new object is made."
- line 7, hit 1: "One object, changed four times. println prints its text: 1234."

Watch 3 · `w3` · Changing text in the middle (9 steps). Viz: indexedBoxes(sb).

```java
public class Main {
    public static void main(String[] args) {
        StringBuilder sb = new StringBuilder("code");
        sb.insert(0, "my ");
        sb.setCharAt(3, 'C');
        sb.deleteCharAt(2);
        sb.reverse();
        String s = sb.toString();
        System.out.println(s);
    }
}
```

Output:

```text
edoCym
```

Notes:
- line 4, hit 1: "insert(0, "my ") puts the text in at place 0: "my code"."
- line 5, hit 1: "setCharAt(3, 'C') changes character 3, the c, into C."
- line 6, hit 1: "deleteCharAt(2) takes out character 2, the space: "myCode"."
- line 8, hit 1: "reverse turned it round. toString gives back its text as a String: "edoCym"."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 7 steps. Viz: indexedBoxes(sb). Practises: `append` and `insert` change one StringBuilder; `length()` is read when its line runs.

```java
public class Main {
    public static void main(String[] args) {
        StringBuilder sb = new StringBuilder("ab");
        sb.append("c");
        sb.insert(0, "x");
        sb.append(sb.length());
        System.out.println(sb);
    }
}
```

Answer: `xabc4`.

Wrong answer 1: `xabc3`. Why: "sb.length() is read after the insert: x, a, b and c are 4 characters." Replay line 6, hit 1.

Wrong answer 2: `abcx4`. Why: "insert(0, "x") puts x in at place 0, the front." Replay line 5, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`; 16 steps. Viz: indexedBoxes(s; i), iterationTable(line 5: i, r). Practises: a loop that stops a number of places before the end: `i < s.length() - 2`.

```java
public class Main {
    public static void main(String[] args) {
        String s = "lemon";
        String r = "";
        for (int i = 0; i < s.length() - 2; i++) {
            r = r + s.charAt(i);
        }
        System.out.println(r);
    }
}
```

Answer: `lem`.

Wrong answer 1: `le`. Why: "s.length() - 2 is 3, so i goes 0, 1 and 2: three characters." Replay line 6, hit 3.

Wrong answer 2: `lemo`. Why: "The loop stops when i reaches s.length() - 2, which is 3. Places 3 and 4 are left out." Replay line 5, hit last, event Condition.

**Trace table**

`t1` · "One row each time line 5 runs. Write i and sb right after it runs." Rows: each time line 5 runs (`line`) (3 rows, 15 steps). Columns: `i`, `sb`. Given: the first row. Viz: indexedBoxes(sb; i), iterationTable(line 4: i).

```java
public class Main {
    public static void main(String[] args) {
        StringBuilder sb = new StringBuilder("banana!");
        for (int i = 1; i < sb.length(); i += 2) {
            sb.setCharAt(i, '_');
        }
        System.out.println(sb);
    }
}
```

| i | sb |
|---|---|
| `1` | `"b_nana!"` |
| `3` | `"b_n_na!"` |
| `5` | `"b_n_n_!"` |

Column why: `i`: "i goes up by 2: 1, 3, 5. It stops when it is not below sb.length(), 7." `sb`: "setCharAt changes one character of the same StringBuilder: the one at place i."

**Planted bug (Fix)**

Story: "fill(s, c) should give back s with every space turned into c: fill("a b", '_') is a_b. The spaces are still there." Viz: stackFrames, indexedBoxes(sb; i).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static String fill(String s, char c) {
    StringBuilder sb = new StringBuilder(s);
    for (int i = 0; i < sb.length(); i++) {
        if (sb.charAt(i) == ' ') {
            sb.setCharAt(i, c);
        }
    }
    return s;
}
```

Fixed: line 8 (`return s;`) becomes `return sb.toString();`.

The fixed code:

```java
static String fill(String s, char c) {
    StringBuilder sb = new StringBuilder(s);
    for (int i = 0; i < sb.length(); i++) {
        if (sb.charAt(i) == ' ') {
            sb.setCharAt(i, c);
        }
    }
    return sb.toString();
}
```

bugWhy: "The changes were made in sb. s is a String, and a String never changes. Give back the text of sb: sb.toString()."

Tests:
Fix test 1: `fill("a b c", '_')`. Driver:

```java
System.out.println(fill("a b c", '_'));
```

Expected: `a_b_c`.
The planted bug prints `a b c`.

Fix test 2: `fill("ab", '_')` [edge: no spaces]. Driver:

```java
System.out.println(fill("ab", '_'));
```

Expected: `ab`.
The planted bug passes this test.

Fix test 3: `fill(" x ", '.')` [edge: spaces at both ends]. Driver:

```java
System.out.println(fill(" x ", '.'));
```

Expected: `.x.`.
The planted bug prints ` x`.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(sb; i), iterationTable(line 4: i).

Prompt (one line each, at most 50 characters):

```text
Write a method named hide. It is given a text
and a number k. Give back the text with every
character but the last k turned into *:
12345678 with k 4 gives ****5678.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `hide("12345678", 4)` [example]. Driver:

```java
System.out.println(hide("12345678", 4));
```

Expected: `****5678`.

Test 2: `hide("abc", 0)` [edge: k is 0]. Driver:

```java
System.out.println(hide("abc", 0));
```

Expected: `***`.

Test 3: `hide("abc", 3)` [edge: k is the length]. Driver:

```java
System.out.println(hide("abc", 3));
```

Expected: `abc`.

Test 4: `hide("ab", 5)` [edge: k is more than the length]. Driver:

```java
System.out.println(hide("ab", 5));
```

Expected: `ab`.

Test 5: `hide("", 2)` [edge: an empty text]. Driver:

```java
System.out.println(hide("", 2));
```

Expected: nothing.

Test 6: `hide("secret", 1)`. Driver:

```java
System.out.println(hide("secret", 1));
```

Expected: `*****t`.

Reference solution (the largest run is 23 steps):

```java
static String hide(String s, int k) {
    StringBuilder sb = new StringBuilder(s);
    for (int i = 0; i < s.length() - k; i++) {
        sb.setCharAt(i, '*');
    }
    return sb.toString();
}
```

Mutants (line numbers count the solution's lines from 1):

- `returns-s`: line 6: `sb.toString()` → `s`. Fails tests 1, 2, 6. Why: "The text came back unchanged: the stars went into sb, and s never changes. Give back the text of sb."
- `one-less`: line 3: `i < s.length() - k` → `i < s.length() - k - 1`. Fails tests 1, 2, 6. Why: "One character too few was hidden. Hide every place before the last k: go on while i < s.length() - k."
- `keeps-first`: line 3: `int i = 0` → `int i = 1`. Fails tests 1, 2, 6. Why: "The first character was never hidden: the places start at 0."

Hint 1: "Make a StringBuilder from the text. Turn each character into * with setCharAt, from place 0 up to, but not including, place length - k. Give back its text."

Hint 2 (the worked example): "12345678 with k 4: the length is 8, and 8 - 4 = 4. Places 0, 1, 2 and 3 become stars. Places 4 to 7 keep 5678. Give back ****5678."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a StringBuilder made from the text, changed with `setCharAt` | w3, the Trace, the Fix |
| the loop stops k places before the end: `i < s.length() - k` | p2 (`s.length() - 2`) |
| the answer is the builder's text: `toString` | w3, the Fix (`return s` gave back the old text) |
| k as big as the length or more: the loop does not run | plain use: a loop whose check is false at the start runs 0 times (Day 13) |

---

### Day 101 · `java-s07-l05` · Reverse and palindrome

- **Concept.** Reading a String from its last place down to 0 gives it backwards. A palindrome reads the same both ways. Two places, i from the front and j from the back, compare the two ends and move in together, i up and j down, while i < j; the middle letter of an odd length has no partner. The check can stop at the first pair that differs.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Strings.** New: a String read backwards, two places moving in on one String. Known: two pointers on an array (Days 89 and 90), `charAt` (Day 97), `StringBuilder` (Day 100).
- **Warm-up.** `java-s06-l07` item `p1` (Day 89: the two pointers stop at the middle; going on swaps every pair back. It is not marked `warmupOk` in `stage-06.md`: M32 marks it, see "Warm-ups").

**Watch**

Watch 1 · `w1` · Reading a word backwards (22 steps). Viz: indexedBoxes(s; i), iterationTable(line 5: i, r).

```java
public class Main {
    public static void main(String[] args) {
        String s = "stone";
        String r = "";
        for (int i = s.length() - 1; i >= 0; i--) {
            r = r + s.charAt(i);
        }
        System.out.println(r);
    }
}
```

Output:

```text
enots
```

Notes:
- line 5, hit 1, event Declare: "i starts at the last place, s.length() - 1, which is 4."
- line 6, hit 1: "Character 4, 'e', goes into r first."
- line 5, hit last, event Condition: "i is -1. Place 0 was the first one, so the loop stops."

Watch 2 · `w2` · Two places move in from both ends (13 steps). Viz: indexedBoxes(s; i, j).

```java
public class Main {
    public static void main(String[] args) {
        String s = "level";
        int i = 0;
        int j = s.length() - 1;
        while (i < j && s.charAt(i) == s.charAt(j)) {
            i++;
            j--;
        }
        System.out.println(i >= j);
    }
}
```

Output:

```text
true
```

Notes:
- line 6, hit 1, event Condition: "i is at the first letter and j at the last. Both are l, so the two move in."
- line 6, hit 3, event Condition: "i and j are both 2: they met in the middle. i < j is false, so the loop ends."
- line 10, hit 1: "Every pair matched before they met: level is a palindrome."

Watch 3 · `w3` · One change: a word that is not a palindrome (7 steps). Viz: indexedBoxes(s; i, j).

```java
public class Main {
    public static void main(String[] args) {
        String s = "lever";
        int i = 0;
        int j = s.length() - 1;
        while (i < j && s.charAt(i) == s.charAt(j)) {
            i++;
            j--;
        }
        System.out.println(i >= j);
    }
}
```

Output:

```text
false
```

Notes:
- line 6, hit 1, event Condition: "l and r differ, so the loop stops at once, with i still below j."
- line 10, hit 1: "i >= j is false: lever is not a palindrome."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 16 steps. Viz: indexedBoxes(s; i), iterationTable(line 5: i, r). Practises: a loop that counts down from the last place, and where it stops.

```java
public class Main {
    public static void main(String[] args) {
        String s = "drawer";
        String r = "";
        for (int i = s.length() - 1; i >= 3; i--) {
            r = r + s.charAt(i);
        }
        System.out.println(r);
    }
}
```

Answer: `rew`.

Wrong answer 1: `wer`. Why: "The loop starts at the last place and goes down, so r gets r first, then e, then w." Replay line 6, hit 1.

Wrong answer 2: `rewa`. Why: "The loop stops when i goes below 3: places 5, 4 and 3 only." Replay line 5, hit last, event Condition.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 20 steps. Viz: indexedBoxes(s; i, j), iterationTable(line 7: i, j, rounds). Practises: a count inside the loop that moves both places; the middle letter of an odd length has no partner.

```java
public class Main {
    public static void main(String[] args) {
        String s = "rotator";
        int i = 0;
        int j = s.length() - 1;
        int rounds = 0;
        while (i < j) {
            rounds++;
            i++;
            j--;
        }
        System.out.println(rounds + " " + s.charAt(i));
    }
}
```

Answer: `3 a`.

Wrong answer 1: `7 r`. Why: "The two places move in together, one pair a round. 7 letters make 3 pairs." Replay line 12, hit 1.

Wrong answer 2: `3 t`. Why: "After 3 rounds, i and j are both 3, the middle: the letter a." Replay line 12, hit 1.

**Trace table**

`t1` · "One row each time line 11 runs. Write i, j and sb right after it runs." Rows: each time line 11 runs (`line`) (3 rows, 25 steps). Columns: `i`, `j`, `sb`. Given: the first row. Viz: indexedBoxes(sb; i, j).

```java
public class Main {
    public static void main(String[] args) {
        StringBuilder sb = new StringBuilder("planet");
        int i = 0;
        int j = sb.length() - 1;
        while (i < j) {
            char t = sb.charAt(i);
            sb.setCharAt(i, sb.charAt(j));
            sb.setCharAt(j, t);
            i++;
            j--;
        }
        System.out.println(sb);
    }
}
```

| i | j | sb |
|---|---|---|
| `1` | `4` | `"tlanep"` |
| `2` | `3` | `"teanlp"` |
| `3` | `2` | `"tenalp"` |

Column why: `i`: "i moves up one place each round, from the front." `j`: "j starts at the last place, 5, and moves down one place each round." `sb`: "Each round swaps the characters at i and j of the same StringBuilder."

**Planted bug (Fix)**

Story: "isPal(s) should answer whether s reads the same from both ends. It says false for some words that do." Viz: stackFrames, indexedBoxes(s; i, j).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static boolean isPal(String s) {
    int i = 0;
    int j = s.length() - 1;
    while (i < j) {
        if (s.charAt(i) != s.charAt(j)) {
            return false;
        }
        i++;
    }
    return true;
}
```

Fixed: a line `j--;` is added after line 8 (`i++;`).

The fixed code:

```java
static boolean isPal(String s) {
    int i = 0;
    int j = s.length() - 1;
    while (i < j) {
        if (s.charAt(i) != s.charAt(j)) {
            return false;
        }
        i++;
        j--;
    }
    return true;
}
```

bugWhy: "Only i moved, so every letter was compared with the last one. Both places must move in: j-- after i++."

Tests:
Fix test 1: `isPal("level")`. Driver:

```java
System.out.println(isPal("level"));
```

Expected: `true`.
The planted bug prints `false`.

Fix test 2: `isPal("abca")`. Driver:

```java
System.out.println(isPal("abca"));
```

Expected: `false`.
The planted bug passes this test.

Fix test 3: `isPal("x")` [edge: one letter]. Driver:

```java
System.out.println(isPal("x"));
```

Expected: `true`.
The planted bug passes this test.

Fix test 4: `isPal("noon")`. Driver:

```java
System.out.println(isPal("noon"));
```

Expected: `true`.
The planted bug prints `false`.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(s; i, j), iterationTable(line 6: i, j, count).

Prompt (one line each, at most 50 characters):

```text
Write a method named fixes. It is given a word
and gives back how many letters must change
to make it a palindrome: rover needs 1.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `fixes("rover")` [example]. Driver:

```java
System.out.println(fixes("rover"));
```

Expected: `1`.

Test 2: `fixes("level")` [edge: a palindrome already]. Driver:

```java
System.out.println(fixes("level"));
```

Expected: `0`.

Test 3: `fixes("")` [edge: an empty word]. Driver:

```java
System.out.println(fixes(""));
```

Expected: `0`.

Test 4: `fixes("x")` [edge: one letter]. Driver:

```java
System.out.println(fixes("x"));
```

Expected: `0`.

Test 5: `fixes("ab")` [edge: two letters]. Driver:

```java
System.out.println(fixes("ab"));
```

Expected: `1`.

Test 6: `fixes("abcdef")`. Driver:

```java
System.out.println(fixes("abcdef"));
```

Expected: `3`.

Test 7: `fixes("java")`. Driver:

```java
System.out.println(fixes("java"));
```

Expected: `2`.

Reference solution (the largest run is 24 steps):

```java
static int fixes(String s) {
    int count = 0;
    int i = 0;
    int j = s.length() - 1;
    while (i < j) {
        if (s.charAt(i) != s.charAt(j)) {
            count++;
        }
        i++;
        j--;
    }
    return count;
}
```

Mutants (line numbers count the solution's lines from 1):

- `stops-at-first`: line 7: `count++;` → `return 1;`. Fails tests 6, 7. Why: "This answers 1 as soon as one pair differs. Go on to the middle and count every pair that differs."
- `counts-same`: line 6: `!=` → `==`. Fails tests 2, 5, 6, 7. Why: "This counts the pairs that are already the same. Count the pairs whose letters differ."
- `counts-twice`: line 5: `i < j` → `j >= 0`. Fails tests 1, 5, 6, 7. Why: "Every pair was counted twice: the places went on past the middle. Stop when i and j meet."
- `only-i-moves`: line 10: `j--;` removed. Fails tests 1, 2, 6. Why: "Only i moved, so every letter was compared with the last one. Move j down too."

Hint 1: "Put one place at the first letter and one at the last. While the first is below the last, add 1 to a count when their letters differ, then move both in. Give the count back."

Hint 2 (the worked example): "rover: places 0 and 4 hold r and r, the same. Places 1 and 3 hold o and e, which differ: count 1. Place 2, v, is the middle and has no partner. Give back 1."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| two places from both ends, moving in until they meet | w2, p2, the Trace, the Fix (j must move too) |
| the letters at i and j compared | w2, w3, the Fix |
| a count kept in the loop that moves both places, to the middle | p2 (`rounds`) |
| the middle letter of an odd length has no partner | p2 (rotator: 3 rounds, a in the middle) |

---

### Day 102 · `java-s07-l06` · Counting characters

- **Concept.** Counting the vowels of a text is a loop with a test on each character: `"aeiou".indexOf(c) >= 0` answers whether c is a vowel. To count every letter at once, an array of 26 boxes holds one count per letter, and `c - 'a'` turns a small letter into its box: 'a' is box 0, 'b' box 1, 'z' box 25. A space is not a letter and has no box, so it must be skipped. A box number goes back to its letter with `(char) ('a' + k)`.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Strings.** New: a count per letter in 26 boxes, `c - 'a'` as a box number, skipping what is not a letter, a box number back to its letter. Known: a box per value (Day 88), `indexOf` (Day 99), char arithmetic (Days 4 and 48), building text (Days 97 and 100).
- **Warm-up.** `java-s06-l06` item `p1` (Day 88: `c[d]++` counts each value in its own box).

**Watch**

Watch 1 · `w1` · Counting the vowels (48 steps). Viz: indexedBoxes(s; i), iterationTable(line 5: i, c, v).

```java
public class Main {
    public static void main(String[] args) {
        String s = "education";
        int v = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ("aeiou".indexOf(c) >= 0) {
                v++;
            }
        }
        System.out.println(v);
    }
}
```

Output:

```text
5
```

Notes:
- line 7, hit 1, event Condition: "c is 'e'. "aeiou".indexOf('e') is 1, not -1, so 'e' is a vowel."
- line 7, hit 2, event Condition: "'d' is not in "aeiou": indexOf gives back -1, so it is not counted."
- line 11, hit 1: "e, u, a, i and o: 5 vowels."

Watch 2 · `w2` · A box for each letter (31 steps). Viz: indexedBoxes(s, count; i).

```java
public class Main {
    public static void main(String[] args) {
        String s = "banana";
        int[] count = new int[26];
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            count[c - 'a']++;
        }
        System.out.println(count[0] + " " + count[1] + " " + count[13]);
    }
}
```

Output:

```text
3 1 2
```

Notes:
- line 4, hit 1: "26 boxes, one for each letter from a to z. Each starts at 0."
- line 7, hit 1: "c is 'b'. 'b' - 'a' is 1, so box 1 counts the b."
- line 7, hit 2: "'a' - 'a' is 0: the a's are counted in box 0."
- line 9, hit 1: "Box 13 is n, because n comes 13 letters after a."

Watch 3 · `w3` · One change: a space has no box (20 steps; `ends`: `crash:ArrayIndexOutOfBoundsException`). Viz: indexedBoxes(s, count; i).

```java
public class Main {
    public static void main(String[] args) {
        String s = "ban ana";
        int[] count = new int[26];
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            count[c - 'a']++;
        }
        System.out.println(count[0] + " " + count[1] + " " + count[13]);
    }
}
```

Output, then the crash:

```text
(nothing)
```

It stops with `ArrayIndexOutOfBoundsException` ("Index -65 out of bounds for length 26") on line 7.

Notes:
- line 6, hit 4: "c is a space. A space is a character, but it is not a letter."
- line 7, hit 1, event Throw: "' ' - 'a' is 32 - 97 = -65. There is no box -65, so the run stops."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 58 steps. Viz: indexedBoxes(s; i), iterationTable(line 5: i, n). Practises: a test on each character with `indexOf`; -1 means the character is not a vowel.

```java
public class Main {
    public static void main(String[] args) {
        String s = "rhythm and blues";
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if ("aeiou".indexOf(s.charAt(i)) >= 0) {
                n++;
            }
        }
        System.out.println(n);
    }
}
```

Answer: `3`.

Wrong answer 1: `4`. Why: "y is not in "aeiou", so it is not counted: only a, u and e." Replay line 10, hit 1.

Wrong answer 2: `13`. Why: "indexOf gives back -1 for a character that is not in "aeiou", and -1 >= 0 is false." Replay line 6, hit 1, event Condition.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 16 steps. Viz: indexedBoxes(s, count; i). Practises: `count[c - 'a']++` counts each letter in its own box; a letter that never comes stays at 0.

```java
public class Main {
    public static void main(String[] args) {
        String s = "dad";
        int[] count = new int[26];
        for (int i = 0; i < s.length(); i++) {
            count[s.charAt(i) - 'a']++;
        }
        System.out.println(count[3] + " " + count[0] + " " + count[25]);
    }
}
```

Answer: `2 1 0`.

Wrong answer 1: `0 1 0`. Why: "d comes 3 letters after a, so the two d's are counted in box 3." Replay line 6, hit 1.

Wrong answer 2: `2 1 1`. Why: "Box 25 is z, and dad has no z: it stays 0." Replay line 8, hit 1.

**Trace table**

`t1` · "One row each time line 10 runs. Write i, c and letters right after it runs." Rows: each time line 10 runs (`line`) (4 rows, 36 steps). Columns: `i`, `c`, `letters`. Given: the first row. Viz: indexedBoxes(s, count; i), iterationTable(line 6: i, c, letters).

```java
public class Main {
    public static void main(String[] args) {
        String s = "a cab";
        int[] count = new int[26];
        int letters = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != ' ') {
                count[c - 'a']++;
                letters++;
            }
        }
        System.out.println(letters + " " + count[0]);
    }
}
```

| i | c | letters |
|---|---|---|
| `0` | `'a'` | `1` |
| `2` | `'c'` | `2` |
| `3` | `'a'` | `3` |
| `4` | `'b'` | `4` |

Column why: `i`: "i = 1 is the space: the if skips it, so line 10 does not run for it." `c`: "c is the character at place i." `letters`: "letters counts only the letters, not the space."

**Planted bug (Fix)**

Story: "first(s) should give back the letter of s that comes first from a to z: first("cab") is a. s has only small letters." Viz: stackFrames, indexedBoxes(s, count; i).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static char first(String s) {
    int[] count = new int[26];
    for (int i = 0; i < s.length(); i++) {
        count[s.charAt(i) - 'a']++;
    }
    for (int k = 1; k < 26; k++) {
        if (count[k] > 0) {
            return (char) ('a' + k);
        }
    }
    return '-';
}
```

Fixed: line 6 (`for (int k = 1; k < 26; k++) {`) becomes `for (int k = 0; k < 26; k++) {`.

The fixed code:

```java
static char first(String s) {
    int[] count = new int[26];
    for (int i = 0; i < s.length(); i++) {
        count[s.charAt(i) - 'a']++;
    }
    for (int k = 0; k < 26; k++) {
        if (count[k] > 0) {
            return (char) ('a' + k);
        }
    }
    return '-';
}
```

bugWhy: "Box 0 is the letter a, and starting at 1 never looked at it. Go over the boxes from 0."

Tests:
Fix test 1: `first("cab")`. Driver:

```java
System.out.println(first("cab"));
```

Expected: `a`.
The planted bug prints `b`.

Fix test 2: `first("zoo")` [edge: no a in s]. Driver:

```java
System.out.println(first("zoo"));
```

Expected: `o`.
The planted bug passes this test.

Fix test 3: `first("apple")`. Driver:

```java
System.out.println(first("apple"));
```

Expected: `a`.
The planted bug prints `e`.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(s, count; i).

Prompt (one line each, at most 50 characters):

```text
Write a method named missing. It is given a
text of small letters and spaces. Give back
the letters from a to z that are not in it,
in order, as one text.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `missing("hello world")` [example]. Driver:

```java
System.out.println(missing("hello world"));
```

Expected: `abcfgijkmnpqstuvxyz`.

Test 2: `missing("the quick brown fox jumps over the lazy dog")` [edge: every letter is there]. Driver:

```java
System.out.println(missing("the quick brown fox jumps over the lazy dog"));
```

Expected: nothing.

Test 3: `missing("")` [edge: an empty text]. Driver:

```java
System.out.println(missing(""));
```

Expected: `abcdefghijklmnopqrstuvwxyz`.

Test 4: `missing("abcdefghijklmnopqrstuvwxy")` [edge: only z is missing]. Driver:

```java
System.out.println(missing("abcdefghijklmnopqrstuvwxy"));
```

Expected: `z`.

Test 5: `missing("zzz a")`. Driver:

```java
System.out.println(missing("zzz a"));
```

Expected: `bcdefghijklmnopqrstuvwxy`.

Test 6: `missing("a b c")`. Driver:

```java
System.out.println(missing("a b c"));
```

Expected: `defghijklmnopqrstuvwxyz`.

Reference solution (the largest run is 296 steps):

```java
static String missing(String s) {
    int[] count = new int[26];
    for (int i = 0; i < s.length(); i++) {
        char c = s.charAt(i);
        if (c != ' ') {
            count[c - 'a']++;
        }
    }
    String r = "";
    for (int k = 0; k < 26; k++) {
        if (count[k] == 0) {
            r = r + (char) ('a' + k);
        }
    }
    return r;
}
```

Mutants (line numbers count the solution's lines from 1):

- `present`: line 11: `count[k] == 0` → `count[k] > 0`. Fails tests 1, 2, 3, 4, 5, 6. Why: "These are the letters that are in the text. Give back the letters whose box is still 0."
- `no-cast`: line 12: `(char) ('a' + k)` → `('a' + k)`. Fails tests 1, 3, 4, 5, 6. Why: "Numbers came out: 'a' + k is a number, 97 and up. Turn it back into a letter with (char)."
- `stops-at-y`: line 10: `k < 26` → `k < 25`. Fails tests 1, 3, 4, 6. Why: "z is never checked: there are 26 boxes, 0 to 25. Go on while k < 26."
- `skips-a`: line 10: `int k = 0` → `int k = 1`. Fails tests 1, 3. Why: "a is never checked: box 0 is the letter a. Start the boxes at 0."

Hint 1: "Count each letter in 26 boxes, skipping the spaces. Then go over the boxes from a to z, and add the letter of every box that is still 0 to the answer."

Hint 2 (the worked example): "hello world: the boxes of d, e, h, l, o, r and w count above 0. Box 0, a, is 0, so a goes into the answer, then b and c. d and e are skipped, f and g go in, and so on: abcfgijkmnpqstuvxyz."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a box per letter: `count[c - 'a']` | w2, p2, the Trace, the Fix |
| the spaces skipped: they have no box | w3 (the crash at the space), the Trace (`if (c != ' ')`) |
| after counting, a second loop over the 26 boxes, from 0 | the Fix (starting at 1 missed a) |
| a box number back to its letter: `(char) ('a' + k)` | the Fix |
| the answer built one letter at a time | plain use (Day 97 Trace, Day 100 p2) |

---

### Day 103 · `java-s07-l07` · Character arithmetic

- **Concept.** A `char` is a number: 'a' is 97, 'A' is 65 and '0' is 48, and letters and digits come in order. `Character.toUpperCase(c)` and `toLowerCase(c)` switch case; `isUpperCase`, `isLowerCase`, `isLetter` and `isDigit` answer questions about c. A digit character is not its value: `c - '0'` is the value ('7' - '0' is 7), while c on its own is its code (55).
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Strings.** New: `Character.toUpperCase`, `isUpperCase`, `isLowerCase`, `isDigit`, `c - '0'` for a digit's value. Known: char arithmetic and `(char)` (Days 4 and 48), `n * 10 + d` (Day 53), a test on each character (Day 102).
- **Warm-up.** `java-s03-l16` item `p2` (Day 48: `(char) ('A' + k - 1)`, a letter worked out from a number).

**Watch**

Watch 1 · `w1` · Small and capital letters (8 steps). Viz: charGrid.

```java
public class Main {
    public static void main(String[] args) {
        char c = 'g';
        char up = Character.toUpperCase(c);
        System.out.println(up);
        System.out.println(Character.isUpperCase(up) + " " + Character.isLowerCase(up));
        System.out.println(c - 'a');
        System.out.println((char) ('A' + (c - 'a')));
    }
}
```

Output:

```text
G
true false
6
G
```

Notes:
- line 4, hit 1: "toUpperCase gives back the capital of c: 'G'. c itself stays 'g'."
- line 6, hit 1: "isUpperCase answers true: 'G' is a capital."
- line 7, hit 1: "c - 'a' is 6: g comes 6 letters after a."
- line 8, hit 1: "'A' + 6 is the capital 6 letters after A. The cast turns the number back into a char: G."

Watch 2 · `w2` · The digits inside a text (39 steps). Viz: indexedBoxes(s; i), iterationTable(line 5: i, c, sum).

```java
public class Main {
    public static void main(String[] args) {
        String s = "a1b22c3";
        int sum = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isDigit(c)) {
                sum += c - '0';
            }
        }
        System.out.println(sum);
    }
}
```

Output:

```text
8
```

Notes:
- line 7, hit 1, event Condition: "'a' is not a digit, so it is skipped."
- line 8, hit 1: "c is '1'. '1' - '0' is 49 - 48 = 1, the value of the digit."
- line 11, hit 1: "1 + 2 + 2 + 3 = 8."

Watch 3 · `w3` · One change: the digit's code, not its value (39 steps). Viz: indexedBoxes(s; i), iterationTable(line 5: i, c, sum).

```java
public class Main {
    public static void main(String[] args) {
        String s = "a1b22c3";
        int sum = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isDigit(c)) {
                sum += c;
            }
        }
        System.out.println(sum);
    }
}
```

Output:

```text
200
```

Notes:
- line 8, hit 1: "c is '1', whose code is 49. Without - '0', the code is added, not the digit."
- line 11, hit 1: "49 + 50 + 50 + 51 = 200: the codes of the digits, not their values."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 5 steps. Viz: charGrid. Practises: `toUpperCase`; `c - 'a'` is a number; a cast turns a number back into a char.

```java
public class Main {
    public static void main(String[] args) {
        char c = 'm';
        char d = Character.toUpperCase(c);
        System.out.println(d + " " + (c - 'a') + " " + (char) (c + 1));
    }
}
```

Answer: `M 12 n`.

Wrong answer 1: `M 13 n`. Why: "a is 0 letters after a, so m, the 13th letter, is 12 letters after it." Replay line 5, hit 1.

Wrong answer 2: `M 12 110`. Why: "c + 1 is the number 110. The cast (char) turns it back into the letter n." Replay line 5, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`; 6 steps. Viz: charGrid. Practises: a number built from digit characters: `n * 10 + (c - '0')`.

```java
public class Main {
    public static void main(String[] args) {
        int n = 0;
        n = n * 10 + ('4' - '0');
        n = n * 10 + ('2' - '0');
        System.out.println(n + 1);
    }
}
```

Answer: `43`.

Wrong answer 1: `7`. Why: "Each line multiplies n by 10 first: 0 * 10 + 4 = 4, then 4 * 10 + 2 = 42. 42 + 1 = 43." Replay line 5, hit 1.

Wrong answer 2: `421`. Why: "n is a number, not text, so n + 1 adds 1: 42 + 1 = 43." Replay line 6, hit 1.

**Trace table**

`t1` · "One row each time line 9 or line 11 runs. Write c, up and digits right after it runs." Rows: each time line 9 or 11 runs (`lines`) (3 rows, 39 steps). Columns: `c`, `up`, `digits`. Given: the first row. Viz: indexedBoxes(s; i), iterationTable(line 6: i, c, up, digits).

```java
public class Main {
    public static void main(String[] args) {
        String s = "Go2Uni";
        int up = 0;
        int digits = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isUpperCase(c)) {
                up++;
            } else if (Character.isDigit(c)) {
                digits++;
            }
        }
        System.out.println(up + " " + digits);
    }
}
```

| c | up | digits |
|---|---|---|
| `'G'` | `1` | `0` |
| `'2'` | `1` | `1` |
| `'U'` | `2` | `1` |

Column why: `c`: "Only a capital or a digit makes a row. o, n and i are small letters." `up`: "up counts the capitals: G and U." `digits`: "digits counts the digit characters: only 2."

**Planted bug (Fix)**

Story: "lastDigit(s) should give back the value of the last digit in s, or -1 when s has none: lastDigit("ab3c") is 3. Its numbers are too big." Viz: stackFrames, indexedBoxes(s; i).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int lastDigit(String s) {
    for (int i = s.length() - 1; i >= 0; i--) {
        char c = s.charAt(i);
        if (Character.isDigit(c)) {
            return c;
        }
    }
    return -1;
}
```

Fixed: line 5 (`return c;`) becomes `return c - '0';`.

The fixed code:

```java
static int lastDigit(String s) {
    for (int i = s.length() - 1; i >= 0; i--) {
        char c = s.charAt(i);
        if (Character.isDigit(c)) {
            return c - '0';
        }
    }
    return -1;
}
```

bugWhy: "c is the digit character, and its code is 48 more than its value: '3' is 51. Give back c - '0'."

Tests:
Fix test 1: `lastDigit("ab3c")`. Driver:

```java
System.out.println(lastDigit("ab3c"));
```

Expected: `3`.
The planted bug prints `51`.

Fix test 2: `lastDigit("x")` [edge: no digit]. Driver:

```java
System.out.println(lastDigit("x"));
```

Expected: `-1`.
The planted bug passes this test.

Fix test 3: `lastDigit("7")` [edge: one digit]. Driver:

```java
System.out.println(lastDigit("7"));
```

Expected: `7`.
The planted bug prints `55`.

Fix test 4: `lastDigit("2024")`. Driver:

```java
System.out.println(lastDigit("2024"));
```

Expected: `4`.
The planted bug prints `52`.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(s; i), iterationTable(line 4: i, n).

Prompt (one line each, at most 50 characters):

```text
Write a method named number. It is given a
text. Give back the whole number its digits
make, read from the left: a1b2c3 gives 123.
A text with no digits gives 0.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `number("a1b2c3")` [example]. Driver:

```java
System.out.println(number("a1b2c3"));
```

Expected: `123`.

Test 2: `number("abc")` [edge: no digits]. Driver:

```java
System.out.println(number("abc"));
```

Expected: `0`.

Test 3: `number("")` [edge: an empty text]. Driver:

```java
System.out.println(number(""));
```

Expected: `0`.

Test 4: `number("007")` [edge: zeros first]. Driver:

```java
System.out.println(number("007"));
```

Expected: `7`.

Test 5: `number("x9")`. Driver:

```java
System.out.println(number("x9"));
```

Expected: `9`.

Test 6: `number("2 0 2 6")`. Driver:

```java
System.out.println(number("2 0 2 6"));
```

Expected: `2026`.

Test 7: `number("9z9z9")`. Driver:

```java
System.out.println(number("9z9z9"));
```

Expected: `999`.

Reference solution (the largest run is 40 steps):

```java
static int number(String s) {
    int n = 0;
    for (int i = 0; i < s.length(); i++) {
        char c = s.charAt(i);
        if (Character.isDigit(c)) {
            n = n * 10 + (c - '0');
        }
    }
    return n;
}
```

Mutants (line numbers count the solution's lines from 1):

- `codes`: line 6: `(c - '0')` → `c`. Fails tests 1, 4, 5, 6, 7. Why: "The digits' codes were used, not their values: '1' is 49. A digit's value is c - '0'."
- `adds`: line 6: `n * 10 + ` → `n + `. Fails tests 1, 6, 7. Why: "The digits were added: 1 + 2 + 3 = 6. To put a digit on the end of n, multiply n by 10 first."
- `from-the-right`: line 3: `int i = 0; i < s.length(); i++` → `int i = s.length() - 1; i >= 0; i--`. Fails tests 1, 4, 6. Why: "The digits came out in the other order: the text was read from the right. Read it from place 0."
- `skips-first`: line 3: `int i = 0` → `int i = 1`. Fails tests 6, 7. Why: "The first character was never read: the places start at 0."

Hint 1: "Start with 0. For each character that is a digit, multiply what you have by 10 and add the digit's value. Give the number back."

Hint 2 (the worked example): "a1b2c3: a is not a digit. 1 is: 0 x 10 + 1 = 1. b is skipped. 2: 1 x 10 + 2 = 12. c is skipped. 3: 12 x 10 + 3 = 123. Give back 123."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a test on each character: `Character.isDigit` | w2, the Trace (`isDigit`), the Fix |
| a digit's value: `c - '0'` | w2, w3 (the code 49 instead of 1), p2, the Fix |
| a number built from its digits, left to right: `n * 10 + d` | p2 (42 from 4 and 2); Day 53 |
| the other characters skipped | w2, the Trace, the Fix |

---

### Day 104 · `java-s07-l08` · Words

- **Concept.** `s.split(" ")` cuts a text at every space and gives back an array of its words, without the spaces. The words are walked like any array: from the last box for the words in reverse order, or one by one to change each word in its box (`w[i] = ...`). `String.join(" ", w)` puts the words back together with a space between each two.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Strings.** New: `split`, an array of words, changing each word in its box, `String.join`. Known: arrays (Stage 6), `substring` and `toUpperCase` (Days 98 and 99), a word read backwards (Day 101), `StringBuilder.reverse` (Day 100).
- **Warm-up.** `java-s07-l03` item `p1` (Day 99: substring from a up to, not including, b).

**Watch**

Watch 1 · `w1` · split cuts a text at each space (15 steps). Viz: indexedBoxes(w; i).

```java
public class Main {
    public static void main(String[] args) {
        String s = "red green blue";
        String[] w = s.split(" ");
        for (int i = 0; i < w.length; i++) {
            System.out.println(w[i]);
        }
    }
}
```

Output:

```text
red
green
blue
```

Notes:
- line 4, hit 1: "split(" ") cuts s at each space: three words in three boxes. The spaces are gone."
- line 6, hit 2: "w[1] is the second word, green."
- line 5, hit last, event Condition: "w.length is 3, the number of words, so the loop stops at 3."

Watch 2 · `w2` · One change: from the last word down (15 steps). Viz: indexedBoxes(w; i).

```java
public class Main {
    public static void main(String[] args) {
        String s = "red green blue";
        String[] w = s.split(" ");
        for (int i = w.length - 1; i >= 0; i--) {
            System.out.println(w[i]);
        }
    }
}
```

Output:

```text
blue
green
red
```

Notes:
- line 5, hit 1, event Declare: "i starts at the last box, w.length - 1, which is 2."
- line 6, hit 3: "The words come in the other order, but each word is still the right way round."

Watch 3 · `w3` · Changing each word in its box (16 steps). Viz: indexedBoxes(w; i).

```java
public class Main {
    public static void main(String[] args) {
        String s = "red green blue";
        String[] w = s.split(" ");
        for (int i = 0; i < w.length; i++) {
            w[i] = w[i].substring(0, 1).toUpperCase() + w[i].substring(1);
        }
        System.out.println(String.join(" ", w));
    }
}
```

Output:

```text
Red Green Blue
```

Notes:
- line 6, hit 1: "The first letter in capitals, then the rest: "R" + "ed". w[i] = stores "Red" in box 0."
- line 8, hit 1: "String.join puts the words back together, with a space between each two."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 4 steps. Viz: indexedBoxes(w). Practises: split gives one box per word; a word in a box is a String with its own length and characters.

```java
public class Main {
    public static void main(String[] args) {
        String[] w = "one two three".split(" ");
        System.out.println(w.length + " " + w[2].length() + " " + w[0].charAt(1));
    }
}
```

Answer: `3 5 n`.

Wrong answer 1: `2 5 n`. Why: "split gives one box per word: one, two and three make 3." Replay line 4, hit 1.

Wrong answer 2: `3 3 n`. Why: "w[2] is the third word, three, which has 5 letters." Replay line 4, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 15 steps. Viz: indexedBoxes(w; i). Practises: each word changed in its box with `w[i] = ...`, then joined with another separator.

```java
public class Main {
    public static void main(String[] args) {
        String[] w = "a bb ccc".split(" ");
        for (int i = 0; i < w.length; i++) {
            w[i] = w[i] + w[i].length();
        }
        System.out.println(String.join("-", w));
    }
}
```

Answer: `a1-bb2-ccc3`.

Wrong answer 1: `a bb ccc`. Why: "w[i] = stores the new word in box i, so each box changes." Replay line 5, hit 1.

Wrong answer 2: `a1 bb2 ccc3`. Why: "String.join puts its first text, "-", between the words." Replay line 7, hit 1.

**Trace table**

`t1` · "One row each time line 7 runs. Write i, x and letters right after it runs." Rows: each time line 7 runs (`line`) (4 rows, 23 steps). Columns: `i`, `x`, `letters`. Given: the first row. Viz: indexedBoxes(w; i), iterationTable(line 5: i, x, letters).

```java
public class Main {
    public static void main(String[] args) {
        String[] w = "to be or not".split(" ");
        int letters = 0;
        for (int i = 0; i < w.length; i++) {
            String x = w[i];
            letters += x.length();
        }
        System.out.println(letters / w.length);
    }
}
```

| i | x | letters |
|---|---|---|
| `0` | `"to"` | `2` |
| `1` | `"be"` | `4` |
| `2` | `"or"` | `6` |
| `3` | `"not"` | `9` |

Column why: `i`: "i is the box of the word: 0 to 3." `x`: "x is the word in box i." `letters`: "letters adds the length of each word. The spaces are gone, so they are not counted."

**Planted bug (Fix)**

Story: "stress(s) should give back s with every word of 4 letters or more in capitals: stress("the quick fox") is the QUICK fox." Viz: stackFrames, indexedBoxes(w; i).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static String stress(String s) {
    String[] w = s.split(" ");
    for (int i = 0; i < s.length(); i++) {
        if (w[i].length() >= 4) {
            w[i] = w[i].toUpperCase();
        }
    }
    return String.join(" ", w);
}
```

Fixed: line 3 (`for (int i = 0; i < s.length(); i++) {`) becomes `for (int i = 0; i < w.length; i++) {`.

The fixed code:

```java
static String stress(String s) {
    String[] w = s.split(" ");
    for (int i = 0; i < w.length; i++) {
        if (w[i].length() >= 4) {
            w[i] = w[i].toUpperCase();
        }
    }
    return String.join(" ", w);
}
```

bugWhy: "s.length() counts the characters of the whole text. w has one box per word, so the loop must stop at w.length."

Tests:
Fix test 1: `stress("the quick fox")`. Driver:

```java
System.out.println(stress("the quick fox"));
```

Expected: `the QUICK fox`.
The planted bug stops with `ArrayIndexOutOfBoundsException` ("Index 3 out of bounds for length 3").

Fix test 2: `stress("a")` [edge: one short word]. Driver:

```java
System.out.println(stress("a"));
```

Expected: `a`.
The planted bug passes this test.

Fix test 3: `stress("jumps over lazy dogs")` [edge: every word is long]. Driver:

```java
System.out.println(stress("jumps over lazy dogs"));
```

Expected: `JUMPS OVER LAZY DOGS`.
The planted bug stops with `ArrayIndexOutOfBoundsException` ("Index 4 out of bounds for length 4").

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(w; i).

Prompt (one line each, at most 50 characters):

```text
Write a method named mirror. It is given words
with one space between them. Give back each
word backwards, in the same order: hi you
gives ih uoy.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `mirror("hi you")` [example]. Driver:

```java
System.out.println(mirror("hi you"));
```

Expected: `ih uoy`.

Test 2: `mirror("stone")` [edge: one word]. Driver:

```java
System.out.println(mirror("stone"));
```

Expected: `enots`.

Test 3: `mirror("a b c")` [edge: words of one letter]. Driver:

```java
System.out.println(mirror("a b c"));
```

Expected: `a b c`.

Test 4: `mirror("java is fun")`. Driver:

```java
System.out.println(mirror("java is fun"));
```

Expected: `avaj si nuf`.

Test 5: `mirror("level up")` [edge: a word that reads the same]. Driver:

```java
System.out.println(mirror("level up"));
```

Expected: `level pu`.

Test 6: `mirror("ab cd ef")`. Driver:

```java
System.out.println(mirror("ab cd ef"));
```

Expected: `ba dc fe`.

Reference solution (the largest run is 20 steps):

```java
static String mirror(String s) {
    String[] w = s.split(" ");
    for (int i = 0; i < w.length; i++) {
        w[i] = new StringBuilder(w[i]).reverse().toString();
    }
    return String.join(" ", w);
}
```

Mutants (line numbers count the solution's lines from 1):

- `not-stored`: line 4: `w[i] = new StringBuilder(w[i]).reverse().toString();` → `new StringBuilder(w[i]).reverse();`. Fails tests 1, 2, 4, 5, 6. Why: "Each word was turned round in a StringBuilder, but its box kept the old word. Store the new word in w[i]."
- `no-spaces`: line 6: `String.join(" ", w)` → `String.join("", w)`. Fails tests 1, 3, 4, 5, 6. Why: "The words came back with nothing between them. Join them with a space."
- `whole-text`: line 6: `String.join(" ", w)` → `new StringBuilder(s).reverse().toString()`. Fails tests 1, 3, 4, 5, 6. Why: "The whole text came back backwards, so the words are in the other order too. Turn each word round in its own box and keep the order."
- `skips-first`: line 3: `int i = 0` → `int i = 1`. Fails tests 1, 2, 4, 6. Why: "The first word was not turned round: the boxes start at 0."

Hint 1: "Split the text into words. Turn each word round, for example with a StringBuilder's reverse, and store it back in its box. Join the words with spaces."

Hint 2 (the worked example): "hi you: split gives box 0, hi, and box 1, you. hi turned round is ih, and you is uoy. Join them with a space: ih uoy."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the text split into an array of words | w1, w2, p1, the Trace, the Fix |
| each word changed in its box, `w[i] = ...`, then joined with spaces | w3, p2 (`w[i] = w[i] + ...` and `String.join`), the Fix |
| the loop goes over the words: `w.length`, not `s.length()` | the Fix |
| a word turned backwards | plain use (Day 101's w1 and p1; Day 100's `reverse`) |

---

### Day 105 · `java-s07-l09` · Classic problems

- **Concept.** Two words are anagrams when they have the same letters the same number of times. One way: sort the letters of each word (`toCharArray`, `Arrays.sort`) and compare them. Another: count the letters of the first word up and the second word down in 26 boxes; every box must end at 0. The first letter that does not repeat takes two passes: count every letter first, then read the word again and stop at the first letter whose count is 1. A `boolean` box per letter remembers whether that letter has been seen.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Strings.** New: anagrams by sorting and by counting up and down, `toCharArray`, `new String(chars)`, two passes over a word, a `boolean` box per letter. Known: a count per letter (Day 102), `Arrays.sort` (Day 92), giving back the first match and -1 only after the loop (Day 87).
- **Warm-up.** `java-s07-l06` item `p2` (Day 102: `count[s.charAt(i) - 'a']++` counts each letter in its box).

**Watch**

Watch 1 · `w1` · Anagrams: sort the letters and compare (8 steps). Viz: indexedBoxes(a, b).

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        char[] a = "listen".toCharArray();
        char[] b = "silent".toCharArray();
        Arrays.sort(a);
        Arrays.sort(b);
        System.out.println(new String(a) + " " + new String(b));
        System.out.println(Arrays.equals(a, b));
    }
}
```

Output:

```text
eilnst eilnst
true
```

Notes:
- line 5, hit 1: "toCharArray puts the letters of "listen" into an array of chars."
- line 7, hit 1: "Arrays.sort puts the letters in order from a to z: e, i, l, n, s, t."
- line 10, hit 1: "The same letters in the same order: the two words are anagrams."

Watch 2 · `w2` · Anagrams: count up, then count down (113 steps). Viz: indexedBoxes(a, b, count; i).

```java
public class Main {
    public static void main(String[] args) {
        String a = "listen";
        String b = "silent";
        int[] count = new int[26];
        for (int i = 0; i < a.length(); i++) {
            count[a.charAt(i) - 'a']++;
            count[b.charAt(i) - 'a']--;
        }
        boolean same = true;
        for (int k = 0; k < 26; k++) {
            if (count[k] != 0) {
                same = false;
            }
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
- line 7, hit 1: "l, a letter of a, is counted up in its box."
- line 8, hit 1: "s, a letter of b, is counted down in its box."
- line 16, hit 1: "Every box is back at 0: each letter came as often in both words."

Watch 3 · `w3` · The first letter that does not repeat (31 steps). Viz: indexedBoxes(s, count; i).

```java
public class Main {
    public static void main(String[] args) {
        String s = "swiss";
        int[] count = new int[26];
        for (int i = 0; i < s.length(); i++) {
            count[s.charAt(i) - 'a']++;
        }
        char first = '-';
        for (int i = 0; i < s.length(); i++) {
            if (count[s.charAt(i) - 'a'] == 1) {
                first = s.charAt(i);
                break;
            }
        }
        System.out.println(first);
    }
}
```

Output:

```text
w
```

Notes:
- line 8, hit 1: "The first pass counted every letter: s 3 times, w once and i once."
- line 10, hit 1, event Condition: "s has a count of 3, so it repeats. Go on."
- line 11, hit 1: "w has a count of 1: the first letter that does not repeat. break ends the search."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 5 steps. Viz: indexedBoxes(c). Practises: sorting the letters of a word.

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        char[] c = "stop".toCharArray();
        Arrays.sort(c);
        System.out.println(new String(c));
    }
}
```

Answer: `opst`.

Wrong answer 1: `post`. Why: "sort puts the letters in order from a to z: o, p, s, t." Replay line 6, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 43 steps. Viz: indexedBoxes(s, count; i). Practises: two passes: count every letter, then the first letter whose count is 1.

```java
public class Main {
    public static void main(String[] args) {
        String s = "racecar";
        int[] count = new int[26];
        for (int i = 0; i < s.length(); i++) {
            count[s.charAt(i) - 'a']++;
        }
        char first = '-';
        for (int i = 0; i < s.length(); i++) {
            if (count[s.charAt(i) - 'a'] == 1) {
                first = s.charAt(i);
                break;
            }
        }
        System.out.println(first);
    }
}
```

Answer: `e`.

Wrong answer 1: `r`. Why: "r comes twice, so its count is 2. The search goes on to the first letter with a count of 1." Replay line 10, hit 1, event Condition.

Wrong answer 2: `-`. Why: "e comes only once: its count is 1, so it is found." Replay line 11, hit 1.

**Trace table**

`t1` · "One row each time line 9 runs. Write i, c and r right after it runs." Rows: each time line 9 runs (`line`) (3 rows, 38 steps). Columns: `i`, `c`, `r`. Given: the first row. Viz: indexedBoxes(s, seen; i), iterationTable(line 6: i, c, r).

```java
public class Main {
    public static void main(String[] args) {
        String s = "banana";
        boolean[] seen = new boolean[26];
        String r = "";
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!seen[c - 'a']) {
                r = r + c;
                seen[c - 'a'] = true;
            }
        }
        System.out.println(r);
    }
}
```

| i | c | r |
|---|---|---|
| `0` | `'b'` | `"b"` |
| `1` | `'a'` | `"ba"` |
| `2` | `'n'` | `"ban"` |

Column why: `i`: "From i = 3 on, every letter has been seen, so line 9 does not run again." `c`: "c is the letter at place i, the first time it is met." `r`: "r gets each letter the first time it is seen. Its box is marked just after."

**Planted bug (Fix)**

Story: "firstVowel(s) should give back the first vowel of s, or - when s has none. It gives back - for some words that have a vowel." Viz: stackFrames, indexedBoxes(s; i).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static char firstVowel(String s) {
    for (int i = 0; i < s.length(); i++) {
        char c = s.charAt(i);
        if ("aeiou".indexOf(c) >= 0) {
            return c;
        }
        return '-';
    }
    return '-';
}
```

Fixed: line 7 (`return '-';`, inside the loop) is removed.

The fixed code:

```java
static char firstVowel(String s) {
    for (int i = 0; i < s.length(); i++) {
        char c = s.charAt(i);
        if ("aeiou".indexOf(c) >= 0) {
            return c;
        }
    }
    return '-';
}
```

bugWhy: "The return inside the loop gave up after the first letter. - is the answer only after the loop has looked at every letter."

Tests:
Fix test 1: `firstVowel("string")`. Driver:

```java
System.out.println(firstVowel("string"));
```

Expected: `i`.
The planted bug prints `-`.

Fix test 2: `firstVowel("sky")` [edge: no vowel]. Driver:

```java
System.out.println(firstVowel("sky"));
```

Expected: `-`.
The planted bug passes this test.

Fix test 3: `firstVowel("apple")` [edge: the first letter is a vowel]. Driver:

```java
System.out.println(firstVowel("apple"));
```

Expected: `a`.
The planted bug passes this test.

**From scratch** (`functions`). Viz: stackFrames, indexedBoxes(s, seen; i).

Prompt (one line each, at most 50 characters):

```text
Write a method named firstAgain. It is given a
word of small letters. Read it from the left
and give back the first letter you meet for
the second time, or - if none: b for abcbad.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `firstAgain("abcbad")` [example]. Driver:

```java
System.out.println(firstAgain("abcbad"));
```

Expected: `b`.

Test 2: `firstAgain("abc")` [edge: no letter comes again]. Driver:

```java
System.out.println(firstAgain("abc"));
```

Expected: `-`.

Test 3: `firstAgain("")` [edge: an empty word]. Driver:

```java
System.out.println(firstAgain(""));
```

Expected: `-`.

Test 4: `firstAgain("aa")` [edge: two equal letters]. Driver:

```java
System.out.println(firstAgain("aa"));
```

Expected: `a`.

Test 5: `firstAgain("abba")`. Driver:

```java
System.out.println(firstAgain("abba"));
```

Expected: `b`.

Test 6: `firstAgain("dabcda")`. Driver:

```java
System.out.println(firstAgain("dabcda"));
```

Expected: `d`.

Test 7: `firstAgain("xyzzy")`. Driver:

```java
System.out.println(firstAgain("xyzzy"));
```

Expected: `z`.

Reference solution (the largest run is 30 steps):

```java
static char firstAgain(String s) {
    boolean[] seen = new boolean[26];
    for (int i = 0; i < s.length(); i++) {
        int k = s.charAt(i) - 'a';
        if (seen[k]) {
            return s.charAt(i);
        }
        seen[k] = true;
    }
    return '-';
}
```

Mutants (line numbers count the solution's lines from 1):

- `marks-first`: line 8: `seen[k] = true;` removed, and line 4: `int k = s.charAt(i) - 'a';` → `int k = s.charAt(i) - 'a'; seen[k] = true;`. Fails tests 1, 2, 5, 7. Why: "Each letter was marked as seen before the check, so the first letter is always found. Check the box first, then mark it."
- `never-marks`: line 8: `seen[k] = true;` removed. Fails tests 1, 4, 5, 6, 7. Why: "No box was ever set to true, so no letter was ever seen before. Mark each letter after checking its box."
- `from-the-right`: line 3: `int i = 0; i < s.length(); i++` → `int i = s.length() - 1; i >= 0; i--`. Fails test 6. Why: "The word was read from the right. Read it from the left, place 0 first."
- `skips-first`: line 3: `int i = 0` → `int i = 1`. Fails tests 4, 6. Why: "The first letter was never read, so it was never marked: the places start at 0."

Hint 1: "Keep a true or false box for each letter: seen or not. For each letter, if its box is already true, give the letter back. If not, set its box to true. After the loop, give back -."

Hint 2 (the worked example): "abcbad: place 0, a, is new, so mark it. Places 1 and 2, b and c, are new: mark them. Place 3 is b again, and b is already marked: give back b."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a box per letter, `c - 'a'` | w2, w3, p2; plain use (Day 102) |
| a `boolean` box per letter: seen or not, false at first | the Trace (`seen`) |
| test the box first, then mark it | the Trace (`if (!seen[c - 'a'])` before `seen[c - 'a'] = true`) |
| give the letter back as soon as it is found; - only after the loop | the Fix (`return '-'` inside the loop) |

---

### Day 106 · `java-s07-l10` · Stage 7 finale: compress a String

- **Concept.** A run is the same letter several times in a row. Walking the text from place 1, each letter is compared with the one before it: the same letter makes the run one longer, and a new letter starts a new run of 1. When the letter changes at i, the run that ended belongs to the letter at i - 1. The last run never meets a change, so it is written after the loop. In a StringBuilder, `append(c).append(n)` writes a letter, then a number; `c + n` would add the letter's code to n.
- **Length.** About 30 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Strings.** New: a run counter that starts again at 1, the run that ended at i - 1, the last run after the loop. Known: a character against the one before it (Day 97 p2, Day 98 p3), `StringBuilder` (Day 100), a char is a number (Day 103), a whole program in `file` mode (Days 82 and 96).
- **Warm-up.** `java-s07-l04` item `p1` (Day 100: append and insert change one StringBuilder).

**Watch**

Watch 1 · `w1` · A run grows while the letter stays the same (27 steps). Viz: indexedBoxes(s; i), iterationTable(line 5: i, run).

```java
public class Main {
    public static void main(String[] args) {
        String s = "aaabcc";
        int run = 1;
        for (int i = 1; i < s.length(); i++) {
            if (s.charAt(i) == s.charAt(i - 1)) {
                run++;
            } else {
                run = 1;
            }
        }
        System.out.println(run);
    }
}
```

Output:

```text
2
```

Notes:
- line 5, hit 1, event Declare: "i starts at 1, so every letter it reads has one before it to compare with."
- line 7, hit 2: "The third a: run is 3."
- line 9, hit 1: "b is a new letter. It starts a new run, of 1."
- line 12, hit 1: "After the loop, run holds the last run: the two c's."

Watch 2 · `w2` · One change: print each run when the letter changes (29 steps). Viz: indexedBoxes(s; i), iterationTable(line 5: i, run).

```java
public class Main {
    public static void main(String[] args) {
        String s = "aaabcc";
        int run = 1;
        for (int i = 1; i < s.length(); i++) {
            if (s.charAt(i) == s.charAt(i - 1)) {
                run++;
            } else {
                System.out.print(run + " ");
                run = 1;
            }
        }
        System.out.println(run);
    }
}
```

Output:

```text
3 1 2
```

Notes:
- line 9, hit 1: "a changes to b, so the run of a's has ended: print 3."
- line 13, hit 1: "The last run, the c's, never meets a change. It is printed after the loop."

Watch 3 · `w3` · A letter, then a number (9 steps). Viz: indexedBoxes(sb).

```java
public class Main {
    public static void main(String[] args) {
        char c = 'a';
        int n = 3;
        System.out.println(c + n);
        StringBuilder sb = new StringBuilder();
        sb.append(c).append(n);
        System.out.println(sb);
    }
}
```

Output:

```text
100
a3
```

Notes:
- line 5, hit 1: "c + n adds two numbers: 'a' is 97, and 97 + 3 = 100."
- line 7, hit 2: "append(c) wrote the letter a, then append(n) wrote 3 after it."
- line 8, hit 1: "The letter and the number side by side: a3."

**Predict**

`p1` · "How many times does line 9 run?" Asks how many `Assign` steps there are on line 9 (`ask`: `count`, `line` 9, `event` `Assign`); input `text`, review `w1`; 27 steps. Viz: indexedBoxes(s; i), iterationTable(line 5: i, run). Practises: a new run starts at each change of letter, and only there.

```java
public class Main {
    public static void main(String[] args) {
        String s = "aabccc";
        int run = 1;
        for (int i = 1; i < s.length(); i++) {
            if (s.charAt(i) == s.charAt(i - 1)) {
                run++;
            } else {
                run = 1;
            }
        }
        System.out.println(run);
    }
}
```

Answer: `2`.

Wrong answer 1: `3`. Why: "Line 9 runs only when the letter changes: a to b, then b to c. There are 3 runs, but 2 changes." Replay line 9, hit last.

Wrong answer 2: `5`. Why: "Line 9 runs only for a new letter. When the letter is the same, line 7 runs instead." Replay line 7, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 22 steps. Viz: indexedBoxes(s; i), iterationTable(line 5: i, r). Practises: at a change the letter of the run that ended is at i - 1; the last run is added after the loop.

```java
public class Main {
    public static void main(String[] args) {
        String s = "ppqrr";
        String r = "";
        for (int i = 1; i < s.length(); i++) {
            if (s.charAt(i) != s.charAt(i - 1)) {
                r = r + s.charAt(i - 1);
            }
        }
        r = r + s.charAt(s.length() - 1);
        System.out.println(r);
    }
}
```

Answer: `pqr`.

Wrong answer 1: `qr`. Why: "When the letter changes at i, the run that ended is the letter at i - 1." Replay line 7, hit 1.

Wrong answer 2: `pq`. Why: "The last run, rr, never meets a change, so line 10 adds its letter after the loop." Replay line 10, hit 1.

`p3` · "What does this print?" Asks the output; input `text`, review `w3`; 8 steps. Viz: indexedBoxes(sb). Practises: a letter and a number appended one after the other, not added together first.

```java
public class Main {
    public static void main(String[] args) {
        StringBuilder sb = new StringBuilder();
        char c = 'x';
        sb.append(c + 1);
        sb.append(c).append(1);
        System.out.println(sb);
    }
}
```

Answer: `121x1`.

Wrong answer 1: `x1x1`. Why: "c + 1 is worked out before append sees it, and it is a number: 'x' is 120, so 121." Replay line 5, hit 1.

Wrong answer 2: `yx1`. Why: "c + 1 is the number 121, not a letter: nothing turns it back into a char." Replay line 5, hit 1.

**Trace table**

`t1` · "One row each time line 7 or line 9 runs. Write i and run right after it runs." Rows: each time line 7 or 9 runs (`lines`) (5 rows, 27 steps). Columns: `i`, `run`. Given: the first row. Viz: indexedBoxes(s; i), iterationTable(line 5: i, run).

```java
public class Main {
    public static void main(String[] args) {
        String s = "aabbbc";
        int run = 1;
        for (int i = 1; i < s.length(); i++) {
            if (s.charAt(i) == s.charAt(i - 1)) {
                run++;
            } else {
                run = 1;
            }
        }
        System.out.println(run);
    }
}
```

| i | run |
|---|---|
| `1` | `2` |
| `2` | `1` |
| `3` | `2` |
| `4` | `3` |
| `5` | `1` |

Column why: `i`: "i goes from 1 to the last place, 5: one row for each letter after the first." `run`: "run goes up by 1 for the same letter and starts again at 1 for a new one."

**Planted bug (Fix)**

Story: "longest(s) should give back the length of the longest run of one letter: longest("aabbb") is 3. s has at least one letter." Viz: stackFrames, indexedBoxes(s; i), iterationTable(line 5: i, run, best).

Code given (`functions` mode: the learner edits these methods; each test's driver is the body of `main`):

```java
static int longest(String s) {
    int best = 1;
    int run = 1;
    for (int i = 1; i < s.length(); i++) {
        if (s.charAt(i) == s.charAt(i - 1)) {
            run++;
        } else {
            run = 0;
        }
        if (run > best) {
            best = run;
        }
    }
    return best;
}
```

Fixed: line 8 (`run = 0;`) becomes `run = 1;`.

The fixed code:

```java
static int longest(String s) {
    int best = 1;
    int run = 1;
    for (int i = 1; i < s.length(); i++) {
        if (s.charAt(i) == s.charAt(i - 1)) {
            run++;
        } else {
            run = 1;
        }
        if (run > best) {
            best = run;
        }
    }
    return best;
}
```

bugWhy: "The new letter is the first of its own run, so a new run starts at 1, not 0. Every run after the first was one short."

Tests:
Fix test 1: `longest("aabbb")`. Driver:

```java
System.out.println(longest("aabbb"));
```

Expected: `3`.
The planted bug prints `2`.

Fix test 2: `longest("abc")` [edge: no letter repeats]. Driver:

```java
System.out.println(longest("abc"));
```

Expected: `1`.
The planted bug passes this test.

Fix test 3: `longest("zz")` [edge: one run]. Driver:

```java
System.out.println(longest("zz"));
```

Expected: `2`.
The planted bug passes this test.

Fix test 4: `longest("abbbb")`. Driver:

```java
System.out.println(longest("abbbb"));
```

Expected: `4`.
The planted bug prints `3`.

**From scratch** (`file`, inputs `String s`). Viz: indexedBoxes(s, sb; i), iterationTable(line 6: i, run).

Prompt (one line each, at most 50 characters):

```text
Write a program. main starts with a text s of
small letters, at least one. Print each run
of one letter as the letter and how many times
it comes: aaabb gives a3b2, abc gives a1b1c1.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `s = "aaabb"` [example] → `a3b2`

Test 2: `s = "a"` [edge: one letter] → `a1`

Test 3: `s = "abc"` [edge: no letter repeats] → `a1b1c1`

Test 4: `s = "zzzz"` [edge: one run] → `z4`

Test 5: `s = "aabbaa"` [edge: a letter comes back later] → `a2b2a2`

Test 6: `s = "abbbbbbbbbbbc"` [edge: a run of more than 9] → `a1b11c1`

Reference solution (the largest run is 62 steps):

```java
public class Main {
    public static void main(String[] args) {
        String s = "aaabb";
        StringBuilder sb = new StringBuilder();
        int run = 1;
        for (int i = 1; i < s.length(); i++) {
            if (s.charAt(i) == s.charAt(i - 1)) {
                run++;
            } else {
                sb.append(s.charAt(i - 1)).append(run);
                run = 1;
            }
        }
        sb.append(s.charAt(s.length() - 1)).append(run);
        System.out.println(sb);
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `no-last-run`: line 14: `sb.append(s.charAt(s.length() - 1)).append(run);` removed. Fails tests 1, 2, 3, 4, 5, 6. Why: "The last run is missing: it never meets a change. Write it after the loop."
- `letter-i`: line 10: `s.charAt(i - 1)` → `s.charAt(i)`. Fails tests 1, 3, 5, 6. Why: "Each count went with the next letter. When the letter changes at i, the run that ended is the letter at i - 1."
- `restart-0`: line 11: `run = 1;` → `run = 0;`. Fails tests 1, 3, 5, 6. Why: "Every run after the first is one short. The new letter is the first of its run, so start again at 1."
- `adds-codes`: line 10: `s.charAt(i - 1)).append(run)` → `s.charAt(i - 1) + run)`. Fails tests 1, 3, 5, 6. Why: "A number came out where a letter should be: the letter's code was added to the count. Append the letter, then the count."
- `never-restarts`: line 11: `run = 1;` removed. Fails tests 1, 5, 6. Why: "The count never starts again, so it keeps growing from run to run. Start a new run at 1 when the letter changes."

Hint 1: "Count the run of the current letter: one more when a letter is the same as the one before, back to 1 when it changes. At each change, write the letter before and its run. After the loop, write the last run."

Hint 2 (the worked example): "aaabb: places 1 and 2 are a again, so the run is 3. Place 3 is b, a change: write a3 and start again at 1. Place 4 is b: run 2. The loop ends, so write b2. The answer is a3b2."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a run counter: one more for the same letter, back to 1 at a change | w1, p1, the Trace, the Fix (`run = 0` made every later run short) |
| the run that ended belongs to the letter at i - 1 | p2 |
| the last run is written after the loop | w2, p2 |
| a letter and a number appended one after the other, not added | p3 |
| the whole program in `main`, with s as the input | plain use (Days 82 and 96) |

---

## Stage 7 Writes

These are added to the table of Writes used in `CURRICULUM.md`.

| Days | Writes used |
|---|---|
| 97 to 101 | at how many places two words of the same length differ; how many words of an array are the same as the word just before them; the part after the first `-`, a `-`, then the part before (`ice-cream` → `cream-ice`); a text with every character but the last k turned into `*`; how many letters must change to make a word a palindrome |
| 102 to 106 | the letters a to z that are not in a text; the whole number made by the digits of a text (`a1b2c3` → 123); each word of a text backwards, in the same order; the first letter met a second time, or `-`; a text compressed to its runs (`aaabb` → `a3b2`, `file`) |

## Where this differs from the day list in `CURRICULUM.md`

The titles and ideas of the day list are kept. The Writes avoid every Write of Stages 1 to 6, the plain program of each lesson's own Watch, Predict, Trace and Fix, and the problems later stages plan. So every Write but Day 106's takes the day's idea to a problem other than the one the day list names:

- **Day 97** (`length`, `charAt`, a loop): at how many places two words differ. One word is Watch 1 to 3, `p1`, the Trace and the Fix (counting a character); two characters read in one round are `p2`.
- **Day 98** (immutability, `==` against `equals`, the literal pool): how many words equal the word before them, with `equals`. The literal pool is Watch 2 and `p2`, `equals` Watch 3 and `p2`, immutability Watch 1, `p1`, the Trace and the Fix. The day list's "literal pool" is said in plain words: "Java keeps one object for each literal text".
- **Day 99** (`substring`, `indexOf`, `contains`, `compareTo`): swapping the parts around the first dash. Cutting at a found place is Watch 2, `p2`, the Trace and the Fix. `contains` and `compareTo` are Watch 3 and `p3`, and the Write does not need them.
- **Day 100** (changing text in place; why loops need it): hiding all but the last k characters. Building text in a loop is Watch 1 and 2; changing characters in place is Watch 3, the Trace and the Fix.
- **Day 101** (two pointers on a String): how many letters must change to make a palindrome. Reversing is Watch 1, `p1` and the Trace; the palindrome check is Watch 2 and 3 and the Fix. The Write is the Fix's loop with a count in place of the early `return false`, one step past it, and the count of rounds is `p2`.
- **Day 102** (vowels, and a count per letter): the letters that are missing from a text. Vowels are Watch 1 and `p1`; a count per letter is Watch 2, `p2`, the Trace and the Fix. Day 129 counts with a map, so the Write is not "a count per letter" alone: it reads the 26 boxes back.
- **Day 103** (case switching, digits inside text): the number made by the digits of a text. Case switching is Watch 1, `p1` and the Trace; the sum of the digits is Watch 2 and 3. The Write uses the step of `p2` (`n * 10 + d`), which Day 53 used on the digits of a number; here the digits come from characters, so it is not Day 53's Write again.
- **Day 104** (`split`, reversing word order, capitalizing): each word backwards, in the same order. Reversing word order is Watch 2, capitalizing Watch 3, and a change in each box `p2` and the Fix.
- **Day 105** (anagrams, the first character that does not repeat): the first letter met a second time. Anagrams are Watch 1 and 2 and `p1`; the first letter that does not repeat is Watch 3 and `p2`. Day 129 plans "first unique" with a map, so neither classic is a Write here. The Write is the other half of the same question and uses the Trace's `boolean` box per letter.
- **Day 106** (compress a String, `file` mode): kept as the day list names it. A run counter is Watch 1, `p1`, the Trace and the Fix; printing each run at a change is Watch 2 and `p2`; a letter and a number in a `StringBuilder` are Watch 3 and `p3`.

One lesson differs from the day list in what it may show, not the Write:

- **Day 98** names the heap graph with `showStrings`, which `MILESTONES.md` builds in M39, after this stage (see "Interpreter features", point 3).
