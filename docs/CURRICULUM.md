# Curriculum

148 lessons, one per day, in 11 stages. Each lesson takes 20 to 30 minutes and has the same shape: warm-up, watch, predict, trace table, fix a bug, write from scratch. The next lesson opens only when the from-scratch problem passes every test.

| Stage | Days | Lessons | Interpreter level | New visualizers |
|---|---|---|---|---|
| 1 Foundations | 1 to 12 | 12 | J1a, J1b | variables panel, character grid |
| 2 Loops | 13 to 32 | 20 | J2 | iteration table, two-counter grid |
| 3 Patterns | 33 to 50 | 18 | J2 | (character grid and two-counter grid, heavily) |
| 4 Number logic | 51 to 62 | 12 | J2 | digit peeling |
| 5 Methods and recursion | 63 to 82 | 20 | J5 | stack frames, call tree |
| 6 Arrays | 83 to 96 | 14 | J6 | indexed boxes |
| 7 Strings | 97 to 106 | 10 | J7 | (indexed boxes, heap graph for identity) |
| 8 OOP | 107 to 120 | 14 | J8a, J8b | heap graph |
| 9 Collections and hashing | 121 to 132 | 12 | J9a, J9b | HashMap buckets |
| 10 Exceptions | 133 to 138 | 6 | J10 | exception unwinding |
| 11 Java 8 | 139 to 148 | 10 | J11a, J11b | stream pipeline |

Stages 2, 3 and 5 are deliberately long: 58 of the 148 days.

## Rules for every lesson

- Format and quality bar: `LESSON_FORMAT.md`. The example there is Day 27.
- **Write mode by stage.** Stages 1 to 4: `body`. Stages 5 to 7: `functions`. Stages 8 to 11: `types`. The last lesson of every stage: `file` (a whole program typed into an empty editor, inputs as variables in `main`, no Scanner).
- **From Stage 5 on, the problem never gives a signature.** It names the method or class and describes inputs and outputs in words. Choosing parameters and return type is part of the exercise.
- **Warm-up.** Every lesson after Day 1 reuses one predict item from an earlier lesson. The source listed with each lesson is the lesson whose idea this one builds on.
- **The from-scratch problem is always a program the learner has not seen in the lesson**, and no Write repeats an earlier lesson's Write (the table at the end of Stage 2 lists every Write used so far).
- **Practised before the Write, and a worked hint 2.** Every idea the Write needs is practised in the same lesson in a Predict item, a trace table or the Fix, in a different problem (`LESSON_FORMAT.md` section 12, item 11). Hint 2 works one example through with real numbers and no code (item 12). Every spec below that names a `p4` says which idea that item practises.
- **A Write prompt line is at most 50 characters** (a longer line runs to a second line on the phone).
- Stages 1 and 2 are specified in full below. Stages 3 to 11 are listed by day; each gets the same full specification in `docs/curriculum/stage-NN.md` before its lessons are written (milestones P3 to P11).

Notation used below. Tests are written `input → expected output`. A `/` in an expected output is a line break. `[example]` is the test shown in the problem statement; `[edge: ...]` is an edge-case test. Every expected output was produced by running a reference solution with JDK 21.

---

# Stage 1: Foundations (Days 1 to 12)

Visualizers: the variables panel in every lesson; the character grid where output layout matters.

### Day 1 · `java-s01-l01` · Variables hold values

- **Concept.** A variable is a named box. Assignment replaces what is in it. Statements run top to bottom. `print` stays on the line, `println` ends it.
- **Watch.** (1) Declare `a`, print it, assign a new value, print again. (2) `int b = a;` then change `a`: `b` keeps the old value. (3) Three `print` and `println` calls building two output lines, with the character grid.
- **Trace table.** One row per statement of a five-line program; columns `a`, `b`.
- **Planted bug.** `System.out.println("a + b");` prints the text `a + b`. The quotes must go.
- **From scratch** (`body`, inputs `int a`, `int b`). Print the sum of a and b. On the next line print their product.
  - `3, 4` → `7` / `12` [example]
  - `0, 5` → `5` / `0` [edge: zero]
  - `-2, 6` → `4` / `-12` [edge: negative]
  - `-3, -3` → `-6` / `9`
- **Mutants.** Sum printed twice. `print` instead of `println` (both numbers on one line). Text in quotes instead of the value.
- **Warm-up.** None (first lesson).

### Day 2 · `java-s01-l02` · Integer division and remainder

- **Concept.** `int / int` drops the fraction. `%` gives what is left over. Together they split a number into parts.
- **Watch.** (1) `7 / 2`, `7 % 2`, `-7 / 2`, `-7 % 2`. (2) Split 125 seconds into minutes and seconds. (3) `n % 10` is the last digit and `n / 10` is the rest.
- **Trace table.** The split program; columns for each variable.
- **Planted bug.** `int minutes = totalSeconds % 60;` and `int seconds = totalSeconds / 60;`: the operators are swapped.
- **From scratch** (`body`, input `int totalSeconds`). Print it as minutes and seconds in the form `M min S sec`.
  - `125` → `2 min 5 sec` [example]
  - `0` → `0 min 0 sec` [edge: zero]
  - `59` → `0 min 59 sec` [edge: less than a minute]
  - `60` → `1 min 0 sec` [edge: exact minute]
  - `3601` → `60 min 1 sec`
- **Mutants.** Operators swapped. Divides by 100. Prints the total as the seconds.
- **Warm-up.** Day 1.

### Day 3 · `java-s01-l03` · double and mixed arithmetic

- **Concept.** A `double` keeps fractions. One `double` operand makes the operation `double`. An `int / int` is finished, fraction gone, before it is stored anywhere.
- **Watch.** (1) `7 / 2` next to `7 / 2.0`. (2) `double avg = (a + b) / 2;` next to `/ 2.0` (the brackets are worked out first). (3) `1 / 2 * 4.0` next to `4.0 * 1 / 2`, then `2 + 6 / 2` (M18 part 3). This is the first lesson that mixes `/` with `+`, so it is where the order is taught: brackets first, then `*` and `/` before `+` and `-`, and left to right within one level. Predict `p2` (`1 / 4 + 0.5`) practises it.
- **Trace table.** Program (3); one row per statement.
- **Planted bug.** `double half = total / 2;` gives `3.0` for 7. It needs `2.0`.
- **From scratch** (`body`, inputs `int a`, `int b`, `int c`). Print their average as a decimal number.
  - `1, 2, 3` → `2.0` [example]
  - `1, 2, 2` → `1.6666666666666667` [edge: fraction]
  - `0, 0, 0` → `0.0` [edge: zeros]
  - `-3, 3, 1` → `0.3333333333333333`
  - `10, 10, 10` → `10.0`
- **Mutants.** Divides by `3` (int division). Divides only `c` (missing parentheses). Divides by `2.0`.
- **Warm-up.** Day 2.

### Day 4 · `java-s01-l04` · Casting and char

