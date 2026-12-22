# Stage 9: Collections and hashing (Days 121 to 132)

The full specification of the 12 Stage 9 lessons, written by P9 (2026-12-11) for the lesson milestones M46 and M47, which build on M43 (level J9a), M44 (level J9b) and M45 (the HashMap buckets visualizer). It follows "P milestones: the rules" in `MILESTONES.md` and has the form of `docs/curriculum/stage-08.md`: every program, note, answer and text is given in full, so that a lesson file can be written from its entry without new decisions.

**Written ahead of the interpreter.** By the user's decision (2026-12-10), the P milestones run ahead of their stages' build milestones. The interpreter at commit `15954e1` implements levels J1 to J4. It runs no method other than `main` (J5, M24), no array (J6, M30), no String method of J7 (M34), no class but `Main` (J8a and J8b, M37 and M38) and no collection (J9a and J9b, M43 and M44). `types` mode (M39), the heap graph (M34b) and the buckets visualizer (M45) do not exist yet. So P9 could not check these lessons on it. Every expected output here was produced and checked with the JDK only. The comparison with the interpreter, the lesson validator and `QualityBarTest` on real lesson files come in the build milestones: M43 and M44 run the catalog's J9a and J9b cases, and M46 and M47 write these lessons as files and run every check on them. A difference found there is a mismatch to be fixed under their rules, and listed in `PROGRESS.md`.

## How the entries were made and checked

Every program in this file was compiled and run with the JDK (OpenJDK 21.0.13.1, Temurin): every Watch, Predict and Trace program, the Fix's code and fixed code with each Fix test, and the Write's reference solution and every mutant with each Write test. That is 523 runs: 72 Watch, Predict and Trace programs, 78 Fix runs, 77 reference runs and 296 mutant runs. `types`-mode programs were assembled as `INTERPRETER_SPEC.md` section 10.1 does: the classes, a blank line, `public class Main {`, `main` with the test's driver lines. Day 132's Write is in `file` mode: each test replaces the initializers of `a` and `target` (`inputOverrides`). Every output in this file is the JDK's, and so is every exception type and message.

**Step counts without the interpreter.** Step counts and step references (note positions, replays, trace rows) need a trace, and no J9 trace exists yet. As in P5 to P8, they were counted by a second run of every program with a counter added at each place where `INTERPRETER_SPEC.md` section 4 puts a step. The rules of `stage-08.md` are kept (`Start` and `End`; one step per statement after its effect; a `Condition` per check; a `for` loop's init and update; `Call` and `Return`; `New` and field starting values; `Throw` and `Unwind`), with these for Stage 9:

- **Library calls (rule 4.6).** A call that changes a collection (`add`, `remove`, `set`, `clear`, `push`, `pop`, `poll`, `offer`, `put`, `putIfAbsent`, `sort`, an iterator's `next` and `remove`, `Collections.sort`) gives one `Op` step when it is evaluated, before the step of the statement it is in: `boolean added = s.add(x);` is an `Op`, then a `Declare`. A call that only reads (`get`, `size`, `contains`, `containsKey`, `getOrDefault`, `peek`, `isEmpty`, `indexOf`, `firstKey`, `lastKey`, `hashCode`, `keySet`, `entrySet`, `iterator`, `hasNext`) gives none. A statement that is only such a call (`list.add(10);`) has the `Op` as its only step.
- **The learner's methods called by the library.** `compareTo`, `compare`, `equals` and `hashCode` of the learner's classes, called from inside `Collections.sort`, a `HashMap` or a `HashSet`, are calls like any other: `Call` and `Return` on their lines, each time the JDK calls them. Their number and order are the JDK's: a sort of fewer than 32 values compares as the JDK's binary insertion sort does, and a map compares the hashes first and calls `equals` only when they match.
- **Hash steps (rule 4.9),** only in the segments marked `detail: ["hash"]` (Days 126 and 127). Before the `Op` of each `add` or `put` on the marked collection, the counter adds `Hash` steps from a copy of the table kept beside the real one, as section 7 item 20 describes it: `HASH`, `INDEX`, one `COMPARE` for each key of the bucket's chain that is looked at, then `PLACE` (a new key, at the end of the chain) or `REPLACE` (an equal key found; for a set nothing changes), then `RESIZE` when the size passes 3/4 of the buckets. No `get`, `contains` or `containsKey` gets `Hash` steps (see "Interpreter features", point 4).
- **for-each over a collection.** As over an array: a `Condition` (true) and a `Declare` for each value, then a `Condition` (false).

The counter was first checked against the catalog. Of the 31 step checks (`steps` and `count`) of the catalog cases it can run, 28 match, among them TC-D01's 8 steps, TC-O01's `New` and `Declare` counts and TC-K11's 6 `Op` steps on one line. The other 3 use what no program here uses: two variables declared in one statement (TC-A03), a `++` inside an expression (TC-A05), and a step limit (TC-C15). 14 more cases have no step check it can run, because they use a style no program here uses (`try`, `throw`, labels, a stream over several lines, a `for` with an outside variable) or do not compile. The J9 cases check chains, not steps; the counter's copy of the table puts TC-K04's `"BB"` second in bucket 0 (one `COMPARE`, then the third `put` a `REPLACE`), and makes TC-K05's one `RESIZE` at the 13th `put`, as their checks say. A check run on every program of this file refuses the styles the counter cannot count. The counted run printed exactly what the plain run printed in all 523 runs.

These counts follow the specification's rules; the interpreter has not produced them. M46 and M47 check every count and every step reference again on the interpreter's traces.

The script that ran the programs also checked the rules that `stage-08.md` lists:

- **Counts and lengths.**
  - 2 to 4 Watch segments, with 1 to 4 notes of at most 120 characters each, no two on the same step.
  - Segment titles of at most 60 characters, Predict prompts of at most 120.
  - Each `why` at most 160 characters; the Fix story and `bugWhy` at most 160.
  - Two hints of at most 240 characters.
  - At most 4 Write prompt lines of at most 50 characters each.
  - 4 to 8 Write tests, with one example and at least two edge tests whose labels have at most 40 characters; 3 to 6 mutants. 2 to 4 Fix tests.
  - At most 40 lines in a program, and no code line longer than 80 characters.
- **Step references.** Every note, replay and trace row names a step that exists in that program's counted trace.
- **Step limits.**
  - Every Watch, Predict and Trace program stays within 200 steps. The largest is 85, Day 127's Watch 3 (13 `put`s with their hash steps).
  - Every reference run stays within 2000 steps. The largest is 300, Day 126's test 1 (16 buckets, each walking 5 keys).
- **Endings.** One Watch ends with a crash, and says so (`ends`): Day 122's Watch 1 (`ConcurrentModificationException`). No Predict or Trace program crashes. Each wrong answer differs from the answer.
- **Trace tables.** Each table has 3 to 12 rows. Each column is a variable that exists at every row; the first row is given, and at least half the cells are blank.
- **The Fix.** The code and the fixed code differ in one or two lines, the code fails at least one Fix test, and the fixed code passes every one.
- **Mutants.** Each mutant:
  - changes at most two lines, with `find` occurring once on its line;
  - compiles with `javac`;
  - fails at least one test;
  - never reaches 20,000 steps and never crashes;
  - gives outputs different from every other mutant.
- **Item 7, as `QualityBarTest` checks it.** With numbers and input names blanked, no method of the Write's solution is a method or `main` of any Watch, Predict, Trace or Fix of its lesson, nor of another Stage 9 Write. The problems themselves were compared by hand with the table of Writes in `CURRICULUM.md` and with the later stages' day lists (see "Where this differs").
- **Hint 2** has numbers and none of the code marks `; { } System == <= >= ++ -- += -= && || !=`. Hint 1 has none of them either.
- **V35.** No prompt line contains the header of a method or class of the solution.
- **One `warmupOk` item per lesson.**

Three rules were checked by hand, because no test reads them:

- **Item 11.** Every idea a Write needs is practised in a Predict, the Trace or the Fix of the same lesson before the Write, not in a Watch alone. Each entry ends with the table of these ideas and where each is practised. Every row was checked against the items of its lesson. "Plain use" marks an idea of an earlier lesson used as it was there.
- **No later Write.** No Write is a problem that a later stage plans as its own: exceptions of the learner's own (Days 137 and 138), comparators built with `comparing` and `thenComparing` (Day 141), streams and collectors (Days 142 to 147), and a report from a list of objects (Day 148). Days 130 and 131 come close to Days 141 and 145; see "Where this differs".
- **No repeated Write.** No Write repeats a Write of Days 1 to 120 (the table in `CURRICULUM.md`).

**Not checked here.** These need the J9 interpreter, `types` mode or the lesson files:

- V10: the interpreter's own checker accepts every program. `javac` accepted them.
- V11 to V13: the interpreter's outcomes and its differential check against the JDK.
- V21: visualizer lines against the interpreter's loop lines.
- `LessonValidator` and `QualityBarTest` on the files.
- `noTwoLessonsOfTheCourseShareAWarmUpItem`. The warm-ups were checked by hand against `stage-05.md` to `stage-08.md`.

## Rules for the whole stage

- **Mode.**
  - **Write:** `types` for Days 121 to 131; `file` for Day 132 (inputs `int[] a`, `int target`).
  - **Fix:** `types` on every day.
- **Programs.**
  - Every Watch, Predict and Trace program is a whole file (`"frame": "file"`). A program that uses a collection starts with `import java.util.*;` and a blank line, so `public class Main {` is line 3. `Main` comes first, any other class below it after a blank line.
  - `types`-mode code is the learner's classes alone; each test's driver is the body of `main` (`LESSON_FORMAT.md` section 9). The Fix's code and every Write solution start with `import java.util.*;` and a blank line, because the drivers use collections and the assembled program starts with the code (see "Interpreter features", point 1).
  - Lists are made with `new ArrayList<>()` and `add`, or with `new ArrayList<>(List.of(...))` when a list that can change starts with values; a list that never changes is `List.of(...)`.
  - The 72 Watch, Predict and Trace programs have 10 to 36 lines, and the median is 13. The longest are Day 128's and Day 130's, which write a class beside `Main`. No code line is longer than 80 characters.
- **The ramp of the stage.**
  - Days 121 to 123 are collections in order: a list that grows, walking it while it changes, then a queue and a stack.
  - Days 124 and 125 are collections by value: a set keeps one of each, a map pairs keys with values.
  - Days 126 to 128 open the hash table: hash and bucket, chains and growth, then what a key class must write.
  - Days 129 to 131 use what was built: counting with a map, sorting objects, and the maps that keep an order.
  - Day 132 puts a map to work on one classic problem.
- **The ramp of the Writes** (the learner's weak spots are loops, methods and the blank page). Each Write is one method, or one small class, and adds one thing to what the learner types:
  - Day 121: two list calls under an `if` (10 lines).
  - Day 122: a `while` loop with an Iterator, filling a new list (16 lines).
  - Day 123: a stack in a loop over a text, with three checks (25 lines, the longest method of the stage; its Fix is the same loop with one kind of bracket).
  - Day 124: two sets in one loop (14 lines).
  - Day 125: a map lookup for each word of a list (11 lines).
  - Day 126: a loop over the buckets with a loop over the keys inside it (14 lines).
  - Day 127: an array with a count for each bucket, and a running best (16 lines).
  - Day 128: a key class: two fields, a constructor, `equals` and `hashCode` (25 lines, most of them what any class needs).
  - Day 129: two loops: count, then the most common (19 lines).
  - Day 130: a `Comparable` class whose `compareTo` breaks a tie (19 lines).
  - Day 131: a `TreeMap` filled from two lists (12 lines).
  - Day 132: a whole program in `file` mode: one pass with a map (19 lines).
- **No signature in a prompt.** Every prompt names the classes and methods and says in words what they are given and what they give back. No prompt shows a parameter type or a return type.
- **Visualizers.**
  - `indexedBoxes` for a list, a queue or a stack (`VISUALIZERS.md` section 10 takes a `SeqObj`), with markers for the index variables.
  - `hashBuckets` for a `HashSet` or a `HashMap` (section 12), from Day 124 on; with `detail: ["hash"]` on every Watch of Days 126 and 127, its banner walks through hash, index, compare and place.
  - `heapGraph` on Day 128, where which object is which matters.
  - `stackFrames` wherever a method of the learner's classes runs, and on every Fix and Write.
  - `iterationTable` where the rounds of a loop matter.
  - Day 131's `TreeMap`, `TreeSet`, `LinkedHashMap` and `LinkedHashSet` have no visualizer (see "Interpreter features", point 9).
- **Predict input.**
  - Every answer is one line, so every item is `text`.
  - Each lesson has exactly one item with `warmupOk: true`.
- **Length.**
  - About 20 minutes: Days 121, 124 and 125.
  - About 25 minutes: Days 122, 123, 126, 127 and 129 to 131.
  - About 30 minutes: Days 128 and 132.
  - Every lesson has 3 Watch segments and 2 Predict items, except Day 123 (3 Predict) and Day 132 (2 Watch).
- **Nothing beyond J9.** No lambda or stream (Stage 11), no `try` or `throw` (Stage 10), no generic class of the learner's own, no `var`, no `PriorityQueue` printed (its order is the heap's, not sorted).
- **Nothing that depends on an object's own hash.** An object whose class writes no `hashCode` gets a hash the JDK picks at random each run, and the interpreter its own (`INTERPRETER_SPEC.md` section 7: `HeapId.n * 31`). So no program prints a set or a map of such keys, and no `detail: ["hash"]` segment holds one. Day 128's Watch 1 and 2 use such keys only through `get` and `size`, whose answers do not depend on the hash (see "Interpreter features", point 8).
- **Nothing the interpreter words its own way.** Day 125's planted bug stops with `NullPointerException` (Fix test 2); only its type is shown, as in Stage 8.

## Notation

The notation of `stage-08.md` is kept, with these changes:

- **Line numbers of Watch, Predict and Trace programs** are the file's own: line 1 is `import java.util.*;` when the program has it, and `public class Main {` when it has not (Day 128's `p2`, Day 130's `p1`).
- **Fix and Write code** in `types` mode is the classes alone, starting with `import java.util.*;`. The assembled program starts with them, so code line N is line N of the assembled program; the driver comes after them. Mutant line numbers count the solution's lines from 1, which are the same lines.
- **"line L, hit H, event Hash"** names the H-th `Hash` step of line L, counting every phase. The note says which phase it is (hash, bucket, compare, place, replace or resize); the phases come in the order given under "How the entries were made".
- **"line L, hit last"** is `{ "line": L, "hit": "last" }`.
- **`detail: ["hash"]`** on a Watch segment is `"detail": ["hash"]` (`LESSON_FORMAT.md`), which turns on `RunOptions.hashSteps`.
- **Visualizers.** `indexedBoxes(list; i)` is `{ "type": "indexedBoxes", "vars": ["list"], "pointers": ["i"] }`, as in `stage-07.md`; a list, a queue or a stack named in `vars` is drawn as its boxes, front or top first. `hashBuckets(m)` is `{ "type": "hashBuckets", "variable": "m" }`. `heapGraph`, `stackFrames` and `iterationTable(line L: x, y)` are as in `stage-08.md`.
- **Outputs.** Blocks show each line on its own line. Trailing spaces are not shown. "An empty line" is a line with nothing on it, which `System.out.println()` prints.

## Warm-ups

| Day | Warm-up item | Its idea |
|---|---|---|
| 121 | `java-s08-l13` `p2` | Day 119: a loop up to `count`, not the array's length, adds a field of each object in the array |
| 122 | `java-s09-l01` `p2` | Day 121: `remove(1)` removes box 1; `remove(Integer.valueOf(3))` removes the value 3 |
| 123 | `java-s09-l02` `p1` | Day 122: `it.remove()` takes out the value `next()` just gave, and the walk still reaches every value |
| 124 | `java-s09-l03` `p2` | Day 123: a queue gives the oldest value, a stack the newest; `peek` does not take |
| 125 | `java-s09-l04` `p1` | Day 124: `add` gives back false for a value the set has |
| 126 | `java-s06-l14` `p1` | Day 96: each value goes straight to box `(i + 1) % 4` of a second array |
| 127 | `java-s09-l06` `p1` | Day 126: an Integer's bucket is the number % 16; a set prints bucket by bucket |
| 128 | `java-s09-l07` `p2` | Day 127: a key found again in the chain keeps its place; its value is replaced |
| 129 | `java-s07-l09` `p2` | Day 105: two passes: count every letter, then the first letter whose count is 1 |
| 130 | `java-s09-l08` `p2` | Day 128: `31 * n + c` combines two fields; a `char` in arithmetic is its code |
| 131 | `java-s09-l05` `p1` | Day 125: `put` on a key that is there replaces its value; one pair per key |
| 132 | `java-s09-l09` `p1` | Day 129: the counting line; `getOrDefault` for a missing key |

Nine warm-ups are Stage 9 items, each marked `warmupOk: true` in its entry below. Three are earlier items, each the item whose idea its day builds on:

- **Day 126: `java-s06-l14` `p1`** (a box number kept inside 4 boxes with `%`, as a bucket is) and **Day 129: `java-s07-l09` `p2`** (counting, then a second pass, as Day 129 does with a map). Both are marked `warmupOk: true` already, and `stage-06.md` and `stage-07.md` leave them for later stages.
- **Day 121: `java-s08-l13` `p2`.** A list is an array that keeps its own count, so Day 121 builds on Day 119, whose marked item, `p1`, is Day 120's warm-up. As `LESSON_FORMAT.md` section 4 and the P rules allow for that case, M42, when it writes Day 119, marks `p2` `warmupOk: true` too. So Day 119 ends with two marked items, an exception to the rule of one, as Days 86, 74 and 98 are in `stage-08.md`. `stage-08.md` is not changed by P9; this section and `PROGRESS.md` carry the change. (The items Stage 8 leaves, Day 112's `p1`, Day 116's `p2` and Day 120's `p1`, are about `private`, casts and a running total of a hierarchy, which Day 121 does not build on.)

Of the Stage 9 items marked, Day 130's `p2`, Day 131's `p1` and Day 132's `p1` are left for later stages, as are the earlier items that `stage-08.md` leaves.

## Interpreter features

Levels J9a and J9b (`INTERPRETER_SPEC.md` section 6) cover what Stage 9 uses: `ArrayList`, `ArrayDeque` as a queue and a stack, `HashSet`, `HashMap`, `Map.Entry`, `Iterator` with `remove`, `List.of`, `Integer.valueOf` (J1b), `Collections.sort` with and without a comparator, `Comparable` and `Comparator` as classes, `TreeMap` with `firstKey` and `lastKey`, `TreeSet`, `LinkedHashMap`, `LinkedHashSet`, `putIfAbsent`, user `equals` and `hashCode` in a table, resize, `RunOptions.hashSteps`, `ConcurrentModificationException` and `IndexOutOfBoundsException`. From J1 to J8 it uses `int[]`, `String` with `length` and `charAt`, `char` codes, classes with fields and constructors, `@Override`, `implements`, `instanceof` and casts.

Points that need the interpreter's milestones to confirm or decide. None is assumed by the entries below beyond what they say:

1. **`import java.util.*;` in `types` mode (M39, M43).** Section 10.1 puts the learner's code first in a `types` program, so a driver that uses `List` or `HashMap` compiles with `javac` only if the code starts with the import. The Fix's code and every Write solution here start with `import java.util.*;` and a blank line, and their line numbers count those two lines. The interpreter accepts and ignores imports (section 6, J1a), so on the phone a learner who leaves the line out still passes; the JDK data for the on-device check needs it. M43 decides whether `types` mode adds the import itself; if it does, the two lines can go, and every Fix line, mutant line and code reference of the stage moves up by 2.
2. **`new ArrayList<>(List.of(...))` (M43).** J9a lists `List.of` but no constructor that copies a collection. Days 121 (Watch 3, `p2`, the Fix and Write drivers), 122 (every program and driver) and 130 (Watch 1, `p2`) use it to make a list that can change from fixed values, as Java code does. M43 adds the `ArrayList` constructor that takes a collection. If it does not, each such list is made with `add` calls, which adds steps and moves line numbers.
3. **`String`'s `hashCode()` (M44).** Day 126 (Watch 3, the Trace, the Fix) and Day 128's Fix (`name.hashCode()`) call it, as TC-K04 does. J7's list of `String` methods does not name it; section 7 item 21 gives its value. M44 adds it.
4. **Hash steps for a lookup (M44).** Rule 4.9 puts hash steps "before the `Op` step of `put`, `get`, `containsKey`, `remove`, `add`, `contains`", but rule 4.6 gives a call that only reads, such as `get` or `contains`, no `Op` step. The two rules do not say together what a lookup gives. Only Day 126's Watch 3 has a lookup in a `detail: ["hash"]` segment (`s.contains("hi")`, line 11). The counter gave it no steps; the note on line 11 names `event Print`, so it holds either way, and the segment's 15 steps grow by 3 if M44 gives `contains` its `HASH`, `INDEX` and one `COMPARE`. M44 decides and makes the two rules agree.
5. **`REPLACE` on a set (M44).** Rule 4.9 ends a write with `PLACE` or `REPLACE`. For `add` of a key a `HashSet` holds already, the counter gave `REPLACE`, and the set does not change. Day 127's Watch 2 puts a note on that step (line 9, `event Hash`, its 5th `Hash` step). If M44 gives a set's found key no step of its own, the note moves to the `COMPARE` before it.
6. **When the library calls the learner's methods (M44).** Every `compareTo` and `compare` that a sort makes, and every `hashCode` and `equals` that a `HashMap` or `HashSet` makes, is a `Call` and a `Return` in these counts, made as the JDK makes them: a sort of fewer than 32 values does a binary insertion sort, and a table compares hashes before it calls `equals`. Day 130's Watch 2 and 3, `p2`, Fix and Write and Day 128's programs count them. No note or replay is on a later call than the first, so only the step counts change if the interpreter calls them in another number or order. M44 makes its sort compare as the JDK's does, or reports the difference.
7. **Exception messages (M43, V13).** Day 121's planted bug stops with the JDK's `IndexOutOfBoundsException: Index 7 out of bounds for length 3` (Fix test 1). Day 122's Watch 1 stops with `ConcurrentModificationException`, which has no message in the JDK. Day 125's planted bug stops with `NullPointerException` when a missing key's `null` is put in an `int` (Fix test 2); as in Stage 8, only its type is compared. No note or `why` quotes a message.
8. **An object's own hash (M44).** Day 128's Watch 1 and 2 use `Pt` keys whose class writes no `hashCode` (Watch 2 writes `equals`). Their answers (`null`, a size of 2) do not depend on the hash values, only on two objects having different ones, which the JDK's random hashes and the interpreter's `HeapId.n * 31` both give. No `equals` is called in Watch 2, because the hashes differ (point 6); the buckets drawn on the phone are the interpreter's own, and no note names one.
9. **No visualizer for an ordered map or set (M45 or later).** `TreeMap`, `TreeSet`, `LinkedHashMap` and `LinkedHashSet` are `MapObj`s (section 3.4), and no visualizer in `VISUALIZERS.md` draws one: `indexedBoxes` takes a `SeqObj`, `hashBuckets` a `HashObj`. Day 131's Watch 2 and 3, `p1`, `p2` and Trace therefore have no visualizer: the variables panel shows such a map as `{5=b, 13=c, 20=a}` (section 3.4), which is what the lesson needs. A row of sorted keys would show it better; that is a visualizer decision, which P9 does not make.
10. **An empty `List.of()` as an argument (M43).** Drivers of Days 124 to 127 and 129 pass `List.of()` to a method; Java takes its element type from the parameter. The interpreter needs no element type, but its checker must accept it.
11. **`Character` in a collection (M43).** `Map<Character, Integer>` (Day 129's Watch 1 and 3) boxes a `char` key, and `Deque<Character>` (Day 123) unboxes `char top = s.pop();`. J1b's boxing covers both; they are listed so that M43 tests them inside collections.
12. **`hashBuckets` on a `HashSet` (M45).** Days 124, 126 and 127 draw sets as well as maps. Section 12 takes a set (`setLike`), and these lessons depend on it.

All the visualizers named exist in `VISUALIZERS.md` (sections 4, 8, 11 and 12). In code, `hashBuckets` is built by M45 and `heapGraph` by M34b; the others exist. The milestone order gives each lesson what it needs: M46 (Days 121 to 126) comes after M43 to M45.

---

### Day 121 · `java-s09-l01` · ArrayList

- **Concept.** An `ArrayList` is a list that grows: `add(x)` puts x in a new box at the end, `add(i, x)` puts x in box i and moves the values after it one box right, `get(i)` reads box i, and `size()` is how many values the list holds (an array's `length` never changes; a list's size does). `List<Integer>` says the list holds Integer objects. `remove` has two forms: given an `int`, it removes box i; given an object, `remove(Integer.valueOf(x))`, it removes the value x. A method given a list changes the caller's list, as with an array. `import java.util.*;` lets a file use the collections, and `new ArrayList<>(List.of(...))` makes a list that can change from a fixed list of values.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Collections.** New: `import java.util.*;`, `List<Integer>` and `List<String>`, `new ArrayList<>()`, `add` (1 and 2 values), `get`, `size`, `contains`, `indexOf`, `remove(int)` against `remove(Object)`, printing a list (`[10, 20]`), `new ArrayList<>(List.of(...))`. Known: arrays, boxes and `length` (Day 83), an array passed to a method (Day 86), an array with a count of filled boxes (Day 119).
- **Warm-up.** `java-s08-l13` item `p2` (Day 119: a loop up to `count`, not the array's length, adds a field of each object in the array. It is not marked `warmupOk` yet: M42 marks it, see "Warm-ups").

**Watch**

Watch 1 · `w1` · A list grows as you add (9 steps). Viz: indexedBoxes(list).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> list = new ArrayList<>();
        System.out.println(list.size());
        list.add(10);
        list.add(20);
        list.add(30);
        System.out.println(list + " " + list.size());
        System.out.println(list.get(0) + " " + list.get(2));
    }
}
```

Output:

```text
0
[10, 20, 30] 3
10 30
```

Notes:
- line 5, hit 1: "import java.util.*; lets the file use ArrayList. new ArrayList<>() makes an empty list."
- line 7, hit 1, event Op: "add puts 10 in a new box at the end. The list grows by one box."
- line 10, hit 1: "size() is how many values the list holds: 3. It grew; an array's length never does."
- line 11, hit 1: "get(0) reads box 0, as a[0] does for an array."

Watch 2 · `w2` · One change: add(1, 15) puts 15 in box 1 (10 steps). Viz: indexedBoxes(list).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> list = new ArrayList<>();
        System.out.println(list.size());
        list.add(10);
        list.add(20);
        list.add(30);
        list.add(1, 15);
        System.out.println(list + " " + list.size());
        System.out.println(list.get(0) + " " + list.get(2));
    }
}
```

Output:

```text
0
[10, 15, 20, 30] 4
10 20
```

Notes:
- line 10, hit 1, event Op: "add(1, 15) puts 15 in box 1. 20 and 30 each move one box right."
- line 12, hit 1: "get(2) is 20 now, not 30: the values after box 1 moved along."

Watch 3 · `w3` · remove(1) removes a box; remove(Integer.valueOf(40)) a value (9 steps). Viz: indexedBoxes(list).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> list = new ArrayList<>(List.of(10, 20, 30, 40));
        list.remove(1);
        System.out.println(list);
        list.remove(Integer.valueOf(40));
        System.out.println(list);
        list.remove(Integer.valueOf(99));
        System.out.println(list.contains(30) + " " + list.indexOf(30));
    }
}
```

Output:

```text
[10, 30, 40]
[10, 30]
true 1
```

Notes:
- line 5, hit 1: "List.of(...) is a fixed list. new ArrayList<>(...) copies it into a list that can change."
- line 6, hit 1, event Op: "remove(1) is given an int, so it removes box 1, the 20. The values after it move left."
- line 8, hit 1, event Op: "Integer.valueOf(40) is an object, so remove looks for the value 40 and takes it out."
- line 11, hit 1: "99 was not there, so nothing changed. contains(30) is true; indexOf(30) is its box, 1."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`; 8 steps. Viz: indexedBoxes(names). Practises: `add(i, x)` puts x in box i and moves the values after it right; `add(0, x)` puts x first.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> names = new ArrayList<>();
        names.add("Ann");
        names.add("Bo");
        names.add(0, "Cy");
        names.add(2, "Di");
        System.out.println(names + " " + names.get(1));
    }
}
```

Answer: `[Cy, Ann, Di, Bo] Ann`.

Wrong answer 1: `[Cy, Ann, Bo, Di] Ann`. Why: "add(2, "Di") puts Di in box 2, before Bo. Bo moves to box 3." Replay line 9, hit 1, event Op.

Wrong answer 2: `[Ann, Bo, Cy, Di] Bo`. Why: "add(0, "Cy") puts Cy in box 0, at the front. Ann and Bo move right." Replay line 8, hit 1, event Op.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 6 steps. Viz: indexedBoxes(a). Practises: `remove(1)` removes box 1; `remove(Integer.valueOf(3))` removes the value 3; `contains`.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> a = new ArrayList<>(List.of(3, 2, 1));
        a.remove(1);
        a.remove(Integer.valueOf(3));
        System.out.println(a + " " + a.contains(3));
    }
}
```

