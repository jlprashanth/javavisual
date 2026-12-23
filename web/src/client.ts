import type { Call, GradedBug, GradedWrite, Language, Reply, Request, Watch, WriteInfo } from "./protocol";

interface Answered {
  json: string;
  /** All tries together, and how many there were (worker.ts). */
  ms: number;
  tries: number;
}

interface Pending {
  done: (result: Answered) => void;
  fail: (error: Error) => void;
}

const worker = new Worker(new URL("./worker.ts", import.meta.url), { type: "module" });
const pending = new Map<number, Pending>();
let next = 0;
let ready!: () => void;
let broken!: (error: Error) => void;
const loaded = new Promise<void>((resolve, reject) => {
  ready = resolve;
  broken = reject;
});

worker.onmessage = (event: MessageEvent<Reply>) => {
  const reply = event.data;
  if ("ready" in reply) return ready();
  const waiting = pending.get(reply.id);
  pending.delete(reply.id);
  if ("failure" in reply) waiting?.fail(new Error(reply.failure));
  else waiting?.done(reply);
};

worker.onerror = (event) => {
  const error = new Error(`The engine stopped: ${event.message || "it could not be loaded"}`);
  broken(error);
  for (const waiting of pending.values()) waiting.fail(error);
  pending.clear();
};

async function send(language: Language, call: Call, args: string[]) {
  await loaded;
  const id = ++next;
  return new Promise<Answered>((done, fail) => {
    pending.set(id, { done, fail });
    worker.postMessage({ id, language, call, args } satisfies Request);
  });
}

async function ask<T>(language: Language, call: Call, ...args: string[]): Promise<T & { ms: number; tries: number }> {
  const { json, ms, tries } = await send(language, call, args);
  const answer = JSON.parse(json);
  if (answer.error) throw new Error(answer.error);
  return { ...answer, ms, tries };
}

export const engine = {
  load: (language: Language) => send(language, "load", []),
  watch: (lesson: string) => ask<Watch>("java", "watch", lesson),
  writeInfo: (lesson: string) => ask<WriteInfo>("java", "writeInfo", lesson),
  gradeWrite: (lesson: string, generic: string, code: string) => ask<GradedWrite>("java", "gradeWrite", lesson, generic, code),
  gradeBug: (language: Language, lesson: string, generic: string) => ask<GradedBug>(language, "gradeBug", lesson, generic),
};
