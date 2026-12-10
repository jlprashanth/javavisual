# Stage 3: Patterns (Days 33 to 50)

The full specification of the 18 Stage 3 lessons, written by P3 (2026-12-10) for M19 (Days 33 to 38), M20 (Days 39 to 44) and M21 (Days 45 to 50). It follows "P milestones: the rules" in `MILESTONES.md` and has the form of the Stage 1 and 2 entries in `CURRICULUM.md`, except that every program, note, answer and text is given in full, so that a lesson file can be written from its entry without new decisions.

## How the entries were made and checked

Every program in this file was run twice: by the current interpreter (`:interp-java` at commit `103ed80`, on the desktop JVM) and by the JDK (OpenJDK 21.0.13). That is every Watch, Predict and Trace program, the Fix's code and fixed code with each Fix test, and the Write's reference solution and every mutant with each Write test: 655 runs. Output and the way each run ended agree in all 655. Every output in this file is the JDK's.

A script then checked each lesson against the rules of `LESSON_FORMAT.md` and the P rules, and every lesson passes all of them:

- Counts and lengths: 2 to 4 Watch segments, 1 to 4 notes of at most 120 characters, segment titles of at most 60, Predict prompts of at most 120, each `why` of at most 160, the Fix story and `bugWhy` of at most 160, two hints of at most 240, at most 4 Write prompt lines of at most 50 characters, 4 to 8 Write tests with one example and at least two edge tests, 3 to 6 mutants.
- Every note, replay, trace row and `ask` position names a step that exists in that program's trace.
- Every Watch, Predict and Trace program stays within 200 steps (the largest is 170); every reference run within 2000.
- Each trace table has 3 to 12 rows, and each column is a variable seen at every row or the output line.
- The Fix's code and fixed code differ in one or two lines, and the code fails at least one Fix test.
- Each mutant changes at most two lines (`find` occurs once on its line), compiles, fails at least one test, never hits the step limit, and gives outputs different from every other mutant.
- Item 7: the Write's solution, with numbers and input names blanked, is not the program of any Watch, Predict, Trace or Fix of its lesson, nor any Stage 1 or 2 Write (read from the lesson files), nor another Stage 3 Write.
- Hint 2 has numbers and none of the code marks `; { } System == <= >= ++ -- += -= && || !=`.
- A Predict item whose answer has more than one line uses `grid` input; no `grid` item is a warm-up source.
- No two lessons use the same warm-up item, and none uses an item an earlier lesson already uses.

## Rules for the whole stage

- **Mode.** `body` for Days 33 to 49 (input `int n`, or `int h`, `int w` on Day 34), `file` for Day 50.
- **The row table first.** Each lesson's Watch 1 starts from the row table of its picture: the segment's title and first note state it, and where Watch 1 has an iteration table it shows the table's numbers as the rows run. The row table of each lesson is given with its entry.
- **Visualizers.** The character grid in every segment and item, with dots on wherever spaces matter; the two-counter grid on every nested loop; the iteration table where a row has a formula.
- **Predict input.** Every Predict item whose answer is a picture of more than one line uses `grid` input (M19 to M21). Answers that are one number or one letter use `text` input. Each lesson has one `text` item with `warmupOk: true`, the warm-up source for a later lesson. Stage 3 has no `choice` items.
- **The ramp.** Days 33 to 36 have one inner loop per row. Days 37 to 40 add a second inner loop (spaces, then stars). Day 41 adds a second outer loop. Days 42 to 44 add one test per place. Days 45 to 49 print numbers and letters. Day 50 is a whole program.
- **Length.** About 20 minutes: Days 33, 34, 35, 37, 38, 39, 40, 46, 48; about 25 minutes: Days 36, 41, 42, 43, 44, 45, 47, 49; about 30 minutes: Day 50. No lesson has more than 3 Watch segments or 3 Predict items.

## Notation

- **Line numbers** count the lines of the program shown, from 1. A `body` lesson file adds the frame above the code, so code line 1 is file line 3: add 2 to every line number of a Watch, Predict, Trace or Fix program in this file when writing the lesson file. That covers note positions, replays, trace rows, `ask` positions, visualizer lines, **and the words "line N" in Predict and Trace prompts**. Mutant line numbers count the solution's lines from 1, as `LESSON_FORMAT.md` section 9.3 does, and need no change. **Fix and Write visualizer lines** (`counterGrid`, `iterationTable`) are in the assembled program, which has one declaration line per input above the code: add 2 plus the number of inputs (3 for one input, 4 for `h` and `w` or `rows` and `cols`). Found in M19 (V21).
- **"line L, hit H"** is a step reference `{ "line": L, "hit": H }`: the H-th step on that line. "event Declare" adds `"event": "Declare"`.
- **Visualizers.** `counterGrid(a, b)` is the two-counter grid with outer loop line a and inner loop line b. `iterationTable(line L: x, y)` is the iteration table on line L with columns x and y. `charGrid (dots on)` is the character grid with dots shown from the start.
- **Trace columns.** A variable name is `{ "var": "name" }`; `out:line` is `{ "out": "line" }`, whose `columnWhy` key is `out`. Every table gives its first row and leaves the rest blank. Rows on two lines use `rows: { "lines": [...] }`.
- **Outputs.** A `/` in an inline output is a line break. Blocks show each line on its own line. Trailing spaces are not shown, because the output check ignores them (`LESSON_FORMAT.md` section 9). "Nothing" is an empty output.
- **Tests.** Write tests are numbered in the order they go in the lesson file. Mutants list the tests they fail by these numbers.

## Warm-ups

| Day | Warm-up item | Its idea |
|---|---|---|
| 33 | `java-s02-l16` `p2` | Day 28: the stars of an upside-down triangle, counted |
| 34 | `java-s02-l13` `p2` | Day 25: how many times println runs in a rectangle |
| 35 | `java-s02-l14` `p1` | Day 26: a place worked out from both counters |
| 36 | `java-s03-l01` `p2` | Day 33: a row count from a rule |
| 37 | `java-s02-l17` `p2` | Day 29: the spaces of a right-aligned triangle, counted |
| 38 | `java-s03-l04` `p2` | Day 36: n - i + 1 |
| 39 | `java-s03-l06` `p3` | Day 38: spaces + stars in a row |
| 40 | `java-s03-l07` `p2` | Day 39: 2 x i - 1 |
| 41 | `java-s03-l08` `p2` | Day 40: 2 x (n - i) + 1 |
| 42 | `java-s03-l02` `p3` | Day 34: the places of a rectangle, counted |
| 43 | `java-s03-l10` `p3` | Day 42: the stars of a hollow square |
| 44 | `java-s03-l11` `p2` | Day 43: the stars of a hollow triangle |
| 45 | `java-s03-l03` `p3` | Day 35: a count inside a triangle |
| 46 | `java-s03-l13` `p2` | Day 45: a total declared outside the loops |
| 47 | `java-s03-l14` `p2` | Day 46: a counter across rows |
| 48 | `java-s01-l04` `p3` | Day 4: char arithmetic, c + 2 |
| 49 | `java-s02-l10` `p1` | Day 22: a value built from the one before |
| 50 | `java-s03-l09` `p2` | Day 41: the bottom half of a diamond |

The Stage 1 and 2 items named here are already marked `warmupOk: true` and no lesson uses them yet. Each Stage 3 source item is marked `warmupOk: true` in its entry below. Of the Stage 3 items marked, Day 37 `p2`, Day 44 `p2`, Day 47 `p2`, Day 48 `p2`, Day 49 `p2`, Day 50 `p2` are left for later stages.

## Interpreter features

No lesson needs a feature that `INTERPRETER_SPEC.md` section 6 does not include. Stage 3 uses J2's loops (`for` counting up and down, nested, several in a row, two outer loops), J1a's `if`/`else`, `||`, `boolean` locals, `int` arithmetic with brackets, `char` arithmetic and the cast `(char)` (J1a: "casts between primitive types", used on Day 48), and string joining with `+`. The interpreter at `103ed80` already runs every program in this file exactly as the JDK does.

---

### Day 33 · `java-s03-l01` · Reading a pattern

- **Concept.** Read a pattern before writing it. Number the rows from 1 and write a row table: the row number against what the row holds. The rule that turns i into the count is the inner limit. Check the rule on row 1 and on the last row.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): rows 1 to 4 hold 2, 3, 4, 5 stars: row i has i + 1.
- **Warm-up.** `java-s02-l16` item `p2` (Day 28: the stars of an upside-down triangle, counted).

**Watch**

Watch 1 · `w1` · The row table first: row i has i + 1 stars (71 steps). Viz: iterationTable(line 2: i, stars), counterGrid(2, 4), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int stars = i + 1;
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
**
***
****
*****
```

Notes:
- line 3, hit 1: "Row 1 of the picture has 2 stars, row 2 has 3. The table says: row i has i + 1."
- line 7, hit 1: "Row 1 is done. println ends it, so row 2 starts on a new line."
- line 3, hit 4: "Row 4: 4 + 1 = 5 stars. The rule gives the right count on the last row too."

Watch 2 · `w2` · One change: the rule is i (59 steps). Viz: iterationTable(line 2: i, stars), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int stars = i;
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
*
**
***
****
```

Notes:
- line 3, hit 1: "Check the rule on row 1: the picture has 2 stars, but i gives 1."
- line 7, hit 4: "Every row is one star short. A wrong rule shows up on row 1 already."

Watch 3 · `w3` · A rule that counts down: 6 - i (71 steps). Viz: iterationTable(line 2: i, stars), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int stars = 6 - i;
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
*****
****
***
**
```

Notes:
- line 3, hit 1: "This picture shrinks: 5, 4, 3, 2. Row 1 has 5, and 6 - 1 is 5."
- line 3, hit 4: "Last row: 6 - 4 = 2. The table and the rule agree on the first and the last row."

**Predict**

`p1` · "Each row has stars = i * i. What does this print?" Asks the output; input `grid`, review `w1`; 65 steps. Practises: a count worked out from i with a rule.

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    int stars = i * i;
    for (int j = 1; j <= stars; j++) {
        System.out.print("#");
    }
    System.out.println();
}
```

Answer:

```text
#
####
#########
```

Wrong answer 1:

```text
#
##
###
```

Why: "stars is i * i, not i. Row 2 has 2 x 2 = 4 and row 3 has 3 x 3 = 9." Replay line 3, hit 2.

Wrong answer 2:

```text
#
####
######
```

Why: "Row 3 has 3 x 3 = 9 stars. 3 + 3 = 6 would be i + i." Replay line 3, hit 3.

`p2` · "What is stars in row 4, right after line 3 runs?" Asks the value of `stars` at line 3, hit 4; input `text`, review `w1`, `warmupOk: true`; 155 steps. Practises: a rule that multiplies i.

```java
int n = 5;
for (int i = 1; i <= n; i++) {
    int stars = 3 * i - 1;
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Answer: `11`.

Wrong answer 1: `12`. Why: "3 x 4 = 12, and then the rule takes 1 away: 11." Replay line 3, hit 4.

Wrong answer 2: `4`. Why: "4 is i, the row number. stars is 3 x i - 1." Replay line 3, hit 4.

**Trace table**

`t1` · "One row each time line 3 runs. Write i and stars right after it runs." Rows: each time line 3 runs (`line`) (4 rows, 83 steps). Columns: `i`, `stars`. Given: the first row. Viz: iterationTable(line 2: i, stars), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int stars = i + 2;
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

| i | stars |
|---|---|
| `1` | `3` |
| `2` | `4` |
| `3` | `5` |
| `4` | `6` |

Column why: `i`: "i is the row number: 1, 2, 3, 4." `stars`: "stars is i + 2. Row 1 has 1 + 2 = 3."

**Planted bug (Fix)**

Story: "Row 1 should have 1 star, and each row 3 more than the row above: 1, 4, 7 and so on. It prints other rows." Viz: charGrid.

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i + 3; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Fixed: line 2: `for (int j = 1; j <= 3 * i - 2; j++) {`.

bugWhy: "i + 3 adds 3 only once: 4, 5, 6. 3 more each row is 3 x i, and row 1 must have 1, so 3 x i - 2."

Tests:
Fix test 1: `n = 3`. Expected:

```text
*
****
*******
```

The planted bug prints:

```text
****
*****
******
```

Fix test 2: `n = 1` [edge: one row]. Expected: `*`.
The planted bug prints `****`.

Fix test 3: `n = 4`. Expected:

```text
*
****
*******
**********
```

The planted bug prints:

```text
****
*****
******
*******
```

**From scratch** (`body`, input `int n`). Viz: counterGrid(1, 2), charGrid.

Prompt (one line each, at most 50 characters):

```text
Print n rows of stars. Row 1 has 2 stars,
and each row has 2 more than the row above.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 3` [example]

```text
**
****
******
```

Test 2: `n = 1` → `**` [edge: one row]

Test 3: `n = 0` → nothing [edge: no rows]

Test 4: `n = 5`

```text
**
****
******
********
**********
```

Reference solution:

```java
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= 2 * i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `rule-i`: line 2: `j <= 2 * i` → `j <= i`. Fails tests 1, 2, 4. Why: "Each row has i stars, half of what it needs. Row 1 has 2 stars and row 3 has 6."
- `rule-plus-2`: line 2: `j <= 2 * i` → `j <= i + 2`. Fails tests 1, 2, 4. Why: "Row 1 is right, but each row has only 1 more star. 2 more each row means 2 x the row number."
- `every-row-2n`: line 2: `j <= 2 * i` → `j <= 2 * n`. Fails tests 1, 4. Why: "Every row is as long as the last one. The count must change with the row number i."
- `stops-early`: line 2: `j <= 2 * i` → `j < 2 * i`. Fails tests 1, 2, 4. Why: "Each row is one star short: 1, 3, 5. j must be allowed to reach 2 x i."

Hint 1: "Make a row table first: row 1 has 2 stars, row 2 has 4, row 3 has 6. That rule is the inner limit."

Hint 2 (the worked example): "n is 3. Row 1: 2 x 1 = 2 stars, then a new line. Row 2: 2 x 2 = 4 stars. Row 3: 2 x 3 = 6 stars. So the rows are **, **** and ******."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| n rows, the stars of a row, then a line break | plain use (Days 24, 25, 27) |
| the count of row i is a rule of i that multiplies it (2 x i) | p1 (i * i), p2 (3 * i - 1), the Fix (3 * i - 2) |
| "2 more each row" is 2 x i, not i + 2; check the rule on row 1 | the Fix (3 more each row, starting at 1), Trace (i + 2) |

---

### Day 34 · `java-s03-l02` · Solid square and rectangle

- **Concept.** When every row of the table holds the same count, the inner limit is a fixed number: the picture is a rectangle. The outer limit is the number of rows, the inner limit the width. Two shapes one under the other are two nests, one after the other.
- **Length.** About 20 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): rows 1 to 3 each hold 5 `#`: every row the same.
- **Warm-up.** `java-s02-l13` item `p2` (Day 25: how many times println runs in a rectangle).

**Watch**

Watch 1 · `w1` · A rectangle: every row of the table is 5 (66 steps). Viz: counterGrid(3, 4), charGrid.

```java
int rows = 3;
int cols = 5;
for (int i = 1; i <= rows; i++) {
    for (int j = 1; j <= cols; j++) {
        System.out.print("#");
    }
    System.out.println();
}
```

Output:

```text
#####
#####
#####
```

Notes:
- line 5, hit 1: "Row 1, place 1. The table says every row has 5 places, so the inner limit is cols."
- line 7, hit 1: "Row 1 is 5 wide. Row 2 will be 5 wide too: the limit does not use i."
- line 7, hit 3: "Three rows: the outer limit is the number of rows."

Watch 2 · `w2` · One change: the two limits swapped (76 steps). Viz: counterGrid(3, 4), charGrid.

```java
int rows = 3;
int cols = 5;
for (int i = 1; i <= cols; i++) {
    for (int j = 1; j <= rows; j++) {
        System.out.print("#");
    }
    System.out.println();
}
```

Output:

```text
###
###
###
###
###
```

Notes:
- line 7, hit 1: "Now each row is 3 wide: the inner limit makes the width."
- line 7, hit 5: "Five rows of 3. The outer limit makes the rows, whatever it is called."

Watch 3 · `w3` · Two nests, one after the other (67 steps). Viz: counterGrid(7, 8), charGrid.

```java
for (int i = 1; i <= 2; i++) {
    for (int j = 1; j <= 3; j++) {
        System.out.print("#");
    }
    System.out.println();
}
for (int i = 1; i <= 3; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
###
###
*
**
***
```

Notes:
- line 5, hit 2: "The first nest is finished: two rows of 3."
- line 9, hit 1: "The second nest starts. Its i is new and starts at 1 again."
- line 11, hit 3: "Its rows come below the first nest, because each row ended with println."

**Predict**

`p1` · "Which limit makes the rows? What does this print?" Asks the output; input `grid`, review `w2`; 48 steps. Practises: the outer limit is the number of rows.

```java
for (int i = 1; i <= 4; i++) {
    for (int j = 1; j <= 2; j++) {
        System.out.print("#");
    }
    System.out.println();
}
```

Answer:

```text
##
##
##
##
```

Wrong answer 1:

```text
####
####
```

Why: "The outer loop makes the rows: 4 of them. The inner loop makes each row 2 wide." Replay line 5, hit 1.