Answer: `[1] false`.

Wrong answer 1: `[2] false`. Why: "remove(1) is given an int: it removes box 1, which holds 2. The value 1 stays." Replay line 6, hit 1, event Op.

Wrong answer 2: `[3, 1] true`. Why: "Integer.valueOf(3) is an object, so remove takes the value 3 out of the list." Replay line 7, hit 1, event Op.

**Trace table**

`t1` · "One row each time line 9 runs. Write i, first and last right after it runs." Rows: each time line 9 runs (`line`) (4 rows, 26 steps). Columns: `i`, `first`, `last`. Given: the first row. Viz: indexedBoxes(list), iterationTable(line 6: i, first, last).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> list = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            list.add(0, i * 10);
            int first = list.get(0);
            int last = list.get(list.size() - 1);
        }
        System.out.println(list);
    }
}
```

| i | first | last |
|---|---|---|
| `1` | `10` | `10` |
| `2` | `20` | `10` |
| `3` | `30` | `10` |
| `4` | `40` | `10` |

Column why: `i`: "i counts the rounds: 1 to 4." `first`: "add(0, ...) puts the new value in box 0, so the first is always the newest: i * 10." `last`: "Each add(0, ...) moves the others right, so the 10 added first stays last."

**Planted bug (Fix)**

Story: "Shelf.take(a, x) should take the value x out of the list and give back the new size: [5, 7, 9] with 7 leaves [5, 9] and gives 2." Viz: stackFrames, indexedBoxes(a).

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Shelf {
    static int take(List<Integer> a, int x) {
        a.remove(x);
        return a.size();
    }
}
```

Fixed: line 5 (`a.remove(x);`) becomes `a.remove(Integer.valueOf(x));`.

The fixed code:

```java
import java.util.*;

class Shelf {
    static int take(List<Integer> a, int x) {
        a.remove(Integer.valueOf(x));
        return a.size();
    }
}
```

bugWhy: "remove(x) with an int x removes box x. To take out the value, give remove an object: Integer.valueOf(x)."

Tests:
Fix test 1: `Shelf.take([5, 7, 9], 7)`. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(5, 7, 9));
int n = Shelf.take(a, 7);
System.out.println(n + " " + a);
```

Expected: `2 [5, 9]`.
The planted bug stops with `IndexOutOfBoundsException`.

Fix test 2: `Shelf.take([4, 0, 2], 0)`. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(4, 0, 2));
int n = Shelf.take(a, 0);
System.out.println(n + " " + a);
```

Expected: `2 [4, 2]`.
The planted bug prints `2 [0, 2]`.

Fix test 3: `Shelf.take([3, 1, 2], 1)` [edge: the value 1 is in box 1]. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(3, 1, 2));
int n = Shelf.take(a, 1);
System.out.println(n + " " + a);
```

Expected: `2 [3, 2]`.
The planted bug passes this test.

**From scratch** (`types`). Viz: stackFrames, indexedBoxes(a).

Prompt (one line each, at most 50 characters):

```text
Write a class named Lists with a method named
front. It is given a list of whole numbers and
a number x. If x is in the list, take it out
and put it in box 0. If not, change nothing.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Lists.front([4, 3, 1, 2], 2)` [example]. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(4, 3, 1, 2));
Lists.front(a, 2);
System.out.println(a);
```

Expected: `[2, 4, 3, 1]`.

Test 2: `Lists.front([5, 1, 3], 2)` [edge: x is not in the list]. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(5, 1, 3));
Lists.front(a, 2);
System.out.println(a);
```

Expected: `[5, 1, 3]`.

Test 3: `Lists.front([1, 8], 1)` [edge: x is already in box 0]. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(1, 8));
Lists.front(a, 1);
System.out.println(a);
```

Expected: `[1, 8]`.

Test 4: `Lists.front([2, 3, 0, 1], 1)` [edge: x is in the last box]. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(2, 3, 0, 1));
Lists.front(a, 1);
System.out.println(a);
```

Expected: `[1, 2, 3, 0]`.

Test 5: `Lists.front([], 0)` [edge: an empty list]. Driver:

```java
List<Integer> a = new ArrayList<>();
Lists.front(a, 0);
System.out.println(a);
```

Expected: `[]`.

Test 6: `Lists.front([6, 2, 0], 0)`. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(6, 2, 0));
Lists.front(a, 0);
System.out.println(a);
```

Expected: `[0, 6, 2]`.

Reference solution (the largest run is 9 steps):

```java
import java.util.*;

class Lists {
    static void front(List<Integer> a, int x) {
        if (a.contains(x)) {
            a.remove(Integer.valueOf(x));
            a.add(0, x);
        }
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `removes-box`: line 6: `Integer.valueOf(x)` → `x`. Fails tests 1, 3, 4, 6. Why: "remove(x) with an int took out box x, not the value x. Give remove an object: Integer.valueOf(x)."
- `adds-at-end`: line 7: `a.add(0, x);` → `a.add(x);`. Fails tests 1, 3, 4, 6. Why: "x went to the end of the list. add with a box number, 0, puts it first and moves the others right."
- `not-removed`: line 6: `a.remove(Integer.valueOf(x));` removed. Fails tests 1, 3, 4, 6. Why: "x is in the list twice now. Take the value x out before you put it in box 0."
- `no-check`: line 5: `a.contains(x)` → `true`. Fails tests 2, 5. Why: "A number that was not in the list was put in box 0. Move x only if the list contains it."

Hint 1: "If the list contains x, remove the value x (an object, not a box number), then add x at box 0."

Hint 2 (the worked example): "[4, 3, 1, 2] with x 2: 2 is in the list. Take the value 2 out: [4, 3, 1]. Put 2 in box 0, and the others move right: [2, 4, 3, 1]."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| ask whether the list holds x with `contains` | w3, p2 |
| take out the value x, not box x: `remove(Integer.valueOf(x))` | w3, p2, the Fix |
| `add(0, x)` puts x in box 0 and moves the others right | w2, p1, the Trace |
| a method given a list changes the caller's list | the Fix (the driver prints `a` after `take`); plain use (Day 86) |
| a `List<Integer>` parameter in the method's header | the Fix's code (`take(List<Integer> a, int x)`) |

---

### Day 122 · `java-s09-l02` · Changing a list while walking it

- **Concept.** A for-each loop walks a list with a hidden Iterator. If the loop removes from the list, the next round finds the list changed and the run stops with ConcurrentModificationException. To remove while walking, use the Iterator yourself: `it.hasNext()` asks whether a value is left, `it.next()` gives it and moves on (once a round), and `it.remove()` takes out the value `next()` just gave, safely. A counting loop that removes box i goes wrong another way: the next value moves into box i, and `i++` skips it.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Collections.** New: `Iterator<T>`, `iterator()`, `hasNext()`, `next()`, `it.remove()`, ConcurrentModificationException, the value skipped after `remove(i)` in a counting loop. Known: `ArrayList`, `remove`, `get`, `size` (Day 121), for-each (Day 84), a `while` loop (Day 13).
- **Warm-up.** `java-s09-l01` item `p2` (Day 121: `remove(1)` removes box 1; `remove(Integer.valueOf(3))` removes the value 3).

**Watch**

Watch 1 · `w1` · Removing inside a for-each loop (12 steps; `ends`: `crash:ConcurrentModificationException`). Viz: indexedBoxes(names).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> names = new ArrayList<>(List.of("ann", "bo", "cy", "di"));
        for (String n : names) {
            if (n.length() == 2) {
                names.remove(n);
            }
        }
        System.out.println(names);
    }
}
```

Output: nothing; the crash comes first.

It stops with `ConcurrentModificationException` on line 6.

Notes:
- line 6, hit 1, event Condition: "for-each walks the list with a hidden iterator, one value a round."
- line 8, hit 1, event Op: "bo has 2 letters, so remove takes it out while the loop is walking the list."
- line 6, hit 1, event Throw: "The next round finds the list changed. The run stops: ConcurrentModificationException."

Watch 2 · `w2` · One change: walk with an Iterator, remove through it (25 steps). Viz: indexedBoxes(names), iterationTable(line 7: n).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> names = new ArrayList<>(List.of("ann", "bo", "cy", "di"));
        Iterator<String> it = names.iterator();
        while (it.hasNext()) {
            String n = it.next();
            if (n.length() == 2) {
                it.remove();
            }
        }
        System.out.println(names);
    }
}
```

Output:

```text
[ann]
```

Notes:
- line 6, hit 1: "iterator() gives an object that walks the list for you."
- line 8, hit 1, event Op: "hasNext() asked whether a value is left. next() gives it, ann, and moves on."
- line 10, hit 1, event Op: "it.remove() takes out bo, the value next() just gave. The iterator knows, so the walk goes on."
- line 13, hit 1: "Every 2-letter name is gone, and the walk reached the end."

Watch 3 · `w3` · Removing box i in a counting loop skips a value (16 steps). Viz: indexedBoxes(a; i), iterationTable(line 6: i).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> a = new ArrayList<>(List.of(4, -1, -2, 5));
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i) < 0) {
                a.remove(i);
            }
        }
        System.out.println(a);
    }
}
```

Output:

```text
[4, -2, 5]
```

Notes:
- line 8, hit 1, event Op: "remove(1) takes out -1. The -2 moves left, into box 1."
- line 6, hit 2, event Assign: "i goes on to 2, so the -2, now in box 1, is never looked at."
- line 11, hit 1: "The -2 is still there: a counting loop that removes skips the next value."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 27 steps. Viz: indexedBoxes(a), iterationTable(line 8: x, sum). Practises: an Iterator loop with one `next()` a round; `it.remove()` takes out the value just given, and the walk still reaches every value.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> a = new ArrayList<>(List.of(3, 8, 6, 5));
        Iterator<Integer> it = a.iterator();
        int sum = 0;
        while (it.hasNext()) {
            int x = it.next();
            if (x % 2 == 0) {
                it.remove();
                sum = sum + x;
            }
        }
        System.out.println(a + " " + sum);
    }
}
```

Answer: `[3, 5] 14`.

Wrong answer 1: `[3, 6, 5] 8`. Why: "it.remove() does not skip anything: after 8 is removed, next() gives 6, which is even too." Replay line 9, hit 3, event Op.

Wrong answer 2: `[8, 6] 14`. Why: "it.remove() takes out the value next() gave: the even ones go, the odd ones stay." Replay line 11, hit 1, event Op.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 16 steps. Viz: indexedBoxes(w; i). Practises: after `remove(i)` the next value moves into box i, and `i++` skips it.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> w = new ArrayList<>(List.of("a", "bb", "cc", "d"));
        for (int i = 0; i < w.size(); i++) {
            if (w.get(i).length() == 2) {
                w.remove(i);
            }
        }
        System.out.println(w);
    }
}
```

Answer: `[a, cc, d]`.

Wrong answer 1: `[a, d]`. Why: "When bb is removed, cc moves into box 1. i goes on to 2, so cc is never looked at." Replay line 6, hit 2, event Assign.

**Trace table**

