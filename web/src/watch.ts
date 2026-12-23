// Watch: the lesson's first program, one step at a time.
import { engine } from "./client";
import { el } from "./dom";
import { DAY15 } from "./lessons";
import type { Variable } from "./protocol";

export async function watchPage(host: HTMLElement) {
  const watch = await engine.watch(DAY15);
  const lines = watch.source.replace(/\n+$/, "").split("\n");
  const starts = lines.reduce<number[]>((all, line, i) => (all.push(i === 0 ? 0 : all[i - 1] + lines[i - 1].length + 1), all), []);
  let at = 0;

  const code = el("div", { class: "code" });
  const narration = el("div", { class: "narration", "aria-live": "polite" });
  const note = el("div", { class: "note" });
  const variables = el("div", { class: "card" });
  const output = el("pre", { class: "output" });
  const counter = el("span", { class: "counter" });
  const previous = el("button", { class: "button outlined" }, "Previous");
  const next = el("button", { class: "button" }, "Next");

  /** One line of code as colored pieces; the part the step is about is underlined. */
  function codeLine(index: number, from: number, to: number): DocumentFragment {
    const start = starts[index];
    const end = start + lines[index].length;
    const editable = index + 1 >= watch.editableFrom && index + 1 < watch.editableFrom + watch.editableCount;
    const cuts = new Set([start, end]);
    for (const [, a, b] of watch.tokens) if (b > start && a < end) cuts.add(Math.max(a, start)).add(Math.min(b, end));
    for (const offset of [from, to]) if (offset > start && offset < end) cuts.add(offset);
    const sorted = [...cuts].sort((a, b) => a - b);
    const out = document.createDocumentFragment();
    for (let i = 0; i + 1 < sorted.length; i++) {
      const [a, b] = [sorted[i], sorted[i + 1]];
      const token = editable ? watch.tokens.find(([, s, e]) => s <= a && e >= b) : undefined;
      const classes = [editable ? "" : "dimmed", token ? `t-${token[0].toLowerCase()}` : "", a >= from && b <= to ? "span" : ""];
      out.append(el("span", { class: classes.join(" ").trim() }, watch.source.slice(a, b)));
    }
    return out;
  }

  function row(variable: Variable) {
    return el(
      "div",
      { class: "variable" },
      `${variable.type} ${variable.name} = `,
      el("span", { class: variable.changed ? "value changed" : "value" }, variable.value),
    );
  }

  /** Each scope's box sits inside the box of the block around it. */
  function boxes(scopes: Variable[][], index = 0): HTMLElement {
    const box = el("div", { class: "scope" }, ...scopes[index].map(row));
    if (index + 1 < scopes.length) box.append(boxes(scopes, index + 1));
    return box;
  }

  function show() {
    const step = watch.steps[at];
    const offset = (line: number, column: number) => (line > lines.length ? watch.source.length : starts[line - 1] + column - 1);
    const [startLine, startColumn, endLine, endColumn] = step.span;
    const from = offset(startLine, startColumn);
    const to = offset(endLine, endColumn);
    code.replaceChildren(
      ...lines.map((_, i) =>
        el(
          "div",
          { class: i + 1 === step.line ? "code-line current" : "code-line" },
          el("span", { class: "number" }, String(i + 1)),
          el("span", { class: "text" }, codeLine(i, from, to)),
        ),
      ),
    );
    narration.textContent = step.narration;
    const said = watch.notes.filter((n) => n.step === at).map((n) => n.text);
    note.textContent = said.join("\n");
    note.hidden = said.length === 0;
    variables.replaceChildren(
      el("h3", {}, step.frame ?? "Empty call stack"),
      step.scopes.length > 0 ? boxes(step.scopes) : el("p", { class: "quiet" }, "No variables yet."),
      ...step.statics.map(row),
    );
    const printed = watch.stdout.slice(0, step.outLen);
    output.textContent = printed || "Nothing printed yet.";
    output.classList.toggle("quiet", !printed);
    counter.textContent = `${at + 1} / ${watch.steps.length}`;
    previous.disabled = at === 0;
    next.disabled = at === watch.steps.length - 1;
  }

  previous.onclick = () => {
    at = Math.max(0, at - 1);
    show();
  };
  next.onclick = () => {
    at = Math.min(watch.steps.length - 1, at + 1);
    show();
  };

  host.replaceChildren(
    el("p", { class: "quiet" }, `Day ${watch.day} · ${watch.segmentTitle}`),
    code,
    narration,
    note,
    variables,
    el("h3", { class: "label" }, "Output"),
    output,
    el("div", { class: "transport" }, previous, counter, next),
  );
  show();
}
