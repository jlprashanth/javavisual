# Stage 8: OOP (Days 107 to 120)

The full specification of the 14 Stage 8 lessons, written by P8 (2026-12-11) for the lesson milestones M40, M41 and M42, which build on M37 (level J8a), M38 (level J8b) and M39 (the heap graph and `types` mode). It follows "P milestones: the rules" in `MILESTONES.md` and has the form of `docs/curriculum/stage-07.md`: every program, note, answer and text is given in full, so that a lesson file can be written from its entry without new decisions.

**Written ahead of the interpreter.** By the user's decision (2026-12-10), the P milestones run ahead of their stages' build milestones. The interpreter at commit `cab2a2d` implements levels J1 to J4. It can run no method other than `main` (J5, M24), no array (J6, M30), no String method of J7 (M34) and no class but `Main` (J8a and J8b, M37 and M38), and `types` mode does not exist yet (M39). So P8 could not check these lessons on it. Every expected output here was produced and checked with the JDK only. The comparison with the interpreter, the lesson validator and `QualityBarTest` on real lesson files come in the build milestones: M37 and M38 run the catalog's J8a and J8b cases, and M40 to M42 write these lessons as files and run every check on them. A difference found there is a mismatch to be fixed under their rules, and listed in `PROGRESS.md`.

## How the entries were made and checked

Every program in this file was compiled and run with the JDK (OpenJDK 21.0.13.1, Temurin): every Watch, Predict and Trace program, the Fix's code and fixed code with each Fix test, and the Write's reference solution and every mutant with each Write test. That is 538 runs: 84 Watch, Predict and Trace programs, 84 Fix runs, 77 reference runs and 293 mutant runs. `types`-mode programs were assembled as `INTERPRETER_SPEC.md` section 10.1 does: the classes, a blank line, `public class Main {`, `main` with the test's driver lines. Day 120's Write is in `file` mode: each test replaces the initializers of `kinds` and `hours` (`inputOverrides`). Every output in this file is the JDK's, and so is every exception type.

**Step counts without the interpreter.** Step counts and step references (note positions, replays, trace rows) need a trace, and no J8 trace exists yet. As in P5 to P7, they were counted by a second run of every program with a counter added at each place where `INTERPRETER_SPEC.md` section 4 puts a step:

- `Start` (step 0) and `End`.
- One step per statement, after its effect.
- One `Condition` per check of an `if`, `while` or `for`.
- One step each for a `for` loop's init and its update.
- A `Call` step on the method's or constructor's declaration line, a `Return` step on the `return` line or on the closing brace of a `void` method or a constructor, and no step for a statement that is only a call of the learner's own method or constructor (`a.add(5);`, `super(name);`, `this(name, 1);`).
- For `new` (rule 4.5): a `New` step, an `Assign` step on the line of each instance field that has a starting value (`int ml = 250;`), the constructor's `Call` to `Return`, then the statement's own step. A static field's starting value makes no step. A class that writes no constructor gets no `Call` and no `Return` (see "Interpreter features", point 1).
- `toString()` called by `println` or by `+` is a call like any other: `Call` and `Return` on `toString`'s lines.
- On a crash, a `Throw` step on the line that throws, then one `Unwind` per frame.

The counter puts the `New` step after the constructor's steps, not before them. The number of steps and the steps of each line are the same either way, and no reference in this file depends on that order: a `New` step is always named with `event New`.

The counter was first checked against the catalog. Of the 70 step checks (`steps`, `count` and `events`) of the J1a, J2, J1b, J5, J6, J7, J8a and J8b cases that it can run, 55 match, among them all 7 of J8a and J8b (TC-O01's 17 steps, its `New` and `Declare` counts and its constructor and field events, TC-O10's crash). Of the other 15, 14 use a style that no program here uses: a `++` or an assignment inside an expression (TC-A05, A06, A11, A17, D07) and `switch` (TC-B04, B05). The last is TC-C15, a step-limit test. A check run on every program of this file refuses those styles. The counted run printed exactly what the plain run printed in all 538 runs.

These counts follow the specification's rules; the interpreter has not produced them. M40 to M42 check every count and every step reference again on the interpreter's traces.

The script that ran the programs also checked the rules that `stage-07.md` lists:

- **Counts and lengths.**
  - 2 to 4 Watch segments, with 1 to 4 notes of at most 120 characters each, no two on the same step.
  - Segment titles of at most 60 characters, Predict prompts of at most 120.
  - Each `why` at most 160 characters; the Fix story and `bugWhy` at most 160.
  - Two hints of at most 240 characters.
  - At most 4 Write prompt lines of at most 50 characters each.
  - 4 to 8 Write tests, with one example and at least two edge tests whose labels have at most 40 characters; 3 to 6 mutants. 2 to 4 Fix tests.
- **Step references.** Every note, replay and trace row names a step that exists in that program's counted trace.
- **Step limits.**
  - Every Watch, Predict and Trace program stays within 200 steps. The largest is 56, Day 109's Trace.
  - Every reference run stays within 2000 steps. The largest is 153, Day 119's test 5 (a full Cart).
- **Endings.** Two Watches end with a crash, and say so (`ends`): Day 110's Watch 3 (`NullPointerException`) and Day 116's Watch 2 (`ClassCastException`). No Predict or Trace program crashes. Each wrong answer differs from the answer.
- **Trace tables.** Each table has 3 to 12 rows. Each column is a variable that exists at every row; the first row is given, and at least half the cells are blank.
- **The Fix.** The code and the fixed code differ in one or two lines, the code fails at least one Fix test, and the fixed code passes every one.
- **Mutants.** Each mutant:
  - changes at most two lines, with `find` occurring once on its line;
  - compiles with `javac`;
  - fails at least one test;
  - never reaches 20,000 steps and never crashes;
  - gives outputs different from every other mutant.
- **Item 7, as `QualityBarTest` checks it.** With numbers and input names blanked, the Write's solution is not the program of any Watch, Predict, Trace or Fix of its lesson, nor another Stage 8 Write. The problems themselves were compared by hand with the table of Writes in `CURRICULUM.md` and with the later stages' day lists (see "Where this differs").
- **Hint 2** has numbers and none of the code marks `; { } System == <= >= ++ -- += -= && || !=`.
- **V35.** No prompt line contains the header of a method of the solution.
- **One `warmupOk` item per lesson.**

Three rules were checked by hand, because no test reads them:

- **Item 11.** Every idea a Write needs is practised in a Predict, the Trace or the Fix of the same lesson before the Write, not in a Watch alone. Each entry ends with the table of these ideas and where each is practised. Every row was checked against the items of its lesson. "Plain use" marks an idea of an earlier lesson used as it was there.
- **No later Write.** No Write is a problem that a later stage plans as its own: a key class with `equals` and `hashCode` (Day 128), counting with a map (Day 129), `Comparable` (Day 130), exceptions of the learner's own (Days 137 and 138), and a report from a list of objects (Day 148).
- **No repeated Write.** No Write repeats a Write of Days 1 to 106 (the table in `CURRICULUM.md`).

**Not checked here.** These need the J8 interpreter, `types` mode or the lesson files:

- V10: the interpreter's own checker accepts every program. `javac` accepted them.
- V11 to V13: the interpreter's outcomes and its differential check against the JDK.
- V21: visualizer lines against the interpreter's loop lines.
- `LessonValidator` and `QualityBarTest` on the files.
- `noTwoLessonsOfTheCourseShareAWarmUpItem`. The warm-ups were checked by hand against `stage-05.md`, `stage-06.md` and `stage-07.md`.

## Rules for the whole stage

- **Mode.**
  - **Write:** `types` for Days 107 to 119; `file` for Day 120 (inputs `String kinds`, `int hours`).
  - **Fix:** `types` on every day.
- **Programs.**
  - Every Watch, Predict and Trace program is a whole file (`"frame": "file"`): `Main` first, the other classes below it, each class after a blank line.
  - `types`-mode code is the learner's classes alone; each test's driver is the body of `main` (`LESSON_FORMAT.md` section 9).
  - A class has to be written out to be used, so these programs are longer than Stage 7's. The 84 Watch, Predict and Trace programs have 13 to 39 lines, and the median is 24; the code pane scrolls to the current line. No code line is longer than 80 characters.
- **The ramp of the stage.**
  - Days 107 to 109 are what an object is: fields and `new`, methods that work on one object, constructors.
  - Days 110 to 112 are how objects are held and kept safe: references and `null`, `static` against instance, `private`.
  - Day 113 is what "the same" means for objects: `toString`, `==` against `equals`.
  - Days 114 to 116 are inheritance: `extends` and `super`, overriding and the object deciding, casts and `instanceof`.
  - Days 117 and 118 are promises of methods: abstract classes, interfaces.
  - Day 119 puts objects inside objects, and Day 120 puts a whole model together.