`t1` · "One row each time line 15 runs. Write x, kept and n right after it runs." Rows: each time line 15 runs (`line`) (5 rows, 37 steps). Columns: `x`, `kept`, `n`. Given: the first row. Viz: indexedBoxes(a), iterationTable(line 8: x, kept, n).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> a = new ArrayList<>(List.of(7, 2, 9, 4, 1));
        Iterator<Integer> it = a.iterator();
        int kept = 0;
        while (it.hasNext()) {
            int x = it.next();
            if (x > 5) {
                it.remove();
            } else {
                kept = kept + x;
            }
            int n = a.size();
        }
        System.out.println(a);
    }
}
```

| x | kept | n |
|---|---|---|
| `7` | `0` | `4` |
| `2` | `2` | `4` |
| `9` | `2` | `3` |
| `4` | `6` | `3` |
| `1` | `7` | `3` |

Column why: `x`: "next() gives every value in turn, also the one after a removed value." `kept`: "kept adds only the values that stay: 5 or less." `n`: "Each it.remove() makes the list one shorter; n is its size right then."

**Planted bug (Fix)**

Story: "Nums.dropZeros(a) should take every 0 out of the list: [0, 0, 5, 0] becomes [5]." Viz: stackFrames, indexedBoxes(a; i).

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Nums {
    static void dropZeros(List<Integer> a) {
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i) == 0) {
                a.remove(i);
            }
        }
    }
}
```

Fixed: a line `i--;` is added after line 7 (`a.remove(i);`), so box i is looked at again. Walking with an Iterator and `it.remove()` passes the tests too.

The fixed code:

```java
import java.util.*;

class Nums {
    static void dropZeros(List<Integer> a) {
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i) == 0) {
                a.remove(i);
                i--;
            }
        }
    }
}
```

bugWhy: "After remove(i), the next value moved into box i and i++ skipped it. Look at box i again, or walk with an Iterator."

Tests:
Fix test 1: `Nums.dropZeros([0, 0, 5, 0])`. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(0, 0, 5, 0));
Nums.dropZeros(a);
System.out.println(a);
```

Expected: `[5]`.
The planted bug prints `[0, 5]`.

Fix test 2: `Nums.dropZeros([3, 0, 4])`. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(3, 0, 4));
Nums.dropZeros(a);
System.out.println(a);
```

Expected: `[3, 4]`.
The planted bug passes this test.

Fix test 3: `Nums.dropZeros([0, 0])` [edge: only zeros]. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(0, 0));
Nums.dropZeros(a);
System.out.println(a);
```

Expected: `[]`.
The planted bug prints `[0]`.

**From scratch** (`types`). Viz: stackFrames, indexedBoxes(a, out).

Prompt (one line each, at most 50 characters):

```text
Write a class named Split with a method named
take. It is given a list of whole numbers and a
number k. It takes every multiple of k out of
the list and gives them back in a new list.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Split.take([3, 6, 7, 9, 10], 3)` [example]. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(3, 6, 7, 9, 10));
List<Integer> m = Split.take(a, 3);
System.out.println(a + " " + m);
```

Expected: `[7, 10] [3, 6, 9]`.

Test 2: `Split.take([1, 2, 4], 5)` [edge: no multiples]. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(1, 2, 4));
List<Integer> m = Split.take(a, 5);
System.out.println(a + " " + m);
```

Expected: `[1, 2, 4] []`.

Test 3: `Split.take([4, 8], 2)` [edge: every value is a multiple]. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(4, 8));
List<Integer> m = Split.take(a, 2);
System.out.println(a + " " + m);
```

Expected: `[] [4, 8]`.

Test 4: `Split.take([], 3)` [edge: an empty list]. Driver:

```java
List<Integer> a = new ArrayList<>();
List<Integer> m = Split.take(a, 3);
System.out.println(a + " " + m);
```

Expected: `[] []`.

Test 5: `Split.take([5, 10, 15, 2], 5)` [edge: three multiples side by side]. Driver:

```java
List<Integer> a = new ArrayList<>(List.of(5, 10, 15, 2));
List<Integer> m = Split.take(a, 5);
System.out.println(a + " " + m);
```

Expected: `[2] [5, 10, 15]`.

Reference solution (the largest run is 36 steps):

```java
import java.util.*;

class Split {
    static List<Integer> take(List<Integer> a, int k) {
        List<Integer> out = new ArrayList<>();
        Iterator<Integer> it = a.iterator();
        while (it.hasNext()) {
            int x = it.next();
            if (x % k == 0) {
                it.remove();
                out.add(x);
            }
        }
        return out;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `not-removed`: line 10: `it.remove();` removed. Fails tests 1, 3, 5. Why: "The multiples were copied into the new list but stayed in the old one. Take each out with it.remove()."
- `keeps-multiples`: line 9: `x % k == 0` → `x % k != 0`. Fails tests 1, 2, 3, 5. Why: "The other values were taken out, and the multiples stayed. A multiple of k is one where x % k is 0."
- `not-added`: line 11: `out.add(x);` removed. Fails tests 1, 3, 5. Why: "The multiples left the list, but the new list stayed empty. Add each one to it as you take it out."
- `returns-a`: line 14: `return out;` → `return a;`. Fails tests 1, 2, 3, 5. Why: "The method gave back the old list, not the one it filled. Give back the new list."

Hint 1: "Make a new list. Walk the given list with an Iterator. When a value is a multiple of k, remove it through the iterator and add it to the new list. Give the new list back."

Hint 2 (the worked example): "[3, 6, 7, 9, 10] with k 3: 3 % 3 is 0, so 3 leaves the list and goes in the new one. 6 the same. 7 stays. 9 goes. 10 stays. The list is [7, 10]. Give back [3, 6, 9]."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| walk with an Iterator: `hasNext()` in the `while`, one `next()` a round | w2, p1, the Trace |
| `it.remove()` takes out the value `next()` just gave | w2, p1, the Trace |
| removing in a for-each or a counting loop goes wrong | w1, w3, p2, the Fix |
| a multiple of k: `x % k == 0` | plain use (Day 20) |
| a new list, filled with `add` and given back | plain use: `new ArrayList<>()` and `add` (Day 121), a method that gives back a new array (Days 83, 92) |

---

### Day 123 · `java-s09-l03` · Queue and stack

- **Concept.** A queue serves values in the order they came: `offer` adds at the back and `poll` takes from the front (first in, first out). A stack serves the newest first: `push` puts a value on top and `pop` takes the top (last in, first out). `peek` looks at the next value without taking it, and `isEmpty()` asks whether anything is left. An `ArrayDeque` can be either; a stack prints with its top first. `poll` on an empty queue gives back `null`, but `pop` on an empty stack stops the program, so a stack is asked `isEmpty()` before each `pop`.
- **Length.** About 25 minutes: 3 Watch segments, 3 Predict items, 1 trace table, the Fix, the Write.
- **Collections.** New: `Queue<T>` and `Deque<T>`, `new ArrayDeque<>()`, `offer`, `poll`, `push`, `pop`, `peek`, `isEmpty`, first in first out against last in first out. Known: `ArrayList` (Day 121), `charAt` in a loop and `char` comparison (Day 97), giving back `false` as soon as a check fails (Day 71).
- **Warm-up.** `java-s09-l02` item `p1` (Day 122: `it.remove()` takes out the value `next()` just gave, and the walk still reaches every value).

**Watch**

Watch 1 · `w1` · A queue: first in, first out (11 steps). Viz: indexedBoxes(q).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Queue<String> q = new ArrayDeque<>();
        q.offer("ann");
        q.offer("bo");
        q.offer("cy");
        System.out.println(q.poll());
        System.out.println(q.poll());
        System.out.println(q + " " + q.size());
    }
}
```

Output:

```text
ann
bo
[cy] 1
```

Notes:
- line 6, hit 1, event Op: "offer puts ann at the back of the queue. It is empty, so ann is also the front."
- line 9, hit 1, event Op: "poll takes the front: ann, who came first."
- line 11, hit 1: "Only cy is left. A queue serves in the order the values came."

Watch 2 · `w2` · One change: push and pop make it a stack (11 steps). Viz: indexedBoxes(q).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Deque<String> q = new ArrayDeque<>();
        q.push("ann");
        q.push("bo");
        q.push("cy");
        System.out.println(q.pop());
        System.out.println(q.pop());
        System.out.println(q + " " + q.size());
    }
}
```

Output:

```text
cy
bo
[ann] 1
```

Notes:
- line 8, hit 1, event Op: "push puts cy on top, above bo and ann."
- line 9, hit 1, event Op: "pop takes the top: cy, the last one in. A stack serves the newest first."
- line 11, hit 1: "ann came first, so she is served last."

Watch 3 · `w3` · peek, isEmpty, and an empty stack (28 steps). Viz: indexedBoxes(s).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Deque<Integer> s = new ArrayDeque<>();
        for (int i = 1; i <= 3; i++) {
            s.push(i * 10);
        }
        System.out.println(s + " " + s.peek());
        while (!s.isEmpty()) {
            System.out.print(s.pop() + " ");
        }
        System.out.println();
        System.out.println(s.poll());
    }
}
```

Output:

```text
[30, 20, 10] 30
30 20 10
null
```

Notes:
- line 9, hit 1: "A stack prints its top first. peek looks at the top, 30, without taking it."
- line 10, hit 4, event Condition: "The stack is empty now, so the loop stops before a pop could fail."
- line 14, hit 1, event Op: "poll on an empty stack gives back null. pop would stop the program."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`; 13 steps. Viz: indexedBoxes(s). Practises: `push` puts on top and `pop` takes the top; a value popped and pushed again goes back on top.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Deque<Character> s = new ArrayDeque<>();
        s.push('a');
        s.push('b');
        char x = s.pop();
        s.push('c');
        s.push(x);
        System.out.println(s.pop() + " " + s.pop() + " " + s.pop());
    }
}
```

Answer: `b c a`.

Wrong answer 1: `a c b`. Why: "pop takes the top, the newest value, not the oldest. b was pushed again last, so it comes out first." Replay line 11, hit 1, event Op.

Wrong answer 2: `c b a`. Why: "x is b, pushed back after c, so b is on top again." Replay line 10, hit 1, event Op.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 21 steps. Viz: indexedBoxes(q, s). Practises: a queue gives the oldest value, a stack the newest; `peek` does not take.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Queue<Integer> q = new ArrayDeque<>();
        Deque<Integer> s = new ArrayDeque<>();
        for (int i = 1; i <= 3; i++) {
            q.offer(i);
            s.push(i);
        }
        System.out.println(q.poll() + " " + s.pop() + " " + q.peek());
    }
}
```

Answer: `1 3 2`.

Wrong answer 1: `1 1 2`. Why: "The stack gives back the last value pushed, 3, not the first." Replay line 11, hit 2, event Op.

Wrong answer 2: `1 3 1`. Why: "poll took the 1, so the front of the queue is 2 now." Replay line 11, hit 1, event Op.

`p3` · "What does this print?" Asks the output; input `text`, review `w2`; 10 steps. Viz: indexedBoxes(s). Practises: the top is the newest value pushed; a closing bracket matches only the opening bracket of its kind.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Deque<Character> s = new ArrayDeque<>();
        s.push('[');
        s.push('(');
        char c = ']';
        char top = s.pop();
        boolean ok = (c == ')' && top == '(') || (c == ']' && top == '[');
        System.out.println(top + " " + ok);
    }
}
```

Answer: `( false`.

Wrong answer 1: `[ true`. Why: "pop takes the top, and ( was pushed last. ] needs a [ on top." Replay line 9, hit 1, event Op.

Wrong answer 2: `( true`. Why: "] closes only a [. The top is a (, so they do not match." Replay line 10, hit 1.

**Trace table**

`t1` · "One row each time line 14 runs. Write c and n right after it runs." Rows: each time line 14 runs (`line`) (7 rows, 51 steps). Columns: `c`, `n`. Given: the first row. Viz: indexedBoxes(s), iterationTable(line 7: c, n).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        String keys = "a--bc-d";
        Deque<Character> s = new ArrayDeque<>();
        for (int i = 0; i < keys.length(); i++) {
            char c = keys.charAt(i);
            if (c != '-') {
                s.push(c);
            } else if (!s.isEmpty()) {
                s.pop();
            }
            int n = s.size();
        }
        System.out.println(s);
    }
}
```

| c | n |
|---|---|
| `a` | `1` |
| `-` | `0` |
| `-` | `0` |
| `b` | `1` |
| `c` | `2` |
| `-` | `1` |
| `d` | `2` |

Column why: `c`: "c is the letter of keys at i, left to right." `n`: "A letter is pushed; a - pops one, but only if the stack is not empty."

**Planted bug (Fix)**

Story: "Parens.closed(t) answers whether every ( in t is closed by a later ): (()) is true, (() is false." Viz: stackFrames, indexedBoxes(s).

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Parens {
    static boolean closed(String t) {
        Deque<Character> s = new ArrayDeque<>();
        for (int i = 0; i < t.length(); i++) {
            if (t.charAt(i) == '(') {
                s.push('(');
            } else {
                if (s.isEmpty()) {
                    return false;
                }
                s.pop();
            }
        }
        return true;
    }
}
```

Fixed: line 16 (`return true;`) becomes `return s.isEmpty();`.

The fixed code:

```java
import java.util.*;

class Parens {
    static boolean closed(String t) {
        Deque<Character> s = new ArrayDeque<>();
        for (int i = 0; i < t.length(); i++) {
            if (t.charAt(i) == '(') {
                s.push('(');
            } else {
                if (s.isEmpty()) {
                    return false;
                }
                s.pop();
            }
        }
        return s.isEmpty();
    }
}
```

bugWhy: "A ( still on the stack at the end was never closed. The text is closed only if the stack is empty."

Tests:
Fix test 1: `Parens.closed("(())")`. Driver:

```java
System.out.println(Parens.closed("(())"));
```

Expected: `true`.
The planted bug passes this test.

Fix test 2: `Parens.closed("(()")`. Driver:

```java
System.out.println(Parens.closed("(()"));
```

Expected: `false`.
The planted bug prints `true`.

Fix test 3: `Parens.closed("())")`. Driver:

```java
System.out.println(Parens.closed("())"));
```

Expected: `false`.
The planted bug passes this test.

Fix test 4: `Parens.closed("((")` [edge: nothing is closed]. Driver:

```java
System.out.println(Parens.closed("(("));
```

Expected: `false`.
The planted bug prints `true`.

**From scratch** (`types`). Viz: stackFrames, indexedBoxes(s).

Prompt (one line each, at most 50 characters):

```text
Write a class named Brackets with a method
named ok. It is given a text of ( ) [ ] and
answers whether each bracket is closed by one
of its kind, in the right order.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Brackets.ok("([])")` [example]. Driver:

```java
System.out.println(Brackets.ok("([])"));
```

Expected: `true`.

Test 2: `Brackets.ok("")` [edge: an empty text]. Driver:

```java
System.out.println(Brackets.ok(""));
```

Expected: `true`.

Test 3: `Brackets.ok("([)]")` [edge: closed in the wrong order]. Driver:

```java
System.out.println(Brackets.ok("([)]"));
```

Expected: `false`.

Test 4: `Brackets.ok("((")` [edge: left open]. Driver:

```java
System.out.println(Brackets.ok("(("));
```

Expected: `false`.

Test 5: `Brackets.ok(")(")` [edge: closed before it is opened]. Driver:

```java
System.out.println(Brackets.ok(")("));
```

Expected: `false`.

Test 6: `Brackets.ok("[()()]")`. Driver:

```java
System.out.println(Brackets.ok("[()()]"));
```

Expected: `true`.

Test 7: `Brackets.ok("(]")`. Driver:

```java
System.out.println(Brackets.ok("(]"));
```

Expected: `false`.

Test 8: `Brackets.ok("[)")`. Driver:

```java
System.out.println(Brackets.ok("[)"));
```

Expected: `false`.

Reference solution (the largest run is 50 steps):

```java
import java.util.*;

class Brackets {
    static boolean ok(String t) {
        Deque<Character> s = new ArrayDeque<>();
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c == '(' || c == '[') {
                s.push(c);
            } else {
                if (s.isEmpty()) {
                    return false;
                }
                char top = s.pop();
                if (c == ')' && top != '(') {
                    return false;
                }
                if (c == ']' && top != '[') {
                    return false;
                }
            }
        }
        return s.isEmpty();
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `ends-true`: line 23: `return s.isEmpty();` → `return true;`. Fails test 4. Why: "A bracket left open was not noticed. At the end, the text is ok only if the stack is empty."
- `peek-not-pop`: line 14: `s.pop()` → `s.peek()`. Fails tests 1, 6. Why: "peek looked at the top but left it there, so the next closer met the same bracket. Take it off with pop."
- `queue-not-stack`: line 9: `s.push(c);` → `s.offer(c);`. Fails tests 1, 3, 6. Why: "offer put each opener at the back, and pop took the oldest. A closer must meet the newest opener: push."
- `one-kind`: line 15: `c == ')' && top != '('` → `top != '(' && top != '['`. Fails test 8. Why: "A ) took away a [. A ) must meet a (, and a ] must meet a [."

Hint 1: "Push each ( or [. At a ) or ], the stack must not be empty, and the top you pop must be the same kind. At the end, the stack must be empty."

Hint 2 (the worked example): "([]): bracket 1, (, goes on the stack. Bracket 2, [, goes on top. Bracket 3 is ]: the top is [, the same kind, so pop it. Bracket 4 is ): the top is (, pop it. 0 are left on the stack: true."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| push each opening bracket; at a closer, `pop` the top | w2, p1, p3, the Trace, the Fix |
| the top is the newest opener: it must be the closer's own kind | p3 |
| ask `isEmpty()` before `pop`; a closer with nothing open means false | w3, the Trace (`!s.isEmpty()`), the Fix |
| at the end, ok only if the stack is empty | the Fix |
| a `char` from `charAt` in a loop; give back false at the first failed check | plain use (Days 97 and 71) |

---

### Day 124 · `java-s09-l04` · HashSet

- **Concept.** A `HashSet` keeps one of each value. `add(x)` gives back `true` when x is new and `false` when x is there already, and then the set does not change. `contains(x)` asks whether x is in it, `remove(x)` takes x out, and `size()` counts the different values. A set has no boxes and no `get(i)`: it is walked with for-each, and it prints in an order of its own, not the order of adding (Day 126 shows where that order comes from).
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Collections.** New: `Set<T>`, `new HashSet<>()`, `add` and its `true` or `false`, `contains`, `remove`, `size`, a set's own order. Known: `ArrayList` and `List.of` (Day 121), for-each over a list (Day 122), counting with a flag (Day 20).
- **Warm-up.** `java-s09-l03` item `p2` (Day 123: a queue gives the oldest value, a stack the newest; `peek` does not take).

**Watch**

Watch 1 · `w1` · A list keeps every copy (7 steps). Viz: indexedBoxes(c).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> c = new ArrayList<>();
        c.add("pear");
        c.add("apple");
        c.add("pear");
        System.out.println(c + " " + c.size());
    }
}
```

Output:

```text
[pear, apple, pear] 3
```

Notes:
- line 8, hit 1, event Op: "A list takes pear again: it keeps every copy, in order."
- line 9, hit 1: "Three values, one of them twice."

Watch 2 · `w2` · One change: a set keeps one of each (7 steps). Viz: hashBuckets(c).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Set<String> c = new HashSet<>();
        c.add("pear");
        c.add("apple");
        c.add("pear");
        System.out.println(c + " " + c.size());
    }
}
```

Output:

```text
[apple, pear] 2
```

Notes:
- line 8, hit 1, event Op: "pear is in the set already, so this add changes nothing."
- line 9, hit 1: "Two values, each once. The order is the set's own, not the order of adding."

Watch 3 · `w3` · add answers whether the value was new (12 steps). Viz: hashBuckets(s).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Set<Integer> s = new HashSet<>();
        boolean a = s.add(7);
        boolean b = s.add(7);
        System.out.println(a + " " + b);
        s.add(3);
        System.out.println(s.contains(3) + " " + s.contains(5));
        s.remove(3);
        System.out.println(s.contains(3) + " " + s.size());
    }
}
```

Output:

```text
true false
true false
false 1
```

