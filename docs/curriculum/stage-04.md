# Stage 4: Number logic (Days 51 to 62)

The full specification of the 12 Stage 4 lessons, written by P4 (2026-12-10) for M22 (Days 51 to 56) and M23 (Days 57 to 62). It follows "P milestones: the rules" in `MILESTONES.md` and has the form of `docs/curriculum/stage-03.md`: every program, note, answer and text is given in full, so that a lesson file can be written from its entry without new decisions.

## How the entries were made and checked

Every program in this file was run twice: by the current interpreter (`:interp-java` at commit `4b66479`, on the desktop JVM) and by the JDK (OpenJDK 21.0.13.1, Temurin). That is every Watch, Predict and Trace program, the Fix's code and fixed code with each Fix test, and the Write's reference solution and every mutant with each Write test: 504 runs. Output and the way each run ended agree in all 504. Every output in this file is the JDK's, except Day 62's Watch 2, which never ends: its output is the interpreter's first 200 steps.

The lessons were written as lesson files in a scratch copy of the repository (not in the app) and checked there by the course's own tests: `LessonValidator` (every rule, V01 to V40, on the whole course with Stage 4 added), the JDK differential of `LessonAssetsTest`, `QualityBarTest`, and `noTwoLessonsOfTheCourseShareAWarmUpItem`. Every lesson passes all of them. This covers the rules listed in `stage-03.md`:

- Counts and lengths: 2 or 3 Watch segments, 1 to 4 notes of at most 120 characters, segment titles of at most 60, Predict prompts of at most 120, each `why` of at most 160, the Fix story and `bugWhy` of at most 160, two hints of at most 240, at most 4 Write prompt lines of at most 50 characters, 4 to 8 Write tests with one example and at least two edge tests, 3 to 6 mutants.
- Every note, replay, trace row and `ask` position names a step that exists in that program's trace.
- Every Watch, Predict and Trace program stays within 200 steps (the largest is 151, Day 58 `p1`), except Day 62's Watch 2, which ends at the limit (`ends: "limit"`). Every reference run stays within 2000 (the largest is 1502, Day 56 test 7).
- Each trace table has 3 to 12 rows, and each column is a variable seen at every row.
- The Fix's code and fixed code differ in one or two lines, and the code fails at least one Fix test.
- Each mutant changes at most two lines (`find` occurs once on its line), compiles, fails at least one test, never hits the step limit, and gives outputs different from every other mutant.
- Item 7: the Write's solution, with numbers and input names blanked, is not the program of any Watch, Predict, Trace or Fix of its lesson, nor any Write of Stages 1 to 3, nor another Stage 4 Write.
- Hint 2 works the example through with its real numbers and has none of the code marks `; { } System == <= >= ++ -- += -= && || !=`.
- No two lessons use the same warm-up item, and none uses an item an earlier lesson already uses.

**P4 review (2026-12-10).** An independent review changed some entries after P4 (listed in `PROGRESS.md`, "P4 review"). Every program it changed or added was run again on the interpreter at `8786b8d` and with OpenJDK 21.0.13.1: Day 56's new Write (the reference solution and its four mutants against its six tests), Day 59's Watch 2 and 3, Day 61's Watch 3 and `p2`. All 34 runs agree, every step a changed note or replay names exists, the new Watch segments take 99 steps each, and the largest reference run is now 1533 steps (Day 56, tests 1 and 6). The figures above (504 runs, largest reference run 1502) are P4's.

**M22 (2026-12-10).** Writing Days 51 to 56 as lesson files made two changes the user decided, both in this file now: (1) quality bar item 3, "one segment is the previous one with a single change", is met on Days 55 and 56 without adding a segment, by rebuilding one segment of each. **Day 55**: Watch 1 is now Watch 2's program with `n = 153` (it counts the digits, then raises each digit to the power with an inner loop; 67 steps, output `153 true`), and Watch 2 is the same program with only `n = 1634` (98 steps, `1634 true`), so what changes is the power: 3, then 4. The old Watch 1 (the digits of 153 cubed by `d * d * d`) is gone. **Day 56**: Watch 1 now adds the factors of 28 with `i <= n` (97 steps, output `56 false`, n itself is added too) and Watch 2 is the same program with `i < n` (93 steps, `28 true`); the old Watch 1 (printing the factors of 12) is gone. A test (`Stage4Days51To56Test`) checks that exactly one line differs between these segments. (2) **Day 56's trace table** uses `n = 8` (8 rows, 42 steps) instead of `n = 10` (10 rows): r is 0 at i = 1, 2, 4 and 8, and count still lags one row behind. Everything else in these entries is as P4 and the review left it; the converted lesson files, not these entries, are what the app reads, and the validator, `QualityBarTest` and the JDK differential pass for all six.

**M23 (2026-12-11).** Writing Days 57 to 62 as lesson files made one change, decided by the user: **Day 58's trace table** uses the range 10 to 17 (8 rows, 95 steps) instead of 10 to 19 (10 rows, 120 steps). It still has three primes (11, 13, 17), the composites with a factor found early (10, 12, 14), with a late one (15) and a square (16), and `count` still lags one row behind `prime`. Its code line is `for (int c = 10; c <= 17; c++) {`, and the column note for `c` says "from 10 to 17". Everything else in the entries of Days 57 to 62 is as written: every Watch, Predict and Trace program was run by the interpreter in M23 and takes the number of steps this file gives, and the converted lesson files, not these entries, are what the app reads.

Two rules were checked by hand, because no test reads them:

- **Item 11.** Every idea a Write needs is practised in a Predict, the Trace or the Fix of the same lesson before the Write, not in a Watch alone. Each entry ends with the table of these ideas and where each is practised.
- **No later Write.** No Write is a problem that a later stage plans as its own (Stage 5: `isPrime` and `isPalindrome` as methods on Day 71; factorial and sum by recursion on Day 76; digit sum, power and reverse by recursion on Day 79; the Fibonacci call tree on Day 80). Those later lessons will meet these ideas again as methods and recursion, which is what they teach.

## Rules for the whole stage

- **Mode.** `body` for Days 51 to 61 (input `int n`, or `int a`, `int b` on Day 61), `file` for Day 62 (inputs `a` and `b`).
- **Number logic is `%` and `/`.** Each new use of `%` or `/` is shown in a Watch, then practised in a Predict and in the Trace or the Fix of the same lesson, before any Write needs it. A lesson brings at most two new uses, and the lessons after a new use bring none, so the learner uses it again before meeting the next. Each entry has a line "`%` and `/`" that says what is new and what is already known. The ramp:

