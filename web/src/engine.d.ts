// The compiled interpreters and grader (web/engine), one build per language. Each call answers once, with JSON text.
declare module "virtual:engine-java" {
  type Answer = (json: string) => void;
  export function watch(lesson: string, answer: Answer): void;
  export function writeInfo(lesson: string, answer: Answer): void;
  export function gradeWrite(lesson: string, generic: string, code: string, answer: Answer): void;
  export function gradeBug(lesson: string, generic: string, answer: Answer): void;
}

declare module "virtual:engine-typescript" {
  export function gradeBug(lesson: string, generic: string, answer: (json: string) => void): void;
}