Notes:
- line 6, hit 1, event Declare: "7 was not in the set: add puts it in and gives back true."
- line 7, hit 1, event Declare: "7 is there already: add gives back false, and the set stays the same."
- line 10, hit 1: "contains asks whether a value is in the set: 3 is, 5 is not."
- line 12, hit 1: "remove took 3 out. Only 7 is left."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 33 steps. Viz: hashBuckets(s), iterationTable(line 8: x, again). Practises: `add` gives back false for a value the set has; `!s.add(x)` both adds and asks; the size counts different values.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> w = List.of("to", "be", "or", "not", "to", "be");
        Set<String> s = new HashSet<>();
        int again = 0;
        for (String x : w) {
            if (!s.add(x)) {
                again++;
            }
        }
        System.out.println(s.size() + " " + again);
    }
}
```

Answer: `4 2`.

Wrong answer 1: `6 2`. Why: "A set keeps one of each: the second to and the second be change nothing. 4 different words." Replay line 13, hit 1.

Wrong answer 2: `4 0`. Why: "add gives back false for a word already there, so !s.add(x) is true for the second to and be." Replay line 9, hit 5, event Condition.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 9 steps. Viz: hashBuckets(s). Practises: adding a value twice keeps one copy; `remove` and `contains`.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Set<Integer> s = new HashSet<>();
        s.add(2);
        s.add(5);
        s.add(2);
        s.remove(5);
        s.add(9);
        System.out.println(s.size() + " " + s.contains(5));
    }
}
```

Answer: `2 false`.

Wrong answer 1: `3 false`. Why: "The second add(2) changed nothing: the set holds 2 and 9, so its size is 2." Replay line 8, hit 1, event Op.

Wrong answer 2: `2 true`. Why: "remove(5) took 5 out, so contains(5) is false." Replay line 9, hit 1, event Op.

**Trace table**

`t1` · "One row each time line 9 runs. Write x, added and n right after it runs." Rows: each time line 9 runs (`line`) (5 rows, 34 steps). Columns: `x`, `added`, `n`. Given: the first row. Viz: hashBuckets(s), iterationTable(line 6: x, added, n).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Set<Integer> s = new HashSet<>();
        for (int x : List.of(3, 8, 3, 3, 5)) {
            boolean added = s.add(x);
            int n = s.size();
            System.out.println(x + " " + added + " " + n);
        }
    }
}
```

| x | added | n |
|---|---|---|
| `3` | `true` | `1` |
| `8` | `true` | `2` |
| `3` | `false` | `2` |
| `3` | `false` | `2` |
| `5` | `true` | `3` |

Column why: `x`: "x takes the values of the list in order, repeats too." `added`: "add gives back true only the first time a value comes." `n`: "The size grows only when add gave back true."

**Planted bug (Fix)**

Story: "Tags.fresh(w) should give back how many different words the list has: [a, b, a] has 2." Viz: stackFrames, hashBuckets(s).

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Tags {
    static int fresh(List<String> w) {
        Set<String> s = new HashSet<>();
        int count = 0;
        for (String x : w) {
            s.add(x);
            count++;
        }
        return count;
    }
}
```

Fixed: line 11 (`return count;`) becomes `return s.size();`. Counting only when `add` gives back true passes the tests too.

The fixed code:

```java
import java.util.*;

class Tags {
    static int fresh(List<String> w) {
        Set<String> s = new HashSet<>();
        int count = 0;
        for (String x : w) {
            s.add(x);
            count++;
        }
        return s.size();
    }
}
```

bugWhy: "count went up for every word, repeats too. The set keeps one of each, so its size is the answer."

Tests:
Fix test 1: `Tags.fresh([a, b, a])`. Driver:

```java
System.out.println(Tags.fresh(List.of("a", "b", "a")));
```

Expected: `2`.
The planted bug prints `3`.

Fix test 2: `Tags.fresh([x])` [edge: one word]. Driver:

```java
System.out.println(Tags.fresh(List.of("x")));
```

Expected: `1`.
The planted bug passes this test.

Fix test 3: `Tags.fresh([b, b, b])` [edge: the same word three times]. Driver:

```java
System.out.println(Tags.fresh(List.of("b", "b", "b")));
```

Expected: `1`.
The planted bug prints `3`.

**From scratch** (`types`). Viz: stackFrames, hashBuckets(twice).

Prompt (one line each, at most 50 characters):

```text
Write a class named Repeats with a method
named count. It is given a list of whole
numbers and gives back how many different
values come more than once.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Repeats.count([1, 2, 1, 1, 3, 2])` [example]. Driver:

```java
System.out.println(Repeats.count(List.of(1, 2, 1, 1, 3, 2)));
```

Expected: `2`.

Test 2: `Repeats.count([])` [edge: an empty list]. Driver:

```java
System.out.println(Repeats.count(List.of()));
```

Expected: `0`.

Test 3: `Repeats.count([4, 5, 6])` [edge: no value comes twice]. Driver:

```java
System.out.println(Repeats.count(List.of(4, 5, 6)));
```

Expected: `0`.

Test 4: `Repeats.count([7, 7, 7, 7])` [edge: one value, four times]. Driver:

```java
System.out.println(Repeats.count(List.of(7, 7, 7, 7)));
```

Expected: `1`.

Test 5: `Repeats.count([3, 1, 3, 1, 2, 2])`. Driver:

```java
System.out.println(Repeats.count(List.of(3, 1, 3, 1, 2, 2)));
```

Expected: `3`.

Test 6: `Repeats.count([9])` [edge: one value]. Driver:

```java
System.out.println(Repeats.count(List.of(9)));
```

Expected: `0`.

Reference solution (the largest run is 35 steps):

```java
import java.util.*;

class Repeats {
    static int count(List<Integer> a) {
        Set<Integer> seen = new HashSet<>();
        Set<Integer> twice = new HashSet<>();
        for (int x : a) {
            if (!seen.add(x)) {
                twice.add(x);
            }
        }
        return twice.size();
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `twice-is-list`: line 6: `Set<Integer> twice = new HashSet<>();` → `List<Integer> twice = new ArrayList<>();`. Fails tests 1, 4. Why: "A value that came three times was counted twice. A set for the repeats keeps each repeated value once."
- `counts-seen`: line 12: `return twice.size();` → `return seen.size();`. Fails tests 1, 3, 6. Why: "That is how many different values there are. Count only the values that came again."
- `never-added`: line 8: `!seen.add(x)` → `seen.contains(x)`. Fails tests 1, 4, 5. Why: "Nothing was ever put in seen, so no value looked like a repeat. add puts it in and answers in one go."

Hint 1: "Keep two sets: the values seen so far, and the values seen again. When add to the first gives back false, add the value to the second. Give back the size of the second."

Hint 2 (the worked example): "[1, 2, 1, 1, 3, 2]: 1 and 2 are new. The second 1 is not new, so 1 goes in the repeats. The third 1 is there already. 3 is new. The second 2 is not new: 2 goes in. The repeats hold 1 and 2, so the answer is 2."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `add` gives back false for a value the set has | w3, p1 (`!s.add(x)`), the Trace (`added`) |
| a set keeps one of each, so its size counts different values | w2, p2, the Trace, the Fix |
| a second set for the repeats keeps a value that comes three times once | p1 (`again` counts every repeat, 2 for to and be), the Fix (a set's size, not a count of adds) |
| for-each over a list of whole numbers | plain use (Day 122) |

---

### Day 125 · `java-s09-l05` · HashMap

- **Concept.** A `HashMap` keeps pairs: each key has one value. `put(k, v)` sets the value of k, and replaces the old value if k is a key already; `get(k)` gives back the value, or `null` when k is not a key; `getOrDefault(k, d)` gives back d instead of `null`; `containsKey(k)` asks. `entrySet()` gives the pairs for a for-each loop, each with `getKey()` and `getValue()`, in the map's own order. A missing key's `null` put into an `int` stops the program.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Collections.** New: `Map<K, V>`, `new HashMap<>()`, `put` (new key and same key), `get` and its `null`, `getOrDefault`, `containsKey`, `size`, `entrySet()`, `Map.Entry`, `getKey`, `getValue`, printing a map (`{a=1, b=2}`). Known: `HashSet` and one of each (Day 124), `null` (Day 110), a new list filled and given back (Day 122).
- **Warm-up.** `java-s09-l04` item `p1` (Day 124: `add` gives back false for a value the set has).

**Watch**

Watch 1 · `w1` · put pairs a key with a value; get reads it (8 steps). Viz: hashBuckets(age).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<String, Integer> age = new HashMap<>();
        age.put("ann", 30);
        age.put("bo", 25);
        System.out.println(age.get("ann") + " " + age.get("cy"));
        age.put("ann", 31);
        System.out.println(age + " " + age.size());
    }
}
```

Output:

```text
30 null
{ann=31, bo=25} 2
```

Notes:
- line 6, hit 1, event Op: "put pairs the key ann with the value 30."
- line 8, hit 1: "get("ann") gives back 30. cy is not a key, so get gives back null."
- line 9, hit 1, event Op: "ann is a key already: put replaces its value. A key is never there twice."
- line 10, hit 1: "Still 2 pairs. A map prints each key = its value."

Watch 2 · `w2` · One change: getOrDefault gives 0 for a missing key (8 steps). Viz: hashBuckets(age).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<String, Integer> age = new HashMap<>();
        age.put("ann", 30);
        age.put("bo", 25);
        System.out.println(age.get("ann") + " " + age.getOrDefault("cy", 0));
        age.put("ann", 31);
        System.out.println(age + " " + age.size());
    }
}
```

Output:

```text
30 0
{ann=31, bo=25} 2
```

Notes:
- line 8, hit 1: "cy is not a key, so getOrDefault gives back the 0 it was given, not null."

Watch 3 · `w3` · Walking the pairs (19 steps). Viz: hashBuckets(stock), iterationTable(line 9: e).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<String, Integer> stock = new HashMap<>();
        stock.put("tea", 4);
        stock.put("jam", 0);
        stock.put("egg", 12);
        for (Map.Entry<String, Integer> e : stock.entrySet()) {
            if (e.getValue() > 0) {
                System.out.println(e.getKey() + " " + e.getValue());
            }
        }
        System.out.println(stock.containsKey("jam"));
    }
}
```

Output:

```text
tea 4
egg 12
true
```

Notes:
- line 9, hit 1, event Declare: "entrySet gives the pairs one at a time. e is one pair: a key and its value."
- line 11, hit 1: "getKey() and getValue() read the two halves of the pair."
- line 14, hit 1: "jam is a key, with the value 0, so containsKey gives back true."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 7 steps. Viz: hashBuckets(m). Practises: `put` on a key that is there replaces its value; `get` of a missing key is `null`; one pair per key.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<String, String> m = new HashMap<>();
        m.put("a", "x");
        m.put("b", "y");
        m.put("a", "z");
        System.out.println(m.get("a") + " " + m.get("c") + " " + m.size());
    }
}
```

Answer: `z null 2`.

Wrong answer 1: `x null 2`. Why: "put("a", "z") replaces the value of a, so get("a") gives back z." Replay line 8, hit 1, event Op.

Wrong answer 2: `z null 3`. Why: "a is a key already, so the third put adds no pair. There are 2 keys." Replay line 8, hit 1, event Op.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`; 8 steps. Viz: hashBuckets(day). Practises: `getOrDefault` gives the value of a key, or the default for a missing key; `get` gives `null`.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<Integer, String> day = new HashMap<>();
        day.put(1, "mon");
        day.put(2, "tue");
        String a = day.getOrDefault(2, "none");
        String b = day.getOrDefault(9, "none");
        System.out.println(a + " " + b + " " + day.get(9));
    }
}
```

Answer: `tue none null`.

Wrong answer 1: `tue none none`. Why: "get has no default: for the missing key 9 it gives back null." Replay line 10, hit 1.

Wrong answer 2: `none none null`. Why: "2 is a key, so getOrDefault gives back its value, tue." Replay line 8, hit 1, event Declare.

**Trace table**

`t1` · "One row each time line 12 runs. Write k, v and total right after it runs." Rows: each time line 12 runs (`line`) (3 rows, 24 steps). Columns: `k`, `v`, `total`. Given: the first row. Viz: hashBuckets(price), iterationTable(line 10: k, v, total).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<Integer, Integer> price = new HashMap<>();
        price.put(2, 5);
        price.put(1, 3);
        price.put(3, 4);
        int total = 0;
        for (Map.Entry<Integer, Integer> e : price.entrySet()) {
            int k = e.getKey();
            int v = e.getValue();
            total = total + k * v;
        }
        System.out.println(total);
    }
}
```

| k | v | total |
|---|---|---|
| `1` | `3` | `0` |
| `2` | `5` | `3` |
| `3` | `4` | `13` |

Column why: `k`: "The map walks its keys in its own order: here 1, 2, 3, not the order of the puts." `v`: "v is the value paired with k: 3 for 1, 5 for 2, 4 for 3." `total`: "total adds k * v for each pair."

**Planted bug (Fix)**

Story: "Menu.cost(order, prices) adds up the price of each item in the order. An item with no price costs 0: tea and cake with only tea priced at 2 is 2." Viz: stackFrames, hashBuckets(prices).

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Menu {
    static int cost(List<String> order, Map<String, Integer> prices) {
        int total = 0;
        for (String x : order) {
            int p = prices.get(x);
            total = total + p;
        }
        return total;
    }
}
```

Fixed: line 7 (`int p = prices.get(x);`) becomes `int p = prices.getOrDefault(x, 0);`.

The fixed code:

```java
import java.util.*;

class Menu {
    static int cost(List<String> order, Map<String, Integer> prices) {
        int total = 0;
        for (String x : order) {
            int p = prices.getOrDefault(x, 0);
            total = total + p;
        }
        return total;
    }
}
```

bugWhy: "get gives back null for an item with no price, and null cannot be stored in an int. getOrDefault(x, 0) gives 0 instead."

Tests:
Fix test 1: `Menu.cost([tea, jam], {tea=2, jam=3})`. Driver:

```java
Map<String, Integer> p = new HashMap<>();
p.put("tea", 2);
p.put("jam", 3);
System.out.println(Menu.cost(List.of("tea", "jam"), p));
```

Expected: `5`.
The planted bug passes this test.

Fix test 2: `Menu.cost([tea, cake], {tea=2})` [edge: an item with no price]. Driver:

```java
Map<String, Integer> p = new HashMap<>();
p.put("tea", 2);
System.out.println(Menu.cost(List.of("tea", "cake"), p));
```

Expected: `2`.
The planted bug stops with `NullPointerException`.

Fix test 3: `Menu.cost([], {tea=2})` [edge: an empty order]. Driver:

```java
Map<String, Integer> p = new HashMap<>();
p.put("tea", 2);
System.out.println(Menu.cost(List.of(), p));
```

Expected: `0`.
The planted bug passes this test.

**From scratch** (`types`). Viz: stackFrames, hashBuckets(d), indexedBoxes(out).

Prompt (one line each, at most 50 characters):

```text
Write a class named Dict with a method named
translate. It is given a list of words and a
map from words to words. It gives back a new
list: each word, or its value if it is a key.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Dict.translate([the, cat, sat], {the=el, cat=gato})` [example]. Driver:

```java
Map<String, String> d = new HashMap<>();
d.put("the", "el");
d.put("cat", "gato");
System.out.println(Dict.translate(List.of("the", "cat", "sat"), d));
```

Expected: `[el, gato, sat]`.

Test 2: `Dict.translate([], {a=b})` [edge: no words]. Driver:

```java
Map<String, String> d = new HashMap<>();
d.put("a", "b");
System.out.println(Dict.translate(List.of(), d));
```

Expected: `[]`.

Test 3: `Dict.translate([hi, yo], {})` [edge: an empty map]. Driver:

```java
Map<String, String> d = new HashMap<>();
System.out.println(Dict.translate(List.of("hi", "yo"), d));
```

Expected: `[hi, yo]`.

Test 4: `Dict.translate([cat, cat], {cat=gato})` [edge: the same word twice]. Driver:

```java
Map<String, String> d = new HashMap<>();
d.put("cat", "gato");
System.out.println(Dict.translate(List.of("cat", "cat"), d));
```

Expected: `[gato, gato]`.

Test 5: `Dict.translate([a, b], {a=b, b=c})` [edge: a value that is also a key]. Driver:

```java
Map<String, String> d = new HashMap<>();
d.put("a", "b");
d.put("b", "c");
System.out.println(Dict.translate(List.of("a", "b"), d));
```

Expected: `[b, c]`.

Test 6: `Dict.translate([gato], {cat=gato})`. Driver:

```java
Map<String, String> d = new HashMap<>();
d.put("cat", "gato");
System.out.println(Dict.translate(List.of("gato"), d));
```

Expected: `[gato]`.

Reference solution (the largest run is 19 steps):

```java
import java.util.*;

class Dict {
    static List<String> translate(List<String> words, Map<String, String> d) {
        List<String> out = new ArrayList<>();
        for (String w : words) {
            out.add(d.getOrDefault(w, w));
        }
        return out;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `get-not-default`: line 7: `d.getOrDefault(w, w)` → `d.get(w)`. Fails tests 1, 3, 6. Why: "A word that is not a key became null. Keep the word itself when it is not a key: getOrDefault(w, w)."
- `default-empty`: line 7: `d.getOrDefault(w, w)` → `d.getOrDefault(w, "")`. Fails tests 1, 3, 6. Why: "A word that is not a key became empty text. The default should be the word itself."
- `keeps-words`: line 7: `out.add(d.getOrDefault(w, w));` → `out.add(w);`. Fails tests 1, 4, 5. Why: "Every word stayed as it was. Look each word up in the map and add its value."
- `walks-keys`: line 6: `String w : words` → `String w : d.keySet()`. Fails tests 1, 2, 3, 4. Why: "The loop walked the keys of the map, not the given words. Walk the list, and look each word up."

Hint 1: "Make a new list. For each word, add its value from the map, or the word itself when it is not a key. Give the new list back."

Hint 2 (the worked example): "[the, cat, sat]: the is a key, its value is el. cat is a key: gato. sat is not a key, so it stays sat. Give back [el, gato, sat], 3 words."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `getOrDefault(k, d)` gives the value of a key, or d when it is not a key | w2, p2, the Fix |
| a key taken from a list, looked up in a loop | the Fix (`prices.getOrDefault(x, 0)` for each item) |
| the default can be the key itself: `getOrDefault(w, w)` | p2 (a default of the value's own type, `"none"`) |
| a new list, filled in order and given back | plain use (Day 122) |
| `Map<String, String>` and `List<String>` in the method's header | the Fix's code (`cost(List<String> order, Map<String, Integer> prices)`) |

---

### Day 126 · `java-s09-l06` · Inside HashMap: hash to bucket

- **Concept.** A `HashSet` (and a `HashMap`, which a `HashSet` uses inside) keeps its values in a table of buckets, 16 at the start. To place a value it first works out the value's hash, a whole number: for an `Integer` the number itself, for a `String` a number made from its letters (`"hi".hashCode()` is 104 * 31 + 105 = 3329). The bucket is the hash % 16. For a hash of 65536 or more, as most words of three letters or more have, Java first mixes the hash's top bits into it (96737 becomes 96736), so the bucket is that number % 16; the hashes in this lesson are smaller, and nothing changes. A set prints, and a for-each walks it, bucket by bucket from 0 up, which is why its order is not the order of adding. `contains` looks in one bucket only, which is why it is fast.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Collections.** New: the hash table and its 16 buckets, the hash, `hashCode()` of a `String`, bucket = hash % 16, the printing order bucket by bucket, `detail: ["hash"]` steps (hash, bucket, place). Known: `HashSet` (Day 124), `%` and a box number kept inside n boxes (Day 96), the code of a `char` (Day 103), a loop inside a loop (Day 24).
- **Warm-up.** `java-s06-l14` item `p1` (Day 96: each value goes straight to box `(i + 1) % 4` of a second array. It is marked `warmupOk: true` already and no stage uses it yet).

**Watch**

Watch 1 · `w1` · Where a number goes in a HashSet (16 steps). Viz: hashBuckets(s). `detail`: `["hash"]`.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Set<Integer> s = new HashSet<>();
        s.add(5);
        s.add(18);
        s.add(3);
        System.out.println(s);
    }
}
```

Output:

```text
[18, 3, 5]
```

Notes:
- line 6, hit 1, event Hash: "First the hash. For an Integer it is the number itself: 5."
- line 6, hit 2, event Hash: "The bucket is the hash % 16, the number of buckets: 5 % 16 is 5."
- line 7, hit 2, event Hash: "18 % 16 is 2: 18 goes in bucket 2, before the 5."
- line 9, hit 1, event Print: "A set prints bucket by bucket, from 0 up: 18 (bucket 2), 3 (bucket 3), 5 (bucket 5)."

Watch 2 · `w2` · One change: words, placed by their letters (16 steps). Viz: hashBuckets(s). `detail`: `["hash"]`.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Set<String> s = new HashSet<>();
        s.add("f");
        s.add("p");
        s.add("c");
        System.out.println(s);
    }
}
```

Output:

```text
[p, c, f]
```

Notes:
- line 6, hit 1, event Hash: "The hash of a one-letter word is its letter's code: f is 102."
- line 6, hit 2, event Hash: "102 % 16 is 6: f goes in bucket 6."
- line 7, hit 2, event Hash: "p is 112, and 112 % 16 is 0: bucket 0, the first."
- line 9, hit 1, event Print: "Bucket 0, then 3, then 6: p, c, f. Not the order of adding, not A to Z."

Watch 3 · `w3` · The hash of a longer word (15 steps). Viz: hashBuckets(s). `detail`: `["hash"]`.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        String w = "hi";
        int h = w.hashCode();
        System.out.println(h + " " + h % 16);
        Set<String> s = new HashSet<>();
        s.add("go");
        s.add(w);
        System.out.println(s.contains("hi") + " " + s);
    }
}
```

Output:

```text
3329 1
true [hi, go]
```

Notes:
- line 6, hit 1, event Declare: "hashCode works the letters into one number: h is 104 and i is 105: 104 * 31 + 105 = 3329."
- line 7, hit 1, event Print: "3329 % 16 is 1, so hi goes in bucket 1."
- line 10, hit 2, event Hash: "The set does the same: hash 3329, bucket 1."
- line 11, hit 1, event Print: "contains works out the bucket of hi and looks in bucket 1 only."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 7 steps. Viz: hashBuckets(s). Practises: an Integer's bucket is the number % 16; a set prints bucket by bucket from 0.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Set<Integer> s = new HashSet<>();
        s.add(20);
        s.add(7);
        s.add(33);
        System.out.println(s);
    }
}
```

