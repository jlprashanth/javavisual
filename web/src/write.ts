// Write: Day 15's program from an empty editor, graded by the app's Grader.
import { engine } from "./client";
import { el } from "./dom";
import { codeMirrorEditor } from "./editors/codemirror";
import { plainEditor } from "./editors/plain";
import type { Editor } from "./editors/types";
import { DAY15, JAVA_FEEDBACK } from "./lessons";
import type { GradedWrite } from "./protocol";

export async function writePage(host: HTMLElement) {
  const info = await engine.writeInfo(DAY15);
  const factories = { plain: plainEditor, codemirror: codeMirrorEditor };
  let kind: keyof typeof factories = "plain";
  let text = "";
  let editor: Editor;

  const slot = el("div", { class: "editor-slot" });
  const header = el("div", { class: "frame-lines" });
  const footer = el("div", { class: "frame-lines" });
  const frame = el("div", { class: "editor-frame" }, header, slot, footer);
  frame.style.setProperty("--indent", `${info.indent}ch`);
  const keys = el("div", { class: "keys" });
  const keysHome = el("div", { class: "keys-home" }, keys);
  const run = el("button", { class: "button" }, "Run tests");
  const results = el("div", { class: "results", "aria-live": "polite" });

  const lines = (all: string[], first: number) =>
    all.map((line, i) =>
      el("div", { class: "code-line" }, el("span", { class: "number" }, String(first + i)), el("span", { class: "text dimmed" }, line)),
    );

  function frameLines() {
    footer.replaceChildren(...lines(info.footer, info.firstLineNumber + text.split("\n").length));
  }
  header.replaceChildren(...lines(info.header, info.firstLineNumber - info.header.length));

  function open(which: keyof typeof factories) {
    kind = which;
    editor = factories[kind]({
      text,
      profile: info.profile,
      firstLineNumber: info.firstLineNumber,
      onChange: (now) => {
        text = now;
        frameLines();
      },
    });
    slot.replaceChildren(editor.element);
    frameLines();
  }

  // A key must not take the focus, or the phone's keyboard would close.
  function key(label: string, action: () => void, name?: string) {
    const button = el("button", { class: "key", type: "button", ...(name ? { "aria-label": name } : {}) }, label);
    button.addEventListener("pointerdown", (event) => event.preventDefault());
    button.addEventListener("mousedown", (event) => event.preventDefault());
    button.addEventListener("click", action);
    return button;
  }
  keys.append(
    key("Tab", () => editor.type("\t")),
    ...info.profile.snippetKeys.map((s) => key(s.label, () => editor.snippet(s.text, s.cursor), `Insert ${s.text}`)),
    ...info.profile.symbolKeys.map((symbol) => key(symbol, () => editor.type(symbol))),
    key("←", () => editor.move(-1), "Cursor left"),
    key("→", () => editor.move(1), "Cursor right"),
    key("Undo", () => editor.undo()),
    key("Redo", () => editor.redo()),
  );

  // With the keyboard open the key row sits directly above it; otherwise under the editor.
  const view = window.visualViewport;
  function placeKeys() {
    const covered = view ? window.innerHeight - view.height - view.offsetTop : 0;
    const typing = frame.contains(document.activeElement) && covered > 80;
    keys.classList.toggle("pinned", typing);
    keys.style.bottom = typing ? `${covered}px` : "";
  }
  view?.addEventListener("resize", placeKeys);
  view?.addEventListener("scroll", placeKeys);
  frame.addEventListener("focusin", placeKeys);
  frame.addEventListener("focusout", () => setTimeout(placeKeys, 0));

  const choices = (Object.keys(factories) as (keyof typeof factories)[]).map((which) => {
    const button = el(
      "button",
      { class: "choice", type: "button", "aria-pressed": String(which === kind) },
      which === "plain" ? "Plain text" : "CodeMirror",
    );
    button.onclick = () => {
      if (which === kind) return;
      open(which);
      choices.forEach((other) => other.setAttribute("aria-pressed", String(other === button)));
    };
    return button;
  });

  const output = (label: string, value: string, mark: number) => {
    const printed = value.replace(/\n+$/, "");
    const block = el("pre", { class: "output" });
    if (!printed) block.append(el("span", { class: "quiet" }, "(nothing)"));
    else printed.split("\n").forEach((line, i) => block.append(el("div", i + 1 === mark ? { class: "differs" } : {}, line || " ")));
    return el("div", {}, el("h4", {}, label), block);
  };

  function show(graded: GradedWrite & { ms: number }) {
    const passed = graded.tests.filter((t) => t.passed).length;
    const firstFailed = graded.tests.findIndex((t) => !t.passed);
    const summary = graded.passed
      ? "All tests passed."
      : graded.tests.length > 0
        ? `Tests passed: ${passed} of ${graded.tests.length}`
        : "The program could not run.";
    results.replaceChildren(
      el("h3", { class: graded.passed ? "summary passed" : "summary failed" }, summary),
      ...(graded.rejected.length > 0
        ? graded.rejected.map((d) =>
            el("p", { class: "diagnostic" }, el("strong", {}, `Line ${d.line} `), d.message, d.hint ? ` ${d.hint}` : ""),
          )
        : graded.headline
          ? [el("p", { class: "headline" }, graded.headline)]
          : []),
      ...(graded.why ? [el("p", { class: "why" }, graded.why)] : []),
      ...graded.tests.map((test, i) => {
        const name = test.label === null ? test.input! : test.input === null ? test.label : `${test.label}: ${test.input}`;
        const mark = el("span", { class: test.passed ? "mark passed" : "mark failed", "aria-label": test.passed ? "passed" : "failed" }, test.passed ? "✓" : "✗");
        const details = el(
          "details",
          { class: "test" },
          el("summary", {}, mark, name),
          output("Expected", test.expected, i === firstFailed ? (graded.diff?.line ?? 0) : 0),
          output("Your output", test.actual, i === firstFailed ? (graded.diff?.line ?? 0) : 0),
        );
        details.open = i === firstFailed;
        return details;
      }),
      el("p", { class: "quiet" }, `Graded in ${Math.round(graded.ms)} ms`),
    );
  }

  run.onclick = async () => {
    run.disabled = true;
    results.replaceChildren(el("p", { class: "quiet" }, "Running…"));
    try {
      show(await engine.gradeWrite(DAY15, JAVA_FEEDBACK, text));
    } catch (error) {
      results.replaceChildren(el("p", { class: "diagnostic" }, String(error)));
    } finally {
      run.disabled = false;
    }
  };

  host.replaceChildren(
    el("p", { class: "quiet" }, `Day ${info.day} · ${info.title}`),
    el("div", { class: "task" }, ...info.prompt.map((line) => el("p", {}, line))),
    el("h3", { class: "label" }, `Example: ${info.exampleName}. It must print:`),
    el("pre", { class: "output" }, info.exampleExpected),
    el("div", { class: "switch", role: "group", "aria-label": "Editor" }, ...choices),
    frame,
    keysHome,
    run,
    results,
  );
  open(kind);
}