- **The ramp of the Writes** (the learner's weak spots are loops, methods and the blank page). Each Write adds one thing to what the learner types:
  - Day 107: one class with two fields and one `static` method that makes an object, with an `if` (16 lines).
  - Day 108: two methods without `static` that change fields, one of them a running best.
  - Day 109: two constructors, one running the other with `this(...)`, and a method that gives back text.
  - Day 110: a method given two objects that gives one of them back, with checks for `null`.
  - Day 111: a `static` count beside a `boolean` of each object, changed only when the object's state changes.
  - Day 112: a `private` field with a setter that checks a range.
  - Day 113: `toString` and `equals`, the first methods that override `Object`'s.
  - Day 114: a second class that `extends` the first and passes values on with `super(...)`.
  - Day 115: an override that builds on `super.pay()`.
  - Day 116: `instanceof` and a cast in one method.
  - Day 117: an abstract class and two subclasses of three lines each. Day 118: an interface and two classes that implement it.
  - Day 119: an array of objects with a count, and a loop over it (27 lines). Day 120: a whole program, in `file` mode (39 lines).
- **No signature in a prompt.** Every prompt names the classes and methods and says in words what they are given and what they give back. No prompt shows a parameter type or a return type. A method the driver calls on the class, not on an object, is written as the call: `Light.lit()`, `Player.winner`, `Shape.kind`.
- **Visualizers.**
  - `heapGraph` on every program: the objects, their fields and the arrows to them (`VISUALIZERS.md` section 11).
  - `stackFrames` wherever a method or a constructor of the learner's classes runs, and on every Fix and Write.
  - `iterationTable` where the rounds of a loop matter (Days 107, 110 and 120's Traces).
- **Predict input.**
  - Every answer is one line, so every item is `text`.
  - Each lesson has exactly one item with `warmupOk: true`.
- **Length.**
  - About 20 minutes: Day 107.
  - About 25 minutes: Days 108 to 112 and 114 to 119.
  - About 30 minutes: Days 113 and 120.
  - Every lesson has 2 Predict items; every lesson but Day 118 (4) and Day 120 (2) has 3 Watch segments.
- **Nothing beyond J8.** No `ArrayList` or map (Stage 9), no `throw` or `try` (Stage 10), no generics of the learner's own, no nested class, no `enum` or `record`, no pattern `instanceof`. No `hashCode` (Day 128 uses it with a map).
- **Nothing the interpreter words its own way.** No program prints an object whose class has no `toString`: the JDK prints `Dog@1b6d3586`, which no interpreter can match. The two crashes and the planted bugs that stop with `NullPointerException` or `ClassCastException` show only the exception's type (see "Interpreter features", point 4).

## Notation

The notation of `stage-07.md` is kept, with these changes for classes:

- **Line numbers of Watch, Predict and Trace programs** are the file's own: line 1 is `public class Main {`.
- **Fix and Write code** in `types` mode is the classes alone. The assembled program starts with them, so code line N is line N of the assembled program; the driver comes after them. Mutant line numbers count the solution's lines from 1, which are the same lines. Day 120's Write is in `file` mode: its lines are the file's.
- **"line L, hit H[, event E]"** is a step reference `{ "line": L, "hit": H }`, with `"event": "E"` when it is given. On a line with `new`, the steps are `New` (named with `event New`), then the statement's own step (`Declare` or `Assign`). On a method's or constructor's declaration line, hit H is the H-th time it is called.
- **Visualizers.** `heapGraph` is `{ "type": "heapGraph" }`, without `showStrings`: no lesson of this stage asks which String object a variable points to. `stackFrames` and `iterationTable(line L: x, y)` are as in `stage-07.md`.
- **Trace rows.** "Rows: each time line L runs" is `"rows": { "line": L }`.
- **Tests.** A `types` test is named by its `show` text, in backticks, and gives its `driver` lines, the body of `main`. A `file` test gives its inputs, as `kinds = "cbc", hours = 2`. Fix and Write tests are numbered in the order they go in the lesson file, and mutants list the tests they fail by these numbers.
- **Outputs.** Blocks show each line on its own line. Trailing spaces are not shown.

## Warm-ups

| Day | Warm-up item | Its idea |
|---|---|---|
| 107 | `java-s06-l04` `p1` | Day 86: two names for one array: a change through either name is seen through both |
| 108 | `java-s08-l01` `p1` | Day 107: each object has its own fields; a field never set keeps its starting value |
| 109 | `java-s05-l12` `p2` | Day 74: a parameter with the field's name hides the field |
| 110 | `java-s08-l02` `p1` | Day 108: a method changes the field of the object it is called on |
| 111 | `java-s08-l03` `p1` | Day 109: Java picks the constructor by the values given; `this(10)` passes a fixed value on |
| 112 | `java-s08-l04` `p2` | Day 110: a method that may be given `null` tests it first |
| 113 | `java-s07-l02` `p2` | Day 98: text joined at run time is a new object: `==` is false, `equals` is true |
| 114 | `java-s08-l05` `p1` | Day 111: one static field changed through every object |
| 115 | `java-s08-l08` `p1` | Day 114: with three levels, the top class's constructor runs first |
| 116 | `java-s08-l07` `p2` | Day 113: `==` asks for one object, `equals` compares the fields |
| 117 | `java-s08-l09` `p1` | Day 115: the object decides which version runs |
| 118 | `java-s08-l11` `p1` | Day 117: a parent's method calls an abstract method, and each object's own version runs |
| 119 | `java-s08-l12` `p1` | Day 118: an interface-type array; each object's own method runs |
| 120 | `java-s08-l13` `p1` | Day 119: `add` fills the box at `count`; the boxes past `count` are still `null` |

Eleven warm-ups are Stage 8 items, each marked `warmupOk: true` in its entry below. Three are earlier items that are not marked yet, and each is the item whose idea its day builds on:

- **Day 107: `java-s06-l04` `p1`.** `stage-06.md` marks Day 86's `p2`, which Day 89 uses. M31, when it writes Day 86, marks `p1` `warmupOk: true` too, as `LESSON_FORMAT.md` section 4 allows.
- **Day 109: `java-s05-l12` `p2`.** `stage-05.md` marks Day 74's `p1`, which Day 75 uses. M28, when it writes Day 74, marks `p2` too. It is a `choice` item, which a warm-up may be.
- **Day 113: `java-s07-l02` `p2`.** `stage-07.md` marks Day 98's `p1`, which Day 100 uses. M35, when it writes Day 98, marks `p2` too.

So Days 86, 74 and 98 each end with two marked items, an exception to the rule of one, as Days 83, 89 and 11 are in `stage-07.md`. `stage-05.md`, `stage-06.md` and `stage-07.md` are not changed by P8; this section and `PROGRESS.md` carry the changes. Of the Stage 8 items marked, Day 112's `p1`, Day 116's `p2` and Day 120's `p1` are left for later stages, as are the earlier items that `stage-07.md` leaves.

## Interpreter features

Levels J8a and J8b (`INTERPRETER_SPEC.md` section 6) cover what Stage 8 uses:

- J8a: several top-level classes in one file; instance and static fields with starting values; constructors, overloaded, with `this(...)`; instance and static methods; `this`; `null`; `private` (Day 112); `instanceof`; reference casts; arrays of objects, with `new Book[3]` as a field's starting value and `{new Pt(2, 1), t}` as a local's; overriding `toString` and `equals` with `Object` as the implicit parent (Day 113); `@Override`; `println` and `+` calling `toString()`; `NullPointerException` (Day 110's Watch 3, Day 119's Fix).
- J8b: `extends`; `super(...)`, explicit (every constructor a subclass writes here starts with it, and Day 114's `p1` writes `super();`) and implicit (a class that writes no constructor, such as Day 116's `Bird`); `super.method()` (Day 115); overriding with dynamic dispatch; field hiding (Day 114's Fix); `abstract` classes and methods; interfaces with abstract and `default` methods; `implements` with two interfaces (Day 118's Watch 4); upcasts, downcasts and `ClassCastException` (Day 116); `instanceof` on `null`, which is `false` (Day 116's Fix test 3 and Write test 4).

From J1 to J7 it also uses `int[]` and arrays of objects, `String` with `length` and `charAt` (Day 120), `char` comparison (`== 'c'`), `%`, `!`, `&&` and `||`, and static methods with parameters and return values.

Points that need the interpreter's milestones to confirm or decide. None is assumed by the entries below beyond what they say:

1. **A class without a constructor (M37).** Rule 4.5 lists the steps of `new` for a class whose constructor runs, but does not say what steps the constructor Java adds to a class that writes none, or the one Java adds to a subclass (`super()` with no values). This file counts a `New` step and the field `Assign` steps, and no `Call` or `Return`, because there is no line for them. Most `new` here is of such a class (Day 107's `Dog`, `Cup` and `Pt`, Day 108's `Counter`, the Animals and Shapes of Days 115 to 118). If M37 gives them a `Call` and a `Return`, each such `new` grows by 2 steps; no note, replay or row is put on such a step, so no reference moves, but the step counts in the headers change. M37 decides, and M40 to M42 take the interpreter's counts.
2. **The order of `New` and the constructor's steps (M37).** Rule 4.5 puts `New` first. The counter put it after the constructor's steps (see "How the entries were made"). Every reference to a `New` step names it with `event New`, and every hit counts the steps of one line, so the order does not change a reference.
3. **Field starting values in a subclass (M38).** J8b follows "Java's initialization order": a parent's fields get their starting values when the parent's constructor starts, after `super(...)` and before the parent's body, and a child's after `super(...)` returns. Day 114's Watch 1 (`int legs = 4;` in `Animal`) and Watch 3 (`int lives = 9;` in `Cat`) put a note on such a step by its line and hit only, so they hold in either order.
4. **The messages of `NullPointerException` and `ClassCastException` (V13).** The interpreter words its own messages for these (`INTERPRETER_SPEC.md` section 7, `MILESTONES.md` M37: "the narration names the variable that was null"), so V13 compares only the type. The JDK's messages are not given here, and no note or `why` quotes them. The programs that stop with one: Day 110's Watch 3, Day 116's Watch 2, Day 116's planted bug (Fix test 2), Day 119's planted bug (Fix tests 1 and 2).
5. **A method that implements an interface's method without `public` (M38, M39).** In `types` mode, a learner who writes `int price()` in a class that implements `Priced` (Day 118), or `String toString()` without `public` (Day 113), gets a `javac` error: "attempting to assign weaker access privileges; was public". `INTERPRETER_SPEC.md` section 8 has no diagnostic code for it. M38 decides how the interpreter explains it (a new code, or an existing one); until then the lessons say it in words: every implementing method in a Watch is `public`, Day 118's Watch 1 note says why, and Day 113's and Day 118's Hint 1 say "with public".
6. **A static field as a Trace column.** Day 111's Trace has the columns `n` (a constructor's parameter) and `seats` (a static field), at a row inside the constructor. A static field exists at every row. If M40 finds that the Trace's columns may only be variables of the current frame, `seats` is read through a local instead: the program gains one line, `int s = seats;`, and the row moves to it.
7. **`heapGraph` and `types` mode come in M39, before M40.** Every lesson here needs both. Unlike Stage 7 (`stage-07.md`, "Interpreter features", point 3), no lesson needs them earlier than the milestone order gives them.

All the visualizers named exist in `VISUALIZERS.md` (sections 4, 8 and 11). In code, `heapGraph` is built by M39; the others exist.

---

### Day 107 · `java-s08-l01` · Class and object

- **Concept.** A class describes a new kind of object: its fields are the values each object keeps. `new Dog()` makes an object on the heap, with each field at its starting value: 0 for a number, `false` for a `boolean`, `null` for a String. A variable of type `Dog` does not hold the object; it holds an arrow to it, and `d.name` follows the arrow to a field. Every `new` makes another object with fields of its own. A `static` method of the class, called as `Dog.make(...)`, can make an object, set its fields and give back the arrow.
- **Length.** About 20 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: a class with fields, `new`, an object on the heap, starting values, a variable that holds an arrow, `d.name`, a `static` method of another class that gives back a new object. Known: static methods with parameters and return values (Stage 5), an array variable as an arrow to boxes (Day 86), a String as an object (Day 98).
- **Warm-up.** `java-s06-l04` item `p1` (Day 86: two names for one array: a change through either name is seen through both. It is not marked `warmupOk` yet: M31 marks it, see "Warm-ups").

**Watch**

Watch 1 · `w1` · new makes an object; its fields start empty (8 steps). Viz: heapGraph.

```java
public class Main {
    public static void main(String[] args) {
        Dog d = new Dog();
        System.out.println(d.name + " " + d.age);
        d.name = "Rex";
        d.age = 3;
        System.out.println(d.name + " " + d.age);
    }
}

class Dog {
    String name;
    int age;
}
```

Output:

```text
null 0
Rex 3
```

Notes:
- line 3, hit 1, event New: "new Dog() makes an object on the heap. Its fields start empty: name is null, age is 0."
- line 3, hit 1, event Declare: "d does not hold the dog itself. It holds an arrow to it."
- line 5, hit 1: "d.name follows the arrow to the object and sets its name field."

Watch 2 · `w2` · One change: a second dog, with fields of its own (10 steps). Viz: heapGraph.

```java
public class Main {
    public static void main(String[] args) {
        Dog d = new Dog();
        Dog e = new Dog();
        d.name = "Rex";
        d.age = 3;
        System.out.println(d.name + " " + d.age);
        System.out.println(e.name + " " + e.age);
    }
}

class Dog {
    String name;
    int age;
}
```

Output:

```text
Rex 3
null 0
```

Notes:
- line 4, hit 1, event New: "A second new makes a second object, with its own name and age."
- line 8, hit 1: "Setting d's fields did not touch e's: e still has null and 0."

Watch 3 · `w3` · A method that makes an object and gives it back (17 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Dog a = Dog.make("Rex", 3);
        Dog b = Dog.make("Bo", 5);
        System.out.println(a.name + " " + b.name);
    }
}

class Dog {
    String name;
    int age;

    static Dog make(String n, int y) {
        Dog d = new Dog();
        d.name = n;
        d.age = y;
        return d;
    }
}
```

Output:

```text
Rex Bo
```

Notes:
- line 13, hit 1: "make is static: it belongs to the class Dog, so main calls it as Dog.make(...)."
- line 14, hit 1, event New: "Each call runs new Dog(), so each call makes a new object."
- line 17, hit 1: "return d gives back the arrow to the new dog, and a in main keeps it."
- line 14, hit 2, event New: "The second call makes a second dog: a and b point to two objects."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 9 steps. Viz: heapGraph. Practises: each object has its own fields; a field never set keeps its starting value (0, `false`).

```java
public class Main {
    public static void main(String[] args) {
        Cup a = new Cup();
        Cup b = new Cup();
        a.ml = 250;
        b.full = true;
        System.out.println(a.ml + " " + b.ml + " " + a.full);
    }
}

class Cup {
    int ml;
    boolean full;
}
```

Answer: `250 0 false`.

Wrong answer 1: `250 250 true`. Why: "a and b are two objects, each with its own fields. b.ml was never set, so it is 0, and a.full is still false." Replay line 7, hit 1.

Wrong answer 2: `250 null false`. Why: "A number field starts at 0, not null. Only a field that holds an object, such as a String, starts at null." Replay line 4, hit 1, event New.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 18 steps. Viz: heapGraph, stackFrames. Practises: a static method that makes an object, sets its fields and gives it back; each call makes a new object; a change through one arrow.

```java
public class Main {
    public static void main(String[] args) {
        Pt p = Pt.at(1, 2);
        Pt q = Pt.at(5, 6);
        p.x = 9;
        System.out.println(p.x + " " + q.x + " " + q.y);
    }
}

class Pt {
    int x;
    int y;

    static Pt at(int a, int b) {
        Pt r = new Pt();
        r.x = a;
        r.y = b;
        return r;
    }
}
```

Answer: `9 5 6`.

Wrong answer 1: `9 9 6`. Why: "Each call to at runs new Pt(), so p and q point to two objects. p.x = 9 changes only p's x." Replay line 15, hit 2, event New.

Wrong answer 2: `1 5 6`. Why: "p.x = 9 follows p's arrow and changes the x of that object, so p.x is 9 now." Replay line 5, hit 1.

**Trace table**

`t1` · "One row each time line 9 runs. Write i and s right after it runs." Rows: each time line 9 runs (`line`) (3 rows, 25 steps). Columns: `i`, `s`. Given: the first row. Viz: heapGraph, iterationTable(line 6: i, s).

```java
public class Main {
    public static void main(String[] args) {
        Box a = new Box();
        Box b = new Box();
        int s = 0;
        for (int i = 1; i <= 3; i++) {
            a.n = a.n + i;
            b.n = i;
            s = a.n + b.n;
        }
        System.out.println(s);
    }
}

class Box {
    int n;
}
```

| i | s |
|---|---|
| `1` | `2` |
| `2` | `5` |
| `3` | `9` |

Column why: `i`: "i counts the rounds: 1, 2, 3." `s`: "s adds the two fields. a.n keeps growing by i; b.n is set to i each round."

**Planted bug (Fix)**

Story: "Tile.square(side) should give back a new Tile whose w and h are both side: square(4) has w 4 and h 4." Viz: stackFrames, heapGraph.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Tile {
    int w;
    int h;

    static Tile square(int side) {
        Tile t = new Tile();
        t.w = side;
        t.h = side;
        return new Tile();
    }
}
```

Fixed: line 9 (`return new Tile();`) becomes `return t;`.

The fixed code:

```java
class Tile {
    int w;
    int h;

    static Tile square(int side) {
        Tile t = new Tile();
        t.w = side;
        t.h = side;
        return t;
    }
}
```

bugWhy: "new Tile() makes another tile, with w and h at 0. Give back t, the tile whose fields were set."

Tests:
Fix test 1: `Tile.square(4)`. Driver:

```java
Tile t = Tile.square(4);
System.out.println(t.w + " " + t.h);
```

Expected: `4 4`.
The planted bug prints `0 0`.

Fix test 2: `Tile.square(0)` [edge: a side of 0]. Driver:

```java
Tile t = Tile.square(0);
System.out.println(t.w + " " + t.h);
```

Expected: `0 0`.
The planted bug passes this test.

Fix test 3: `two tiles`. Driver:

```java
Tile a = Tile.square(2);
Tile b = Tile.square(7);
System.out.println(a.w + " " + b.h);
```

Expected: `2 7`.
The planted bug prints `0 0`.

**From scratch** (`types`). Viz: stackFrames, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write a class named Range with whole-number
fields lo and hi, and a method named make. It is
given two numbers and gives back a new Range:
the smaller in lo, the larger in hi.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Range.make(3, 8)` [example]. Driver:

```java
Range r = Range.make(3, 8);
System.out.println(r.lo + " " + r.hi);
```

Expected: `3 8`.

Test 2: `Range.make(8, 3)` [edge: the larger number first]. Driver:

```java
Range r = Range.make(8, 3);
System.out.println(r.lo + " " + r.hi);
```

Expected: `3 8`.

Test 3: `Range.make(5, 5)` [edge: two equal numbers]. Driver:

```java
Range r = Range.make(5, 5);
System.out.println(r.lo + " " + r.hi);
```

Expected: `5 5`.

Test 4: `Range.make(-2, -7)`. Driver:

```java
Range r = Range.make(-2, -7);
System.out.println(r.lo + " " + r.hi);
```

Expected: `-7 -2`.

Test 5: `two ranges` [edge: two Range objects]. Driver:

```java
Range a = Range.make(1, 2);
Range b = Range.make(9, 4);
System.out.println(a.lo + " " + a.hi + " " + b.lo + " " + b.hi);
```

Expected: `1 2 4 9`.

Reference solution (the largest run is 19 steps):

```java
class Range {
    int lo;
    int hi;

    static Range make(int a, int b) {
        Range r = new Range();
        if (a < b) {
            r.lo = a;
            r.hi = b;
        } else {
            r.lo = b;
            r.hi = a;
        }
        return r;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `bigger-first`: line 7: `a < b` → `a > b`. Fails tests 1, 2, 4, 5. Why: "lo got the larger number. Put the smaller number in lo and the larger in hi."
- `keeps-order`: line 11: `r.lo = b;` → `r.lo = a;`; line 12: `r.hi = a;` → `r.hi = b;`. Fails tests 2, 4, 5. Why: "The numbers stayed in the order given. When the first is the larger one, it goes in hi."
- `hi-not-set`: line 12: `r.hi = a;` removed. Fails tests 2, 3, 4, 5. Why: "In one case hi was never set, so it kept the value a new object starts with: 0. Set both fields in both cases."
- `returns-new`: line 14: `return r;` → `return new Range();`. Fails tests 1, 2, 3, 4, 5. Why: "A second new Range came back, with both fields at 0. Give back r, the Range whose fields were set."

Hint 1: "Make a new Range. If the first number is the smaller, put it in lo and the second in hi; if not, the other way round. Give the Range back."

Hint 2 (the worked example): "make(8, 3): a new Range starts with lo 0 and hi 0. 8 is not smaller than 3, so lo gets 3 and hi gets 8. Give that Range back, and main prints 3 8."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a class with two whole-number fields | w1, p1 (the fields of a Cup), the Fix |
| a static method that makes an object with `new`, sets its fields and gives it back, called as `Range.make(...)` | w3, p2, the Fix (`return t`, not a second `new`) |
| a field that is never set keeps its starting value 0 | p1 (`b.ml` is 0), the Fix (`0 0`) |
| each call makes a new object, so two Ranges do not share fields | p2, the Trace (two Boxes) |
| the smaller of two numbers with an `if` and `else` | plain use (Day 9) |

---

### Day 108 · `java-s08-l02` · Instance methods and this

- **Concept.** A method without `static` belongs to each object: `c.add(5)` runs `add` on the object that `c` points to. Inside it, a field name such as `total` means that object's field, so the same method called on two objects changes two different fields, and a field keeps its value from one call to the next. `this` is the arrow to the object the method is working on: `this.w` is needed when a parameter has the field's name. A method can also give back a value worked out from the fields.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: instance methods, calling a method on an object, a field changed by a method, `this`, a method that gives back a value from the fields. Known: fields and `new` (Day 107), a running largest (Day 85), a parameter that hides a field (Day 74).
- **Warm-up.** `java-s08-l01` item `p1` (Day 107: each object has its own fields; a field never set keeps its starting value).

**Watch**

Watch 1 · `w1` · A method that works on its own object (11 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Counter c = new Counter();
        c.add(5);
        c.add(2);
        System.out.println(c.total);
    }
}

class Counter {
    int total;

    void add(int n) {
        total = total + n;
    }
}
```

Output:

```text
7
```

Notes:
- line 13, hit 1: "c.add(5) runs add on the object c points to. add has no static: it belongs to each object."
- line 14, hit 1: "total here is the total of the object add was called on: 0 + 5 = 5."
- line 14, hit 2: "The field kept its 5 between the calls: 5 + 2 = 7."

Watch 2 · `w2` · One change: two counters, one method (16 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Counter c = new Counter();
        Counter d = new Counter();
        c.add(5);
        d.add(10);
        c.add(2);
        System.out.println(c.total + " " + d.total);
    }
}

class Counter {
    int total;

    void add(int n) {
        total = total + n;
    }
}
```

Output:

```text
7 10
```

Notes:
- line 15, hit 2: "d.add(10) runs the same method, but on d's object, with its own total, still 0."
- line 16, hit 3: "c.add(2) is back on c's object: 5 + 2 = 7. d's total stays 10."

Watch 3 · `w3` · this, and a method that gives back a value (11 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Rect r = new Rect();
        r.set(4, 3);
        System.out.println(r.area());
    }
}

class Rect {
    int w;
    int h;

    void set(int w, int h) {
        this.w = w;
        this.h = h;
    }

    int area() {
        return w * h;
    }
}
```

Output:

```text
12
```

Notes:
- line 14, hit 1: "The parameter w hides the field w. this is the object set runs on, so this.w is its field."
- line 19, hit 1: "area gives back a value worked out from this object's fields: 4 * 3 = 12."

**Predict**

`p1` · "!on is the opposite of on. What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 16 steps. Viz: heapGraph, stackFrames. Practises: a method changes the field of the object it is called on; two objects, one method.

```java
public class Main {
    public static void main(String[] args) {
        Lamp a = new Lamp();
        Lamp b = new Lamp();
        a.press();
        b.press();
        a.press();
        System.out.println(a.on + " " + b.on);
    }
}

class Lamp {
    boolean on;

    void press() {
        on = !on;
    }
}
```

Answer: `false true`.

Wrong answer 1: `true true`. Why: "Each press flips the lamp it was called on. a was pressed twice: true, then back to false." Replay line 16, hit 3.

Wrong answer 2: `false false`. Why: "b.press() flips b's own on field, so b is on: true." Replay line 16, hit 2.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`; 20 steps. Viz: heapGraph, stackFrames. Practises: fields keep their values between calls; a second method sets one field back and leaves the other.

```java
public class Main {
    public static void main(String[] args) {
        Trip t = new Trip();
        t.drive(30);
        t.drive(50);
        t.restart();
        t.drive(20);
        System.out.println(t.km + " " + t.legs);
    }
}

class Trip {
    int km;
    int legs;

    void drive(int d) {
        km = km + d;
        legs = legs + 1;
    }

    void restart() {
        km = 0;
    }
}
```

Answer: `20 3`.

Wrong answer 1: `20 1`. Why: "restart sets only km back to 0. legs keeps its value, so three drives make 3." Replay line 22, hit 1.

Wrong answer 2: `100 3`. Why: "restart set km back to 0 after the first two drives, so only the last 20 is in km." Replay line 22, hit 1.

**Trace table**

`t1` · "One row each time line 10 runs. Write i, t and m right after it runs." Rows: each time line 10 runs (`line`) (4 rows, 44 steps). Columns: `i`, `t`, `m`. Given: the first row. Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Steps s = new Steps();
        int[] days = {4, 9, 2, 6};
        int t = 0;
        int m = 0;
        for (int i = 0; i < 4; i++) {
            s.walk(days[i]);
            t = s.total;
            m = s.top;
        }
        System.out.println(t + " " + m);
    }
}

class Steps {
    int total;
    int top;

    void walk(int n) {
        total = total + n;
        if (n > top) {
            top = n;
        }
    }
}
```

| i | t | m |
|---|---|---|
| `0` | `4` | `4` |
| `1` | `13` | `9` |
| `2` | `15` | `9` |
| `3` | `21` | `9` |

Column why: `i`: "i is the box of days walked this round." `t`: "t reads the field total, which keeps growing from one walk to the next." `m`: "m reads the field top: the largest day so far. 2 and 6 are not above 9."

**Planted bug (Fix)**

Story: "spend(c) should take c cents out of the wallet: a wallet with 500 cents that spends 120 has 380 left." Viz: stackFrames, heapGraph.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Wallet {
    int cents;

    void spend(int c) {
        int left = cents - c;
    }
}
```

Fixed: line 5 (`int left = cents - c;`) becomes `cents = cents - c;`.

The fixed code:

```java
class Wallet {
    int cents;

    void spend(int c) {
        cents = cents - c;
    }
}
```

bugWhy: "left is a variable of spend, and it is gone when spend ends. Change the field itself: cents = cents - c."

Tests:
Fix test 1: `500, spend(120)`. Driver:

```java
Wallet w = new Wallet();
w.cents = 500;
w.spend(120);
System.out.println(w.cents);
```

Expected: `380`.
The planted bug prints `500`.

Fix test 2: `500, spend(0)` [edge: nothing spent]. Driver:

```java
Wallet w = new Wallet();
w.cents = 500;
w.spend(0);
System.out.println(w.cents);
```

Expected: `500`.
The planted bug passes this test.

Fix test 3: `500, spend(100), spend(50)`. Driver:

```java
Wallet w = new Wallet();
w.cents = 500;
w.spend(100);
w.spend(50);
System.out.println(w.cents);
```

Expected: `350`.
The planted bug prints `500`.

**From scratch** (`types`). Viz: stackFrames, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write a class named Score with whole-number
fields now and best. Its method add adds points
to now, and best keeps the largest now so far.
Its method reset sets now back to 0.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `add(5), add(3), reset(), add(2)` [example]. Driver:

```java
Score s = new Score();
s.add(5);
s.add(3);
s.reset();
s.add(2);
System.out.println(s.now + " " + s.best);
```

Expected: `2 8`.

Test 2: `a new Score` [edge: nothing added]. Driver:

```java
Score s = new Score();
System.out.println(s.now + " " + s.best);
```

Expected: `0 0`.

Test 3: `add(4), reset(), add(6), add(1)` [edge: past the best after a reset]. Driver:

```java
Score s = new Score();
s.add(4);
s.reset();
s.add(6);
s.add(1);
System.out.println(s.now + " " + s.best);
```

Expected: `7 7`.

Test 4: `add(5), add(-3)` [edge: points taken away]. Driver:

```java
Score s = new Score();
s.add(5);
s.add(-3);
System.out.println(s.now + " " + s.best);
```

Expected: `2 5`.

Test 5: `two Scores`. Driver:

```java
Score a = new Score();
Score b = new Score();
a.add(3);
b.add(9);
a.add(1);
System.out.println(a.now + " " + a.best + " " + b.now + " " + b.best);
```

Expected: `4 4 9 9`.

Reference solution (the largest run is 23 steps):

```java
class Score {
    int now;
    int best;

    void add(int points) {
        now = now + points;
        if (now > best) {
            best = now;
        }
    }

    void reset() {
        now = 0;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `compares-points`: line 7: `now > best` → `points > best`. Fails tests 1, 3, 5. Why: "best was compared with the points just added, not with now. Compare the new now with best."
- `add-sets`: line 6: `now = now + points;` → `now = points;`. Fails tests 1, 3, 4, 5. Why: "now was set to the new points, so it forgot what it had. Add the points to now."
- `best-is-points`: line 8: `best = now;` → `best = points;`. Fails tests 1, 3, 5. Why: "best got the points just added. When now passes best, best becomes now."
- `reset-clears-best`: line 13: `now = 0;` → `now = 0; best = 0;`. Fails tests 1. Why: "reset cleared best too. best keeps the largest now ever, even after a reset."

Hint 1: "add puts the points on now, then compares now with best and keeps the larger in best. reset puts now back to 0 and leaves best alone."

Hint 2 (the worked example): "add 5: now is 5, more than best 0, so best is 5. add 3: now is 8, so best is 8. reset: now is 0 and best stays 8. add 2: now is 2, not above 8. Print 2 8."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a method without `static` that changes the field of its object: `now = now + points` | w1, p1, the Fix (store the result in the field, not in a variable of the method) |
| fields keep their values from one call to the next | w1, p2, the Trace (`total` over four walks) |
| a field kept as the largest so far, checked after each change | the Trace (`top`), plain use of Day 85's running largest |
| a second method that sets one field back and leaves the other | p2 (`restart`) |
| two objects of one class keep separate fields | w2, p1 (two lamps) |

---

### Day 109 · `java-s08-l03` · Constructors

- **Concept.** A constructor is the code that runs when `new` makes an object. It has the class's name and no return type, and its parameters take the values written in `new Pet("Rex", 3)`. Before it runs, every field gets its starting value, including any value written in the class (`int ml = 250;`). `this.name = name` stores the parameter in the field; `name = name` alone copies the parameter into itself. A class can have several constructors with different parameters; `this(...)` on the first line of one runs another, so the fields are set in one place. A class that writes no constructor gets an empty one from Java, the one `new Dog()` ran on Days 107 and 108; a class that writes only `Pet(String name, int age)` has no `new Pet()`.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: constructors with parameters, overloaded constructors, `this(...)`, field starting values written in the class. Known: `this.x` (Day 108), overloading by the number of values (Day 72), a parameter that hides a field (Day 74).
- **Warm-up.** `java-s05-l12` item `p2` (Day 74: a parameter with the field's name hides the field. It is not marked `warmupOk` yet: M28 marks it, see "Warm-ups").

**Watch**

Watch 1 · `w1` · A constructor fills in the fields (9 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Pet p = new Pet("Rex", 3);
        System.out.println(p.name + " " + p.age);
    }
}

class Pet {
    String name;
    int age;

    Pet(String name, int age) {
        this.name = name;
        this.age = age;
    }
}
```

Output:

```text
Rex 3
```

Notes:
- line 3, hit 1, event New: "new makes the object with null and 0, then runs the constructor with "Rex" and 3."
- line 12, hit 1: "A constructor has the class's name and no return type. It runs once, when the object is made."
- line 13, hit 1: "this.name is the field; name alone is the parameter. The constructor copies one into the other."

Watch 2 · `w2` · One change: a second constructor that calls the first (18 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Pet p = new Pet("Rex", 3);
        Pet q = new Pet("Bo");
        System.out.println(p.name + " " + p.age);
        System.out.println(q.name + " " + q.age);
    }
}

class Pet {
    String name;
    int age;

    Pet(String name, int age) {
        this.name = name;
        this.age = age;
    }

    Pet(String name) {
        this(name, 1);
    }
}
```

Output:

```text
Rex 3
Bo 1
```

Notes:
- line 19, hit 1: "Two constructors with one name. new Pet("Bo") gives one value, so Java runs this one."
- line 14, hit 2: "this(name, 1) runs the other constructor with "Bo" and 1, so the fields are set in one place."
- line 6, hit 1: "q got its age from the 1 in this(name, 1)."

Watch 3 · `w3` · A starting value in the class comes first (9 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Cup c = new Cup("tea");
        System.out.println(c.label + " " + c.ml);
    }
}

class Cup {
    String label;
    int ml = 250;

    Cup(String label) {
        this.label = label;
    }
}
```

Output:

```text
tea 250
```

Notes:
- line 10, hit 1: "A field with a starting value gets it before the constructor runs: ml is 250."
- line 13, hit 1: "The constructor sets label. It does not touch ml, which keeps its 250."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 15 steps. Viz: heapGraph, stackFrames. Practises: Java picks the constructor by the values given; `this(10)` passes a fixed value to the other constructor.

```java
public class Main {
    public static void main(String[] args) {
        Box a = new Box(5);
        Box b = new Box();
        System.out.println(a.size + " " + b.size);
    }
}

class Box {
    int size;

    Box(int size) {
        this.size = size;
    }

    Box() {
        this(10);
    }
}
```