Answer: `[33, 20, 7]`.

Wrong answer 1: `[20, 7, 33]`. Why: "A set does not keep the order of adding. 33 % 16 is 1, the lowest bucket, so 33 prints first." Replay line 9, hit 1.

Wrong answer 2: `[7, 20, 33]`. Why: "Not smallest first: 20 % 16 is 4, before 7's bucket 7, and 33 % 16 is 1." Replay line 9, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`; 77 steps. Viz: iterationTable(line 6: b, c). Practises: the bucket of a key in 4 buckets is `k % 4`; an outer loop over the buckets with an inner loop over every key, looking for the keys of bucket b.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> keys = List.of(9, 4, 6, 13);
        for (int b = 0; b < 4; b++) {
            int c = 0;
            for (int k : keys) {
                if (k % 4 == b) {
                    c++;
                }
            }
            System.out.print(c + " ");
        }
    }
}
```

Answer: `1 2 1 0`.

Wrong answer 1: `1 1 1 1`. Why: "9 and 13 both give 1 when taken % 4, so bucket 1 has 2 keys and bucket 3 has none." Replay line 13, hit 2.

Wrong answer 2: `2 1 1 0`. Why: "Bucket 0 has only 4. The 2 keys in bucket 1 are 9 and 13, printed second." Replay line 13, hit 1.

**Trace table**

`t1` · "One row each time line 8 runs. Write w, h and b right after it runs." Rows: each time line 8 runs (`line`) (4 rows, 20 steps). Columns: `w`, `h`, `b`. Given: the first row. Viz: iterationTable(line 6: w, h, b).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        int n = 8;
        for (String w : List.of("a", "k", "p", "z")) {
            int h = w.hashCode();
            int b = h % n;
        }
    }
}
```

| w | h | b |
|---|---|---|
| `a` | `97` | `1` |
| `k` | `107` | `3` |
| `p` | `112` | `0` |
| `z` | `122` | `2` |

Column why: `w`: "w is the word of this round." `h`: "A one-letter word's hash is its letter's code: a is 97, k 107, p 112, z 122." `b`: "b is the hash % 8, a bucket from 0 to 7."

**Planted bug (Fix)**

Story: "Table.bucket(w, n) should give the bucket of the word w in a table of n buckets, as a HashSet works it out: "hi" in 16 buckets is 1." Viz: stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Table {
    static int bucket(String w, int n) {
        return w.charAt(0) % n;
    }
}
```

Fixed: line 3 (`return w.charAt(0) % n;`) becomes `return w.hashCode() % n;`.

The fixed code:

```java
class Table {
    static int bucket(String w, int n) {
        return w.hashCode() % n;
    }
}
```

bugWhy: "The bucket comes from the hash of the whole word. charAt(0) uses only the first letter, so hi and ho would always share a bucket."

Tests:
Fix test 1: `Table.bucket("hi", 16)`. Driver:

```java
System.out.println(Table.bucket("hi", 16));
```

Expected: `1`.
The planted bug prints `8`.

Fix test 2: `Table.bucket("a", 16)` [edge: a one-letter word]. Driver:

```java
System.out.println(Table.bucket("a", 16));
```

Expected: `1`.
The planted bug passes this test.

Fix test 3: `Table.bucket("go", 8)`. Driver:

```java
System.out.println(Table.bucket("go", 8));
```

Expected: `0`.
The planted bug prints `7`.

**From scratch** (`types`). Viz: stackFrames, iterationTable(line 5: b, k).

Prompt (one line each, at most 50 characters):

```text
Write a class named Walk with a method named
order. It is given a list of whole numbers 0
or more and a number n of buckets. Print the
numbers bucket by bucket, as a HashSet would.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Walk.order([3, 16, 19, 1, 32], 16)` [example]. Driver:

```java
Walk.order(List.of(3, 16, 19, 1, 32), 16);
```

Expected: `16 32 1 3 19`.

Test 2: `Walk.order([], 4)` [edge: no numbers]. Driver:

```java
Walk.order(List.of(), 4);
```

Expected: an empty line.

Test 3: `Walk.order([7], 4)` [edge: one number]. Driver:

```java
Walk.order(List.of(7), 4);
```

Expected: `7`.

Test 4: `Walk.order([5, 6, 7, 8], 4)`. Driver:

```java
Walk.order(List.of(5, 6, 7, 8), 4);
```

Expected: `8 5 6 7`.

Test 5: `Walk.order([20, 4, 12], 8)` [edge: every number in one bucket]. Driver:

```java
Walk.order(List.of(20, 4, 12), 8);
```

Expected: `20 4 12`.

Test 6: `Walk.order([0, 31, 15], 16)` [edge: bucket 0 and the last bucket]. Driver:

```java
Walk.order(List.of(0, 31, 15), 16);
```

Expected: `0 31 15`.

Reference solution (the largest run is 300 steps):

```java
import java.util.*;

class Walk {
    static void order(List<Integer> keys, int n) {
        for (int b = 0; b < n; b++) {
            for (int k : keys) {
                if (k % n == b) {
                    System.out.print(k + " ");
                }
            }
        }
        System.out.println();
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `quotient`: line 7: `k % n == b` → `k / n == b`. Fails tests 1, 4, 5, 6. Why: "k / n is how many times n goes into k, not the bucket. The bucket is what is left over: k % n."
- `loops-swapped`: line 5: `for (int b = 0; b < n; b++) {` → `for (int k : keys) {`; line 6: `for (int k : keys) {` → `for (int b = 0; b < n; b++) {`. Fails tests 1, 4. Why: "With the keys outside, they print in the order given. Walk the buckets outside and the keys inside."
- `one-short`: line 5: `b < n` → `b < n - 1`. Fails tests 3, 4, 6. Why: "The last bucket, n - 1, was never visited, so its numbers were left out."
- `sixteen`: line 7: `k % n` → `k % 16`. Fails tests 3, 4, 5. Why: "The table has n buckets, not always 16. Take each number % n."

Hint 1: "Visit the buckets from 0 to n - 1. For each bucket, walk the whole list and print each number whose remainder when divided by n is that bucket."

Hint 2 (the worked example): "[3, 16, 19, 1, 32] with 16 buckets: bucket 0 holds 16 and 32 (both leave 0). Bucket 1 holds 1. Bucket 3 holds 3 and 19, in the order given. The rest are empty, so print 16 32 1 3 19."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the bucket of a number is `k % n` | w1, p1, the Trace, the Fix |
| a set walks its buckets from 0 up, each bucket in the order its values came | w1, w2, p1 |
| an outer loop over the buckets 0 to n - 1, an inner loop over every key | p2 |
| print on one line, then end the line once at the end | p2 (`print` inside the loop); plain use (Day 24) |

---

### Day 127 · `java-s09-l07` · Inside HashMap: collisions and growth

- **Concept.** Two keys can land in the same bucket: 5 and 21 both give 5 when taken % 16. This is a collision, and the bucket keeps a chain of keys, in the order they came. To add a key, the table compares it with each key of its bucket's chain using `equals`: if one is equal, the key is there already (a set changes nothing; a map replaces the value, and the key keeps its place), and if none is, the new key joins the end of the chain. When a 13th key arrives, more than 3/4 of 16, the table doubles to 32 buckets and every key is placed again by its hash % 32, so short chains stay short.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Collections.** New: collisions, a bucket's chain and its order, the compare steps with `equals`, a key found again (replace), the growth to 32 buckets when the size passes 3/4. Known: buckets and hash % 16 (Day 126), `HashMap` and `put` on a key that is there (Day 125), an array with a slot per value (Day 88), a running best (Day 85).
- **Warm-up.** `java-s09-l06` item `p1` (Day 126: an Integer's bucket is the number % 16; a set prints bucket by bucket).

**Watch**

Watch 1 · `w1` · Two keys in one bucket (23 steps). Viz: hashBuckets(s). `detail`: `["hash"]`.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Set<Integer> s = new HashSet<>();
        s.add(5);
        s.add(21);
        s.add(37);
        s.add(6);
        System.out.println(s);
    }
}
```

Output:

```text
[5, 21, 37, 6]
```

Notes:
- line 7, hit 2, event Hash: "21 % 16 is 5, the bucket that holds 5. Two keys, one bucket: a collision."
- line 7, hit 3, event Hash: "21 is compared with 5. They are not equal, so 21 is not there yet."
- line 8, hit 4, event Hash: "37 is compared with every key of the chain: 5, then 21. It joins the end."
- line 10, hit 1, event Print: "Bucket 5 prints its chain in order, 5, 21, 37, then bucket 6: the 6."

Watch 2 · `w2` · One change: 21 is added again (25 steps). Viz: hashBuckets(s). `detail`: `["hash"]`.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Set<Integer> s = new HashSet<>();
        s.add(5);
        s.add(21);
        s.add(37);
        s.add(21);
        System.out.println(s);
    }
}
```

Output:

```text
[5, 21, 37]
```

Notes:
- line 9, hit 4, event Hash: "The second key of the chain equals 21: the key is there already."
- line 9, hit 5, event Hash: "So nothing is added. The chain stays 5, 21, 37."

Watch 3 · `w3` · The table doubles (85 steps). Viz: hashBuckets(m). `detail`: `["hash"]`.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<Integer, String> m = new HashMap<>();
        for (int i = 0; i < 13; i++) {
            m.put(i * 3, "v");
        }
        System.out.println(m.keySet());
    }
}
```

Output:

```text
[0, 33, 3, 36, 6, 9, 12, 15, 18, 21, 24, 27, 30]
```

Notes:
- line 7, hit 35, event Hash: "33 % 16 is 1. With 16 buckets, 33 goes in bucket 1."
- line 7, hit 40, event Hash: "The 13th key makes the table more than 3/4 full: it doubles to 32 buckets."
- line 9, hit 1, event Print: "Every key was placed again by its hash % 32: 33 is in bucket 1, 36 in bucket 4."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 8 steps. Viz: hashBuckets(s). Practises: keys with the same bucket form a chain in the order they came; buckets print from 0 up.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Set<Integer> s = new HashSet<>();
        s.add(9);
        s.add(2);
        s.add(25);
        s.add(18);
        System.out.println(s);
    }
}
```

Answer: `[2, 18, 9, 25]`.

Wrong answer 1: `[2, 9, 18, 25]`. Why: "Not smallest first: 18 % 16 is 2, so it is in bucket 2, after the 2." Replay line 9, hit 1, event Op.

Wrong answer 2: `[9, 25, 2, 18]`. Why: "The buckets print from 0 up, and 2 and 18 are in bucket 2, before bucket 9." Replay line 10, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 8 steps. Viz: hashBuckets(m). Practises: a key found again in the chain keeps its place; its value is replaced.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<Integer, String> m = new HashMap<>();
        m.put(4, "a");
        m.put(20, "b");
        m.put(36, "c");
        m.put(20, "d");
        System.out.println(m);
    }
}
```

Answer: `{4=a, 20=d, 36=c}`.

Wrong answer 1: `{4=a, 36=c, 20=d}`. Why: "20 is found in the chain, so its value is replaced where it is. It does not move to the end." Replay line 9, hit 1, event Op.

Wrong answer 2: `{4=a, 20=b, 36=c}`. Why: "put on a key that is there replaces its value: b becomes d." Replay line 9, hit 1, event Op.

**Trace table**

`t1` · "One row each time line 10 runs. Write k, b and c right after it runs." Rows: each time line 10 runs (`line`) (5 rows, 31 steps). Columns: `k`, `b`, `c`. Given: the first row. Viz: indexedBoxes(count; b), iterationTable(line 7: k, b, c).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        int n = 8;
        int[] count = new int[n];
        for (int k : List.of(3, 11, 5, 19, 13)) {
            int b = k % n;
            count[b]++;
            int c = count[b];
        }
        System.out.println(count[3] + " " + count[5]);
    }
}
```

| k | b | c |
|---|---|---|
| `3` | `3` | `1` |
| `11` | `3` | `2` |
| `5` | `5` | `1` |
| `19` | `3` | `3` |
| `13` | `5` | `2` |

Column why: `k`: "k takes the keys of the list in order." `b`: "b is the bucket: k % 8." `c`: "c is how many keys bucket b holds now, this one too."

**Planted bug (Fix)**

Story: "Grow.buckets(size) gives the number of buckets a HashMap has after size keys: 16 at the start, doubled whenever the size is more than 3/4 of it. 12 keys: 16." Viz: stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Grow {
    static int buckets(int size) {
        int cap = 16;
        while (size >= cap * 3 / 4) {
            cap = cap * 2;
        }
        return cap;
    }
}
```

Fixed: line 4 (`while (size >= cap * 3 / 4) {`) becomes `while (size > cap * 3 / 4) {`.

The fixed code:

```java
class Grow {
    static int buckets(int size) {
        int cap = 16;
        while (size > cap * 3 / 4) {
            cap = cap * 2;
        }
        return cap;
    }
}
```

bugWhy: "The table grows when the size is more than 3/4 of it. 12 keys in 16 buckets is exactly 3/4, which is not more: it stays 16."

Tests:
Fix test 1: `Grow.buckets(12)` [edge: exactly 3/4 full]. Driver:

```java
System.out.println(Grow.buckets(12));
```

Expected: `16`.
The planted bug prints `32`.

Fix test 2: `Grow.buckets(13)`. Driver:

```java
System.out.println(Grow.buckets(13));
```

Expected: `32`.
The planted bug passes this test.

Fix test 3: `Grow.buckets(24)`. Driver:

```java
System.out.println(Grow.buckets(24));
```

Expected: `32`.
The planted bug prints `64`.

Fix test 4: `Grow.buckets(0)` [edge: no keys]. Driver:

```java
System.out.println(Grow.buckets(0));
```

Expected: `16`.
The planted bug passes this test.

**From scratch** (`types`). Viz: stackFrames, indexedBoxes(count; b).

Prompt (one line each, at most 50 characters):

```text
Write a class named Chains with a method named
longest. It is given a list of different whole
numbers 0 or more and a number n of buckets. It
gives back how many keys the fullest bucket has.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Chains.longest([5, 21, 6, 37, 2], 16)` [example]. Driver:

```java
System.out.println(Chains.longest(List.of(5, 21, 6, 37, 2), 16));
```

Expected: `3`.

Test 2: `Chains.longest([], 8)` [edge: no keys]. Driver:

```java
System.out.println(Chains.longest(List.of(), 8));
```

Expected: `0`.

Test 3: `Chains.longest([3], 8)` [edge: one key]. Driver:

```java
System.out.println(Chains.longest(List.of(3), 8));
```

Expected: `1`.

Test 4: `Chains.longest([0, 8, 16, 24], 8)` [edge: every key in bucket 0]. Driver:

```java
System.out.println(Chains.longest(List.of(0, 8, 16, 24), 8));
```

Expected: `4`.

Test 5: `Chains.longest([1, 2, 3, 4], 4)` [edge: no collisions]. Driver:

```java
System.out.println(Chains.longest(List.of(1, 2, 3, 4), 4));
```

Expected: `1`.

Test 6: `Chains.longest([9, 1, 17, 2, 10], 8)`. Driver:

```java
System.out.println(Chains.longest(List.of(9, 1, 17, 2, 10), 8));
```

Expected: `3`.

Reference solution (the largest run is 36 steps):

```java
import java.util.*;

class Chains {
    static int longest(List<Integer> keys, int n) {
        int[] count = new int[n];
        int best = 0;
        for (int k : keys) {
            int b = k % n;
            count[b]++;
            if (count[b] > best) {
                best = count[b];
            }
        }
        return best;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `counts-keys`: line 14: `return best;` → `return keys.size();`. Fails tests 1, 5, 6. Why: "That is how many keys there are in all. Count the keys of each bucket and keep the largest count."
- `quotient`: line 8: `k % n` → `k / n`. Fails tests 4, 5, 6. Why: "k / n is how many times n goes into k. The bucket is the remainder, k % n."
- `returns-bucket`: line 11: `best = count[b];` → `best = b;`. Fails tests 1, 3, 4, 6. Why: "best became a bucket number, not a count. Keep the count of the fullest bucket."
- `sets-one`: line 9: `count[b]++;` → `count[b] = 1;`. Fails tests 1, 4, 6. Why: "Each bucket's count was set to 1, not raised by 1, so a chain of 3 still counted 1."

Hint 1: "Keep a count for each bucket, 0 to n - 1. For each key, add 1 to the count of its bucket, the key % n. Keep the largest count seen so far and give it back."

Hint 2 (the worked example): "[5, 21, 6, 37, 2] in 16 buckets: 5 goes in bucket 5, which counts 1. 21 also in 5: 2. 6 in bucket 6: 1. 37 in bucket 5: 3. 2 in bucket 2: 1. The largest count is 3."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the bucket of a key is `k % n` | w1, p1, the Trace |
| keys with the same bucket share it: a chain of them | w1, w2, p1, p2 |
| an array with a count for each bucket: `count[b]++` | the Trace |
| a running best: keep the largest count seen so far | plain use (Day 85) |
| for-each over a list of keys in a method | plain use (Days 122 and 126) |

---

### Day 128 · `java-s09-l08` · equals and hashCode

- **Concept.** A map finds a key in two steps: the key's `hashCode()` picks the bucket, then `equals` compares it with the keys of that bucket (it compares the hashes first, and calls `equals` only when they match). A class of your own uses `Object`'s versions unless it writes its own: every object is then equal only to itself and has a hash of its own, so `new Pt(1, 2)` never finds the key `new Pt(1, 2)`. Writing `equals` alone is not enough, as equal objects still land in different buckets. The rule: objects that are equal must give the same `hashCode()`. So `hashCode` uses the same fields as `equals`, combined as `31 * x + y`; a `char` field counts as its code.
- **Length.** About 30 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write. The Write is a whole class with two methods.
- **Collections.** New: `public int hashCode()`, a key class in a `HashMap` and a `HashSet`, the rule that equal objects give equal hashes, `31 * x + y`, a `char` field in a hash. Known: `equals(Object o)` with its fixed first lines (Day 113), `@Override` (Day 113), constructors (Day 109), hash, bucket and compare (Days 126 and 127), `String`'s `hashCode()` (Day 126).
- **Warm-up.** `java-s09-l07` item `p2` (Day 127: a key found again in the chain keeps its place; its value is replaced).

**Watch**

Watch 1 · `w1` · A key class of your own, with neither method (22 steps). Viz: hashBuckets(m), heapGraph.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<Pt, String> m = new HashMap<>();
        m.put(new Pt(1, 2), "home");
        System.out.println(m.get(new Pt(1, 2)) + " " + m.size());
        m.put(new Pt(1, 2), "shop");
        System.out.println(m.size());
    }
}

class Pt {
    int x;
    int y;

    Pt(int x, int y) {
        this.x = x;
        this.y = y;
    }
}
```

