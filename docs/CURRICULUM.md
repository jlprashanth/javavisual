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
- **The from-scratch problem is always a program the learner has not seen in the lesson.**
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
- **Watch.** (1) `7 / 2` next to `7 / 2.0`. (2) `double avg = (a + b) / 2;` next to `/ 2.0`. (3) `1 / 2 * 4.0` next to `4.0 * 1 / 2`.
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
- **Watch.** (1) `(int) 3.99` and `(int) -3.99`. (2) `(double) a / b` next to `(double) (a / b)`. (3) `'a' + 1` is 98; `(char) ('a' + 1)` is `b`; `c - 'a'` is a letter's position.
- **Trace table.** Program (3).
- **Planted bug.** `double pct = (double) (score / total) * 100;` gives `0.0` for 45 out of 60. The cast comes too late.
- **From scratch** (`body`, inputs `char c` a lowercase letter, `int k` from 0 to 25). Print the letter k places after c. After z, continue from a.
  - `'a', 1` → `b` [example]
  - `'y', 3` → `b` [edge: wraps around]
  - `'z', 1` → `a` [edge: wraps from z]
  - `'m', 0` → `m` [edge: no shift]
  - `'a', 25` → `z`
- **Mutants.** No wrap-around. Prints the number (cast missing). `% 25`.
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
- **Watch.** (1) `"40" + "2"` next to `Integer.parseInt("40") + Integer.parseInt("2")`. (2) `Integer` 127 == 127 is true, 128 == 128 is false, `equals` is true; heap graph with `showStrings`. (3) `n % 2 == 0 ? "even" : "odd"`.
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
- **Watch.** (1) The skeleton: where a program starts and ends. (2) A tiered calculation (shipping cost by weight) followed for one input.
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

### Day 13 · `java-s02-l01` · while: repeat while a condition is true

- **Concept.** Check the condition, run the body, go back to the check. Something in the body must move toward the end.
- **Watch.** (1) Count 1 to 3 with the iteration table. (2) The same loop with `n = 0`: the body never runs. (3) The loop with `i++` removed: it never ends (`ends: "limit"`).
- **Trace table.** One row per round; columns `i` and the output line so far.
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
- **Planted bug.** `i < 10` prints only nine lines of a ten-line table.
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
- **Planted bug.** `i > 0` in a countdown that should include 0.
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
- **From scratch** (`body`, input `int n`, 0 or more). Print how many digits n has.
  - `99999` → `5` [example]
  - `0` → `1` [edge: zero has one digit]
  - `7` → `1`
  - `10` → `2` [edge: power of ten]
  - `1000000` → `7`
- **Mutants.** A plain `while` loop. Condition `n > 9`. Counter starts at 1.
- **Warm-up.** Day 13.

### Day 18 · `java-s02-l06` · break: leaving a loop early

- **Concept.** `break` ends the loop at once. The code after the loop carries on. It nearly always sits inside an `if`.
- **Watch.** (1) Searching for the first divisor of 91, with `break`. (2) The same without `break`: the last divisor wins. (3) `while (true)` with a `break`.
- **Trace table.** Program (1); columns `i`, `n % i`, `divisor`.
- **Planted bug.** `break` sits after the `if` instead of inside it, so the loop stops in round 1.
- **From scratch** (`body`, input `int n`, 2 or more). Print the smallest divisor of n that is greater than 1.
  - `9` → `3` [example]
  - `2` → `2` [edge: smallest input]
  - `49` → `7`
  - `97` → `97` [edge: prime]
  - `100` → `2`
- **Mutants.** No `break`. Starts dividing at 1. Prints inside the loop.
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
- **From scratch** (`body`, inputs `int b`, `int e` with e 0 or more). Print b to the power e as a `long`, using a loop.
  - `2, 10` → `1024` [example]
  - `5, 0` → `1` [edge: power zero]
  - `0, 3` → `0` [edge: base zero]
  - `1, 50` → `1`
  - `2, 40` → `1099511627776` [edge: past the int range]
  - `-2, 3` → `-8` [edge: negative base]
- **Mutants.** Starts at 0. `int` result. One round too many. Multiplies by `e`.
- **Warm-up.** Day 5.

### Day 23 · `java-s02-l11` · Loops that stop on a value, not a count