Answer: `5 10`.

Wrong answer 1: `5 0`. Why: "new Box() runs Box(), and this(10) passes 10 on to Box(int size), which stores it." Replay line 13, hit 2.

Wrong answer 2: `10 10`. Why: "new Box(5) gives one value, so Java runs Box(int size) with 5." Replay line 13, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 11 steps. Viz: heapGraph, stackFrames. Practises: a starting value written in the class; the constructor stores its parameter with `this.n = n`; a method gives back text made from the fields.

```java
public class Main {
    public static void main(String[] args) {
        Tag t = new Tag(4);
        System.out.println(t.show());
    }
}

class Tag {
    String text = "no";
    int n;

    Tag(int n) {
        this.n = n;
    }

    String show() {
        return text + n;
    }
}
```

Answer: `no4`.

Wrong answer 1: `null4`. Why: "text has a starting value in the class, so every new Tag starts with no." Replay line 9, hit 1.

Wrong answer 2: `no0`. Why: "The constructor stored the 4 in the field with this.n = n." Replay line 13, hit 1.

**Trace table**

`t1` · "One row each time line 9 runs. Write i and total right after it runs." Rows: each time line 9 runs (`line`) (4 rows, 56 steps). Columns: `i`, `total`. Given: the first row. Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        int total = 0;
        for (int i = 1; i <= 4; i++) {
            Glass g = new Glass(i * 50);
            if (i % 2 == 0) {
                g = new Glass();
            }
            total = total + g.ml;
        }
        System.out.println(total);
    }
}

class Glass {
    int ml;

    Glass(int ml) {
        this.ml = ml;
    }

    Glass() {
        this(200);
    }
}
```

| i | total |
|---|---|
| `1` | `50` |
| `2` | `250` |
| `3` | `400` |
| `4` | `600` |

Column why: `i`: "i counts the rounds: 1 to 4." `total`: "Odd rounds use the glass of i * 50. Even rounds make a new Glass(), which this(200) fills with 200."

**Planted bug (Fix)**

Story: "new Book(title, pages) should make a book with that title and that number of pages: Dune with 412 pages." Viz: stackFrames, heapGraph.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Book {
    String title;
    int pages;

    Book(String title, int pages) {
        title = title;
        this.pages = pages;
    }
}
```

Fixed: line 6 (`title = title;`) becomes `this.title = title;`.

The fixed code:

```java
class Book {
    String title;
    int pages;

    Book(String title, int pages) {
        this.title = title;
        this.pages = pages;
    }
}
```

bugWhy: "title = title copies the parameter into itself, and the field stays null. this.title is the field."

Tests:
Fix test 1: `new Book("Dune", 412)`. Driver:

```java
Book b = new Book("Dune", 412);
System.out.println(b.title + " " + b.pages);
```

Expected: `Dune 412`.
The planted bug prints `null 412`.

Fix test 2: `new Book("Ant", 0)` [edge: no pages]. Driver:

```java
Book b = new Book("Ant", 0);
System.out.println(b.title + " " + b.pages);
```

Expected: `Ant 0`.
The planted bug prints `null 0`.

Fix test 3: `two books`. Driver:

```java
Book a = new Book("Emma", 474);
Book b = new Book("Kim", 368);
System.out.println(a.title + " " + b.title);
```

Expected: `Emma Kim`.
The planted bug prints `null null`.

**From scratch** (`types`). Viz: stackFrames, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write a class named Order made from an item
name and a count, or from a name alone, with
count 1. Its method line gives back the count,
" x " and the name: 3 x tea.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `new Order("tea", 3).line()` [example]. Driver:

```java
Order o = new Order("tea", 3);
System.out.println(o.line());
```

Expected: `3 x tea`.

Test 2: `new Order("cake").line()` [edge: a name alone]. Driver:

```java
Order o = new Order("cake");
System.out.println(o.line());
```

Expected: `1 x cake`.

Test 3: `new Order("jam", 0).line()` [edge: a count of 0]. Driver:

```java
Order o = new Order("jam", 0);
System.out.println(o.line());
```

Expected: `0 x jam`.

Test 4: `two orders`. Driver:

```java
Order a = new Order("tea", 2);
Order b = new Order("pie");
System.out.println(a.line() + ", " + b.line());
```

Expected: `2 x tea, 1 x pie`.

Test 5: `new Order("egg", 12).line()`. Driver:

```java
Order o = new Order("egg", 12);
System.out.println(o.line());
```

Expected: `12 x egg`.

Reference solution (the largest run is 21 steps):

```java
class Order {
    String name;
    int count;

    Order(String name, int count) {
        this.name = name;
        this.count = count;
    }

    Order(String name) {
        this(name, 1);
    }

    String line() {
        return count + " x " + name;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `count-not-stored`: line 7: `this.count = count;` → `count = count;`. Fails tests 1, 2, 4, 5. Why: "count = count copies the parameter into itself, so the field stayed 0. Store it with this.count."
- `name-not-stored`: line 6: `this.name = name;` → `name = name;`. Fails tests 1, 2, 3, 4, 5. Why: "name = name copies the parameter into itself, so the field stayed null. Store it with this.name."
- `alone-is-0`: line 11: `this(name, 1);` → `this(name, 0);`. Fails tests 2, 4. Why: "An order made from a name alone is for 1, not 0. Pass 1 to the other constructor."

Hint 1: "Store the name and the count in fields with this. The constructor with a name alone runs the other one with this(name, 1). line joins the count, x and the name."

Hint 2 (the worked example): "new Order with cake alone runs the one-value constructor. It passes cake and 1 to the other one, which stores the name cake and the count 1. line gives back 1, then x, then cake: 1 x cake."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a constructor with two parameters, each stored in its field with `this.` | w1, p2 (`this.n = n`), the Fix (`title = title` left the field null) |
| a second constructor that runs the first with `this(...)` and a fixed value | w2, p1 (`this(10)`), the Trace (`this(200)`) |
| Java picks the constructor by the values given | w2, p1, the Trace |
| a method that gives back text made from the fields | p2 (`text + n`), plain use of Day 108's `area` |

---

### Day 110 · `java-s08-l04` · References

- **Concept.** `Car b = a;` copies the arrow, not the object: a and b point to one Car, so a change through b is seen through a, and `a == b` is true. A method's parameter gets a copy of the caller's arrow, so the method can change the caller's object, but pointing the parameter at a new object does not change the caller's variable. A method can give back one of the arrows it was given. `null` is no object at all: reading a field through `null` stops the run with NullPointerException, so a method that may be given `null` tests `== null` first.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: two variables for one object, `==` on objects, objects passed to and given back from methods, a parameter pointed at a new object, `null` and NullPointerException. Known: arrays as references and the same rules for array parameters (Day 86), `==` on Strings (Day 98), objects and `new` (Day 107).
- **Warm-up.** `java-s08-l02` item `p1` (Day 108: a method changes the field of the object it is called on).

**Watch**

Watch 1 · `w1` · Two variables, one object (8 steps). Viz: heapGraph.

```java
public class Main {
    public static void main(String[] args) {
        Car a = new Car();
        a.km = 100;
        Car b = a;
        b.km = 250;
        System.out.println(a.km + " " + (a == b));
    }
}

class Car {
    int km;
}
```

Output:

```text
250 true
```

Notes:
- line 5, hit 1: "b = a copies the arrow, not the car. There is still one Car, and both point to it."
- line 6, hit 1: "b.km = 250 follows b's arrow to that one Car."
- line 7, hit 1: "So a.km is 250 too. a == b asks whether both point to the same object: true."

Watch 2 · `w2` · An object passed to a method (14 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Car c = new Car();
        drive(c, 40);
        System.out.println(c.km);
        replace(c);
        System.out.println(c.km);
    }

    static void drive(Car car, int d) {
        car.km = car.km + d;
    }

    static void replace(Car car) {
        car = new Car();
        car.km = 999;
    }
}

class Car {
    int km;
}
```

Output:

```text
40
40
```

Notes:
- line 10, hit 1: "car gets a copy of the arrow in c, so car and c point to one Car."
- line 11, hit 1: "Changing car.km changes the Car that c points to: 40."
- line 15, hit 1, event Assign: "car now points to a new Car. c in main still points to the old one."
- line 7, hit 1: "So c.km is still 40. The 999 went into the new Car, which nothing keeps."

Watch 3 · `w3` · null is no object (8 steps; `ends`: `crash:NullPointerException`). Viz: heapGraph.

```java
public class Main {
    public static void main(String[] args) {
        Car a = new Car();
        Car b = null;
        System.out.println(b == null);
        a = b;
        System.out.println(a.km);
    }
}

class Car {
    int km;
}
```

Output, then the crash:

```text
true
```

It stops with `NullPointerException` on line 7. Only the type is compared with the JDK: the interpreter words its own message (`INTERPRETER_SPEC.md` section 7).

Notes:
- line 4, hit 1: "null is no object at all: b has no arrow."
- line 6, hit 1: "a = b copies the null. Nothing points to the Car any more, so it is greyed out."
- line 7, hit 1, event Throw: "a.km has no object to read from. The run stops with NullPointerException."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`; 14 steps. Viz: heapGraph, stackFrames. Practises: two objects given to a method; choosing one by comparing a field; giving back one of the arrows, not a new object.

```java
public class Main {
    public static void main(String[] args) {
        Car a = new Car();
        Car b = new Car();
        a.km = 8;
        b.km = 3;
        Car c = longer(a, b);
        c.km = 0;
        System.out.println(a.km + " " + b.km + " " + (c == a));
    }

    static Car longer(Car x, Car y) {
        if (y.km > x.km) {
            return y;
        }
        return x;
    }
}

class Car {
    int km;
}
```

Answer: `0 3 true`.

Wrong answer 1: `8 3 false`. Why: "longer gives back x, the arrow to a's Car, not a new Car. c.km = 0 changes that Car." Replay line 8, hit 1.

Wrong answer 2: `8 0 false`. Why: "y.km > x.km is 3 > 8, false, so x comes back: the arrow to a's Car." Replay line 16, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 13 steps. Viz: heapGraph, stackFrames. Practises: a method that may be given `null` tests `== null` first and answers without reading a field.

```java
public class Main {
    public static void main(String[] args) {
        Car a = new Car();
        a.km = 30;
        Car b = null;
        System.out.println(km(a) + " " + km(b));
    }

    static int km(Car c) {
        if (c == null) {
            return 0;
        }
        return c.km;
    }
}

class Car {
    int km;
}
```

Answer: `30 0`.

Wrong answer 1: `30 null`. Why: "km gives back a whole number. For null it gives back 0 before it reads any field." Replay line 11, hit 1.

Wrong answer 2: `30 30`. Why: "b is null, not another arrow to a's Car, so c == null is true in the second call." Replay line 10, hit 2.

**Trace table**

`t1` · "One row each time line 14 runs. Write i, x and y right after it runs." Rows: each time line 14 runs (`line`) (4 rows, 37 steps). Columns: `i`, `x`, `y`. Given: the first row. Viz: heapGraph, iterationTable(line 8: i, x, y).

```java
public class Main {
    public static void main(String[] args) {
        Car a = new Car();
        Car c = new Car();
        Car b = a;
        int x = 0;
        int y = 0;
        for (int i = 1; i <= 4; i++) {
            b.km = b.km + 10;
            if (i == 2) {
                b = c;
            }
            x = a.km;
            y = c.km;
        }
        System.out.println(x + " " + y);
    }
}

class Car {
    int km;
}
```

| i | x | y |
|---|---|---|
| `1` | `10` | `0` |
| `2` | `20` | `0` |
| `3` | `20` | `10` |
| `4` | `20` | `20` |

Column why: `i`: "i counts the rounds: 1 to 4." `x`: "x reads a's Car. b points to it in rounds 1 and 2 only." `y`: "y reads c's Car. From round 3, b points to c's Car, so b.km changes it."

**Planted bug (Fix)**

Story: "copy(c) should give back a new Car with the same km as c, so that changing the copy leaves c as it was." Viz: stackFrames, heapGraph.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Car {
    int km;

    static Car copy(Car c) {
        Car d = c;
        return d;
    }
}
```

Fixed: line 5 (`Car d = c;`) becomes `Car d = new Car();`, and `d.km = c.km;` is added after it.

The fixed code:

```java
class Car {
    int km;

    static Car copy(Car c) {
        Car d = new Car();
        d.km = c.km;
        return d;
    }
}
```

bugWhy: "d = c copies the arrow, so the copy was the same Car. A new Car with c's km is a real copy."

Tests:
Fix test 1: `copy, then the copy driven`. Driver:

```java
Car a = new Car();
a.km = 50;
Car b = Car.copy(a);
b.km = 80;
System.out.println(a.km + " " + b.km);
```

Expected: `50 80`.
The planted bug prints `80 80`.

Fix test 2: `copy, nothing changed` [edge: the copy is not changed]. Driver:

```java
Car a = new Car();
a.km = 50;
Car b = Car.copy(a);
System.out.println(a.km + " " + b.km);
```

Expected: `50 50`.
The planted bug passes this test.

Fix test 3: `Car.copy(a) == a`. Driver:

```java
Car a = new Car();
System.out.println(Car.copy(a) == a);
```

Expected: `false`.
The planted bug prints `true`.

**From scratch** (`types`). Viz: stackFrames, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write a class named Player with a whole-number
field score. Player.winner is given two players
and gives back the one with the higher score,
the first on a tie. A null player never wins.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `winner(a, b), scores 3 and 7` [example]. Driver:

```java
Player a = new Player();
Player b = new Player();
a.score = 3;
b.score = 7;
Player w = Player.winner(a, b);
System.out.println((w == b) + " " + w.score);
```

Expected: `true 7`.

Test 2: `winner(a, b), scores 5 and 5` [edge: a tie]. Driver:

```java
Player a = new Player();
Player b = new Player();
a.score = 5;
b.score = 5;
Player w = Player.winner(a, b);
System.out.println((w == a) + " " + w.score);
```

Expected: `true 5`.

Test 3: `winner(a, b), scores 9 and 1`. Driver:

```java
Player a = new Player();
Player b = new Player();
a.score = 9;
b.score = 1;
Player w = Player.winner(a, b);
System.out.println((w == a) + " " + w.score);
```

Expected: `true 9`.

Test 4: `winner(a, null)` [edge: the second player is null]. Driver:

```java
Player a = new Player();
a.score = 4;
Player w = Player.winner(a, null);
System.out.println(w == a);
```

Expected: `true`.

Test 5: `winner(null, b)` [edge: the first player is null]. Driver:

```java
Player b = new Player();
b.score = 2;
Player w = Player.winner(null, b);
System.out.println(w == b);
```

Expected: `true`.

Test 6: `the winner gets 1 more`. Driver:

```java
Player a = new Player();
Player b = new Player();
a.score = 3;
b.score = 7;
Player w = Player.winner(a, b);
w.score = w.score + 1;
System.out.println(a.score + " " + b.score);
```

Expected: `3 8`.

Reference solution (the largest run is 16 steps):

```java
class Player {
    int score;

    static Player winner(Player a, Player b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        if (b.score > a.score) {
            return b;
        }
        return a;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `tie-to-second`: line 11: `b.score > a.score` → `b.score >= a.score`. Fails test 2. Why: "On a tie the second player came back. Give back b only when its score is higher."
- `lower-wins`: line 11: `b.score > a.score` → `b.score < a.score`. Fails tests 1, 3, 6. Why: "The player with fewer points came back. Give back b when b's score is the higher one."
- `null-for-null`: line 6: `return b;` → `return a;`. Fails test 5. Why: "When a is null, a is no player. Give back the other one, b."
- `new-winner`: line 12: `return b;` → `return new Player();`. Fails tests 1, 6. Why: "A new Player came back, with score 0. Give back b itself: the arrow to the player that won."

Hint 1: "If a is null, give back b; if b is null, give back a. Otherwise give back b only when its score is higher, and a in every other case."

Hint 2 (the worked example): "Scores 3 and 7: neither player is null. 7 is higher than 3, so give back b itself. main gets the arrow to b, so w is b, and its score is 7."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| objects given to a method: each parameter holds the caller's arrow | w2, p1 |
| giving back one of the arrows that came in, not a new object | p1 (`c == a`, and `c.km = 0` changes a's Car), the Fix (giving back the same arrow is not a copy) |
| choosing between two objects by comparing a field | p1 (`y.km > x.km`) |
| `null` is no object: test `== null` first and answer without reading a field | w3, p2 |
| `==` on two objects asks whether they are the same object | w1, the Fix (test 3) |

---

### Day 111 · `java-s08-l05` · static and instance

- **Concept.** A `static` field belongs to the class: there is exactly one, shared by every object, read as `Ticket.sold`. A field without `static` belongs to each object. A constructor or a method can change the shared field, so it can count what all the objects did. A `static` method belongs to the class too: it is called on the class, has no `this`, and can use only static fields. A method without `static` can use its object's fields and the static ones.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: static fields next to instance fields, static methods in a class with objects, counting objects or actions in a static field. Known: static fields and methods in `Main` (Day 74), constructors (Day 109), instance methods (Day 108).
- **Warm-up.** `java-s08-l03` item `p1` (Day 109: Java picks the constructor by the values given; `this(10)` passes a fixed value on).

**Watch**

Watch 1 · `w1` · One count for the whole class (21 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Ticket a = new Ticket();
        Ticket b = new Ticket();
        Ticket c = new Ticket();
        System.out.println(a.number + " " + c.number + " " + Ticket.sold);
    }
}

class Ticket {
    static int sold = 0;
    int number;

    Ticket() {
        sold = sold + 1;
        number = sold;
    }
}
```

Output:

```text
1 3 3
```

Notes:
- line 15, hit 1: "sold is static: one variable for the whole class, not one per ticket."
- line 16, hit 3: "number belongs to each ticket. It keeps the count as it was when that ticket was made: 3."
- line 6, hit 1: "Ticket.sold is read through the class name: there is only one sold."

Watch 2 · `w2` · One change: sold without static (24 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Ticket a = new Ticket();
        Ticket b = new Ticket();
        Ticket c = new Ticket();
        System.out.println(a.number + " " + c.number + " " + c.sold);
    }
}

class Ticket {
    int sold = 0;
    int number;

    Ticket() {
        sold = sold + 1;
        number = sold;
    }
}
```

Output:

```text
1 1 1
```

Notes:
- line 11, hit 3: "Without static, each ticket gets a sold of its own, set to 0 when it is made."
- line 15, hit 3: "So every constructor adds 1 to a new 0, and every ticket says 1."

Watch 3 · `w3` · A static method and a method of each object (21 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Ticket a = new Ticket();
        Ticket b = new Ticket();
        System.out.println(Ticket.count() + " " + a.last() + " " + b.last());
    }
}

class Ticket {
    static int sold = 0;
    int number;

    Ticket() {
        sold = sold + 1;
        number = sold;
    }

    static int count() {
        return sold;
    }

    boolean last() {
        return number == sold;
    }
}
```

Output:

```text
2 false true
```

Notes:
- line 18, hit 1: "count is static: it is called on the class, with no object, so it can use only static fields."
- line 23, hit 1: "last belongs to a ticket. It reads its own number and the shared sold: 1 == 2 is false."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 19 steps. Viz: heapGraph, stackFrames. Practises: one static field changed through every object; an instance field per object.

```java
public class Main {
    public static void main(String[] args) {
        Jar a = new Jar();
        Jar b = new Jar();
        a.add(3);
        b.add(4);
        a.add(1);
        System.out.println(a.mine + " " + b.mine + " " + Jar.all);
    }
}

class Jar {
    static int all = 0;
    int mine;

    void add(int n) {
        mine = mine + n;
        all = all + n;
    }
}
```

Answer: `4 4 8`.

Wrong answer 1: `4 4 4`. Why: "all is static: one for the class. Every add, on a or on b, changes the same all: 3 + 4 + 1." Replay line 18, hit 3.

Wrong answer 2: `8 8 8`. Why: "mine has no static: each jar has its own. a got 3 and 1, b got 4." Replay line 17, hit 3.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 19 steps. Viz: heapGraph, stackFrames. Practises: a static method called on the class gives back the static field; a method of an object reads the static field after every object added to it.

```java
public class Main {
    public static void main(String[] args) {
        Coin a = new Coin(5);
        Coin b = new Coin(2);
        System.out.println(Coin.total() + " " + a.share());
    }
}

class Coin {
    static int sum = 0;
    int value;

    Coin(int value) {
        this.value = value;
        sum = sum + value;
    }

    static int total() {
        return sum;
    }

    int share() {
        return value * 100 / sum;
    }
}
```

Answer: `7 71`.

Wrong answer 1: `7 100`. Why: "sum is shared: when share runs it holds 5 + 2 = 7, not a's 5 alone. 500 / 7 is 71." Replay line 23, hit 1.

Wrong answer 2: `5 100`. Why: "Coin.total() gives back the one static sum, after both Coins added to it: 7." Replay line 19, hit 1.

**Trace table**

`t1` · "One row each time line 16 runs. Write n and seats right after it runs." Rows: each time line 16 runs (`line`) (3 rows, 21 steps). Columns: `n`, `seats`. Given: the first row. Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Guest a = new Guest(2);
        Guest b = new Guest(3);
        Guest c = new Guest(1);
        System.out.println(a.first + " " + c.first + " " + Guest.seats);
    }
}

class Guest {
    static int seats = 0;
    int first;