Output:

```text
null 1
2
```

Notes:
- line 6, hit 1, event Op: "The key is a Pt object, x 1 and y 2."
- line 7, hit 1: "Another Pt with the same fields is another object. Pt has no equals of its own: null."
- line 9, hit 1: "So the map now holds two keys with the same fields."

Watch 2 · `w2` · One change: Pt writes equals (22 steps). Viz: hashBuckets(m), heapGraph.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<Pt, String> m = new HashMap<>();
        m.put(new Pt(1, 2), "home");
        System.out.println(m.get(new Pt(1, 2)) + " " + m.size());
        m.put(new Pt(1, 2), "shop");
        System.out.println(m.size());
    }
}

class Pt {
    int x;
    int y;

    Pt(int x, int y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Pt)) {
            return false;
        }
        Pt p = (Pt) o;
        return x == p.x && y == p.y;
    }
}
```

Output:

```text
null 1
2
```

Notes:
- line 7, hit 1: "Still null. Each Pt still has a hash of its own, and the two hashes differ."
- line 9, hit 1: "equals was never called: the map asks equals only about keys whose hashes match."

Watch 3 · `w3` · One change: Pt writes hashCode too (36 steps). Viz: hashBuckets(m), heapGraph.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<Pt, String> m = new HashMap<>();
        m.put(new Pt(1, 2), "home");
        System.out.println(m.get(new Pt(1, 2)) + " " + m.size());
        m.put(new Pt(1, 2), "shop");
        System.out.println(m.size());
    }
}

class Pt {
    int x;
    int y;

    Pt(int x, int y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Pt)) {
            return false;
        }
        Pt p = (Pt) o;
        return x == p.x && y == p.y;
    }

    @Override
    public int hashCode() {
        return 31 * x + y;
    }
}
```

Output:

```text
home 1
1
```

Notes:
- line 33, hit 1, event Return: "hashCode gives 31 * 1 + 2 = 33. Every Pt(1, 2) gives 33, so they all go to bucket 1."
- line 23, hit 1, event Call: "The hashes match, so the map asks equals. The fields match too."
- line 7, hit 1: "Found: home. Equal objects with equal hashes work as one key."
- line 8, hit 1, event Op: "The same key again: its value is replaced, and the map keeps 1 key."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w3`; 43 steps. Viz: hashBuckets(s). Practises: a key class with `equals` on both fields and `hashCode` `31 * x + y` works as one key per value; x 1, y 2 and x 2, y 1 differ.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Set<Pt> s = new HashSet<>();
        s.add(new Pt(1, 2));
        s.add(new Pt(2, 1));
        s.add(new Pt(1, 2));
        System.out.println(s.size() + " " + s.contains(new Pt(2, 1)));
    }
}

class Pt {
    int x;
    int y;

    Pt(int x, int y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Pt)) {
            return false;
        }
        Pt p = (Pt) o;
        return x == p.x && y == p.y;
    }

    @Override
    public int hashCode() {
        return 31 * x + y;
    }
}
```

Answer: `2 true`.

Wrong answer 1: `3 false`. Why: "Pt has equals and hashCode, so the second Pt(1, 2) is found and not added again." Replay line 8, hit 1, event Op.

Wrong answer 2: `1 true`. Why: "Pt(2, 1) is not equal to Pt(1, 2): x and y must both match. Its hash is 63, not 33." Replay line 7, hit 1, event Op.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 12 steps. Viz: stackFrames. Practises: `31 * n + c` combines two fields; a `char` in arithmetic is its code (a is 97); the bucket is the hash % 16.

```java
public class Main {
    public static void main(String[] args) {
        Tag t = new Tag('a', 2);
        int h = t.hashCode();
        System.out.println(h + " " + h % 16);
    }
}

class Tag {
    char c;
    int n;

    Tag(char c, int n) {
        this.c = c;
        this.n = n;
    }

    @Override
    public int hashCode() {
        return 31 * n + c;
    }
}
```

Answer: `159 15`.

Wrong answer 1: `63 15`. Why: "A char in arithmetic is its code: a is 97, not 1. 31 * 2 + 97 = 159." Replay line 20, hit 1, event Return.

Wrong answer 2: `159 9`. Why: "159 / 16 is 9, but the bucket is what is left over: 159 % 16 is 15." Replay line 5, hit 1.

**Trace table**

`t1` · "One row each time line 10 runs. Write i, h and b right after it runs." Rows: each time line 10 runs (`line`) (4 rows, 57 steps). Columns: `i`, `h`, `b`. Given: the first row. Viz: stackFrames, iterationTable(line 6: i, h, b).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Pt[] ps = {new Pt(1, 2), new Pt(2, 1), new Pt(0, 33), new Pt(1, 3)};
        for (int i = 0; i < ps.length; i++) {
            Pt p = ps[i];
            int h = p.hashCode();
            int b = h % 16;
            System.out.println(i + " " + h + " " + b);
        }
    }
}

class Pt {
    int x;
    int y;

    Pt(int x, int y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public int hashCode() {
        return 31 * x + y;
    }
}
```

| i | h | b |
|---|---|---|
| `0` | `33` | `1` |
| `1` | `63` | `15` |
| `2` | `33` | `1` |
| `3` | `34` | `2` |

Column why: `i`: "i is the box of the array looked at." `h`: "h is 31 * x + y for the Pt in box i. Pt(0, 33) gives 33 too: equal hashes, not equal points." `b`: "b is the bucket: h % 16."

**Planted bug (Fix)**

Story: "Two Visits by the same name are one visitor, whatever the hour: a set of Ann at 9, Bo at 9 and Ann at 11 should hold 2." Viz: stackFrames, hashBuckets(s).

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Visit {
    String name;
    int hour;

    Visit(String name, int hour) {
        this.name = name;
        this.hour = hour;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Visit)) {
            return false;
        }
        Visit v = (Visit) o;
        return name.equals(v.name);
    }

    @Override
    public int hashCode() {
        return 31 * name.hashCode() + hour;
    }
}
```

Fixed: line 23 (`return 31 * name.hashCode() + hour;`) becomes `return name.hashCode();`.

The fixed code:

```java
import java.util.*;

class Visit {
    String name;
    int hour;

    Visit(String name, int hour) {
        this.name = name;
        this.hour = hour;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Visit)) {
            return false;
        }
        Visit v = (Visit) o;
        return name.equals(v.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }
}
```

bugWhy: "Ann at 9 and Ann at 11 are equal, but the hour made their hashes differ, so the set never compared them. hashCode must use only the fields equals uses."

Tests:
Fix test 1: `a set of Ann 9, Bo 9, Ann 11`. Driver:

```java
Set<Visit> s = new HashSet<>();
s.add(new Visit("Ann", 9));
s.add(new Visit("Bo", 9));
s.add(new Visit("Ann", 11));
System.out.println(s.size());
```

Expected: `2`.
The planted bug prints `3`.

Fix test 2: `Ann 9 equals Ann 11`. Driver:

```java
System.out.println(new Visit("Ann", 9).equals(new Visit("Ann", 11)));
```

Expected: `true`.
The planted bug passes this test.

Fix test 3: `a map with the key Cy 8, asked for Cy 10` [edge: the same name at another hour]. Driver:

```java
Map<Visit, Integer> m = new HashMap<>();
m.put(new Visit("Cy", 8), 1);
System.out.println(m.containsKey(new Visit("Cy", 10)));
```

Expected: `true`.
The planted bug prints `false`.

**From scratch** (`types`). Viz: stackFrames, hashBuckets(s), heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write a class named Seat, made from a row letter
and a number. Two Seats with the same row and
number must be equal and one key in a HashSet
or a HashMap: write equals and hashCode.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `a set of Seats A1, A1, B1` [example]. Driver:

```java
Set<Seat> s = new HashSet<>();
s.add(new Seat('A', 1));
s.add(new Seat('A', 1));
s.add(new Seat('B', 1));
System.out.println(s.size());
```

Expected: `2`.

Test 2: `a map with the key C4, asked for C4`. Driver:

```java
Map<Seat, String> m = new HashMap<>();
m.put(new Seat('C', 4), "Ann");
System.out.println(m.get(new Seat('C', 4)));
```

Expected: `Ann`.

Test 3: `A1 equals A2` [edge: the same row, another number]. Driver:

```java
System.out.println(new Seat('A', 1).equals(new Seat('A', 2)));
```

Expected: `false`.

Test 4: `A1 equals B1` [edge: the same number, another row]. Driver:

```java
System.out.println(new Seat('A', 1).equals(new Seat('B', 1)));
```

Expected: `false`.

Test 5: `D7 equals the text "D7"` [edge: not a Seat]. Driver:

```java
System.out.println(new Seat('D', 7).equals("D7"));
```

Expected: `false`.

Test 6: `a set with E2, asked for E2 and E3`. Driver:

```java
Set<Seat> s = new HashSet<>();
s.add(new Seat('E', 2));
System.out.println(s.contains(new Seat('E', 2)) + " " + s.contains(new Seat('E', 3)));
```

Expected: `true false`.

Test 7: `A1 and A1: equal, and their hashes`. Driver:

```java
Seat a = new Seat('A', 1);
Seat b = new Seat('A', 1);
System.out.println(a.equals(b) + " " + (a.hashCode() == b.hashCode()));
```

Expected: `true true`.

Reference solution (the largest run is 32 steps):

```java
import java.util.*;

class Seat {
    char row;
    int num;

    Seat(char row, int num) {
        this.row = row;
        this.num = num;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Seat)) {
            return false;
        }
        Seat s = (Seat) o;
        return row == s.row && num == s.num;
    }

    @Override
    public int hashCode() {
        return 31 * row + num;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `row-only`: line 18: `return row == s.row && num == s.num;` → `return row == s.row;`. Fails test 3. Why: "A1 and A2 were equal. Two Seats are equal only when the row and the number both match."
- `same-object`: line 18: `return row == s.row && num == s.num;` → `return this == s;`. Fails tests 1, 2, 6, 7. Why: "this == s asks for one object, so two Seats made apart were never equal. Compare the fields."
- `equals-seat`: line 12: `@Override` removed; line 13: `equals(Object o)` → `equals(Seat o)`. Fails tests 1, 2, 6. Why: "equals(Seat o) is a new method, not Object's equals, and a HashSet calls equals(Object). Keep the parameter an Object."
- `num-not-set`: line 9: `this.num = num;` removed. Fails tests 3, 6. Why: "num was never set, so every Seat had the number 0, and A1 equalled A2."

Hint 1: "equals: return false if o is not a Seat, then compare the row and the number. hashCode: combine the same two fields, 31 times the row plus the number."

Hint 2 (the worked example): "Seat A1: the row A has the code 65, so its hash is 31 times 65 plus 1, 2016. Another A1 gives 2016 too, lands in the same bucket, and equals finds both fields match: one key. B1 gives 2047: another key."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the fixed first lines of `equals`: `instanceof`, then a cast | w2, w3, p1, the Fix; Day 113 |
| `equals` compares both fields with `&&` | w2, w3, p1 |
| `hashCode` combines the same fields: `31 * x + y` | w3, p1, p2, the Trace |
| a `char` field in a hash counts as its code | p2 |
| equal objects must give equal hashes: no field in `hashCode` that `equals` leaves out | w2, the Fix |
| a constructor that sets two fields, `@Override` | plain use (Days 109 and 113) |

---

### Day 129 · `java-s09-l09` · Counting with a map

- **Concept.** A map from each value to how many times it came counts anything: `m.put(x, m.getOrDefault(x, 0) + 1)` gives 1 to a new value and adds 1 to one met before. Once the counts are made, a second walk over the values, in their own order, answers questions about them: the first value that comes once, or the value that comes most, where `>` (not `>=`) keeps the first one met on a tie. Walking the map instead would meet the values in the map's own order.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Collections.** New: the counting line `m.put(x, m.getOrDefault(x, 0) + 1)`, `Map<Character, Integer>`, a second pass over the values that reads their counts. Known: `HashMap`, `getOrDefault`, `get` (Day 125), a count per letter with an array and the first letter that does not repeat (Days 102 and 105), a running best (Day 85).
- **Warm-up.** `java-s07-l09` item `p2` (Day 105: two passes: count every letter, then the first letter whose count is 1. It is marked `warmupOk: true` already and no stage uses it yet).

**Watch**

Watch 1 · `w1` · Counting the letters of a word (31 steps). Viz: hashBuckets(m), iterationTable(line 7: i, c).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        String s = "banana";
        Map<Character, Integer> m = new HashMap<>();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            m.put(c, m.getOrDefault(c, 0) + 1);
        }
        System.out.println(m);
    }
}
```

Output:

```text
{a=3, b=1, n=2}
```

Notes:
- line 9, hit 1, event Op: "b is not a key yet: getOrDefault gives 0, and b gets 0 + 1 = 1."
- line 9, hit 4, event Op: "a is a key with 1: getOrDefault gives 1, so a gets 2."
- line 11, hit 1: "Each letter with the number of times it came. No array of 26 boxes was needed."

Watch 2 · `w2` · One change: counting words (24 steps). Viz: hashBuckets(m), iterationTable(line 7: c).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> s = List.of("red", "tan", "red", "red", "tan", "sky");
        Map<String, Integer> m = new HashMap<>();
        for (String c : s) {
            m.put(c, m.getOrDefault(c, 0) + 1);
        }
        System.out.println(m);
    }
}
```

Output:

```text
{red=3, tan=2, sky=1}
```

Notes:
- line 8, hit 3, event Op: "The same line counts words: red comes a second time and gets 2."
- line 10, hit 1: "Any value can be a key, so the same line counts letters, words or numbers."

Watch 3 · `w3` · The first letter that comes once (29 steps). Viz: hashBuckets(m), iterationTable(line 10: i).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        String s = "swiss";
        Map<Character, Integer> m = new HashMap<>();
        for (int i = 0; i < s.length(); i++) {
            m.put(s.charAt(i), m.getOrDefault(s.charAt(i), 0) + 1);
        }
        for (int i = 0; i < s.length(); i++) {
            if (m.get(s.charAt(i)) == 1) {
                System.out.println(s.charAt(i));
                break;
            }
        }
    }
}
```

Output:

```text
w
```

Notes:
- line 10, hit 1, event Declare: "The counts are made: s 3, w 1, i 1. Now walk the word again, from its start."
- line 11, hit 2, event Condition: "w came once. Walking the word, not the map, finds the first such letter: w."
- line 13, hit 1, event Jump: "Found: break stops the walk, so i is never printed."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 16 steps. Viz: hashBuckets(m), iterationTable(line 6: w). Practises: the counting line: a new key gets 1, a key met before gets its count plus 1; `getOrDefault` for a missing key.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<String, Integer> m = new HashMap<>();
        for (String w : List.of("ox", "ox", "elk")) {
            m.put(w, m.getOrDefault(w, 0) + 1);
        }
        int a = m.get("ox");
        int b = m.getOrDefault("yak", 0);
        System.out.println(a + " " + m.get("elk") + " " + b);
    }
}
```

Answer: `2 1 0`.

Wrong answer 1: `1 1 0`. Why: "The second ox finds the key ox with 1, so it gets 1 + 1 = 2." Replay line 7, hit 2, event Op.

Wrong answer 2: `2 1 null`. Why: "yak is not a key, so getOrDefault gives back the default it was given: 0." Replay line 10, hit 1, event Declare.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 18 steps. Viz: iterationTable(line 6: w, best). Practises: a running best with `>`: a later value that only ties does not replace it, so the first one met wins.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        String best = "";
        for (String w : List.of("cat", "dog", "ox", "emu")) {
            if (w.length() > best.length()) {
                best = w;
            }
        }
        System.out.println(best);
    }
}
```

Answer: `cat`.

Wrong answer 1: `emu`. Why: "emu is only as long as cat, not longer. With >, a tie keeps the first: cat." Replay line 7, hit 4, event Condition.

Wrong answer 2: `dog`. Why: "dog is as long as cat, not longer, so best stays cat." Replay line 7, hit 2, event Condition.

**Trace table**

`t1` · "One row each time line 11 runs. Write x and c right after it runs." Rows: each time line 11 runs (`line`) (6 rows, 43 steps). Columns: `x`, `c`. Given: the first row. Viz: hashBuckets(m), iterationTable(line 10: x, c).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> w = List.of("b", "a", "b", "c", "a", "b");
        Map<String, Integer> m = new HashMap<>();
        for (String x : w) {
            m.put(x, m.getOrDefault(x, 0) + 1);
        }
        for (String x : w) {
            int c = m.get(x);
        }
        System.out.println(m);
    }
}
```

| x | c |
|---|---|
| `b` | `3` |
| `a` | `2` |
| `b` | `3` |
| `c` | `1` |
| `a` | `2` |
| `b` | `3` |

Column why: `x`: "The second walk goes over the list again, in its own order, repeats too." `c`: "c is the full count of x, made by the first walk: b 3, a 2, c 1."

**Planted bug (Fix)**

Story: "Tally.count(w) should give back a map from each word to how many times it comes: [a, b, a] gives {a=2, b=1}." Viz: stackFrames, hashBuckets(m).

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Tally {
    static Map<String, Integer> count(List<String> w) {
        Map<String, Integer> m = new HashMap<>();
        for (String x : w) {
            m.put(x, 1);
        }
        return m;
    }
}
```

Fixed: line 7 (`m.put(x, 1);`) becomes `m.put(x, m.getOrDefault(x, 0) + 1);`.

The fixed code:

```java
import java.util.*;

class Tally {
    static Map<String, Integer> count(List<String> w) {
        Map<String, Integer> m = new HashMap<>();
        for (String x : w) {
            m.put(x, m.getOrDefault(x, 0) + 1);
        }
        return m;
    }
}
```

bugWhy: "put(x, 1) sets the count back to 1 each time. Add 1 to the count so far: getOrDefault(x, 0) + 1."

Tests:
Fix test 1: `Tally.count([a, b, a])`. Driver:

```java
System.out.println(Tally.count(List.of("a", "b", "a")));
```

Expected: `{a=2, b=1}`.
The planted bug prints `{a=1, b=1}`.

Fix test 2: `Tally.count([z])` [edge: one word]. Driver:

```java
System.out.println(Tally.count(List.of("z")));
```

Expected: `{z=1}`.
The planted bug passes this test.

Fix test 3: `Tally.count([k, k, k])` [edge: one word three times]. Driver:

```java
System.out.println(Tally.count(List.of("k", "k", "k")));
```

Expected: `{k=3}`.
The planted bug prints `{k=1}`.

**From scratch** (`types`). Viz: stackFrames, hashBuckets(m).

Prompt (one line each, at most 50 characters):

```text
Write a class named Talk with a method named
top. It is given a list of words and gives back
the word that comes most often; on a tie, the
one met first. No words gives back empty text.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Talk.top([red, tan, red])` [example]. Driver:

```java
System.out.println(Talk.top(List.of("red", "tan", "red")));
```

Expected: `red`.

Test 2: `Talk.top([z, o, p, p, o])` [edge: a tie: o is met first]. Driver:

```java
System.out.println(Talk.top(List.of("z", "o", "p", "p", "o")));
```

Expected: `o`.

Test 3: `Talk.top([])` [edge: no words]. Driver:

```java
System.out.println(Talk.top(List.of()));
```

Expected: an empty line.

Test 4: `Talk.top([solo])` [edge: one word]. Driver:

```java
System.out.println(Talk.top(List.of("solo")));
```

Expected: `solo`.

Test 5: `Talk.top([a, b, c])` [edge: every word once]. Driver:

```java
System.out.println(Talk.top(List.of("a", "b", "c")));
```

Expected: `a`.

Test 6: `Talk.top([x, y, y])`. Driver:

```java
System.out.println(Talk.top(List.of("x", "y", "y")));
```

Expected: `y`.

Test 7: `Talk.top([b, a, b, a])`. Driver:

```java
System.out.println(Talk.top(List.of("b", "a", "b", "a")));
```

Expected: `b`.

Reference solution (the largest run is 44 steps):

