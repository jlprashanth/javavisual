// The app's auto-indent (app/.../ui/editor/Indent.kt), rule for rule.
import type { Profile } from "./protocol";

export interface Replacement {
  from: number;
  to: number;
  text: string;
}

const isBlank = (text: string) => /^[ \t]*$/.test(text);
const lineStart = (text: string, offset: number) => (offset <= 0 ? 0 : text.lastIndexOf("\n", offset - 1) + 1);
const lineEnd = (text: string, offset: number) => {
  const at = text.indexOf("\n", offset);
  return at < 0 ? text.length : at;
};

/** Enter keeps the line's indentation, and adds one level after a block opener. */
export function indentAfter(text: string, cursor: number, profile: Profile): string {
  const before = text.substring(lineStart(text, cursor), cursor);
  const leading = /^[ \t]*/.exec(before)![0];
  const opens = before.replace(/[ \t]+$/, "").endsWith(profile.blockOpen);
  return opens ? leading + profile.indentUnit : leading;
}

/** How many characters in front of `start` a block closer typed there takes away. */
function outdent(text: string, start: number, end: number, profile: Profile): number {
  const before = text.substring(lineStart(text, start), start);
  const after = text.substring(end, lineEnd(text, end));
  if (!isBlank(before) || !isBlank(after)) return 0;
  const unit = profile.indentUnit;
  if (unit && before.endsWith(unit)) return unit.length;
  if (before.endsWith("\t")) return 1;
  return Math.min(before.length - before.replace(/ +$/, "").length, unit.length);
}

/** The change made when `typed` (Enter, Tab or a block closer) replaces the selection. */
export function typed(text: string, start: number, end: number, key: string, profile: Profile): Replacement {
  if (key === "\n") return { from: start, to: end, text: "\n" + indentAfter(text, start, profile) };
  if (key === "\t") return { from: start, to: end, text: profile.indentUnit };
  if (key === profile.blockClose) return { from: start - outdent(text, start, end, profile), to: end, text: key };
  return { from: start, to: end, text: key };
}

// iPhones put curly quotes and long dashes where code needs the plain ones ("i--" arrives as "i—").
const PLAIN: Record<string, string> = {
  "\u2018": "'", "\u2019": "'", "\u201A": "'", "\u201B": "'",
  "\u201C": '"', "\u201D": '"', "\u201E": '"', "\u201F": '"',
  "\u2013": "-", "\u2014": "--",
};
export const SMART = /[\u2018-\u201F\u2013\u2014]/g;
export const plain = (text: string) => text.replace(SMART, (c) => PLAIN[c] ?? c);