`p2` · "Two nests, one after the other. What does this print?" Asks the output; input `grid`, review `w3`; 53 steps. Practises: a second nest after the first, its rows below.

```java
for (int i = 1; i <= 2; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
for (int i = 1; i <= 2; i++) {
    for (int j = 1; j <= 3; j++) {
        System.out.print("-");
    }
    System.out.println();
}
```

Answer:

```text
*
**
---
---
```

Wrong answer 1:

```text
*---
**---
```

Why: "The second nest starts after the first has finished. Its rows come below, on new lines." Replay line 9, hit 1.

Wrong answer 2:

```text
*
**
---
```

Why: "The second nest runs its outer loop 2 times, so it prints 2 rows of dashes." Replay line 11, hit 2.

`p3` · "How many times does line 5 run?" Asks how many times line 5 runs; input `text`, review `w1`, `warmupOk: true`; 52 steps. Practises: rows x width.

```java
int rows = 2;
int cols = 6;
for (int i = 1; i <= rows; i++) {
    for (int j = 1; j <= cols; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Answer: `12`.

Wrong answer 1: `8`. Why: "2 + 6 adds the limits. There are 2 rows of 6 stars: 2 x 6." Replay line 5, hit 7.

Wrong answer 2: `6`. Why: "That is one row. The outer loop runs the whole inner loop again for row 2." Replay line 5, hit 7.

**Trace table**

`t1` · "One row each time line 3 or line 9 runs. Write i, j and the output line so far." Rows: each time line 3 or 9 runs (`lines`) (7 rows, 47 steps). Columns: `i`, `j`, `out:line`. Given: the first row. Viz: counterGrid(7, 8), charGrid.

```java
for (int i = 1; i <= 2; i++) {
    for (int j = 1; j <= 2; j++) {
        System.out.print("#");
    }
    System.out.println();
}
for (int i = 1; i <= 2; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print(".");
    }
    System.out.println();
}
```

| i | j | out:line |
|---|---|---|
| `1` | `1` | `#` |
| `1` | `2` | `##` |
| `2` | `1` | `#` |
| `2` | `2` | `##` |
| `1` | `1` | `.` |
| `2` | `1` | `.` |
| `2` | `2` | `..` |

Column why: `i`: "The second nest has its own i. It starts at 1 again." `j`: "j starts at 1 in every row." `out`: "Each row starts on a new line, also in the second nest."

**Planted bug (Fix)**

Story: "This should print a rectangle: rows lines, each cols stars wide." Viz: counterGrid(1, 2), charGrid.

Code given (inputs: cols, rows):

```java
for (int i = 1; i <= cols; i++) {
    for (int j = 1; j <= rows; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Fixed: line 1: `for (int i = 1; i <= rows; i++) {`; line 2: `for (int j = 1; j <= cols; j++) {`.

bugWhy: "The outer loop makes the rows, so its limit is rows. The inner loop makes the width: cols."

Tests:
Fix test 1: `rows = 2, cols = 4`. Expected:

```text
****
****
```

The planted bug prints:

```text
**
**
**
**
```

Fix test 2: `rows = 3, cols = 1` [edge: one column]. Expected:

```text
*
*
*
```

The planted bug prints `***`.

Fix test 3: `rows = 1, cols = 1` [edge: one star]. Expected: `*`.
The planted bug prints the same (this test passes).

**From scratch** (`body`, input `int h`, input `int w`). Viz: counterGrid(1, 2), charGrid. (M19: the spec said counterGrid(3, 4), Watch 1's numbers; the solution's first nest is lines 1 and 2.)

Prompt (one line each, at most 50 characters):

```text
Print h lines of w # signs.
Under them, print h lines of w dots.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `h = 2, w = 3` [example]

```text
###
###
...
...
```

Test 2: `h = 1, w = 1` [edge: one line of each]

```text
#
.
```

Test 3: `h = 0, w = 4` → nothing [edge: no lines]

Test 4: `h = 3, w = 2`

```text
##
##
##
..
..
..
```

Test 5: `h = 2, w = 5`

```text
#####
#####
.....
.....
```

Reference solution:

```java
for (int i = 1; i <= h; i++) {
    for (int j = 1; j <= w; j++) {
        System.out.print("#");
    }
    System.out.println();
}
for (int i = 1; i <= h; i++) {
    for (int j = 1; j <= w; j++) {
        System.out.print(".");
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `first-limits-swapped`: line 1: `i <= h` → `i <= w`; and line 2: `j <= w` → `j <= h`. Fails tests 1, 4, 5. Why: "The # block is w lines of h. The outer loop makes the lines: h of them, each w wide."
- `dots-same-sign`: line 9: `"."` → `"#"`. Fails tests 1, 2, 4, 5. Why: "The second block prints # signs too. Under the # block come h lines of dots."
- `dots-one-short`: line 7: `i <= h` → `i < h`. Fails tests 1, 2, 4, 5. Why: "One line of dots is missing. The dots block has h lines, as many as the # block."
- `dots-no-line-break`: line 11: delete `System.out.println();`. Fails tests 1, 4, 5. Why: "The dots run on in one long line. Each line of dots needs its own line break."

Hint 1: "Write one nest for the # block, then a second nest under it for the dots."

Hint 2 (the worked example): "h is 2 and w is 3. First nest: line 1 is ###, line 2 is ###. It is done after 2 lines. Second nest: line 1 is three dots, line 2 is three dots. That is 4 lines in all."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the outer limit is the number of lines (h), the inner limit the width (w) | p1, the Fix (limits swapped), p3 |
| a second nest after the first; its lines come below and its i starts again | p2, Trace (two nests) |
| print, then println after each line | plain use (Day 25) |

---

### Day 35 · `java-s03-l03` · Left triangle

- **Concept.** When the row table says row i holds i places, the inner limit is i. What each place shows can depend on j, the place in the row: an if inside the inner loop chooses it.
- **Length.** About 20 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): rows 1 to 4 hold 1, 2, 3, 4 stars: row i has i.
- **Warm-up.** `java-s02-l14` item `p1` (Day 26: a place worked out from both counters).

**Watch**

Watch 1 · `w1` · The row table: row i has i stars (59 steps). Viz: iterationTable(line 2: i, stars), counterGrid(2, 4), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int stars = i;
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
*
**
***
****
```

Notes:
- line 3, hit 1: "Row 1 has 1 star, row 2 has 2. Row i has i stars."
- line 7, hit 4: "The grid of runs is a triangle too: row i ran the inner body i times."

Watch 2 · `w2` · One change: print j instead of a star (55 steps). Viz: counterGrid(2, 3), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print(j);
    }
    System.out.println();
}
```

Output:

```text
1
12
123
1234
```

Notes:
- line 4, hit 3: "Row 2, place 2 prints 2. j is the place in the row."
- line 6, hit 4: "Every row starts at place 1. Each place shows its own j."

Watch 3 · `w3` · An if on j chooses what a place shows (65 steps). Viz: counterGrid(2, 3), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        if (j == 1) {
            System.out.print("#");
        } else {
            System.out.print("*");
        }
    }
    System.out.println();
}
```

Output:

```text
#
#*
#**
#***
```

Notes:
- line 4, hit 1: "Place 1 of row 1: j == 1 is true, so #."
- line 7, hit 1: "Row 2, place 2: j == 1 is false, so the else prints a star."

**Predict**

`p1` · "Each place prints j % 2. What does this print?" Asks the output; input `grid`, review `w2`; 55 steps. Practises: odd and even places with j % 2.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print(j % 2);
    }
    System.out.println();
}
```

Answer:

```text
1
10
101
1010
```

Wrong answer 1:

```text
1
01
101
0101
```

Why: "j starts at 1 in every row, and 1 % 2 is 1. So every row starts with 1." Replay line 4, hit 2.

Wrong answer 2:

```text
1
00
111
0000
```

Why: "j % 2 uses the place j, not the row i. In row 2 the places are 1 and 2: 1 % 2 is 1, 2 % 2 is 0." Replay line 4, hit 3.

`p2` · "The if compares j with i. What does this print?" Asks the output; input `grid`, review `w3`; 65 steps. Practises: an if/else inside the inner loop of a triangle.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        if (j == i) {
            System.out.print("*");
        } else {
            System.out.print(".");
        }
    }
    System.out.println();
}
```

Answer:

```text
*
.*
..*
...*
```

Wrong answer 1:

```text
*
*.
*..
*...
```

Why: "j == i is true at the last place of a row, not the first. Row 2 is a dot, then a star." Replay line 7, hit 1.

Wrong answer 2:

```text
*
**
***
****
```

Why: "Only one place in each row has j == i. The other places print a dot." Replay line 7, hit 1.

`p3` · "What does count hold at the end?" Asks the value of `count` when the program ends; input `text`, review `w3`, `warmupOk: true`; 55 steps. Practises: an if on j % 2 inside a triangle.

```java
int count = 0;
for (int i = 1; i <= 4; i++) {
    for (int j = 1; j <= i; j++) {
        if (j % 2 == 0) {
            count++;
        }
    }
}
```

Answer: `4`.

Wrong answer 1: `2`. Why: "Every row is checked, not only row 4. Rows 2, 3 and 4 have even places: 1 + 1 + 2." Replay line 5, hit 2.

Wrong answer 2: `5`. Why: "Only places 2 and 4 are even. Row 4 has two of them, rows 2 and 3 one each, row 1 none." Replay line 5, hit 4.

**Trace table**

`t1` · "One row each time line 5 runs. Write i, j and cell right after it runs." Rows: each time line 5 runs (`line`) (6 rows, 44 steps). Columns: `i`, `j`, `cell`. Given: the first row. Viz: counterGrid(2, 3), charGrid.

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        int cell = j % 2;
        System.out.print(cell);
    }
    System.out.println();
}
```

| i | j | cell |
|---|---|---|
| `1` | `1` | `1` |
| `2` | `1` | `1` |
| `2` | `2` | `0` |
| `3` | `1` | `1` |
| `3` | `2` | `0` |
| `3` | `3` | `1` |

Column why: `i`: "i is the row: row i has i places." `j`: "j starts at 1 in every row and stops at i." `cell`: "cell is j % 2: 1 for an odd place, 0 for an even one."

**Planted bug (Fix)**

Story: "Row i should have i stars, then the row number: *1, then **2, then ***3." Viz: counterGrid(1, 2), charGrid.

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    for (int j = 1; j < i; j++) {
        System.out.print("*");
    }
    System.out.println(i);
}
```

Fixed: line 2: `for (int j = 1; j <= i; j++) {`.

bugWhy: "j < i stops one star early, so row 1 had no star. Row i has i stars: j runs up to i."

Tests:
Fix test 1: `n = 3`. Expected:

```text
*1
**2
***3
```

The planted bug prints:

```text
1
*2
**3
```

Fix test 2: `n = 1` [edge: one row]. Expected: `*1`.
The planted bug prints `1`.

Fix test 3: `n = 4`. Expected:

```text
*1
**2
***3
****4
```

The planted bug prints:

```text
1
*2
**3
***4
```

**From scratch** (`body`, input `int n`). Viz: counterGrid(1, 2), charGrid.

Prompt (one line each, at most 50 characters):

```text
Print n rows. Row i has i signs.
Places 1, 3, 5 ... of a row are *,
places 2, 4, 6 ... are -.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 4` [example]

```text
*
*-
*-*
*-*-
```

Test 2: `n = 1` → `*` [edge: one row]

Test 3: `n = 0` → nothing [edge: no rows]

Test 4: `n = 2`

```text
*
*-
```

Test 5: `n = 6`

```text
*
*-
*-*
*-*-
*-*-*
*-*-*-
```

Reference solution:

```java
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        if (j % 2 == 1) {
            System.out.print("*");
        } else {
            System.out.print("-");
        }
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `tests-i`: line 3: `j % 2` → `i % 2`. Fails tests 1, 4, 5. Why: "Whole rows are * or -. The sign depends on the place j in the row, not on the row i."
- `odd-even-swapped`: line 3: `== 1` → `== 0`. Fails tests 1, 2, 4, 5. Why: "Every row starts with -. Place 1 is odd, and odd places are *."
- `limit-n`: line 2: `j <= i` → `j <= n`. Fails tests 1, 4, 5. Why: "Every row has n signs. Row i has i signs, so the inner loop stops at i."
- `stops-early`: line 2: `j <= i` → `j < i`. Fails tests 1, 2, 4, 5. Why: "Each row is one sign short, and row 1 is empty. j must reach i."

Hint 1: "Make a triangle: row i has i places. In each place, an if on j decides between * and -."

Hint 2 (the worked example): "n is 3. Row 1 has 1 place: place 1 is odd, so *. Row 2: place 1 gives *, place 2 is even, so -. That is *-. Row 3: *, -, then place 3 is odd: *-*."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| row i has i places: the inner limit is i | the Fix (row i has i stars, then its number), Trace |
| odd or even place: j % 2 | p1 (prints j % 2), Trace (cell = j % 2), p3 |
| an if/else inside the inner loop picks the sign | p2 (j == i), p3 |

---

### Day 36 · `java-s03-l04` · Upside-down left triangle

- **Concept.** Row i of an upside-down triangle holds n - i + 1: n in row 1, 1 in row n. The same picture comes from an outer loop that counts down. An inner loop can count down too, from a start worked out from i.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): rows 1 to 4 hold 4, 3, 2, 1 stars: row i has n - i + 1.
- **Warm-up.** `java-s03-l01` item `p2` (Day 33: a row count from a rule).

**Watch**

Watch 1 · `w1` · The row table: n, n - 1, ... 1 (59 steps). Viz: iterationTable(line 2: i, stars), counterGrid(2, 4), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int stars = n - i + 1;
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
****
***
**
*
```

Notes:
- line 3, hit 1: "Row 1 has n = 4 stars. 4 - 1 + 1 is 4."
- line 3, hit 4: "Row 4 has 1 star: 4 - 4 + 1. Row plus stars is always n + 1."

Watch 2 · `w2` · Another way: the outer loop counts down (55 steps). Viz: counterGrid(2, 3), charGrid.

```java
int n = 4;
for (int i = n; i >= 1; i--) {
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
****
***
**
*
```

Notes:
- line 6, hit 1: "i starts at n, so the first row has 4 stars."
- line 6, hit 4: "The same picture. Here i is the count, so the limit is just i."

Watch 3 · `w3` · An inner loop that counts down (55 steps). Viz: counterGrid(1, 2), charGrid.

```java
for (int i = 1; i <= 3; i++) {
    for (int j = 4; j >= 1; j--) {
        System.out.print(j);
    }
    System.out.println();
}
```

Output:

```text
4321
4321
4321
```

Notes:
- line 3, hit 1: "j starts at 4 and goes down: j--."
- line 3, hit 4: "j reached 1. The check is j >= 1, so 1 is printed too."

**Predict**

`p1` · "The inner loop counts down from i. What does this print?" Asks the output; input `grid`, review `w3`; 37 steps. Practises: an inner loop that counts down from a start worked out from i.

```java
for (int i = 1; i <= 3; i++) {
    for (int j = i; j >= 1; j--) {
        System.out.print(j);
    }
    System.out.println();
}
```

Answer:

```text
1
21
321
```

Wrong answer 1:

```text
1
12
123
```

Why: "j starts at i and goes down, so row 3 starts with 3: 321." Replay line 3, hit 4.

Wrong answer 2:

```text
3
32
321
```

Why: "j starts at i, not at 3. Row 1 starts at 1." Replay line 3, hit 1.

`p2` · "What is stars in row 3, right after line 3 runs?" Asks the value of `stars` at line 3, hit 3; input `text`, review `w1`, `warmupOk: true`; 104 steps. Practises: n - i + 1.

