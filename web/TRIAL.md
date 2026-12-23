# Web trial

A throwaway trial on branch `web-trial`: can JavaVisual also run as a web app? Nothing outside `web/` is changed.
Served from <https://jlprashanth.github.io/javavisual/> (branch `gh-pages`, built files only).

**Answer: the engine can.** The app's interpreters and Grader, compiled to JavaScript with TeaVM, give answers
byte-identical to the JVM's for everything tried. The open question is stack size on a phone (below).

## Build and publish

From the repository root (JDK 21):

```
.\gradlew.bat -p web/engine generateJavaScript     # java.js and typescript.js
cd web; npm ci; npm run build                      # web/dist
```

`npm run dev` serves the page while working on it. To publish, put the contents of `web/dist` and an empty
`.nojekyll` at the root of `gh-pages`.

Checks without a browser: `node web/scripts/run-engine.mjs <folder>` writes the engine's answers, and
`.\gradlew.bat -p web/engine jvmAnswers` writes the JVM's to `web/engine/build/jvm-answers`. Compare the folders.

## What is here

- `engine/`: a Gradle build of its own. `patchSources` copies the sources of `:trace`, `:interp-java`, `:interp-ts`
  and `:lesson` and patches the copy. A patch that no longer finds its text stops the build.
- `src/`: the page (plain TypeScript, Vite). The engine runs in a Web Worker.
- The page holds four lesson files (Java Days 15, 19, 78, TypeScript Day 14) and the two feedback files, read from
  `app/src/main/assets` at build time. **The published files are public and include those lessons' solutions.**

## Where this differs from the recipe

1. **One engine per language** instead of one. With both in one build, TypeScript's coroutines (threads that wait)
   make TeaVM rewrite the Java interpreter too. Day 78 then needed about 750 KB of stack; the Java engine alone
   needs about 550 KB, is 1.4 MB instead of 4.7 MB, and runs Day 19 faster.
2. A third patch in `Coroutine.kt`: TeaVM has no `Thread(ThreadGroup, ...)` constructor, so it is
   `Thread({ run() }, name)`.

## Speed: Day 19

The planted bug never ends, so each test runs to the step limit. The phone check stops at the first failing test
(`gradeBugJson` in `engine/.../Logic.kt`). A Fix has no mutants, so the feedback comes from that test alone and is
the same. In Node: 1.4 s with all three tests, 0.47 s with one (before the engines were split). The Write tab runs
every test, as the app does, so an endless loop there takes about five times as long as one test.

## Stack size: the one real problem

A worker's stack is smaller than the page's (Chrome: under half), and it cannot be set. Day 78 recurses 200 calls
deep. In a fresh Chrome worker it overflowed, and the runtime answered "JavaVisual could not read this program."
Once the browser has optimised the engine it takes less stack, so `worker.ts` runs an overflowed program again, up
to six times. In desktop Chrome, Day 78 passes on the second or third try, and the phone check's report says which.

This is a workaround that depends on the browser. **It has not been tried on an iPhone**, whose workers may have
less stack than anything tested here. The Phone check button is the test.

## Checked

In headless Chrome and headless WebKit on Windows, 390 x 844, touch:

- All three phone checks give the expected headline and step.
- Day 15's solution, typed key by key, passes all five tests in both editors.
- Watch: Next and Previous. Write: symbol, `println`, Tab, undo and redo keys, auto-indent, curly quotes and long
  dashes made plain (sent as inserted text), the key row pinned above a faked keyboard.

Desktop timings (the phone's will be slower): Day 19 about 0.5 s, Day 78 under 0.1 s, TypeScript Day 14 about
0.1 s, Day 15's Write under 0.1 s.

**Not checked:** any real phone; a real phone keyboard (autocorrect, suggestions, smart punctuation); the key row
with a real keyboard open. The app found that the Pixel's keyboard ignored "no autocorrect" and turned `i` into `I`
(`CodeEditor.kt`), so type `i` and `args` on the phone and look.

## Download size (gzip, 1 kB = 1000 bytes)

| Part | kB |
|---|---|
| Page, styles and worker (of which CodeMirror about 120) | 140 |
| Java engine | 415 |
| TypeScript engine, fetched only by the phone check | 561 |

Watch and Write need about 555 kB; everything is about 1.1 MB. Uncompressed: 4.3 MB.

## The two editors

- **Plain text:** nothing to download, and the phone's own selection, cursor and undo. No colours.
- **CodeMirror 6:** colours, and its own undo and selection, for about 120 kB. Its indentation is replaced by the
  app's rules.

Both behave the same in the desktop checks. The difference that matters is how they feel with a phone keyboard.

## What a full port would need

1. **The stack.** A real fix in place of the retry: an evaluator that keeps its own stack, or (cheaper) checking
   on the target phones that the deepest lesson programs fit.
2. **Conformance in the browser:** the whole catalog and every lesson program through the JavaScript engine against
   the JDK and Node, as the on-device check does on the phone. Only four lessons were tried here. Days 130 and 141
   count some sorting steps differently: accepted here, to be settled in a port, since the learner sees those steps.
3. **Traces:** Watch here sends every step to the page at once. A replay of 20,000 steps needs the worker to keep
   the trace and send one step at a time.
4. **The app itself:** warm-up, Predict, Trace, Fix, hard gating, the Learn screen, Lab, settings, the player's
   tabs and the twelve visualizers, rewritten for the web.
5. **Progress safety:** storage in the browser (IndexedDB), with export and import. Safari can clear a site's data
   after some days without a visit unless it is added to the home screen.
6. **Offline and install:** a manifest and a service worker.