    Guest(int n) {
        first = seats + 1;
        seats = seats + n;
    }
}
```

| n | seats |
|---|---|
| `2` | `2` |
| `3` | `5` |
| `1` | `6` |

Column why: `n`: "n is the number of seats this guest takes." `seats`: "seats is static: one count that every new Guest adds to."

**Planted bug (Fix)**

Story: "Each Voter may vote once: a second vote() by the same Voter changes nothing. votes counts the votes of all Voters." Viz: stackFrames, heapGraph.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Voter {
    static int votes = 0;
    boolean voted;

    void vote() {
        if (!voted) {
            votes = votes + 1;
        }
    }
}
```

Fixed: `voted = true;` is added after line 7 (`votes = votes + 1;`).

The fixed code:

```java
class Voter {
    static int votes = 0;
    boolean voted;

    void vote() {
        if (!voted) {
            votes = votes + 1;
            voted = true;
        }
    }
}
```

bugWhy: "voted was never set, so the check let the same Voter vote again. Set voted = true when the vote counts."

Tests:
Fix test 1: `a votes, b votes`. Driver:

```java
Voter a = new Voter();
Voter b = new Voter();
a.vote();
b.vote();
System.out.println(Voter.votes);
```

Expected: `2`.
The planted bug passes this test.

Fix test 2: `a votes twice` [edge: one Voter, two votes]. Driver:

```java
Voter a = new Voter();
a.vote();
a.vote();
System.out.println(Voter.votes);
```

Expected: `1`.
The planted bug prints `2`.

Fix test 3: `a, a, b vote`. Driver:

```java
Voter a = new Voter();
Voter b = new Voter();
a.vote();
a.vote();
b.vote();
System.out.println(Voter.votes + " " + a.voted);
```

Expected: `2 true`.
The planted bug prints `3 false`.

**From scratch** (`types`). Viz: stackFrames, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write a class named Light with methods turnOn
and turnOff. Light.lit() gives back how many
Lights are on now. Turning on a Light that is
on, or off one that is off, changes nothing.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `a.turnOn(), b.turnOn()` [example]. Driver:

```java
Light a = new Light();
Light b = new Light();
a.turnOn();
b.turnOn();
System.out.println(Light.lit());
```

Expected: `2`.

Test 2: `no Light turned on` [edge: nothing on]. Driver:

```java
Light a = new Light();
System.out.println(Light.lit());
```

Expected: `0`.

Test 3: `a.turnOn() twice` [edge: turned on when on]. Driver:

```java
Light a = new Light();
a.turnOn();
a.turnOn();
System.out.println(Light.lit());
```

Expected: `1`.

Test 4: `a on, b on, a off`. Driver:

```java
Light a = new Light();
Light b = new Light();
a.turnOn();
b.turnOn();
a.turnOff();
System.out.println(Light.lit());
```

Expected: `1`.

Test 5: `a.turnOff()` [edge: turned off when off]. Driver:

```java
Light a = new Light();
a.turnOff();
System.out.println(Light.lit());
```

Expected: `0`.

Test 6: `a, b, c on, b off twice`. Driver:

```java
Light a = new Light();
Light b = new Light();
Light c = new Light();
a.turnOn();
b.turnOn();
c.turnOn();
b.turnOff();
b.turnOff();
System.out.println(Light.lit());
```

Expected: `2`.

Reference solution (the largest run is 34 steps):

```java
class Light {
    static int onNow = 0;
    boolean on;

    void turnOn() {
        if (!on) {
            on = true;
            onNow = onNow + 1;
        }
    }

    void turnOff() {
        if (on) {
            on = false;
            onNow = onNow - 1;
        }
    }

    static int lit() {
        return onNow;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `on-not-set`: line 7: `on = true;` removed. Fails tests 3, 4, 6. Why: "The Light never knew it was on, so turning it on again counted again, and turning it off did nothing."
- `off-unchecked`: line 13: `if (on) {` → `{`. Fails tests 5, 6. Why: "Turning off a Light that was already off took 1 away. Change the count only when the Light was on."
- `off-adds`: line 15: `onNow = onNow - 1;` → `onNow = onNow + 1;`. Fails tests 4, 6. Why: "Turning a Light off added 1. One less Light is on: take 1 away."
- `on-unchecked`: line 6: `if (!on) {` → `{`. Fails test 3. Why: "Turning on a Light that was already on added 1 again. Change the count only when the Light was off."

Hint 1: "Keep one static count for all Lights and a boolean of its own in each Light. turnOn changes both only when the Light is off, turnOff only when it is on. lit gives back the count."

Hint 2 (the worked example): "a turns on: a was off, so a is on and the count goes from 0 to 1. b turns on: b was off, so the count is 2. lit gives back 2."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a static field: one count shared by every object of the class | w1, w2, p1 (`all`), the Trace (`seats`), the Fix (`votes`) |
| the count changes only when the object's own state changes, and the method records the new state | the Fix (`voted` was never set, so a second vote counted) |
| a static method, called on the class, that gives back the static field | w3, p2 (`Coin.total()`) |
| a `boolean` field of each object, switched by its methods | plain use (Day 108, `press`) |

---

### Day 112 · `java-s08-l06` · Encapsulation

- **Concept.** `private` on a field means only the code of its own class can use it: `a.balance` in `main` does not compile. Other code goes through methods: a getter gives the value back; a setter changes it, and can check the new value first and refuse a wrong one. So an object never holds a value its class does not allow: a balance below 0, an hour of 25.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: `private` fields, getters, setters and other methods that check before they change a field. Known: instance methods (Day 108), `&&` (Stage 1), a method that tests a value before using it (Day 110).
- **Warm-up.** `java-s08-l04` item `p2` (Day 110: a method that may be given null tests it first and answers without reading a field).

**Watch**

Watch 1 · `w1` · A private field and the methods that guard it (14 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Account a = new Account();
        a.deposit(50);
        a.deposit(-20);
        System.out.println(a.getBalance());
    }
}

class Account {
    private int balance;

    void deposit(int amount) {
        if (amount > 0) {
            balance = balance + amount;
        }
    }

    int getBalance() {
        return balance;
    }
}
```

Output:

```text
50
```

Notes:
- line 3, hit 1, event New: "balance is private: only the code of Account can use it. a.balance in main would not compile."
- line 14, hit 2: "-20 is not a real deposit, so deposit refuses it, and balance stays 50."
- line 20, hit 1: "getBalance gives the value back: main can read it, but not set it."

Watch 2 · `w2` · One change: withdraw checks the balance first (18 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Account a = new Account();
        a.deposit(50);
        a.withdraw(80);
        a.withdraw(30);
        System.out.println(a.getBalance());
    }
}

class Account {
    private int balance;

    void deposit(int amount) {
        if (amount > 0) {
            balance = balance + amount;
        }
    }

    void withdraw(int amount) {
        if (amount <= balance) {
            balance = balance - amount;
        }
    }

    int getBalance() {
        return balance;
    }
}
```

Output:

```text
20
```

Notes:
- line 21, hit 1: "80 is more than the 50 in the account, so withdraw refuses it."
- line 22, hit 1: "30 is not more than 50: it is taken out, and 20 is left."

Watch 3 · `w3` · A setter that keeps a value only inside a range (14 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Clock c = new Clock();
        c.setHour(9);
        c.setHour(25);
        System.out.println(c.getHour());
    }
}

class Clock {
    private int hour;

    void setHour(int h) {
        if (h >= 0 && h <= 23) {
            hour = h;
        }
    }

    int getHour() {
        return hour;
    }
}
```

Output:

```text
9
```

Notes:
- line 14, hit 1: "9 is from 0 to 23, both ends included, so it is kept."
- line 14, hit 2: "25 is not an hour: setHour keeps 9. No code outside Clock can set hour to 25."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 55 steps. Viz: heapGraph, stackFrames. Practises: a method that adds 1 only while the value is below a limit; a private field with a starting value.

```java
public class Main {
    public static void main(String[] args) {
        Volume v = new Volume();
        for (int i = 0; i < 8; i++) {
            v.up();
        }
        System.out.println(v.get());
    }
}

class Volume {
    private int level = 5;

    void up() {
        if (level < 10) {
            level = level + 1;
        }
    }

    int get() {
        return level;
    }
}
```

Answer: `10`.

Wrong answer 1: `13`. Why: "up checks first: once level is 10, level < 10 is false, and nothing changes." Replay line 15, hit 6.

Wrong answer 2: `8`. Why: "level starts at 5, not 0, so 5 ups take it to 10." Replay line 12, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 21 steps. Viz: heapGraph, stackFrames. Practises: a setter that keeps a value only from 0 to 100, both ends included, with `&&`.

```java
public class Main {
    public static void main(String[] args) {
        Mark k = new Mark();
        k.set(70);
        k.set(120);
        int a = k.get();
        k.set(100);
        System.out.println(a + " " + k.get());
    }
}

class Mark {
    private int m;

    void set(int x) {
        if (x >= 0 && x <= 100) {
            m = x;
        }
    }

    int get() {
        return m;
    }
}
```

Answer: `70 100`.

Wrong answer 1: `120 100`. Why: "120 is above 100, so set refuses it, and m stays 70." Replay line 16, hit 2.

Wrong answer 2: `70 70`. Why: "x <= 100 lets 100 itself in, so m becomes 100." Replay line 17, hit 2.

**Trace table**

`t1` · "One row each time line 8 runs. Write i and v right after it runs." Rows: each time line 8 runs (`line`) (4 rows, 48 steps). Columns: `i`, `v`. Given: the first row. Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Tank t = new Tank();
        int[] adds = {20, 25, 10, -5};
        int v = 0;
        for (int i = 0; i < 4; i++) {
            t.fill(adds[i]);
            v = t.get();
        }
        System.out.println(v);
    }
}

class Tank {
    private int litres;

    void fill(int n) {
        if (n > 0) {
            litres = litres + n;
            if (litres > 50) {
                litres = 50;
            }
        }
    }

    int get() {
        return litres;
    }
}
```

| i | v |
|---|---|
| `0` | `20` |
| `1` | `45` |
| `2` | `50` |
| `3` | `50` |

Column why: `i`: "i is the box of adds used this round." `v`: "v reads the private litres through get. fill never lets it pass 50, and refuses -5."

**Planted bug (Fix)**

Story: "withdraw(n) should take n out only when the account holds at least n. An account never goes below 0." Viz: stackFrames, heapGraph.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Account {
    private int balance;

    Account(int start) {
        balance = start;
    }

    void withdraw(int amount) {
        if (amount > 0) {
            balance = balance - amount;
        }
    }

    int getBalance() {
        return balance;
    }
}
```

Fixed: line 9 (`if (amount > 0) {`) becomes `if (amount > 0 && amount <= balance) {`.

The fixed code:

```java
class Account {
    private int balance;

    Account(int start) {
        balance = start;
    }

    void withdraw(int amount) {
        if (amount > 0 && amount <= balance) {
            balance = balance - amount;
        }
    }

    int getBalance() {
        return balance;
    }
}
```

bugWhy: "withdraw only checked that the amount was above 0, so 150 came out of 100. It must also be at most the balance: && amount <= balance."

Tests:
Fix test 1: `new Account(100), withdraw(30)`. Driver:

```java
Account a = new Account(100);
a.withdraw(30);
System.out.println(a.getBalance());
```

Expected: `70`.
The planted bug passes this test.

Fix test 2: `new Account(100), withdraw(150)`. Driver:

```java
Account a = new Account(100);
a.withdraw(150);
System.out.println(a.getBalance());
```

Expected: `100`.
The planted bug prints `-50`.

Fix test 3: `new Account(40), withdraw(40)` [edge: all of it]. Driver:

```java
Account a = new Account(40);
a.withdraw(40);
System.out.println(a.getBalance());
```

Expected: `0`.
The planted bug passes this test.

**From scratch** (`types`). Viz: stackFrames, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write a class named Age with a private whole
number that starts at 0: getAge gives it back,
setAge changes it only to a value from 0 to 130,
and birthday adds 1 unless it is already 130.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `setAge(30), birthday()` [example]. Driver:

```java
Age a = new Age();
a.setAge(30);
a.birthday();
System.out.println(a.getAge());
```

Expected: `31`.

Test 2: `setAge(20), setAge(-1)` [edge: below 0 is refused]. Driver:

```java
Age a = new Age();
a.setAge(20);
a.setAge(-1);
System.out.println(a.getAge());
```

Expected: `20`.

Test 3: `setAge(130), birthday()` [edge: 130 is the most]. Driver:

```java
Age a = new Age();
a.setAge(130);
a.birthday();
System.out.println(a.getAge());
```

Expected: `130`.

Test 4: `setAge(131)`. Driver:

```java
Age a = new Age();
a.setAge(131);
System.out.println(a.getAge());
```

Expected: `0`.

Test 5: `birthday() twice`. Driver:

```java
Age a = new Age();
a.birthday();
a.birthday();
System.out.println(a.getAge());
```

Expected: `2`.

Test 6: `two Ages`. Driver:

```java
Age a = new Age();
Age b = new Age();
a.setAge(5);
b.birthday();
System.out.println(a.getAge() + " " + b.getAge());
```

Expected: `5 1`.

Reference solution (the largest run is 19 steps):

```java
class Age {
    private int years;

    int getAge() {
        return years;
    }

    void setAge(int y) {
        if (y >= 0 && y <= 130) {
            years = y;
        }
    }

    void birthday() {
        if (years < 130) {
            years = years + 1;
        }
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `or-not-and`: line 9: `y >= 0 && y <= 130` → `y >= 0 || y <= 130`. Fails tests 2, 4. Why: "|| lets in any number that passes either test, and every number does. The value must pass both: &&."
- `no-top-check`: line 9: `y >= 0 && y <= 130` → `y >= 0`. Fails test 4. Why: "131 was kept. A value must be from 0 to 130: check the top end too."
- `top-refused`: line 9: `y <= 130` → `y < 130`. Fails test 3. Why: "130 itself was refused. From 0 to 130 includes 130: use <=."
- `birthday-past-130`: line 15: `years < 130` → `years <= 130`. Fails test 3. Why: "A birthday at 130 made 131. Add 1 only while the number is below 130."

Hint 1: "Keep the number in a private field. getAge gives it back. setAge stores the new value only if it is from 0 to 130. birthday adds 1 only while the number is below 130."

Hint 2 (the worked example): "setAge 30: 30 is from 0 to 130, so it is kept. birthday: 30 is below 130, so it becomes 31. getAge gives back 31."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a private field, changed only by the class's own methods; a getter gives it back | w1, p1, p2, the Trace |
| a setter that keeps a value only inside a range, both ends included, with `&&` | w3, p2 (`x >= 0 && x <= 100`), the Fix (`&& amount <= balance`) |
| a method that adds 1 only while the value is below a limit | p1 (`level < 10`), the Trace (the tank stops at 50) |

---

### Day 113 · `java-s08-l07` · toString and equals

- **Concept.** `println(p)`, and `"at " + p`, ask the object for its text by calling its `toString()` method. A class gives its own text by writing `public String toString()`. `==` on two objects asks whether they are one object; two objects with the same fields are still two objects. A class that wants "equal fields means equal" writes `public boolean equals(Object o)`: its first lines check that `o` is an object of the class (`instanceof`) and take it as one (`(Point) o`); then it compares the fields. Day 116 explains those two first lines in full; here they are always written the same way.
- **Length.** About 30 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write. The Write is longer than earlier ones: two methods.
- **Objects.** New: `toString`, `equals(Object o)`, `==` against `equals` on objects of the learner's own class, the fixed first lines of `equals` (`instanceof` and a cast). Known: `==` against `equals` on Strings (Day 98), objects and constructors (Days 107 to 109), `&&` (Stage 1).
- **Warm-up.** `java-s07-l02` item `p2` (Day 98: text joined at run time is a new object: `==` is false, `equals` is true. It is not marked `warmupOk` yet: M35 marks it, see "Warm-ups").

**Watch**

Watch 1 · `w1` · An object gives its own text (14 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Point p = new Point(2, 3);
        System.out.println(p);
        System.out.println("at " + p);
    }
}

class Point {
    int x;
    int y;

    Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}
```

Output:

```text
(2, 3)
at (2, 3)
```

Notes:
- line 18, hit 1: "println(p) asks p for its text, so Java runs p's toString."
- line 19, hit 1: "toString gives back the text made from this point's fields."
- line 18, hit 2: "+ with text also asks the object for its text: toString runs again."

Watch 2 · `w2` · One change: two points with the same fields (21 steps). Viz: heapGraph.

```java
public class Main {
    public static void main(String[] args) {
        Point p = new Point(2, 3);
        Point q = new Point(2, 3);
        Point r = p;
        System.out.println(p + " " + q);
        System.out.println((p == q) + " " + (p == r));
    }
}

class Point {
    int x;
    int y;

    Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}
```

Output:

```text
(2, 3) (2, 3)
false true
```

Notes:
- line 4, hit 1, event New: "A second new makes a second Point, with the same 2 and 3."
- line 7, hit 1: "p == q asks whether p and q are one object. They are two, so false. p and r are one: true."

Watch 3 · `w3` · equals compares the fields (30 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Point p = new Point(2, 3);
        Point q = new Point(2, 3);
        Point s = new Point(3, 2);
        System.out.println((p == q) + " " + p.equals(q));
        System.out.println(p.equals(s));
    }
}

class Point {
    int x;
    int y;

    Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public boolean equals(Object o) {
        if (!(o instanceof Point)) {
            return false;
        }
        Point other = (Point) o;
        return x == other.x && y == other.y;
    }
}
```

Output:

```text
false true
false
```

Notes:
- line 20, hit 1: "equals is given any object. First it checks that o is a Point; if not, they cannot be equal."
- line 24, hit 1: "(Point) o takes o as a Point, so other.x and other.y can be read."
- line 25, hit 1: "Equal means both fields match: 2 == 2 and 3 == 3, so true."
- line 25, hit 2: "s has x 3 and y 2. x == other.x is 2 == 3: false."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 21 steps. Viz: heapGraph, stackFrames. Practises: `toString` called by `+`; a 0 put in front of a number below 10, so it shows two digits.

```java
public class Main {
    public static void main(String[] args) {
        Price a = new Price(305);
        Price b = new Price(1240);
        System.out.println(a + " " + b);
    }
}

class Price {
    int cents;

    Price(int cents) {
        this.cents = cents;
    }

    public String toString() {
        int c = cents % 100;
        if (c < 10) {
            return cents / 100 + ".0" + c;
        }
        return cents / 100 + "." + c;
    }
}
```

Answer: `3.05 12.40`.

Wrong answer 1: `3.5 12.40`. Why: "305 % 100 is 5, below 10, so toString puts .0 in front of it: 3.05." Replay line 19, hit 1.

Wrong answer 2: `305 1240`. Why: "+ with text asks each Price for its text, and toString splits the cents into 3 and 05." Replay line 17, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 20 steps. Viz: heapGraph, stackFrames. Practises: `==` asks whether two arrows point to one object; `equals` compares the fields.

```java
public class Main {
    public static void main(String[] args) {
        Pt a = new Pt(1, 2);
        Pt b = new Pt(1, 2);
        Pt c = a;
        System.out.println((a == b) + " " + a.equals(b) + " " + (a == c));
    }
}

class Pt {
    int x;
    int y;

    Pt(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public boolean equals(Object o) {
        if (!(o instanceof Pt)) {
            return false;
        }
        Pt p = (Pt) o;
        return x == p.x && y == p.y;
    }
}
```

Answer: `false true true`.

Wrong answer 1: `true true true`. Why: "a and b are two objects with equal fields. == asks whether they are one object: false." Replay line 4, hit 1, event New.

Wrong answer 2: `false false true`. Why: "equals compares the fields: x 1 == 1 and y 2 == 2, so it gives back true." Replay line 24, hit 1.

**Trace table**

`t1` · "One row each time line 8 runs. Write i, e and s right after it runs." Rows: each time line 8 runs (`line`) (3 rows, 52 steps). Columns: `i`, `e`, `s`. Given: the first row. Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Pt t = new Pt(1, 2);
        Pt[] ps = {new Pt(2, 1), t, new Pt(1, 2)};
        int eq = 0;
        for (int i = 0; i < 3; i++) {
            boolean e = ps[i].equals(t);
            boolean s = ps[i] == t;
            if (e) {
                eq = eq + 1;
            }
        }
        System.out.println(eq);
    }
}

class Pt {
    int x;
    int y;

    Pt(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public boolean equals(Object o) {
        if (!(o instanceof Pt)) {
            return false;
        }
        Pt p = (Pt) o;
        return x == p.x && y == p.y;
    }
}
```

| i | e | s |
|---|---|---|
| `0` | `false` | `false` |
| `1` | `true` | `true` |
| `2` | `true` | `false` |

Column why: `i`: "i is the box of ps looked at." `e`: "e is true when the fields match t's 1 and 2: boxes 1 and 2." `s`: "s is true only for box 1, which holds t itself. Box 2 is another Pt with the same fields."

**Planted bug (Fix)**

Story: "Two cards are equal when both the rank and the suit match: 7 of hearts equals 7 of hearts, but not 7 of spades." Viz: stackFrames, heapGraph.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Card {
    int rank;
    String suit;

    Card(int rank, String suit) {
        this.rank = rank;
        this.suit = suit;
    }

    public boolean equals(Object o) {
        if (!(o instanceof Card)) {
            return false;
        }
        Card c = (Card) o;
        return rank == c.rank || suit.equals(c.suit);
    }
}
```

Fixed: line 15 (`return rank == c.rank || suit.equals(c.suit);`) becomes `return rank == c.rank && suit.equals(c.suit);`.

The fixed code:

```java
class Card {
    int rank;
    String suit;

