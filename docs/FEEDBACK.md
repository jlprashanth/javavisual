# Feedback

Notes from using the app. M18 (MILESTONES.md, Checkpoint A) handled every note below under "Handled in M18"; each is marked fixed, deferred or declined in `PROGRESS.md`. New notes go under the headings of "New notes", one entry per item, most frequent first.

## The four questions of Checkpoint A, and the answers for P3

1. Does the replay land on the step where your thinking went wrong?
2. Are the hint thresholds (3, 5, 7) right?
3. Is `body` mode the right amount of typing?
4. Are 20 lessons on loops too many, too few, or right?

Answers after Stage 1 (Days 1 to 12):

1. Mostly yes: replays helped in most places.
2. Yes: hints after 3, 5 and 7 failed runs come at the right time. Don't change them. (Hint 2's wording on Day 4 is a separate item, handled in M18.)
3. Yes, apart from typing `System.out.println` (handled in M18: the `println` and `print` keys).
4. Not known yet: Stage 2 hadn't started. To answer during Stage 2. (Still open: P3 asks again after Stage 2.)

## New notes

Wrong or confusing feedback (lesson, what you typed, what it said):

- None yet.

Places I got stuck (how many runs, which hint helped):

- None yet.

Typing pain (what was slow on the keyboard):

- None yet.

Visuals (what was unclear or too small):

- None yet.

Pace (lessons that took under 15 or over 35 minutes):

- None yet.

Bugs:

- None yet.

Ideas (new features go here; M18-style sessions list them in `PROGRESS.md` as proposals and do not build them):

- None yet.

## Handled in M18

Each item is as it was written at Checkpoint A, followed by what M18 did.

### Wrong or confusing feedback

- **Multiple-choice questions (Predict and the warm-up).** A correct answer jumps straight to the next question or page, with no sign it was right. I'd like the chosen answer to turn green, with a Next button to continue. Wrong answers are handled well. **Fixed** (part 1).
- **Day 11, Watch part 2 (`==` on Integer objects).** Not explained well. The gray line says `x == y is 127 == 127 = true`, as if `==` compared the numbers, while the note says x and y are the same object. I didn't understand why 127 gives true and 128 gives false. **Fixed**: the gray line now says "x == y is true: x and y are the same Integer object." (part 1); the four notes of the segment now say that an Integer variable points to an object, that `==` asks whether two variables point to the same object, that Java keeps one object for each value from -128 to 127 and makes a new one for each 128, and that `equals` compares the values inside (part 3). The Variables tab shows `→ 127` for both `x` and `y` and does not show which object each variable points to, so no note sends the learner there.
- **Day 12, Watch part 2, line 10 (`cost = 25 + (kg - 10) * 4`).** The gray line goes straight from `25 + (12 - 10) * 4` to 33, so I couldn't tell which part is worked out first. **Fixed**: the gray line shows the working one operator at a time (part 1); a note on the step says why the working goes in that order (part 3); Day 3, the first lesson that mixes `/` with `+`, teaches the order (part 3).

### Places I got stuck

- **Day 4, Write (print the letter k places after c; after z, go on from a).** About 10 failed runs; I saw hint 1, hint 2 and "Watch a correct run", and it took over 3 hours. I worked out `c - 'a' + k` myself, then got the `% 26` step from Claude outside the app. I knew `%` gives a remainder (3 % 2 is 1), but I don't remember Day 4 showing `%` used to wrap around, so I didn't see why or where to use it. Hint 2 ("with the remainder of 26 taken") told me to use `%`, but not why. Wanted: practice with `%` for wrapping around before the Write, for example a clock in the Fix, and a hint 2 that works one example through with numbers (y is 24, 24 + 3 = 27, 27 % 26 = 1, so b). Keep the Write as hard as it is. Don't change "Watch a correct run": it didn't help on this one-line problem, but it's fine as it is. **Fixed** (part 3): the Write, its tests and "Watch a correct run" are unchanged. A new Watch segment (a clock: 15 % 12 is 3, 4 % 12 stays 4) and a new Predict item (days of a week: `(5 + 4) % 7` and `(5 + 1) % 7`) practise wrapping around with `%` before the Write, and hint 2 works `'y', 3` through with numbers and no code.

### Typing pain

- **Typing `System.out.println();` (every Fix and Write).** It's long and slow to type on the phone keyboard. Wanted: a key on the symbol row that inserts `System.out.println();` with the cursor between the brackets, like IntelliJ's `sout`, and a second key for `System.out.print();`. Everything else was fine to type. **Fixed** (part 1).
- **Day 25, Predict item p3 (typed grid).** With the keyboard open the grid shows only three rows, so row 1 of a four-line answer scrolls out of view. Seen on the Pixel 6 by the builder in M16 (the answer was accepted). Known before Checkpoint A; M18 to fix. **Fixed** (part 1).

### Visuals

- Nothing in Stage 1: everything was clear and readable. Nothing to do.

### Pace

- **Most Stage 1 lessons: 20 to 30 minutes**, taking it slowly. Around 20 minutes would be ideal. **Deferred to P3**: Stage 1 lessons are inside the 20 to 30 minute band of the quality bar (item 10), and the note says they were done slowly; no lesson was cut. Stage 3's specification aims at about 20 minutes (2 or 3 Watch segments, 2 or 3 Predict items). Lessons changed in M18 got longer by one Predict item (Days 17, 18, 22, 23, 26, 28, 29) or by one Watch segment and one Predict item (Day 4, now marked 25 minutes).
- **Day 4: over 3 hours** (see Places I got stuck). **Fixed** (part 3), as above.
- **Day 23, Write.** It is close to Watch 2 (the same loop with another number), so it barely tests writing from scratch. Noted by the builder in M15 (CURRICULUM's Write for Day 23 is as specified; the quality bar item 7, "the from-scratch problem is new", is only weakly met). Known before Checkpoint A; M18 to decide whether the problem or Watch 2 changes. **Fixed** (part 2): the problem changed (the smallest square above n), Watch 2 did not.

### Bugs

- None in Stage 1: everything worked.

### Ideas

- None for now. No proposals were made.
