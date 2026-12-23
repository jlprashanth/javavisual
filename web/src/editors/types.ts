import type { Profile } from "../protocol";

/** What the key row and the page need from either editor. */
export interface Editor {
  /** The element to put on the page. */
  readonly element: HTMLElement;
  getText(): string;
  focus(): void;
  /** A symbol key or Tab, with the app's indentation rules. */
  type(key: string): void;
  /** `println`: the code, with the cursor between the brackets. */
  snippet(text: string, cursor: number): void;
  move(by: -1 | 1): void;
  undo(): void;
  redo(): void;
}

export interface EditorOptions {
  text: string;
  profile: Profile;
  /** The number of the first line of the learner's code in the whole program. */
  firstLineNumber: number;
  onChange: (text: string) => void;
}
