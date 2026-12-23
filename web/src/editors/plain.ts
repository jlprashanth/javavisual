// The plain text area. Every change goes through execCommand, so the browser's own undo keeps working.
import { el } from "../dom";
import { plain, SMART, typed } from "../indent";
import type { Editor, EditorOptions } from "./types";

export function plainEditor(options: EditorOptions): Editor {
  const { profile, firstLineNumber } = options;
  const gutter = el("div", { class: "gutter", "aria-hidden": "true" });
  const area = el("textarea", {
    class: "plain-area",
    autocorrect: "off",
    autocapitalize: "off",
    autocomplete: "off",
    spellcheck: "false",
    wrap: "off",
    "aria-label": "Your code",
  });
  area.value = options.text;
  const element = el("div", { class: "plain-editor" }, gutter, area);

  const measure = document.createElement("canvas").getContext("2d")!;

  /** As in the app: after an edit, back to the start of the lines if the cursor can be seen from there. */
  function backToStart() {
    if (area.scrollLeft === 0) return;
    const style = getComputedStyle(area);
    measure.font = style.font;
    const line = area.value.slice(0, area.selectionStart).split("\n").pop()!;
    const x = parseFloat(style.paddingLeft) + measure.measureText(line).width;
    if (x + 24 < area.clientWidth) area.scrollLeft = 0;
  }

  function refresh() {
    const lines = area.value.split("\n").length;
    gutter.textContent = Array.from({ length: lines }, (_, i) => String(firstLineNumber + i)).join("\n");
    area.rows = lines;
    options.onChange(area.value);
    // After the browser has scrolled to the cursor itself.
    requestAnimationFrame(backToStart);
  }

  function replace(from: number, to: number, text: string) {
    area.focus({ preventScroll: true });
    area.setSelectionRange(from, to);
    const done = text === "" ? document.execCommand("delete") : document.execCommand("insertText", false, text);
    if (!done) {
      area.setRangeText(text, from, to, "end");
      refresh();
    }
  }

  const special = (key: string) => key === "\n" || key === "\t" || key === profile.blockClose;

  function type(key: string) {
    const change = typed(area.value, area.selectionStart, area.selectionEnd, key, profile);
    replace(change.from, change.to, change.text);
  }

  let applying = false;
  const apply = (action: () => void) => {
    applying = true;
    try {
      action();
    } finally {
      applying = false;
    }
  };

  area.addEventListener("beforeinput", (event) => {
    if (applying || event.isComposing) return;
    const key =
      event.inputType === "insertLineBreak" || event.inputType === "insertParagraph" || event.data === "\n"
        ? "\n"
        : event.inputType === "insertText" && event.data === profile.blockClose
          ? profile.blockClose
          : null;
    if (key === null) return;
    event.preventDefault();
    apply(() => type(key));
  });

  area.addEventListener("keydown", (event) => {
    if (event.key !== "Tab" || event.shiftKey) return;
    event.preventDefault();
    apply(() => type("\t"));
  });

  function straighten() {
    const found = [...area.value.matchAll(SMART)];
    if (found.length === 0) return;
    const cursor = plain(area.value.slice(0, area.selectionStart)).length;
    apply(() => {
      for (const match of found.reverse()) replace(match.index, match.index + 1, plain(match[0]));
      area.setSelectionRange(cursor, cursor);
    });
  }

  area.addEventListener("input", (event) => {
    const input = event as InputEvent;
    // Not while undoing: the undo would bring the curly quote back and it would be changed again, for ever.
    if (!applying && !input.isComposing && !input.inputType?.startsWith("history")) straighten();
    refresh();
  });
  area.addEventListener("compositionend", () => straighten());
  refresh();

  return {
    element,
    getText: () => area.value,
    focus: () => area.focus({ preventScroll: true }),
    type(key) {
      apply(() => (special(key) ? type(key) : replace(area.selectionStart, area.selectionEnd, key)));
    },
    snippet(text, cursor) {
      const from = area.selectionStart;
      apply(() => replace(from, area.selectionEnd, text));
      area.setSelectionRange(from + cursor, from + cursor);
    },
    move(by) {
      area.focus({ preventScroll: true });
      const { selectionStart: start, selectionEnd: end } = area;
      const to = start !== end ? (by < 0 ? start : end) : Math.max(0, Math.min(area.value.length, start + by));
      area.setSelectionRange(to, to);
    },
    undo() {
      area.focus({ preventScroll: true });
      apply(() => document.execCommand("undo"));
    },
    redo() {
      area.focus({ preventScroll: true });
      apply(() => document.execCommand("redo"));
    },
  };
}