```java
int n = 6;
for (int i = 1; i <= n; i++) {
    int stars = n - i + 1;
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Answer: `4`.

Wrong answer 1: `3`. Why: "n - i is 3, but the rule adds 1: row 1 must have all 6." Replay line 3, hit 3.

Wrong answer 2: `6`. Why: "6 is row 1. Row 3 is two rows further: 6 - 3 + 1." Replay line 3, hit 3.

**Trace table**

`t1` · "One row each time line 3 runs. Write i and j right after it runs." Rows: each time line 3 runs (`line`) (7 rows, 35 steps). Columns: `i`, `j`. Given: the first row. Viz: counterGrid(1, 2), charGrid.

```java
for (int i = 1; i <= 2; i++) {
    for (int j = i + 2; j >= 1; j--) {
        System.out.print(j);
    }
    System.out.println();
}
```

| i | j |
|---|---|
| `1` | `3` |
| `1` | `2` |
| `1` | `1` |
| `2` | `4` |
| `2` | `3` |
| `2` | `2` |
| `2` | `1` |

Column why: `i`: "i is the row: 1, then 2." `j`: "j starts at i + 2 and goes down to 1."

**Planted bug (Fix)**

Story: "This should print n rows of stars: n in the first row and one fewer in each next row." Viz: counterGrid(1, 2), charGrid.

Code given (inputs: n):

```java
for (int i = n; i >= 1; i--) {
    for (int j = 1; j <= n - i + 1; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Fixed: line 2: `for (int j = 1; j <= i; j++) {`.

bugWhy: "The outer loop already counts down, so i is the count. n - i + 1 belongs to the loop that counts up."

Tests:
Fix test 1: `n = 4`. Expected:

```text
****
***
**
*
```

The planted bug prints:

```text
*
**
***
****
```

Fix test 2: `n = 1` [edge: one row]. Expected: `*`.
The planted bug prints the same (this test passes).

Fix test 3: `n = 3`. Expected:

```text
***
**
*
```

The planted bug prints:

```text
*
**
***
```

**From scratch** (`body`, input `int n`). Viz: counterGrid(1, 2), charGrid.

Prompt (one line each, at most 50 characters):

```text
Print n lines. Line 1 counts down from n to 1,
line 2 from n - 1 to 1, and so on.
Put a space after each number.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 4` [example]

```text
4 3 2 1
3 2 1
2 1
1
```

Test 2: `n = 1` → `1` [edge: one line]

Test 3: `n = 0` → nothing [edge: no lines]

Test 4: `n = 3`

```text
3 2 1
2 1
1
```

Test 5: `n = 6`

```text
6 5 4 3 2 1
5 4 3 2 1
4 3 2 1
3 2 1
2 1
1
```

Reference solution:

```java
for (int i = 1; i <= n; i++) {
    for (int j = n - i + 1; j >= 1; j--) {
        System.out.print(j + " ");
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `starts-at-n-minus-i`: line 2: `int j = n - i + 1` → `int j = n - i`. Fails tests 1, 2, 4, 5. Why: "Every line starts one too low, and the last line is empty. Line 1 must start at n."
- `counts-up`: line 2: `int j = n - i + 1; j >= 1; j--` → `int j = 1; j <= n - i + 1; j++`. Fails tests 1, 4, 5. Why: "The lines have the right length but count up. Start at the big number and go down."
- `starts-at-i`: line 2: `int j = n - i + 1` → `int j = i`. Fails tests 1, 4, 5. Why: "The lines grow instead of shrink. Line 1 starts at n: the start is n - i + 1."
- `stops-at-2`: line 2: `j >= 1` → `j > 1`. Fails tests 1, 2, 4, 5. Why: "No line ends with 1. The check must let j reach 1."

Hint 1: "For line i, an inner loop starts at n - i + 1 and counts down to 1."

Hint 2 (the worked example): "n is 4. Line 1 starts at 4 - 1 + 1 = 4 and goes down: 4 3 2 1. Line 2 starts at 4 - 2 + 1 = 3: 3 2 1. Line 3: 2 1. Line 4: 1."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| line i starts at n - i + 1 | p2, the Fix (the two ways mixed up) |
| an inner loop that counts down to 1 (j--, j >= 1) | p1, Trace |
| a space after each number | plain use (Days 27, 28) |

---

### Day 37 · `java-s03-l05` · Right-aligned triangle

- **Concept.** A right-aligned row has two parts: spaces, then stars. The row table gets two columns. The stars of every row end in the same column, so spaces + stars is the same in every row: the spaces are the full width minus the stars.
- **Length.** About 20 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): spaces 3, 2, 1, 0 and stars 1, 2, 3, 4: n - i spaces, then i stars.
- **Warm-up.** `java-s02-l17` item `p2` (Day 29: the spaces of a right-aligned triangle, counted).

**Watch**

Watch 1 · `w1` · Two columns in the table: spaces and stars (89 steps). Viz: iterationTable(line 2: i, spaces, stars), charGrid (dots on).

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int spaces = n - i;
    int stars = i;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
   *
  **
 ***
****
```

Notes:
- line 4, hit 1: "Row 1: 3 spaces and 1 star. Turn the dots on to see the spaces."
- line 9, hit 1: "The star is in column 4, the last column."
- line 4, hit 4: "Row 4: 0 spaces and 4 stars. spaces + stars is 4 in every row."

Watch 2 · `w2` · One change: the width is n + 2 (113 steps). Viz: iterationTable(line 2: i, spaces, stars), charGrid (dots on).

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int spaces = n + 2 - i;
    int stars = i;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
     *
    **
   ***
  ****
```

Notes:
- line 4, hit 1: "Row 1 now has 5 spaces. Every row has 2 more."
- line 11, hit 4: "The triangle moved 2 places right. It still ends in one column: spaces + stars is 6."

**Predict**

`p1` · "The spaces loop runs to 2 * (n - i). What does this print?" Asks the output; input `grid`, review `w1`; 62 steps. Practises: a spaces count with 2 x.

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= 2 * (n - i); s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Answer:

```text
    *
  **
***
```

Wrong answer 1:

```text
  *
 **
***
```

Why: "Row 1 has 2 x (3 - 1) = 4 spaces, not 2." Replay line 4, hit 4.

Wrong answer 2:

```text
    *
  **
  ***
```

Why: "Row 3 has 2 x (3 - 3) = 0 spaces, so it starts at the left edge." Replay line 7, hit 4.

`p2` · "How many # signs does this print in total?" Asks how many times line 4 runs; input `text`, review `w1`, `warmupOk: true`; 56 steps. Practises: 2 x i signs in row i.

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= 2 * i; j++) {
        System.out.print("#");
    }
    System.out.println();
}
```

Answer: `12`.

Wrong answer 1: `6`. Why: "Each row has 2 x i signs: 2, 4 and 6. 6 is only the last row." Replay line 4, hit 12.

Wrong answer 2: `9`. Why: "Row i has 2 x i signs: 2 + 4 + 6." Replay line 4, hit 12.

**Trace table**

`t1` · "One row each time line 4 runs. Write i, spaces and stars right after it runs." Rows: each time line 4 runs (`line`) (4 rows, 107 steps). Columns: `i`, `spaces`, `stars`. Given: the first row. Viz: iterationTable(line 2: i, spaces, stars), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int spaces = 2 * (n - i);
    int stars = i;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

| i | spaces | stars |
|---|---|---|
| `1` | `6` | `1` |
| `2` | `4` | `2` |
| `3` | `2` | `3` |
| `4` | `0` | `4` |

Column why: `i`: "i is the row number." `spaces`: "spaces is 2 x (n - i): 2 x 3 = 6 in row 1." `stars`: "stars is i."

**Planted bug (Fix)**

Story: "This should print a right-aligned triangle: row i ends with i stars, and all rows end in the same column." Viz: counterGrid(1, 2), charGrid (dots on).

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    for (int s = 1; s < n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Fixed: line 2: `for (int s = 1; s <= n - i; s++) {`.

bugWhy: "s < n - i gave one space too few, so the upper rows slid left. Row i needs n - i spaces."

Tests:
Fix test 1: `n = 3`. Expected:

```text
  *
 **
***
```

The planted bug prints:

```text
 *
**
***
```

Fix test 2: `n = 4`. Expected:

```text
   *
  **
 ***
****
```

The planted bug prints:

```text
  *
 **
***
****
```

Fix test 3: `n = 1` [edge: one row]. Expected: `*`.
The planted bug prints the same (this test passes).

**From scratch** (`body`, input `int n`). Viz: counterGrid(1, 2), charGrid (dots on).

Prompt (one line each, at most 50 characters):

```text
Print n lines. Line i has 2 x i # signs.
Spaces in front push the lines right,
so all lines end in the same column.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 3` [example]

```text
    ##
  ####
######
```

Test 2: `n = 1` → `##` [edge: one line]

Test 3: `n = 0` → nothing [edge: no lines]

Test 4: `n = 2`

```text
  ##
####
```

Test 5: `n = 4`

```text
      ##
    ####
  ######
########
```

Reference solution:

```java
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= 2 * (n - i); s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i; j++) {
        System.out.print("#");
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `spaces-not-doubled`: line 2: `s <= 2 * (n - i)` → `s <= n - i`. Fails tests 1, 4, 5. Why: "The right edge is not straight. Each line grows by 2 signs, so the spaces shrink by 2."
- `signs-not-doubled`: line 5: `j <= 2 * i` → `j <= i`. Fails tests 1, 2, 4, 5. Why: "Each line has i signs, half of what it needs. Line i has 2 x i # signs."
- `spaces-grow`: line 2: `s <= 2 * (n - i)` → `s <= 2 * i`. Fails tests 1, 2, 4, 5. Why: "The spaces grow as the lines go down. The longest line, the last one, has none in front."
- `spaces-one-short`: line 2: `s <= 2 * (n - i)` → `s < 2 * (n - i)`. Fails tests 1, 4, 5. Why: "The upper lines are one place too far left. s must be allowed to reach 2 x (n - i)."

Hint 1: "Work out the width first: the last line is 2 x n wide. Line i has 2 x i signs; spaces fill the rest in front."

Hint 2 (the worked example): "n is 3, so the last line is 6 wide. Line 1 has 2 signs, so 6 - 2 = 4 spaces first. Line 2: 4 signs and 2 spaces. Line 3: 6 signs and no spaces."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| spaces first, then the signs: two inner loops in one line | the Fix; plain use (Day 29) |
| 2 x i signs in line i | p2 |
| spaces = width minus signs: 2 x (n - i) | p1, Trace |

---

### Day 38 · `java-s03-l06` · Upside-down right-aligned triangle

- **Concept.** Turn a right-aligned triangle upside down and the spaces grow while the stars shrink: row i has i - 1 spaces and n - i + 1 stars. What a place shows can also be a number from the row table.
- **Length.** About 20 minutes: 2 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): spaces 0, 1, 2, 3 and stars 4, 3, 2, 1: i - 1 spaces, then n - i + 1 stars.
- **Warm-up.** `java-s03-l04` item `p2` (Day 36: n - i + 1).

**Watch**

Watch 1 · `w1` · The table: spaces grow, stars shrink (89 steps). Viz: iterationTable(line 2: i, spaces, stars), charGrid (dots on).

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int spaces = i - 1;
    int stars = n - i + 1;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
****
 ***
  **
   *
```

Notes:
- line 4, hit 1: "Row 1: no spaces and 4 stars."
- line 4, hit 2: "Row 2: 1 space and 3 stars. Each row moves one place right and loses one star."
- line 11, hit 4: "Every row ends in column 4: spaces + stars is n."

Watch 2 · `w2` · One change: the stars grow too (89 steps). Viz: iterationTable(line 2: i, spaces, stars), charGrid (dots on).

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int spaces = i - 1;
    int stars = i;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
*
 **
  ***
   ****
```

Notes:
- line 11, hit 2: "Row 2 starts one place right and has 2 stars. The right edge moves too."
- line 11, hit 4: "A slanted shape, not a triangle. For the triangle the stars must shrink."

**Predict**

`p1` · "Dashes first, then stars. What does this print?" Asks the output; input `grid`, review `w1`; 53 steps. Practises: i - 1 in front, n - i + 1 after.

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= i - 1; s++) {
        System.out.print("-");
    }
    for (int j = 1; j <= n - i + 1; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Answer:

```text
***
-**
--*
```

Wrong answer 1:

```text
-***
--**
---*
```

Why: "Row 1 has i - 1 = 0 dashes. The dashes loop does not run at all in row 1." Replay line 7, hit 1.

Wrong answer 2:

```text
***
-**
--***
```

Why: "The stars loop stops at n - i + 1, which shrinks: row 3 has 1 star." Replay line 7, hit 6.

`p2` · "Each place prints k. What does this print?" Asks the output; input `grid`, review `w1`; 40 steps. Practises: a place prints the row's count.

```java
for (int i = 1; i <= 3; i++) {
    int k = 4 - i;
    for (int j = 1; j <= k; j++) {
        System.out.print(k);
    }
    System.out.println();
}
```

Answer:

```text
333
22
1
```

Wrong answer 1:

```text
111
22
3
```

Why: "The places print k, not i. k is 4 - i: 3 in row 1." Replay line 4, hit 1.

Wrong answer 2:

```text
123
12
1
```

Why: "The places print k, not j. Every place of a row prints the same k." Replay line 4, hit 2.

`p3` · "What is width in row 4, right after line 5 runs?" Asks the value of `width` at line 5, hit 4; input `text`, review `w1`, `warmupOk: true`; 130 steps. Practises: spaces + stars is n in every row.

```java
int n = 5;
for (int i = 1; i <= n; i++) {
    int spaces = i - 1;
    int stars = n - i + 1;
    int width = spaces + stars;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Answer: `5`.

Wrong answer 1: `4`. Why: "Row 4 has 3 spaces and 2 stars. Together they are 5, as in every row." Replay line 5, hit 4.

Wrong answer 2: `2`. Why: "2 is the stars only. width adds the spaces: 3 + 2." Replay line 5, hit 4.

**Trace table**

`t1` · "One row each time line 4 runs. Write i, spaces and stars right after it runs." Rows: each time line 4 runs (`line`) (4 rows, 89 steps). Columns: `i`, `spaces`, `stars`. Given: the first row. Viz: iterationTable(line 2: i, spaces, stars), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int spaces = i - 1;
    int stars = n - i + 1;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(".");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("#");
    }
    System.out.println();
}
```

| i | spaces | stars |
|---|---|---|
| `1` | `0` | `4` |
| `2` | `1` | `3` |
| `3` | `2` | `2` |
| `4` | `3` | `1` |

Column why: `i`: "i is the row number." `spaces`: "spaces is i - 1: row 1 has none." `stars`: "stars is n - i + 1: row 1 has n."

**Planted bug (Fix)**

Story: "Row 1 should start at the left edge with n stars. Each next row starts one place further right, with one star fewer." Viz: counterGrid(1, 2), charGrid (dots on).

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= n - i + 1; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Fixed: line 2: `for (int s = 1; s <= i - 1; s++) {`.

bugWhy: "Row 1 started with a space. Row i has i - 1 spaces, so row 1 has none."

Tests:
Fix test 1: `n = 3`. Expected:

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

Fix test 2: `n = 1` [edge: one row]. Expected: `*`.
The planted bug prints:

```text
 *
```

Fix test 3: `n = 4`. Expected:

```text
****
 ***
  **
   *
```

The planted bug prints:

```text
 ****
  ***
   **
    *
```

**From scratch** (`body`, input `int n`). Viz: counterGrid(1, 6), charGrid (dots on).

Prompt (one line each, at most 50 characters):

```text
Print n lines. Line 1 is n written n times,
line 2 is n - 1 written n - 1 times, and so on.
Each line starts one space further right.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 4` [example]

```text
4444
 333
  22
   1
```

Test 2: `n = 1` → `1` [edge: one line]

Test 3: `n = 0` → nothing [edge: no lines]

Test 4: `n = 3`

```text
333
 22
  1
```

Test 5: `n = 5`

```text
55555
 4444
  333
   22
    1
```

Reference solution:

```java
for (int i = 1; i <= n; i++) {
    int k = n - i + 1;
    for (int s = 1; s <= i - 1; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= k; j++) {
        System.out.print(k);
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `spaces-to-i`: line 3: `s <= i - 1` → `s <= i`. Fails tests 1, 2, 4, 5. Why: "Line 1 starts with a space. Line i has i - 1 spaces, so line 1 has none."
- `prints-i`: line 7: `print(k)` → `print(i)`. Fails tests 1, 4, 5. Why: "Line 1 shows 1s. Each line shows its count, n - i + 1: line 1 shows n."
- `prints-j`: line 7: `print(k)` → `print(j)`. Fails tests 1, 4, 5. Why: "The lines count 1, 2, 3. Every place of a line shows the same number, the line's count."
- `spaces-shrink`: line 3: `s <= i - 1` → `s <= n - i`. Fails tests 1, 4, 5. Why: "The spaces shrink, so the lines lean the wrong way. Each line starts one place further right: i - 1."

Hint 1: "Work out k = n - i + 1 for line i. Print i - 1 spaces, then k written k times."

Hint 2 (the worked example): "n is 4. Line 1: 0 spaces, then 4 written 4 times: 4444. Line 2: 1 space, then 333. Line 3: 2 spaces, then 22. Line 4: 3 spaces, then 1."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| i - 1 spaces that grow | p1, Trace, the Fix |
| n - i + 1 places that shrink | p1, Trace; plain use (Day 36) |
| every place of a line prints the line's count, not i or j | p2 |

---

### Day 39 · `java-s03-l07` · Pyramid

- **Concept.** A pyramid is centred: row i has n - i spaces, then 2 x i - 1 stars. The stars grow by 2 each row, one on each side, and the tip is a single star.
- **Length.** About 20 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): spaces 3, 2, 1, 0 and stars 1, 3, 5, 7: n - i spaces, then 2 x i - 1 stars.
- **Warm-up.** `java-s03-l06` item `p3` (Day 38: spaces + stars in a row).

**Watch**

Watch 1 · `w1` · The table: n - i spaces, 2 x i - 1 stars (107 steps). Viz: iterationTable(line 2: i, spaces, stars), charGrid (dots on).

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int spaces = n - i;
    int stars = 2 * i - 1;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
   *
  ***
 *****
*******
```

Notes:
- line 4, hit 1: "Row 1: 3 spaces and 1 star, the tip."
- line 4, hit 2: "Row 2: 2 spaces and 3 stars. One star more on each side."
- line 11, hit 4: "The last row has 7 stars and starts at the left edge."

Watch 2 · `w2` · One change: 2 x i stars (119 steps). Viz: iterationTable(line 2: i, spaces, stars), charGrid (dots on).

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int spaces = n - i;
    int stars = 2 * i;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
   **
  ****
 ******
********
```

Notes:
- line 11, hit 1: "The tip has 2 stars, so it is flat. An even count has no middle star."
- line 11, hit 4: "Each row is centred, but there is no single top star. 2 x i - 1 gives one."

**Predict**

`p1` · "No spaces this time. What does this print?" Asks the output; input `grid`, review `w1`; 46 steps. Practises: j counts 1, 2, 3 ... up to 2 x i - 1.

```java
for (int i = 1; i <= 3; i++) {
    for (int j = 1; j <= 2 * i - 1; j++) {
        System.out.print(j);
    }
    System.out.println();
}
```

Answer:

```text
1
123
12345
```

Wrong answer 1:

```text
1
12
123
```

Why: "j runs to 2 x i - 1, not to i. Row 2 has 3 places: 123." Replay line 5, hit 2.

Wrong answer 2:

```text
1
222
33333
```

Why: "The places print j, which counts across the row, not the row number i." Replay line 3, hit 2.

`p2` · "What is stars in row 4, right after line 4 runs?" Asks the value of `stars` at line 4, hit 4; input `text`, review `w1`, `warmupOk: true`; 155 steps. Practises: 2 x i - 1.

```java
int n = 5;
for (int i = 1; i <= n; i++) {
    int spaces = n - i;
    int stars = 2 * i - 1;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Answer: `7`.

Wrong answer 1: `8`. Why: "2 x 4 is 8, then the rule takes 1 away: 7." Replay line 4, hit 4.

Wrong answer 2: `4`. Why: "4 is i. stars is 2 x i - 1." Replay line 4, hit 4.

**Trace table**

`t1` · "One row each time line 4 runs. Write i, spaces and stars right after it runs." Rows: each time line 4 runs (`line`) (4 rows, 107 steps). Columns: `i`, `spaces`, `stars`. Given: the first row. Viz: iterationTable(line 2: i, spaces, stars), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int spaces = n - i;
    int stars = 2 * i - 1;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(".");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("#");
    }
    System.out.println();
}
```

| i | spaces | stars |
|---|---|---|
| `1` | `3` | `1` |
| `2` | `2` | `3` |
| `3` | `1` | `5` |
| `4` | `0` | `7` |

Column why: `i`: "i is the row number." `spaces`: "spaces is n - i: one fewer each row." `stars`: "stars is 2 x i - 1: 1, 3, 5, 7."

**Planted bug (Fix)**

Story: "This should print a pyramid of n rows: row i has 2 x i - 1 stars, centred over the last row." Viz: counterGrid(1, 2), charGrid (dots on).

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= n - 1; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Fixed: line 2: `for (int s = 1; s <= n - i; s++) {`.

bugWhy: "Every row had n - 1 spaces, so all rows started in one column. Row i has n - i: one fewer each row."

Tests:
Fix test 1: `n = 3`. Expected:

```text
  *
 ***
*****
```

The planted bug prints:

```text
  *
  ***
  *****
```

Fix test 2: `n = 4`. Expected:

```text
   *
  ***
 *****
*******
```

The planted bug prints:

```text
   *
   ***
   *****
   *******
```

Fix test 3: `n = 1` [edge: one row]. Expected: `*`.
The planted bug prints the same (this test passes).

**From scratch** (`body`, input `int n`). Viz: counterGrid(1, 5), charGrid (dots on).

Prompt (one line each, at most 50 characters):

```text
Print a pyramid of n lines, centred.
Line i shows the digits 1 up to 2 x i - 1.
The last line starts at the left edge.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 3` [example]

```text
  1
 123
12345
```

Test 2: `n = 1` → `1` [edge: one line]

Test 3: `n = 0` → nothing [edge: no lines]

Test 4: `n = 4`

```text
   1
  123
 12345
1234567
```

Test 5: `n = 5`

```text
    1
   123
  12345
 1234567
123456789
```

Reference solution:

```java
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        System.out.print(j);
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `prints-i`: line 6: `print(j)` → `print(i)`. Fails tests 1, 4, 5. Why: "Each line repeats its line number. The digits count across the line: 1, 2, 3 ..."
- `digits-to-i`: line 5: `j <= 2 * i - 1` → `j <= i`. Fails tests 1, 4, 5. Why: "Line i has only i digits. A pyramid line has 2 x i - 1: one more on each side each time."
- `digits-2i`: line 5: `2 * i - 1` → `2 * i`. Fails tests 1, 2, 4, 5. Why: "Each line has one digit too many, so there is no middle digit. Line 1 is just 1."
- `spaces-same-every-line`: line 2: `s <= n - i` → `s <= n - 1`. Fails tests 1, 4, 5. Why: "Every line starts in the same column. The spaces get fewer: line i has n - i."

Hint 1: "Each line is spaces, then digits. Make a table of line against spaces and digits first."

Hint 2 (the worked example): "n is 3. Line 1: 3 - 1 = 2 spaces, then 2 x 1 - 1 = 1 digit: 1. Line 2: 1 space, then 3 digits: 123. Line 3: no spaces, then 5 digits: 12345."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| n - i spaces, then the digits | the Fix; plain use (Day 37) |
| 2 x i - 1 places in line i | p2, Trace, p1 |
| print j to count 1, 2, 3 across the line | p1 |

---

### Day 40 · `java-s03-l08` · Upside-down pyramid

- **Concept.** The pyramid upside down: row i has i - 1 spaces and 2 x (n - i) + 1 stars. Or let the outer loop count down and keep the pyramid's formulas. Places after the stars are a third part of the row.
- **Length.** About 20 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): spaces 0, 1, 2, 3 and stars 7, 5, 3, 1: i - 1 spaces, then 2 x (n - i) + 1 stars.
- **Warm-up.** `java-s03-l07` item `p2` (Day 39: 2 x i - 1).

**Watch**

Watch 1 · `w1` · The table: i - 1 spaces, 2 x (n - i) + 1 stars (107 steps). Viz: iterationTable(line 2: i, spaces, stars), charGrid (dots on).

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int spaces = i - 1;
    int stars = 2 * (n - i) + 1;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
*******
 *****
  ***
   *
```

Notes:
- line 4, hit 1: "Row 1: no spaces and 2 x 3 + 1 = 7 stars."
- line 4, hit 4: "Row 4: 3 spaces and 1 star, the tip at the bottom."

Watch 2 · `w2` · Another way: count down, keep the pyramid's formulas (107 steps). Viz: iterationTable(line 2: i, spaces, stars), charGrid (dots on).

```java
int n = 4;
for (int i = n; i >= 1; i--) {
    int spaces = n - i;
    int stars = 2 * i - 1;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
*******
 *****
  ***
   *
```

Notes:
- line 4, hit 1: "i starts at 4: the pyramid's last row comes first."
- line 11, hit 4: "The same picture as before: the rows of the pyramid in the other order."

**Predict**

`p1` · "Three parts in a row. What does this print?" Asks the output; input `grid`, review `w1`; 64 steps. Practises: as many places after the stars as before.

```java
for (int i = 1; i <= 3; i++) {
    for (int s = 1; s <= i; s++) {
        System.out.print(".");
    }
    System.out.print("*");
    for (int t = 1; t <= i; t++) {
        System.out.print(".");
    }
    System.out.println();
}
```

Answer:

```text
.*.
..*..
...*...
```

Wrong answer 1:

```text
.*
..*
...*
```

Why: "After the star comes a second dots loop. It prints i dots too." Replay line 7, hit 1.

Wrong answer 2:

```text
.*.
.*.
.*.
```

Why: "Both dots loops run to i, so each row has more dots than the one before." Replay line 3, hit 2.

`p2` · "What is stars in row 2, right after line 4 runs?" Asks the value of `stars` at line 4, hit 2; input `text`, review `w1`, `warmupOk: true`; 155 steps. Practises: 2 x (n - i) + 1.

```java
int n = 5;
for (int i = 1; i <= n; i++) {
    int spaces = i - 1;
    int stars = 2 * (n - i) + 1;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Answer: `7`.

Wrong answer 1: `9`. Why: "9 is row 1: 2 x 4 + 1. In row 2, n - i is 3: 2 x 3 + 1." Replay line 4, hit 2.

Wrong answer 2: `6`. Why: "2 x (5 - 2) is 6, then the rule adds 1: 7." Replay line 4, hit 2.

**Trace table**

`t1` · "One row each time line 4 runs. Write i, spaces and stars right after it runs." Rows: each time line 4 runs (`line`) (4 rows, 107 steps). Columns: `i`, `spaces`, `stars`. Given: the first row. Viz: iterationTable(line 2: i, spaces, stars), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int spaces = i - 1;
    int stars = 2 * (n - i) + 1;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(".");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("#");
    }
    System.out.println();
}
```

| i | spaces | stars |
|---|---|---|
| `1` | `0` | `7` |
| `2` | `1` | `5` |
| `3` | `2` | `3` |
| `4` | `3` | `1` |

Column why: `i`: "i is the row number." `spaces`: "spaces is i - 1: one more each row." `stars`: "stars is 2 x (n - i) + 1: 7, 5, 3, 1."

**Planted bug (Fix)**

Story: "This should print an upside-down pyramid of n rows: 2 x n - 1 stars in row 1, then 2 fewer each row, centred." Viz: counterGrid(1, 5), charGrid (dots on).

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= i - 1; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * (n - i) - 1; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Fixed: line 5: `for (int j = 1; j <= 2 * (n - i) + 1; j++) {`.

bugWhy: "2 x (n - i) - 1 is 2 short, so the tip was missing. Row n still has 1 star: 2 x 0 + 1."

Tests:
Fix test 1: `n = 3`. Expected:

```text
*****
 ***
  *
```

The planted bug prints:

```text
***
 *
```

Fix test 2: `n = 1` [edge: one row]. Expected: `*`.
The planted bug prints nothing.

Fix test 3: `n = 4`. Expected:

```text
*******
 *****
  ***
   *
```

The planted bug prints:

```text
*****
 ***
  *
```

**From scratch** (`body`, input `int n`). Viz: counterGrid(1, 5), charGrid.

Prompt (one line each, at most 50 characters):

```text
Print n lines, each 2 x n - 1 wide.
Line 1 is all #. Each next line has 2 fewer #,
centred, with dots on both sides.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 3` [example]

```text
#####
.###.
..#..
```

Test 2: `n = 1` → `#` [edge: one line]

Test 3: `n = 0` → nothing [edge: no lines]

Test 4: `n = 2`

```text
###
.#.
```

Test 5: `n = 4`

```text
#######
.#####.
..###..
...#...
```

Reference solution:

```java
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= i - 1; s++) {
        System.out.print(".");
    }
    for (int j = 1; j <= 2 * (n - i) + 1; j++) {
        System.out.print("#");
    }
    for (int t = 1; t <= i - 1; t++) {
        System.out.print(".");
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `before-to-i`: line 2: `s <= i - 1` → `s <= i`. Fails tests 1, 2, 4, 5. Why: "Line 1 starts with a dot. It is all #: line i has i - 1 dots in front."
- `after-shrinks`: line 8: `t <= i - 1` → `t <= n - i`. Fails tests 1, 4, 5. Why: "The dots after the # shrink. They are as many as the dots in front: i - 1."
- `signs-minus-1`: line 5: `+ 1` → `- 1`. Fails tests 1, 2, 4, 5. Why: "Each line has 2 # too few, and the last line has none. Line n still has one #."
- `no-brackets`: line 5: `2 * (n - i) + 1` → `2 * n - i + 1`. Fails tests 1, 2, 4, 5. Why: "The # count drops by 1 each line, not 2. 2 x (n - i) needs its brackets."

Hint 1: "Each line has three parts: dots, # signs, dots. The two dots parts are the same length."

Hint 2 (the worked example): "n is 3, so each line is 5 wide. Line 1: 0 dots, 2 x (3 - 1) + 1 = 5 #, 0 dots. Line 2: 1 dot, 3 #, 1 dot. Line 3: 2 dots, 1 #, 2 dots."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| i - 1 places in front | Trace; plain use (Day 38) |
| 2 x (n - i) + 1 signs | p2, Trace, the Fix |
| the same count of places after the signs: a third part of the row | p1 |

---

### Day 41 · `java-s03-l09` · Diamond

- **Concept.** A diamond is two halves: a pyramid, then the same rows upside down. Each half gets its own outer loop. The second loop counts down from n - 1, so the widest row is printed once.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): top half (n = 3): spaces 2, 1, 0 and stars 1, 3, 5; bottom half: spaces 1, 2 and stars 3, 1.
- **Warm-up.** `java-s03-l08` item `p2` (Day 40: 2 x (n - i) + 1).

**Watch**

Watch 1 · `w1` · The top half: a pyramid (62 steps). Viz: counterGrid(2, 6), charGrid (dots on).

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
  *
 ***
*****
```

Notes:
- line 7, hit 1: "Row 1 of the diamond: the tip."
- line 9, hit 3: "Row 3 is the widest. The top half ends here."

Watch 2 · `w2` · A second outer loop for the bottom half (99 steps). Viz: counterGrid(11, 15), charGrid (dots on).

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        System.out.print("*");
    }
    System.out.println();
}
for (int i = n - 1; i >= 1; i--) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
  *
 ***
*****
 ***
  *
```

Notes:
- line 11, hit 1, event Declare: "The second loop starts at n - 1 = 2: the widest row is not printed again."
- line 18, hit 1: "The body is the same as the top half. Only i goes down."
- line 18, hit 2: "The bottom tip. 2 x n - 1 = 5 rows in all."

Watch 3 · `w3` · One change: the bottom half starts at n (121 steps). Viz: counterGrid(11, 15), charGrid (dots on).

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        System.out.print("*");
    }
    System.out.println();
}
for (int i = n; i >= 1; i--) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
  *
 ***
*****
*****
 ***
  *
```

Notes:
- line 18, hit 1: "The widest row again: both halves printed it."

**Predict**

`p1` · "Two halves without spaces. What does this print?" Asks the output; input `grid`, review `w2`; 58 steps. Practises: a second outer loop that counts down from n - 1.

```java
for (int i = 1; i <= 3; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
for (int i = 2; i >= 1; i--) {
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Answer:

```text
*
**
***
**
*
```

Wrong answer 1:

```text
*
**
***
***
**
*
```

Why: "The second loop starts at 2, so the row of 3 is printed once." Replay line 7, hit 1, event Declare.

Wrong answer 2:

```text
*
**
***
*
**
```

Why: "The second loop counts down: i is 2, then 1." Replay line 11, hit 1.

`p2` · "How many times does line 18 run?" Asks how many times line 18 runs; input `text`, review `w2`, `warmupOk: true`; 167 steps. Practises: the bottom half has n - 1 rows.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        System.out.print("*");
    }
    System.out.println();
}
for (int i = n - 1; i >= 1; i--) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Answer: `3`.

Wrong answer 1: `4`. Why: "The bottom loop starts at n - 1 = 3, not at 4. It runs for 3, 2 and 1." Replay line 11, hit 1, event Declare.

Wrong answer 2: `7`. Why: "7 is every row of the diamond. Line 18 is only in the bottom half." Replay line 18, hit 1.

**Trace table**

`t1` · "One row each time line 4 or line 15 runs. Write i, spaces and stars." Rows: each time line 4 or 15 runs (`lines`) (5 rows, 109 steps). Columns: `i`, `spaces`, `stars`. Given: the first row. Viz: charGrid (dots on).

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    int spaces = n - i;
    int stars = 2 * i - 1;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
for (int i = n - 1; i >= 1; i--) {
    int spaces = n - i;
    int stars = 2 * i - 1;
    for (int s = 1; s <= spaces; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

| i | spaces | stars |
|---|---|---|
| `1` | `2` | `1` |
| `2` | `1` | `3` |
| `3` | `0` | `5` |
| `2` | `1` | `3` |
| `1` | `2` | `1` |

Column why: `i`: "The bottom half counts i down from n - 1." `spaces`: "spaces is n - i in both halves." `stars`: "stars is 2 x i - 1 in both halves."

**Planted bug (Fix)**

Story: "This should print a diamond: a pyramid of n rows, then the same rows upside down, the widest row once." Viz: counterGrid(10, 14), charGrid (dots on).

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        System.out.print("*");
    }
    System.out.println();
}
for (int i = 1; i <= n - 1; i++) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Fixed: line 10: `for (int i = n - 1; i >= 1; i--) {`.

bugWhy: "The bottom half counted up, so it grew again. It must count down from n - 1 to 1."

Tests:
Fix test 1: `n = 3`. Expected:

```text
  *
 ***
*****
 ***
  *
```

The planted bug prints:

```text
  *
 ***
*****
  *
 ***
```

Fix test 2: `n = 4`. Expected:

```text
   *
  ***
 *****
*******
 *****
  ***
   *
```

The planted bug prints:

```text
   *
  ***
 *****
*******
   *
  ***
 *****
```

Fix test 3: `n = 1` [edge: one row]. Expected: `*`.
The planted bug prints the same (this test passes).

**From scratch** (`body`, input `int n`). Viz: counterGrid(10, 14), charGrid (dots on).

Prompt (one line each, at most 50 characters):

```text
Print an arrow that points left: lines with
1, 2 ... n stars, then back down to 1 star.
All lines end in the same column.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 3` [example]

```text
  *
 **
***
 **
  *
```

Test 2: `n = 1` → `*` [edge: one star]

Test 3: `n = 0` → nothing [edge: nothing]

Test 4: `n = 2`

```text
 *
**
 *
```

Test 5: `n = 4`

```text
   *
  **
 ***
****
 ***
  **
   *
```

Reference solution:

```java
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
for (int i = n - 1; i >= 1; i--) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `bottom-from-n`: line 10: `int i = n - 1` → `int i = n`. Fails tests 1, 2, 4, 5. Why: "The longest line is printed twice. The second half starts one line shorter: n - 1."
- `bottom-counts-up`: line 10: `int i = n - 1; i >= 1; i--` → `int i = 1; i <= n - 1; i++`. Fails tests 1, 5. Why: "After the longest line the arrow grows again. The second half goes down from n - 1 to 1."
- `bottom-stops-early`: line 10: `i >= 1` → `i > 1`. Fails tests 1, 4, 5. Why: "The last line, a single star, is missing. The second half goes down to 1."
- `top-stops-early`: line 1: `i <= n` → `i < n`. Fails tests 1, 2, 4, 5. Why: "The longest line is missing. The first half goes up to n stars."

Hint 1: "Write the top half as a right-aligned triangle. A second outer loop counts down from n - 1 with the same body."

Hint 2 (the worked example): "n is 3. Top half, 1, 2, 3 stars: 2 spaces and *, 1 space and **, then ***. Bottom half, back down from 2 stars: 1 space and **, then 2 spaces and *. The 3 stars line is printed once."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the top half: a right-aligned triangle | plain use (Day 37) |
| a second outer loop that counts down for the bottom half | p1, Trace, the Fix |
| it starts at n - 1, so the longest line is printed once | p1, p2 |

---

### Day 42 · `java-s03-l10` · Hollow square

- **Concept.** A hollow shape asks a question at every place: is it on the border? The border of a square is the first row, the last row, the first column and the last column: four tests joined with ||. A place inside prints a space.
- **Length.** About 25 minutes: 2 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): row 1: 4 stars; rows 2 and 3: star, 2 spaces, star; row 4: 4 stars.
- **Warm-up.** `java-s03-l02` item `p3` (Day 34: the places of a rectangle, counted).

**Watch**

Watch 1 · `w1` · A hollow square: four tests for the border (89 steps). Viz: counterGrid(2, 3), charGrid (dots on).

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= n; j++) {
        if (i == 1 || i == n || j == 1 || j == n) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Output:

```text
****
*  *
*  *
****
```

Notes:
- line 5, hit 1: "Row 1: i == 1 is true, so every place of this row is on the border."
- line 7, hit 1: "Row 2, place 2: none of the four tests is true. It is inside: a space."
- line 5, hit 6: "Row 2, place 4: j == n is true. The right side."

Watch 2 · `w2` · One change: only the first and last rows (89 steps). Viz: counterGrid(2, 3), charGrid (dots on).

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= n; j++) {
        if (i == 1 || i == n) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Output:

```text
****

****
```

Notes:
- line 10, hit 2: "Row 2 is all spaces now. Only rows 1 and n pass the test."
- line 10, hit 4: "Two lines and no sides: the sides come from j == 1 and j == n."

**Predict**

`p1` · "The test asks only about j. What does this print?" Asks the output; input `grid`, review `w1`; 89 steps. Practises: the side tests j == 1 and j == n, and a space inside.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= n; j++) {
        if (j == 1 || j == n) {
            System.out.print("#");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Answer:

```text
#  #
#  #
#  #
#  #
```

Wrong answer 1:

```text
####
#  #
#  #
####
```

Why: "No test asks about i, so row 1 is like every other row: # only in places 1 and n." Replay line 7, hit 1.

Wrong answer 2:

```text
#
#
#
#
```

Why: "j == n is true at the last place, so each row also ends with #." Replay line 5, hit 2.

`p2` · "The if has two tests. What does this print?" Asks the output; input `grid`, review `w1`; 89 steps. Practises: the diagonal i == j joined with ||.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= n; j++) {
        if (i == 1 || i == j) {
            System.out.print("#");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Answer:

```text
####
 #
  #
   #
```

Wrong answer 1:

```text
####
#
#
#
```

Why: "i == j is not the first column. In row 3 it is true at place 3." Replay line 5, hit 6.

Wrong answer 2:

```text
####
 #
  #
    #
```

Why: "Row 4 has the # at place 4, after 3 spaces." Replay line 5, hit 7.

`p3` · "How many stars does this print?" Asks how many times line 5 runs; input `text`, review `w1`, `warmupOk: true`; 130 steps. Practises: the border of an n by n square.

```java
int n = 5;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= n; j++) {
        if (i == 1 || i == n || j == 1 || j == n) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Answer: `16`.

Wrong answer 1: `25`. Why: "25 is every place. The 9 places inside print a space." Replay line 7, hit 1.

Wrong answer 2: `20`. Why: "4 sides of 5 counts each corner twice. A corner is printed once." Replay line 5, hit 5.

**Trace table**

`t1` · "One row each time line 4 runs. Write i, j and edge right after it runs." Rows: each time line 4 runs (`line`) (9 rows, 65 steps). Columns: `i`, `j`, `edge`. Given: the first row. Viz: counterGrid(2, 3), charGrid (dots on).

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= n; j++) {
        boolean edge = i == 1 || i == n || j == 1 || j == n;
        if (edge) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

| i | j | edge |
|---|---|---|
| `1` | `1` | `true` |
| `1` | `2` | `true` |
| `1` | `3` | `true` |
| `2` | `1` | `true` |
| `2` | `2` | `false` |
| `2` | `3` | `true` |
| `3` | `1` | `true` |
| `3` | `2` | `true` |
| `3` | `3` | `true` |

Column why: `i`: "i is the row: 3 places in each." `j`: "j goes 1, 2, 3 in every row." `edge`: "edge is true when any one of the four tests is true."

**Planted bug (Fix)**

Story: "This should print a hollow square of side n: stars on the border, spaces inside." Viz: counterGrid(1, 2), charGrid (dots on).

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= n; j++) {
        if (i == 1 || i == n || j == 1) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Fixed: line 3: `if (i == 1 || i == n || j == 1 || j == n) {`.

bugWhy: "The right side was missing. The border has four parts: the last column is j == n."

Tests:
Fix test 1: `n = 4`. Expected:

```text
****
*  *
*  *
****
```

The planted bug prints:

```text
****
*
*
****
```

Fix test 2: `n = 3`. Expected:

```text
***
* *
***
```

The planted bug prints:

```text
***
*
***
```

Fix test 3: `n = 1` [edge: one place]. Expected: `*`.
The planted bug prints the same (this test passes).

**From scratch** (`body`, input `int n`). Viz: counterGrid(1, 2), charGrid (dots on).

Prompt (one line each, at most 50 characters):

```text
Print an n by n square. Put * on the border
and on the diagonal from the top left corner
to the bottom right corner. Spaces elsewhere.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 5` [example]

```text
*****
**  *
* * *
*  **
*****
```

Test 2: `n = 1` → `*` [edge: one place]

Test 3: `n = 3` [edge: no place left inside]

```text
***
***
***
```

Test 4: `n = 4`

```text
****
** *
* **
****
```

Test 5: `n = 6`

```text
******
**   *
* *  *
*  * *
*   **
******
```

Reference solution:

```java
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= n; j++) {
        if (i == 1 || i == n || j == 1 || j == n || i == j) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `no-diagonal`: line 3: delete ` || i == j`. Fails tests 1, 3, 4, 5. Why: "The square is hollow but has no diagonal. A place is also a star when its row equals its column."
- `other-diagonal`: line 3: `i == j` → `i + j == n + 1`. Fails tests 1, 4, 5. Why: "The diagonal goes from top right to bottom left. It must start at the top left: row 1, place 1."
- `no-right-side`: line 3: delete ` || j == n`. Fails tests 1, 3, 4, 5. Why: "The right side is missing. The border has four parts; the last column is j == n."
- `nothing-inside`: line 6: `print(" ")` → `print("")`. Fails tests 1, 4, 5. Why: "The places inside print nothing, so the stars slide left. Each place inside prints one space."

Hint 1: "One test per place: the four border tests and the diagonal test, joined with or."

Hint 2 (the worked example): "n is 5. Rows 1 and 5 are full: 5 stars. Row 2: place 1 is the border, place 2 is on the diagonal, places 3 and 4 are spaces, place 5 is the border. Row 3: star, space, star, space, star."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| one if per place, a star or a space | Trace, p1 |
| the four border tests joined with \|\| | the Fix (a side missing), p1, p3, Trace |
| the diagonal: i == j, joined to the others | p2 |

---

### Day 43 · `java-s03-l11` · Hollow triangle

- **Concept.** In a triangle the last place of row i is not n: it is the row's own length. A hollow left triangle tests the first place, the last place of the row (j == i) and the last row.
- **Length.** About 25 minutes: 2 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): row 1: 1 star; row 2: 2 stars; row 3: star, space, star; row 4: star, 2 spaces, star; row 5: 5 stars.
- **Warm-up.** `java-s03-l10` item `p3` (Day 42: the stars of a hollow square).

**Watch**

Watch 1 · `w1` · A hollow triangle: first place, last place, last row (90 steps). Viz: counterGrid(2, 3), charGrid (dots on).

```java
int n = 5;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        if (j == 1 || j == i || i == n) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Output:

```text
*
**
* *
*  *
*****
```

Notes:
- line 5, hit 3: "Row 2, place 2: j == i. The last place of a row is i, not n."
- line 7, hit 1: "Row 3, place 2: not first, not last, not the last row. A space."
- line 10, hit 5: "The last row is full because of i == n."

Watch 2 · `w2` · One change: no test for the last row (90 steps). Viz: counterGrid(2, 3), charGrid (dots on).

```java
int n = 5;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        if (j == 1 || j == i) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Output:

```text
*
**
* *
*  *
*   *
```

Notes:
- line 10, hit 5: "The bottom is open: only its first and last places are stars."

**Predict**

`p1` · "Rows shrink. The if asks for the last place. What does this print?" Asks the output; input `grid`, review `w1`; 65 steps. Practises: the last place of a shrinking row: j == n - i + 1.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= n - i + 1; j++) {
        if (j == n - i + 1) {
            System.out.print("*");
        } else {
            System.out.print(".");
        }
    }
    System.out.println();
}
```

Answer:

```text
...*
..*
.*
*
```

Wrong answer 1:

```text
*...
*..
*.
*
```

Why: "n - i + 1 is the length of row i, so j == n - i + 1 is its last place, not its first." Replay line 5, hit 1.

Wrong answer 2:

```text
...*
...*
...*
...*
```

Why: "Row 2 has only 3 places, so its last place is 3: ..*" Replay line 5, hit 2.

`p2` · "How many stars does this print?" Asks how many times line 5 runs; input `text`, review `w1`, `warmupOk: true`; 119 steps. Practises: first place, last place, last row.

```java
int n = 6;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        if (j == 1 || j == i || i == n) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Answer: `15`.

Wrong answer 1: `21`. Why: "21 is every place. Rows 3 to 5 have places inside that print a space." Replay line 7, hit 1.

Wrong answer 2: `12`. Why: "Row 1 has 1 star and the last row has 6: 1 + 2 + 2 + 2 + 2 + 6." Replay line 5, hit 10.

`p3` · "Rows shrink. The if asks for the first row. What does this print?" Asks the output; input `grid`, review `w1`; 65 steps. Practises: a full first row: i == 1.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= n - i + 1; j++) {
        if (i == 1 || j == 1) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Answer:

```text
****
*
*
*
```

Wrong answer 1:

```text
*
*
*
*
```

Why: "i == 1 is true for every place of row 1, so the first row is full." Replay line 5, hit 4.

**Trace table**

`t1` · "One row each time line 4 runs. Write i, j and edge right after it runs." Rows: each time line 4 runs (`line`) (10 rows, 75 steps). Columns: `i`, `j`, `edge`. Given: the first row. Viz: counterGrid(2, 3), charGrid (dots on).

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        boolean edge = j == 1 || j == i || i == n;
        if (edge) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

| i | j | edge |
|---|---|---|
| `1` | `1` | `true` |
| `2` | `1` | `true` |
| `2` | `2` | `true` |
| `3` | `1` | `true` |
| `3` | `2` | `false` |
| `3` | `3` | `true` |
| `4` | `1` | `true` |
| `4` | `2` | `true` |
| `4` | `3` | `true` |
| `4` | `4` | `true` |

Column why: `i`: "Row i has i places." `j`: "j goes from 1 to i." `edge`: "edge is true for the first place, the last place (j == i) and the whole last row."

**Planted bug (Fix)**

Story: "Row i should have i places: the first and the last place of each row are *, the places between are dots." Viz: counterGrid(1, 2), charGrid.

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        if (j == 1 || j == n) {
            System.out.print("*");
        } else {
            System.out.print(".");
        }
    }
    System.out.println();
}
```

Fixed: line 3: `if (j == 1 || j == i) {`.

bugWhy: "j == n is the last column of a square. In row i the last place is i, so the test is j == i."

Tests:
Fix test 1: `n = 4`. Expected:

```text
*
**
*.*
*..*
```

The planted bug prints:

```text
*
*.
*..
*..*
```

Fix test 2: `n = 1` [edge: one row]. Expected: `*`.
The planted bug prints the same (this test passes).

Fix test 3: `n = 3`. Expected:

```text
*
**
*.*
```

The planted bug prints:

```text
*
*.
*.*
```

**From scratch** (`body`, input `int n`). Viz: counterGrid(1, 2), charGrid (dots on).

Prompt (one line each, at most 50 characters):

```text
Print n lines. Line i has n - i + 1 places.
Line 1 is all stars. In the other lines only
the first and the last place are stars;
the places between are spaces.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 5` [example]

```text
*****
*  *
* *
**
*
```

Test 2: `n = 1` → `*` [edge: one place]

Test 3: `n = 3` [edge: no place left inside]

```text
***
**
*
```

Test 4: `n = 2`

```text
**
*
```

Test 5: `n = 6`

```text
******
*   *
*  *
* *
**
*
```

Reference solution:

```java
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= n - i + 1; j++) {
        if (i == 1 || j == 1 || j == n - i + 1) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `last-is-i`: line 3: `j == n - i + 1` → `j == i`. Fails tests 1, 5. Why: "The right side is in the wrong places. Line i has n - i + 1 places, so that is its last place."
- `last-is-n`: line 3: `j == n - i + 1` → `j == n`. Fails tests 1, 3, 5. Why: "The right side is missing below line 1. The last place of line i is n - i + 1, not n."
- `no-top`: line 3: delete `i == 1 || `. Fails tests 1, 3, 5. Why: "Line 1 is hollow too. Line 1 is all stars: it needs its own test."
- `stops-early`: line 2: `j <= n - i + 1` → `j < n - i + 1`. Fails tests 1, 2, 3, 4, 5. Why: "Each line is one place short, so the right side never prints. j must reach n - i + 1."

Hint 1: "Each line has n - i + 1 places. A place is a star on line 1, in the first place, or in the last place."

Hint 2 (the worked example): "n is 5. Line 1 has 5 places, all stars. Line 2 has 5 - 2 + 1 = 4 places: star, 2 spaces, star. Line 3 has 3 places: star, space, star. Line 4: 2 stars. Line 5: 1 star."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| line i has n - i + 1 places | plain use (Day 36) |
| the last place of a shrinking line: j == n - i + 1 | p1; the Fix (last place of a row is not n) |
| line 1 full: i == 1; first place: j == 1 | p3, Trace |
| all three joined with \|\|, a space inside | p2, Trace; plain use (Day 42) |

---

### Day 44 · `java-s03-l12` · Hollow pyramid and hollow diamond

- **Concept.** On a centred shape the border tests use the row's own length: in a pyramid row the last place is 2 x i - 1. A hollow diamond is two hollow halves with no bottom-row test.
- **Length.** About 25 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): spaces 3, 2, 1, 0; row 1: 1 star; rows 2 and 3: star, 1 or 3 spaces, star; row 4: 7 stars.
- **Warm-up.** `java-s03-l11` item `p2` (Day 43: the stars of a hollow triangle).