    Card(int rank, String suit) {
        this.rank = rank;
        this.suit = suit;
    }

    public boolean equals(Object o) {
        if (!(o instanceof Card)) {
            return false;
        }
        Card c = (Card) o;
        return rank == c.rank && suit.equals(c.suit);
    }
}
```

bugWhy: "|| is true when only one of the two matches, so 7 of spades equalled 7 of hearts. Equal needs both: &&."

Tests:
Fix test 1: `7 hearts, 7 hearts`. Driver:

```java
Card a = new Card(7, "hearts");
Card b = new Card(7, "hearts");
System.out.println(a.equals(b));
```

Expected: `true`.
The planted bug passes this test.

Fix test 2: `7 hearts, 7 spades` [edge: the same rank only]. Driver:

```java
Card a = new Card(7, "hearts");
Card b = new Card(7, "spades");
System.out.println(a.equals(b));
```

Expected: `false`.
The planted bug prints `true`.

Fix test 3: `2 hearts, 9 hearts`. Driver:

```java
Card a = new Card(2, "hearts");
Card b = new Card(9, "hearts");
System.out.println(a.equals(b));
```

Expected: `false`.
The planted bug prints `true`.

**From scratch** (`types`). Viz: stackFrames, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write a class named Time made from an hour and
a minute. Printing it shows 9:05, with two
digits for the minute. Two Times are equal when
the hour and the minute both match.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `new Time(9, 5)` [example]. Driver:

```java
Time t = new Time(9, 5);
System.out.println(t);
```

Expected: `9:05`.

Test 2: `new Time(7, 0)` [edge: minute 0]. Driver:

```java
Time t = new Time(7, 0);
System.out.println(t);
```

Expected: `7:00`.

Test 3: `"at " + new Time(12, 30)`. Driver:

```java
Time t = new Time(12, 30);
System.out.println("at " + t);
```

Expected: `at 12:30`.

Test 4: `9:05 and 9:05`. Driver:

```java
Time a = new Time(9, 5);
Time b = new Time(9, 5);
System.out.println(a.equals(b) + " " + (a == b));
```

Expected: `true false`.

Test 5: `9:05 against 9:06 and 8:05` [edge: one part differs]. Driver:

```java
Time a = new Time(9, 5);
Time b = new Time(9, 6);
Time c = new Time(8, 5);
System.out.println(a.equals(b) + " " + a.equals(c));
```

Expected: `false false`.

Test 6: `a Time against the text "9:05"` [edge: not a Time]. Driver:

```java
Time a = new Time(9, 5);
System.out.println(a.equals("9:05"));
```

Expected: `false`.

Reference solution (the largest run is 29 steps):

```java
class Time {
    int h;
    int m;

    Time(int h, int m) {
        this.h = h;
        this.m = m;
    }

    public String toString() {
        if (m < 10) {
            return h + ":0" + m;
        }
        return h + ":" + m;
    }

    public boolean equals(Object o) {
        if (!(o instanceof Time)) {
            return false;
        }
        Time t = (Time) o;
        return h == t.h && m == t.m;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `no-zero`: line 11: `m < 10` → `m < 0`. Fails tests 1, 2. Why: "A minute below 10 showed one digit: 9:5. Put a 0 in front of a minute below 10."
- `hours-only`: line 22: `h == t.h && m == t.m` → `h == t.h`. Fails test 5. Why: "Only the hours were compared, so 9:05 equalled 9:06. Compare the minutes too."
- `or-not-and`: line 22: `h == t.h && m == t.m` → `h == t.h || m == t.m`. Fails test 5. Why: "|| is true when only one part matches. Equal Times need both parts to match: &&."
- `same-object`: line 22: `return h == t.h && m == t.m;` → `return this == t;`. Fails test 4. Why: "== asks whether they are one object. Two Times made separately can still be equal: compare the fields."

Hint 1: "Store the hour and the minute. toString puts a 0 before a minute below 10. equals first checks that the other object is a Time, takes it as a Time, then compares both fields. Write both with public."

Hint 2 (the worked example): "new Time with 9 and 5: the minute 5 is below 10, so toString gives back 9, then :0, then 5: 9:05. Another Time with 9 and 5 is equal: 9 matches 9 and 5 matches 5."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `public String toString()`, used by `println` and by `+` | w1, w2, p1 |
| a 0 in front of a number below 10 | p1 (`3.05`) |
| `public boolean equals(Object o)` with its two first lines, then comparing both fields with `&&` | w3, p2, the Trace, the Fix (`||` let one match be enough) |
| `==` on objects asks whether they are one object, not whether their fields match | w2, p2, the Trace (`s`) |
| an object that is not of the class is never equal | w3 (the first check), the Fix code |

---

### Day 114 · `java-s08-l08` · Inheritance

- **Concept.** `class Dog extends Animal` makes Dog a kind of Animal: a Dog object has Animal's fields and methods, plus anything Dog adds. Dog's constructor starts with `super(...)`, which runs Animal's constructor with those values, so the Animal part is set up first. With several levels, the top class's constructor runs first. A method of Dog can use the fields it got from Animal as if they were its own.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: `extends`, a subclass, inherited fields and methods, `super(...)`, the order constructors run in, a field declared again in a subclass. Known: constructors and `this(...)` (Day 109), instance methods (Day 108).
- **Warm-up.** `java-s08-l05` item `p1` (Day 111: one static field changed through every object; an instance field per object).

**Watch**

Watch 1 · `w1` · A Dog is an Animal, with more (14 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Dog d = new Dog("Rex");
        System.out.println(d.name + " " + d.legs);
        d.bark();
    }
}

class Animal {
    String name;
    int legs = 4;

    Animal(String name) {
        this.name = name;
    }
}

class Dog extends Animal {
    Dog(String name) {
        super(name);
    }

    void bark() {
        System.out.println(name + " says woof");
    }
}
```

Output:

```text
Rex 4
Rex says woof
```

Notes:
- line 3, hit 1, event New: "Dog extends Animal: a Dog object has Animal's fields, name and legs."
- line 13, hit 1: "super(name) in Dog's constructor runs Animal's constructor with "Rex": Animal's part is set up first."
- line 24, hit 1: "bark is Dog's own method. It uses name, a field Dog got from Animal."

Watch 2 · `w2` · One change: each constructor prints, to show the order (12 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Dog d = new Dog("Rex");
        System.out.println(d.name);
    }
}

class Animal {
    String name;

    Animal(String name) {
        this.name = name;
        System.out.println("Animal part");
    }
}

class Dog extends Animal {
    Dog(String name) {
        super(name);
        System.out.println("Dog part");
    }
}
```

Output:

```text
Animal part
Dog part
Rex
```

Notes:
- line 18, hit 1: "new Dog runs Dog's constructor, and its first line is super(name)."
- line 13, hit 1: "Animal's constructor runs to its end first."
- line 20, hit 1: "Then Dog's constructor goes on after super."

Watch 3 · `w3` · Two kinds share one parent's method (23 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Cat c = new Cat("Tom");
        Fish f = new Fish("Nemo");
        System.out.println(c.hello() + ", " + c.lives);
        System.out.println(f.hello());
    }
}

class Animal {
    String name;

    Animal(String name) {
        this.name = name;
    }

    String hello() {
        return "I am " + name;
    }
}

class Cat extends Animal {
    int lives = 9;

    Cat(String name) {
        super(name);
    }
}

class Fish extends Animal {
    Fish(String name) {
        super(name);
    }
}
```

Output:

```text
I am Tom, 9
I am Nemo
```

Notes:
- line 17, hit 1: "Cat has no hello of its own. It got Animal's hello, which runs on the Cat."
- line 23, hit 1: "lives is a field only Cat adds. A Fish has no lives."
- line 18, hit 2: "Fish got the same hello. Here name is the Fish's: Nemo."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 14 steps. Viz: stackFrames. Practises: with three levels, `super()` runs first, so the top class's constructor prints first.

```java
public class Main {
    public static void main(String[] args) {
        C c = new C();
        System.out.println();
    }
}

class A {
    A() {
        System.out.print("A");
    }
}

class B extends A {
    B() {
        super();
        System.out.print("B");
    }
}

class C extends B {
    C() {
        super();
        System.out.print("C");
    }
}
```

Answer: `ABC`.

Wrong answer 1: `CBA`. Why: "C's constructor runs super() before its own print, and so does B's. A prints first, then B, then C." Replay line 10, hit 1.

Wrong answer 2: `C`. Why: "super() runs the parent's constructor, so B's and A's constructors run too, and each prints." Replay line 17, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 16 steps. Viz: heapGraph, stackFrames. Practises: `super(side)` passes a value to the parent's constructor; a subclass method uses an inherited field and an inherited method.

```java
public class Main {
    public static void main(String[] args) {
        Cube c = new Cube(3);
        System.out.println(c.area() + " " + c.volume());
    }
}

class Square {
    int side;

    Square(int side) {
        this.side = side;
    }

    int area() {
        return side * side;
    }
}

class Cube extends Square {
    Cube(int side) {
        super(side);
    }

    int volume() {
        return area() * side;
    }
}
```

Answer: `9 27`.

Wrong answer 1: `0 0`. Why: "super(side) passes 3 to Square's constructor, which stores it in side, a field the Cube has." Replay line 12, hit 1.

Wrong answer 2: `9 9`. Why: "volume takes area(), which is 9, and multiplies it by side, 3: 27." Replay line 26, hit 1.

**Trace table**

`t1` · "One row each time line 6 runs. Write i and total right after it runs." Rows: each time line 6 runs (`line`) (4 rows, 46 steps). Columns: `i`, `total`. Given: the first row. Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        int total = 0;
        for (int i = 1; i <= 4; i++) {
            Kid k = new Kid(i * 10);
            total = total + k.price;
        }
        System.out.println(total);
    }
}

class Ticket {
    int price;

    Ticket(int price) {
        this.price = price;
    }
}

class Kid extends Ticket {
    Kid(int full) {
        super(full * 3 / 4);
    }
}
```

| i | total |
|---|---|
| `1` | `7` |
| `2` | `22` |
| `3` | `44` |
| `4` | `74` |

Column why: `i`: "i counts the kids: 1 to 4." `total`: "Each Kid passes full * 3 / 4 to Ticket. Multiply first, then divide, and the remainder is dropped: 30 * 3 / 4 is 22."

**Planted bug (Fix)**

Story: "A Cat is an Animal with a name. meow() should give back the name and says meow: Tom says meow." Viz: heapGraph, stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Animal {
    String name;

    Animal(String name) {
        this.name = name;
    }
}

class Cat extends Animal {
    String name;

    Cat(String name) {
        super(name);
    }

    String meow() {
        return name + " says meow";
    }
}
```

Fixed: line 10 (`String name;`) is removed.

The fixed code:

```java
class Animal {
    String name;

    Animal(String name) {
        this.name = name;
    }
}

class Cat extends Animal {

    Cat(String name) {
        super(name);
    }

    String meow() {
        return name + " says meow";
    }
}
```

bugWhy: "Cat declared a second name, which hides Animal's. super stored Tom in Animal's name; Cat's stayed null. Cat already has name."

Tests:
Fix test 1: `new Cat("Tom").meow()`. Driver:

```java
Cat c = new Cat("Tom");
System.out.println(c.meow());
```

Expected: `Tom says meow`.
The planted bug prints `null says meow`.

Fix test 2: `new Cat("Kit").name`. Driver:

```java
Cat c = new Cat("Kit");
System.out.println(c.name);
```

Expected: `Kit`.
The planted bug prints `null`.

Fix test 3: `an Animal named Rex` [edge: no Cat]. Driver:

```java
Animal a = new Animal("Rex");
System.out.println(a.name);
```

Expected: `Rex`.
The planted bug passes this test.

**From scratch** (`types`). Viz: stackFrames, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write a class named Item made from a name and a
price, and a class named Sale that extends Item,
made from a name, a price and a percent off.
Sale's method saved gives back the money saved.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `new Sale("hat", 200, 25)` [example]. Driver:

```java
Sale s = new Sale("hat", 200, 25);
System.out.println(s.name + " " + s.saved());
```

Expected: `hat 50`.

Test 2: `new Sale("pen", 90, 0)` [edge: nothing off]. Driver:

```java
Sale s = new Sale("pen", 90, 0);
System.out.println(s.name + " " + s.saved());
```

Expected: `pen 0`.

Test 3: `new Sale("cap", 150, 10)`. Driver:

```java
Sale s = new Sale("cap", 150, 10);
System.out.println(s.price + " " + s.saved());
```

Expected: `150 15`.

Test 4: `new Sale("mug", 99, 50)` [edge: the remainder is dropped]. Driver:

```java
Sale s = new Sale("mug", 99, 50);
System.out.println(s.saved());
```

Expected: `49`.

Test 5: `new Item("box", 30)` [edge: an Item, not a Sale]. Driver:

```java
Item i = new Item("box", 30);
System.out.println(i.name + " " + i.price);
```

Expected: `box 30`.

Test 6: `new Sale("gift", 40, 100)` [edge: all of it off]. Driver:

```java
Sale s = new Sale("gift", 40, 100);
System.out.println(s.saved());
```

Expected: `40`.

Reference solution (the largest run is 14 steps):

```java
class Item {
    String name;
    int price;

    Item(String name, int price) {
        this.name = name;
        this.price = price;
    }
}

class Sale extends Item {
    int percent;

    Sale(String name, int price, int percent) {
        super(name, price);
        this.percent = percent;
    }

    int saved() {
        return price * percent / 100;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `divides-first`: line 20: `price * percent / 100` → `percent / 100 * price`. Fails tests 1, 3, 4. Why: "percent / 100 is 0 for any percent below 100: whole numbers drop the remainder. Multiply first, then divide."
- `gives-pays`: line 20: `price * percent / 100` → `price - price * percent / 100`. Fails tests 1, 2, 3, 4, 6. Why: "That is what the buyer pays. saved is the part taken off: price * percent / 100."
- `percent-not-set`: line 16: `this.percent = percent;` removed. Fails tests 1, 3, 4, 6. Why: "percent was never stored, so it stayed 0 and nothing was saved. Store it after super."
- `wrong-to-super`: line 15: `super(name, price);` → `super(name, percent);`. Fails tests 1, 3, 4, 6. Why: "super passes values to Item's constructor in its order: the name, then the price."

Hint 1: "Item stores the name and the price. Sale's constructor passes the name and the price on with super, then stores the percent. saved multiplies the price by the percent, then divides by 100."

Hint 2 (the worked example): "A hat at 200 with 25 percent off: super stores hat and 200 in the Item part, and 25 is stored in Sale. saved: 200 times 25 is 5000, divided by 100 is 50."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `class Sale extends Item`: a Sale has Item's fields | w1, w3, p2 (`Cube` uses `side`), the Fix (declaring the field again hides it) |
| `super(...)` on the first line passes values to the parent's constructor, then the subclass stores its own | w1, w2, p2 (`super(side)`), the Trace (`super(full * 3 / 4)`) |
| a subclass method uses an inherited field | w1 (`bark`), p2 (`volume`), the Fix (`meow`) |
| multiply first, then divide, with whole numbers | the Trace (`full * 3 / 4`) |

---

### Day 115 · `java-s08-l09` · Overriding and polymorphism

- **Concept.** A subclass can write its own version of a parent's method, with the same name and parameters: it overrides it, and `@Override` above it asks Java to check that a parent's method of that name exists. A variable of the parent's type can hold a subclass object. When a method is called, the object decides which version runs, not the variable's type. `super.sound()` inside the override runs the parent's version, so the subclass can build on it.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: overriding, `@Override`, a parent-type variable holding a subclass object, the object deciding which method runs, `super.method()`. Known: `extends` and `super(...)` (Day 114), arrays of objects (Day 113's trace).
- **Warm-up.** `java-s08-l08` item `p1` (Day 114: with three levels, the top class's constructor runs first).

**Watch**

Watch 1 · `w1` · A Dog's own version of sound (11 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Animal a = new Animal();
        Dog d = new Dog();
        System.out.println(a.sound() + " " + d.sound());
    }
}

class Animal {
    String sound() {
        return "hm";
    }
}

class Dog extends Animal {
    @Override
    String sound() {
        return "woof";
    }
}
```

Output:

```text
hm woof
```

Notes:
- line 10, hit 1: "a is a plain Animal, so Animal's sound runs."
- line 17, hit 1: "d is a Dog, and Dog writes its own sound: it overrides Animal's. @Override asks Java to check that."
- line 18, hit 1: "So for the Dog, sound gives back woof."

Watch 2 · `w2` · One change: an Animal variable that holds a Dog (11 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Animal a = new Animal();
        Animal d = new Dog();
        System.out.println(a.sound() + " " + d.sound());
    }
}

class Animal {
    String sound() {
        return "hm";
    }
}

class Dog extends Animal {
    @Override
    String sound() {
        return "woof";
    }
}
```

Output:

```text
hm woof
```

Notes:
- line 4, hit 1: "A Dog is an Animal, so an Animal variable can hold it."
- line 17, hit 1: "d's type is Animal, but the object is a Dog. The object decides: Dog's sound runs."

Watch 3 · `w3` · super runs the parent's version (9 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Animal d = new Dog();
        System.out.println(d.sound());
    }
}

class Animal {
    String sound() {
        return "hm";
    }
}

class Dog extends Animal {
    @Override
    String sound() {
        return super.sound() + " woof";
    }
}
```

Output:

```text
hm woof
```

Notes:
- line 16, hit 1: "Dog's sound runs, because the object is a Dog."
- line 9, hit 1: "super.sound() runs Animal's version, inside Dog's, and gives back hm."
- line 17, hit 1: "Dog's version adds to what the parent gave: hm woof."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 11 steps. Viz: heapGraph, stackFrames. Practises: the object decides which version runs; a subclass that does not override uses the parent's version.

```java
public class Main {
    public static void main(String[] args) {
        Shape a = new Circle();
        Shape b = new Square();
        System.out.println(a.name() + " " + b.name());
    }
}

class Shape {
    String name() {
        return "shape";
    }
}

class Circle extends Shape {
    @Override
    String name() {
        return "circle";
    }
}

class Square extends Shape {
}
```

Answer: `circle shape`.

Wrong answer 1: `shape shape`. Why: "a's type is Shape, but the object is a Circle, and the object decides: Circle's name runs." Replay line 17, hit 1.

Wrong answer 2: `circle square`. Why: "Square writes no name of its own, so it uses Shape's: shape." Replay line 11, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 11 steps. Viz: stackFrames. Practises: `super.value()` runs the parent's version, and the override builds on it; over three levels.

```java
public class Main {
    public static void main(String[] args) {
        Base b = new Most();
        System.out.println(b.value());
    }
}

class Base {
    int value() {
        return 10;
    }
}

class More extends Base {
    @Override
    int value() {
        return super.value() + 5;
    }
}

class Most extends More {
    @Override
    int value() {
        return super.value() * 2;
    }
}
```

Answer: `30`.

Wrong answer 1: `20`. Why: "super.value() in Most runs More's value, which adds 5 to Base's 10 first: 15 * 2." Replay line 17, hit 1.

Wrong answer 2: `10`. Why: "b's type is Base, but the object is a Most, so Most's value runs." Replay line 23, hit 1.

**Trace table**

`t1` · "One row each time line 7 runs. Write i, p and sum right after it runs." Rows: each time line 7 runs (`line`) (4 rows, 39 steps). Columns: `i`, `p`, `sum`. Given: the first row. Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Ticket[] t = {new Ticket(), new Child(), new Ticket(), new Child()};
        int sum = 0;
        for (int i = 0; i < 4; i++) {
            int p = t[i].price();
            sum = sum + p;
        }
        System.out.println(sum);
    }
}

class Ticket {
    int price() {
        return 8;
    }
}

class Child extends Ticket {
    @Override
    int price() {
        return super.price() / 2;
    }
}
```

| i | p | sum |
|---|---|---|
| `0` | `8` | `8` |
| `1` | `4` | `12` |
| `2` | `8` | `20` |
| `3` | `4` | `24` |

Column why: `i`: "i is the box of t used." `p`: "Each object decides: a Child's price is half of Ticket's 8." `sum`: "sum adds each price: 8, 4, 8, 4."

**Planted bug (Fix)**

Story: "A Puppy describes itself as a Dog does, then adds young: Rex the dog, young." Viz: stackFrames, heapGraph.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Dog {
    String name;

    Dog(String name) {
        this.name = name;
    }

    String describe() {
        return name + " the dog";
    }
}

class Puppy extends Dog {
    Puppy(String name) {
        super(name);
    }

    @Override
    String describe() {
        return name + ", young";
    }
}
```

Fixed: line 20 (`return name + ", young";`) becomes `return super.describe() + ", young";`.

The fixed code:

```java
class Dog {
    String name;

    Dog(String name) {
        this.name = name;
    }

    String describe() {
        return name + " the dog";
    }
}

class Puppy extends Dog {
    Puppy(String name) {
        super(name);
    }