```java
import java.util.*;

class Talk {
    static String top(List<String> words) {
        Map<String, Integer> m = new HashMap<>();
        for (String w : words) {
            m.put(w, m.getOrDefault(w, 0) + 1);
        }
        String best = "";
        int most = 0;
        for (String w : words) {
            if (m.get(w) > most) {
                most = m.get(w);
                best = w;
            }
        }
        return best;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `ge-last`: line 12: `m.get(w) > most` → `m.get(w) >= most`. Fails tests 5, 7. Why: "With >=, a later word that only ties takes over. With >, the first word met keeps its place."
- `put-one`: line 7: `m.getOrDefault(w, 0) + 1` → `1`. Fails tests 2, 6. Why: "Every count was set to 1, so the first word always won. Add 1 to the count so far."
- `walks-map`: line 11: `String w : words` → `String w : m.keySet()`. Fails tests 2, 7. Why: "The map gives its keys in its own order, not the list's, so a tie went to the wrong word. Walk the list."
- `best-not-set`: line 14: `best = w;` removed. Fails tests 1, 2, 4, 5, 6, 7. Why: "most was raised, but best was never set, so the answer stayed empty. Keep the word with its count."

Hint 1: "First count every word in a map. Then walk the list again: when a word's count is more than the most seen so far, keep that count and that word."

Hint 2 (the worked example): "[z, o, p, p, o]: the counts are z 1, o 2, p 2. Walk again: z has 1, more than 0, so keep z. o has 2, more than 1: keep o. p has 2, not more than 2, so o stays. The answer is o."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| count with `m.put(w, m.getOrDefault(w, 0) + 1)` | w1, w2, p1, the Trace, the Fix |
| a second walk over the list, reading each word's count with `get` | w3, the Trace |
| walk the list, not the map, to meet the words in their own order | w3 |
| a running best with `>` keeps the first on a tie | p2 |
| keep two things together: the largest count and its word | p2 (`best` and `best.length()`); plain use (Day 85, the largest and where it is) |

---

### Day 130 · `java-s09-l10` · Comparable and Comparator

- **Concept.** `Collections.sort(list)` puts numbers smallest first and text A to Z (capitals before small letters). To sort objects of your own, the class says how two compare: it `implements Comparable<Person>` and writes `compareTo(Person other)`, which gives a negative number when this one comes first, a positive one when the other does, and 0 when it does not matter; `age - other.age` puts the youngest first, and `other.age - age` the oldest. Another order is given by a separate class that `implements Comparator<Person>` and writes `compare(a, b)`, passed as `Collections.sort(list, new ByName())`. The sort keeps equal objects in the order they had, so a tie is broken only if `compareTo` breaks it, for example by comparing names next.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Collections.** New: `Collections.sort` with natural order, `implements Comparable<T>`, `compareTo` and the sign of its answer, `implements Comparator<T>` and `compare`, `Collections.sort(list, comparator)`, a stable sort, breaking a tie with a second field. Known: `String`'s `compareTo` (Day 99), `implements` and `@Override` (Day 118), `ArrayList` (Day 121).
- **Warm-up.** `java-s09-l08` item `p2` (Day 128: `31 * n + c` combines two fields; a `char` in arithmetic is its code).

**Watch**

Watch 1 · `w1` · Sorting numbers and words (7 steps). Viz: indexedBoxes(a, w).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> a = new ArrayList<>(List.of(5, 2, 9, 1));
        Collections.sort(a);
        List<String> w = new ArrayList<>(List.of("pear", "Fig", "apple"));
        Collections.sort(w);
        System.out.println(a + " " + w);
    }
}
```

Output:

```text
[1, 2, 5, 9] [Fig, apple, pear]
```

Notes:
- line 6, hit 1, event Op: "Collections.sort puts numbers in order, the smallest first."
- line 8, hit 1, event Op: "Words go A to Z by compareTo, letter by letter."
- line 9, hit 1: "Fig comes first: every capital letter comes before every small one."

Watch 2 · `w2` · A class says how two of its objects compare (38 steps). Viz: indexedBoxes(ps), stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Person> ps = new ArrayList<>();
        ps.add(new Person("Zed", 30));
        ps.add(new Person("Amy", 25));
        ps.add(new Person("Bob", 30));
        Collections.sort(ps);
        for (Person p : ps) {
            System.out.print(p.name + " ");
        }
    }
}

class Person implements Comparable<Person> {
    String name;
    int age;

    Person(String name, int age) {
        this.name = name;
        this.age = age;
    }

    @Override
    public int compareTo(Person other) {
        return age - other.age;
    }
}
```

Output:

```text
Amy Zed Bob
```

Notes:
- line 9, hit 1, event Op: "To sort Persons, sort asks two of them at a time: compareTo."
- line 26, hit 1, event Call: "this is one Person and other the next. age - other.age is negative when this is younger."
- line 11, hit last, event Print: "Youngest first. Zed and Bob tie at 30 and keep the order they had."

Watch 3 · `w3` · One change: a Comparator gives another order (41 steps). Viz: indexedBoxes(ps), stackFrames.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Person> ps = new ArrayList<>();
        ps.add(new Person("Zed", 30));
        ps.add(new Person("Amy", 25));
        ps.add(new Person("Bob", 30));
        Collections.sort(ps, new ByName());
        for (Person p : ps) {
            System.out.print(p.name + " ");
        }
    }
}

class Person implements Comparable<Person> {
    String name;
    int age;

    Person(String name, int age) {
        this.name = name;
        this.age = age;
    }

    @Override
    public int compareTo(Person other) {
        return age - other.age;
    }
}

class ByName implements Comparator<Person> {
    @Override
    public int compare(Person a, Person b) {
        return a.name.compareTo(b.name);
    }
}
```

Output:

```text
Amy Bob Zed
```

Notes:
- line 9, hit 1, event New: "A ByName object holds a way to compare: compare(a, b) on the names."
- line 33, hit 1, event Call: "sort asks the Comparator now, not compareTo."
- line 11, hit last, event Print: "A to Z by name. Person did not change; the sort was given another order."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`; 25 steps. Viz: stackFrames. Practises: `compareTo` gives `this` minus the other: negative when this comes first, 0 for a tie.

```java
public class Main {
    public static void main(String[] args) {
        Box a = new Box(2);
        Box b = new Box(5);
        int x = a.compareTo(b);
        int y = b.compareTo(a);
        System.out.println(x + " " + y + " " + a.compareTo(new Box(2)));
    }
}

class Box implements Comparable<Box> {
    int w;

    Box(int w) {
        this.w = w;
    }

    @Override
    public int compareTo(Box other) {
        return w - other.w;
    }
}
```

Answer: `-3 3 0`.

Wrong answer 1: `3 -3 0`. Why: "a.compareTo(b) is a's w minus b's: 2 - 5 = -3. Negative: a comes first." Replay line 20, hit 1, event Return.

Wrong answer 2: `-1 1 0`. Why: "compareTo gives back w - other.w itself, not just -1 or 1: 2 - 5 is -3." Replay line 20, hit 1, event Return.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 16 steps. Viz: indexedBoxes(w), stackFrames. Practises: a Comparator class passed to sort; ties keep the order they had.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> w = new ArrayList<>(List.of("cc", "d", "bb", "a"));
        Collections.sort(w, new ByLen());
        System.out.println(w);
    }
}

class ByLen implements Comparator<String> {
    @Override
    public int compare(String x, String y) {
        return x.length() - y.length();
    }
}
```

Answer: `[d, a, cc, bb]`.

Wrong answer 1: `[a, d, bb, cc]`. Why: "ByLen compares only lengths. d and a tie, so they keep their order: d first." Replay line 7, hit 1.

Wrong answer 2: `[cc, bb, d, a]`. Why: "x.length() - y.length() is negative when x is shorter: the shortest come first." Replay line 6, hit 1, event Op.

**Trace table**

`t1` · "One row each time line 10 runs. Write i, r and first right after it runs." Rows: each time line 10 runs (`line`) (3 rows, 31 steps). Columns: `i`, `r`, `first`. Given: the first row. Viz: indexedBoxes(a; i), stackFrames, iterationTable(line 7: i, r, first).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        String[] a = {"ox", "ant", "bee", "y"};
        ByLen c = new ByLen();
        for (int i = 0; i < a.length - 1; i++) {
            int r = c.compare(a[i], a[i + 1]);
            boolean first = r < 0;
            System.out.println(i + " " + r + " " + first);
        }
    }
}

class ByLen implements Comparator<String> {
    @Override
    public int compare(String x, String y) {
        if (x.length() != y.length()) {
            return x.length() - y.length();
        }
        return x.compareTo(y);
    }
}
```

| i | r | first |
|---|---|---|
| `0` | `-1` | `true` |
| `1` | `-1` | `true` |
| `2` | `2` | `false` |

Column why: `i`: "i is the box compared with the next box." `r`: "Different lengths: the length difference. The same length: compareTo on the words." `first`: "first is true when a[i] comes before a[i + 1]."

**Planted bug (Fix)**

Story: "Tasks should sort with the smallest number first: a task numbered 1 before one numbered 3." Viz: indexedBoxes(t), stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Task implements Comparable<Task> {
    String name;
    int n;

    Task(String name, int n) {
        this.name = name;
        this.n = n;
    }

    @Override
    public int compareTo(Task other) {
        return other.n - n;
    }
}
```

Fixed: line 14 (`return other.n - n;`) becomes `return n - other.n;`.

The fixed code:

```java
import java.util.*;

class Task implements Comparable<Task> {
    String name;
    int n;

    Task(String name, int n) {
        this.name = name;
        this.n = n;
    }

    @Override
    public int compareTo(Task other) {
        return n - other.n;
    }
}
```

bugWhy: "other.n - n is negative when this number is larger, so the largest came first. this minus other puts the smallest first."

Tests:
Fix test 1: `sort tasks mop 3, dust 1, cook 2`. Driver:

```java
List<Task> t = new ArrayList<>();
t.add(new Task("mop", 3));
t.add(new Task("dust", 1));
t.add(new Task("cook", 2));
Collections.sort(t);
for (Task x : t) {
    System.out.print(x.name + " ");
}
System.out.println();
```

Expected: `dust cook mop`.
The planted bug prints `mop cook dust`.

Fix test 2: `sort tasks a 1, b 2` [edge: already in order]. Driver:

```java
List<Task> t = new ArrayList<>();
t.add(new Task("a", 1));
t.add(new Task("b", 2));
Collections.sort(t);
for (Task x : t) {
    System.out.print(x.name + " ");
}
System.out.println();
```

Expected: `a b`.
The planted bug prints `b a`.

Fix test 3: `sort tasks x 5, y 5` [edge: a tie]. Driver:

```java
List<Task> t = new ArrayList<>();
t.add(new Task("x", 5));
t.add(new Task("y", 5));
Collections.sort(t);
for (Task x : t) {
    System.out.print(x.name + " ");
}
System.out.println();
```

Expected: `x y`.
The planted bug passes this test.

**From scratch** (`types`). Viz: indexedBoxes(t), stackFrames.

Prompt (one line each, at most 50 characters):

```text
Write a class named Team, made from a name and
its points. Teams sort with the most points
first, and on the same points by name, A to Z.
Make Team Comparable.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `sort Owls 3, Bees 7, Ants 3` [example]. Driver:

```java
List<Team> t = new ArrayList<>();
t.add(new Team("Owls", 3));
t.add(new Team("Bees", 7));
t.add(new Team("Ants", 3));
Collections.sort(t);
for (Team x : t) {
    System.out.print(x.name + " ");
}
System.out.println();
```

Expected: `Bees Ants Owls`.

Test 2: `sort Cats 1, Ants 1, Bees 1` [edge: every team ties]. Driver:

```java
List<Team> t = new ArrayList<>();
t.add(new Team("Cats", 1));
t.add(new Team("Ants", 1));
t.add(new Team("Bees", 1));
Collections.sort(t);
for (Team x : t) {
    System.out.print(x.name + " ");
}
System.out.println();
```

Expected: `Ants Bees Cats`.

Test 3: `sort Solo 4` [edge: one team]. Driver:

```java
List<Team> t = new ArrayList<>();
t.add(new Team("Solo", 4));
Collections.sort(t);
for (Team x : t) {
    System.out.print(x.name + " ");
}
System.out.println();
```

Expected: `Solo`.

Test 4: `Team A 5 compared with Team B 2` [edge: more points comes first]. Driver:

```java
System.out.println(new Team("A", 5).compareTo(new Team("B", 2)) < 0);
```

Expected: `true`.

Test 5: `sort Yaks 0, Elk 9, Emu 9, Ox 4`. Driver:

```java
List<Team> t = new ArrayList<>();
t.add(new Team("Yaks", 0));
t.add(new Team("Elk", 9));
t.add(new Team("Emu", 9));
t.add(new Team("Ox", 4));
Collections.sort(t);
for (Team x : t) {
    System.out.print(x.name + " ");
}
System.out.println();
```

Expected: `Elk Emu Ox Yaks`.

Test 6: `sort Ann 2, Bo 6`. Driver:

```java
List<Team> t = new ArrayList<>();
t.add(new Team("Ann", 2));
t.add(new Team("Bo", 6));
Collections.sort(t);
for (Team x : t) {
    System.out.print(x.name + " ");
}
System.out.println();
```

Expected: `Bo Ann`.

Reference solution (the largest run is 60 steps):

```java
import java.util.*;

class Team implements Comparable<Team> {
    String name;
    int points;

    Team(String name, int points) {
        this.name = name;
        this.points = points;
    }

    @Override
    public int compareTo(Team other) {
        if (points != other.points) {
            return other.points - points;
        }
        return name.compareTo(other.name);
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `fewest-first`: line 15: `return other.points - points;` → `return points - other.points;`. Fails tests 1, 4, 5, 6. Why: "The fewest points came first. other.points - points is negative when this team has more: it comes first."
- `names-backwards`: line 17: `return name.compareTo(other.name);` → `return other.name.compareTo(name);`. Fails tests 1, 2, 5. Why: "Teams on the same points went Z to A. name.compareTo(other.name) puts A first."
- `no-tie`: line 17: `return name.compareTo(other.name);` → `return 0;`. Fails tests 1, 2. Why: "On a tie, the teams kept the order they came in. Compare the names to break the tie."

Hint 1: "If the points differ, give back the other's points minus this team's: more points then comes first. If they are the same, compare the names."

Hint 2 (the worked example): "Owls 3, Bees 7, Ants 3: Bees against Owls, 3 minus 7 is negative 4, so Bees comes first. Ants against Owls have 3 each, so compare the names: Ants comes before Owls. The order is Bees, Ants, Owls."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `implements Comparable<Team>` and `compareTo(Team other)` | w2, p1, the Fix |
| negative means this comes first: `this - other` smallest first, `other - this` largest first | w2, p1, the Fix (the planted bug sorts largest first) |
| break a tie: compare a second field when the first is equal | the Trace (`ByLen` compares the words when the lengths are equal) |
| `compareTo` on names puts them A to Z | w1, the Trace |
| a sort keeps tied objects in the order they had | w2, p2 |

---

### Day 131 · `java-s09-l11` · Ordered maps and sets

- **Concept.** A `HashMap` or `HashSet` gives its keys in bucket order, which looks random. Two others keep an order: a `TreeMap` or `TreeSet` keeps its keys sorted, smallest first (text A to Z, capitals first), and has `firstKey()` and `lastKey()`; a `LinkedHashMap` or `LinkedHashSet` keeps the order in which keys first came, and putting a key again changes its value but not its place. The choice: a hash map when order does not matter, a tree map for sorted keys, a linked one for arrival order. All three have the same `put`, `get` and `getOrDefault`.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Collections.** New: `TreeMap`, `firstKey`, `lastKey`, `TreeSet`, `LinkedHashMap`, `LinkedHashSet`, choosing a collection by the order it gives. Known: `HashMap` and its bucket order (Days 125 to 127), `getOrDefault` and the counting line (Day 129), `compareTo` on text (Day 130).
- **Warm-up.** `java-s09-l05` item `p1` (Day 125: `put` on a key that is there replaces its value; one pair per key).

**Watch**

Watch 1 · `w1` · A HashMap gives its keys in bucket order (7 steps). Viz: hashBuckets(m).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<Integer, String> m = new HashMap<>();
        m.put(13, "c");
        m.put(20, "a");
        m.put(5, "b");
        System.out.println(m);
    }
}
```

Output:

```text
{20=a, 5=b, 13=c}
```

Notes:
- line 7, hit 1, event Op: "20 % 16 is 4, a lower bucket than 13's."
- line 9, hit 1: "Bucket order: 20 (bucket 4), 5, 13. Neither sorted nor the order of the puts."

Watch 2 · `w2` · One change: a TreeMap keeps its keys sorted (8 steps). Viz: none (the variables panel; see "Interpreter features", point 9).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        TreeMap<Integer, String> m = new TreeMap<>();
        m.put(13, "c");
        m.put(20, "a");
        m.put(5, "b");
        System.out.println(m);
        System.out.println(m.firstKey() + " " + m.lastKey());
    }
}
```

Output:

```text
{5=b, 13=c, 20=a}
5 20
```

Notes:
- line 8, hit 1, event Op: "A TreeMap puts each new key in its sorted place: 5 goes before 13."
- line 9, hit 1: "Smallest key first, whatever order the puts came in."
- line 10, hit 1: "firstKey is the smallest key and lastKey the largest."

Watch 3 · `w3` · Arrival order, and a sorted set (13 steps). Viz: none (the variables panel; see "Interpreter features", point 9).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put("pear", 3);
        m.put("fig", 1);
        m.put("pear", 5);
        System.out.println(m);
        Set<String> s = new TreeSet<>();
        s.add("pear");
        s.add("fig");
        s.add("kiwi");
        s.add("fig");
        System.out.println(s);
    }
}
```

Output:

```text
{pear=5, fig=1}
[fig, kiwi, pear]
```

Notes:
- line 8, hit 1, event Op: "pear is a key already: its value becomes 5, and it keeps its place, first."
- line 9, hit 1: "A LinkedHashMap gives its keys in the order they first came."
- line 15, hit 1: "A TreeSet keeps one of each, sorted A to Z."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 8 steps. Viz: none (the variables panel; see "Interpreter features", point 9). Practises: a TreeMap's keys are sorted A to Z with capitals first; a key put again is still one key.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        TreeMap<String, Integer> m = new TreeMap<>();
        m.put("emu", 2);
        m.put("Cat", 4);
        m.put("bee", 6);
        m.put("emu", 1);
        System.out.println(m.firstKey() + " " + m.lastKey() + " " + m.size());
    }
}
```

Answer: `Cat emu 3`.

Wrong answer 1: `bee emu 3`. Why: "Every capital comes before every small letter, so Cat is the first key." Replay line 10, hit 1.

Wrong answer 2: `Cat emu 4`. Why: "emu is a key already: the fourth put changes its value. There are 3 keys." Replay line 9, hit 1, event Op.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 7 steps. Viz: none (the variables panel; see "Interpreter features", point 9). Practises: adding to the value of a key: `put(k, get(k) + 5)`; a LinkedHashMap keeps a key's first place.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put("b", 1);
        m.put("a", 2);
        m.put("b", m.get("b") + 5);
        System.out.println(m);
    }
}
```

Answer: `{b=6, a=2}`.

Wrong answer 1: `{a=2, b=6}`. Why: "A LinkedHashMap is not sorted, and b keeps its place when its value changes: b first." Replay line 8, hit 1, event Op.

Wrong answer 2: `{b=5, a=2}`. Why: "m.get("b") is 1, so the new value is 1 + 5 = 6." Replay line 8, hit 1, event Op.

**Trace table**

`t1` · "One row each time line 9 runs. Write k, lo and hi right after it runs." Rows: each time line 9 runs (`line`) (4 rows, 25 steps). Columns: `k`, `lo`, `hi`. Given: the first row. Viz: iterationTable(line 6: k, lo, hi).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        TreeMap<Integer, String> m = new TreeMap<>();
        for (int k : List.of(40, 15, 70, 5)) {
            m.put(k, "x");
            int lo = m.firstKey();
            int hi = m.lastKey();
        }
        System.out.println(m.keySet());
    }
}
```

| k | lo | hi |
|---|---|---|
| `40` | `40` | `40` |
| `15` | `15` | `40` |
| `70` | `15` | `70` |
| `5` | `5` | `70` |