**Watch**

Watch 1 · `w1` · A hollow pyramid (115 steps). Viz: counterGrid(2, 6), charGrid (dots on).

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        if (j == 1 || j == 2 * i - 1 || i == n) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Output:

```text
   *
  * *
 *   *
*******
```

Notes:
- line 8, hit 3: "Row 2 has 3 places. Place 3 is 2 x 2 - 1: the last place, a star."
- line 10, hit 1: "Row 2, place 2: inside, a space."
- line 13, hit 4: "The last row is full because of i == n."

Watch 2 · `w2` · A hollow diamond: two halves, no bottom row (112 steps). Viz: counterGrid(15, 19), charGrid (dots on).

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        if (j == 1 || j == 2 * i - 1) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
for (int i = n - 1; i >= 1; i--) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        if (j == 1 || j == 2 * i - 1) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Output:

```text
  *
 * *
*   *
 * *
  *
```

Notes:
- line 13, hit 3: "The widest row is hollow too: there is no last-row test."
- line 26, hit 2: "The bottom half has the same body. The diamond is an outline."

**Predict**

`p1` · "Rows shrink by 2. The if asks for the last place. What does this print?" Asks the output; input `grid`, review `w1`; 71 steps. Practises: the last place of a centred row that shrinks.

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= i - 1; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * (n - i) + 1; j++) {
        if (j == 2 * (n - i) + 1) {
            System.out.print("*");
        } else {
            System.out.print(".");
        }
    }
    System.out.println();
}
```

Answer:

```text
....*
 ..*
  *