| Day | New use of `%` or `/` | Practised in (before the Write) |
|---|---|---|
| 51 | `n / 10 % 10` (a middle digit), `n / 100` (two digits off), and that `/` and `%` go from left to right | `p1`, `p2`, `p3`, the Trace, the Fix |
| 52 | `% 10` and `/ 10` in a loop until n is 0 (`d % 2` on a peeled digit is Day 20's `% 2`, used again in `p2`) | `p1`, `p3`, the Trace, the Fix |
| 53 | `rev * 10 + d`, the opposite of peeling | `p1`, `p2`, the Trace, the Fix |
| 54, 55, 56 | none (the copy that keeps n, a power in the loop, every divisor) | |
| 57 | `n / d` as the partner of a factor; `d * d <= n` as the limit | `p1`, `p2`, the Trace, the Fix |
| 58, 59, 60 | none (a prime test in a loop, a running product, two variables moving on) | |
| 61 | `a % b` of two variables (Euclid's method); `a / gcd` | `p1`, `p2`, the Trace, the Fix |
| 62 | none: everything of Days 51 to 61 in one program | |

- **Visualizers.** Digit peeling (`VISUALIZERS.md` section 7) wherever a number is taken apart digit by digit: Days 51 to 55 and Day 62. The iteration table on every loop whose rounds matter. The two-counter grid where one loop is inside another (Days 55, 58, 62). The character grid where the output is built up a piece at a time.
- **Predict input.** Every answer in Stage 4 is one line: `text` input. Each lesson has one item with `warmupOk: true`, the warm-up source for a later lesson. Stage 4 has no `choice` or `grid` items.
- **The ramp of the stage.** Days 51 to 53 take a number apart (one digit, every digit, every digit put back together). Days 54 and 55 do it twice (a copy, a count). Days 56 to 58 try divisors (all of them, up to the square root, for every number of a range). Days 59 and 60 build values from the one before. Day 61 is a loop of remainders. Day 62 is a whole program.
- **Length.** About 20 minutes: Days 51, 52, 53, 57, 59, 60; about 25 minutes: Days 54, 55, 56, 58, 61; about 30 minutes: Day 62. No lesson has more than 3 Watch segments or 3 Predict items.
- **No Math methods.** No program uses `Math.pow`, `Math.abs` or `Math.sqrt`: none has been taught. A power is a loop (Day 55); the square-root limit is `d * d <= n` (Day 57).

## Notation

The notation of `stage-03.md` is kept:

- **Line numbers** count the lines of the program shown, from 1. A `body` lesson file adds the frame above the code, so code line 1 is file line 3: add 2 to every line number of a Watch, Predict, Trace or Fix program in this file when writing the lesson file. That covers note positions, replays, trace rows, `ask` positions, visualizer lines, **and the words "line N" in Predict and Trace prompts**. Mutant line numbers count the solution's lines from 1, as `LESSON_FORMAT.md` section 9.3 does, and need no change. **Fix and Write visualizer lines** (`counterGrid`, `iterationTable`) are in the assembled program, which has one declaration line per input above the code: add 2 plus the number of inputs (3 for `n`, 4 for `a` and `b`). Day 62 is `file` mode: its line numbers are the file's and need no change.
- **"line L, hit H"** is a step reference `{ "line": L, "hit": H }`: the H-th step on that line. "hit last" is `"hit": "last"`. "event Condition" adds `"event": "Condition"`.
- **Visualizers.** `digitPeel(x, d)` is `{ "type": "digitPeel", "numberVar": "x", "digitVar": "d" }`; `digitPeel(x, d, result r)` adds `"resultVar": "r"`; `digitPeel(x)` has neither. `counterGrid(a, b)` is the two-counter grid with outer loop line a and inner loop line b. `iterationTable(line L: x, y)` is the iteration table on line L with columns x and y. `charGrid` is the character grid.
- **Trace columns.** A variable name is `{ "var": "name" }`. Every table gives its first row and leaves the rest blank. Rows on several lines use `rows: { "lines": [...] }`.
- **Outputs.** Blocks show each line on its own line. Trailing spaces are not shown, because the output check ignores them (`LESSON_FORMAT.md` section 9). "Nothing" is an empty output.
- **Tests.** Fix and Write tests are numbered in the order they go in the lesson file. Mutants list the tests they fail by these numbers. A Fix test the planted bug passes says so: each Fix has at least one test it fails.
- **Times in texts.** Notes, whys and hints write a product of numbers as `2 x 3`, as earlier stages do. Days 53 and 61 have a variable named `x`, so their notes, whys and titles write `*` there instead (`4 * 10 + 3`), and a formula of variables is always written with `*` (`rev * 10 + d`). Hint 2 never shows code, so it keeps `x`.
- **Ideas table.** The last table of each entry lists every idea the Write needs and where it is practised (item 11). "Plain use" means an idea of an earlier stage used as before.

## Warm-ups

| Day | Warm-up item | Its idea |
|---|---|---|
| 51 | `java-s01-l02` `p3` | Day 2: 8 / 10 and 8 % 10, the last digit and the rest of a one-digit number |
| 52 | `java-s04-l01` `p1` | Day 51: n / 10 % 10, the tens digit |
| 53 | `java-s04-l02` `p1` | Day 52: adding the digits of 9035 |
| 54 | `java-s04-l03` `p2` | Day 53: 905 reversed |
| 55 | `java-s04-l04` `p1` | Day 54: the loop turns n into 0; the copy keeps it |
| 56 | `java-s02-l08` `p1` | Day 20: counting the i where i % 2 == 0 |
| 57 | `java-s04-l06` `p2` | Day 56: the factors of 12 below 12, added |
| 58 | `java-s04-l07` `p2` | Day 57: the first factor of 45 and its partner |
| 59 | `java-s01-l05` `p2` | Day 5: an int product that wraps before it is stored in a long |
| 60 | `java-s02-l09` `p2` | Day 21: a = a + b, then b = a + b |
| 61 | `java-s02-l09` `p1` | Day 21: swapping a and b with a third variable |
| 62 | `java-s04-l05` `p2` | Day 55: counting the digits of 90210 on a copy |

Day 2's `p3` (`java-s01-l02`) was **not** marked `warmupOk: true` before M22. It is the only earlier item about `/ 10` and `% 10`, so Day 51 uses it, and M22 marked it `warmupOk: true` in `java-s01-l02.json` (`LESSON_FORMAT.md` section 4 allows marking another item, and the change is listed in `PROGRESS.md`; it is a `choice` item with a `review`, `w3`, as `warmupOk` needs; its answer is `0` and `8` on two lines). The other earlier items named here are already marked and no lesson uses them yet. Each Stage 4 source item is marked `warmupOk: true` in its entry below. Of the Stage 4 items marked, Day 58 `p2`, Day 59 `p1`, Day 60 `p2`, Day 61 `p1` and Day 62 `p1` are left for later stages.

## Interpreter features

No lesson needs a feature that `INTERPRETER_SPEC.md` section 6 does not include. Stage 4 uses J1a's `int` and `long` arithmetic with `%` and `/` (and its wrap on overflow, rule 1 of section 6: Day 59's Watch 2 and 3, `p1` and the `int-product` mutant), `boolean` locals with `!` and `==`, `if`/`else if`/`else`, and string joining with `+`; and J2's `while`, `for`, nested loops, `break` and `while (true)` (both shown on Day 18). The interpreter at `4b66479` already runs every program in this file exactly as the JDK does.

The digit-peeling visualizer (`DigitPeelViz`) does not exist yet: M22 creates it, as its entry in `MILESTONES.md` says. Everything else named in the `Viz:` lines exists.

---

### Day 51 · `java-s04-l01` · The last digit, and the rest

- **Concept.** `n % 10` is the last digit of n and `n / 10` is n without it (Day 2). Used again, they reach any digit: drop the digits after it, then keep the last one. `n / 10 % 10` is the tens digit, `n / 100` drops two digits. `/` and `%` work from left to right, so the order matters.
- **Length.** About 20 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **`%` and `/`.** New: `n / 10 % 10` (a digit in the middle: drop, then keep the last), `n / 100` (drop two digits), and the left-to-right order of `/` and `%`. Known: `n % 10` and `n / 10` (Day 2).
- **Warm-up.** `java-s01-l02` item `p3` (Day 2: 8 / 10 and 8 % 10, the last digit and the rest of a one-digit number).

**Watch**

Watch 1 · `w1` · Take the last digit, drop it, take the next (8 steps). Viz: digitPeel(n, d).

```java
int n = 2748;
int d = n % 10;
System.out.println(d);
n = n / 10;
d = n % 10;
System.out.println(d);
```

Output:

```text
8
4
```

Notes:
- line 2, hit 1: "2748 % 10 is 8: the remainder after dividing by 10 is the last digit."
- line 4, hit 1: "2748 / 10 is 274: the last digit is dropped, and 4 is now at the end."
- line 5, hit 1: "274 % 10 is 4. That is the tens digit of 2748."

Watch 2 · `w2` · One change: n / 10 % 10 leaves n as it is (8 steps). Viz: digitPeel(n, d).

```java
int n = 2748;
int d = n % 10;
System.out.println(d);
d = n / 10 % 10;
System.out.println(d);
System.out.println(n);
```

Output:

```text
8
4
2748
```

Notes:
- line 4, hit 1: "First 2748 / 10 = 274, then 274 % 10 = 4. / and % go from left to right."
- line 6, hit 1: "n is still 2748: line 4 only reads it. The tens digit came out without changing n."

Watch 3 · `w3` · Two digits off: n / 100 (6 steps). Viz: digitPeel(n, d).

```java
int n = 2748;
int rest = n / 100;
int d = n / 100 % 10;
System.out.println(rest + " " + d);
```

Output:

```text
27 7
```

Notes:
- line 2, hit 1: "Dividing by 100 drops two digits: 2748 / 100 is 27."
- line 3, hit 1: "27 % 10 is 7: the hundreds digit, the third from the right."

**Predict**

`p1` · "What does d hold at the end?" Asks the value of `d` when the program ends; input `text`, review `w2`, `warmupOk: true`; 4 steps. Viz: digitPeel(n, d). Practises: the tens digit, `n / 10 % 10`.

```java
int n = 593;
int d = n / 10 % 10;
```

Answer: `9`.

Wrong answer 1: `3`. Why: "3 is 593 % 10, the last digit. Here 593 / 10 = 59 comes first, then 59 % 10 = 9." Replay line 2, hit 1.

Wrong answer 2: `59`. Why: "59 is 593 / 10. Then % 10 keeps its last digit: 9." Replay line 2, hit 1.

`p2` · "The order is swapped. What does d hold at the end?" Asks the value of `d` when the program ends; input `text`, review `w2`; 4 steps. Viz: digitPeel(n, d). Practises: `/` and `%` go from left to right, so `n % 10 / 10` is 0.

```java
int n = 593;
int d = n % 10 / 10;
```

Answer: `0`.

Wrong answer 1: `9`. Why: "9 would be n / 10 % 10. Here % comes first: 593 % 10 = 3, and 3 / 10 = 0." Replay line 2, hit 1.

`p3` · "What does this print?" Asks the output; input `text`, review `w3`; 6 steps. Viz: digitPeel(n, b). Practises: `n / 100` drops two digits; `n / 100 % 10` is the hundreds digit.

```java
int n = 8051;
int a = n / 100;
int b = n / 100 % 10;
System.out.println(a + " " + b);
```

Answer: `80 0`.

Wrong answer 1: `8 0`. Why: "8051 / 100 drops two digits, 5 and 1. 80 is left, not 8." Replay line 2, hit 1.

Wrong answer 2: `80 5`. Why: "5 is the tens digit. The hundreds digit is the last digit of 80: 0." Replay line 3, hit 1.

**Trace table**

`t1` · "One row each time line 3, 5, 7 or 9 runs. Write place and d right after it runs." Rows: each time line 3, 5, 7 or 9 runs (`lines`) (4 rows, 11 steps). Columns: `place`, `d`. Given: the first row. Viz: digitPeel(n, d).

```java
int n = 4072;
int place = 1;
int d = n / place % 10;
place = place * 10;
d = n / place % 10;
place = place * 10;
d = n / place % 10;
place = place * 10;
d = n / place % 10;
```

| place | d |
|---|---|
| `1` | `2` |
| `10` | `7` |
| `100` | `0` |
| `1000` | `4` |

Column why: `place`: "place is 1, then 10 times bigger each time: 1, 10, 100, 1000." `d`: "n / place drops the digits after this place; % 10 keeps the last one."

**Planted bug (Fix)**

Story: "This should print the hundreds digit of n, the third from the right: 7 for 2748. It prints too much." Viz: digitPeel(n, hundreds).

Code given (inputs: n):

```java
int hundreds = n / 100;
System.out.println(hundreds);
```

Fixed: line 1: `int hundreds = n / 100 % 10;`.

bugWhy: "n / 100 drops the last two digits but keeps every digit in front. % 10 then keeps only the last of them."

Tests:
Fix test 1: `n = 2748`. Expected: `7`.
The planted bug prints `27`.

Fix test 2: `n = 315` [edge: three digits]. Expected: `3`.
The planted bug prints `3`. It passes this test.

Fix test 3: `n = 90412`. Expected: `4`.
The planted bug prints `904`.

**From scratch** (`body`, input `int n`). Viz: digitPeel(n, middle).

Prompt (one line each, at most 50 characters):

```text
n has three digits, such as 407. Print its
digits from first to last, with a space
between them: 4 0 7.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 407` → `4 0 7` [example]

Test 2: `n = 100` → `1 0 0` [edge: zeros at the end]

Test 3: `n = 101` → `1 0 1` [edge: a zero in the middle]

Test 4: `n = 999` → `9 9 9`

Test 5: `n = 512` → `5 1 2`

Test 6: `n = 360` → `3 6 0`

Reference solution:

```java
int first = n / 100;
int middle = n / 10 % 10;
int last = n % 10;
System.out.println(first + " " + middle + " " + last);
```

Mutants (line numbers count the solution's lines from 1):

- `middle-no-mod`: line 2: `n / 10 % 10` → `n / 10`. Fails tests 1, 2, 3, 4, 5, 6. Why: "The middle shows two digits, like 40. n / 10 keeps the first digit too; % 10 then keeps only the last."
- `middle-order`: line 2: `n / 10 % 10` → `n % 10 / 10`. Fails tests 4, 5, 6. Why: "The middle digit is always 0. % 10 first leaves one digit, and one digit / 10 is 0. Divide first, then take % 10."
- `first-mod`: line 1: `n / 100` → `n % 100`. Fails tests 1, 2, 4, 5, 6. Why: "The first number shows the last two digits. % 100 keeps the end of n; / 100 drops it."
- `reversed`: line 4: `first + " " + middle + " " + last` → `last + " " + middle + " " + first`. Fails tests 1, 2, 5, 6. Why: "The digits come out from last to first. Print the hundreds digit first."

Hint 1: "Drop two digits to get the first one. Drop one and keep the last to get the middle. The last is the remainder by 10."

Hint 2 (the worked example): "n is 407. 407 / 100 = 4, the first digit. 407 / 10 = 40, and 40 % 10 = 0, the middle digit. 407 % 10 = 7, the last. Print 4 0 7."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the last digit, `n % 10` | plain use (Day 2) |
| the first of three digits: drop two with `n / 100` | p3, the Fix |
| the middle digit: drop one, then keep the last, `n / 10 % 10`, in that order | p1, p2, Trace |
| three values on one line with spaces | plain use (Days 2, 32) |

---

### Day 52 · `java-s04-l02` · Counting and adding digits

- **Concept.** Peel until nothing is left: while n is above 0, take the last digit with `n % 10`, use it, then drop it with `n = n / 10`. One round per digit; the loop stops when n is 0. Adding the digits adds d each round; counting adds 1. Take the digit before dropping it.
- **Length.** About 20 minutes: 2 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **`%` and `/`.** New: `% 10` and `/ 10` in a loop until n is 0. Known: `n % 10`, `n / 10` (Days 2, 51), `/ 10` in a loop (Day 17), `% 2` for even and odd (Day 20, and Stage 2's Writes of Days 14 and 31), here on a peeled digit (`p2`).
- **Warm-up.** `java-s04-l01` item `p1` (Day 51: n / 10 % 10, the tens digit).

**Watch**

Watch 1 · `w1` · Adding the digits of 2748 (22 steps). Viz: digitPeel(n, d), iterationTable(line 3: n, d, sum).

```java
int n = 2748;
int sum = 0;
while (n > 0) {
    int d = n % 10;
    sum = sum + d;
    n = n / 10;
}
System.out.println(sum);
```

Output:

```text
21
```

Notes:
- line 4, hit 1: "Round 1: the last digit of 2748 is 8."
- line 6, hit 1: "n loses its last digit: 274. Each round handles one digit."
- line 3, hit 5, event Condition: "n is 0: no digits are left, so the loop stops. 4 digits, 4 rounds."
- line 8, hit 1: "8 + 4 + 7 + 2 = 21."

Watch 2 · `w2` · One change: count the digits instead (18 steps). Viz: digitPeel(n), iterationTable(line 3: n, count).

```java
int n = 2748;
int count = 0;
while (n > 0) {
    count = count + 1;
    n = n / 10;
}
System.out.println(count);
```

Output:

```text
4
```

Notes:
- line 4, hit 1: "The same peeling, but each round adds 1, not the digit."
- line 7, hit 1: "4 rounds, so 4 digits. Adding the digits gave 21; counting them gives 4."

**Predict**

`p1` · "What does sum hold at the end?" Asks the value of `sum` when the program ends; input `text`, review `w1`, `warmupOk: true`; 17 steps. Viz: digitPeel(n), iterationTable(line 3: n, sum). Practises: the peeling loop, adding each digit.

```java
int n = 9035;
int sum = 0;
while (n > 0) {
    sum = sum + n % 10;
    n = n / 10;
}
```

Answer: `17`.

Wrong answer 1: `8`. Why: "8 is 5 + 3 + 0. The loop goes on while n is above 0, so the 9 is added too." Replay line 3, hit 4, event Condition.

Wrong answer 2: `4`. Why: "4 is how many digits 9035 has. sum adds each digit: 5 + 3 + 0 + 9." Replay line 4, hit 4.

`p2` · "What does count hold at the end?" Asks the value of `count` when the program ends; input `text`, review `w2`; 23 steps. Viz: digitPeel(n, d), iterationTable(line 3: d, count). Practises: an `if` on the peeled digit; `d % 2` tells an odd digit from an even one.

```java
int n = 4721;
int count = 0;
while (n > 0) {
    int d = n % 10;
    if (d % 2 == 1) {
        count = count + 1;
    }
    n = n / 10;
}
```

Answer: `2`.

Wrong answer 1: `4`. Why: "Only odd digits are counted: d % 2 is 1 for 1 and 7, and 0 for 2 and 4." Replay line 5, hit 2.

Wrong answer 2: `1`. Why: "4721 is odd, but the test looks at each digit d: 1 and 7 are both odd." Replay line 5, hit 3.

`p3` · "n is divided first here. What does sum hold at the end?" Asks the value of `sum` when the program ends; input `text`, review `w1`; 14 steps. Viz: digitPeel(n), iterationTable(line 3: n, sum). Practises: take the digit before dropping it.

```java
int n = 352;
int sum = 0;
while (n > 0) {
    n = n / 10;
    sum = sum + n % 10;
}
```

Answer: `8`.

Wrong answer 1: `10`. Why: "n / 10 runs first, so the 2 is gone before anything is added: 5 + 3 + 0 = 8." Replay line 5, hit 1.

**Trace table**

`t1` · "One row each time line 6 runs. Write n, d and sum right after it runs." Rows: each time line 6 runs (`line`) (4 rows, 21 steps). Columns: `n`, `d`, `sum`. Given: the first row. Viz: digitPeel(n, d), iterationTable(line 3: n, d, sum).

```java
int n = 3604;
int sum = 0;
while (n > 0) {
    int d = n % 10;
    sum = sum + d;
    n = n / 10;
}
```

| n | d | sum |
|---|---|---|
| `360` | `4` | `4` |
| `36` | `0` | `4` |
| `3` | `6` | `10` |
| `0` | `3` | `13` |

Column why: `n`: "Each round drops the last digit: 3604, 360, 36, 3, 0." `d`: "d is the last digit of n before it is dropped." `sum`: "sum grows by d each round. A 0 digit adds nothing."

**Planted bug (Fix)**

Story: "This should count the digits of n that are 5 or more: 1 for 9031. It misses some." Viz: digitPeel(n, d), iterationTable(line 2: n, d, count).

Code given (inputs: n):

```java
int count = 0;
while (n > 9) {
    int d = n % 10;
    if (d >= 5) {
        count = count + 1;
    }
    n = n / 10;
}
System.out.println(count);
```

Fixed: line 2: `while (n > 0) {`.

bugWhy: "n > 9 stops while one digit is still left, so the first digit was never looked at. Peel until n is 0."

Tests:
Fix test 1: `n = 9031`. Expected: `1`.
The planted bug prints `0`.

Fix test 2: `n = 6` [edge: one digit]. Expected: `1`.
The planted bug prints `0`.

Fix test 3: `n = 2748`. Expected: `2`.
The planted bug prints `2`. It passes this test.

**From scratch** (`body`, input `int n`). Viz: digitPeel(n, d), iterationTable(line 3: d, even, odd).

Prompt (one line each, at most 50 characters):

```text
n is 1 or more. Add up its even digits, and
add up its odd digits. Print both sums on
one line, the even sum first: 14 7 for 2748.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 2748` → `14 7` [example]

Test 2: `n = 7` → `0 7` [edge: one digit]

Test 3: `n = 2000` → `2 0` [edge: zeros]

Test 4: `n = 13579` → `0 25`

Test 5: `n = 123456` → `12 9`

Reference solution:

```java
int even = 0;
int odd = 0;
while (n > 0) {
    int d = n % 10;
    if (d % 2 == 0) {
        even = even + d;
    } else {
        odd = odd + d;
    }
    n = n / 10;
}
System.out.println(even + " " + odd);
```

Mutants (line numbers count the solution's lines from 1):

- `stops-at-one-digit`: line 3: `n > 0` → `n > 9`. Fails tests 1, 2, 3, 4, 5. Why: "The first digit of n is missing from the sums. The loop must go on until n is 0."
- `drops-first`: line 10: delete `n = n / 10;`; and line 4: `int d = n % 10;` → `n = n / 10; int d = n % 10;`. Fails tests 1, 2, 4, 5. Why: "The last digit is never added, and a 0 is. Take the digit before you drop it."
- `halves`: line 5: `d % 2 == 0` → `d / 2 == 0`. Fails tests 1, 3, 4, 5. Why: "Only 0 and 1 count as even. d / 2 is how many 2s fit into d; a digit is even when the remainder d % 2 is 0."
- `odd-counts`: line 8: `odd = odd + d` → `odd = odd + 1`. Fails tests 1, 2, 4, 5. Why: "The second number counts the odd digits. Add each odd digit itself."

Hint 1: "Peel the digits one by one. Add an even digit to one total and an odd digit to the other."

Hint 2 (the worked example): "n is 2748. Its digits from the right are 8, 4, 7 and 2. 8 is even, so the even sum is 8. 4 is even: 8 + 4 = 12. 7 is odd, so the odd sum is 7. 2 is even: 12 + 2 = 14. Print 14 7."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| peel until n is 0 | p1, Trace, the Fix (`n > 9` misses the first digit) |
| take the digit before dropping it | p3 |
| an `if` on the peeled digit; `d % 2` for odd and even | p2, the Fix (an `if` on d); `% 2` itself is Day 20's |
| add the digit, not 1 | p1, Trace (w2 counts) |
| two totals and an `if`/`else` | plain use (Days 8, 20) |

---

### Day 53 · `java-s04-l03` · Reversing a number

- **Concept.** `x * 10 + d` puts the digit d on the right of x: 40 * 10 + 7 is 407. Peel n from the right and append each digit to rev with `rev = rev * 10 + d`: the last digit of n becomes the first of rev, so the order flips.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **`%` and `/`.** New: `x * 10 + d`, the opposite of `% 10` and `/ 10`. Known: peeling (Day 52), `d % 2` on a digit (Day 52).
- **Warm-up.** `java-s04-l02` item `p1` (Day 52: adding the digits of 9035).

**Watch**

Watch 1 · `w1` · Appending a digit: x * 10 + d (7 steps). Viz: digitPeel(x).

```java
int x = 0;
x = x * 10 + 4;
x = x * 10 + 0;
x = x * 10 + 7;
System.out.println(x);
```

Output:

```text
407
```

Notes:
- line 2, hit 1: "0 * 10 + 4 = 4."
- line 3, hit 1: "4 * 10 = 40 makes room on the right, and + 0 fills it."
- line 4, hit 1: "40 * 10 + 7 = 407. Each digit goes on the right end."

Watch 2 · `w2` · Peel n, append to rev: 1234 becomes 4321 (22 steps). Viz: digitPeel(n, d, result rev), iterationTable(line 3: n, d, rev).

```java
int n = 1234;
int rev = 0;
while (n > 0) {
    int d = n % 10;
    rev = rev * 10 + d;
    n = n / 10;
}
System.out.println(rev);
```

Output:

```text
4321
```

Notes:
- line 5, hit 1: "The last digit of n, 4, becomes the first digit of rev."
- line 5, hit 2: "4 * 10 + 3 = 43: the 3 goes on the right of the 4."
- line 8, hit 1: "Peeling takes digits from the right and appending puts them on the right, so the order flips."

Watch 3 · `w3` · One change: zeros at the end of 1200 (22 steps). Viz: digitPeel(n, d, result rev), iterationTable(line 3: n, d, rev).

```java
int n = 1200;
int rev = 0;
while (n > 0) {
    int d = n % 10;
    rev = rev * 10 + d;
    n = n / 10;
}
System.out.println(rev);
```

Output:

```text
21
```

Notes:
- line 5, hit 2: "0 * 10 + 0 is still 0. A zero in front of a number is not shown."
- line 8, hit 1: "1200 reversed is 0021, which is the number 21."

**Predict**

`p1` · "What does x hold at the end?" Asks the value of `x` when the program ends; input `text`, review `w1`; 6 steps. Viz: digitPeel(x). Practises: `x * 10 + d` appends d.

```java
int x = 0;
x = x * 10 + 6;
x = x * 10 + 2;
x = x * 10 + 0;
```

Answer: `620`.

Wrong answer 1: `8`. Why: "x * 10 + d does not add the digits up. 6 * 10 + 2 = 62 puts the 2 after the 6." Replay line 3, hit 1.

Wrong answer 2: `62`. Why: "The last line runs too: 62 * 10 + 0 = 620." Replay line 4, hit 1.

`p2` · "What does rev hold at the end?" Asks the value of `rev` when the program ends; input `text`, review `w2`, `warmupOk: true`; 14 steps. Viz: digitPeel(n, result rev), iterationTable(line 3: n, rev). Practises: peeling from the right gives the digits last to first.

```java
int n = 905;
int rev = 0;
while (n > 0) {
    rev = rev * 10 + n % 10;
    n = n / 10;
}
```

Answer: `509`.

Wrong answer 1: `59`. Why: "The 0 is kept: 5 * 10 + 0 = 50, then 50 * 10 + 9 = 509." Replay line 4, hit 2.

Wrong answer 2: `905`. Why: "rev gets the digits from the last one first, so 905 comes out the other way round." Replay line 4, hit 1.

**Trace table**

`t1` · "One row each time line 5 runs. Write d and rev right after it runs." Rows: each time line 5 runs (`line`) (4 rows, 21 steps). Columns: `d`, `rev`. Given: the first row. Viz: digitPeel(n, d, result rev), iterationTable(line 3: n, d, rev).

```java
int n = 3080;
int rev = 0;
while (n > 0) {
    int d = n % 10;
    rev = rev * 10 + d;
    n = n / 10;
}
```

| d | rev |
|---|---|
| `0` | `0` |
| `8` | `8` |
| `0` | `80` |
| `3` | `803` |

Column why: `d`: "d is the last digit of n: 0, 8, 0, 3." `rev`: "rev * 10 + d. While rev is 0, adding a 0 keeps it 0."

**Planted bug (Fix)**

Story: "This should print n with its digits reversed: 321 for 123. It prints a much smaller number." Viz: digitPeel(n, d, result rev), iterationTable(line 2: n, d, rev).

Code given (inputs: n):

```java
int rev = 0;
while (n > 0) {
    int d = n % 10;
    rev = rev + d;
    n = n / 10;
}
System.out.println(rev);
```

Fixed: line 4: `rev = rev * 10 + d;`.

bugWhy: "rev + d only adds the digits up. rev * 10 makes room on the right first, then d goes there."

Tests:
Fix test 1: `n = 123`. Expected: `321`.
The planted bug prints `6`.

Fix test 2: `n = 5` [edge: one digit]. Expected: `5`.
The planted bug prints `5`. It passes this test.

Fix test 3: `n = 4060`. Expected: `604`.
The planted bug prints `10`.

**From scratch** (`body`, input `int n`). Viz: digitPeel(n, d, result m), iterationTable(line 2: d, m).

Prompt (one line each, at most 50 characters):

```text
Make a number from the odd digits of n,
taken from the last digit to the first.
12345 gives 531. If there are none, print 0.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 12345` → `531` [example]

Test 2: `n = 2468` → `0` [edge: no odd digits]

Test 3: `n = 7` → `7` [edge: one digit]

Test 4: `n = 1003` → `31`

Test 5: `n = 97531` → `13579`

Test 6: `n = 210` → `1`

Reference solution:

```java
int m = 0;
while (n > 0) {
    int d = n % 10;
    if (d % 2 == 1) {
        m = m * 10 + d;
    }
    n = n / 10;
}
System.out.println(m);
```

Mutants (line numbers count the solution's lines from 1):

- `even-digits`: line 4: `d % 2 == 1` → `d % 2 == 0`. Fails tests 1, 2, 3, 4, 5, 6. Why: "These are the even digits. An odd digit leaves 1 when divided by 2."
- `adds-digits`: line 5: `m * 10 + d` → `m + d`. Fails tests 1, 4, 5. Why: "The odd digits are added up into one sum. * 10 makes room on the right for the next digit."
- `drops-first`: line 7: delete `n = n / 10;`; and line 3: `int d = n % 10;` → `n = n / 10; int d = n % 10;`. Fails tests 1, 3, 4, 5. Why: "The last digit is skipped and a 0 is looked at. Take the digit before you drop it."
- `stops-at-one-digit`: line 2: `n > 0` → `n > 9`. Fails tests 1, 3, 4, 5. Why: "The first digit of n is never looked at. Peel until n is 0."

Hint 1: "Peel the digits of n from the right. When a digit is odd, put it on the right end of a new number."

Hint 2 (the worked example): "n is 12345. From the right: 5 is odd, so 0 x 10 + 5 = 5. 4 is even, skip it. 3 is odd: 5 x 10 + 3 = 53. 2 is even. 1 is odd: 53 x 10 + 1 = 531. Print 531."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `m * 10 + d` puts d on the right | p1, Trace, the Fix |
| peeling from the right gives the digits last to first | p2, Trace |
| an `if` on the peeled digit, `d % 2 == 1` | plain use (Day 52 p2 and Write) |
| peel until 0, the digit before the drop | plain use (Day 52 p3 and the Fix) |

---

### Day 54 · `java-s04-l04` · Palindrome numbers

- **Concept.** A palindrome reads the same both ways: 1221. Reverse it and compare with the number. Peeling turns the number into 0, so save a copy first and compare the reverse with the copy.
- **Length.** About 25 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **`%` and `/`.** Nothing new: `% 10`, `/ 10` and `* 10 + d` from Days 51 to 53. New is the copy that keeps the number.
- **Warm-up.** `java-s04-l03` item `p2` (Day 53: 905 reversed).

**Watch**

Watch 1 · `w1` · 1221: reverse, then compare with a saved copy (19 steps). Viz: digitPeel(n, result rev), iterationTable(line 4: n, rev).

```java
int n = 1221;
int copy = n;
int rev = 0;
while (n > 0) {
    rev = rev * 10 + n % 10;
    n = n / 10;
}
System.out.println(rev == copy);
```

Output:

```text
true
```

Notes:
- line 2, hit 1: "copy keeps 1221, because the loop is going to use up n."
- line 4, hit 5, event Condition: "n is 0 now. Only copy still holds 1221."
- line 8, hit 1: "rev is 1221 and copy is 1221: it reads the same both ways."

Watch 2 · `w2` · One change: 120 ends in a zero (16 steps). Viz: digitPeel(n, result rev), iterationTable(line 4: n, rev).

```java
int n = 120;
int copy = n;
int rev = 0;
while (n > 0) {
    rev = rev * 10 + n % 10;
    n = n / 10;
}
System.out.println(rev == copy);
```

Output:

```text
false
```

Notes:
- line 5, hit 3: "rev is 21: the zero went to the front and is not shown."
- line 8, hit 1: "21 is not 120. A number that ends in 0 is never a palindrome."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 16 steps. Viz: digitPeel(n, result rev), iterationTable(line 4: n, rev). Practises: the loop turns n into 0 and the copy keeps the number; comparing a reverse with the copy.

```java
int n = 482;
int copy = n;
int rev = 0;
while (n > 0) {
    rev = rev * 10 + n % 10;
    n = n / 10;
}
System.out.println(n + " " + (rev == copy));
```

Answer: `0 false`.

Wrong answer 1: `482 false`. Why: "The loop divided n down to 0. copy is the one that still holds 482." Replay line 4, hit 4, event Condition.

Wrong answer 2: `0 true`. Why: "rev is 284 and copy is 482. They differ, so rev == copy is false." Replay line 8, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`; 13 steps. Viz: digitPeel(n, result rev), iterationTable(line 4: n, rev). Practises: adding a number and its reverse.

```java
int n = 36;
int copy = n;
int rev = 0;
while (n > 0) {
    rev = rev * 10 + n % 10;
    n = n / 10;
}
System.out.println(copy + rev);
```

Answer: `99`.

Wrong answer 1: `63`. Why: "That would be n + rev, and n is 0 after the loop. copy kept 36: 36 + 63 = 99." Replay line 8, hit 1.

Wrong answer 2: `3663`. Why: "+ between two numbers adds them. It does not write them side by side." Replay line 8, hit 1.

**Trace table**

`t1` · "One row each time line 7 or line 12 runs. Write k, r and back right after it runs." Rows: each time line 7 or 12 runs (`lines`) (5 rows, 24 steps). Columns: `k`, `r`, `back`. Given: the first row. Viz: digitPeel(k), iterationTable(line 5: k, r), iterationTable(line 10: k, back).

```java
int n = 380;
int r = 0;
int back = 0;
int k = n;
while (k > 0) {
    r = r * 10 + k % 10;
    k = k / 10;
}
k = r;
while (k > 0) {
    back = back * 10 + k % 10;
    k = k / 10;
}
```

| k | r | back |
|---|---|---|
| `38` | `0` | `0` |
| `3` | `8` | `0` |
| `0` | `83` | `0` |
| `8` | `83` | `3` |
| `0` | `83` | `38` |

Column why: `k`: "k is a copy that gets peeled: first of n, then of r." `r`: "r is 380 reversed: 0, 8, 83. The zero is lost." `back`: "The second loop reverses r: 3, 38."

**Planted bug (Fix)**

Story: "This should print n, a space and n reversed: 1234 4321. The first number is wrong." Viz: digitPeel(n, result rev), iterationTable(line 2: n, rev).

Code given (inputs: n):

```java
int rev = 0;
while (n > 0) {
    rev = rev * 10 + n % 10;
    n = n / 10;
}
System.out.println(n + " " + rev);
```

Fixed: `int copy = n;` is added before line 1; line 6 becomes `System.out.println(copy + " " + rev);`. The fixed code:

```java
int copy = n;
int rev = 0;
while (n > 0) {
    rev = rev * 10 + n % 10;
    n = n / 10;
}
System.out.println(copy + " " + rev);
```

bugWhy: "After the loop n is 0. A copy saved before the loop keeps the number for the print."

Tests:
Fix test 1: `n = 1234`. Expected: `1234 4321`.
The planted bug prints `0 4321`.

Fix test 2: `n = 5` [edge: one digit]. Expected: `5 5`.
The planted bug prints `0 5`.

Fix test 3: `n = 100` [edge: zeros at the end]. Expected: `100 1`.
The planted bug prints `0 1`.

**From scratch** (`body`, input `int n`). Viz: digitPeel(k, result back), iterationTable(line 10: k, back).

Prompt (one line each, at most 50 characters):

```text
Add n and its reverse: 47 + 74 = 121.
Print the sum, a space, then true if the sum
reads the same both ways, false if not.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 47` → `121 true` [example]

Test 2: `n = 57` → `132 false`

Test 3: `n = 5` → `10 false` [edge: one digit]

Test 4: `n = 10` → `11 true` [edge: a zero at the end]

Test 5: `n = 89` → `187 false`

Test 6: `n = 1234` → `5555 true`

Reference solution:

```java
int k = n;
int rev = 0;
while (k > 0) {
    rev = rev * 10 + k % 10;
    k = k / 10;
}
int sum = n + rev;
k = sum;
int back = 0;
while (k > 0) {
    back = back * 10 + k % 10;
    k = k / 10;
}
System.out.println(sum + " " + (back == sum));
```

Mutants (line numbers count the solution's lines from 1):

- `adds-k`: line 7: `n + rev` → `k + rev`. Fails tests 1, 2, 3, 4, 5, 6. Why: "The sum is only the reverse. After the first loop k is 0; add the reverse to n, which was kept."
- `compares-k`: line 14: `back == sum` → `back == k`. Fails tests 1, 4, 6. Why: "Every sum is called not a palindrome. After the second loop k is 0; compare with the sum itself."
- `checks-n`: line 14: `(back == sum)` → `(rev == n)`. Fails tests 1, 3, 4, 6. Why: "The check is made on n, not on the sum. 5 reads the same both ways, but its sum, 10, does not."
- `drops-first`: line 5: delete `k = k / 10;`; and line 4: `rev = rev * 10 + k % 10;` → `k = k / 10; rev = rev * 10 + k % 10;`. Fails tests 1, 2, 3, 4, 5, 6. Why: "The reverse is wrong: a digit is dropped before it is used. Take the last digit first, then drop it."

Hint 1: "Reverse a copy of n and add it to n. Then reverse a copy of the sum and compare it with the sum."

Hint 2 (the worked example): "n is 47. Its digits from the right are 7 and 4, so the reverse is 74. 47 + 74 = 121. The digits of 121 from the right are 1, 2 and 1: the reverse is 121, the same as the sum. Print 121 true."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| peeling uses up the number, so peel a copy and keep the original | p1, the Fix |
| add a number and its reverse | p2 |
| a second loop that reverses a number the first one made | Trace |
| compare a reverse with the number it came from | p1 |
| reverse a number | plain use (Day 53) |

---

### Day 55 · `java-s04-l05` · Armstrong numbers

- **Concept.** An Armstrong number is the sum of its digits, each raised to the number of digits: 153 = 1 + 125 + 27. Count the digits first (on a copy), then peel again: for each digit an inner loop multiplies p, which starts at 1 again for every digit, and p is added to the sum.
- **Length.** About 25 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **`%` and `/`.** Nothing new: peeling twice, once to count and once to use the digits. New is the power inside the peeling loop.
- **Warm-up.** `java-s04-l04` item `p1` (Day 54: the loop turns n into 0; the copy keeps it).

**Watch**

Watch 1 · `w1` · 153: the power is the number of digits (67 steps). Viz: iterationTable(line 10: d, p, sum), counterGrid(10, 13), digitPeel(k, d).

```java
int n = 153;
int digits = 0;
int k = n;
while (k > 0) {
    digits++;
    k = k / 10;
}
int sum = 0;
k = n;
while (k > 0) {
    int d = k % 10;
    int p = 1;
    for (int i = 1; i <= digits; i++) {
        p = p * d;
    }
    sum = sum + p;
    k = k / 10;
}
System.out.println(sum + " " + (sum == n));
```

Output:

```text
153 true
```

Notes:
- line 9, hit 1: "digits is 3, so each digit is raised to the power 3. k = n starts the peeling again."
- line 12, hit 1: "p starts at 1 for every digit."
- line 16, hit 1: "3 x 3 x 3 = 27."
- line 19, hit 1: "27 + 125 + 1 = 153. The sum equals the number: 153 is an Armstrong number."

Watch 2 · `w2` · One change: 1634 has four digits, so the power is 4 (98 steps). Viz: iterationTable(line 10: d, p, sum), counterGrid(10, 13), digitPeel(k, d).

```java
int n = 1634;
int digits = 0;
int k = n;
while (k > 0) {
    digits++;
    k = k / 10;
}
int sum = 0;
k = n;
while (k > 0) {
    int d = k % 10;
    int p = 1;
    for (int i = 1; i <= digits; i++) {
        p = p * d;
    }
    sum = sum + p;
    k = k / 10;
}
System.out.println(sum + " " + (sum == n));
```

Output:

```text
1634 true
```

Notes:
- line 9, hit 1: "One change, n = 1634: digits is 4, so each digit gets the power 4, not 3."
- line 16, hit 1: "4 x 4 x 4 x 4 = 256."
- line 19, hit 1: "256 + 81 + 1296 + 1 = 1634. The power follows the number of digits."

**Predict**

`p1` · "What does sum hold at the end?" Asks the value of `sum` when the program ends; input `text`, review `w2`; 37 steps. Viz: iterationTable(line 3: d, p, sum), counterGrid(3, 6). Practises: a power by an inner loop, with p back to 1 for each digit.

```java
int n = 32;
int sum = 0;
while (n > 0) {
    int d = n % 10;
    int p = 1;
    for (int i = 1; i <= 3; i++) {
        p = p * d;
    }
    sum = sum + p;
    n = n / 10;
}
```

Answer: `35`.

Wrong answer 1: `5`. Why: "5 is 3 + 2. Each digit is cubed first: 2 x 2 x 2 = 8, 3 x 3 x 3 = 27." Replay line 9, hit 1.

Wrong answer 2: `15`. Why: "p multiplies by d three times: 2 x 2 x 2 = 8, not 2 x 3 = 6." Replay line 9, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 22 steps. Viz: digitPeel(k), iterationTable(line 4: k, digits). Practises: count the digits on a copy.

```java
int n = 90210;
int digits = 0;
int k = n;
while (k > 0) {
    digits++;
    k = k / 10;
}
System.out.println(n + " " + digits);
```

Answer: `90210 5`.

Wrong answer 1: `0 5`. Why: "The loop takes apart k, a copy. n still holds 90210." Replay line 8, hit 1.

Wrong answer 2: `90210 4`. Why: "The zeros are digits too: 9, 0, 2, 1, 0 is 5 digits." Replay line 4, hit 6, event Condition.

**Trace table**

`t1` · "One row each time line 5 runs. Write d and place right after it runs." Rows: each time line 5 runs (`line`) (4 rows, 25 steps). Columns: `d`, `place`. Given: the first row. Viz: digitPeel(n, d), iterationTable(line 3: d, place).

```java
int n = 4072;
int place = 4;
while (n > 0) {
    int d = n % 10;
    System.out.println(d + " is digit " + place);
    place--;
    n = n / 10;
}
```

| d | place |
|---|---|
| `2` | `4` |
| `7` | `3` |
| `0` | `2` |
| `4` | `1` |

Column why: `d`: "Peeling gives the digits from the right: 2, 7, 0, 4." `place`: "The last digit is digit 4 from the left; each peel moves one place to the left."

**Planted bug (Fix)**

Story: "This should add up the squares of the digits of n: 14 for 123 (1 + 4 + 9). It prints too much." Viz: iterationTable(line 3: d, p, sum), counterGrid(3, 5).

Code given (inputs: n):

```java
int sum = 0;
int p = 1;
while (n > 0) {
    int d = n % 10;
    for (int i = 1; i <= 2; i++) {
        p = p * d;
    }
    sum = sum + p;
    n = n / 10;
}
System.out.println(sum);
```

Fixed: line 2, `int p = 1;`, moves before line 5 (`for (int i = 1; i <= 2; i++) {`). The fixed code:

```java
int sum = 0;
while (n > 0) {
    int d = n % 10;
    int p = 1;
    for (int i = 1; i <= 2; i++) {
        p = p * d;
    }
    sum = sum + p;
    n = n / 10;
}
System.out.println(sum);
```

bugWhy: "p kept the power of the digit before, so each power grew on the last one. p goes back to 1 for each digit."

Tests:
Fix test 1: `n = 123`. Expected: `14`.
The planted bug prints `81`.

Fix test 2: `n = 7` [edge: one digit]. Expected: `49`.
The planted bug prints `49`. It passes this test.

Fix test 3: `n = 30` [edge: a zero]. Expected: `9`.
The planted bug prints `0`.

**From scratch** (`body`, input `int n`). Viz: iterationTable(line 9: d, place, p, sum), counterGrid(9, 12), digitPeel(n, d).

Prompt (one line each, at most 50 characters):

```text
Number the digits of n from the left: 1, 2 ...
Raise each digit to the power of its number
and print the sum: 135 gives 1 + 9 + 125.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 135` → `135` [example]

Test 2: `n = 7` → `7` [edge: one digit]

Test 3: `n = 10` → `1` [edge: a zero]

Test 4: `n = 89` → `89`

Test 5: `n = 2025` → `635`

Test 6: `n = 4321` → `22`

Reference solution:

```java
int digits = 0;
int k = n;
while (k > 0) {
    digits++;
    k = k / 10;
}
int sum = 0;
int place = digits;
while (n > 0) {
    int d = n % 10;
    int p = 1;
    for (int i = 1; i <= place; i++) {
        p = p * d;
    }
    sum = sum + p;
    place--;
    n = n / 10;
}
System.out.println(sum);
```

Mutants (line numbers count the solution's lines from 1):

- `place-from-right`: line 8: `int place = digits;` → `int place = 1;`; and line 16: `place--;` → `place++;`. Fails tests 1, 4, 5, 6. Why: "The last digit gets the power 1. The places count from the left, so the last digit gets the biggest power."
- `power-is-digits`: line 12: `i <= place` → `i <= digits`. Fails tests 1, 4, 5, 6. Why: "Every digit gets the same power, the number of digits. Each digit gets its own place as its power."
- `p-outside`: line 11: delete `int p = 1;`; and line 7: `int sum = 0;` → `int sum = 0; int p = 1;`. Fails tests 1, 3, 4, 5, 6. Why: "Each power is multiplied onto the one before. p goes back to 1 for every digit."
- `counts-on-n`: line 3: `k > 0` → `n > 0`; and line 5: `k = k / 10;` → `n = n / 10;`. Fails tests 1, 2, 3, 4, 5, 6. Why: "Nothing is added: counting the digits used up n. Count them on the copy k."

Hint 1: "Count the digits first, on a copy. Then peel from the right: the last digit's place is the number of digits, the one before it is one less, and so on."

Hint 2 (the worked example): "n is 135. It has 3 digits. From the right: 5 is digit 3, 5 x 5 x 5 = 125. 3 is digit 2, 3 x 3 = 9. 1 is digit 1, which gives 1. 125 + 9 + 1 = 135, so print 135."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| count the digits first, on a copy | p2 |
| the last digit has the place digits from the left, and each peel moves one place left | Trace |
| a power by an inner loop, `p` back to 1 for each digit | p1, the Fix |
| add the powers | p1 (and plain use of Day 52) |

---

### Day 56 · `java-s04-l06` · Factors and perfect numbers

- **Concept.** i is a factor of n when `n % i == 0`. Try every i from 1 to n. The factors below n itself (i < n) are added for a perfect number: 6 = 1 + 2 + 3 and 28 = 1 + 2 + 4 + 7 + 14.
- **Length.** About 25 minutes (the P4 review's Write has two loops): 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **`%` and `/`.** Nothing new: `n % i == 0` over every i (Days 18, 20, 32).
- **Warm-up.** `java-s02-l08` item `p1` (Day 20: counting the i where i % 2 == 0).

**Watch**

Watch 1 · `w1` · The factors of 28 added up: i goes up to n (97 steps). Viz: iterationTable(line 3: i, sum).

```java
int n = 28;
int sum = 0;
for (int i = 1; i <= n; i++) {
    if (n % i == 0) {
        sum = sum + i;
    }
}
System.out.println(sum + " " + (sum == n));
```

Output:

```text
56 false
```

Notes:
- line 4, hit 1: "28 % 1 is 0: 1 divides every number, so 1 is added."
- line 4, hit 5: "28 % 5 is 3, not 0: 5 is not a factor of 28, so it is not added."
- line 8, hit 1: "1 + 2 + 4 + 7 + 14 + 28 = 56, not 28: n itself was added too."

Watch 2 · `w2` · One change: i < n leaves out n itself (93 steps). Viz: iterationTable(line 3: i, sum).

```java
int n = 28;
int sum = 0;
for (int i = 1; i < n; i++) {
    if (n % i == 0) {
        sum = sum + i;
    }
}
System.out.println(sum + " " + (sum == n));
```

Output:

```text
28 true
```

Notes:
- line 3, hit last, event Condition: "i is 28, and 28 < 28 is false: n itself is not added."
- line 8, hit 1: "1 + 2 + 4 + 7 + 14 = 28. The sum equals n: 28 is a perfect number."

**Predict**

`p1` · "How many times does line 5 run?" Asks how many times line 5 runs; input `text`, review `w2`; 55 steps. Viz: iterationTable(line 3: i, sum). Practises: the factors below n, `i < n`.

```java
int n = 16;
int sum = 0;
for (int i = 1; i < n; i++) {
    if (n % i == 0) {
        sum = sum + i;
    }
}
```

Answer: `4`.

Wrong answer 1: `5`. Why: "16 itself is not tried: i < n stops at 15. The factors below 16 are 1, 2, 4 and 8." Replay line 3, hit 16, event Condition.

Wrong answer 2: `3`. Why: "1 is a factor too: 16 % 1 is 0." Replay line 5, hit 1.

`p2` · "What does sum hold at the end?" Asks the value of `sum` when the program ends; input `text`, review `w2`, `warmupOk: true`; 44 steps. Viz: iterationTable(line 3: i, sum). Practises: adding the factors below n.

```java
int n = 12;
int sum = 0;
for (int i = 1; i < n; i++) {
    if (n % i == 0) {
        sum = sum + i;
    }
}
```

Answer: `16`.

Wrong answer 1: `28`. Why: "28 adds 12 itself. The loop stops below 12: 1 + 2 + 3 + 4 + 6 = 16." Replay line 3, hit 12, event Condition.

Wrong answer 2: `5`. Why: "5 is how many factors there are below 12. sum adds the factors themselves." Replay line 5, hit 2.

**Trace table**

`t1` · "One row each time line 4 runs. Write i, r and count right after it runs." Rows: each time line 4 runs (`line`) (8 rows, 42 steps). Columns: `i`, `r`, `count`. Given: the first row. Viz: iterationTable(line 3: i, r, count).

```java
int n = 8;
int count = 0;
for (int i = 1; i <= n; i++) {
    int r = n % i;
    if (r == 0) {
        count++;
    }
}
```

| i | r | count |
|---|---|---|
| `1` | `0` | `0` |
| `2` | `0` | `1` |
| `3` | `2` | `2` |
| `4` | `0` | `2` |
| `5` | `3` | `3` |
| `6` | `2` | `3` |
| `7` | `1` | `3` |
| `8` | `0` | `3` |

Column why: `i`: "i tries every number from 1 to 8." `r`: "r is the remainder of 8 / i. 0 means i is a factor." `count`: "count goes up after the row where r is 0. It is still the old value at line 4."

**Planted bug (Fix)**

Story: "This should print how many factors n has: 6 for 12 (1, 2, 3, 4, 6 and 12). It counts one too few." Viz: iterationTable(line 2: i, count).

Code given (inputs: n):

```java
int count = 0;
for (int i = 1; i < n; i++) {
    if (n % i == 0) {
        count++;
    }
}
System.out.println(count);
```

Fixed: line 2: `for (int i = 1; i <= n; i++) {`.

bugWhy: "i < n stops before n, but n is a factor of itself. To count every factor, i goes up to n."

Tests:
Fix test 1: `n = 12`. Expected: `6`.
The planted bug prints `5`.

Fix test 2: `n = 1` [edge: one has one factor]. Expected: `1`.
The planted bug prints `0`.

Fix test 3: `n = 7` [edge: a prime]. Expected: `2`.
The planted bug prints `1`.

**From scratch** (`body`, inputs `int a`, `int b`). Viz: iterationTable(line 2: i, sumA), iterationTable(line 8: i, sumB). (Replaced by the P4 review: P4's Write, "perfect, abundant or deficient", was `p2`'s loop and Watch 2's `sum == n` with two more branches.)

Prompt (one line each, at most 50 characters):

```text
Add up the factors of a that are below a, and
the factors of b that are below b. Print both
sums, then true if each sum is the other
number: 284 220 true for a = 220, b = 284.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `a = 220, b = 284` → `284 220 true` [example]

Test 2: `a = 6, b = 6` → `6 6 true` [edge: a perfect number with itself]

Test 3: `a = 1, b = 1` → `0 0 false` [edge: no factor below 1]

Test 4: `a = 12, b = 16` → `16 15 false` [edge: one sum matches, the other does not]

Test 5: `a = 7, b = 8` → `1 7 false`

Test 6: `a = 284, b = 220` → `220 284 true`

Reference solution:

```java
int sumA = 0;
for (int i = 1; i < a; i++) {
    if (a % i == 0) {
        sumA = sumA + i;
    }
}
int sumB = 0;
for (int i = 1; i < b; i++) {
    if (b % i == 0) {
        sumB = sumB + i;
    }
}
System.out.println(sumA + " " + sumB + " " + (sumA == b && sumB == a));
```

Mutants (line numbers count the solution's lines from 1):

- `includes-a`: line 2: `i < a` → `i <= a`. Fails tests 1, 2, 3, 4, 5, 6. Why: "The first sum is too big: a itself was added. Only the factors below a count, so i stops before a."
- `counts`: line 4: `sumA = sumA + i` → `sumA = sumA + 1`. Fails tests 1, 2, 4, 6. Why: "The first number counts the factors of a. Add each factor itself."
- `one-way`: line 13: `(sumA == b && sumB == a)` → `(sumA == b)`. Fails test 4. Why: "12 and 16 are called a pair, but 16's factors add up to 15, not 12. Both sums must match: check sumB == a too."
- `factors-of-a`: line 9: `b % i == 0` → `a % i == 0`. Fails tests 1, 4, 5, 6. Why: "The second loop adds factors of a. It is the loop for b, so test b % i."

Hint 1: "Add the factors of a below a in one loop. Add those of b below b in a second loop, with its own sum. Then compare each sum with the other number."

Hint 2 (the worked example): "a is 220 and b is 284. The factors of 220 below 220 add up to 1 + 2 + 4 + 5 + 10 + 11 + 20 + 22 + 44 + 55 + 110 = 284, which is b. Those of 284 add up to 1 + 2 + 4 + 71 + 142 = 220, which is a. Print 284 220 true."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| try every i with `n % i == 0` | Trace, the Fix |
| only the factors below n: `i < n`; 1 is a factor | p1, p2, Trace (r is 0 at i = 1) |
| add the factors, not count them | p2 |
| a second loop, on another number, with its own total | plain use (Day 54: the Trace and the Write reverse a second number in a second loop; Day 55's Write counts, then peels) |
| two checks at once with `&&`, printed as true or false | plain use (Day 7's `&&`; Day 54 `p1` prints `(rev == copy)`) |

---

### Day 57 · `java-s04-l07` · Is it prime?

- **Concept.** n is prime when no d from 2 up divides it. Stop at the first d that does. Factors come in pairs, d and `n / d`, and the smaller one is never above the square root, so test only while `d * d <= n`.
- **Length.** About 20 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **`%` and `/`.** New: `n / d` as the partner of a factor, and `d * d <= n` as the limit. Known: `n % d == 0` (Days 18, 32).
- **Warm-up.** `java-s04-l06` item `p2` (Day 56: the factors of 12 below 12, added).

**Watch**

Watch 1 · `w1` · The factors of 36 come in pairs (28 steps). Viz: iterationTable(line 2: d), charGrid.

```java
int n = 36;
for (int d = 1; d * d <= n; d++) {
    if (n % d == 0) {
        System.out.println(d + " x " + n / d);
    }
}
```

Output:

```text
1 x 36
2 x 18
3 x 12
4 x 9
6 x 6
```

Notes:
- line 4, hit 2: "36 / 2 = 18: the other factor of the pair."
- line 4, hit 5: "6 x 6: the two factors of the pair meet at 6."
- line 2, hit 7, event Condition: "d is 7: 7 x 7 = 49 is above 36. Every pair has been found."

Watch 2 · `w2` · Is 97 prime? d only goes up to 9 (31 steps). Viz: iterationTable(line 3: d, prime).

```java
int n = 97;
boolean prime = true;
for (int d = 2; d * d <= n; d++) {
    if (n % d == 0) {
        prime = false;
        break;
    }
}
System.out.println(prime);
```

Output:

```text
true
```

Notes:
- line 3, hit 9, event Condition: "d is 10: 10 x 10 = 100 is above 97. A pair for 97 would need a factor of 9 or less."
- line 9, hit 1: "8 tests instead of 95: no d divides 97, so 97 is prime."

Watch 3 · `w3` · One change: 91 is 7 x 13 (25 steps). Viz: iterationTable(line 3: d, prime).

```java
int n = 91;
boolean prime = true;
for (int d = 2; d * d <= n; d++) {
    if (n % d == 0) {
        prime = false;
        break;
    }
}
System.out.println(prime);
```

Output:

```text
false
```

Notes:
- line 6, hit 1: "91 % 7 is 0: 7 is a factor, so 91 is not prime. break ends the search."
- line 9, hit 1: "The other factor, 91 / 7 = 13, is above the square root and never needed a test."

**Predict**

`p1` · "How many times does line 4 run?" Asks how many times line 4 runs; input `text`, review `w2`; 24 steps. Viz: iterationTable(line 3: d, prime). Practises: the square-root limit `d * d <= n`.

```java
int n = 53;
boolean prime = true;
for (int d = 2; d * d <= n; d++) {
    if (n % d == 0) {
        prime = false;
        break;
    }
}
```

Answer: `6`.

Wrong answer 1: `51`. Why: "d * d <= n stops the loop at 7, since 8 x 8 = 64 is above 53. d < n would try 51 numbers." Replay line 3, hit 7, event Condition.

Wrong answer 2: `7`. Why: "d starts at 2: 2, 3, 4, 5, 6 and 7 are 6 numbers." Replay line 4, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 11 steps. Viz: iterationTable(line 2: d). Practises: stop at the first factor; its partner is `n / d`.

```java
int n = 45;
for (int d = 2; d * d <= n; d++) {
    if (n % d == 0) {
        System.out.println(d + " x " + n / d);
        break;
    }
}
```

Answer: `3 x 15`.

Wrong answer 1: `5 x 9`. Why: "The loop goes up from 2 and stops at the first factor: 45 % 3 is 0." Replay line 4, hit 1.

Wrong answer 2: `3 x 3`. Why: "The second number is n / d: 45 / 3 = 15." Replay line 4, hit 1.

`p3` · "What does this print?" Asks the output; input `text`, review `w2`; 7 steps. Viz: iterationTable(line 3: d, prime). Practises: when no d is tried, the start value stays.

```java
int n = 2;
boolean prime = true;
for (int d = 2; d * d <= n; d++) {
    if (n % d == 0) {
        prime = false;
    }
}
System.out.println(prime);
```

Answer: `true`.

Wrong answer 1: `false`. Why: "d starts at 2, and 2 x 2 = 4 is above 2, so the loop never runs. prime stays true." Replay line 3, hit 1, event Condition.

**Trace table**

`t1` · "One row each time line 4 runs. Write d and other right after it runs." Rows: each time line 4 runs (`line`) (5 rows, 45 steps). Columns: `d`, `other`. Given: the first row. Viz: iterationTable(line 2: d), charGrid.

```java
int n = 100;
for (int d = 1; d * d <= n; d++) {
    if (n % d == 0) {
        int other = n / d;
        System.out.println(d + " x " + other);
    }
}
```

| d | other |
|---|---|
| `1` | `100` |
| `2` | `50` |
| `4` | `25` |
| `5` | `20` |
| `10` | `10` |

Column why: `d`: "d goes up while d x d is at most 100, so it stops after 10. 3 does not divide 100." `other`: "other is n / d, the partner: 100 / 4 = 25."

**Planted bug (Fix)**

Story: "This should print true if n is prime and false if not. It says 25 is prime." Viz: iterationTable(line 2: d, prime).

Code given (inputs: n):

```java
boolean prime = true;
for (int d = 2; d * d < n; d++) {
    if (n % d == 0) {
        prime = false;
        break;
    }
}
System.out.println(prime);
```

Fixed: line 2: `for (int d = 2; d * d <= n; d++) {`.

bugWhy: "d * d < n never tries the d where d * d is exactly n, so 25 = 5 x 5 slipped through. Test while d * d <= n."

Tests:
Fix test 1: `n = 25`. Expected: `false`.
The planted bug prints `true`.

Fix test 2: `n = 23`. Expected: `true`.
The planted bug prints `true`. It passes this test.

Fix test 3: `n = 49` [edge: a prime times itself]. Expected: `false`.
The planted bug prints `true`.

**From scratch** (`body`, input `int n`). Viz: iterationTable(line 2: d, found).

Prompt (one line each, at most 50 characters):

```text
n is 2 or more. If n is prime, print prime.
If not, print its smallest factor above 1
and the factor that goes with it: 7 x 13.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 91` → `7 x 13` [example]

Test 2: `n = 97` → `prime`

Test 3: `n = 2` → `prime` [edge: the smallest prime]

Test 4: `n = 49` → `7 x 7` [edge: a prime times itself]

Test 5: `n = 4` → `2 x 2`

Test 6: `n = 221` → `13 x 17`

Test 7: `n = 1000` → `2 x 500`

Reference solution:

```java
int found = 0;
for (int d = 2; d * d <= n; d++) {
    if (n % d == 0) {
        found = d;
        break;
    }
}
if (found == 0) {
    System.out.println("prime");
} else {
    System.out.println(found + " x " + n / found);
}
```

Mutants (line numbers count the solution's lines from 1):

- `below-square`: line 2: `d * d <= n` → `d * d < n`. Fails tests 4, 5. Why: "49 is called prime. 7 x 7 = 49, so d must also be tried when d x d is exactly n."
- `no-break`: line 5: delete `break;`. Fails test 7. Why: "The pair shown is not the smallest one. Stop at the first factor found."
- `partner-remainder`: line 11: `n / found` → `n % found`. Fails tests 1, 4, 5, 6, 7. Why: "The second number is the remainder, 0. The other factor is n divided by the first."
- `starts-at-1`: line 2: `int d = 2` → `int d = 1`. Fails tests 1, 2, 3, 4, 5, 6, 7. Why: "Every number shows 1 x n. 1 divides every number, so the search starts at 2."

Hint 1: "Try d = 2, 3, 4 and so on while d x d is not above n. The first d that divides n gives the pair. If none does, n is prime."

Hint 2 (the worked example): "n is 91. 91 % 2 is 1, 91 % 3 is 1, 91 % 4 is 3, 91 % 5 is 1, 91 % 6 is 1. 91 % 7 is 0, so 7 is the smallest factor. 91 / 7 = 13: print 7 x 13."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| test only while `d * d <= n`, with `<=` for a square | p1, the Fix |
| stop at the first factor | p2 (and plain use of Days 18 and 32) |
| the partner of d is `n / d` | p2, Trace |
| when no d divides n, the start value stays: prime | p3 |

---

### Day 58 · `java-s04-l08` · Primes in a range

- **Concept.** Put the prime test inside a loop over the candidates c. Each c starts with its own `prime = true`. Count the primes as they are found, and stop the outer loop when the count is reached.
- **Length.** About 25 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **`%` and `/`.** Nothing new: `c % d == 0` up to `d * d <= c` (Day 57), now for many c.
- **Warm-up.** `java-s04-l07` item `p2` (Day 57: the first factor of 45 and its partner).

**Watch**

Watch 1 · `w1` · Primes from 20 to 30: the test inside a loop (136 steps). Viz: counterGrid(1, 3), iterationTable(line 1: c, prime), charGrid.

```java
for (int c = 20; c <= 30; c++) {
    boolean prime = true;
    for (int d = 2; d * d <= c; d++) {
        if (c % d == 0) {
            prime = false;
            break;
        }
    }
    if (prime) {
        System.out.print(c + " ");
    }
}
System.out.println();
```

Output:

```text
23 29
```

Notes:
- line 2, hit 1: "Each c starts with prime true. Only a factor makes it false."
- line 5, hit 5: "c is 25: only d = 5 finds a factor, since 5 x 5 = 25."
- line 10, hit 2: "29 is prime: no d from 2 to 5 divides it."

Watch 2 · `w2` · One change: prime is set once, before the loop (124 steps). Viz: counterGrid(2, 3), iterationTable(line 2: c, prime), charGrid.

```java
boolean prime = true;
for (int c = 20; c <= 30; c++) {
    for (int d = 2; d * d <= c; d++) {
        if (c % d == 0) {
            prime = false;
            break;
        }
    }
    if (prime) {
        System.out.print(c + " ");
    }
}
System.out.println();
```

Output: an empty line.

Notes:
- line 5, hit 1: "20 % 2 is 0, so prime becomes false."
- line 9, hit 4: "c is 23, a prime, but prime is still false from 20. Nothing makes it true again."
- line 13, hit 1: "Nothing was printed. Each c needs its own prime = true."

**Predict**

`p1` · "What does count hold at the end?" Asks the value of `count` when the program ends; input `text`, review `w1`; 151 steps. Viz: counterGrid(2, 4), iterationTable(line 2: c, prime, count). Practises: counting the primes of a range.

```java
int count = 0;
for (int c = 50; c <= 60; c++) {
    boolean prime = true;
    for (int d = 2; d * d <= c; d++) {
        if (c % d == 0) {
            prime = false;
            break;
        }
    }
    if (prime) {
        count++;
    }
}
```

Answer: `2`.

Wrong answer 1: `3`. Why: "57 is not prime: 57 = 3 x 19, so d = 3 finds a factor." Replay line 6, hit 7.

Wrong answer 2: `11`. Why: "count only goes up when prime is still true: for 53 and 59." Replay line 11, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 24 steps. Viz: iterationTable(line 3: c, count). Practises: a loop that stops when a count is reached; c goes up before it is tested.

```java
int count = 0;
int c = 10;
while (count < 3) {
    c++;
    if (c % 2 == 1) {
        count++;
    }
}
System.out.println(c);
```

Answer: `15`.

Wrong answer 1: `13`. Why: "The loop goes on until count is 3: 11, 13, and then 15 is the third odd number." Replay line 6, hit 3.

Wrong answer 2: `16`. Why: "The loop stops as soon as count reaches 3, right after 15 is counted." Replay line 9, hit 1.

**Trace table**

`t1` · "One row each time line 10 runs. Write c, prime and count right after it runs." Rows: each time line 10 runs (`line`) (8 rows, 95 steps). Columns: `c`, `prime`, `count`. Given: the first row. Viz: counterGrid(2, 4), iterationTable(line 2: c, prime, count).

```java
int count = 0;
for (int c = 10; c <= 17; c++) {
    boolean prime = true;
    for (int d = 2; d * d <= c; d++) {
        if (c % d == 0) {
            prime = false;
            break;
        }
    }
    if (prime) {
        count++;
    }
}
```

| c | prime | count |
|---|---|---|
| `10` | `false` | `0` |
| `11` | `true` | `0` |
| `12` | `false` | `1` |
| `13` | `true` | `1` |
| `14` | `false` | `2` |
| `15` | `false` | `2` |
| `16` | `false` | `2` |
| `17` | `true` | `2` |

Column why: `c`: "c tries every number from 10 to 17." `prime`: "prime starts true for each c and turns false at its first factor." `count`: "count goes up after a row where prime is true. At line 10 it is still the old count."

**Planted bug (Fix)**

Story: "This should print the first prime above n: 11 for 7. For 7 it prints 7." Viz: counterGrid(2, 4), iterationTable(line 2: c, prime).

Code given (inputs: n):

```java
int c = n;
while (true) {
    boolean prime = true;
    for (int d = 2; d * d <= c; d++) {
        if (c % d == 0) {
            prime = false;
            break;
        }
    }
    if (prime) {
        break;
    }
    c++;
}
System.out.println(c);
```

Fixed: line 1: `int c = n + 1;`.

bugWhy: "The search started at n itself, so a prime n was found at once. Above n means starting at n + 1."

Tests:
Fix test 1: `n = 7`. Expected: `11`.
The planted bug prints `7`.

Fix test 2: `n = 8`. Expected: `11`.
The planted bug prints `11`. It passes this test.

Fix test 3: `n = 1` [edge: below the first prime]. Expected: `2`.
The planted bug prints `1`.

**From scratch** (`body`, input `int n`). Viz: counterGrid(3, 6), iterationTable(line 3: c, prime, count).

Prompt (one line each, at most 50 characters):

```text
n is 1 or more. The primes are 2, 3, 5, 7,
11 and so on. Print the n-th prime:
for n = 5 print 11.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 5` → `11` [example]

Test 2: `n = 1` → `2` [edge: the first prime]

Test 3: `n = 2` → `3` [edge: right after 2]

Test 4: `n = 4` → `7`

Test 5: `n = 10` → `29`

Test 6: `n = 25` → `97`

Reference solution:

```java
int count = 0;
int c = 1;
while (count < n) {
    c++;
    boolean prime = true;
    for (int d = 2; d * d <= c; d++) {
        if (c % d == 0) {
            prime = false;
            break;
        }
    }
    if (prime) {
        count++;
    }
}
System.out.println(c);
```

Mutants (line numbers count the solution's lines from 1):

- `starts-at-2`: line 2: `int c = 1;` → `int c = 2;`. Fails tests 1, 2, 3, 4, 5, 6. Why: "2 is skipped: c goes up before it is tested, so the search must start one below 2."
- `square-boundary`: line 6: `d * d <= c` → `d * d < c`. Fails tests 1, 4, 5, 6. Why: "Squares like 4 and 9 are counted as primes. d must also be tried when d x d is exactly c."
- `counts-composites`: line 12: `if (prime) {` → `if (!prime) {`. Fails tests 1, 2, 3, 4, 5, 6. Why: "This finds the numbers that are not prime. Count c only when prime is still true."
- `prints-count`: line 16: `System.out.println(c);` → `System.out.println(count);`. Fails tests 1, 2, 3, 4, 5, 6. Why: "This prints how many primes were found, which is n. Print the last number found, c."

Hint 1: "Go up from 2, test each number for being prime, and count the primes. Stop when the count reaches n."

Hint 2 (the worked example): "n is 5. 2 is prime: count 1. 3: count 2. 4 = 2 x 2 is not. 5: count 3. 6 is not. 7: count 4. 8, 9 and 10 are not. 11: count 5, which is n, so stop and print 11."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the prime test inside a loop, a fresh `prime = true` for each number | Trace, the Fix (and w2) |
| count the primes found | p1, Trace |
| stop when the count reaches n; c goes up before it is tested | p2 |
| the test up to `d * d <= c` | plain use (Day 57) |

---

### Day 59 · `java-s04-l09` · Factorial

- **Concept.** n! = 1 x 2 x ... x n. A running product gets each factorial from the one before: i! = (i - 1)! x i. It grows fast: 13! is past the int range, 20! is the last that fits in a long, and 21! wraps around.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **`%` and `/`.** No `%` or `/`: a running product.
- **Warm-up.** `java-s01-l05` item `p2` (Day 5: an int product that wraps before it is stored in a long).

**Watch**

Watch 1 · `w1` · 1! to 6!: each one from the one before (29 steps). Viz: iterationTable(line 2: i, f), charGrid.

```java
long f = 1;
for (int i = 1; i <= 6; i++) {
    f = f * i;
    System.out.println(i + "! = " + f);
}
```

Output:

```text
1! = 1
2! = 2
3! = 6
4! = 24
5! = 120
6! = 720
```

Notes:
- line 3, hit 3: "3! = 2! x 3 = 2 x 3 = 6. f keeps the product so far."
- line 4, hit 6: "6! = 720. Each factorial is the one before times i."

Watch 2 · `w2` · Where long runs out: 21! (99 steps). Viz: iterationTable(line 2: i, f), charGrid.

```java
long f = 1;
for (int i = 1; i <= 21; i++) {
    f = f * i;
    if (i >= 12) {
        System.out.println(i + "! = " + f);
    }
}
```

Output:

```text
12! = 479001600
13! = 6227020800
14! = 87178291200
15! = 1307674368000
16! = 20922789888000
17! = 355687428096000
18! = 6402373705728000
19! = 121645100408832000
20! = 2432902008176640000
21! = -4249290049419214848
```

Notes:
- line 5, hit 2: "13! = 6227020800 is too big for an int, but a long holds it."
- line 5, hit 9: "20! is about 2.4 billion billion. The largest long is about 9.2 billion billion: it fits."
- line 5, hit 10: "21! is 21 times more, past the largest long, so it wraps around to a negative number."

Watch 3 · `w3` · One change: an int instead of a long (99 steps). Viz: iterationTable(line 2: i, f), charGrid.

```java
int f = 1;
for (int i = 1; i <= 21; i++) {
    f = f * i;
    if (i >= 12) {
        System.out.println(i + "! = " + f);
    }
}
```

Output:

```text
12! = 479001600
13! = 1932053504
14! = 1278945280
15! = 2004310016
16! = 2004189184
17! = -288522240
18! = -898433024
19! = 109641728
20! = -2102132736
21! = -1195114496
```

Notes:
- line 5, hit 1: "12! = 479001600 still fits in an int."
- line 5, hit 2: "13! is 6227020800, past the largest int. It wraps around to a wrong number, and this one is not negative."
- line 5, hit 10: "Every line from 13! on is wrong, some positive, some negative. With a long, every line up to 20! was right."

**Predict**

`p1` · "The loop works out 1 x 2 x ... x 20 in a long. What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 66 steps. Viz: iterationTable(line 2: i, f). Practises: a long holds the factorials up to 20!.

```java
long f = 1;
for (int i = 1; i <= 20; i++) {
    f = f * i;
}
System.out.println(f > 0);
```

Answer: `true`.

Wrong answer 1: `false`. Why: "20! is 2432902008176640000, below the largest long. 21! is the first that does not fit." Replay line 3, hit 20.

`p2` · "The total is added first. What does sum hold at the end?" Asks the value of `sum` when the program ends; input `text`, review `w1`; 22 steps. Viz: iterationTable(line 3: i, f, sum). Practises: multiply first, then add: the order of the two updates.

```java
long f = 1;
long sum = 0;
for (int i = 1; i <= 4; i++) {
    sum = sum + f;
    f = f * i;
}
```

Answer: `10`.

Wrong answer 1: `33`. Why: "sum adds f before f is multiplied by i, so it adds 1, 1, 2 and 6: 0! to 3!." Replay line 4, hit 4.

Wrong answer 2: `24`. Why: "24 is the last f. sum adds each f on the way: 1 + 1 + 2 + 6." Replay line 4, hit 4.

**Trace table**

`t1` · "One row each time line 5 runs. Write i, p and sum right after it runs." Rows: each time line 5 runs (`line`) (4 rows, 22 steps). Columns: `i`, `p`, `sum`. Given: the first row. Viz: iterationTable(line 3: i, p, sum).

```java
long p = 1;
long sum = 0;
for (int i = 1; i <= 4; i++) {
    p = p * 3;
    sum = sum + p;
}
```

| i | p | sum |
|---|---|---|
| `1` | `3` | `3` |
| `2` | `9` | `12` |
| `3` | `27` | `39` |
| `4` | `81` | `120` |

Column why: `i`: "One row per round: 1 to 4." `p`: "p is multiplied by 3 each round: 3, 9, 27, 81." `sum`: "sum adds the new p each round: 3, 3 + 9 = 12, and so on."

**Planted bug (Fix)**

Story: "This should print 1!, 2! and so on up to n!, one per line: 1, 2, 6, 24 for 4. It prints 1, 2, 3, 4." Viz: iterationTable(line 1: i, f), charGrid.

Code given (inputs: n):

```java
for (int i = 1; i <= n; i++) {
    long f = 1;
    f = f * i;
    System.out.println(f);
}
```

Fixed: line 2, `long f = 1;`, moves before line 1 (`for (int i = 1; i <= n; i++) {`). The fixed code:

```java
long f = 1;
for (int i = 1; i <= n; i++) {
    f = f * i;
    System.out.println(f);
}
```

bugWhy: "f was set back to 1 every round, so it only held i. Set it to 1 once, before the loop, and it keeps the product."

Tests:
Fix test 1: `n = 4`. Expected:

```text
1
2
6
24
```

The planted bug prints:

```text
1
2
3
4
```

Fix test 2: `n = 1` [edge: one line]. Expected: `1`.
The planted bug prints `1`. It passes this test.

Fix test 3: `n = 6`. Expected:

```text
1
2
6
24
120
720
```

The planted bug prints:

```text
1
2
3
4
5
6
```

**From scratch** (`body`, input `int n`). Viz: iterationTable(line 3: i, f, sum).

Prompt (one line each, at most 50 characters):

```text
n is 1 or more. n! is 1 x 2 x ... x n.
Print 1! + 2! + ... + n!. Use a long.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 4` → `33` [example]

Test 2: `n = 1` → `1` [edge: one term]

Test 3: `n = 2` → `3`

Test 4: `n = 13` → `6749977113` [edge: 13! is past the int range]

Test 5: `n = 20` → `2561327494111820313` [edge: 20! is the last to fit a long]

Test 6: `n = 10` → `4037913`

Reference solution:

```java
long f = 1;
long sum = 0;
for (int i = 1; i <= n; i++) {
    f = f * i;
    sum = sum + f;
}
System.out.println(sum);
```

Mutants (line numbers count the solution's lines from 1):

- `int-product`: line 1: `long f = 1;` → `int f = 1;`. Fails tests 4, 5. Why: "From 13 on the total is wrong: 13! does not fit in an int and wraps around. The product needs a long."
- `adds-before`: line 5: delete `sum = sum + f;`; and line 4: `f = f * i;` → `sum = sum + f; f = f * i;`. Fails tests 1, 3, 4, 5, 6. Why: "Each term is one factorial behind: 0!, 1!, 2! ... Multiply by i first, then add."
- `product-from-0`: line 1: `long f = 1;` → `long f = 0;`. Fails tests 1, 2, 3, 4, 5, 6. Why: "Every term is 0: 0 times anything stays 0. A product starts at 1."
- `prints-f`: line 7: `System.out.println(sum);` → `System.out.println(f);`. Fails tests 1, 3, 4, 5, 6. Why: "This prints n! alone. The answer is the total of all the factorials."

Hint 1: "Keep a running product: each round multiply it by i to get i!, then add it to the total."

Hint 2 (the worked example): "n is 4. 1! = 1, total 1. 2! = 1 x 2 = 2, total 3. 3! = 2 x 3 = 6, total 9. 4! = 6 x 4 = 24, total 33. Print 33."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| i! from the one before: the product kept across rounds | the Fix (and plain use of Day 22) |
| add the new product to a total, after multiplying | Trace, p2 |
| a long holds the total up to 20! | p1 (and plain use of Days 5 and 22) |

---

### Day 60 · `java-s04-l10` · Fibonacci

- **Concept.** Each Fibonacci number is the sum of the two before it: 0, 1, 1, 2, 3, 5, 8. Two variables move forward together: `next = a + b`, then `a = b`, then `b = next`. The loop can stop on a count or on a value.
- **Length.** About 20 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **`%` and `/`.** Known: `a % 2` for even and odd (Days 20, 52), on numbers made by the loop.
- **Warm-up.** `java-s02-l09` item `p2` (Day 21: a = a + b, then b = a + b).

**Watch**

Watch 1 · `w1` · The first 10 numbers: a and b move on together (67 steps). Viz: iterationTable(line 3: a, b, next), charGrid.

```java
int a = 0;
int b = 1;
for (int i = 1; i <= 10; i++) {
    System.out.print(a + " ");
    int next = a + b;
    a = b;
    b = next;
}
System.out.println();
```

Output:

```text
0 1 1 2 3 5 8 13 21 34
```

Notes:
- line 5, hit 1: "next is 0 + 1 = 1: the sum of the two newest numbers."
- line 7, hit 1: "The pair moves one place on: a takes b's value, b takes next."
- line 4, hit 6: "5 = 2 + 3: each number is the sum of the two before it."

Watch 2 · `w2` · One change: stop on a value, not a count (56 steps). Viz: iterationTable(line 3: a, b, next), charGrid.

```java
int a = 0;
int b = 1;
while (a <= 50) {
    System.out.print(a + " ");
    int next = a + b;
    a = b;
    b = next;
}
System.out.println();
```

Output:

```text
0 1 1 2 3 5 8 13 21 34
```

Notes:
- line 3, hit last, event Condition: "a is 55, above 50, so the loop ends. 34 was the last number up to 50."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 27 steps. Viz: iterationTable(line 3: a, b, next). Practises: the pair moving on, round by round.

```java
int a = 0;
int b = 1;
for (int i = 1; i <= 4; i++) {
    int next = a + b;
    a = b;
    b = next;
}
System.out.println(a + " " + b);
```

Answer: `3 5`.

Wrong answer 1: `5 8`. Why: "The loop runs 4 times: (1, 1), (1, 2), (2, 3), (3, 5). A fifth round would give 5 8." Replay line 6, hit 4.

Wrong answer 2: `2 3`. Why: "The fourth round moves the pair on once more: a takes 3 and b takes 2 + 3 = 5." Replay line 6, hit 4.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 48 steps. Viz: iterationTable(line 3: a, b), charGrid. Practises: `a % 2` on the number the pair has reached.

```java
int a = 0;
int b = 1;
for (int i = 1; i <= 7; i++) {
    System.out.print(a % 2);
    int next = a + b;
    a = b;
    b = next;
}
```

Answer: `0110110`.

Wrong answer 1: `0101010`. Why: "The numbers are 0, 1, 1, 2, 3, 5, 8: every third one is even, not every second." Replay line 4, hit 4.

Wrong answer 2: `1001001`. Why: "a % 2 is 0 for an even number: 0, 2 and 8 print 0." Replay line 4, hit 1.

**Trace table**

`t1` · "Start with 2 and 1. One row each time line 6 runs. Write a, b and next right after it runs." Rows: each time line 6 runs (`line`) (5 rows, 31 steps). Columns: `a`, `b`, `next`. Given: the first row. Viz: iterationTable(line 3: a, b, next).

```java
int a = 2;
int b = 1;
for (int i = 1; i <= 5; i++) {
    int next = a + b;
    a = b;
    b = next;
}
```

| a | b | next |
|---|---|---|
| `1` | `3` | `3` |
| `3` | `4` | `4` |
| `4` | `7` | `7` |
| `7` | `11` | `11` |
| `11` | `18` | `18` |

Column why: `a`: "a takes the old b: the pair moves one place on." `b`: "b takes next, the sum of the two before." `next`: "next is a + b before they move: 2 + 1 = 3."

**Planted bug (Fix)**

Story: "This should print the Fibonacci numbers that are n or less, on one line: 0 1 1 2 3 5 8 for 8. It stops too early." Viz: iterationTable(line 3: a, b, next), charGrid.

Code given (inputs: n):

```java
int a = 0;
int b = 1;
while (a < n) {
    System.out.print(a + " ");
    int next = a + b;
    a = b;
    b = next;
}
System.out.println();
```

Fixed: line 3: `while (a <= n) {`.

bugWhy: "a < n leaves out a number equal to n, like 8. n or less is a <= n."

Tests:
Fix test 1: `n = 8`. Expected: `0 1 1 2 3 5 8`.
The planted bug prints `0 1 1 2 3 5`.

Fix test 2: `n = 10`. Expected: `0 1 1 2 3 5 8`.
The planted bug prints `0 1 1 2 3 5 8`. It passes this test.

Fix test 3: `n = 1` [edge: n is 1]. Expected: `0 1 1`.
The planted bug prints `0`.

**From scratch** (`body`, input `int n`). Viz: iterationTable(line 4: a, b, sum).

Prompt (one line each, at most 50 characters):

```text
The Fibonacci numbers are 0, 1, 1, 2, 3, 5, 8,
13 ... Add up the even ones that are n or
less, and print the sum.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `n = 10` → `10` [example]

Test 2: `n = 1` → `0` [edge: no even number but 0]

Test 3: `n = 8` → `10` [edge: n is a Fibonacci number]

Test 4: `n = 33` → `10`

Test 5: `n = 34` → `44`

Test 6: `n = 4000000` → `4613732`

Reference solution:

```java
int a = 0;
int b = 1;
int sum = 0;
while (a <= n) {
    if (a % 2 == 0) {
        sum = sum + a;
    }
    int next = a + b;
    a = b;
    b = next;
}
System.out.println(sum);
```

Mutants (line numbers count the solution's lines from 1):

- `below-n`: line 4: `a <= n` → `a < n`. Fails tests 3, 5. Why: "A Fibonacci number equal to n is left out, like 8 for n = 8. n or less means a <= n."
- `adds-odd`: line 5: `a % 2 == 0` → `a % 2 == 1`. Fails tests 2, 4. Why: "These are the odd numbers. An even number leaves 0 when divided by 2."
- `doubles`: line 10: `b = next;` → `b = a + b;`. Fails tests 1, 3, 4, 5, 6. Why: "The numbers double: a has already moved on when b is worked out. Use next, saved before a changed."
- `counts`: line 6: `sum = sum + a` → `sum = sum + 1`. Fails tests 1, 2, 3, 4, 5, 6. Why: "This counts the even numbers. Add each even number itself."

Hint 1: "Make the Fibonacci numbers with two variables while they are n or less, and add the even ones."

Hint 2 (the worked example): "n is 10. The numbers up to 10 are 0, 1, 1, 2, 3, 5 and 8. 13 is above 10, so stop there. The even ones are 0, 2 and 8, and 0 + 2 + 8 = 10. Print 10."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the pair moves on: `next = a + b`, `a = b`, `b = next` | p1, Trace |
| stop when a is above n, and keep a number equal to n | the Fix |
| `a % 2` on the number the pair has reached | p2 |
| add only some of the numbers | plain use (Days 20, 52) |

---

### Day 61 · `java-s04-l11` · GCD and LCM

- **Concept.** Euclid's method: the largest number that divides a and b (the gcd) also divides `a % b`. So replace the pair (a, b) by (b, a % b) until b is 0; then a is the gcd. Work on copies to keep a and b. The smallest number both divide (the lcm) is `a / gcd * b`.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **`%` and `/`.** New: `a % b` of two variables in Euclid's method, and `a / gcd`. Known: `%` and `/` of a number by a fixed one.
- **Warm-up.** `java-s02-l09` item `p1` (Day 21: swapping a and b with a third variable).

**Watch**

Watch 1 · `w1` · The gcd of 48 and 18, by remainders (18 steps). Viz: iterationTable(line 3: a, b, r).

```java
int a = 48;
int b = 18;
while (b != 0) {
    int r = a % b;
    a = b;
    b = r;
}
System.out.println(a);
```

Output:

```text
6
```

Notes:
- line 4, hit 1: "48 % 18 is 12. Any number that divides 48 and 18 also divides 12."
- line 6, hit 1: "The pair moves on: (48, 18) becomes (18, 12)."
- line 4, hit 3: "12 % 6 is 0: 6 divides 12 exactly."
- line 8, hit 1: "b is 0, so a is the gcd: 6, the largest number that divides both 48 and 18."

Watch 2 · `w2` · One change: the smaller number first (22 steps). Viz: iterationTable(line 3: a, b, r).

```java
int a = 18;
int b = 48;
while (b != 0) {
    int r = a % b;
    a = b;
    b = r;
}
System.out.println(a);
```

Output:

```text
6
```

Notes:
- line 4, hit 1: "18 % 48 is 18: 48 does not fit into 18 at all."
- line 6, hit 1: "So the first round only swaps them: (18, 48) becomes (48, 18)."
- line 8, hit 1: "The same answer, 6, one round later."

Watch 3 · `w3` · The lcm: work on copies, then a / gcd * b (20 steps). Viz: iterationTable(line 5: x, y, r).

```java
int a = 4;
int b = 6;
int x = a;
int y = b;
while (y != 0) {
    int r = x % y;
    x = y;
    y = r;
}
System.out.println(x + " " + a / x * b);
```

Output:

```text
2 12
```

Notes:
- line 4, hit 1: "x and y are copies. Euclid uses them up, and a and b stay as they are."
- line 10, hit 1: "The gcd is 2. 4 / 2 * 6 = 12, the lcm: the smallest number that both 4 and 6 divide."

**Predict**

`p1` · "What does a hold at the end?" Asks the value of `a` when the program ends; input `text`, review `w1`, `warmupOk: true`; 17 steps. Viz: iterationTable(line 3: a, b, r). Practises: Euclid's steps until b is 0.

```java
int a = 35;
int b = 21;
while (b != 0) {
    int r = a % b;
    a = b;
    b = r;
}
```

Answer: `7`.

Wrong answer 1: `14`. Why: "35 % 21 = 14 is only the first remainder. Go on: 21 % 14 = 7, then 14 % 7 = 0." Replay line 4, hit 1.

Wrong answer 2: `0`. Why: "b ends as 0. The answer is in a: 7." Replay line 6, hit 3.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 16 steps. Viz: iterationTable(line 5: x, y, r). Practises: Euclid on copies, so a and b stay; dividing a by the gcd, `a / x`. (P4 review: the print was `a + " " + b + " " + x`, which left `a / gcd` without a Predict.)

```java
int a = 20;
int b = 8;
int x = a;
int y = b;
while (y != 0) {
    int r = x % y;
    x = y;
    y = r;
}
System.out.println(a + " " + b + " " + a / x);
```

Answer: `20 8 5`.

Wrong answer 1: `4 0 1`. Why: "The loop changes the copies x and y. a and b keep 20 and 8, so a / x is 20 / 4 = 5." Replay line 10, hit 1.

Wrong answer 2: `20 8 2`. Why: "x is not 8 at the end: 20 % 8 = 4, then 8 % 4 = 0, so x is 4 and 20 / 4 = 5." Replay line 8, hit 2.

**Trace table**

`t1` · "One row each time line 8 runs. Write x, y and r right after it runs." Rows: each time line 8 runs (`line`) (5 rows, 27 steps). Columns: `x`, `y`, `r`. Given: the first row. Viz: iterationTable(line 5: x, y, r).

```java
int a = 105;
int b = 40;
int x = a;
int y = b;
while (y != 0) {
    int r = x % y;
    x = y;
    y = r;
}
```

| x | y | r |
|---|---|---|
| `40` | `25` | `25` |
| `25` | `15` | `15` |
| `15` | `10` | `10` |
| `10` | `5` | `5` |
| `5` | `0` | `0` |

Column why: `x`: "x takes the old y." `y`: "y takes the remainder r." `r`: "r is x % y before they move: 105 % 40 = 25."

**Planted bug (Fix)**

Story: "This should print the smallest number that both a and b divide: 12 for 4 and 6. It prints 24." Viz: iterationTable(line 3: x, y, r).

Code given (inputs: a, b):

```java
int x = a;
int y = b;
while (y != 0) {
    int r = x % y;
    x = y;
    y = r;
}
System.out.println(a * b);
```

Fixed: line 8: `System.out.println(a / x * b);`.

bugWhy: "Both a and b divide a * b, but it is not always the smallest such number. Divide a by the gcd first: a / x * b."

Tests:
Fix test 1: `a = 4, b = 6`. Expected: `12`.
The planted bug prints `24`.

Fix test 2: `a = 3, b = 5` [edge: nothing in common]. Expected: `15`.
The planted bug prints `15`. It passes this test.

Fix test 3: `a = 6, b = 6` [edge: equal numbers]. Expected: `6`.
The planted bug prints `36`.

**From scratch** (`body`, inputs `int a`, `int b`). Viz: iterationTable(line 3: x, y, r).

Prompt (one line each, at most 50 characters):

```text
a and b are 1 or more. Print the fraction a/b
in lowest terms, such as 2/3: divide a and b
by the largest number that divides both.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `a = 12, b = 18` → `2/3` [example]

Test 2: `a = 7, b = 7` → `1/1` [edge: equal numbers]

Test 3: `a = 9, b = 4` → `9/4` [edge: nothing to cancel]

Test 4: `a = 5, b = 10` → `1/2`

Test 5: `a = 100, b = 75` → `4/3`

Test 6: `a = 84, b = 36` → `7/3`

Reference solution:

```java
int x = a;
int y = b;
while (y != 0) {
    int r = x % y;
    x = y;
    y = r;
}
System.out.println(a / x + "/" + b / x);
```

Mutants (line numbers count the solution's lines from 1):

- `divides-copies`: line 8: `a / x + "/" + b / x` → `x / x + "/" + y / x`. Fails tests 1, 2, 3, 4, 5, 6. Why: "This prints 1/0: after the loop the copies hold the gcd and 0. Divide the numbers you were given."
- `stops-at-1`: line 3: `y != 0` → `y > 1`. Fails test 3. Why: "For 9 and 4 the loop stops early, when y is 1. Go on until y is 0; then x divides both."
- `divides-only-a`: line 8: `b / x` → `b`. Fails tests 1, 2, 4, 5, 6. Why: "Only a was divided. Divide a and b by the same number."
- `no-temp`: line 6: `y = r;` → `y = x % y;`. Fails tests 1, 3, 4, 5, 6. Why: "x has already changed when y is worked out, so y is always 0. Use r, saved before x changed."

Hint 1: "Find the largest number that divides both with Euclid's method, on copies of a and b. Then divide a and b by it."

Hint 2 (the worked example): "a is 12 and b is 18. 12 % 18 is 12, so the pair becomes 18 and 12. 18 % 12 = 6: 12 and 6. 12 % 6 = 0: 6 and 0. So 6 is the largest number that divides both. 12 / 6 = 2 and 18 / 6 = 3: print 2/3."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| Euclid: the pair becomes (y, x % y) until y is 0 | p1, Trace, the Fix |
| work on copies, so a and b are still there afterwards | p2 |
| divide by the gcd | p2 (`a / x`), the Fix (`a / x * b`) |
| text between two numbers | plain use (Day 2) |

---

### Day 62 · `java-s04-l12` · Stage 4 finale: Armstrong numbers in a range

- **Concept.** A digit loop inside a range loop. For each c, the digit loops work on a copy k, never on c itself, because c is the range loop's counter. Every total starts again for each c.
- **Length.** About 30 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **`%` and `/`.** Nothing new: `% 10` and `/ 10` on a copy, for every number of a range.
- **Warm-up.** `java-s04-l05` item `p2` (Day 55: counting the digits of 90210 on a copy).

**Watch**

Watch 1 · `w1` · 18 to 22: a digit loop inside a range loop (64 steps). Viz: counterGrid(1, 4), digitPeel(k), charGrid.

```java
for (int c = 18; c <= 22; c++) {
    int k = c;
    int sum = 0;
    while (k > 0) {
        sum = sum + k % 10;
        k = k / 10;
    }
    System.out.println(c + " " + sum);
}
```

Output:

```text
18 9
19 10
20 2
21 3
22 4
```

Notes:
- line 2, hit 1: "k is a copy of c. The digit loop takes k apart; c stays for the range loop."
- line 8, hit 1: "18: 8 + 1 = 9."
- line 3, hit 2: "c is 19: a fresh copy goes into k, and sum starts at 0 again."

Watch 2 · `w2` · One change: peeling c itself never ends (ends at the 200-step limit, `ends: "limit"`). Viz: counterGrid(1, 3), charGrid.

```java
for (int c = 18; c <= 22; c++) {
    int sum = 0;
    while (c > 0) {
        sum = sum + c % 10;
        c = c / 10;
    }
    System.out.println(c + " " + sum);
}
```

Output, until the limit stops it (24 lines; the JDK would never stop):

```text
0 9
0 1
0 1
0 1
...
```

Notes:
- line 7, hit 1: "c is 0 after the digit loop: the range loop's counter is used up."
- line 7, hit 2: "c++ turned 0 into 1, and 1 was peeled to 0 again. c never reaches 22."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 28 steps. Viz: digitPeel(k), iterationTable(line 10: k, sum). Practises: a second digit loop on the same number starts again from it.

```java
int c = 472;
int k = c;
int count = 0;
while (k > 0) {
    count++;
    k = k / 10;
}
int sum = 0;
k = c;
while (k > 0) {
    sum = sum + k % 10;
    k = k / 10;
}
System.out.println(count + " " + sum);
```

Answer: `3 13`.

Wrong answer 1: `3 0`. Why: "k = c starts the second loop again from 472. Without it k would be 0 and nothing is added." Replay line 9, hit 1.

Wrong answer 2: `4 13`. Why: "472 has 3 digits: the first loop runs 3 times." Replay line 4, hit 4.

`p2` · "sum is declared before the range loop. What does this print?" Asks the output; input `text`, review `w1`; 38 steps. Viz: counterGrid(2, 4), charGrid. Practises: a total for each c starts inside the range loop.

```java
int sum = 0;
for (int c = 11; c <= 13; c++) {
    int k = c;
    while (k > 0) {
        sum = sum + k % 10;
        k = k / 10;
    }
    System.out.print(sum + " ");
}
```

Answer: `2 5 9`.

Wrong answer 1: `2 3 4`. Why: "sum is set to 0 once, before the range loop, so it keeps adding: 2, then 2 + 3 = 5, then 5 + 4 = 9." Replay line 8, hit 2.

**Trace table**

`t1` · "One row each time line 6 runs. Write c, k and sum right after it runs." Rows: each time line 6 runs (`line`) (5 rows, 34 steps). Columns: `c`, `k`, `sum`. Given: the first row. Viz: counterGrid(1, 4), digitPeel(k).

```java
for (int c = 9; c <= 11; c++) {
    int k = c;
    int sum = 0;
    while (k > 0) {
        sum = sum + k % 10;
        k = k / 10;
    }
}
```

| c | k | sum |
|---|---|---|
| `9` | `0` | `9` |
| `10` | `1` | `0` |
| `10` | `0` | `1` |
| `11` | `1` | `1` |
| `11` | `0` | `2` |

Column why: `c`: "c stays the same while its copy k is taken apart." `k`: "k is a copy of c and loses one digit per row." `sum`: "sum starts at 0 for each c and adds the digits of that c only."

**Planted bug (Fix)**

Story: "This should print the numbers from a to b whose digits add up to 10: 19 28 37 for 15 to 40. It prints almost nothing." Viz: counterGrid(2, 4), charGrid.

Code given (inputs: a, b):

```java
int k = a;
for (int c = a; c <= b; c++) {
    int sum = 0;
    while (k > 0) {
        sum = sum + k % 10;
        k = k / 10;
    }
    if (sum == 10) {
        System.out.print(c + " ");
    }
}
System.out.println();
```

Fixed: line 1, `int k = a;`, is deleted; `int k = c;` is added before line 3. The fixed code:

```java
for (int c = a; c <= b; c++) {
    int k = c;
    int sum = 0;
    while (k > 0) {
        sum = sum + k % 10;
        k = k / 10;
    }
    if (sum == 10) {
        System.out.print(c + " ");
    }
}
System.out.println();
```

bugWhy: "k was copied once, from a, and stayed 0 after the first number. Each c needs its own copy, made inside the loop."

Tests:
Fix test 1: `a = 15, b = 40`. Expected: `19 28 37`.
The planted bug prints an empty line.

Fix test 2: `a = 19, b = 19` [edge: one number]. Expected: `19`.
The planted bug prints `19`. It passes this test.

Fix test 3: `a = 1, b = 30`. Expected: `19 28`.
The planted bug prints an empty line.

**From scratch** (`file`, inputs `int a`, `int b`). Viz: counterGrid(5, 14), iterationTable(line 14: d, p, sum), charGrid.

Prompt (one line each, at most 50 characters):

```text
Write the whole program. main starts with
whole numbers a and b. Print the Armstrong
numbers from a to b on one line, a space after
each. 153 has 3 digits, and 1 + 125 + 27 = 153.
```

(P4 review: P4's last line, "space. 153 is one: 1 + 125 + 27 = 153.", gave the example without saying that the power is the number of digits, which reads as "cube each digit"; the `power-3` mutant is that mistake.)

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `a = 150, b = 160` → `153` [example]

Test 2: `a = 1, b = 9` → `1 2 3 4 5 6 7 8 9` [edge: every one-digit number]

Test 3: `a = 10, b = 20` → an empty line [edge: none in the range]

Test 4: `a = 365, b = 375` → `370 371`

Test 5: `a = 400, b = 410` → `407`

Test 6: `a = 1630, b = 1640` → `1634`

Reference solution:

```java
public class Main {
    public static void main(String[] args) {
        int a = 150;
        int b = 160;
        for (int c = a; c <= b; c++) {
            int digits = 0;
            int k = c;
            while (k > 0) {
                digits++;
                k = k / 10;
            }
            int sum = 0;
            k = c;
            while (k > 0) {
                int d = k % 10;
                int p = 1;
                for (int i = 1; i <= digits; i++) {
                    p = p * d;
                }
                sum = sum + p;
                k = k / 10;
            }
            if (sum == c) {
                System.out.print(c + " ");
            }
        }
        System.out.println();
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `no-reset`: line 13: delete `k = c;`. Fails tests 1, 2, 4, 5, 6. Why: "Nothing is found: after counting, k is 0. Start the second digit loop from c again."
- `power-3`: line 17: `i <= digits` → `i <= 3`. Fails tests 2, 6. Why: "Only numbers with 3 digits are found. The power is the number of digits of c."
- `digits-outside`: line 6: delete `int digits = 0;`; and line 5: `for (int c = a; c <= b; c++) {` → `int digits = 0; for (int c = a; c <= b; c++) {`. Fails tests 1, 2, 4, 5, 6. Why: "The digit count keeps growing from one c to the next. It starts at 0 for each c."
- `prints-lines`: line 24: `System.out.print(c + " ");` → `System.out.println(c);`. Fails tests 2, 4. Why: "Each number is on its own line. Print them on one line with a space after each, then end the line once."

Hint 1: "For each c from a to b: count its digits on a copy, add each digit raised to that count, and compare the sum with c."

Hint 2 (the worked example): "a is 150 and b is 160. 150 has 3 digits: 1 + 125 + 0 = 126, not 150. 151 gives 127 and 152 gives 134. 153 gives 1 + 125 + 27 = 153, itself, so print it. 154 to 160 are not. Print 153."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a digit loop on a copy of c, made inside the range loop | the Fix, Trace (w2 peels c) |
| a second digit loop starts from c again | p1 |
| every total starts again for each c | p2, Trace |
| count the digits, raise each digit to that count, compare with the number | plain use (Day 55: w2, p1, p2, the Fix) |
| the numbers on one line, then one line end; a whole program | plain use (Days 32, 50) |

---

## Stage 4 Writes

These are added to the table of Writes used at the end of Stage 2 in `CURRICULUM.md`.

| Days | Writes used |
|---|---|
| 51 to 53 | the three digits of a three-digit number, first to last; the sum of the even digits and the sum of the odd digits; the odd digits, last to first, as one number |
| 54 to 56 | a number plus its reverse, and whether that sum is a palindrome; the Disarium sum (each digit to the power of its place from the left); the sums of the factors of a and of b below each, and whether each sum is the other number (an amicable pair) |
| 57 to 59 | the smallest factor pair (`7 x 13`) or `prime`; the n-th prime; 1! + 2! + ... + n! as a `long` |
| 60 to 62 | the sum of the even Fibonacci numbers up to n; a fraction in lowest terms (`2/3`); the Armstrong numbers from a to b (`file`) |

## Where this differs from the day list in `CURRICULUM.md`

The titles and ideas of the day list are kept. The Writes avoid every Write of Stages 1 to 3, the programs `CURRICULUM.md` names for Stage 4 to plan around (Day 17's digit count, Day 18's divisor searches, Day 22's odd product, Day 23's smallest square), and the plain program of each lesson's own Watch, Trace and Fix. So several Writes are a variation on the day's idea rather than the idea itself:

- Day 52 (counting and adding digits): the sums of the even and of the odd digits. Counting digits is Day 17's, and adding them is Watch 1 and `p1` here.
- Day 53 (reversing a number): only the odd digits, reversed. The plain reverse is Watch 2 and the Fix.
- Day 54 (palindrome numbers): a number plus its reverse, then whether the sum is a palindrome. The plain check is Watch 1.
- Day 55 (Armstrong numbers): the Disarium sum, where the power is the digit's place from the left. The Armstrong check is Watch 2 here and Day 62's Write.
- Day 56 (factors and perfect numbers): whether a and b are an amicable pair (each one's factors below it add up to the other). The perfect check is Watch 2, and Day 18's Write is the largest divisor. P4's Write here, "perfect, abundant or deficient", was replaced by the P4 review: it was `p2`'s loop and Watch 2's `sum == n` with two more branches, the closeness that `FEEDBACK.md` reported for Day 23.
- Day 57 (is it prime?): the smallest factor pair, or `prime`. The plain test is Watch 2 and 3 and the Fix, and Stage 5's Day 71 makes it a method.
- Day 58 (primes in a range): the n-th prime. Primes up to n is Day 32's Write and counting primes is Day 32's Fix.
- Day 59 (factorial): 1! + 2! + ... + n! as a `long`. **This differs from `CURRICULUM.md`**, whose note for Stage 4 says "Day 59's Write is the factorial, not the odd product". The factorial is already Day 22's Fix (the product that starts at 0) and `p2` (5!), and here it is Watch 1 (1! to 6!), so as a Write it would repeat a Watch (the Day 23 complaint in `FEEDBACK.md`). The sum of factorials still needs the running product and the `long` the note asks for: its tests 4 and 5 go past `int` (the `int-product` mutant fails them).
- Day 60 (Fibonacci): the sum of the even Fibonacci numbers up to n. Printing the numbers is Day 21's Watch 2 and Fix, and Watch 1 here; the n-th number is close to Day 21 too.
- Day 61 (GCD and LCM): a fraction in lowest terms. The gcd is Watch 1, the lcm Watch 3 and the Fix.

The Writes of Days 51 and 62 are the day's own idea: the digits of a number by `/` and `%`, and the Armstrong numbers of a range.

**For P5.** Stage 5 meets several Stage 4 ideas again as methods and recursion: `isPrime` and `isPalindrome` (Day 71), factorial and sums by recursion (Day 76), digit sum, power and reverse by recursion (Day 79), the Fibonacci call tree (Day 80). Those are new as methods, but P5 must check its Writes against the Stage 4 Writes above (the n-th prime, the sum of factorials, the even Fibonacci sum, the Disarium sum, the amicable pair) and not repeat them. A method that adds the factors below a number, called for a and for b, would be Day 56's Write again.
