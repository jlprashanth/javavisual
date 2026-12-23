// CodeMirror 6, with the app's indentation rules in place of its own.
import { defaultKeymap, history, historyKeymap, redo, undo } from "@codemirror/commands";
import { java } from "@codemirror/lang-java";
import { HighlightStyle, syntaxHighlighting } from "@codemirror/language";
import { EditorSelection, EditorState, Prec, Text, type ChangeSpec } from "@codemirror/state";
import { drawSelection, EditorView, keymap, lineNumbers } from "@codemirror/view";
import { tags } from "@lezer/highlight";
import { plain, SMART, typed } from "../indent";
import type { Editor, EditorOptions } from "./types";

/** As in the app: after an edit, back to the start of the lines if the cursor can be seen from there. */
const backToStart = EditorView.updateListener.of((update) => {
  if (!update.docChanged) return;
  update.view.requestMeasure({
    read: (view) => {
      const at = view.coordsAtPos(view.state.selection.main.head);
      return at && at.left - view.scrollDOM.getBoundingClientRect().left + view.scrollDOM.scrollLeft;
    },
    write: (x, view) => {
      if (x !== null && x + 24 < view.scrollDOM.clientWidth) view.scrollDOM.scrollLeft = 0;
    },
  });
});

const colors = HighlightStyle.define([
  { tag: [tags.keyword, tags.modifier], color: "var(--keyword)" },
  { tag: [tags.typeName, tags.standard(tags.typeName), tags.className], color: "var(--type)" },
  { tag: [tags.number, tags.bool, tags.null], color: "var(--number)" },
  { tag: tags.string, color: "var(--string)" },
  { tag: tags.character, color: "var(--char)" },
  { tag: tags.comment, color: "var(--comment)" },
  { tag: [tags.operator, tags.punctuation], color: "var(--operator)" },
]);

/** iPhones insert curly quotes and long dashes; whatever arrives is made plain in the same change. */
const plainText = EditorState.transactionFilter.of((transaction) => {
  if (!transaction.docChanged || transaction.isUserEvent("undo") || transaction.isUserEvent("redo")) return transaction;
  const fixes: ChangeSpec[] = [];
  transaction.changes.iterChanges((_fromA, _toA, fromB, _toB, inserted: Text) => {
    for (const match of inserted.toString().matchAll(SMART)) {
      const at = fromB + match.index;
      fixes.push({ from: at, to: at + 1, insert: plain(match[0]) });
    }
  });
  return fixes.length === 0 ? transaction : [transaction, { changes: fixes, sequential: true }];
});

export function codeMirrorEditor(options: EditorOptions): Editor {
  const { profile, firstLineNumber } = options;

  function type(view: EditorView, key: string): boolean {
    const { from, to } = view.state.selection.main;
    const change = typed(view.state.doc.toString(), from, to, key, profile);
    view.dispatch({
      changes: { from: change.from, to: change.to, insert: change.text },
      selection: EditorSelection.cursor(change.from + change.text.length),
      scrollIntoView: true,
      userEvent: "input.type",
    });
    return true;
  }

  const view = new EditorView({
    state: EditorState.create({
      doc: options.text,
      extensions: [
        Prec.highest(
          keymap.of([
            { key: "Enter", run: (v) => type(v, "\n") },
            { key: "Shift-Enter", run: (v) => type(v, "\n") },
            { key: "Tab", run: (v) => type(v, "\t") },
          ]),
        ),
        EditorView.inputHandler.of((v, _from, _to, text) => text === profile.blockClose && type(v, text)),
        lineNumbers({ formatNumber: (line) => String(line + firstLineNumber - 1) }),
        history(),
        drawSelection(),
        java(),
        syntaxHighlighting(colors),
        keymap.of([...defaultKeymap, ...historyKeymap]),
        plainText,
        backToStart,
        EditorView.contentAttributes.of({
          autocorrect: "off",
          autocapitalize: "off",
          autocomplete: "off",
          spellcheck: "false",
          "aria-label": "Your code",
        }),
        EditorView.updateListener.of((update) => {
          if (update.docChanged) options.onChange(update.state.doc.toString());
        }),
      ],
    }),
  });

  return {
    element: view.dom,
    getText: () => view.state.doc.toString(),
    focus: () => view.focus(),
    type(key) {
      view.focus();
      if (key === "\n" || key === "\t" || key === profile.blockClose) type(view, key);
      else view.dispatch(view.state.replaceSelection(key), { scrollIntoView: true, userEvent: "input.type" });
    },
    snippet(text, cursor) {
      view.focus();
      const { from, to } = view.state.selection.main;
      view.dispatch({
        changes: { from, to, insert: text },
        selection: EditorSelection.cursor(from + cursor),
        scrollIntoView: true,
        userEvent: "input.type",
      });
    },
    move(by) {
      view.focus();
      const range = view.state.selection.main;
      const to = !range.empty ? (by < 0 ? range.from : range.to) : Math.max(0, Math.min(view.state.doc.length, range.head + by));
      view.dispatch({ selection: EditorSelection.cursor(to), scrollIntoView: true });
    },
    undo() {
      view.focus();
      undo(view);
    },
    redo() {
      view.focus();
      redo(view);
    },
  };
}