```

Wrong answer 1:

```text
*....
 *..
  *
```

Why: "The test is for the last place of the row, 2 x (n - i) + 1. Row 1 has 5 places." Replay line 8, hit 1.

Wrong answer 2:

```text
....*
...*
..*
```

Why: "Each row starts with i - 1 spaces, so row 2 starts one place further right." Replay line 4, hit 1.

`p2` · "How many stars does this print?" Asks how many times line 8 runs; input `text`, review `w1`, `warmupOk: true`; 170 steps. Practises: the border of a centred row.

```java
int n = 5;
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        if (j == 1 || j == 2 * i - 1 || i == n) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Answer: `16`.

Wrong answer 1: `25`. Why: "25 is every place of the pyramid. The places inside print a space." Replay line 10, hit 1.

Wrong answer 2: `10`. Why: "The last row is full: 9 stars. 1 + 2 + 2 + 2 + 9." Replay line 8, hit 16.

**Trace table**

`t1` · "One row each time line 7 runs. Write i, j and edge right after it runs." Rows: each time line 7 runs (`line`) (9 rows, 80 steps). Columns: `i`, `j`, `edge`. Given: the first row. Viz: counterGrid(2, 6), charGrid (dots on).

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        boolean edge = j == 1 || j == 2 * i - 1 || i == n;
        if (edge) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