    @Override
    String describe() {
        return super.describe() + ", young";
    }
}
```

bugWhy: "Puppy's describe replaced Dog's, so the dog part was lost. super.describe() runs Dog's version to build on."

Tests:
Fix test 1: `new Puppy("Rex").describe()`. Driver:

```java
Puppy p = new Puppy("Rex");
System.out.println(p.describe());
```

Expected: `Rex the dog, young`.
The planted bug prints `Rex, young`.

Fix test 2: `new Dog("Max").describe()` [edge: a Dog, not a Puppy]. Driver:

```java
Dog d = new Dog("Max");
System.out.println(d.describe());
```

Expected: `Max the dog`.
The planted bug passes this test.

Fix test 3: `a Puppy in a Dog variable`. Driver:

```java
Dog d = new Puppy("Bo");
System.out.println(d.describe());
```

Expected: `Bo the dog, young`.
The planted bug prints `Bo, young`.

**From scratch** (`types`). Viz: stackFrames, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write a class named Worker made from the hours
worked: its method pay gives back 20 for each
hour. A class named Boss extends Worker: a
Boss's pay is a Worker's pay plus 100.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `new Boss(8).pay()` [example]. Driver:

```java
Boss b = new Boss(8);
System.out.println(b.pay());
```

Expected: `260`.

Test 2: `new Worker(8).pay()`. Driver:

```java
Worker w = new Worker(8);
System.out.println(w.pay());
```

Expected: `160`.

Test 3: `new Boss(0).pay()` [edge: no hours]. Driver:

```java
Boss b = new Boss(0);
System.out.println(b.pay());
```

Expected: `100`.

Test 4: `a Boss in a Worker variable` [edge: the variable's type is Worker]. Driver:

```java
Worker w = new Boss(5);
System.out.println(w.pay());
```

Expected: `200`.

Test 5: `a Worker and a Boss`. Driver:

```java
Worker a = new Worker(3);
Worker b = new Boss(3);
System.out.println(a.pay() + " " + b.pay());
```

Expected: `60 160`.

Reference solution (the largest run is 21 steps):

```java
class Worker {
    int hours;

    Worker(int hours) {
        this.hours = hours;
    }

    int pay() {
        return hours * 20;
    }
}

class Boss extends Worker {
    Boss(int hours) {
        super(hours);
    }

    @Override
    int pay() {
        return super.pay() + 100;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `bonus-only`: line 20: `return super.pay() + 100;` → `return 100;`. Fails tests 1, 4, 5. Why: "A Boss got only the 100. A Boss's pay is a Worker's pay plus 100: super.pay() + 100."
- `other-name`: line 18: `@Override` removed; line 19: `int pay() {` → `int bossPay() {`. Fails tests 1, 3, 4, 5. Why: "Boss's method had another name, so it did not override pay: a Boss got a Worker's pay, with no 100."
- `bonus-in-worker`: line 9: `return hours * 20;` → `return hours * 20 + 100;`. Fails tests 1, 2, 3, 4, 5. Why: "Every Worker got 100 more, and a Boss 200 more. Only a Boss adds 100, on top of a Worker's pay."

Hint 1: "Worker stores the hours, and pay gives back the hours times 20. Boss passes the hours on with super, and overrides pay: Worker's pay through super.pay(), plus 100."

Hint 2 (the worked example): "A Boss with 8 hours: Boss's pay runs, because the object is a Boss. super.pay() runs Worker's pay: 8 times 20 is 160. Plus 100 is 260."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| overriding a parent's method with `@Override`, same name and parameters | w1, p1, the Trace (`Child`), the Fix |
| `super.pay()` inside the override, to build on the parent's version | w3, p2 (`super.value() + 5`), the Trace (`super.price() / 2`), the Fix (`super.describe()`) |
| the object decides which version runs, even in a parent-type variable | w2, p1, p2, the Trace, the Fix (test 3) |
| `super(hours)` to pass the constructor's value on | plain use of Day 114 |

---

### Day 116 · `java-s08-l10` · Casting objects

- **Concept.** A Bird fits in an Animal variable (an upcast, done without writing anything), but through that variable only Animal's methods can be called: `a.wings()` does not compile. A cast, `(Bird) a`, says "this Animal is a Bird" and gives a Bird-type arrow to the same object: no new object is made. If the object is not a Bird, the cast stops the run with ClassCastException. `a instanceof Bird` asks first: true when the object is a Bird or a subclass of Bird, and false for `null`.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: upcasts, downcasts, ClassCastException, `instanceof` before a cast, `instanceof` on `null`. Known: the fixed first lines of `equals` (Day 113), parent-type variables (Day 115).
- **Warm-up.** `java-s08-l07` item `p2` (Day 113: `==` asks whether two arrows point to one object; `equals` compares the fields).

**Watch**

Watch 1 · `w1` · From Animal back to Bird with a cast (11 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Animal a = new Bird();
        System.out.println(a.legs());
        Bird b = (Bird) a;
        System.out.println(b.wings());
    }
}

class Animal {
    int legs() {
        return 4;
    }
}

class Bird extends Animal {
    @Override
    int legs() {
        return 2;
    }

    int wings() {
        return 2;
    }
}
```

Output:

```text
2
2
```

Notes:
- line 3, hit 1: "A Bird fits in an Animal variable: every Bird is an Animal."
- line 4, hit 1: "Through the Animal variable a, only Animal's methods can be called: a.wings() would not compile."
- line 5, hit 1: "(Bird) a gives a Bird arrow to the same object. No new Bird is made: a and b point to one."

Watch 2 · `w2` · One change: the Animal is a Dog (8 steps; `ends`: `crash:ClassCastException`). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Animal a = new Dog();
        System.out.println(a.legs());
        Bird b = (Bird) a;
        System.out.println(b.wings());
    }
}

class Animal {
    int legs() {
        return 4;
    }
}

class Dog extends Animal {
}

class Bird extends Animal {
    @Override
    int legs() {
        return 2;
    }

    int wings() {
        return 2;
    }
}
```

Output, then the crash:

```text
4
```

It stops with `ClassCastException` on line 5. Only the type is compared with the JDK: the interpreter words its own message (`INTERPRETER_SPEC.md` section 7).

Notes:
- line 4, hit 1: "The Dog has no legs of its own, so Animal's legs runs: 4."
- line 5, hit 1, event Throw: "The cast says a is a Bird, but the object is a Dog. The run stops with ClassCastException."

Watch 3 · `w3` · instanceof asks before the cast (20 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Animal[] zoo = {new Bird(), new Dog()};
        for (int i = 0; i < 2; i++) {
            if (zoo[i] instanceof Bird) {
                Bird b = (Bird) zoo[i];
                System.out.println("wings " + b.wings());
            } else {
                System.out.println("legs " + zoo[i].legs());
            }
        }
    }
}

class Animal {
    int legs() {
        return 4;
    }
}

class Dog extends Animal {
}

class Bird extends Animal {
    int wings() {
        return 2;
    }
}
```

Output:

```text
wings 2
legs 4
```

Notes:
- line 5, hit 1: "instanceof asks whether the object is a Bird. Box 0 holds a Bird: true."
- line 6, hit 1: "Only now is the cast safe: it was checked first."
- line 5, hit 2: "Box 1 holds a Dog: false, so there is no cast, and no crash."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`; 10 steps. Viz: heapGraph, stackFrames. Practises: the object decides which method runs; a cast gives another arrow to the same object.

```java
public class Main {
    public static void main(String[] args) {
        Animal a = new Bird();
        Bird b = (Bird) a;
        System.out.println(a.legs() + " " + b.wings() + " " + (a == b));
    }
}

class Animal {
    int legs() {
        return 4;
    }
}

class Bird extends Animal {
    @Override
    int legs() {
        return 2;
    }

    int wings() {
        return 2;
    }
}
```

Answer: `2 2 true`.

Wrong answer 1: `4 2 true`. Why: "a's type is Animal, but the object is a Bird, and the object decides: Bird's legs gives 2." Replay line 18, hit 1.

Wrong answer 2: `2 2 false`. Why: "A cast makes no new object. b is another arrow to the same Bird, so a == b is true." Replay line 4, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`, `warmupOk: true`; 8 steps. Viz: heapGraph. Practises: `instanceof` is true for the object's class and every class above it, and false for another branch.

```java
public class Main {
    public static void main(String[] args) {
        A x = new B();
        boolean isA = x instanceof A;
        boolean isB = x instanceof B;
        boolean isC = x instanceof C;
        System.out.println(isA + " " + isB + " " + isC);
    }
}

class A {
}

class B extends A {
}

class C extends A {
}
```

Answer: `true true false`.

Wrong answer 1: `false true false`. Why: "A B is also an A, because B extends A. So x instanceof A is true." Replay line 4, hit 1.

Wrong answer 2: `true false false`. Why: "instanceof looks at the object, not at the variable's type. The object is a B." Replay line 5, hit 1.

**Trace table**

`t1` · "One row each time line 10 runs. Write i, birds and legs right after it runs." Rows: each time line 10 runs (`line`) (4 rows, 38 steps). Columns: `i`, `birds`, `legs`. Given: the first row. Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Animal[] zoo = {new Bird(), new Dog(), new Bird(), new Dog()};
        int birds = 0;
        int legs = 0;
        for (int i = 0; i < 4; i++) {
            if (zoo[i] instanceof Bird) {
                birds = birds + 1;
            }
            legs = legs + zoo[i].legs();
        }
        System.out.println(birds + " " + legs);
    }
}

class Animal {
    int legs() {
        return 4;
    }
}

class Dog extends Animal {
}

class Bird extends Animal {
    @Override
    int legs() {
        return 2;
    }
}
```

| i | birds | legs |
|---|---|---|
| `0` | `1` | `2` |
| `1` | `1` | `6` |
| `2` | `2` | `8` |
| `3` | `2` | `12` |

Column why: `i`: "i is the box of zoo looked at." `birds`: "instanceof is true for boxes 0 and 2, which hold Birds." `legs`: "Each object decides: a Bird's legs gives 2, a Dog uses Animal's 4."

**Planted bug (Fix)**

Story: "play(a) should give back fetch when a is a Dog, and rest for any other Animal, or for null." Viz: stackFrames, heapGraph.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Animal {
}

class Dog extends Animal {
    String fetch() {
        return "fetch";
    }
}

class Park {
    static String play(Animal a) {
        if (a != null) {
            Dog d = (Dog) a;
            return d.fetch();
        }
        return "rest";
    }
}
```

Fixed: line 12 (`if (a != null) {`) becomes `if (a instanceof Dog) {`.

The fixed code:

```java
class Animal {
}

class Dog extends Animal {
    String fetch() {
        return "fetch";
    }
}

class Park {
    static String play(Animal a) {
        if (a instanceof Dog) {
            Dog d = (Dog) a;
            return d.fetch();
        }
        return "rest";
    }
}
```

bugWhy: "Not null does not mean a Dog: the cast stopped on a plain Animal. Ask a instanceof Dog; it is false for null too."

Tests:
Fix test 1: `Park.play(new Dog())`. Driver:

```java
System.out.println(Park.play(new Dog()));
```

Expected: `fetch`.
The planted bug passes this test.

Fix test 2: `Park.play(new Animal())` [edge: an Animal that is not a Dog]. Driver:

```java
System.out.println(Park.play(new Animal()));
```

Expected: `rest`.
The planted bug stops with `ClassCastException`.

Fix test 3: `Park.play(null)` [edge: null]. Driver:

```java
System.out.println(Park.play(null));
```

Expected: `rest`.
The planted bug passes this test.

**From scratch** (`types`). Viz: stackFrames, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write a class Shape, and a class Rect extending
it, made from a width and a height. Shape.kind
gives back square for a Rect with equal sides,
2x3 for a 2 by 3 Rect, and shape for the rest.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `Shape.kind(new Rect(2, 3))` [example]. Driver:

```java
System.out.println(Shape.kind(new Rect(2, 3)));
```

Expected: `2x3`.

Test 2: `Shape.kind(new Rect(4, 4))`. Driver:

```java
System.out.println(Shape.kind(new Rect(4, 4)));
```

Expected: `square`.

Test 3: `Shape.kind(new Shape())` [edge: a Shape that is not a Rect]. Driver:

```java
System.out.println(Shape.kind(new Shape()));
```

Expected: `shape`.

Test 4: `Shape.kind(null)` [edge: null]. Driver:

```java
System.out.println(Shape.kind(null));
```

Expected: `shape`.

Test 5: `a Rect in a Shape variable`. Driver:

```java
Shape s = new Rect(5, 1);
System.out.println(Shape.kind(s));
```

Expected: `5x1`.

Reference solution (the largest run is 14 steps):

```java
class Shape {
    static String kind(Shape s) {
        if (s instanceof Rect) {
            Rect r = (Rect) s;
            if (r.w == r.h) {
                return "square";
            }
            return r.w + "x" + r.h;
        }
        return "shape";
    }
}

class Rect extends Shape {
    int w;
    int h;

    Rect(int w, int h) {
        this.w = w;
        this.h = h;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `all-square`: line 5: `r.w == r.h` → `r.w >= r.h`. Fails test 5. Why: "A Rect wider than it is high came back as a square. Only equal sides make a square."
- `height-first`: line 8: `r.w + "x" + r.h` → `r.h + "x" + r.w`. Fails tests 1, 5. Why: "The width comes first: a Rect 2 wide and 3 high is 2x3."
- `w-not-stored`: line 19: `this.w = w;` → `w = w;`. Fails tests 1, 2, 5. Why: "w = w copies the parameter into itself, so the field w stayed 0. Store it with this.w."

Hint 1: "In kind, ask whether s is a Rect with instanceof. If it is, cast it to a Rect and compare w and h. A Shape that is not a Rect, or null, gives shape."

Hint 2 (the worked example): "kind of a Rect 2 by 3: s instanceof Rect is true, so take it as a Rect r. r.w is 2 and r.h is 3, not equal, so give back 2, then x, then 3: 2x3."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| `instanceof` before a cast, so the cast never fails | w3, the Fix (`a instanceof Dog`) |
| a cast `(Rect) s` to use the subclass's fields | w1, p1, the Fix (`(Dog) a`) |
| `instanceof` is false for `null` and for an object of another class | p2, the Fix (tests 2 and 3) |
| a subclass object in a parent-type variable | w1, p1, the Trace |
| text made from two numbers, such as 2x3 | plain use (Day 61, `2/3`) |

---

### Day 117 · `java-s08-l11` · Abstract classes

- **Concept.** An `abstract` class is a parent that is never made on its own: `new Shape()` does not compile. It can list an `abstract` method, with no body, that every subclass must write. Its other methods can call that abstract method: when one runs on a Sq, the call goes to Sq's version. So the parent holds what all its subclasses share, and each subclass fills in only the part that differs. An abstract class can still have fields and a constructor, which subclasses run with `super(...)`.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: `abstract` classes, `abstract` methods, a parent's method that calls an abstract method. Known: overriding, `@Override` and the object deciding which version runs (Day 115), `super(...)` (Day 114).
- **Warm-up.** `java-s08-l09` item `p1` (Day 115: the object decides which version runs; a subclass that does not override uses the parent's version).

**Watch**

Watch 1 · `w1` · A parent that leaves one method to its subclasses (12 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Shape a = new Sq(3);
        System.out.println(a.describe());
    }
}

abstract class Shape {
    abstract int area();

    String describe() {
        return "area " + area();
    }
}

class Sq extends Shape {
    int s;

    Sq(int s) {
        this.s = s;
    }

    @Override
    int area() {
        return s * s;
    }
}
```

Output:

```text
area 9
```

Notes:
- line 3, hit 1, event New: "Shape is abstract: new Shape() would not compile. A Sq is a Shape, so it can be made."
- line 11, hit 1: "describe is Shape's method. It calls area(), which Shape lists but leaves to each subclass."
- line 24, hit 1: "The object is a Sq, so Sq's area runs: 3 * 3."

Watch 2 · `w2` · One change: a second subclass (24 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Shape[] all = {new Sq(3), new Unit()};
        for (int i = 0; i < 2; i++) {
            System.out.println(all[i].describe());
        }
    }
}

abstract class Shape {
    abstract int area();

    String describe() {
        return "area " + area();
    }
}

class Sq extends Shape {
    int s;

    Sq(int s) {
        this.s = s;
    }

    @Override
    int area() {
        return s * s;
    }
}

class Unit extends Shape {
    @Override
    int area() {
        return 1;
    }
}
```

Output:

```text
area 9
area 1
```

Notes:
- line 13, hit 2: "The same describe runs for the Unit. Only area differs."
- line 33, hit 1: "This time area() goes to Unit's version: 1."

Watch 3 · `w3` · An abstract class with a field and a constructor (14 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Pet p = new Cat("Tom");
        System.out.println(p.speak());
    }
}

abstract class Pet {
    String name;

    Pet(String name) {
        this.name = name;
    }

    abstract String sound();

    String speak() {
        return name + ": " + sound();
    }
}

class Cat extends Pet {
    Cat(String name) {
        super(name);
    }

    @Override
    String sound() {
        return "meow";
    }
}
```

Output:

```text
Tom: meow
```

Notes:
- line 11, hit 1: "An abstract class can have fields and a constructor. Cat's super(name) runs it."
- line 18, hit 1: "speak joins the name, kept by Pet, and the sound, which comes from Cat."
- line 28, hit 1: "sound is abstract in Pet, so every subclass must write it, or it does not compile."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 19 steps. Viz: stackFrames. Practises: a parent's method calls an abstract method, and each object's own version runs.

```java
public class Main {
    public static void main(String[] args) {
        Bird a = new Owl();
        Bird b = new Cuckoo();
        System.out.println(a.song() + " " + b.song());
    }
}

abstract class Bird {
    abstract String call();

    String song() {
        return call() + call();
    }
}

class Owl extends Bird {
    @Override
    String call() {
        return "hoo";
    }
}

class Cuckoo extends Bird {
    @Override
    String call() {
        return "qu";
    }
}
```

Answer: `hoohoo ququ`.

Wrong answer 1: `hoo qu`. Why: "song calls call() twice and joins the two: hoo and hoo make hoohoo." Replay line 13, hit 1.

Wrong answer 2: `hoohoo hoohoo`. Why: "b is a Cuckoo, so call() inside b's song runs Cuckoo's call: qu." Replay line 27, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w3`; 25 steps. Viz: heapGraph, stackFrames. Practises: a parent's method works out a fixed part plus a count times the value its subclass gives.

```java
public class Main {
    public static void main(String[] args) {
        Box a = new Books(4);
        Box b = new Books(0);
        System.out.println(a.weight() + " " + b.weight());
    }
}

abstract class Box {
    int items;

    Box(int items) {
        this.items = items;
    }

    abstract int each();

    int weight() {
        return 2 + items * each();
    }
}

class Books extends Box {
    Books(int n) {
        super(n);
    }

    @Override
    int each() {
        return 3;
    }
}
```

Answer: `14 2`.

Wrong answer 1: `12 0`. Why: "weight adds the box's own 2: 2 + 4 * 3 is 14, and an empty box still weighs 2." Replay line 19, hit 1.

Wrong answer 2: `18 6`. Why: "* comes before +: 4 * 3 is 12, then 2 + 12 is 14. With 0 books, 0 * 3 is 0, plus 2." Replay line 19, hit 2.

**Trace table**

`t1` · "One row each time line 7 runs. Write i, v and sum right after it runs." Rows: each time line 7 runs (`line`) (4 rows, 35 steps). Columns: `i`, `v`, `sum`. Given: the first row. Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Coin[] c = {new Small(), new Big(), new Big(), new Small()};
        int sum = 0;
        for (int i = 0; i < 4; i++) {
            int v = c[i].value();
            sum = sum + v;
        }
        System.out.println(sum);
    }
}

abstract class Coin {
    abstract int value();
}

class Small extends Coin {
    @Override
    int value() {
        return 2;
    }
}

class Big extends Coin {
    @Override
    int value() {
        return 5;
    }
}
```

| i | v | sum |
|---|---|---|
| `0` | `2` | `2` |
| `1` | `5` | `7` |
| `2` | `5` | `12` |
| `3` | `2` | `14` |

Column why: `i`: "i is the box of c used." `v`: "Coin's value is abstract; each object's own version gives 2 or 5." `sum`: "sum adds each value: 2, 5, 5, 2."

**Planted bug (Fix)**

Story: "describe should give back the size and the area of the shape it runs on: a Tri of size 4 has area 8." Viz: stackFrames, heapGraph.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
abstract class Shape {
    int size;

    Shape(int size) {
        this.size = size;
    }

    abstract int area();

    String describe() {
        return "size " + size + ", area " + size * size;
    }
}

class Square extends Shape {
    Square(int size) {
        super(size);
    }

    @Override
    int area() {
        return size * size;
    }
}

class Tri extends Shape {
    Tri(int size) {
        super(size);
    }

    @Override
    int area() {
        return size * size / 2;
    }
}
```

Fixed: line 11 (`return "size " + size + ", area " + size * size;`) becomes `return "size " + size + ", area " + area();`.

The fixed code:

```java
abstract class Shape {
    int size;

    Shape(int size) {
        this.size = size;
    }

    abstract int area();

    String describe() {
        return "size " + size + ", area " + area();
    }
}

class Square extends Shape {
    Square(int size) {
        super(size);
    }

    @Override
    int area() {
        return size * size;
    }
}

class Tri extends Shape {
    Tri(int size) {
        super(size);
    }

    @Override
    int area() {
        return size * size / 2;
    }
}
```

bugWhy: "size * size is a square's area, worked out in Shape for every shape. area() runs the object's own version: a Tri's gives 8."

Tests:
Fix test 1: `new Square(3).describe()`. Driver:

```java
Shape s = new Square(3);
System.out.println(s.describe());
```

Expected: `size 3, area 9`.
The planted bug passes this test.

Fix test 2: `new Tri(4).describe()`. Driver:

```java
Shape s = new Tri(4);
System.out.println(s.describe());
```

Expected: `size 4, area 8`.
The planted bug prints `size 4, area 16`.

Fix test 3: `new Tri(3).describe()` [edge: the remainder is dropped]. Driver:

```java
Tri t = new Tri(3);
System.out.println(t.describe());
```

Expected: `size 3, area 4`.
The planted bug prints `size 3, area 9`.

**From scratch** (`types`). Viz: stackFrames, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write an abstract class Pass, and classes Adult
and Kid that extend it. total is given a number
of days and gives back 3 for the card, plus 5
a day for an Adult or 2 a day for a Kid.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `new Adult().total(2)` [example]. Driver:

```java
Adult a = new Adult();
System.out.println(a.total(2));
```

Expected: `13`.

Test 2: `new Kid().total(2)`. Driver:

```java
Kid k = new Kid();
System.out.println(k.total(2));
```

Expected: `7`.

Test 3: `new Adult().total(0)` [edge: no days]. Driver:

```java
Adult a = new Adult();
System.out.println(a.total(0));
```

Expected: `3`.

Test 4: `a Kid in a Pass variable, 10 days` [edge: the variable's type is Pass]. Driver:

```java
Pass p = new Kid();
System.out.println(p.total(10));
```

Expected: `23`.

Test 5: `an Adult and a Kid, 1 day`. Driver:

```java
Pass a = new Adult();
Pass k = new Kid();
System.out.println(a.total(1) + " " + k.total(1));
```

Expected: `8 5`.

Reference solution (the largest run is 15 steps):

```java
abstract class Pass {
    abstract int perDay();

    int total(int days) {
        return 3 + days * perDay();
    }
}

class Adult extends Pass {
    @Override
    int perDay() {
        return 5;
    }
}

class Kid extends Pass {
    @Override
    int perDay() {
        return 2;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `no-card`: line 5: `3 + days * perDay()` → `days * perDay()`. Fails tests 1, 2, 3, 4, 5. Why: "The 3 for the card was left out. Every pass costs 3, plus the price of each day."
- `card-each-day`: line 5: `3 + days * perDay()` → `(3 + days) * perDay()`. Fails tests 1, 2, 3, 4, 5. Why: "The brackets multiplied the card's 3 by the day's price too. Only the days are multiplied: 3 + days * price."
- `kid-at-5`: line 19: `return 2;` → `return 5;`. Fails tests 2, 4, 5. Why: "A Kid paid an Adult's 5 a day. Kid's own version gives 2."
- `prices-swapped`: line 12: `return 5;` → `return 2;`; line 19: `return 2;` → `return 5;`. Fails tests 1, 2, 4, 5. Why: "The two prices were swapped: an Adult pays 5 a day and a Kid 2."

Hint 1: "Pass has an abstract method for the price of one day, and total gives back 3 plus the days times that price. Adult and Kid each override the price of one day."

Hint 2 (the worked example): "An Adult for 2 days: total runs Pass's code, and the price of a day comes from Adult: 5. 2 times 5 is 10, plus 3 for the card: 13."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| an `abstract` class with an `abstract` method that each subclass overrides | w1, w2, p1, the Trace |
| a parent's method that calls the abstract method, so each object's own version runs | w1, w3, p1, the Fix (`area()` instead of a square's formula) |
| a fixed part plus a count times the value from the subclass | p2 (`2 + items * each()`) |
| a subclass object in a parent-type variable | w1, p1, the Trace, the Fix |

---

### Day 118 · `java-s08-l12` · Interfaces

- **Concept.** An interface is a list of methods with no bodies: `interface Shape { int area(); }`. A class that `implements Shape` promises to write each of them, always as `public`. A Shape variable can hold any object whose class implements Shape, and calling `area()` runs that object's version. Classes that implement one interface need not be related, and a class can implement several interfaces. A `default` method in an interface has a body; a class gets it unless it writes its own.
- **Length.** About 25 minutes: 4 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write.
- **Objects.** New: `interface`, `implements`, a class that implements two interfaces, `public` on the implementing methods, interface-type variables and arrays, `default` methods. Known: abstract methods and the object deciding which version runs (Days 115 and 117).
- **Warm-up.** `java-s08-l11` item `p1` (Day 117: a parent's method calls an abstract method, and each object's own version runs).

**Watch**

Watch 1 · `w1` · An interface lists a method; a class writes it (10 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Shape a = new Sq(3);
        System.out.println(a.area());
    }
}

interface Shape {
    int area();
}

class Sq implements Shape {
    int s;

    Sq(int s) {
        this.s = s;
    }

    public int area() {
        return s * s;
    }
}
```

Output:

```text
9
```

Notes:
- line 3, hit 1: "Sq implements Shape: it promises to write every method Shape lists. A Shape variable can hold it."
- line 19, hit 1: "Sq writes area with public: a method an interface lists is always public."
- line 20, hit 1: "a.area() runs the object's version: 3 * 3."

Watch 2 · `w2` · One change: a second class with the same promise (20 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Shape[] all = {new Sq(3), new Dot()};
        for (int i = 0; i < 2; i++) {
            System.out.println(all[i].area());
        }
    }
}

interface Shape {
    int area();
}

class Sq implements Shape {
    int s;

    Sq(int s) {
        this.s = s;
    }

    public int area() {
        return s * s;
    }
}

class Dot implements Shape {
    public int area() {
        return 0;
    }
}
```

Output:

```text
9
0
```

Notes:
- line 3, hit 1: "An array of Shape can hold a Sq and a Dot: both classes implement Shape."
- line 27, hit 1: "all[1] is a Dot, so Dot's area runs."

Watch 3 · `w3` · A default method, and a class that writes its own (16 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Pet a = new Cat();
        Pet b = new Dog();
        System.out.println(a.greet());
        System.out.println(b.greet());
    }
}

interface Pet {
    String name();

    default String greet() {
        return "Hi, I am " + name();
    }
}

class Cat implements Pet {
    public String name() {
        return "Tom";
    }
}

class Dog implements Pet {
    public String name() {
        return "Rex";
    }

    public String greet() {
        return "Woof! I am " + name();
    }
}
```

Output:

```text
Hi, I am Tom
Woof! I am Rex
```

Notes:
- line 13, hit 1: "Cat writes no greet, so it gets the default one from Pet. It calls name(), which is Cat's."
- line 29, hit 1: "Dog writes its own greet, so Dog's runs instead of the default."

Watch 4 · `w4` · One class, two interfaces (11 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Duck d = new Duck();
        Swimmer s = d;
        Flyer f = d;
        System.out.println(s.swim() + " " + f.fly());
    }
}

