/** What the page and the engine's worker say to each other, and the shapes of the engine's answers. */

export type Language = "java" | "typescript";

/** `load` only fetches the language's engine, so that a time measured afterwards is the run's own. */
export type Call = "load" | "watch" | "writeInfo" | "gradeWrite" | "gradeBug";

export interface Request {
  id: number;
  language: Language;
  call: Call;
  args: string[];
}

export type Reply = { ready: true } | { id: number; json: string; ms: number; tries: number } | { id: number; failure: string };

export interface Variable {
  type: string;
  name: string;
  value: string;
  changed: boolean;
}

export interface WatchStep {
  line: number;
  /** start line, start column, end line, end column; from 1, the end excluded. */
  span: [number, number, number, number];
  narration: string;
  frame: string | null;
  /** Outermost first. */
  scopes: Variable[][];
  statics: Variable[];
  outLen: number;
}

export interface Watch {
  day: number;
  title: string;
  segmentTitle: string;
  source: string;
  editableFrom: number;
  editableCount: number;
  tokens: [string, number, number][];
  stdout: string;
  notes: { step: number; text: string }[];
  steps: WatchStep[];
}

export interface Profile {
  symbolKeys: string[];
  indentUnit: string;
  blockOpen: string;
  blockClose: string;
  snippetKeys: { label: string; text: string; cursor: number }[];
}

export interface WriteInfo {
  day: number;
  title: string;
  prompt: string[];
  exampleName: string;
  exampleExpected: string;
  header: string[];
  footer: string[];
  firstLineNumber: number;
  indent: number;
  profile: Profile;
}

export interface Graded {
  headline: string | null;
  why: string | null;
  /** The step of the learner's run the app would open its replay on. */
  step: number | null;
  steps: number | null;
  diff: { expected: string; actual: string; line: number; column: number } | null;
  rejected: { line: number; message: string; hint: string | null; kind: string }[];
}

export interface GradedWrite extends Graded {
  passed: boolean;
  tests: { label: string | null; input: string | null; passed: boolean; expected: string; actual: string }[];
}

export interface GradedBug extends Graded {
  day: number;
  passed: boolean;
  testsRun: number;
}