| i | j | edge |
|---|---|---|
| `1` | `1` | `true` |
| `2` | `1` | `true` |
| `2` | `2` | `false` |
| `2` | `3` | `true` |
| `3` | `1` | `true` |
| `3` | `2` | `true` |
| `3` | `3` | `true` |
| `3` | `4` | `true` |
| `3` | `5` | `true` |

Column why: `i`: "Row i has 2 x i - 1 places." `j`: "j goes from 1 to 2 x i - 1." `edge`: "edge is true for place 1, place 2 x i - 1 and the whole last row."

**Planted bug (Fix)**

Story: "This should print a hollow pyramid of n rows: stars on the two slanted sides and the whole bottom row, spaces inside." Viz: counterGrid(1, 5), charGrid (dots on).

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * i - 1; j++) {
        if (j == 1 || j == 2 * i || i == n) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Fixed: line 6: `if (j == 1 || j == 2 * i - 1 || i == n) {`.

bugWhy: "Row i has 2 x i - 1 places, so j never reached 2 x i and the right side was missing."

Tests:
Fix test 1: `n = 4`. Expected:

```text
   *
  * *
 *   *
*******
```

The planted bug prints:

```text
   *
  *
 *
*******
```

Fix test 2: `n = 1` [edge: one row]. Expected: `*`.
The planted bug prints the same (this test passes).

Fix test 3: `n = 3`. Expected:

```text
  *
 * *
*****
```

The planted bug prints:

```text
  *
 *
*****
```

**From scratch** (`body`, input `int n`). Viz: counterGrid(1, 5), charGrid (dots on).

Prompt (one line each, at most 50 characters):

```text
Print a hollow upside-down pyramid of n lines.
Line i has i - 1 spaces, then 2 x (n - i) + 1
places. Line 1 is all stars; on the other
lines only the first and last place are stars.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 4` [example]

```text
*******
 *   *
  * *
   *
```

Test 2: `n = 1` → `*` [edge: one place]

Test 3: `n = 2` [edge: no place left inside]

```text
***
 *
```

Test 4: `n = 3`

```text
*****
 * *
  *
```

Test 5: `n = 5`

```text
*********
 *     *
  *   *
   * *
    *
```

Reference solution:

```java
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= i - 1; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= 2 * (n - i) + 1; j++) {
        if (i == 1 || j == 1 || j == 2 * (n - i) + 1) {
            System.out.print("*");
        } else {
            System.out.print(" ");
        }
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `last-place-2i-1`: line 6: `j == 2 * (n - i) + 1` → `j == 2 * i - 1`. Fails tests 1, 5. Why: "The right side is in the wrong places. That is the pyramid's last place; here line i has 2 x (n - i) + 1."
- `no-top`: line 6: delete `i == 1 || `. Fails tests 1, 3, 4, 5. Why: "Line 1 is hollow too. It is all stars, so it needs its own test."
- `last-no-plus-1`: line 6: `j == 2 * (n - i) + 1` → `j == 2 * (n - i)`. Fails tests 1, 4, 5. Why: "The right side is one place too far left. The last place is 2 x (n - i) + 1."
- `spaces-shrink`: line 2: `s <= i - 1` → `s <= n - i`. Fails tests 1, 3, 4, 5. Why: "The lines lean the wrong way. Each line starts one place further right: i - 1 spaces."

Hint 1: "Spaces as for the upside-down pyramid, then one test per place: line 1, the first place or the last place."

Hint 2 (the worked example): "n is 4, so line 1 has 2 x 3 + 1 = 7 places, all stars. Line 2: 1 space, then 5 places: star, 3 spaces, star. Line 3: 2 spaces, then star, space, star. Line 4: 3 spaces and 1 star."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| i - 1 spaces, 2 x (n - i) + 1 places | plain use (Day 40) |
| the last place of a centred row: j == 2 x (n - i) + 1 | p1; the Fix (last place 2 x i - 1 in a pyramid) |
| line 1 full, first place j == 1, joined with \|\| | Trace, p2; plain use (Day 43) |

---

### Day 45 · `java-s03-l13` · Number triangles

- **Concept.** In a number triangle each place prints a number: print j and the row counts 1, 2, 3; print i and the row repeats its own number. A total that belongs to one row is declared inside the outer loop, so it starts again at 0 in every row.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): row i holds the numbers 1 to i.
- **Warm-up.** `java-s03-l03` item `p3` (Day 35: a count inside a triangle).

**Watch**

Watch 1 · `w1` · Print j: every row counts from 1 (55 steps). Viz: counterGrid(2, 3), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print(j + " ");
    }
    System.out.println();
}
```

Output:

```text
1
1 2
1 2 3
1 2 3 4
```

Notes:
- line 4, hit 3: "Row 2, place 2 prints j, which is 2."
- line 6, hit 4: "Every row starts at 1 again: j starts at 1 in every row."

Watch 2 · `w2` · One change: print i (55 steps). Viz: counterGrid(2, 3), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print(i + " ");
    }
    System.out.println();
}
```

Output:

```text
1
2 2
3 3 3
4 4 4 4
```

Notes:
- line 4, hit 3: "Row 2, place 2 prints i, which is 2 for the whole row."
- line 6, hit 4: "Row i repeats its own number, i times."

Watch 3 · `w3` · A total for each row (59 steps). Viz: iterationTable(line 2: i, total), counterGrid(2, 4), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int total = 0;
    for (int j = 1; j <= i; j++) {
        total += i;
    }
    System.out.println(total);
}
```

Output:

```text
1
4
9
16
```

Notes:
- line 3, hit 2: "Row 2 starts: total is declared again, at 0."
- line 7, hit 2: "After the inner loop, total holds row 2's sum: 2 + 2."
- line 7, hit 4: "Each row printed its own total: 1, 4, 9, 16."

**Predict**

`p1` · "Something is printed after the inner loop. What does this print?" Asks the output; input `grid`, review `w3`; 37 steps. Practises: printing after the inner loop, on the same line.

```java
for (int i = 1; i <= 3; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print(i);
    }
    System.out.println("!");
}
```

Answer:

```text
1!
22!
333!
```

Wrong answer 1:

```text
1!
2!2!
3!3!3!
```

Why: "The ! is printed after the inner loop has finished: once per row, at its end." Replay line 5, hit 2.

Wrong answer 2:

```text
1
22
333
!
```

Why: "println("!") is inside the outer loop, so every row ends with it." Replay line 5, hit 1.

`p2` · "What does total hold at the end?" Asks the value of `total` when the program ends; input `text`, review `w3`, `warmupOk: true`; 35 steps. Practises: a total declared outside the loops keeps growing.

```java
int total = 0;
for (int i = 1; i <= 3; i++) {
    for (int j = 1; j <= i; j++) {
        total += j;
    }
}
```

Answer: `10`.

Wrong answer 1: `6`. Why: "total is declared before both loops, so it never goes back to 0. It adds 1, then 1 + 2, then 1 + 2 + 3." Replay line 4, hit 4.

Wrong answer 2: `3`. Why: "The inner loop adds j for every place of every row, not once per row." Replay line 4, hit 6.

**Trace table**

`t1` · "One row each time line 5 runs. Write i, j and total right after it runs." Rows: each time line 5 runs (`line`) (6 rows, 41 steps). Columns: `i`, `j`, `total`. Given: the first row. Viz: iterationTable(line 4: i, j, total), counterGrid(2, 4).

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    int total = 0;
    for (int j = 1; j <= i; j++) {
        total += i * j;
    }
    System.out.println(total);
}
```

| i | j | total |
|---|---|---|
| `1` | `1` | `1` |
| `2` | `1` | `2` |
| `2` | `2` | `6` |
| `3` | `1` | `3` |
| `3` | `2` | `9` |
| `3` | `3` | `18` |

Column why: `i`: "i is the row." `j`: "j starts at 1 in every row." `total`: "total starts at 0 in every row, then adds i x j."

**Planted bug (Fix)**

Story: "For each row i from 1 to n, print how many of the numbers 1 to i are even: 0, 1, 1, 2 and so on." Viz: iterationTable(line 2: i, count), counterGrid(2, 3).

Code given (inputs: n):

```java
int count = 0;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        if (j % 2 == 0) {
            count++;
        }
    }
    System.out.println(count);
}
```

Fixed: line 1: `for (int i = 1; i <= n; i++) {`; line 2: `int count = 0;`.

bugWhy: "count was declared before the loops, so it kept the counts of earlier rows. Each row starts its count at 0."

Tests:
Fix test 1: `n = 4`. Expected:

```text
0
1
1
2
```

The planted bug prints:

```text
0
1
2
4
```

Fix test 2: `n = 1` [edge: one row]. Expected: `0`.
The planted bug prints the same (this test passes).

Fix test 3: `n = 6`. Expected:

```text
0
1
1
2
2
3
```

The planted bug prints:

```text
0
1
2
4
6
9
```

**From scratch** (`body`, input `int n`). Viz: iterationTable(line 3: i, total), counterGrid(1, 3).

Prompt (one line each, at most 50 characters):

```text
Print n lines. Line i shows the numbers 1 to i,
each with a space after it, then = and
their sum. Line 3 is 1 2 3 = 6.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 3` [example]

```text
1 = 1
1 2 = 3
1 2 3 = 6
```

Test 2: `n = 1` → `1 = 1` [edge: one line]

Test 3: `n = 0` → nothing [edge: no lines]

Test 4: `n = 4`

```text
1 = 1
1 2 = 3
1 2 3 = 6
1 2 3 4 = 10
```

Test 5: `n = 6`

```text
1 = 1
1 2 = 3
1 2 3 = 6
1 2 3 4 = 10
1 2 3 4 5 = 15
1 2 3 4 5 6 = 21
```

Reference solution:

```java
for (int i = 1; i <= n; i++) {
    int total = 0;
    for (int j = 1; j <= i; j++) {
        System.out.print(j + " ");
        total += j;
    }
    System.out.println("= " + total);
}
```

Mutants (line numbers count the solution's lines from 1):

- `total-outside`: line 2: delete `int total = 0;`; and line 1: `for (int i = 1` → `int total = 0; for (int i = 1`. Fails tests 1, 4, 5. Why: "The sums keep growing from line to line. Each line's total starts at 0: declare it in the outer loop."
- `adds-i`: line 5: `total += j` → `total += i`. Fails tests 1, 4, 5. Why: "Each line adds its line number i times. The sum adds the numbers shown: j."
- `limit-n`: line 3: `j <= i` → `j <= n`. Fails tests 1, 4, 5. Why: "Every line shows 1 to n. Line i shows only 1 to i."
- `print-not-println`: line 7: `println` → `print`. Fails tests 1, 4, 5. Why: "All lines run together. After the sum, the line must end."

Hint 1: "For each line, start a total at 0, add each number as you print it, then print = and the total."

Hint 2 (the worked example): "n is 3. Line 1: 1, and the sum is 1, so 1 = 1. Line 2: 1 2, and 1 + 2 = 3, so 1 2 = 3. Line 3: 1 2 3, and 1 + 2 + 3 = 6. The sum starts again at 0 on each line."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| line i prints 1 to i | w1; plain use (Day 27) |
| a total that starts at 0 on every line: declared in the outer loop | the Fix, Trace, p2 (what goes wrong without it) |
| add each number to the total in the inner loop | Trace |
| print after the inner loop on the same line, then end it | p1 |

---

### Day 46 · `java-s03-l14` · Floyd's triangle

- **Concept.** A counter declared before both loops keeps going from row to row: 1 / 2 3 / 4 5 6. Declared inside the outer loop, it starts again in every row.
- **Length.** About 20 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): row i holds i numbers, going on from the row before: 1 / 2 3 / 4 5 6 / 7 8 9 10.
- **Warm-up.** `java-s03-l13` item `p2` (Day 45: a total declared outside the loops).

**Watch**

Watch 1 · `w1` · Floyd's triangle: k keeps counting (66 steps). Viz: counterGrid(3, 4), iterationTable(line 4: i, j, k), charGrid.

```java
int n = 4;
int k = 1;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print(k + " ");
        k++;
    }
    System.out.println();
}
```

Output:

```text
1
2 3
4 5 6
7 8 9 10
```

Notes:
- line 5, hit 2: "Row 2 starts with 2: k was not set back when the row changed."
- line 5, hit 4: "Row 3 goes on from 4. k only counts up."
- line 8, hit 4: "The last number is 10, the number of places in all."

Watch 2 · `w2` · One change: k declared inside the outer loop (69 steps). Viz: counterGrid(2, 4), iterationTable(line 4: i, j, k), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int k = 1;
    for (int j = 1; j <= i; j++) {
        System.out.print(k + " ");
        k++;
    }
    System.out.println();
}
```

Output:

```text
1
1 2
1 2 3
1 2 3 4
```

Notes:
- line 3, hit 2: "A new row: k is declared again, at 1."
- line 8, hit 4: "Every row counts from 1 again. Where k is declared decides it."

**Predict**

`p1` · "k is declared before both loops. What does this print?" Asks the output; input `grid`, review `w1`; 56 steps. Practises: a counter that keeps going across rows.

```java
int k = 1;
for (int i = 1; i <= 3; i++) {
    for (int j = 1; j <= 3; j++) {
        System.out.print(k + " ");
        k++;
    }
    System.out.println();
}
```

Answer:

```text
1 2 3
4 5 6
7 8 9
```

Wrong answer 1:

```text
1 2 3
1 2 3
1 2 3
```

Why: "k is declared before the loops, so it is never set back to 1. Row 2 goes on from 4." Replay line 4, hit 4.

Wrong answer 2:

```text
1 2 3
2 3 4
3 4 5
```

Why: "k goes up by one at every place, not once per row." Replay line 4, hit 4.

`p2` · "What is k when the program ends?" Asks the value of `k` when the program ends; input `text`, review `w1`, `warmupOk: true`; 91 steps. Practises: k goes up once per place.

```java
int n = 5;
int k = 1;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print(k + " ");
        k++;
    }
    System.out.println();
}
```

Answer: `16`.

Wrong answer 1: `15`. Why: "15 is the last number printed. After printing it, k++ runs once more." Replay line 6, hit 15.

Wrong answer 2: `5`. Why: "k goes up at every place, not every row: 15 places." Replay line 6, hit 15.

**Trace table**

`t1` · "One row each time line 5 runs. Write i, j and k right after it runs." Rows: each time line 5 runs (`line`) (6 rows, 45 steps). Columns: `i`, `j`, `k`. Given: the first row. Viz: counterGrid(3, 4), charGrid.

```java
int n = 3;
int k = 1;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print(k + " ");
        k++;
    }
    System.out.println();
}
```

| i | j | k |
|---|---|---|
| `1` | `1` | `1` |
| `2` | `1` | `2` |
| `2` | `2` | `3` |
| `3` | `1` | `4` |
| `3` | `2` | `5` |
| `3` | `3` | `6` |

Column why: `i`: "i is the row." `j`: "j starts at 1 in every row." `k`: "k is printed, then goes up by 1. It never starts again."

**Planted bug (Fix)**

Story: "Row i should have i numbers. The numbers go on from row to row, counting by twos: 2 / 4 6 / 8 10 12." Viz: counterGrid(1, 3), charGrid.

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    int k = 2;
    for (int j = 1; j <= i; j++) {
        System.out.print(k + " ");
        k += 2;
    }
    System.out.println();
}
```

Fixed: line 1: `int k = 2;`; line 2: `for (int i = 1; i <= n; i++) {`.

bugWhy: "k was declared inside the outer loop, so every row started at 2 again. Declared before the loops, it keeps going."

Tests:
Fix test 1: `n = 3`. Expected:

```text
2
4 6
8 10 12
```

The planted bug prints:

```text
2
2 4
2 4 6
```

Fix test 2: `n = 1` [edge: one row]. Expected: `2`.
The planted bug prints the same (this test passes).

Fix test 3: `n = 4`. Expected:

```text
2
4 6
8 10 12
14 16 18 20
```

The planted bug prints:

```text
2
2 4
2 4 6
2 4 6 8
```

**From scratch** (`body`, input `int n`). Viz: counterGrid(2, 3), charGrid.

Prompt (one line each, at most 50 characters):

```text
Print n lines. Line 1 has n numbers, each next
line one fewer. Count 1, 2, 3 ... across all
lines, with a space after each number.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 4` [example]

```text
1 2 3 4
5 6 7
8 9
10
```

Test 2: `n = 1` → `1` [edge: one line]

Test 3: `n = 0` → nothing [edge: no lines]

Test 4: `n = 3`

```text
1 2 3
4 5
6
```

Test 5: `n = 5`

```text
1 2 3 4 5
6 7 8 9
10 11 12
13 14
15
```

Reference solution:

```java
int k = 1;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= n - i + 1; j++) {
        System.out.print(k + " ");
        k++;
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `k-inside`: line 1: delete `int k = 1;`; and line 2: `{` → `{ int k = 1;`. Fails tests 1, 4, 5. Why: "Every line counts from 1 again. The count goes on across lines: declare it before both loops."
- `grows`: line 3: `j <= n - i + 1` → `j <= i`. Fails tests 1, 4, 5. Why: "The lines grow. Line 1 has n numbers and each next line one fewer: n - i + 1."
- `one-short`: line 3: `n - i + 1` → `n - i`. Fails tests 1, 2, 4, 5. Why: "Each line is one number short. Line 1 has n numbers: n - 1 + 1."
- `starts-at-0`: line 1: `int k = 1` → `int k = 0`. Fails tests 1, 2, 4, 5. Why: "The count starts at 0. The first number printed is 1."

Hint 1: "Declare the count before both loops. Line i has n - i + 1 places; each place prints the count and adds 1."

Hint 2 (the worked example): "n is 4. Line 1 has 4 numbers: 1 2 3 4. Line 2 has 3 and goes on from 5: 5 6 7. Line 3 has 2: 8 9. Line 4 has 1: 10."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a count declared before both loops, never set back | p1, the Fix, Trace |
| print the count, then add 1, in the inner loop | Trace, p2 |
| line i has n - i + 1 places | plain use (Day 36) |

---

### Day 47 · `java-s03-l15` · Palindrome rows

- **Concept.** A row that reads the same both ways has two parts: count up from 1 to i, then down from i - 1 to 1. The second part starts one step past the middle, so the middle is printed once.
- **Length.** About 25 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): row i holds 2 x i - 1 digits: up from 1 to i, then down from i - 1 to 1.
- **Warm-up.** `java-s03-l14` item `p2` (Day 46: a counter across rows).