- **Concept.** Sometimes the number of rounds is unknown. The loop runs until the value being built passes a test.
- **Watch.** (1) Doubling until the value reaches 50. (2) The same when the target is itself a power of 2. (3) The `<=` version, which goes one round too far.
- **Trace table.** Program (1); columns `p`, the condition's result.
- **Planted bug.** `while (p <= n)` overshoots when n is a power of 2.
- **From scratch** (`body`, input `int n`, 1 or more). Print the smallest power of 2 that is at least n.
  - `3` → `4` [example]
  - `1` → `1` [edge: smallest input]
  - `2` → `2` [edge: already a power of 2]
  - `1024` → `1024` [edge: already a power of 2]
  - `1025` → `2048`
- **Mutants.** `<=`. Starts at 2. Adds 2 instead of doubling.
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
- **From scratch** (`body`, inputs `int rows`, `int cols`). Print `rows` lines. Each line shows the numbers 1 to cols with a space between them.
  - `2, 3` → `1 2 3` / `1 2 3` [example]
  - `1, 1` → `1` [edge: single cell]
  - `3, 1` → `1` / `1` / `1` [edge: one column]
  - `0, 3` → nothing [edge: no rows]
- **Mutants.** Prints `i`. `println` in the inner loop. No `println` at all.
- **Warm-up.** Day 24.

### Day 26 · `java-s02-l14` · Using both counters

- **Concept.** The body can use `i` and `j` together. Each cell of the grid is computed from its row and its column.
- **Watch.** (1) A 3 by 3 grid of `i * j`. (2) The same grid of `i + j`. (3) Printing only `i`, then only `j`: rows alike, then columns alike.
- **Trace table.** Program (1); columns `i`, `j`, `i * j`.
- **Planted bug.** The body prints `i * i`.
- **From scratch** (`body`, input `int n`). Print an n by n multiplication grid: row i shows i x 1 up to i x n with a space between the numbers.
  - `3` → `1 2 3` / `2 4 6` / `3 6 9` [example]
  - `1` → `1` [edge: single cell]
  - `0` → nothing [edge: empty grid]
  - `4` → `1 2 3 4` / `2 4 6 8` / `3 6 9 12` / `4 8 12 16`
- **Mutants.** `i + j`. `i * i`. Inner limit fixed at 10.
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
- **Planted bug.** `j <= n - i`.
- **From scratch** (`body`, input `int n`). Print an upside-down triangle: n stars on the first line, then n - 1, down to 1.
  - `4` → `****` / `***` / `**` / `*` [example]
  - `1` → `*` [edge: one row]
  - `0` → nothing [edge: zero rows]
  - `5` → `*****` / `****` / `***` / `**` / `*`
- **Mutants.** `n - i`. `j <= i` (upright triangle). `j <= n` (square).
- **Warm-up.** Day 27.

### Day 29 · `java-s02-l17` · Two inner loops in one row

- **Concept.** One row can have two parts: spaces first, then stars. Each part is its own inner loop with its own formula.
- **Watch.** (1) A right-aligned triangle for n = 3 with dots on. (2) The table of row against spaces and stars. (3) The spaces loop removed: the triangle falls back to the left.
- **Trace table.** One row per outer round; columns `i`, spaces, stars.
- **Planted bug.** The spaces loop runs to `i` instead of `n - i`.
- **From scratch** (`body`, input `int n`). Print a right-aligned triangle: row i has n - i spaces and then i stars.
  - `3` → `  *` / ` **` / `***` [example]
  - `1` → `*` [edge: one row]
  - `0` → nothing [edge: zero rows]
  - `5` → `    *` / `   **` / `  ***` / ` ****` / `*****`
- **Mutants.** Spaces run to `i`. No spaces. Spaces after the stars.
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

---

# Stages 3 to 11: day list

Each line: day, lesson id suffix, title, and the idea in a few words. Full specifications (concept, watch segments, planted bug, from-scratch problem with edge tests, mutants, warm-up) are written per stage in `docs/curriculum/stage-NN.md` by milestones P3 to P11, in exactly the form used above.

## Stage 3: Patterns (Days 33 to 50)

Every lesson uses the character grid with dots and the two-counter grid. Every lesson starts from a row table (row number against what the row contains) before any code.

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

---

# TypeScript delta course (later)

Built after the Java course, by milestones TS1 to TS7. It assumes all of the above and teaches only what differs, plus async/await for Playwright. Same five phases, same gating. Lesson ids `typescript-s01-l01` and so on. Detailed specifications are written in milestone TS5 (`docs/curriculum/typescript.md`).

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
