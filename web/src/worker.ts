// The engines run here, so the page stays alive while a program runs. Each is fetched when first asked for.
import type { Language, Reply, Request } from "./protocol";

const engines: Record<Language, () => Promise<object>> = {
  java: () => import("virtual:engine-java"),
  typescript: () => import("virtual:engine-typescript"),
};

const post = (reply: Reply) => self.postMessage(reply);

/*
 * A worker has a small stack, smaller than the page's: in Chrome, a program that recurses 200
 * calls deep overflows it while the engine is still cold, and the runtime then says it could not
 * read the program. The failed runs make the browser optimize the engine, whose functions then
 * take less stack, so the same run is tried again. Day 78 passes on the third try.
 */
const OVERFLOWED = "JavaVisual could not read this program.";
const MAX_TRIES = 6;

self.onmessage = async (event: MessageEvent<Request>) => {
  const { id, language, call, args } = event.data;
  try {
    const engine = (await engines[language]()) as Record<string, (...all: unknown[]) => void>;
    if (call === "load") return post({ id, json: "{}", ms: 0, tries: 0 });
    const start = performance.now();
    let json: string;
    let tries = 0;
    do {
      json = await new Promise<string>((answer) => engine[call](...args, answer));
      tries++;
    } while (tries < MAX_TRIES && JSON.parse(json).headline === OVERFLOWED);
    post({ id, json, ms: performance.now() - start, tries });
  } catch (error) {
    post({ id, failure: String(error) });
  }
};

post({ ready: true });