**Watch**

Watch 1 · `w1` · Up to i, then down from i - 1 (81 steps). Viz: counterGrid(2, 3), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print(j);
    }
    for (int j = i - 1; j >= 1; j--) {
        System.out.print(j);
    }
    System.out.println();
}
```

Output:

```text
1
121
12321
1234321
```

Notes:
- line 4, hit 3: "Row 2 counts up: 1, 2."
- line 7, hit 1: "Then down from i - 1 = 1. The 2 in the middle is printed once."
- line 9, hit 4: "Each row reads the same from both ends."

Watch 2 · `w2` · Spaces in front: a pyramid of numbers (107 steps). Viz: counterGrid(2, 6), charGrid (dots on).

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int s = 1; s <= n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= i; j++) {
        System.out.print(j);
    }
    for (int j = i - 1; j >= 1; j--) {
        System.out.print(j);
    }
    System.out.println();
}
```

Output:

```text
   1
  121
 12321
1234321
```

Notes:
- line 12, hit 1: "Row i has 2 x i - 1 digits, like a pyramid row, so n - i spaces centre it."
- line 12, hit 4: "Three loops in a row: spaces, up, down."

**Predict**

`p1` · "The inner loop starts at 2. What does this print?" Asks the output; input `grid`, review `w1`; 46 steps. Practises: a loop that starts at 2, so 1 is not printed again.

```java
for (int i = 1; i <= 4; i++) {
    System.out.print(i + ":");
    for (int j = 2; j <= i; j++) {
        System.out.print(j);
    }
    System.out.println();
}
```

Answer:

```text
1:
2:2
3:23
4:234
```

Wrong answer 1:

```text
1:1
2:12
3:123
4:1234
```

Why: "j starts at 2, so no line has a 1 after the colon." Replay line 4, hit 1.

Wrong answer 2:

```text
1:2
2:2
3:23
4:234
```

Why: "In line 1, 2 <= 1 is false, so the inner loop does not run: nothing after the colon." Replay line 6, hit 1.

`p2` · "What is len at the end?" Asks the value of `len` when the program ends; input `text`, review `w1`, `warmupOk: true`; 35 steps. Practises: a palindrome row of i has 2 x i - 1 digits.

```java
int i = 5;
int len = 0;
for (int j = 1; j <= i; j++) {
    len++;
}
for (int j = i - 1; j >= 1; j--) {
    len++;
}
```

Answer: `9`.

Wrong answer 1: `10`. Why: "The second loop starts at i - 1 = 4, so it runs 4 times, not 5. 5 + 4." Replay line 7, hit 1.

Wrong answer 2: `5`. Why: "Both loops add to len: 5 up and 4 down." Replay line 7, hit 4.

**Trace table**

`t1` · "One row each time line 3 or line 6 runs. Write j and the output line so far." Rows: each time line 3 or 6 runs (`lines`) (5 rows, 23 steps). Columns: `j`, `out:line`. Given: the first row. Viz: charGrid.

```java
int i = 3;
for (int j = 1; j <= i; j++) {
    System.out.print(j);
}
for (int j = i - 1; j >= 1; j--) {
    System.out.print(j);
}
System.out.println();
```

| j | out:line |
|---|---|
| `1` | `1` |
| `2` | `12` |
| `3` | `123` |
| `2` | `1232` |
| `1` | `12321` |

Column why: `j`: "j goes up to i, then a new j starts at i - 1 and goes down." `out`: "Each print adds one digit to the same line."

**Planted bug (Fix)**

Story: "Row i should count up from 1 to i and back down to 1, with i in the middle once: 1, 121, 12321." Viz: counterGrid(1, 2), charGrid.

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print(j);
    }
    for (int j = i; j >= 1; j--) {
        System.out.print(j);
    }
    System.out.println();
}
```

Fixed: line 5: `for (int j = i - 1; j >= 1; j--) {`.

bugWhy: "The way down started at i, so the middle was printed twice. It starts one below: i - 1."

Tests:
Fix test 1: `n = 3`. Expected:

```text
1
121
12321
```

The planted bug prints:

```text
11
1221
123321
```

Fix test 2: `n = 1` [edge: one row]. Expected: `1`.
The planted bug prints `11`.

Fix test 3: `n = 4`. Expected:

```text
1
121
12321
1234321
```

The planted bug prints:

```text
11
1221
123321
12344321
```

**From scratch** (`body`, input `int n`). Viz: counterGrid(1, 2), charGrid.

Prompt (one line each, at most 50 characters):

```text
Print n lines. Line i counts down from i to 1,
then up again from 2 to i. Line 3 is 32123.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 4` [example]

```text
1
212
32123
4321234
```

Test 2: `n = 1` → `1` [edge: one line]

Test 3: `n = 0` → nothing [edge: no lines]

Test 4: `n = 2`

```text
1
212
```

Test 5: `n = 6`

```text
1
212
32123
4321234
543212345
65432123456
```

Reference solution:

```java
for (int i = 1; i <= n; i++) {
    for (int j = i; j >= 1; j--) {
        System.out.print(j);
    }
    for (int j = 2; j <= i; j++) {
        System.out.print(j);
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `up-from-1`: line 5: `int j = 2` → `int j = 1`. Fails tests 1, 2, 4, 5. Why: "Each line has two 1s in the middle. The way up starts at 2, because the 1 is already printed."
- `down-stops-at-2`: line 2: `j >= 1` → `j > 1`. Fails tests 1, 2, 4, 5. Why: "The 1 in the middle is missing. The way down goes all the way to 1."
- `both-count-up`: line 2: `int j = i; j >= 1; j--` → `int j = 1; j <= i; j++`. Fails tests 1, 4, 5. Why: "The first part counts up. Each line starts with its biggest number, i, and goes down."
- `up-stops-early`: line 5: `j <= i` → `j < i`. Fails tests 1, 4, 5. Why: "Each line ends one short. The way up goes back to i."

Hint 1: "Two loops in each line: one counts down from i to 1, the next counts up from 2 to i."

Hint 2 (the worked example): "n is 3. Line 1: down from 1 is just 1, and up from 2 to 1 prints nothing. Line 2: 2 1, then 2, so 212. Line 3: 3 2 1, then 2 3, so 32123."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the first part counts down from i to 1 | plain use (Day 36 p1 and Write) |
| the second part starts at 2, so 1 is printed once | p1, the Fix (the middle printed twice), Trace |
| two loops in one line, digits with no spaces | Trace, p2 |

---

### Day 48 · `java-s03-l16` · Letter patterns

- **Concept.** A char is a number, so 'A' + 2 is 67. A cast turns the number back into a letter: (char) ('A' + 2) is C. Letter k of the alphabet is (char) ('A' + k - 1).
- **Length.** About 20 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): row i holds the letters A to letter i.
- **Warm-up.** `java-s01-l04` item `p3` (Day 4: char arithmetic, c + 2).

**Watch**

Watch 1 · `w1` · A / AB / ABC: letter j of the alphabet (55 steps). Viz: counterGrid(2, 3), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print((char) ('A' + j - 1));
    }
    System.out.println();
}
```

Output:

```text
A
AB
ABC
ABCD
```

Notes:
- line 4, hit 1: "j is 1: 'A' + 0 is 65, and (char) turns 65 into A."
- line 4, hit 3: "j is 2: 'A' + 1 is 66, which is B."

Watch 2 · `w2` · One change: no cast (55 steps). Viz: counterGrid(2, 3), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print('A' + j - 1);
    }
    System.out.println();
}
```

Output:

```text
65
6566
656667
65666768
```

Notes:
- line 4, hit 1: "'A' + j - 1 is an int, so print shows 65, not A."
- line 6, hit 2: "Without the cast, every letter is a number."

**Predict**

`p1` · "There is no - 1 this time. What does this print?" Asks the output; input `grid`, review `w1`; 37 steps. Practises: letter k is 'A' + k - 1.

```java
for (int i = 1; i <= 3; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print((char) ('A' + j));
    }
    System.out.println();
}
```

Answer:

```text
B
BC
BCD
```

Wrong answer 1:

```text
A
AB
ABC
```

Why: "j starts at 1, and 'A' + 1 is B. Each row starts with B." Replay line 3, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 4 steps. Practises: letter k with the cast.

```java
int k = 5;
System.out.println((char) ('A' + k - 1));
```

Answer: `E`.

Wrong answer 1: `F`. Why: "A is letter 1, so letter 5 is A + 4: E. 'A' + 5 would be F." Replay line 2, hit 1.

Wrong answer 2: `69`. Why: "The cast (char) turns the number 69 back into a letter: E." Replay line 2, hit 1.

**Trace table**

`t1` · "One row each time line 4 runs. Write i, j and c right after it runs." Rows: each time line 4 runs (`line`) (6 rows, 44 steps). Columns: `i`, `j`, `c`. Given: the first row. Viz: counterGrid(2, 3), charGrid.

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        char c = (char) ('A' + j - 1);
        System.out.print(c);
    }
    System.out.println();
}
```

| i | j | c |
|---|---|---|
| `1` | `1` | `'A'` |
| `2` | `1` | `'A'` |
| `2` | `2` | `'B'` |
| `3` | `1` | `'A'` |
| `3` | `2` | `'B'` |
| `3` | `3` | `'C'` |

Column why: `i`: "i is the row." `j`: "j starts at 1 in every row." `c`: "c is letter j: A for 1, B for 2."

**Planted bug (Fix)**

Story: "Row i should show letter i of the alphabet, i times: A, then BB, then CCC." Viz: counterGrid(1, 2), charGrid.

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print('A' + i - 1);
    }
    System.out.println();
}
```

Fixed: line 3: `System.out.print((char) ('A' + i - 1));`.

bugWhy: "'A' + i - 1 is an int, so it printed numbers. The cast (char) makes it a letter again."

Tests:
Fix test 1: `n = 3`. Expected:

```text
A
BB
CCC
```

The planted bug prints:

```text
65
6666
676767
```

Fix test 2: `n = 1` [edge: one row]. Expected: `A`.
The planted bug prints `65`.

Fix test 3: `n = 4`. Expected:

```text
A
BB
CCC
DDDD
```

The planted bug prints:

```text
65
6666
676767
68686868
```

**From scratch** (`body`, input `int n`). Viz: counterGrid(1, 2), charGrid.

Prompt (one line each, at most 50 characters):

```text
Print n lines. Line i shows the first i letters
of the alphabet backwards: line 3 is CBA.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 4` [example]

```text
A
BA
CBA
DCBA
```

Test 2: `n = 1` → `A` [edge: one line]

Test 3: `n = 0` → nothing [edge: no lines]

Test 4: `n = 2`

```text
A
BA
```

Test 5: `n = 26` [edge: the whole alphabet]

```text
A
BA
CBA
DCBA
EDCBA
FEDCBA
GFEDCBA
HGFEDCBA
IHGFEDCBA
JIHGFEDCBA
KJIHGFEDCBA
LKJIHGFEDCBA
MLKJIHGFEDCBA
NMLKJIHGFEDCBA
ONMLKJIHGFEDCBA
PONMLKJIHGFEDCBA
QPONMLKJIHGFEDCBA
RQPONMLKJIHGFEDCBA
SRQPONMLKJIHGFEDCBA
TSRQPONMLKJIHGFEDCBA
UTSRQPONMLKJIHGFEDCBA
VUTSRQPONMLKJIHGFEDCBA
WVUTSRQPONMLKJIHGFEDCBA
XWVUTSRQPONMLKJIHGFEDCBA
YXWVUTSRQPONMLKJIHGFEDCBA
ZYXWVUTSRQPONMLKJIHGFEDCBA
```

Reference solution:

```java
for (int i = 1; i <= n; i++) {
    for (int j = i; j >= 1; j--) {
        System.out.print((char) ('A' + j - 1));
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `no-minus-1`: line 3: `'A' + j - 1` → `'A' + j`. Fails tests 1, 2, 4, 5. Why: "Every letter is one too far: line 1 shows B. Letter 1 is A + 0."
- `no-cast`: line 3: `(char) ('A' + j - 1)` → `('A' + j - 1)`. Fails tests 1, 2, 4, 5. Why: "Numbers are printed, not letters. 'A' + j - 1 is an int; the cast makes it a char."
- `counts-up`: line 2: `int j = i; j >= 1; j--` → `int j = 1; j <= i; j++`. Fails tests 1, 4, 5. Why: "The letters go forwards: ABC. Each line starts with letter i and goes back to A."
- `uses-i`: line 3: `'A' + j - 1` → `'A' + i - 1`. Fails tests 1, 4, 5. Why: "Each line repeats one letter. The letter changes with j as the loop counts down."

Hint 1: "Count j down from i to 1, and print letter j each time."

Hint 2 (the worked example): "n is 3. Line 1: letter 1 is A. Line 2: letters 2 and 1, B then A, so BA. Line 3: letters 3, 2, 1, so CBA. Letter 3 is A + 2, which is C."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| letter k is 'A' + k - 1 | p1, p2, Trace |
| the cast (char) turns the number back into a letter | the Fix, p2 |
| count down from i to 1 | plain use (Days 36 and 47) |

---

### Day 49 · `java-s03-l17` · Pascal's triangle

- **Concept.** Each value of a row can be worked out from the one before it. A row of Pascal's triangle starts at 1, and the value after v is v x (r - k) / (k + 1). Multiply first, then divide, so the division is exact. The value starts again at 1 in every row.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): row i holds i values: 1, then each value twice the one before.
- **Warm-up.** `java-s02-l10` item `p1` (Day 22: a value built from the one before).

**Watch**

Watch 1 · `w1` · Each value from the one before: doubling (69 steps). Viz: iterationTable(line 4: i, j, v), counterGrid(2, 4), charGrid.

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int v = 1;
    for (int j = 1; j <= i; j++) {
        System.out.print(v + " ");
        v = v * 2;
    }
    System.out.println();
}
```

Output:

```text
1
1 2
1 2 4
1 2 4 8
```

Notes:
- line 6, hit 1: "v is worked out from the v before it: 1, then 2."
- line 3, hit 2: "A new row: v starts at 1 again."
- line 8, hit 4: "Row 4: 1, 2, 4, 8."

Watch 2 · `w2` · One row of Pascal's triangle (31 steps). Viz: iterationTable(line 3: k, v), charGrid.

```java
int r = 5;
int v = 1;
for (int k = 0; k <= r; k++) {
    System.out.print(v + " ");
    v = v * (r - k) / (k + 1);
}
System.out.println();
```

Output:

```text
1 5 10 10 5 1
```

Notes:
- line 5, hit 1: "k is 0: v becomes 1 x 5 / 1 = 5."
- line 5, hit 2: "k is 1: v becomes 5 x 4 / 2 = 10."
- line 7, hit 1: "Row 5 has 6 values: 1 5 10 10 5 1."

Watch 3 · `w3` · One change: divide first (31 steps). Viz: iterationTable(line 3: k, v), charGrid.

```java
int r = 5;
int v = 1;
for (int k = 0; k <= r; k++) {
    System.out.print(v + " ");
    v = v / (k + 1) * (r - k);
}
System.out.println();
```

Output:

```text
1 5 8 6 2 0
```

Notes:
- line 5, hit 2: "5 / 2 is 2 in int division, then x 4 gives 8, not 10."
- line 7, hit 1: "Every value after that is wrong. Multiply first, then divide."