interface Swimmer {
    String swim();
}

interface Flyer {
    String fly();
}

class Duck implements Swimmer, Flyer {
    public String swim() {
        return "paddle";
    }

    public String fly() {
        return "flap";
    }
}
```

Output:

```text
paddle flap
```

Notes:
- line 4, hit 1: "Duck implements two interfaces, Swimmer and Flyer, so a Swimmer variable can hold it."
- line 5, hit 1: "A Flyer variable can hold it too. s and f point to the same Duck."
- line 6, hit 1: "Through s only swim can be called, and through f only fly."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w2`, `warmupOk: true`; 25 steps. Viz: heapGraph, stackFrames. Practises: an interface-type array of objects of two classes; each object's own method runs.

```java
public class Main {
    public static void main(String[] args) {
        Shape[] s = {new Tri(), new Sq(), new Tri()};
        int total = 0;
        for (int i = 0; i < 3; i++) {
            total = total + s[i].sides();
        }
        System.out.println(total);
    }
}

interface Shape {
    int sides();
}

class Tri implements Shape {
    public int sides() {
        return 3;
    }
}

class Sq implements Shape {
    public int sides() {
        return 4;
    }
}
```

Answer: `10`.

Wrong answer 1: `9`. Why: "s[1] is a Sq, so its sides gives 4: 3 + 4 + 3." Replay line 24, hit 1.

Wrong answer 2: `7`. Why: "The loop runs for i 0, 1 and 2, so all three shapes are added." Replay line 6, hit 3.

`p2` · "What does this print?" Asks the output; input `text`, review `w1`; 14 steps. Viz: heapGraph, stackFrames. Practises: a class that implements an interface with a field, a constructor and a public method; whole-number division before `+`.

```java
public class Main {
    public static void main(String[] args) {
        Fee a = new Bag(25);
        Fee b = new Seat();
        System.out.println(a.fee() + " " + b.fee());
    }
}

interface Fee {
    int fee();
}

class Bag implements Fee {
    int kg;

    Bag(int kg) {
        this.kg = kg;
    }

    public int fee() {
        return kg / 10 + 4;
    }
}

class Seat implements Fee {
    public int fee() {
        return 9;
    }
}
```

Answer: `6 9`.

Wrong answer 1: `6.5 9`. Why: "kg / 10 with whole numbers drops the remainder: 25 / 10 is 2, plus 4 is 6." Replay line 21, hit 1.

Wrong answer 2: `1 9`. Why: "/ comes before +: 25 / 10 is 2 first, then 2 + 4 is 6." Replay line 21, hit 1.

**Trace table**

`t1` · "One row each time line 7 runs. Write i, t and sum right after it runs." Rows: each time line 7 runs (`line`) (3 rows, 40 steps). Columns: `i`, `t`, `sum`. Given: the first row. Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Item[] cart = {new Big(), new Small(), new Big()};
        int sum = 0;
        for (int i = 0; i < 3; i++) {
            int t = cart[i].withTax();
            sum = sum + t;
        }
        System.out.println(sum);
    }
}

interface Item {
    int cost();

    default int withTax() {
        return cost() + cost() / 10;
    }
}

class Big implements Item {
    public int cost() {
        return 50;
    }
}

class Small implements Item {
    public int cost() {
        return 20;
    }
}
```

| i | t | sum |
|---|---|---|
| `0` | `55` | `55` |
| `1` | `22` | `77` |
| `2` | `55` | `132` |

Column why: `i`: "i is the box of cart used." `t`: "withTax is a default method: cost() plus a tenth of it, with each object's own cost." `sum`: "sum adds each t: 55, 22, 55."

**Planted bug (Fix)**

Story: "a.bigger(b) should answer whether a's area is larger than b's: a Sq of side 3 is bigger than a 2 by 2 Rect." Viz: stackFrames, heapGraph.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
interface Shape {
    int area();

    default boolean bigger(Shape other) {
        return area() > area();
    }
}

class Sq implements Shape {
    int s;

    Sq(int s) {
        this.s = s;
    }

    public int area() {
        return s * s;
    }
}

class Rect implements Shape {
    int w;
    int h;

    Rect(int w, int h) {
        this.w = w;
        this.h = h;
    }

    public int area() {
        return w * h;
    }
}
```

Fixed: line 5 (`return area() > area();`) becomes `return area() > other.area();`.

The fixed code:

```java
interface Shape {
    int area();

    default boolean bigger(Shape other) {
        return area() > other.area();
    }
}

class Sq implements Shape {
    int s;

    Sq(int s) {
        this.s = s;
    }

    public int area() {
        return s * s;
    }
}

class Rect implements Shape {
    int w;
    int h;

    Rect(int w, int h) {
        this.w = w;
        this.h = h;
    }

    public int area() {
        return w * h;
    }
}
```

bugWhy: "area() alone runs on this shape, so it was compared with itself and never bigger. other.area() is the other shape's area."

Tests:
Fix test 1: `Sq 3 against Rect 2 by 2`. Driver:

```java
Shape a = new Sq(3);
Shape b = new Rect(2, 2);
System.out.println(a.bigger(b));
```

Expected: `true`.
The planted bug prints `false`.

Fix test 2: `Rect 2 by 5 against Sq 4`. Driver:

```java
Shape a = new Rect(2, 5);
Shape b = new Sq(4);
System.out.println(a.bigger(b));
```

Expected: `false`.
The planted bug passes this test.

Fix test 3: `Rect 3 by 4 against Sq 2`. Driver:

```java
Shape a = new Rect(3, 4);
Shape b = new Sq(2);
System.out.println(a.bigger(b) + " " + b.bigger(a));
```

Expected: `true false`.
The planted bug prints `false false`.

**From scratch** (`types`). Viz: stackFrames, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write an interface Priced, a class Book made
from a number of pages, and a class Pen, both
Priced. price() gives back 5 plus 1 for each
full 100 pages for a Book, and 2 for a Pen.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `new Book(250).price()` [example]. Driver:

```java
Book b = new Book(250);
System.out.println(b.price());
```

Expected: `7`.

Test 2: `new Book(99).price()` [edge: under 100 pages]. Driver:

```java
Book b = new Book(99);
System.out.println(b.price());
```

Expected: `5`.

Test 3: `new Book(300).price()` [edge: exactly 300 pages]. Driver:

```java
Book b = new Book(300);
System.out.println(b.price());
```

Expected: `8`.

Test 4: `new Pen().price()`. Driver:

```java
Pen p = new Pen();
System.out.println(p.price());
```

Expected: `2`.

Test 5: `a Book in a Priced variable`. Driver:

```java
Priced p = new Book(1000);
System.out.println(p.price());
```

Expected: `15`.

Test 6: `a Book and two Pens`. Driver:

```java
Priced[] cart = {new Book(120), new Pen(), new Pen()};
int sum = 0;
for (int i = 0; i < 3; i++) {
    sum = sum + cart[i].price();
}
System.out.println(sum);
```

Expected: `10`.

Reference solution (the largest run is 28 steps):

```java
interface Priced {
    int price();
}

class Book implements Priced {
    int pages;

    Book(int pages) {
        this.pages = pages;
    }

    public int price() {
        return pages / 100 + 5;
    }
}

class Pen implements Priced {
    public int price() {
        return 2;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `plus-inside`: line 13: `pages / 100 + 5` → `pages / (100 + 5)`. Fails tests 1, 2, 3, 5, 6. Why: "The brackets divided the pages by 105. Divide by 100 first, then add 5."
- `no-base`: line 13: `pages / 100 + 5` → `pages / 100`. Fails tests 1, 2, 3, 5, 6. Why: "The 5 every Book costs was left out. A Book is 5, plus 1 for each full 100 pages."
- `rounded-up`: line 13: `pages / 100 + 5` → `(pages + 99) / 100 + 5`. Fails tests 1, 2, 6. Why: "Part of a hundred was counted as a full one. Only full hundreds count: 250 pages is 2."
- `pen-free`: line 19: `return 2;` → `return 0;`. Fails tests 4, 6. Why: "A Pen gave back 0. Pen writes its own price: 2."

Hint 1: "Priced lists one method, price. Book stores its pages; its price is the pages divided by 100, plus 5. Pen's price is 2. Both write price with public."

Hint 2 (the worked example): "A Book of 250 pages: 250 divided by 100 is 2, because whole numbers drop the 50 left over. 2 plus 5 is 7."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| an interface that lists a method, and classes that `implements` it with a `public` method | w1, w2, p1, p2, the Trace, the Fix |
| a class that implements an interface and has a field and a constructor | w1, p2 (`Bag`), the Fix |
| whole-number division before `+` | p2 (`kg / 10 + 4`) |
| an interface-type variable or array runs each object's own version | w2, p1, the Trace |

---

### Day 119 · `java-s08-l13` · Objects working together

- **Concept.** A field can hold an arrow to another object, or an array of arrows to objects. A Shelf keeps `Book[] books = new Book[3]` and a `count`: `add` puts the arrow in the box at `count` and moves `count` on. The boxes past `count` still hold `null`, so a loop over the Books stops at `count`, not at `books.length`. The array holds arrows, not copies, so a Book changed from outside is changed on the shelf too.
- **Length.** About 25 minutes: 3 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write. The Write is the longest of the stage so far: two classes.
- **Objects.** New: a field that is an array of objects, filled up to a count; a field that holds another object; following two arrows (`b.pet.name`). Known: arrays of objects (Day 113's trace), references and `null` (Day 110), arrays and their boxes (Stage 6).
- **Warm-up.** `java-s08-l12` item `p1` (Day 118: an interface-type array; each object's own method runs).

**Watch**

Watch 1 · `w1` · A Shelf that holds Books (33 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Shelf s = new Shelf();
        s.add(new Book(300));
        s.add(new Book(120));
        System.out.println(s.count + " " + s.pages());
    }
}

class Book {
    int pages;

    Book(int pages) {
        this.pages = pages;
    }
}

class Shelf {
    Book[] books = new Book[3];
    int count;

    void add(Book b) {
        books[count] = b;
        count = count + 1;
    }

    int pages() {
        int sum = 0;
        for (int i = 0; i < count; i++) {
            sum = sum + books[i].pages;
        }
        return sum;
    }
}
```

Output:

```text
2 420
```

Notes:
- line 19, hit 1: "A Shelf has an array of 3 boxes for arrows to Books. They start null: no Books yet."
- line 23, hit 1: "add puts the arrow in the box at count, the first free one, then moves count on."
- line 30, hit 1: "books[i].pages follows the arrow in box i to a Book and reads its pages."
- line 29, hit 3: "i < count stops at 2. Box 2 is null: reading its pages would crash."

Watch 2 · `w2` · One change: a Book changed from outside (35 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Shelf s = new Shelf();
        Book b = new Book(300);
        s.add(b);
        s.add(new Book(120));
        b.pages = 50;
        System.out.println(s.count + " " + s.pages());
    }
}

class Book {
    int pages;

    Book(int pages) {
        this.pages = pages;
    }
}

class Shelf {
    Book[] books = new Book[3];
    int count;

    void add(Book b) {
        books[count] = b;
        count = count + 1;
    }

    int pages() {
        int sum = 0;
        for (int i = 0; i < count; i++) {
            sum = sum + books[i].pages;
        }
        return sum;
    }
}
```

Output:

```text
2 170
```

Notes:
- line 25, hit 1: "Box 0 gets a copy of the arrow in b. The Book is not copied."
- line 7, hit 1: "b.pages = 50 changes the one Book that b and box 0 both point to."
- line 32, hit 1: "So the shelf reads 50, not 300."

Watch 3 · `w3` · An object that holds another object (31 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Person a = new Person("Ann");
        Person b = new Person("Bo");
        a.pet = new Pet("Rex");
        b.pet = a.pet;
        b.pet.name = "Max";
        System.out.println(a.about());
        System.out.println(new Person("Cy").about());
    }
}

class Pet {
    String name;

    Pet(String name) {
        this.name = name;
    }
}

class Person {
    String name;
    Pet pet;

    Person(String name) {
        this.name = name;
    }

    String about() {
        if (pet == null) {
            return name + " has no pet";
        }
        return name + " has " + pet.name;
    }
}
```

Output:

```text
Ann has Max
Cy has no pet
```

Notes:
- line 6, hit 1: "b.pet = a.pet copies the arrow: Ann and Bo share one Pet."
- line 7, hit 1: "b.pet.name follows two arrows: to Bo's Pet, then to its name field."
- line 30, hit 2: "Cy's pet was never set, so it is null, and about checks that first."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 14 steps. Viz: heapGraph, stackFrames. Practises: `add` fills the box at `count`, then moves `count` on; the boxes past `count` are still `null`.

```java
public class Main {
    public static void main(String[] args) {
        Bag b = new Bag();
        b.add("pen");
        b.add("cup");
        System.out.println(b.count + " " + b.things[1] + " " + b.things[2]);
    }
}

class Bag {
    String[] things = new String[3];
    int count;

    void add(String t) {
        things[count] = t;
        count = count + 1;
    }
}
```

Answer: `2 cup null`.

Wrong answer 1: `2 pen cup`. Why: "count starts at 0: pen goes in box 0, cup in box 1. Box 2 was never filled, so it is null." Replay line 15, hit 2.

Wrong answer 2: `1 cup null`. Why: "Each add moves count on by 1, so two adds make 2." Replay line 16, hit 2.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`; 44 steps. Viz: heapGraph, stackFrames. Practises: a loop to `count` that adds a field of each object in the array.

```java
public class Main {
    public static void main(String[] args) {
        Home h = new Home();
        h.add(new Pet(4));
        h.add(new Pet(2));
        h.add(new Pet(4));
        System.out.println(h.count + " " + h.legs());
    }
}

class Pet {
    int legs;

    Pet(int legs) {
        this.legs = legs;
    }
}

class Home {
    Pet[] pets = new Pet[5];
    int count;

    void add(Pet p) {
        pets[count] = p;
        count = count + 1;
    }

    int legs() {
        int sum = 0;
        for (int i = 0; i < count; i++) {
            sum = sum + pets[i].legs;
        }
        return sum;
    }
}
```

Answer: `3 10`.

Wrong answer 1: `5 10`. Why: "count counts the Pets added, 3, not the 5 boxes of the array." Replay line 25, hit 3.

Wrong answer 2: `3 6`. Why: "The loop runs for i 0, 1 and 2, so all three Pets are added: 4 + 2 + 4." Replay line 31, hit 3.

**Trace table**

`t1` · "One row each time line 7 runs. Write i and sum right after it runs." Rows: each time line 7 runs (`line`) (3 rows, 28 steps). Columns: `i`, `sum`. Given: the first row. Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        Box a = new Box(9);
        Box[] row = {a, new Box(2), a};
        int sum = 0;
        for (int i = 0; i < 3; i++) {
            sum = sum + row[i].n;
            row[i].n = 0;
        }
        System.out.println(sum + " " + a.n);
    }
}

class Box {
    int n;

    Box(int n) {
        this.n = n;
    }
}
```

| i | sum |
|---|---|
| `0` | `9` |
| `1` | `11` |
| `2` | `11` |

Column why: `i`: "i is the box of row used." `sum`: "Box 2 holds a, the same Box as box 0, which was set to 0 in round 0: nothing is added."