- **Concept.** A cast converts on purpose. `double` to `int` cuts off the fraction. A `char` is a small number, so letters can be calculated.
- **Watch.** (1) `(int) 3.99` and `(int) -3.99`. (2) `(double) a / b` next to `(double) (a / b)`. (3) `'a' + 1` is 98; `(char) ('a' + 1)` is `b`; `c - 'a'` is a letter's position. (4) A clock (M18 part 3): `(10 + 5)` is 15, `15 % 12` is 3, and `4 % 12` stays 4.
- **Predict.** `p4` (M18 part 3, practice of the Write's `% 26`): days of a week numbered 0 to 6, `(day + 4) % 7` and `(day + 1) % 7` for day 5 (2 and 6). A wrong answer shows that a number past 6 goes round, and that a number below 7 is left alone.
- **Trace table.** Program (3).
- **Planted bug.** `double pct = (double) (score / total) * 100;` gives `0.0` for 45 out of 60. The cast comes too late.
- **From scratch** (`body`, inputs `char c` a lowercase letter, `int k` from 0 to 25). Print the letter k places after c. After z, continue from a.
  - `'a', 1` → `b` [example]
  - `'y', 3` → `b` [edge: wraps around]
  - `'z', 1` → `a` [edge: wraps from z]
  - `'m', 0` → `m` [edge: no shift]
  - `'a', 25` → `z`
- **Mutants.** No wrap-around. Prints the number (cast missing). `% 25`.
- **Hint 2.** Works `'y', 3` through: place 24, 24 + 3 = 27, 27 % 26 = 1, so `b`.
- **Warm-up.** Day 3.

### Day 5 · `java-s01-l05` · Overflow and long

- **Concept.** `int` stops at 2,147,483,647 and wraps around. `long` goes much further. The types of the operands decide, not the type of the variable receiving the result.
- **Watch.** (1) The largest int plus 1. (2) `long wrong = a * b;` next to `(long) a * b`. (3) A literal with `L`.
- **Trace table.** Program (2).
- **Planted bug.** `long ms = days * 24 * 60 * 60 * 1000;` is all `int` arithmetic and wraps for 25 days. One factor must be `long`.
- **From scratch** (`body`, input `int days`). Print the number of milliseconds in that many days.
  - `1` → `86400000` [example]
  - `0` → `0` [edge: zero]
  - `25` → `2160000000` [edge: past the int range]
  - `365` → `31536000000` [edge: large]
- **Mutants.** All-int arithmetic. Result stored in an `int` first. Seconds instead of milliseconds.
- **Warm-up.** Day 3.

### Day 6 · `java-s01-l06` · Changing variables: =, +=, ++ and --

- **Concept.** `x = x + 1`, `x += 1` and `x++` do the same job. `i++` and `++i` differ only when the value is used in the same expression. Values move one statement at a time, so order matters.
- **Watch.** (1) `x += 5`, `x *= 2`, `x++`. (2) `int a = i++;` next to `int b = ++i;`. (3) A swap with a temporary variable. (4) The swap without it: both end up equal.
- **Trace table.** The swap; columns `a`, `b`, `t`.
- **Planted bug.** `int t = a; a = b; b = a;`. The last line must use `t`.
- **From scratch** (`body`, inputs `int a`, `int b`, `int c`). Rotate the values: a gets b's value, b gets c's, c gets a's old value. Then print `a b c` on one line.
  - `1, 2, 3` → `2 3 1` [example]
  - `5, 5, 5` → `5 5 5` [edge: all equal]
  - `0, -1, 7` → `-1 7 0`
  - `4, 4, 9` → `4 9 4` [edge: two equal]
- **Mutants.** No temporary variable. Rotates the other way. Prints without rotating.
- **Warm-up.** Day 1.

### Day 7 · `java-s01-l07` · Comparisons and logical operators

- **Concept.** A comparison gives `true` or `false`. `&&` needs both sides, `||` needs one, `!` flips. `&&` and `||` stop as soon as the answer is known.
- **Watch.** (1) `>`, `==`, `!=` stored in booleans. (2) A range check `age >= 13 && age <= 19` for three ages. (3) `d != 0 && 10 / d > 1` with `d = 0`: no crash, the right side is skipped.
- **Trace table.** Program (2); columns `age`, each half of the condition, the result.
- **Planted bug.** `boolean teen = age >= 13 || age <= 19;` is true for every age. It needs `&&`.
- **From scratch** (`body`, input `int year`). Print `true` if the year is a leap year, otherwise `false`. A leap year is divisible by 4 and not by 100, or divisible by 400.
  - `2024` → `true` [example]
  - `2023` → `false`
  - `1900` → `false` [edge: century]
  - `2000` → `true` [edge: divisible by 400]
  - `2100` → `false` [edge: century]
- **Mutants.** Only the `% 4` test. `&&` where `||` belongs. `% 100 == 0`.
- **Warm-up.** Day 2.

### Day 8 · `java-s01-l08` · if, else if, else

- **Concept.** Only the first true branch runs. The order of the conditions matters. `else` catches everything left.
- **Watch.** (1) `if` / `else` on the sign of a number. (2) A chain of grade bands. (3) The same chain with the bands in the wrong order: every pass gets the lowest grade.
- **Trace table.** Chain (2) for one input; one row per condition checked.
- **Planted bug.** Discount tiers tested smallest first (`amount >= 100` before `amount >= 500`), so 700 gets the small discount. Two conditions must swap.
- **From scratch** (`body`, input `int marks` from 0 to 100). Print the grade: `A` for 90 and above, `B` for 75 to 89, `C` for 50 to 74, `F` below 50.
  - `95` → `A` [example]
  - `90` → `A` [edge: lowest A]
  - `89` → `B` [edge: highest B]
  - `75` → `B`
  - `50` → `C` [edge: lowest C]
  - `49` → `F` [edge: highest F]
  - `0` → `F`
  - `100` → `A`
- **Mutants.** `>` instead of `>=` at 90. Loosest condition first. Separate `if`s without `else` (two letters print).
- **Warm-up.** Day 7.

### Day 9 · `java-s01-l09` · Nested if and braces

- **Concept.** An `if` can sit inside an `if`. Without braces, only one statement belongs to the `if`. An `else` pairs with the nearest `if`.
- **Watch.** (1) A nested decision: age first, then day of week. (2) No braces: the second statement always runs. (3) A dangling `else`.
- **Trace table.** Program (1) for one input.
- **Planted bug.** `if (amount > 1000)` followed by two indented statements and no braces: "Discount applied" prints for every amount. Braces must be added.
- **From scratch** (`body`, inputs `int a`, `int b`, `int c`). Print the largest of the three.
  - `1, 2, 3` → `3` [example]
  - `3, 2, 1` → `3`
  - `2, 3, 1` → `3`
  - `5, 5, 5` → `5` [edge: all equal]
  - `-1, -2, -3` → `-1` [edge: all negative]
  - `7, 7, 2` → `7` [edge: tie for largest]
- **Mutants.** Starts the maximum at 0. Compares only a and b. `<` instead of `>`.
- **Warm-up.** Day 8.

### Day 10 · `java-s01-l10` · switch

- **Concept.** Execution jumps to the matching `case` and runs on until `break`. `default` takes everything else. Several cases can share the same code.
- **Watch.** (1) A switch with a `break` in every case. (2) The same with one `break` removed: two lines print. (3) Grouped cases: weekday or weekend.
- **Trace table.** Program (2); one row per statement that runs.
- **Planted bug.** A missing `break` after one case. One line must be added.
- **From scratch** (`body`, input `int month`). Print the number of days in that month of a non-leap year. For any number that is not 1 to 12 print `Invalid`.
  - `1` → `31` [example]
  - `2` → `28` [edge: February]
  - `4` → `30`
  - `12` → `31` [edge: last month]
  - `0` → `Invalid` [edge: below range]
  - `13` → `Invalid` [edge: above range]
- **Mutants.** Missing `break` after February. No `default`. One month in the wrong group.
- **Warm-up.** Day 8.

### Day 11 · `java-s01-l11` · Wrapper types and the ternary operator

- **Concept.** `Integer` is an object around an `int`. `Integer.parseInt` turns text into a number. `==` on two wrappers compares the objects, not the numbers. `condition ? a : b` picks one of two values.
- **Watch.** (1) `"40" + "2"` next to `Integer.parseInt("40") + Integer.parseInt("2")`. (2) `Integer` 127 == 127 is true, 128 == 128 is false, `equals` is true. The notes say: an `Integer` variable points to an object; `==` asks whether two variables point to the same object; Java keeps one object for each value from -128 to 127, so 127 is shared and each 128 is a new object; `equals` compares the values inside, so wrapper values are compared with `equals`. (The variables panel shows `→ 127` for both `x` and `y`: it does not show which object each points to, so no note sends the learner there. The heap graph with `showStrings`, built in M34b, will.) (3) `n % 2 == 0 ? "even" : "odd"`.
- **Trace table.** Program (1).
- **Planted bug.** `if (x == y)` on two `Integer` variables holding 128 prints "different". It needs `equals`.
- **From scratch** (`body`, inputs `String a`, `String b`, each holding a whole number). Print their sum. On the next line print `even` or `odd` for that sum.
  - `"40", "2"` → `42` / `even` [example]
  - `"-5", "5"` → `0` / `even` [edge: zero]
  - `"7", "0"` → `7` / `odd`
  - `"-3", "-4"` → `-7` / `odd` [edge: negative odd]
- **Mutants.** Joins the two texts. Tests `% 2 == 1` (wrong for negative odd numbers). Branches swapped.
- **Warm-up.** Day 8.

### Day 12 · `java-s01-l12` · Stage 1 finale: a whole program

- **Concept.** Putting it together: the class, `main`, variables, decisions, output, typed from nothing.
- **Watch.** (1) The skeleton: where a program starts and ends. (2) A tiered calculation (shipping cost by weight) followed for one input. A note says why the working goes in that order: brackets first, then `*` and `/` before `+` and `-`, left to right within a level (taught first on Day 3).
- **Trace table.** Program (2) for an input in the top tier.
- **Planted bug.** The top tier charges every kilogram at the top rate instead of only the kilograms above the limit.
- **From scratch** (`file`). `main` starts with a whole number named `units`. The first 100 units cost 5 each. The next 100 cost 7 each. Units above 200 cost 10 each. Print the total cost.
  - `units = 350` → `2700` [example]
  - `0` → `0` [edge: nothing used]
  - `50` → `250`
  - `100` → `500` [edge: end of first tier]
  - `101` → `507` [edge: first unit of second tier]
  - `200` → `1200` [edge: end of second tier]
  - `201` → `1210`
- **Mutants.** Whole amount at one rate. Earlier tiers forgotten. Wrong carried-over amount for the top tier.
- **Warm-up.** Day 8.

---

# Stage 2: Loops (Days 13 to 32)

Eleven lessons on single loops, then nine on nested loops. Visualizers: iteration table for single loops; two-counter grid and character grid for nested loops.

Since M18 part 2 and part 3 the entries below describe the lessons as they are in `course.json`. Where an entry differs from what was specified in M14 to M17, it says so. Every hint 2 works one example through (item 12).

### Day 13 · `java-s02-l01` · while: repeat while a condition is true

- **Concept.** Check the condition, run the body, go back to the check. Something in the body must move toward the end.
- **Watch.** (1) Count 1 to 3 with the iteration table. (2) The same loop with `n = 0`: the body never runs. (3) The loop with `i++` removed: it never ends (`ends: "limit"`).
- **Trace table.** One row per round; columns `i` and the output line so far. The program prints the squares (`i * i` and a space), not the numbers 1 to n, so the table is not the Write's program (M18 part 2).
- **Planted bug.** The update `i++` is missing, so the loop never ends. One line must be added.
- **From scratch** (`body`, input `int n`). Print the numbers from 1 to n on one line with a space between them, then end the line.
  - `5` → `1 2 3 4 5` [example]
  - `1` → `1` [edge: one number]
  - `0` → an empty line [edge: nothing to print]
  - `10` → `1 2 3 4 5 6 7 8 9 10`
- **Mutants.** Starts at 0. `i < n`. `println` inside the loop.
- **Warm-up.** Day 7.

### Day 14 · `java-s02-l02` · Adding up in a loop

- **Concept.** An accumulator lives outside the loop and grows inside it. Where it starts and where it is declared both matter.
- **Watch.** (1) Sum of 1 to 4. (2) The same with `sum = 0` inside the body: it never grows. (3) Counting how many numbers are even.
- **Trace table.** Program (1); columns `i`, `sum`.
- **Planted bug.** `sum = 0;` as the first line of the loop body. It must be removed.
- **From scratch** (`body`, input `int n`). Print the sum of the even numbers from 1 to n.
  - `10` → `30` [example]
  - `1` → `0` [edge: no even number]
  - `2` → `2` [edge: one even number]
  - `7` → `12`
  - `0` → `0` [edge: zero]
- **Mutants.** Adds every number. `i < n`. Adds the odd numbers.
- **Warm-up.** Day 13.

### Day 15 · `java-s02-l03` · for: the same loop on one line

- **Concept.** The header holds start, condition and update. Order: start once, check, body, update, check. The counter exists only inside the loop.
- **Watch.** (1) A `while` count. (2) The same as a `for`, step by step through the header. (3) A `for` whose condition is false at once: no body, no update.
- **Trace table.** Program (2); columns `i` and the output so far.
- **Planted bug.** (M18 part 2: the Fix was the Write, so it changed.) A table of squares, `i x i = i * i` for i from 1 to n, written with `i < n`: it prints one line too few. Tests n = 4, 1, 7.
- **From scratch** (`body`, input `int n`). Print the multiplication table of n: ten lines of the form `n x i = product` for i from 1 to 10.
  - `7` → `7 x 1 = 7` ... `7 x 10 = 70` (ten lines) [example]
  - `1` → `1 x 1 = 1` ... `1 x 10 = 10`
  - `0` → `0 x 1 = 0` ... `0 x 10 = 0` [edge: zero]
  - `-3` → `-3 x 1 = -3` ... `-3 x 10 = -30` [edge: negative]
  - `12` → `12 x 1 = 12` ... `12 x 10 = 120`
- **Mutants.** `i < 10`. Starts at 0. Prints `i x n`.
- **Warm-up.** Day 14.

### Day 16 · `java-s02-l04` · Counting down and stepping by more than one

- **Concept.** The update can be `i--` or `i += 2`. The condition must agree with the direction.
- **Watch.** (1) A countdown from 5 to 1. (2) Every second number with `i += 2`. (3) A countdown that uses `i++` by mistake: it runs away (`ends: "limit"`).
- **Trace table.** Program (2).
- **Planted bug.** (M18 part 2: the Fix was the Write, so it changed.) A countdown by twos from an even n, `n, n - 2, ... 0`, then `Go`, written with `i > 0`: it stops before 0. Tests n = 6, 2, 0.
- **From scratch** (`body`, input `int n`, 0 or more). Print n, then n - 1, down to 0, one number per line. Then print `Liftoff`.
  - `3` → `3` / `2` / `1` / `0` / `Liftoff` [example]
  - `0` → `0` / `Liftoff` [edge: starts at zero]
  - `1` → `1` / `0` / `Liftoff` [edge: one step]
  - `5` → `5` / `4` / `3` / `2` / `1` / `0` / `Liftoff`
- **Mutants.** Stops at 1. Starts at n - 1. `Liftoff` inside the loop.
- **Warm-up.** Day 15.

### Day 17 · `java-s02-l05` · do-while, and choosing a loop

- **Concept.** `do-while` checks after the body, so the body runs at least once.
- **Watch.** (1) `while` and `do-while` with a condition that is false from the start. (2) Counting digits with `do-while`, for 0 and for 407.
- **Trace table.** Digit counting for 407; columns `n`, `digits`.
- **Planted bug.** Digits counted with `while (n > 0)`, so 0 has no digits. The loop must become a `do-while` (two lines change).
- **Predict.** `p3` (`n = n / 10` twice) and `p4` (M18 part 3; practice of the Write): a `do-while` that adds `k * 2` to a total and stops when the total reaches 15 (k is 4).
- **From scratch** (M18 parts 2 and 3: counting digits was Watch 2 and 3, the Trace and the Fix; digits backwards was replaced because `% 10` and `/ 10` are Stage 4's, Days 51 to 53). `body`, input `int n`, 0 or more. Add 1, then 2, then 3 and so on to a total. Stop as soon as the total is n or more. The 1 is always added. Print how many numbers were added.
  - `12` → `5` [example]
  - `0` → `1` [edge: zero, the 1 is still added]
  - `1` → `1`
  - `10` → `4` [edge: the total equals n]
  - `100` → `14`
- **Mutants.** A plain `while` loop (two lines). `total <= n`. `total` and `count` updated in the other order (two lines). Prints the total.
- **Warm-up.** Day 13.

### Day 18 · `java-s02-l06` · break: leaving a loop early

- **Concept.** `break` ends the loop at once. The code after the loop carries on. It nearly always sits inside an `if`.
- **Watch.** (1) Searching for the first divisor of 91, with `break`. (2) The same without `break`: the last divisor wins. (3) `while (true)` with a `break`.
- **Trace table.** Program (1); columns `i`, `n % i`, `divisor`.
- **Planted bug.** `break` sits after the `if` instead of inside it, so the loop stops in round 1.
- **Predict.** `p4` (M18 part 3 check; added in part 2, practice of the Write): a loop counting down from 30 that breaks at the first multiple of 7 (28).
- **From scratch** (M18 part 2: the smallest divisor was Watch 1, the Trace and the Fix). `body`, input `int n`, 2 or more. Print the largest number below n that divides n exactly.
  - `12` → `6` [example]
  - `2` → `1` [edge: smallest input]
  - `15` → `5`
  - `97` → `1` [edge: prime]
  - `49` → `7`
- **Mutants.** No `break`. Starts at n. Counts up from 2. Prints inside the loop.
- **Warm-up.** Day 15.

### Day 19 · `java-s02-l07` · continue: skipping one round

- **Concept.** `continue` skips the rest of this round. In a `for` loop the update still runs. In a `while` loop nothing is automatic.
- **Watch.** (1) Skipping even numbers in a `for` loop. (2) The `while` version with the update before `continue`. (3) The `while` version with the update after `continue` (`ends: "limit"`).
- **Trace table.** Program (1); columns `i`, printed or skipped.
- **Planted bug.** In a `while` loop, `i++` comes after `continue`. It must move before the `if`.
- **From scratch** (`body`, input `int n`). Print the numbers from 1 to n that are not multiples of 3, on one line with a space between them. Then end the line.
  - `10` → `1 2 4 5 7 8 10` [example]
  - `0` → an empty line [edge: nothing to print]
  - `1` → `1`
  - `3` → `1 2` [edge: ends on a skipped number]
- **Mutants.** `break` instead of `continue`. Skips multiples of 2. Prints only the multiples.
- **Warm-up.** Day 18.

### Day 20 · `java-s02-l08` · Counting and flags

- **Concept.** A counter counts matches. A boolean flag remembers that something happened. Both are changed inside an `if` inside the loop.
- **Watch.** (1) Count the multiples of 3 up to 10. (2) A flag `found`: is there a multiple of 7 between a and b? (3) The flag reset to false in an `else`: the answer is lost.
- **Trace table.** Program (1); columns `i`, `count`.
- **Planted bug.** `count++` is outside the `if`, so every number is counted.
- **From scratch** (`body`, input `int n`). Among the numbers 1 to n, count those divisible by 3 or by 5, and add them up. Print the count and the sum on one line with a space between.
  - `15` → `7 60` [example]
  - `0` → `0 0` [edge: empty range]
  - `2` → `0 0` [edge: no match]
  - `3` → `1 3`
  - `100` → `47 2418`
- **Mutants.** `&&` instead of `||`. Two separate `if`s (15 counted twice). Adds the count instead of the number.
- **Warm-up.** Day 14.

### Day 21 · `java-s02-l09` · Two variables that change together

- **Concept.** When two variables change in one round, the order of the two updates decides the result. A trace table makes that visible.
- **Watch.** (1) `a` doubles and `b` halves until they cross. (2) A Fibonacci-style pair updated with a temporary variable. (3) The same pair without the temporary: wrong values from the second round on.
- **Trace table.** Program (2); columns `a`, `b`, `next`. Two tables in this lesson: the second is program (1).
- **Planted bug.** `int next = a + b; a = b; b = a + b;`. The last line must use `next`.
- **From scratch** (`body`, input `int n`, 1 or more). Halve n with integer division until it is 1. Print how many halvings that took.
  - `8` → `3` [example]
  - `1` → `0` [edge: already 1]
  - `2` → `1`
  - `9` → `3` [edge: odd number]
  - `1000` → `9`
- **Mutants.** Condition `n > 0` (one too many). Counter starts at 1. Subtracts 2 instead of halving.
- **Warm-up.** Day 14.

### Day 22 · `java-s02-l10` · Products and powers

- **Concept.** A product starts at 1, a sum at 0. Repeated multiplication grows fast, so the result needs `long`.
- **Watch.** (1) 2 to the power 5 by repeated multiplication. (2) The same starting from 0. (3) 2 to the power 40 in an `int` (it wraps to 0) and in a `long`.
- **Trace table.** Program (1); columns `i`, `result`.
- **Planted bug.** `long result = 0;`, so the answer is always 0.
- **Predict.** `p4` (M18 part 3, practice of the Write's `i += 2`): `p = p * i` with `i += 4` from 1 to 9 (45).
- **From scratch** (M18 part 2: 2 to the power 5 and 40 were Watch 1 to 3). `body`, input `int n`, 1 or more. Multiply all the odd numbers from 1 to n and print the product as a `long`.
  - `7` → `105` [example]
  - `1` → `1` [edge: smallest input]
  - `10` → `945`
  - `25` → `7905853580625` [edge: past the int range]
  - `2` → `1`
- **Mutants.** Starts at 0. `int` result. Steps by 1 (every number). `i < n`.
- **Warm-up.** Day 5.

### Day 23 · `java-s02-l11` · Loops that stop on a value, not a count

- **Concept.** Sometimes the number of rounds is unknown. The loop runs until the value being built passes a test.
- **Watch.** (1) Doubling until the value reaches 50. (2) The same when the target is itself a power of 2. (3) The `<=` version, which goes one round too far.
- **Trace table.** Program (1); columns `p`, the condition's result.
- **Planted bug.** `while (p <= n)` overshoots when n is a power of 3 (the Fix asks for the smallest power of 3 that is at least n).
- **Predict.** `p3` (a running total stops the loop) and `p4` (M18 part 3 check; practice of the Write): `while (i * 3 < 20)` (7).
- **From scratch** (M18 part 2, answering the FEEDBACK.md item: Watch 1 and 2, `p1` and the Fix were the doubling loop; Watch 2 was not changed, the problem was). `body`, input `int n`, 1 or more. Print the smallest square number above n.
  - `10` → `16` [example]
  - `1` → `4` [edge: smallest input]
  - `9` → `16` [edge: n is a square]
  - `24` → `25`
  - `1000` → `1024`
- **Mutants.** `i * i < n`. Compares `i` with n. Prints `i`.
- **Warm-up.** Day 18.

### Day 24 · `java-s02-l12` · A loop inside a loop

- **Concept.** For every round of the outer loop, the inner loop runs from start to finish. Inner steps in total = outer rounds x inner rounds.
- **Watch.** (1) A 3 by 2 nest printing the pair `ij` each time, with the two-counter grid. (2) Counting the inner steps of a 3 by 4 nest: 12. (3) The limits swapped: 4 by 3, the same count, a different shape.
- **Predict.** Item `p1` (`choice`, `warmupOk: true`, `review: "w1"`): the order in which a 2 by 3 nest prints its pairs. Day 27's warm-up uses it.
- **Trace table.** Program (1); one row per inner step; columns `i`, `j`.
- **Planted bug.** `int j = 1;` is declared before the outer loop and never reset, so only the first row has stars. The declaration must move into the inner loop's header.
- **From scratch** (`body`, inputs `int rows`, `int cols`). Print a rectangle of `*` with that many rows and columns.
  - `3, 4` → `****` / `****` / `****` [example]
  - `1, 1` → `*` [edge: single star]
  - `1, 5` → `*****` [edge: one row]
  - `3, 1` → `*` / `*` / `*` [edge: one column]
  - `0, 4` → nothing [edge: no rows]
- **Mutants.** Six. One line each: the outer limit is `cols` (`outer-uses-cols`); the inner limit is `rows` (`inner-uses-rows`); `j < cols` (`inner-stops-early`); `println("*")` for `print("*")` (`println-per-star`). Two lines each (`also`, `LESSON_FORMAT.md` section 9.3; added to the lesson file in M9): both limits swapped (`limits-swapped`); the `println()` moved into the inner loop (`println-in-inner-loop`).
- **Warm-up.** Day 15.

### Day 25 · `java-s02-l13` · Where the line break goes

- **Concept.** `print` inside the inner loop builds a row. `println` after the inner loop ends it. Where a statement sits (inner body, outer body, after both) decides how often it runs.
- **Watch.** (1) A correct rectangle with dots on. (2) `println` moved into the inner loop. (3) `println` moved after both loops.
- **Trace table.** Program (1); one row per `print`; columns `i`, `j`, current output line.
- **Planted bug.** `println()` inside the inner loop's braces. It must move below the closing brace.
- **Predict.** `p1` (something printed once per row), `p3` (a heading with the row number), and the Fix (the line break after the inner loop) practise what the Write needs (M18 part 3 check, no change).
- **From scratch** (M18 part 2: the rows of 1 to cols were Watch 1 and the Trace). `body`, inputs `int rows`, `int cols`. Print `rows` lines. Each line has `cols` stars, then a space and the line's number, from 1.
  - `2, 3` → `*** 1` / `*** 2` [example]
  - `1, 1` → `* 1` [edge: single star]
  - `3, 1` → `* 1` / `* 2` / `* 3` [edge: one column]
  - `0, 3` → nothing [edge: no rows]
  - `3, 4` → `**** 1` / `**** 2` / `**** 3`
- **Mutants.** The number before the stars (two lines). The number and the line break after every star (two lines). No line break. Prints `cols` instead of the row.
- **Warm-up.** Day 24.

### Day 26 · `java-s02-l14` · Using both counters

- **Concept.** The body can use `i` and `j` together. Each cell of the grid is computed from its row and its column.
- **Watch.** (1) A 3 by 3 grid of `i * j`. (2) The same grid of `i + j`. (3) Printing only `i`, then only `j`: rows alike, then columns alike.
- **Trace table.** Program (1); columns `i`, `j`, `i * j`.
- **Planted bug.** The Fix is an addition table (the cell in row i and column j is `i + j`) whose body prints `i + i`.
- **Predict.** `p3` (an `if` that compares the two counters) and `p4` (M18 part 3, practice of the Write): count the cells of a 4 by 4 grid where `(i + j) % 2 == 0` (8).
- **From scratch** (M18 part 2: the multiplication grid was Watch 1). `body`, input `int n`. Print an n by n board of `#` and `.`: the cell in row i and column j is `#` when i + j is even and `.` when it is odd.
  - `3` → `#.#` / `.#.` / `#.#` [example]
  - `1` → `#` [edge: single cell]
  - `0` → nothing [edge: empty board]
  - `4` → `#.#.` / `.#.#` / `#.#.` / `.#.#`
- **Mutants.** Tests only `i % 2`. Tests only `j % 2`. `#` and `.` swapped. Tests `i * j`.
- **Warm-up.** Day 24.

### Day 27 · `java-s02-l15` · The inner limit can be the outer counter

The complete lesson file is in `LESSON_FORMAT.md` section 13. It is the model for every other lesson.

- **Concept.** `j <= i` makes row i do exactly i inner steps.
- **Planted bug.** `j` starts at `i` and runs to `n`, so the rows shrink instead of growing.
- **From scratch** (`body`, input `int n`). A number triangle: row i shows 1 to i.
  - `3` → `1` / `1 2` / `1 2 3` [example]
  - `5` → five rows
  - `1` → `1` [edge: one row]
  - `0` → nothing [edge: zero rows]
  - `10` → ten rows [edge: two-digit numbers]
- **Warm-up.** Day 24.

### Day 28 · `java-s02-l16` · An inner loop that shrinks

- **Concept.** The inner limit can be any formula of `i`. Find it by writing a table of row against count. `n - i + 1` shrinks as `i` grows.
- **Watch.** (1) The row-to-stars table for n = 4, then the code with `j <= n - i + 1`. (2) The same with `n - i`: every row one short, the last row empty. (3) Another way: the outer loop counts down and the inner limit is `i`.
- **Trace table.** Program (1); one row per outer round; columns `i`, `n - i + 1`, the output line.
- **Planted bug.** `j <= n - i` in a Fix that prints n lines of the digit i, line 1 with n digits and one fewer each line.
- **Predict.** `p1`, `p2` and `p3` (the limit as a formula, a count down from n) and `p4` (M18 part 3, practice of the Write): an inner loop that starts at `i` and counts up to 3 (`123` / `23` / `3`).
- **From scratch** (M18 parts 2 and 3. The upside-down triangle of stars was Watch 1, and it is also the idea of Stage 3's Day 36; a number triangle that counts down was the part 2 replacement, and it is Day 36 and Day 45 again, so it was replaced in part 3). `body`, input `int n`. Print n lines. In line i, print `i * j` for each j from i up to n, each followed by a space.
  - `4` → `1 2 3 4 ` / `4 6 8 ` / `9 12 ` / `16 ` [example]
  - `1` → `1 ` [edge: one row]
  - `0` → nothing [edge: zero rows]
  - `5` → `1 2 3 4 5 ` / `4 6 8 10 ` / `9 12 15 ` / `16 20 ` / `25 `
- **Mutants.** `j` starts at 1. `j <= i`. `i + j` instead of `i * j`. `j < n`.
- **Warm-up.** Day 27.

### Day 29 · `java-s02-l17` · Two inner loops in one row

- **Concept.** One row can have two parts: spaces first, then stars. Each part is its own inner loop with its own formula.
- **Watch.** (1) A right-aligned triangle for n = 3 with dots on. (2) The table of row against spaces and stars. (3) The spaces loop removed: the triangle falls back to the left.
- **Trace table.** One row per outer round; columns `i`, spaces, stars.
- **Planted bug.** The spaces loop runs to `i` instead of `n - i`.
- **Predict.** `p1` to `p3` (two inner loops with formulas of `i`) and `p4` (M18 part 3, practice of the Write): dashes up to `i - 1`, then one star (`*` / `-*` / `--*` / `---*`).
- **From scratch** (M18 part 2: the right-aligned triangle was Watch 1 and the Trace, and it is Stage 3's Day 37). `body`, input `int n`. Print n lines of n characters. Line i has i - 1 dots, then a star, then n - i dots, so the stars form a diagonal.
  - `3` → `*..` / `.*.` / `..*` [example]
  - `1` → `*` [edge: one row]
  - `0` → nothing [edge: zero rows]
  - `5` → `*....` / `.*...` / `..*..` / `...*.` / `....*`
- **Mutants.** The dots before the star run to `i`. The dots after the star run to `i`. The dots before the star run to `n - i`. The dots after the star stop one early (`<`).
- **Warm-up.** Day 28.

### Day 30 · `java-s02-l18` · break and continue inside nested loops

- **Concept.** `break` and `continue` act only on the loop they are in. To stop both loops, set a flag that the outer loop checks, or use a label.
- **Watch.** (1) `break` in the inner loop: the outer loop carries on. (2) `continue` in the inner loop. (3) A flag that stops the outer loop too. (4) The same with `break outer`.
- **Trace table.** Program (1); one row per inner check; columns `i`, `j`, printed or not.
- **Planted bug.** Only the inner loop breaks, so several pairs print. The outer loop needs `if (found) break;`.
- **From scratch** (`body`, inputs `int n`, `int target`). Find the first pair i and j with 1 <= i <= j <= n and i x j equal to target. Try i from 1 upward, and for each i try j from i upward. Print `i j`. If there is no such pair print `none`.
  - `5, 6` → `2 3` [example]
  - `5, 1` → `1 1` [edge: first pair]
  - `5, 25` → `5 5` [edge: last pair]
  - `5, 7` → `none` [edge: no pair]
  - `10, 12` → `2 6`
  - `3, 6` → `2 3`
- **Mutants.** Inner `break` only. `none` printed even when a pair was found. `j` starts at 1.
- **Warm-up.** Day 18.

### Day 31 · `java-s02-l19` · Counting pairs

- **Concept.** `j = i + 1` visits each pair once. There are n(n - 1) / 2 pairs. Starting `j` at 1 or at `i` counts too many.
- **Watch.** (1) All pairs with i < j for n = 4: six of them, a triangle in the grid. (2) With `j = 1`: sixteen visits. (3) With `j = i`: the diagonal is included.
- **Trace table.** Program (1); columns `i`, `j`.
- **Planted bug.** `j = i`.
- **From scratch** (`body`, input `int n`). Count the pairs i and j with 1 <= i < j <= n whose sum is even. Print the count.
  - `4` → `2` [example]
  - `1` → `0` [edge: no pair possible]
  - `2` → `0` [edge: one pair, odd sum]
  - `3` → `1`
  - `10` → `20`
- **Mutants.** `j = i`. `j = 1`. Counts odd sums.
- **Warm-up.** Day 27.

### Day 32 · `java-s02-l20` · Stage 2 finale: primes up to n

- **Concept.** The outer loop picks a candidate. The inner loop tests it. A flag carries the verdict out of the inner loop.
- **Watch.** (1) Testing one number, 9, with a flag and `break`. (2) The same test wrapped in an outer loop from 2 to 10.
- **Trace table.** Program (2); one row per candidate; columns `c`, `prime`.
- **Planted bug.** The flag is declared before the outer loop and never set back to `true`, so nothing prints after the first non-prime. The declaration must move inside.
- **From scratch** (`file`). `main` starts with a whole number named `n`. Print every prime from 2 to n on one line with a space between them. Then end the line.
  - `n = 10` → `2 3 5 7` [example]
  - `1` → an empty line [edge: no primes]
  - `2` → `2` [edge: smallest prime]
  - `3` → `2 3`
  - `30` → `2 3 5 7 11 13 17 19 23 29`
- **Mutants.** Flag never reset. Inner loop starts at 1. Inner loop runs up to the number itself.
- **Warm-up.** Day 30.

### Writes already used in Stages 1 and 2, and what Stages 3 and 4 must plan around

Every spec from P3 on checks its Writes against this list (`QualityBarTest.noWriteRepeatsAnotherLessonsWrite` checks the lesson files). P3 added the Stage 3 Writes (Days 33 to 50, specified in `docs/curriculum/stage-03.md`), P4 the Stage 4 Writes (Days 51 to 62, `docs/curriculum/stage-04.md`), P5 the Stage 5 Writes (Days 63 to 82, `docs/curriculum/stage-05.md`), P6 the Stage 6 Writes (Days 83 to 96, `docs/curriculum/stage-06.md`), P7 the Stage 7 Writes (Days 97 to 106, `docs/curriculum/stage-07.md`), P8 the Stage 8 Writes (Days 107 to 120, `docs/curriculum/stage-08.md`), P9 the Stage 9 Writes (Days 121 to 132, `docs/curriculum/stage-09.md`), P10 the Stage 10 Writes (Days 133 to 138, `docs/curriculum/stage-10.md`), P11 the Stage 11 Writes (Days 139 to 148, `docs/curriculum/stage-11.md`).

| Days | Writes used |
|---|---|
| 1 to 6 | sum and product of two numbers; seconds as minutes and seconds; average of three; the letter k places after c; milliseconds in some days; rotate three values |
| 7 to 12 | leap year; grade for marks; largest of three; days in a month; sum of two texts and even or odd; tiered price (`file`) |
| 13 to 18 | 1 to n on one line; sum of the even numbers; a table of n; countdown with Liftoff; how many numbers 1, 2, 3 ... reach a total of n; the largest divisor below n |
| 19 to 23 | numbers that are not multiples of 3; count and sum of multiples of 3 or 5; halvings of n; product of the odd numbers as a `long`; the smallest square above n |
| 24 to 29 | a rectangle of stars; stars with the line number after each line; a `#` and `.` board by `i + j`; the number triangle `1 / 1 2 / 1 2 3`; products `i * j` for j from i to n; a diagonal of stars among dots |
| 30 to 32 | the first pair with a product; pairs with an even sum; primes up to n (`file`) |
| 33 to 36 | rows of 2 x i stars; h lines of w `#`, then h lines of w dots; a left triangle of alternating `*` and `-`; lines that count down from n - i + 1 to 1 |
| 37 to 41 | a right-aligned staircase of 2 x i `#`; an upside-down right-aligned triangle of repeated digits (`4444 /  333`); a centred pyramid of the digits 1 to 2 x i - 1; an upside-down pyramid of `#` with dots on both sides; an arrow pointing left (1 to n stars and back, right-aligned) |
| 42 to 44 | a hollow square with its main diagonal; a hollow upside-down triangle; a hollow upside-down pyramid |
| 45 to 50 | the rows 1 to i, each followed by its sum (`1 2 = 3`); Floyd's numbering in an upside-down triangle; rows that count down from i and back up (`32123`); the first i letters backwards (`A / BA / CBA`); rows 0 to n - 1 of Pascal's triangle; a butterfly (`file`) |
| 51 to 53 | the three digits of a three-digit number, first to last; the sum of the even digits and the sum of the odd digits; the odd digits, last to first, as one number |
| 54 to 56 | a number plus its reverse, and whether that sum is a palindrome; the Disarium sum (each digit to the power of its place from the left); the sums of the factors of a and of b below each, and whether each sum is the other number (an amicable pair) |
| 57 to 59 | the smallest factor pair (`7 x 13`) or `prime`; the n-th prime; 1! + 2! + ... + n! as a `long` |
| 60 to 62 | the sum of the even Fibonacci numbers up to n; a fraction in lowest terms (`2/3`); the Armstrong numbers from a to b (`file`) |
| 63 to 67 | a method that prints the odd numbers 1 to 15 on one line; the first `count` multiples of n on one line; 1 x 1 + 2 x 2 + ... + n x n given back; how many zeros a number ends with; a taxi fare with a night rate, as a `double` |
| 68 to 72 | the product of the digits; the first digit; happy numbers (the sum of the squares of the digits, repeated until 1 or 4); whether each digit is smaller than the next; the sum from a to b and from 1 to n, as two overloads |
| 73 to 77 | a centred pyramid with a trunk of two rows, from `printRow`; a wallet of 100 coins in a static field, `spend` answering whether it could and `left` giving back what is left; n, 2n, 4n ... up to a limit, by recursion; a times b with only `+`, by recursion; n in base 2, by recursion |
| 78 to 82 | the steps that take n to 0 (halve if even, else take away 1), by recursion; the largest digit, by recursion; the ways from one corner of a grid to the other (r steps down, c right), by two recursive calls; whether n is a power of 2, by a loop and by recursion; the emirps from 2 to n (`file`) |
| 83 to 87 | an array of n values `i % k` given back; the sum and the average of an array, printed; the largest minus the smallest; values above a limit changed to the limit in the caller's array, and the count given back; the box of the last x, or -1 |
| 88 to 92 | a chart of the marks 1 to 5, a `*` per mark, from an array of counts; the boxes from `from` to `to` reversed in place; how many values two sorted arrays share; bubble sort that gives back its number of swaps; a value put into a sorted array, given back as a new array one box longer |
| 93 to 96 | the first box of a sorted array whose value is x or more (or `a.length`); the sum of each column of a grid, given back; whether a square grid equals its transpose; an array turned right by k places (`file`) |
| 97 to 101 | at how many places two words of the same length differ; how many words of an array are the same as the word just before them; the part after the first `-`, a `-`, then the part before (`ice-cream` → `cream-ice`); a text with every character but the last k turned into `*`; how many letters must change to make a word a palindrome |
| 102 to 106 | the letters a to z that are not in a text; the whole number made by the digits of a text (`a1b2c3` → 123); each word of a text backwards, in the same order; the first letter met a second time, or `-`; a text compressed to its runs (`aaabb` → `a3b2`, `file`) |
| 107 to 111 | a Range made from two numbers, the smaller in `lo` (`Range.make(8, 3)` → `3 8`); a Score's points now and its best, with a reset; an Order from a name and a count, or a name alone (`3 x tea`); of two Players, the one with the higher score, the first on a tie, `null` never winning; how many Lights are on, as a static count |
| 112 to 116 | an Age kept from 0 to 130, with a birthday; a Time printed as `9:05`, equal when the hour and minute match; a Sale that extends Item and gives back the money saved by a percent; a Boss whose pay is a Worker's pay plus 100; `Shape.kind`: `square`, `2x3` or `shape`, with `instanceof` |
| 117 to 120 | an abstract Pass: 3 plus a price a day for an Adult and a Kid; an interface Priced, with a Book priced by its full hundreds of pages and a Pen; a Cart of up to 10 Items and their total; parking fees of cars and bikes from a text of letters, then the total (`file`) |
| 121 to 125 | x moved to box 0 of a list, if the list holds it; the multiples of k taken out of a list with an Iterator and given back in a new list; whether the brackets `( ) [ ]` of a text are each closed by their own kind in order, with a stack; how many different values of a list come more than once; a list of words translated by a map, a word that is not a key kept |
| 126 to 129 | the keys printed bucket by bucket for n buckets (`k % n`), as a HashSet would; how many keys the fullest of n buckets holds; a Seat key class (a row letter and a number) with `equals` and `hashCode`; the most common word of a list, the first met on a tie |
| 130 to 132 | Teams sorted by points, most first, then by name (`Comparable`); the total points of each name, names A to Z (`TreeMap`); the boxes `i j` of the first pair of an array that adds up to a target, by one pass with a map, or `none` (`file`) |
| 133 to 135 | how many trips have km / hours of 50 or more, a trip of 0 hours left out by a check before the division; the dish whose number (from 1) is given as a text, `bad` for a text that is not a number and `none` for no such dish (two catches); a Pump that prints on, the number of a text, then off in `finally`, and gives the number back, letting the exception go on |
| 136 to 138 | a Disk: the size in box k or an `IOException` `no file k` (`throws`), and the total of the wanted boxes, each miss printed; a Tank with a capacity whose `fill` throws the learner's own checked `Spill` (`spill k`) and then changes nothing; marks from 0 to 100 read from texts, each bad one printed as not a number or out of range (an exception of the learner's own), then the count and the total (`file`) |
| 139 to 141 | an interface Deal (a price to a new price) and a Till whose `best` gives back the lower of two Deals' new prices; a Digits whose `endsIn(d)` gives back a Predicate (ends in d) and whose `first` gives back the first number of a list it accepts, or -1; a Nums whose `byLast` gives back a new list sorted by last digit, then smaller first (`comparing(Nums::last)`, `thenComparing`) |
| 142 to 144 | the words of 3 letters or more as `#` and capitals (`cat` → `#CAT`), with a stream; the k highest different scores, highest first (`distinct`, `sorted`, `limit`); the longest word of a list, the first on a tie, `""` for none, with `reduce` |
| 145 to 148 | how many marks of 40 or more in each band of ten (`groupingBy`, `counting`); `best 92` or `no scores` (`max`, `Optional.map`, `orElse`); the places of a list whose count is below min (`IntStream.range`); a report on a list of Orders: the total cost and the names of those costing 20 or more, A to Z (`file`) |
| T1 to T5 (TypeScript) | the sum of the first n odd numbers, printed once after the loop (kept from TS3); the average of the whole numbers a to b, then that average rounded down (`1, 4` → `2.5 2`); `empty`, `right` or `wrong` for what was typed (a text or a number) against a number answer, with `===`; marks given, missing (`null`) and their total, with 0 a real mark (`given 3, missing 1, total 16`); one line per room, with its host or `nobody` (`?.`, `??`) and its seats or 2, 0 kept, then the total |
| T6 to T11 (TypeScript) | an `interface` Item whose price is a number or a text, and the total of an array of Items; `countWhere`: how many numbers pass a test function; `makeLimiter`: a function that answers `true` for its first `limit` calls, each limiter with its own count; `older`: a new array of new people, each `years` older, the given people unchanged; `stockReport`: `in stock 2, total 5` with `filter` and `reduce`; a `Playlist` class whose `next()` goes round the songs, or `none` |
| T12 to T17 (TypeScript) | `later`: each word printed after its length times `ms` by `setTimeout`, then `done` after the longest; `check(n)`: a promise fulfilled with `ok n` after `n` times 10 ms, or rejected at once with `Error("bad n")`; `wait` and `typeSlowly`: an async function that prints a word's letters one by one, awaiting `ms` before each, and gives back its length; `attempt(task, tries)`: retry an async task, printing `try i: message` on each error, then the result or `gave up`; `totalPrice`: all prices asked for at once with `Promise.all`, their sum, or -1 if one request fails; a whole test file: steps awaited in turn, 10 ms each, `failed at x` or `passed in N ms` (`file`) |

Stage 2 Watch, Trace and Fix programs that later stages must not repeat as their own Write:

- **Stage 3.** Day 24's Write is a solid rectangle, which is Day 34's idea: Day 34 needs another Write. Day 27's number triangle (`1 / 1 2 / 1 2 3`) is Day 45's. Day 28 Watch 1 and 3 are the upside-down left triangle of stars (Day 36), and Day 29 Watch 1 is the right-aligned triangle of stars (Day 37): P3 either gives Days 36 and 37 Writes that are new (for example other symbols or two shapes in one) or changes what they teach, and does not repeat these Watches as Writes. The Writes of Days 25, 26, 28 and 29 are not Stage 3 lessons and must not be reused there.
- **Stage 4.** Day 17 counts digits with `n / 10` in Watch 2 and 3, the Trace and the Fix, so Day 52 does not repeat that as its Write. `% 10` and `/ 10` are not new in Stage 4 either: Day 2 (Watch 3, the Trace and `p3`) already shows the last digit and the rest, so Day 51 starts from that. Printing the digits backwards and adding the digits are Day 51 to 53's, and no Stage 2 Write uses them. Day 18's Write (the largest divisor below n) and Watch 1 (the first divisor) are divisor searches: Days 56 and 57 plan other Writes. Day 22's product of the odd numbers and Day 59's factorial share the `long` product; Day 59's Write is the factorial, not the odd product. Day 23's `i * i <= n` loop is the loop of Day 57's square-root test: Day 57's Write is not "the smallest square above n".

---

# Stages 3 to 11: day list

Each line: day, lesson id suffix, title, and the idea in a few words. Full specifications (concept, watch segments, planted bug, from-scratch problem with edge tests, mutants, warm-up) are written per stage in `docs/curriculum/stage-NN.md` by milestones P3 to P11, in exactly the form used above.

## Stage 3: Patterns (Days 33 to 50)

Every lesson uses the character grid with dots and the two-counter grid. Every lesson starts from a row table (row number against what the row contains) before any code.

Full specification: `docs/curriculum/stage-03.md` (P3). The titles and ideas below are kept; where a Write is a variation on the day's shape, that file says why.

| Day | Lesson | Title | Idea |
|---|---|---|---|
| 33 | s03-l01 | Reading a pattern | Rows, columns and the row table: the method used for every pattern |
| 34 | s03-l02 | Solid square and rectangle | The fixed-limit nest, now read as a picture |
| 35 | s03-l03 | Left triangle | Row i has i stars |
| 36 | s03-l04 | Upside-down left triangle | Row i has n - i + 1 stars |
| 37 | s03-l05 | Right-aligned triangle | Spaces then stars |
| 38 | s03-l06 | Upside-down right-aligned triangle | Spaces grow while stars shrink |
| 39 | s03-l07 | Pyramid | n - i spaces, 2i - 1 stars |
| 40 | s03-l08 | Upside-down pyramid | The pyramid's formulas reversed |
| 41 | s03-l09 | Diamond | Two halves, two outer loops |
| 42 | s03-l10 | Hollow square | A condition inside the inner loop: border or not |
| 43 | s03-l11 | Hollow triangle | First column, last column of the row, last row |
| 44 | s03-l12 | Hollow pyramid and hollow diamond | Border conditions on a centred shape |
| 45 | s03-l13 | Number triangles | Print j, print i: `1 / 1 2 / 1 2 3` and `1 / 2 2 / 3 3 3` |
| 46 | s03-l14 | Floyd's triangle | A counter that keeps going across rows |
| 47 | s03-l15 | Palindrome rows | Count up then down: `1 / 121 / 12321` |
| 48 | s03-l16 | Letter patterns | char arithmetic in a pattern: `A / AB / ABC` |
| 49 | s03-l17 | Pascal's triangle | Each value from the one before it in the row |
| 50 | s03-l18 | Stage 3 finale: butterfly | Two mirrored triangles with a gap, in `file` mode |

## Stage 4: Number logic (Days 51 to 62)

Main visualizer: digit peeling, with the iteration table.

Full specification: `docs/curriculum/stage-04.md` (P4). The titles and ideas below are kept; where a Write is a variation on the day's idea, that file says why. Day 59's Write is the sum 1! + ... + n!, not the factorial itself (see the note for Stage 4 above and `stage-04.md`).

| Day | Lesson | Title | Idea |
|---|---|---|---|
| 51 | s04-l01 | The last digit, and the rest | `% 10` and `/ 10` |
| 52 | s04-l02 | Counting and adding digits | Peel until nothing is left |
| 53 | s04-l03 | Reversing a number | `rev = rev * 10 + d` |
| 54 | s04-l04 | Palindrome numbers | Reverse, then compare with a saved copy |
| 55 | s04-l05 | Armstrong numbers | Digits raised to a power and summed |
| 56 | s04-l06 | Factors and perfect numbers | Trying every divisor |
| 57 | s04-l07 | Is it prime? | Stop at the first divisor; test only up to the square root |
| 58 | s04-l08 | Primes in a range | A prime test inside a loop |
| 59 | s04-l09 | Factorial | A running product, and where `long` runs out |
| 60 | s04-l10 | Fibonacci | Two variables moving forward together |
| 61 | s04-l11 | GCD and LCM | Euclid's method by remainders |
| 62 | s04-l12 | Stage 4 finale: Armstrong numbers in a range | A digit loop inside a range loop, in `file` mode |

## Stage 5: Methods and recursion (Days 63 to 82)

Main visualizers: stack frames, then the call tree. From here on the learner chooses every signature.

Full specification: `docs/curriculum/stage-05.md` (P5). The titles and ideas below are kept. Several Writes take the day's idea to another problem, because the program the idea names is the lesson's own Watch, Trace or Fix: Day 71 (whether the digits increase), Day 76 (a product with only `+`), Day 79 (the largest digit), Day 80 (paths across a grid), Day 81 (a power of 2, both ways). That file says why.

| Day | Lesson | Title | Idea |
|---|---|---|---|
| 63 | s05-l01 | Calling a method | Execution jumps away and comes back |
| 64 | s05-l02 | Parameters | Argument values are copied into the new frame |
| 65 | s05-l03 | Return values | A value flows back to the caller; `return` ends the method |
| 66 | s05-l04 | Printing is not returning | The most common confusion, side by side |
| 67 | s05-l05 | Choosing a signature | From a sentence to name, parameters and return type |
| 68 | s05-l06 | Scope | Locals live in their own frame; the same name twice |
| 69 | s05-l07 | Pass-by-value | The caller's variable does not change; why swap fails |
| 70 | s05-l08 | Methods calling methods | Three frames deep and back |
| 71 | s05-l09 | boolean methods and early return | `isPrime`, `isPalindrome` |
| 72 | s05-l10 | Overloading | Same name, different parameters: which one runs |
| 73 | s05-l11 | Splitting a problem into methods | A pattern built from `printRow` |
| 74 | s05-l12 | Static fields and hiding | State shared between calls; a local with the same name |
| 75 | s05-l13 | Recursion: a method that calls itself | Base case and countdown |
| 76 | s05-l14 | Recursion: values coming back | Factorial and sum, read off the stack |
| 77 | s05-l15 | Before or after the call | Printing on the way down and on the way back |
| 78 | s05-l16 | When the base case is wrong | Runaway recursion and StackOverflowError |
| 79 | s05-l17 | Recursion on digits | Sum of digits, power, reverse |
| 80 | s05-l18 | Tree recursion | Fibonacci, the call tree, repeated work |
| 81 | s05-l19 | Loop or recursion | The same problem both ways |
| 82 | s05-l20 | Stage 5 finale: a program of three methods | Design and write them all, in `file` mode |

## Stage 6: Arrays (Days 83 to 96)

Main visualizer: indexed boxes with pointer markers.

| Day | Lesson | Title | Idea |
|---|---|---|---|
| 83 | s06-l01 | Array basics | Create, index, length, default values |
| 84 | s06-l02 | Walking an array | `for`, for-each, sum and average |
| 85 | s06-l03 | Largest and smallest | A running best, and where it is |
| 86 | s06-l04 | Arrays are references | Two names for one array; arrays passed to methods |
| 87 | s06-l05 | Linear search | Found index or -1; going past the end |
| 88 | s06-l06 | Counting with an array | A slot per value |
| 89 | s06-l07 | Reversing in place | Two pointers and a swap |
| 90 | s06-l08 | Two pointers on sorted data | Pair with a given sum; palindrome check |
| 91 | s06-l09 | Bubble sort | Nested loops and swaps |
| 92 | s06-l10 | Selection sort and insertion sort | Two more ways to order |
| 93 | s06-l11 | Binary search | `lo`, `hi`, `mid` closing in |
| 94 | s06-l12 | 2D arrays | Rows of arrays; nested traversal |
| 95 | s06-l13 | Matrix operations | Transpose, diagonals, multiplication |
| 96 | s06-l14 | Stage 6 finale: rotate an array by k | In `file` mode |

Full specification: `docs/curriculum/stage-06.md` (P6). The titles and ideas below are kept. Several Writes take the day's idea to another problem, because the program the idea names is the lesson's own Watch, Trace or Fix, or a later stage's: Day 85 (the largest minus the smallest), Day 87 (the last x, searching down), Day 88 (a chart of marks), Day 89 (reversing part of an array), Day 90 (the values two sorted arrays share), Day 91 (counting the swaps), Day 92 (a value put into a sorted array), Day 93 (the first box at or above x), Day 94 (column sums), Day 95 (whether a grid equals its transpose). That file says why.

## Stage 7: Strings (Days 97 to 106)

Main visualizers: indexed boxes for characters; heap graph with `showStrings` for identity.

| Day | Lesson | Title | Idea |
|---|---|---|---|
| 97 | s07-l01 | A String is indexed characters | `length`, `charAt`, a loop |
| 98 | s07-l02 | Strings never change | Immutability, `==` against `equals`, the literal pool |
| 99 | s07-l03 | The core methods | `substring`, `indexOf`, `contains`, `compareTo` |
| 100 | s07-l04 | StringBuilder | Changing text in place; why loops need it |
| 101 | s07-l05 | Reverse and palindrome | Two pointers on a String |
| 102 | s07-l06 | Counting characters | Vowels, and a count per letter |
| 103 | s07-l07 | Character arithmetic | Case switching, digits inside text |
| 104 | s07-l08 | Words | `split`, reversing word order, capitalizing |
| 105 | s07-l09 | Classic problems | Anagrams, first character that does not repeat |
| 106 | s07-l10 | Stage 7 finale: compress a String | `aaabb` becomes `a3b2`, in `file` mode |

Full specification: `docs/curriculum/stage-07.md` (P7). The titles and ideas above are kept. Every Write but Day 106's takes the day's idea to another problem, because the program the idea names is the lesson's own Watch, Trace or Fix, or a later stage's: Day 97 (at how many places two words differ), Day 98 (words equal to the one before), Day 99 (the parts around a dash swapped), Day 100 (all but the last k characters hidden), Day 101 (letters to change for a palindrome), Day 102 (the missing letters), Day 103 (the number made by the digits), Day 104 (each word backwards), Day 105 (the first letter met again). That file says why.

## Stage 8: OOP (Days 107 to 120)

Main visualizer: heap graph.

| Day | Lesson | Title | Idea |
|---|---|---|---|
| 107 | s08-l01 | Class and object | Fields, `new`, a reference to the heap |
| 108 | s08-l02 | Instance methods and this | Which object a method is working on |
| 109 | s08-l03 | Constructors | Default, with parameters, overloaded, `this(...)` |
| 110 | s08-l04 | References | Two variables one object, `null`, objects passed to methods |
| 111 | s08-l05 | static and instance | One per class against one per object |
| 112 | s08-l06 | Encapsulation | `private` fields, getters, setters that check |
| 113 | s08-l07 | toString and equals | The same data is not the same object |
| 114 | s08-l08 | Inheritance | `extends`, `super`, the constructor chain |
| 115 | s08-l09 | Overriding and polymorphism | The object decides which method runs |
| 116 | s08-l10 | Casting objects | Upcast, downcast, `instanceof`, ClassCastException |
| 117 | s08-l11 | Abstract classes | A method every child must supply |
| 118 | s08-l12 | Interfaces | A promise of methods; implementing several |
| 119 | s08-l13 | Objects working together | Has-a, arrays of objects, one loop over many types |
| 120 | s08-l14 | Stage 8 finale: a small model | A hierarchy and a program that uses it, in `file` mode |

Full specification: `docs/curriculum/stage-08.md` (P8). The titles and ideas above are kept. Each Write is a small class, or two, that the day's idea needs, and Day 120 is the car park that the finale names: Day 107 (a Range made by a `static` method, as constructors come on Day 109), Day 108 (a Score with a best), Day 109 (an Order with two constructors), Day 110 (the winner of two Players), Day 111 (how many Lights are on), Day 112 (an Age kept in a range), Day 113 (a Time with `toString` and `equals`, without the `hashCode` of Day 128), Day 114 (a Sale that extends Item), Day 115 (a Boss's pay), Day 116 (`Shape.kind`), Day 117 (an abstract Pass), Day 118 (an interface Priced), Day 119 (a Cart of Items). Day 113 uses `instanceof` and a cast as the fixed first lines of `equals`, before Day 116 explains them. That file says why, and what each lesson needs from J8a, J8b and M39.

## Stage 9: Collections and hashing (Days 121 to 132)

Main visualizers: indexed boxes for lists; HashMap buckets.

| Day | Lesson | Title | Idea |
|---|---|---|---|
| 121 | s09-l01 | ArrayList | A list that grows; `remove(int)` against `remove(Object)` |
| 122 | s09-l02 | Changing a list while walking it | Iterator, and ConcurrentModificationException |
| 123 | s09-l03 | Queue and stack | First in first out; last in first out |
| 124 | s09-l04 | HashSet | One of each |
| 125 | s09-l05 | HashMap | Keys to values; `put`, `get`, `getOrDefault`, walking entries |
| 126 | s09-l06 | Inside HashMap: hash to bucket | `hashCode`, index, bucket |
| 127 | s09-l07 | Inside HashMap: collisions and growth | Chains, load factor, resize |
| 128 | s09-l08 | equals and hashCode | A key class that breaks the map, then fixed |
| 129 | s09-l09 | Counting with a map | Frequencies, most common, first unique |
| 130 | s09-l10 | Comparable and Comparator | Telling a sort how to order objects |
| 131 | s09-l11 | Ordered maps and sets | TreeMap, LinkedHashMap; choosing a collection |
| 132 | s09-l12 | Stage 9 finale: two numbers that add up | One pass with a map, in `file` mode |

Full specification: `docs/curriculum/stage-09.md` (P9). The titles and ideas above are kept. Every Write but Day 132's takes the day's idea to another problem, because the program the idea names is the lesson's own Watch, Trace or Fix, or a later stage's: Day 121 (x moved to box 0), Day 122 (the multiples of k taken out and given back), Day 123 (brackets of two kinds; one kind is the Fix), Day 124 (how many values come more than once), Day 125 (words translated by a map), Day 126 (the keys printed bucket by bucket), Day 127 (the fullest bucket's count), Day 128 (a Seat key class, not Day 113's Card), Day 129 (the most common word, the first on a tie), Day 130 (Teams by points, then by name), Day 131 (the total points of each name, A to Z). Day 132 is the pair that adds up, as named. Days 130 and 131 come close to Days 141 (`thenComparing`) and 145 (`groupingBy`), which must not take them as their Writes. That file says why, and what each lesson needs from J9a, J9b and M45.

## Stage 10: Exceptions (Days 133 to 138)

Main visualizer: exception unwinding.

| Day | Lesson | Title | Idea |
|---|---|---|---|
| 133 | s10-l01 | What an exception does | Throw point, unwinding, crash |
| 134 | s10-l02 | try and catch | Control jumps; several catches; order |
| 135 | s10-l03 | finally | It always runs, even past a return |
| 136 | s10-l04 | Checked and unchecked | `throws`: handle here or pass upward |
| 137 | s10-l05 | throw and your own exceptions | Creating and raising one |
| 138 | s10-l06 | Stage 10 finale: validated input | A custom exception in a small program, in `file` mode |

Full specification: `docs/curriculum/stage-10.md` (P10). The titles and ideas above are kept. Every Write but Day 138's takes the day's idea to another problem: Day 133 (how many trips are fast, with a check before the division, as no Write can end in a crash), Day 134 (the dish with a number given as a text, two catches), Day 135 (a Pump that switches off in `finally`), Day 136 (a Disk whose `size` throws an `IOException` and whose `total` catches it), Day 137 (a Tank that throws its own `Spill`). Day 138 is validated input, as named, with marks. `throw` starts on Day 136, a day early, with built-in types: a checked exception needs a method that throws it, and nothing in J10's library throws an `IOException`; Day 137 keeps its own exception classes. Day 138 comes close to Day 144 (`count` and `sum`), which must not take it as its Write. That file says why, and what each lesson needs from J10 and M48.

## Stage 11: Java 8 (Days 139 to 148)

Main visualizers: stack frames for lambdas; stream pipeline.

| Day | Lesson | Title | Idea |
|---|---|---|---|
| 139 | s11-l01 | From anonymous class to lambda | A lambda is a method passed as a value |
| 140 | s11-l02 | Functional interfaces | Predicate, Function, Consumer, Supplier; captured variables |
| 141 | s11-l03 | Method references and comparators | `Type::method`, `comparing`, `thenComparing` |
| 142 | s11-l04 | Streams: the pipeline | Source, filter, map, collect; one element at a time |
| 143 | s11-l05 | Order of operations | `sorted`, `distinct`, `limit`, `skip`; stopping early |
| 144 | s11-l06 | Down to one value | `reduce`, `count`, `sum`, `max`, `anyMatch` |
| 145 | s11-l07 | Collectors | `toList`, `joining`, `groupingBy`, `counting` |
| 146 | s11-l08 | Optional | A box that may be empty |
| 147 | s11-l09 | Loops rewritten as streams | Earlier problems, both ways |
| 148 | s11-l10 | Stage 11 finale: a report from a list of objects | In `file` mode |

Full specification: `docs/curriculum/stage-11.md` (P11). The titles and ideas above are kept. Every Write takes the day's idea to a problem no earlier Write used: Day 139 (a Till that keeps the lower of two Deals' prices), Day 140 (a Predicate made from a digit, and the first number it accepts), Day 141 (numbers sorted by their last digit with `comparing`, the given list unchanged), Day 142 (`#` tags from words of 3 letters or more), Day 143 (the k highest different scores), Day 144 (the longest word, with `reduce`), Day 145 (marks counted by band with `groupingBy`), Day 146 (`best 92` or `no scores`, with `Optional`), Day 147 (the places of the counts below a limit, with `IntStream.range`). Day 148 is the report from a list of objects, as named: the total cost and the big orders. Day 141's Write is nearest to Day 130's (two sort keys); Day 147 shows earlier problems both ways in Watch 1 and 2 and the Fix, not as its Write, which would repeat a Write. That file says why, and what each lesson needs from J11a, J11b and M50 to M52.

---

# TypeScript delta course (later)

Built by milestones TS1 to TS7, after Stage 8 and before Stages 9 to 11 (the user's decision of 2026-12-13, in `PROGRESS.md`). It assumes the Java course to Stage 8 and teaches only what differs, plus async/await for Playwright. Same five phases, same gating. Lesson ids `typescript-s01-l01` to `typescript-s01-l17`, one stage, `s01` "What differs from Java".

| Day | Title | Difference from Java |
|---|---|---|
| T1 | let, const and var | Block scope, hoisting, the dead zone before a declaration |
| T2 | One number type | No int: `7 / 2` is 3.5; no overflow wrap |
| T3 | == and === | Coercion; why `===` is the default |
| T4 | Truthy and falsy | `0`, `""`, `null`, `undefined`, `NaN` in a condition |
| T5 | null and undefined | Two kinds of nothing; `?.` and `??` |
| T6 | Type annotations | Types that are checked and then erased; unions; interfaces as shapes |
| T7 | Functions are values | Function expressions and arrow functions |
| T8 | Closures | A function keeps the variables it was born with |
| T9 | Objects and arrays | Literals, destructuring, spread; references as in Java |
| T10 | map, filter, reduce | The stream pipeline, eager and built in |
| T11 | Classes, briefly | What is the same, what is not |
| T12 | Callbacks and the event loop | Run-to-completion; the task queue |
| T13 | Promises | Pending, fulfilled, rejected; `then` and the microtask queue |
| T14 | async and await | A function that pauses and resumes |
| T15 | Errors in async code | `try`/`catch` with `await`; a forgotten `await` |
| T16 | One after another, or together | Awaits in sequence against `Promise.all` |
| T17 | Finale: a Playwright-shaped test | Awaited steps in order, in `file` mode |

Event-loop visualizer from T12 on.

Full specification: `docs/curriculum/typescript.md` (TS5). The titles and ideas above are kept. Modes: `body` for T1 to T5, `functions` for T6 to T10 and T12 to T16, `types` for T11, `file` for T17. Every Write is new in the course: T12 to T17 give async and await six lessons of practice, ending in a test of Playwright's shape. The file lists three design defects of `:lesson` (V36 for TypeScript `file` inputs and Node running without the `file` inputs in `TypeScriptLessonsTest`: both settled by TS7 part 2; driver-line feedback keyed on Java's codes: milestone TS8) and one checker gap (TS2783, built by TS6).
