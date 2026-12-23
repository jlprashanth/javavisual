// Runs the compiled engine in Node on the four lessons the page uses, and prints what it answers.
//   node web/scripts/run-engine.mjs [folder to write the answers to]
import { readFileSync, writeFileSync, mkdirSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";
import * as engine from "../engine/build/generated/teavm/js/java.js";
import * as typescript from "../engine/build/generated/teavm/js/typescript.js";

const assets = join(dirname(fileURLToPath(import.meta.url)), "../../app/src/main/assets");
const read = (path) => readFileSync(join(assets, path), "utf8");
const lesson = (language, stage, id) => read(`lessons/${language}/${stage}/${id}.json`);
const day15 = lesson("java", "s02", "java-s02-l03");
const generic = { java: read("feedback/generic_java.json"), typescript: read("feedback/generic_typescript.json") };
const ask = (call, ...args) => new Promise((resolve) => call(...args, resolve));

const solution = JSON.parse(day15).write.solution.join("\n");
const cases = {
  watch: () => ask(engine.watch, day15),
  writeInfo: () => ask(engine.writeInfo, day15),
  writeSolution: () => ask(engine.gradeWrite, day15, generic.java, solution),
  writeOneShort: () => ask(engine.gradeWrite, day15, generic.java, solution.replace("i <= 10", "i < 10")),
  writeEmpty: () => ask(engine.gradeWrite, day15, generic.java, ""),
  writeSyntaxError: () => ask(engine.gradeWrite, day15, generic.java, solution.replace(";", "")),
  writeEndless: () => ask(engine.gradeWrite, day15, generic.java, "while (true) {\n}"),
  day19: () => ask(engine.gradeBug, lesson("java", "s02", "java-s02-l07"), generic.java),
  day78: () => ask(engine.gradeBug, lesson("java", "s05", "java-s05-l16"), generic.java),
  typescript14: () => ask(typescript.gradeBug, lesson("typescript", "s01", "typescript-s01-l14"), generic.typescript),
};

const out = process.argv[2];
if (out) mkdirSync(out, { recursive: true });
for (const [name, run] of Object.entries(cases)) {
  const start = performance.now();
  const answer = await run();
  const ms = Math.round(performance.now() - start);
  if (out) writeFileSync(join(out, `${name}.json`), answer);
  const short = ["watch", "writeInfo"].includes(name) ? answer.slice(0, 200) : answer.slice(0, 500);
  console.log(`== ${name}: ${ms} ms, ${answer.length} chars\n${short}`);
}