Column why: `k`: "k is the key put in this round." `lo`: "firstKey is the smallest key so far." `hi`: "lastKey is the largest key so far."

**Planted bug (Fix)**

Story: "Guests.once(names) should keep each name once, in the order it first came: [Tom, Ann, Tom, Bo] gives [Tom, Ann, Bo]." Viz: stackFrames, hashBuckets(s).

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Guests {
    static Set<String> once(List<String> names) {
        Set<String> s = new HashSet<>();
        for (String n : names) {
            s.add(n);
        }
        return s;
    }
}
```

Fixed: line 5 (`Set<String> s = new HashSet<>();`) becomes `Set<String> s = new LinkedHashSet<>();`.

The fixed code:

```java
import java.util.*;

class Guests {
    static Set<String> once(List<String> names) {
        Set<String> s = new LinkedHashSet<>();
        for (String n : names) {
            s.add(n);
        }
        return s;
    }
}
```

bugWhy: "A HashSet keeps one of each but gives them in bucket order. A LinkedHashSet keeps the order in which each first came."

Tests:
Fix test 1: `Guests.once([Tom, Ann, Tom, Bo])`. Driver:

```java
System.out.println(Guests.once(List.of("Tom", "Ann", "Tom", "Bo")));
```

Expected: `[Tom, Ann, Bo]`.
The planted bug prints `[Ann, Tom, Bo]`.

Fix test 2: `Guests.once([Cy])` [edge: one name]. Driver:

```java
System.out.println(Guests.once(List.of("Cy")));
```

Expected: `[Cy]`.
The planted bug passes this test.

Fix test 3: `Guests.once([Zoe, Al, Zoe])`. Driver:

```java
System.out.println(Guests.once(List.of("Zoe", "Al", "Zoe")));
```

Expected: `[Zoe, Al]`.
The planted bug passes this test.

**From scratch** (`types`). Viz: stackFrames, indexedBoxes(who, pts; i).

Prompt (one line each, at most 50 characters):

```text
Write a class named Scores with a method named
totals. It is given a list of names and a list
of their points, box by box. It gives back a map
from each name to its total, names A to Z.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Scores.totals([Bo, Al, Bo], [3, 5, 4])` [example]. Driver:

```java
System.out.println(Scores.totals(List.of("Bo", "Al", "Bo"), List.of(3, 5, 4)));
```

Expected: `{Al=5, Bo=7}`.

Test 2: `Scores.totals([], [])` [edge: no names]. Driver:

```java
System.out.println(Scores.totals(List.of(), List.of()));
```

Expected: `{}`.

Test 3: `Scores.totals([Cy], [9])` [edge: one name]. Driver:

```java
System.out.println(Scores.totals(List.of("Cy"), List.of(9)));
```

Expected: `{Cy=9}`.

Test 4: `Scores.totals([Zed, Amy, Max], [1, 2, 3])` [edge: each name once]. Driver:

```java
System.out.println(Scores.totals(List.of("Zed", "Amy", "Max"), List.of(1, 2, 3)));
```

Expected: `{Amy=2, Max=3, Zed=1}`.

Test 5: `Scores.totals([Al, Al, Al], [2, 0, 5])` [edge: one name three times]. Driver:

```java
System.out.println(Scores.totals(List.of("Al", "Al", "Al"), List.of(2, 0, 5)));
```

Expected: `{Al=7}`.

Test 6: `Scores.totals([Ed, Di, Ed], [0, 4, 6])`. Driver:

```java
System.out.println(Scores.totals(List.of("Ed", "Di", "Ed"), List.of(0, 4, 6)));
```

Expected: `{Di=4, Ed=6}`.

Reference solution (the largest run is 20 steps):

```java
import java.util.*;

class Scores {
    static Map<String, Integer> totals(List<String> who, List<Integer> pts) {
        Map<String, Integer> m = new TreeMap<>();
        for (int i = 0; i < who.size(); i++) {
            String w = who.get(i);
            m.put(w, m.getOrDefault(w, 0) + pts.get(i));
        }
        return m;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `hash-map`: line 5: `new TreeMap<>()` → `new HashMap<>()`. Fails test 4. Why: "A HashMap gives its names in bucket order, not A to Z. A TreeMap keeps them sorted."
- `linked`: line 5: `new TreeMap<>()` → `new LinkedHashMap<>()`. Fails tests 1, 4, 6. Why: "A LinkedHashMap gives the names in the order they came. A TreeMap keeps them A to Z."
- `put-replaces`: line 8: `m.getOrDefault(w, 0) + pts.get(i)` → `pts.get(i)`. Fails tests 1, 5. Why: "Each name kept only its last points. Add the new points to the total so far."
- `counts`: line 8: `pts.get(i)` → `1`. Fails tests 1, 3, 4, 5, 6. Why: "That counts how many times each name came. Add the points of box i instead."

Hint 1: "Use a map that keeps its keys A to Z. Walk the boxes: for box i, add the points of box i to the total so far of the name in box i (0 for a name not met yet)."

Hint 2 (the worked example): "Bo 3, Al 5, Bo 4: Bo is new, so its total is 0 plus 3, 3. Al is new: 5. Bo again: 3 plus 4 is 7. The map gives Al first, then Bo: Al 5, Bo 7."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a `TreeMap` keeps its keys sorted, A to Z | w2, p1, the Trace |
| choosing the map by the order it must give: tree, hash or linked | w1, w2, w3, the Fix |
| add to a key's value: `put(k, getOrDefault(k, 0) + x)` | p2 (`put("b", get("b") + 5)`); the counting line (Day 129) |
| two lists read box by box with one `i` | plain use: `get(i)` (Day 121) |
| a method that gives back a map | plain use: Day 129's Fix (`Tally.count`) |

---

### Day 132 · `java-s09-l12` · Stage 9 finale: two numbers that add up

- **Concept.** Do two values of an array add up to a target? Trying every pair takes two loops: for 1,000 values, about 500,000 pairs. One pass is enough: for each value x, the partner it needs is `target - x`; if that partner was seen in an earlier box, the pair is found, and only then is x remembered. A set remembers the values seen; a map from each value to its box remembers where, and `putIfAbsent` keeps a value's first box. Checking before adding stops a value from pairing with itself.
- **Length.** About 30 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Collections.** New: the partner `target - x`, one pass with a set of the values seen, `putIfAbsent`, a map from a value to its box. Known: `HashSet`, `contains`, `add` (Day 124), `HashMap`, `containsKey`, `get` (Day 125), pairs with two loops (Day 31), `break` (Day 18), `file` mode with `int[]` inputs (Day 96).
- **Warm-up.** `java-s09-l09` item `p1` (Day 129: the counting line; `getOrDefault` for a missing key).

**Watch**

Watch 1 · `w1` · Every pair, with two loops (43 steps). Viz: indexedBoxes(a; i, j).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        int[] a = {3, 8, 5, 1};
        int target = 6;
        boolean found = false;
        for (int i = 0; i < a.length; i++) {
            for (int j = i + 1; j < a.length; j++) {
                if (a[i] + a[j] == target) {
                    found = true;
                }
            }
        }
        System.out.println(found);
    }
}
```

Output:

```text
true
```

Notes:
- line 10, hit 1, event Condition: "Every pair is tried: 3 and 8, then 3 and 5, and so on."
- line 11, hit 1, event Assign: "The last pair, 5 and 1, adds up to 6."
- line 15, hit 1: "6 pairs for 4 values. For 1,000 values, about 500,000."

Watch 2 · `w2` · One pass: has the partner been seen? (25 steps). Viz: indexedBoxes(a), hashBuckets(seen).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        int[] a = {3, 8, 5, 1};
        int target = 6;
        boolean found = false;
        Set<Integer> seen = new HashSet<>();
        for (int x : a) {
            if (seen.contains(target - x)) {
                found = true;
            }
            seen.add(x);
        }
        System.out.println(found);
    }
}
```

Output:

```text
true
```

Notes:
- line 10, hit 1, event Condition: "3 needs 6 - 3 = 3. Nothing is seen yet, so no partner."
- line 13, hit 1, event Op: "Only now is 3 added: a value cannot be its own partner."
- line 10, hit 4, event Condition: "1 needs 5, and 5 was seen. One pass, one look in the set per value."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 19 steps. Viz: indexedBoxes(a; i), hashBuckets(first). Practises: a map from a value to its box; `putIfAbsent` puts only a key that is not there, so it keeps the first box.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        int[] a = {7, 2, 7, 4};
        Map<Integer, Integer> first = new HashMap<>();
        for (int i = 0; i < a.length; i++) {
            first.putIfAbsent(a[i], i);
        }
        System.out.println(first.get(7) + " " + first.get(4));
    }
}
```

Answer: `0 3`.

Wrong answer 1: `2 3`. Why: "putIfAbsent does nothing when the key is there: 7 keeps box 0." Replay line 8, hit 3, event Op.

Wrong answer 2: `7 4`. Why: "The map is from each value to its box, so get(7) gives a box number." Replay line 10, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`; 24 steps. Viz: indexedBoxes(a), hashBuckets(seen). Practises: the partner `target - x` looked up before x is added; every pair is found when its second value comes.

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        int[] a = {3, 8, 7, 2};
        int target = 10;
        Set<Integer> seen = new HashSet<>();
        for (int x : a) {
            if (seen.contains(target - x)) {
                System.out.print((target - x) + "+" + x + " ");
            }
            seen.add(x);
        }
    }
}
```

Answer: `3+7 8+2`.

Wrong answer 1: `7+3 2+8`. Why: "A pair is printed when its second value comes: the partner, seen before, comes first." Replay line 10, hit 1, event Print.

Wrong answer 2: `3+7`. Why: "The walk goes on after the first pair: 2 needs 8, which was seen." Replay line 9, hit 4, event Condition.

**Trace table**

`t1` · "One row each time line 12 runs. Write x, need and hit right after it runs." Rows: each time line 12 runs (`line`) (4 rows, 30 steps). Columns: `x`, `need`, `hit`. Given: the first row. Viz: hashBuckets(seen), iterationTable(line 8: x, need, hit).

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        int[] a = {4, 9, 1, 6};
        int target = 10;
        Set<Integer> seen = new HashSet<>();
        for (int x : a) {
            int need = target - x;
            boolean hit = seen.contains(need);
            seen.add(x);
            System.out.println(x + " " + need + " " + hit);
        }
    }
}
```

| x | need | hit |
|---|---|---|
| `4` | `6` | `false` |
| `9` | `1` | `false` |
| `1` | `9` | `true` |
| `6` | `4` | `true` |

Column why: `x`: "x is the value of this round." `need`: "need is the partner x needs: 10 - x." `hit`: "hit is true when need was seen in an earlier round."

**Planted bug (Fix)**

Story: "Pairs.has(a, target) answers whether two different boxes of a add up to target: [5] with 10 is false, as 5 is in one box only." Viz: stackFrames, hashBuckets(seen).

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
import java.util.*;

class Pairs {
    static boolean has(int[] a, int target) {
        Set<Integer> seen = new HashSet<>();
        for (int x : a) {
            seen.add(x);
            if (seen.contains(target - x)) {
                return true;
            }
        }
        return false;
    }
}
```

Fixed: line 7 (`seen.add(x);`) moves after the `if`: it is taken out above the `if` and put back after its closing brace, so two lines differ.

The fixed code:

```java
import java.util.*;

class Pairs {
    static boolean has(int[] a, int target) {
        Set<Integer> seen = new HashSet<>();
        for (int x : a) {
            if (seen.contains(target - x)) {
                return true;
            }
            seen.add(x);
        }
        return false;
    }
}
```

bugWhy: "x was added before its partner was looked for, so 5 found itself as the partner of 5. Look first, then add."

Tests:
Fix test 1: `Pairs.has([5], 10)` [edge: one value, half of target]. Driver:

```java
System.out.println(Pairs.has(new int[] {5}, 10));
```

Expected: `false`.
The planted bug prints `true`.

Fix test 2: `Pairs.has([3, 7], 10)`. Driver:

```java
System.out.println(Pairs.has(new int[] {3, 7}, 10));
```

Expected: `true`.
The planted bug passes this test.

Fix test 3: `Pairs.has([5, 1], 10)`. Driver:

```java
System.out.println(Pairs.has(new int[] {5, 1}, 10));
```

Expected: `false`.
The planted bug prints `true`.

Fix test 4: `Pairs.has([5, 5], 10)` [edge: two boxes with the same value]. Driver:

```java
System.out.println(Pairs.has(new int[] {5, 5}, 10));
```

Expected: `true`.
The planted bug passes this test.

**From scratch** (`file`, inputs `int[] a`, `int target`). Viz: indexedBoxes(a; j), hashBuckets(first).

Prompt (one line each, at most 50 characters):

```text
a holds whole numbers. Find boxes i and j, i < j,
whose values add up to target: the smallest j,
then the smallest i. Print i and j, or none.
Use a map from each value to its first box.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `a = new int[] {2, 7, 11, 15}`, `target = 9` [example] → `0 1`

Test 2: `a = new int[] {1, 2}`, `target = 5` [edge: no pair] → `none`

Test 3: `a = new int[] {4, 1}`, `target = 8` [edge: 4 would need itself] → `none`

Test 4: `a = new int[] {4, 4}`, `target = 8` [edge: two boxes, the same value] → `0 1`

Test 5: `a = new int[] {1, 1, 3}`, `target = 4` → `0 2`

Test 6: `a = new int[] {3, 5, 2, 5}`, `target = 10` → `1 3`

Test 7: `a = new int[] {}`, `target = 0` [edge: an empty array] → `none`

Test 8: `a = new int[] {5, 5, 5}`, `target = 10` → `0 1`

Reference solution (the largest run is 28 steps):

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        int[] a = {2, 7, 11, 15};
        int target = 9;
        Map<Integer, Integer> first = new HashMap<>();
        String answer = "none";
        for (int j = 0; j < a.length; j++) {
            int need = target - a[j];
            if (first.containsKey(need)) {
                answer = first.get(need) + " " + j;
                break;
            }
            first.putIfAbsent(a[j], j);
        }
        System.out.println(answer);
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `put-not-first`: line 15: `first.putIfAbsent(a[j], j);` → `first.put(a[j], j);`. Fails test 5. Why: "put moved a value to its latest box, so i was not the smallest. putIfAbsent keeps the first box."
- `no-break`: line 13: `break;` removed. Fails test 8. Why: "Without break the walk went on, and a later pair replaced the first one found."
- `values-not-boxes`: line 12: `first.get(need) + " " + j` → `need + " " + a[j]`. Fails tests 1, 4, 5, 6, 8. Why: "That prints the two values. The answer is their boxes: the map gives the partner's box, and j is this one."
- `starts-at-1`: line 9: `int j = 0` → `int j = 1`. Fails tests 1, 4, 5, 8. Why: "Box 0 was never put in the map, so a pair that uses it was missed. Start at box 0."

Hint 1: "Walk j from box 0. The partner of a[j] is target minus a[j]: if the map holds it, print the map's box for it and j, and stop. If not, remember a[j] with its box, unless it is in the map already."

Hint 2 (the worked example): "2, 7, 11, 15 with target 9: box 0 holds 2, which needs 7. The map is empty, so remember 2 at box 0. Box 1 holds 7, which needs 2: the map has 2 at box 0. Print 0 1."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| the partner of a value is `target - x` | w2, p2, the Trace, the Fix |
| look for the partner first, then remember the value | w2, p2, the Trace, the Fix |
| a map from a value to its box; `putIfAbsent` keeps the first box | p1 |
| `containsKey`, then `get` for the partner's box | plain use (Day 125) |
| stop at the first pair found with `break`; `none` until one is found | w1 (a flag); plain use: `break` (Day 18) |

---

## Stage 9 Writes

These are added to the table of Writes used in `CURRICULUM.md`.

| Days | Writes used |
|---|---|
| 121 to 125 | x moved to box 0 of a list, if the list holds it; the multiples of k taken out of a list with an Iterator and given back in a new list; whether the brackets `( ) [ ]` of a text are each closed by their own kind in order, with a stack; how many different values of a list come more than once; a list of words translated by a map, a word that is not a key kept |
| 126 to 129 | the keys printed bucket by bucket for n buckets (`k % n`), as a HashSet would; how many keys the fullest of n buckets holds; a Seat key class (a row letter and a number) with `equals` and `hashCode`; the most common word of a list, the first met on a tie |
| 130 to 132 | Teams sorted by points, most first, then by name (`Comparable`); the total points of each name, names A to Z (`TreeMap`); the boxes `i j` of the first pair of an array that adds up to a target, by one pass with a map, or `none` (`file`) |

## Where this differs from the day list in `CURRICULUM.md`

The titles and ideas of the day list are kept. The Writes avoid every Write of Stages 1 to 8, the plain program of each lesson's own Watch, Predict, Trace and Fix, and the problems later stages plan:

- **Day 121** (a list that grows; `remove(int)` against `remove(Object)`): x moved to box 0. It needs both halves of the idea: removing a value, not a box, and adding at a box. Removing a value is the Fix itself, so the Write adds the move.
- **Day 122** (Iterator, ConcurrentModificationException): the multiples of k taken out and given back. Removing with an Iterator is Watch 2, `p1` and the Trace; the Write adds a second list that collects what was removed.
- **Day 123** (first in first out, last in first out): brackets of two kinds. The Fix is the same loop with one kind, `(` and `)`; the Write adds the second kind and the check that the top is of the closer's kind, which `p3` practises.
- **Day 124** (one of each): how many values come more than once. "How many different values" is the Fix, and counting each repeat is `p1`; the Write keeps the repeats in a second set, so a value that comes three times counts once.
- **Day 125** (keys to values, `getOrDefault`, walking entries): words translated by a map. Walking the entries is Watch 3 and the Trace; the Write needs only `getOrDefault`, with the word itself as the default.
- **Day 126** (`hashCode`, index, bucket): the keys printed bucket by bucket. The bucket of a key is every program of the lesson; the Write is the order a `HashSet` prints in, which Watch 1 and 2 show and `p2` practises as a loop over the buckets.
- **Day 127** (chains, load factor, resize): the fullest bucket's count. Chains are the Watches and the Predicts; growth is Watch 3 and the Fix (`Grow.buckets`). The Write does not resize: a table that grows is the JDK's job, and counting the longest chain is what tells whether it should.
- **Day 128** (a key class that breaks the map, then fixed): a Seat with `equals` and `hashCode`. The broken key is Watch 1 and 2 and the Fix; the Write is the fixed class. Day 113's Fix was a Card with `equals` on a rank and a suit, so this Write is a Seat, not a Card.
- **Day 129** (frequencies, most common, first unique): the most common word, the first on a tie. Frequencies are Watch 1 and 2, `p1`, the Trace and the Fix; the first unique letter is Watch 3, as it was Day 105's `p2` with an array. Day 102 counted letters with an array and Day 105's Write found the first letter met again; this Write needs a map, as a word has no box number.
- **Day 130** (telling a sort how to order objects): Teams by points, then by name. A `Comparator` class is Watch 3, `p2` and the Trace; the Write is `Comparable`, with the tie broken as the Trace breaks it. Day 110's Write chose the winner of two Players; this one orders many Teams. Day 141 plans `comparing` and `thenComparing`, which build such an order from lambdas: P11 should not take "most points first, then by name" as its Write.
- **Day 131** (TreeMap, LinkedHashMap, choosing a collection): the total points of each name, A to Z. The orders are the Watches, `p1` and the Trace; choosing is the Fix (`LinkedHashSet` for arrival order). Day 145 plans `groupingBy`, which makes such totals with a stream: P11 should not take a total per name as its Write.
- **Day 132** (one pass with a map, `file` mode): kept as the day list names it. Day 30's Write found the first pair with a product with two loops, and Day 90's lessons found a pair with a given sum in a sorted array with two pointers. This Write takes an array in any order, prints the boxes, and finds them in one pass; two loops are Watch 1, the set is Watch 2, `p2`, the Trace and the Fix, and the map with `putIfAbsent` is `p1`.

One rule of `LESSON_FORMAT.md` is stretched, as in `stage-08.md`:

- **Item 7, "solved in about 5 to 10 lines".** Day 123's method has 25 lines and Day 128's class 25. The lines that solve the problem are about 14 and 6; the others are what any method or class needs (the import, headers, braces, fields, a constructor). Each has a Fix of the same shape, so the learner starts from code seen and corrected in the same lesson.