**Planted bug (Fix)**

Story: "top() should give back the name of the Player with the highest score, the first one on a tie. A Team holds up to 5 Players." Viz: heapGraph, stackFrames.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
class Player {
    String name;
    int score;

    Player(String name, int score) {
        this.name = name;
        this.score = score;
    }
}

class Team {
    Player[] players = new Player[5];
    int count;

    void add(Player p) {
        players[count] = p;
        count = count + 1;
    }

    String top() {
        Player best = players[0];
        for (int i = 1; i < players.length; i++) {
            if (players[i].score > best.score) {
                best = players[i];
            }
        }
        return best.name;
    }
}
```

Fixed: line 22 (`for (int i = 1; i < players.length; i++) {`) becomes `for (int i = 1; i < count; i++) {`.

The fixed code:

```java
class Player {
    String name;
    int score;

    Player(String name, int score) {
        this.name = name;
        this.score = score;
    }
}

class Team {
    Player[] players = new Player[5];
    int count;

    void add(Player p) {
        players[count] = p;
        count = count + 1;
    }

    String top() {
        Player best = players[0];
        for (int i = 1; i < count; i++) {
            if (players[i].score > best.score) {
                best = players[i];
            }
        }
        return best.name;
    }
}
```

bugWhy: "The loop went to players.length, past the Players added, and read the score of a null box. Stop at count."

Tests:
Fix test 1: `Ann 5, Bo 9, Cy 7`. Driver:

```java
Team t = new Team();
t.add(new Player("Ann", 5));
t.add(new Player("Bo", 9));
t.add(new Player("Cy", 7));
System.out.println(t.top());
```

Expected: `Bo`.
The planted bug stops with `NullPointerException`.

Fix test 2: `one Player` [edge: only one Player]. Driver:

```java
Team t = new Team();
t.add(new Player("Ann", 3));
System.out.println(t.top());
```

Expected: `Ann`.
The planted bug stops with `NullPointerException`.

Fix test 3: `five Players` [edge: a full team, with a tie]. Driver:

```java
Team t = new Team();
t.add(new Player("Ann", 4));
t.add(new Player("Bo", 8));
t.add(new Player("Cy", 2));
t.add(new Player("Di", 8));
t.add(new Player("Ed", 6));
System.out.println(t.top());
```

Expected: `Bo`.
The planted bug passes this test.

**From scratch** (`types`). Viz: stackFrames, heapGraph.

Prompt (one line each, at most 50 characters):

```text
Write a class named Item made from a name and a
price, and a class named Cart that holds up to
10 Items. Cart's method add puts an Item in, and
total gives back the sum of their prices.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `tea 3, cake 5` [example]. Driver:

```java
Cart c = new Cart();
c.add(new Item("tea", 3));
c.add(new Item("cake", 5));
System.out.println(c.total());
```

Expected: `8`.

Test 2: `an empty Cart` [edge: no Items]. Driver:

```java
Cart c = new Cart();
System.out.println(c.total());
```

Expected: `0`.

Test 3: `one Item` [edge: one Item]. Driver:

```java
Cart c = new Cart();
c.add(new Item("jam", 7));
System.out.println(c.total());
```

Expected: `7`.

Test 4: `three Items`. Driver:

```java
Cart c = new Cart();
c.add(new Item("pen", 2));
c.add(new Item("ink", 9));
c.add(new Item("pad", 4));
System.out.println(c.total());
```

Expected: `15`.

Test 5: `ten Items, priced 1 to 10` [edge: a full Cart]. Driver:

```java
Cart c = new Cart();
for (int i = 1; i <= 10; i++) {
    c.add(new Item("x", i));
}
System.out.println(c.total());
```

Expected: `55`.

Test 6: `two Carts`. Driver:

```java
Cart a = new Cart();
Cart b = new Cart();
a.add(new Item("tea", 3));
b.add(new Item("pie", 4));
b.add(new Item("pie", 6));
System.out.println(a.total() + " " + b.total());
```

Expected: `3 10`.

Reference solution (the largest run is 153 steps):

```java
class Item {
    String name;
    int price;

    Item(String name, int price) {
        this.name = name;
        this.price = price;
    }
}

class Cart {
    Item[] items = new Item[10];
    int count;

    void add(Item it) {
        items[count] = it;
        count = count + 1;
    }

    int total() {
        int sum = 0;
        for (int i = 0; i < count; i++) {
            sum = sum + items[i].price;
        }
        return sum;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `count-not-moved`: line 17: `count = count + 1;` removed. Fails tests 1, 3, 4, 5, 6. Why: "count never moved, so every Item went in box 0 and total looked at no boxes. Add 1 to count after each Item."
- `starts-at-1`: line 22: `int i = 0` → `int i = 1`. Fails tests 1, 3, 4, 5, 6. Why: "The first Item is in box 0, and the loop started at box 1. Start at 0."
- `price-of-first`: line 23: `items[i].price` → `items[0].price`. Fails tests 1, 4, 5, 6. Why: "The first Item's price was added every time. items[i] is the Item in box i."
- `sum-not-added`: line 23: `sum = sum + items[i].price;` → `sum = items[i].price;`. Fails tests 1, 4, 5, 6. Why: "sum was set to each price, so it kept only the last one. Add each price to sum."

Hint 1: "Cart keeps an array of 10 Items and a count. add puts the Item in the box at count, then adds 1 to count. total adds the price of each Item in boxes 0 up to count."

Hint 2 (the worked example): "Add tea at 3 and cake at 5: tea goes in box 0 and count is 1, cake in box 1 and count is 2. total adds box 0 and box 1: 3 plus 5 is 8."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| a field that is an array of objects, and a count of the boxes filled | w1, p1, p2, the Fix |
| `add` puts the arrow in the box at `count`, then moves `count` on | w1, p1 |
| a loop from box 0 up to `count`, not to the array's length | w1, p2, the Fix (`i < count`) |
| adding a field of each object: `items[i].price` | w1 (`books[i].pages`), p2 (`pets[i].legs`), the Trace |

---

### Day 120 · `java-s08-l14` · Stage 8 finale: a small model

- **Concept.** No new idea: a whole program that models a car park with the stage's tools. An abstract Vehicle works out a fee from the hours and a price per hour that each subclass gives. A letter in a text picks which subclass to make, a Vehicle variable holds it, and the fee is added to a total.
- **Length.** About 30 minutes: 2 Watch segments, 2 Predict items, 1 trace table, the Fix, the Write. The Write is a whole program (`file` mode) and the longest of the stage.
- **Objects.** Known: abstract classes and methods (Day 117), a parent-type variable and the object deciding (Day 115), `charAt` (Day 97), a running total (Stage 2).
- **Warm-up.** `java-s08-l13` item `p1` (Day 119: `add` fills the box at `count`; the boxes past `count` are still `null`).

**Watch**

Watch 1 · `w1` · Letters choose the objects (39 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        String orders = "tct";
        int total = 0;
        for (int i = 0; i < orders.length(); i++) {
            Drink d = new Tea();
            if (orders.charAt(i) == 'c') {
                d = new Coffee();
            }
            int p = d.price();
            System.out.println(p);
            total = total + p;
        }
        System.out.println("total " + total);
    }
}

abstract class Drink {
    abstract int price();
}

class Tea extends Drink {
    @Override
    int price() {
        return 2;
    }
}

class Coffee extends Drink {
    @Override
    int price() {
        return 3;
    }
}
```

Output:

```text
2
3
2
total 7
```

Notes:
- line 6, hit 1: "Each round starts with a Tea in d."
- line 8, hit 1: "The letter is c, so d now points to a Coffee instead."
- line 10, hit 2: "d's type is Drink; the object decides which price runs: Coffee's 3."

Watch 2 · `w2` · One change: the price depends on the cups (46 steps). Viz: heapGraph, stackFrames.

```java
public class Main {
    public static void main(String[] args) {
        String orders = "tct";
        int cups = 2;
        int total = 0;
        for (int i = 0; i < orders.length(); i++) {
            Drink d = new Tea();
            if (orders.charAt(i) == 'c') {
                d = new Coffee();
            }
            int p = d.cost(cups);
            System.out.println(p);
            total = total + p;
        }
        System.out.println("total " + total);
    }
}

abstract class Drink {
    abstract int price();

    int cost(int cups) {
        return cups * price();
    }
}

class Tea extends Drink {
    @Override
    int price() {
        return 2;
    }
}

class Coffee extends Drink {
    @Override
    int price() {
        return 3;
    }
}
```

Output:

```text
4
6
4
total 14
```

Notes:
- line 23, hit 1: "cost is Drink's method, the same for all drinks: the cups times the price."
- line 23, hit 2: "price() goes to the object's own version: Coffee's 3, so 2 * 3 is 6."

**Predict**

`p1` · "What does this print?" Asks the output; input `text`, review `w1`, `warmupOk: true`; 33 steps. Viz: heapGraph, stackFrames. Practises: a letter of a text picks which subclass to make; the object's own method runs; a running total.

```java
public class Main {
    public static void main(String[] args) {
        String keys = "aba";
        int sum = 0;
        for (int i = 0; i < keys.length(); i++) {
            Coin c = new Small();
            if (keys.charAt(i) == 'b') {
                c = new Big();
            }
            sum = sum + c.value();
        }
        System.out.println(sum);
    }
}

abstract class Coin {
    abstract int value();
}

class Small extends Coin {
    @Override
    int value() {
        return 1;
    }
}

class Big extends Coin {
    @Override
    int value() {
        return 5;
    }
}
```

Answer: `7`.

Wrong answer 1: `11`. Why: "Only the middle letter is b, so only one Small is replaced by a Big: 1 + 5 + 1." Replay line 8, hit 1.

Wrong answer 2: `3`. Why: "c = new Big() replaces the Small when the letter is b, and Big's value is 5." Replay line 30, hit 1.

`p2` · "What does this print?" Asks the output; input `text`, review `w2`; 15 steps. Viz: stackFrames. Practises: a parent's method multiplies a number given to it by the price each subclass gives.

```java
public class Main {
    public static void main(String[] args) {
        Room a = new Single();
        Room b = new Twin();
        System.out.println(a.cost(3) + " " + b.cost(2));
    }
}

abstract class Room {
    abstract int rate();

    int cost(int nights) {
        return nights * rate();
    }
}

class Single extends Room {
    @Override
    int rate() {
        return 40;
    }
}

class Twin extends Room {
    @Override
    int rate() {
        return 70;
    }
}
```

Answer: `120 140`.

Wrong answer 1: `40 70`. Why: "cost multiplies the rate by the nights it is given: 3 * 40 is 120." Replay line 13, hit 1.

Wrong answer 2: `120 210`. Why: "b.cost(2) is for 2 nights, not 3: 2 * 70 is 140." Replay line 13, hit 2.

**Trace table**

`t1` · "One row each time line 12 runs. Write i, fee and total right after it runs." Rows: each time line 12 runs (`line`) (3 rows, 37 steps). Columns: `i`, `fee`, `total`. Given: the first row. Viz: heapGraph, stackFrames, iterationTable(line 6: i, fee, total).

```java
public class Main {
    public static void main(String[] args) {
        String people = "akk";
        int days = 2;
        int total = 0;
        for (int i = 0; i < people.length(); i++) {
            Ticket t = new Kid();
            if (people.charAt(i) == 'a') {
                t = new Adult();
            }
            int fee = t.price() * days;
            total = total + fee;
        }
        System.out.println(total);
    }
}

abstract class Ticket {
    abstract int price();
}

class Adult extends Ticket {
    @Override
    int price() {
        return 8;
    }
}

class Kid extends Ticket {
    @Override
    int price() {
        return 5;
    }
}
```

| i | fee | total |
|---|---|---|
| `0` | `16` | `16` |
| `1` | `10` | `26` |
| `2` | `10` | `36` |

Column why: `i`: "i is the letter of people looked at." `fee`: "a makes an Adult at 8 a day, k leaves the Kid at 5: times 2 days." `total`: "total adds each fee: 16, 10, 10."

**Planted bug (Fix)**

Story: "fee(days) should give back the days times the price per day: a Big locker for 3 days is 3 * 4 = 12." Viz: stackFrames, heapGraph.

Code given (`types` mode: the learner edits these classes; each test's driver is the body of `main`):

```java
abstract class Locker {
    abstract int perDay();

    int fee(int days) {
        return days + perDay();
    }
}

class Big extends Locker {
    @Override
    int perDay() {
        return 4;
    }
}

class Small extends Locker {
    @Override
    int perDay() {
        return 2;
    }
}
```

Fixed: line 5 (`return days + perDay();`) becomes `return days * perDay();`.

The fixed code:

```java
abstract class Locker {
    abstract int perDay();

    int fee(int days) {
        return days * perDay();
    }
}

class Big extends Locker {
    @Override
    int perDay() {
        return 4;
    }
}

class Small extends Locker {
    @Override
    int perDay() {
        return 2;
    }
}
```

bugWhy: "+ added one day's price to the number of days. Each day costs the price: days * perDay()."

Tests:
Fix test 1: `new Big().fee(3)`. Driver:

```java
Locker k = new Big();
System.out.println(k.fee(3));
```

Expected: `12`.
The planted bug prints `7`.

Fix test 2: `new Small().fee(2)`. Driver:

```java
Locker k = new Small();
System.out.println(k.fee(2));
```

Expected: `4`.
The planted bug passes this test.

Fix test 3: `new Small().fee(0)` [edge: no days]. Driver:

```java
Locker k = new Small();
System.out.println(k.fee(0));
```

Expected: `0`.
The planted bug prints `2`.

**From scratch** (`file`, inputs `String kinds`, `int hours`). Viz: heapGraph, stackFrames.

Prompt (one line each, at most 50 characters):

```text
main starts with kinds, c for a car, b for a
bike, and hours parked. Use an abstract Vehicle
with Car (3 an hour) and Bike (1 an hour). Print
each fee on a line, then total and the sum.
```

Tests (expected outputs from the reference solution run with JDK 21; trailing spaces are not shown):

Test 1: `kinds = "cbc", hours = 2` [example]:

Expected:

```text
6
2
6
total 14
```

Test 2: `kinds = "", hours = 5` [edge: no vehicles]:

Expected:

```text
total 0
```

Test 3: `kinds = "bbb", hours = 1` [edge: only bikes]:

Expected:

```text
1
1
1
total 3
```

Test 4: `kinds = "c", hours = 0` [edge: 0 hours]:

Expected:

```text
0
total 0
```

Test 5: `kinds = "bc", hours = 4`:

Expected:

```text
4
12
total 16
```

Reference solution (the largest run is 48 steps):

```java
public class Main {
    public static void main(String[] args) {
        String kinds = "cbc";
        int hours = 2;
        int total = 0;
        for (int i = 0; i < kinds.length(); i++) {
            Vehicle v = new Bike();
            if (kinds.charAt(i) == 'c') {
                v = new Car();
            }
            int fee = v.fee(hours);
            System.out.println(fee);
            total = total + fee;
        }
        System.out.println("total " + total);
    }
}

abstract class Vehicle {
    abstract int perHour();

    int fee(int hours) {
        return hours * perHour();
    }
}

class Car extends Vehicle {
    @Override
    int perHour() {
        return 3;
    }
}

class Bike extends Vehicle {
    @Override
    int perHour() {
        return 1;
    }
}
```

Mutants (line numbers count the solution's lines from 1):

- `rates-swapped`: line 30: `return 3;` → `return 1;`; line 37: `return 1;` → `return 3;`. Fails tests 1, 3, 5. Why: "The prices were swapped: a Car is 3 an hour and a Bike 1."
- `total-not-added`: line 13: `total = total + fee;` removed. Fails tests 1, 3, 5. Why: "No fee was added to total, so it stayed 0. Add each fee after printing it."
- `fee-not-hours`: line 23: `hours * perHour()` → `perHour()`. Fails tests 1, 4, 5. Why: "The fee was one hour's price. Multiply the price by the hours parked."
- `plus-not-times`: line 23: `hours * perHour()` → `hours + perHour()`. Fails tests 1, 3, 4, 5. Why: "+ added the hours to one hour's price. Each hour costs the price: hours * price."

Hint 1: "Vehicle has an abstract price per hour, and a fee method: the hours times that price. In main, for each letter make a Bike, or a Car if the letter is c, then print its fee and add it to total."

Hint 2 (the worked example): "cbc for 2 hours: c makes a Car, 2 times 3 is 6. b keeps a Bike, 2 times 1 is 2. c again gives 6. total is 6 plus 2 plus 6: print total 14."

Ideas the Write needs, and where each is practised:

| Idea | Practised in |
|---|---|
| an abstract class whose method multiplies a number by the price each subclass gives | w2, p2, the Fix (`days * perDay()`) |
| each letter of a text picks which subclass to make, held in a parent-type variable | w1, p1, the Trace |
| print each fee, and add it to a running total | w1, w2, the Trace |
| a subclass that writes only its own price | w1, p1, p2, the Trace, the Fix |

---

## Stage 8 Writes

These are added to the table of Writes used in `CURRICULUM.md`.

| Days | Writes used |
|---|---|
| 107 to 111 | a Range made from two numbers, the smaller in `lo` (`Range.make(8, 3)` → `3 8`); a Score's points now and its best, with a reset; an Order from a name and a count, or a name alone (`3 x tea`); of two Players, the one with the higher score, the first on a tie, `null` never winning; how many Lights are on, as a static count |
| 112 to 116 | an Age kept from 0 to 130, with a birthday; a Time printed as `9:05`, equal when the hour and minute match; a Sale that extends Item and gives back the money saved by a percent; a Boss whose pay is a Worker's pay plus 100; `Shape.kind`: `square`, `2x3` or `shape`, with `instanceof` |
| 117 to 120 | an abstract Pass: 3 plus a price a day for an Adult and a Kid; an interface Priced, with a Book priced by its full hundreds of pages and a Pen; a Cart of up to 10 Items and their total; parking fees of cars and bikes from a text of letters, then the total (`file`) |

## Where this differs from the day list in `CURRICULUM.md`

The titles and ideas of the day list are kept. The Writes avoid every Write of Stages 1 to 7, the plain program of each lesson's own Watch, Predict, Trace and Fix, and the problems later stages plan. A Write here is a small class, or two, that the day's idea makes necessary:

- **Day 107** (fields, `new`, a reference to the heap): a Range made by a `static` method. Constructors are Day 109's idea, so the object is made and filled by a method of its class, as in Watch 3, `p2` and the Fix.
- **Day 108** (which object a method is working on): a Score with a running best and a reset. A method changing its own object's field is Watch 1 and 2, `p1` and the Fix; a field kept between calls `p2` and the Trace.
- **Day 109** (default, with parameters, overloaded, `this(...)`): an Order with two constructors. The default constructor is not a Watch of its own: it is what `new` ran on Days 107 and 108, and the concept says so; Watch 3 and `p2` show a field's starting value, which runs before any constructor.
- **Day 110** (two variables one object, `null`, objects passed to methods): the winner of two Players. Two variables for one object are Watch 1 and the Trace, objects passed to methods Watch 2, `p1` and the Fix, `null` Watch 3 and `p2`.
- **Day 111** (one per class against one per object): how many Lights are on. A static count is Watch 1 and 2, `p1`, the Trace and the Fix; a static method `p2`.
- **Day 112** (`private` fields, getters, setters that check): an Age kept in a range. Day 86's Write changed values above a limit in an array; this one refuses a value and keeps the old one.
- **Day 113** (the same data is not the same object): a Time with `toString` and `equals`. This is the day's idea itself, which `stage-07.md` kept for this day. `equals` needs `instanceof` and a cast, which are Day 116's idea; here they are the two first lines of every `equals`, written the same way each time, and Day 116 explains them. Day 128 plans a key class for a map, with `equals` and `hashCode`: the Time here has no `hashCode` and is used in no map.
- **Day 114** (`extends`, `super`, the constructor chain): a Sale that extends Item. The constructor chain is Watch 2 and `p1`.
- **Day 115** (the object decides which method runs): a Boss whose pay builds on a Worker's.
- **Day 116** (upcast, downcast, `instanceof`, ClassCastException): `Shape.kind`. ClassCastException is Watch 2 and the Fix's planted bug; the Write must never crash, so it asks first.
- **Day 117** (a method every child must supply): an abstract Pass.
- **Day 118** (a promise of methods; implementing several): an interface Priced. Implementing two interfaces is Watch 4 only: the Write does not need it, so no Predict, Trace or Fix practises it.
- **Day 119** (has-a, arrays of objects, one loop over many types): a Cart of Items. "One loop over many types" is the Traces of Days 115 to 118 and Day 120's Trace; Day 119's own programs keep one class per array, so the has-a idea and the count of filled boxes come alone. Day 148 plans a report from a list of objects, with `ArrayList` and streams; the Cart here is an array with a count and one total.
- **Day 120** (a hierarchy and a program that uses it, `file` mode): kept as the day list names it, as a car park. The hierarchy with a price per hour is Watch 2, `p2` and the Fix; the letters that choose the class are Watch 1, `p1` and the Trace.

One rule of `LESSON_FORMAT.md` is stretched, as the day list's ideas need it:

- **Item 7, "solved in about 5 to 10 lines".** A Write of this stage is classes, not a method: its solutions have 15 to 27 lines, and Day 120's whole program 39. Most of those lines are what any class needs (fields, a constructor that stores them, braces); the lines that solve the problem are 3 to 10, as before. The ramp (see "Rules for the whole stage") keeps the new typing to one thing a day.
