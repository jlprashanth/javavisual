// Test-time oracle for the TypeScript track (docs/ARCHITECTURE.md section 15.2, item 5).
//
// Reads a JSON array of {id, source, maxMs?} from stdin and writes a JSON array to stdout:
//   {id, diagnostics: [{code, line, col, message}], stdout, error: {name, message} | null, timedOut}
// `diagnostics` are the real TypeScript compiler's (strict mode); `stdout`/`error` come from real Node.js
// running the program (types erased by the compiler's own transpiler). Nothing here ships in the app.
import ts from "typescript";
import { spawnSync } from "node:child_process";
import { mkdtempSync, writeFileSync, rmSync, readFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const options = {
  target: ts.ScriptTarget.ES2022,
  lib: ["lib.es2022.d.ts"],
  module: ts.ModuleKind.CommonJS,
  moduleDetection: ts.ModuleDetectionKind.Force,
  strict: true,
  noEmit: true,
  types: ["node"],
  typeRoots: [join(here, "node_modules", "@types")],
  skipLibCheck: true,
};

// One host that keeps the parsed library files between programs.
const libCache = new Map();
function makeHost(fileName, text) {
  const base = ts.createCompilerHost(options, true);
  return {
    ...base,
    getSourceFile(name, languageVersion, onError, shouldCreate) {
      if (name === fileName) return ts.createSourceFile(name, text, languageVersion, true);
      let cached = libCache.get(name);
      if (!cached) {
        cached = base.getSourceFile(name, languageVersion, onError, shouldCreate);
        libCache.set(name, cached);
      }
      return cached;
    },
    fileExists: (name) => name === fileName || base.fileExists(name),
    readFile: (name) => (name === fileName ? text : base.readFile(name)),
    writeFile() {},
  };
}

function diagnose(source) {
  // TypeScript names files with forward slashes on every system; on Windows `join` gives backslashes,
  // the host below would not recognise the file and tsc would answer TS6053 for every program.
  const fileName = join(here, "program.ts").replace(/\\/g, "/");
  const program = ts.createProgram([fileName], options, makeHost(fileName, source));
  const out = [];
  for (const d of ts.getPreEmitDiagnostics(program)) {
    if (!d.file || d.file.fileName !== fileName) {
      out.push({ code: d.code, line: 0, col: 0, message: ts.flattenDiagnosticMessageText(d.messageText, "\n") });
      continue;
    }
    const { line, character } = d.file.getLineAndCharacterOfPosition(d.start ?? 0);
    out.push({ code: d.code, line: line + 1, col: character + 1, message: ts.flattenDiagnosticMessageText(d.messageText, "\n") });
  }
  return out;
}

const dir = mkdtempSync(join(tmpdir(), "jv-oracle-"));
const hook = join(dir, "hook.cjs");
writeFileSync(hook, `
const fs = require("fs");
process.on("uncaughtException", (e) => {
  let name = "Error", message = String(e);
  if (e && typeof e === "object") { name = e.name ?? name; message = e.message ?? message; }
  else { name = "(thrown " + typeof e + ")"; }
  fs.writeSync(3, JSON.stringify({ name, message }));
  process.exit(1);
});
`);

function execute(source, maxMs) {
  const js = ts.transpileModule(source, { compilerOptions: { target: ts.ScriptTarget.ES2022, module: ts.ModuleKind.CommonJS } }).outputText;
  const file = join(dir, "program.cjs");
  writeFileSync(file, js);
  const res = spawnSync(process.execPath, ["-r", hook, file], {
    encoding: "utf8",
    timeout: maxMs,
    maxBuffer: 64 * 1024 * 1024,
    stdio: ["ignore", "pipe", "pipe", "pipe"],
  });
  const timedOut = res.error && res.error.code === "ETIMEDOUT";
  let error = null;
  if (res.output && res.output[3]) {
    try { error = JSON.parse(res.output[3]); } catch { /* ignore */ }
  }
  return { stdout: res.stdout ?? "", error, timedOut: !!timedOut };
}

const input = JSON.parse(readFileSync(0, "utf8"));
const results = [];
for (const item of input) {
  const diagnostics = diagnose(item.source);
  const ran = item.noRun ? { stdout: "", error: null, timedOut: false } : execute(item.source, item.maxMs ?? 10000);
  results.push({ id: item.id, diagnostics, ...ran });
}
rmSync(dir, { recursive: true, force: true });
process.stdout.write(JSON.stringify(results));