**Predict**

`p1` · "v is declared before both loops. What does this print?" Asks the output; input `grid`, review `w1`; 44 steps. Practises: the value starts again at 1 in every row.

```java
int v = 1;
for (int i = 1; i <= 3; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print(v + " ");
        v = v * 2;
    }
    System.out.println();
}
```

Answer:

```text
1
2 4
8 16 32
```

Wrong answer 1:

```text
1
1 2
1 2 4
```

Why: "v is declared before the outer loop, so it is not set back to 1 for a new row." Replay line 4, hit 2.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 7 steps. Practises: the next value: v x (r - k) / (k + 1).

```java
int r = 6;
int k = 2;
int v = 15;
v = v * (r - k) / (k + 1);
System.out.println(v);
```

Answer: `20`.

Wrong answer 1: `60`. Why: "15 x 4 is 60, and then it is divided by k + 1 = 3." Replay line 4, hit 1.

Wrong answer 2: `15`. Why: "Line 4 changes v: 15 x (6 - 2) / (2 + 1)." Replay line 4, hit 1.

**Trace table**

`t1` · "One row each time line 4 runs. Write k and v right after it runs." Rows: each time line 4 runs (`line`) (5 rows, 27 steps). Columns: `k`, `v`. Given: the first row. Viz: iterationTable(line 3: k, v), charGrid.

```java
int r = 4;
int v = 1;
for (int k = 0; k <= r; k++) {
    System.out.print(v + " ");
    v = v * (r - k) / (k + 1);
}
System.out.println();
```

| k | v |
|---|---|
| `0` | `1` |
| `1` | `4` |
| `2` | `6` |
| `3` | `4` |
| `4` | `1` |

Column why: `k`: "k goes from 0 to r." `v`: "v is printed first, then becomes v x (r - k) / (k + 1)."

**Planted bug (Fix)**

Story: "This should print row r of Pascal's triangle: r + 1 numbers, the first is 1, each next is the one before x (r - k) / (k + 1)." Viz: iterationTable(line 2: k, v), charGrid.

Code given (inputs: r):

```java
int v = 1;
for (int k = 0; k < r; k++) {
    System.out.print(v + " ");
    v = v * (r - k) / (k + 1);
}
System.out.println();
```

Fixed: line 2: `for (int k = 0; k <= r; k++) {`.

bugWhy: "k < r stopped one short, so the last 1 was missing. Row r has r + 1 numbers: k goes from 0 to r."

Tests:
Fix test 1: `r = 4`. Expected: `1 4 6 4 1`.
The planted bug prints `1 4 6 4`.

Fix test 2: `r = 0` [edge: row 0]. Expected: `1`.
The planted bug prints nothing.

Fix test 3: `r = 6`. Expected: `1 6 15 20 15 6 1`.
The planted bug prints `1 6 15 20 15 6`.

**From scratch** (`body`, input `int n`). Viz: iterationTable(line 3: r, k, v), counterGrid(1, 3), charGrid.

Prompt (one line each, at most 50 characters):

```text
Print rows 0 to n - 1 of Pascal's triangle.
Row r has r + 1 numbers, each with a space after.
The first is 1. For k = 0, 1 ... the next one
is the one before x (r - k) / (k + 1).
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 4` [example]

```text
1
1 1
1 2 1
1 3 3 1
```

Test 2: `n = 1` → `1` [edge: one row]

Test 3: `n = 0` → nothing [edge: no rows]

Test 4: `n = 6`

```text
1
1 1
1 2 1
1 3 3 1
1 4 6 4 1
1 5 10 10 5 1
```

Test 5: `n = 10`

```text
1
1 1
1 2 1
1 3 3 1
1 4 6 4 1
1 5 10 10 5 1
1 6 15 20 15 6 1
1 7 21 35 35 21 7 1
1 8 28 56 70 56 28 8 1
1 9 36 84 126 126 84 36 9 1
```

Reference solution:

```java
for (int r = 0; r < n; r++) {
    int v = 1;
    for (int k = 0; k <= r; k++) {
        System.out.print(v + " ");
        v = v * (r - k) / (k + 1);
    }
    System.out.println();
}
```

Mutants (line numbers count the solution's lines from 1):

- `v-outside`: line 2: delete `int v = 1;`; and line 1: `for (int r = 0` → `int v = 1; for (int r = 0`. Fails tests 1, 4, 5. Why: "The rows after row 0 are all 0. v starts again at 1 in every row: declare it in the outer loop."
- `divide-first`: line 5: `v * (r - k) / (k + 1)` → `v / (k + 1) * (r - k)`. Fails tests 1, 4, 5. Why: "Some values are too small. Dividing first cuts off the remainder; multiply first, then divide."
- `one-row-too-many`: line 1: `r < n` → `r <= n`. Fails tests 1, 2, 3, 4, 5. Why: "There is one row too many. The rows are 0 to n - 1: n rows."
- `row-one-short`: line 3: `k <= r` → `k < r`. Fails tests 1, 2, 4, 5. Why: "The 1 at the end of each row is missing. Row r has r + 1 numbers: k goes up to r."

Hint 1: "An outer loop for the rows. In each row, v starts at 1; print it, then work out the next one."

Hint 2 (the worked example): "n is 4. Row 0: 1. Row 1: 1, then 1 x 1 / 1 = 1. Row 2: 1, then 1 x 2 / 1 = 2, then 2 x 1 / 2 = 1. Row 3: 1, 3, then 3 x 2 / 2 = 3, then 3 x 1 / 3 = 1."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the value starts at 1 in every row: declared in the outer loop | p1 |
| the next value: v x (r - k) / (k + 1), multiplied first | p2, Trace |
| row r has r + 1 numbers: k from 0 to r | the Fix |
| rows counted from 0 to n - 1 | the Fix (row 0 is the test r = 0) |

---

### Day 50 · `java-s03-l18` · Stage 3 finale: butterfly

- **Concept.** A butterfly is two triangles that face each other, with a gap between them: row i is i stars, 2 x (n - i) spaces, i stars. The bottom half is the top half upside down, the middle row twice.
- **Length.** About 30 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Row table** (opens Watch 1, before any code): row i holds i stars, a gap of 2 x (n - i) spaces, i stars: gaps 6, 4, 2, 0 for n = 4.
- **Warm-up.** `java-s03-l09` item `p2` (Day 41: the bottom half of a diamond).

**Watch**

Watch 1 · `w1` · The top half: two triangles and a gap (141 steps). Viz: iterationTable(line 2: i, gap), charGrid (dots on).

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int gap = 2 * (n - i);
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    for (int s = 1; s <= gap; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
*      *
**    **
***  ***
********
```

Notes:
- line 3, hit 1: "Row 1: 1 star, a gap of 2 x 3 = 6, 1 star."
- line 3, hit 2: "Each row adds a star on each side, so the gap shrinks by 2."
- line 13, hit 4: "Row 4 has no gap: the two triangles meet."

Watch 2 · `w2` · One change: the gap is n - i (123 steps). Viz: iterationTable(line 2: i, gap), charGrid (dots on).

```java
int n = 4;
for (int i = 1; i <= n; i++) {
    int gap = n - i;
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    for (int s = 1; s <= gap; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Output:

```text
*   *
**  **
*** ***
********
```

Notes:
- line 13, hit 2: "The right triangle no longer ends in one column."
- line 13, hit 4: "Two stars are added per row, so the gap must lose 2: 2 x (n - i)."

**Predict**

`p1` · "Two halves. What does this print?" Asks the output; input `grid`, review `w1`; 44 steps. Practises: a bottom half that starts at n: the middle row twice.

```java
for (int i = 1; i <= 2; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
for (int i = 2; i >= 1; i--) {
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Answer:

```text
*
**
**
*
```

Wrong answer 1:

```text
*
**
*
```

Why: "The second loop starts at 2, not 1, so the row of 2 is printed again." Replay line 7, hit 1, event Declare.

`p2` · "What is gap in row 2, right after line 3 runs?" Asks the value of `gap` at line 3, hit 2; input `text`, review `w1`, `warmupOk: true`; 25 steps. Practises: the gap: 2 x (n - i).

```java
int n = 5;
for (int i = 1; i <= n; i++) {
    int gap = 2 * (n - i);
    System.out.println(i + " " + gap);
}
```

Answer: `6`.

Wrong answer 1: `3`. Why: "n - i is 3, and the gap is twice that: 6." Replay line 3, hit 2.

Wrong answer 2: `8`. Why: "8 is row 1. In row 2, n - i is 3: 2 x 3." Replay line 3, hit 2.

**Trace table**

`t1` · "One row each time line 4 runs. Write i, stars and gap right after it runs." Rows: each time line 4 runs (`line`) (3 rows, 92 steps). Columns: `i`, `stars`, `gap`. Given: the first row. Viz: iterationTable(line 2: i, stars, gap), charGrid (dots on).

```java
int n = 3;
for (int i = 1; i <= n; i++) {
    int stars = i;
    int gap = 2 * (n - i);
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    for (int s = 1; s <= gap; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= stars; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

| i | stars | gap |
|---|---|---|
| `1` | `1` | `4` |
| `2` | `2` | `2` |
| `3` | `3` | `0` |

Column why: `i`: "i is the row." `stars`: "Each side has i stars." `gap`: "gap is 2 x (n - i): 4, 2, 0."

**Planted bug (Fix)**

Story: "This should print the top half of a butterfly: row i is i stars, a gap, i stars, and every row is 2 x n wide." Viz: counterGrid(1, 5), charGrid (dots on).

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    for (int s = 1; s <= 2 * n - i; s++) {
        System.out.print(" ");
    }
    for (int j = 1; j <= i; j++) {
        System.out.print("*");
    }
    System.out.println();
}
```

Fixed: line 5: `for (int s = 1; s <= 2 * (n - i); s++) {`.

bugWhy: "2 * n - i takes i away once. The gap is 2 x (n - i): the brackets come first."

Tests:
Fix test 1: `n = 3`. Expected:

```text
*    *
**  **
******
```

The planted bug prints:

```text
*     *
**    **
***   ***
```

Fix test 2: `n = 1` [edge: one row]. Expected: `**`.
The planted bug prints `* *`.

Fix test 3: `n = 4`. Expected:

```text
*      *
**    **
***  ***
********
```

The planted bug prints:

```text
*       *
**      **
***     ***
****    ****
```

**From scratch** (`file`, input `int n`). Viz: counterGrid(4, 5), charGrid (dots on).

Prompt (one line each, at most 50 characters):

```text
Write the whole program. main starts with
a whole number n. Print 2 x n lines: line i
is i stars, 2 x (n - i) spaces, i stars, for i
from 1 to n, then the same lines in reverse.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 3` [example]

```text
*    *
**  **
******
******
**  **
*    *
```

Test 2: `n = 1` [edge: one star a side]

```text
**
**
```

Test 3: `n = 0` → nothing [edge: nothing]

Test 4: `n = 2`

```text
*  *
****
****
*  *
```

Test 5: `n = 4`

```text
*      *
**    **
***  ***
********
********
***  ***
**    **
*      *
```

Reference solution:

```java
public class Main {
    public static void main(String[] args) {
        int n = 3;
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= i; j++) {
                System.out.print("*");
            }
            for (int s = 1; s <= 2 * (n - i); s++) {
                System.out.print(" ");
            }
            for (int j = 1; j <= i; j++) {
                System.out.print("*");
            }
            System.out.println();
        }
        for (int i = n; i >= 1; i--) {
            for (int j = 1; j <= i; j++) {
                System.out.print("*");
            }
            for (int s = 1; s <= 2 * (n - i); s++) {
                System.out.print(" ");
            }
            for (int j = 1; j <= i; j++) {
                System.out.print("*");
            }
            System.out.println();
        }
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `bottom-from-n-1`: line 16: `int i = n;` → `int i = n - 1;`. Fails tests 1, 2, 4, 5. Why: "The middle line is printed once. In a butterfly the widest line is in both halves."
- `gap-not-doubled`: line 8: `s <= 2 * (n - i)` → `s <= n - i`; and line 20: `s <= 2 * (n - i)` → `s <= n - i`. Fails tests 1, 4, 5. Why: "The right wing does not end in one column. Each line adds 2 stars, so the gap loses 2: 2 x (n - i)."
- `bottom-counts-up`: line 16: `int i = n; i >= 1; i--` → `int i = 1; i <= n; i++`. Fails tests 1, 4, 5. Why: "The bottom half grows again. It is the top half in reverse: i goes down from n to 1."
- `gap-no-brackets`: line 8: `2 * (n - i)` → `2 * n - i`; and line 20: `2 * (n - i)` → `2 * n - i`. Fails tests 1, 2, 4, 5. Why: "The gap is too wide and shrinks by 1 a line. Without brackets 2 x n - i takes i away once."

Hint 1: "Write the top half: per line, i stars, the gap, i stars. Then a second outer loop counts down from n."

Hint 2 (the worked example): "n is 3. Top: 1 star, 2 x 2 = 4 spaces, 1 star. Then 2 stars, 2 spaces, 2 stars. Then 3 stars, no spaces, 3 stars. The bottom half is the same 3 lines in the order 3, 2, 1."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| three parts in a line: i stars, 2 x (n - i) spaces, i stars | the Fix, Trace, p2 |
| a second outer loop from n down to 1: the middle line twice | p1 |
| a whole program in file mode | plain use (Days 12 and 32) |

---

## Stage 3 Writes

These are added to the table of Writes used at the end of Stage 2 in `CURRICULUM.md`.

| Days | Writes used |
|---|---|
| 33 to 36 | rows of 2 x i stars; h lines of w `#`, then h lines of w dots; a left triangle of alternating `*` and `-`; lines that count down from n - i + 1 to 1 |
| 37 to 41 | a right-aligned staircase of 2 x i `#`; an upside-down right-aligned triangle of repeated digits (`4444 /  333`); a centred pyramid of the digits 1 to 2 x i - 1; an upside-down pyramid of `#` with dots on both sides; an arrow pointing left (1 to n stars and back, right-aligned) |
| 42 to 44 | a hollow square with its main diagonal; a hollow upside-down triangle; a hollow upside-down pyramid |
| 45 to 50 | the rows 1 to i, each followed by its sum (`1 2 = 3`); Floyd's numbering in an upside-down triangle; rows that count down from i and back up (`32123`); the first i letters backwards (`A / BA / CBA`); rows 0 to n - 1 of Pascal's triangle; a butterfly (`file`) |

## Where this differs from the day list in `CURRICULUM.md`

The titles and ideas of the day list are kept. The Writes avoid every Stage 1 and 2 Write and the Watches that `CURRICULUM.md` names (Day 24's rectangle, Day 27's number triangle, Day 28's upside-down triangle, Day 29's right-aligned triangle), so several Writes are a variation on the day's shape rather than the shape itself:

- Day 34 (solid square and rectangle): a rectangle of `#` followed by a rectangle of dots, because Day 24's Write is the rectangle.
- Days 35 to 40: the shape of the day with other contents (alternating `*` and `-`, a countdown, a staircase two wide, repeated digits, the digits 1 to 2 x i - 1, dots on both sides), because the plain triangles were Stage 2 Watches and each plain shape is the lesson's own Watch 1.
- Day 41 (diamond): an arrow pointing left (a triangle that grows, then shrinks); the diamond itself is Watch 2.
- Day 44 (hollow pyramid and hollow diamond): a hollow upside-down pyramid; both named shapes are Watches.
- Day 45 (number triangles): each row of the number triangle followed by its sum, because the plain triangle is Day 27's Write.
- Day 46 (Floyd's triangle): Floyd's numbering in an upside-down triangle; the plain one is Watch 1.
- Day 47 (palindrome rows): rows that count down then up (`32123`), the mirror of the title's `12321`, which is Watch 1.
- Day 48 (letter patterns): `A / BA / CBA`, the letters backwards; `A / AB / ABC` is Watch 1.

**Found in M20: the 15-line limit.** `LESSON_FORMAT.md` section 3 allowed at most 15 lines in a `body` program (rule V03), but Day 41 (Watch 2 and 3, Predict `p2`: 19 lines; the trace table: 23) and Day 44 (Watch 2: 27) have longer programs, and the P3 check did not test this rule. The user chose (M20, 2026-12-10) to raise the `body` limit to 30 in `LESSON_FORMAT.md` and `LessonValidator`; the lessons are as specified. Day 50 is `file` mode (limit 40) and is not affected.

**Found in M21: Day 50's Write stays at 29 lines (user decision, 2026-12-10).** The Write is a whole `file` program: 5 lines of wrapper, two halves of 12 lines each (an outer loop, three braced inner loops, a `println`). The user asked for about 20 lines, then chose to keep the butterfly as specified, with braces. Every way to shorten it dropped an idea (one test per place instead of the three parts; body mode instead of `file`) or needed single-statement loops the course has never shown, and the editor's `print` and `println` keys cut most of the typing. Day 50's entry is unchanged.

**Found in M21: Day 45's Fix visualizer.** The Fix of Day 45 said `counterGrid(1, 2)`. Line 1 of its code is `int count = 0;`, so the loops are on lines 2 and 3 and `LessonValidator` (V21) refused it. The entry now says `counterGrid(2, 3)`.

The Writes of Days 33, 42, 43, 49 and 50 are the day's own idea: rows of 2 x i stars, a hollow square (with its diagonal), a hollow triangle (upside down), Pascal's triangle and the butterfly.
