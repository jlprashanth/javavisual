// Fills `stdout: @RECORD` in docs/catalog-ts/*.md with the output of real Node.js, and reports what the
// real TypeScript compiler says about every program, so a catalog author can check it.
// Usage: node scripts/ts-tools/record-catalog.mjs [--report] [docs/catalog-ts]
import { readFileSync, writeFileSync, readdirSync } from "node:fs";
import { spawnSync } from "node:child_process";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const args = process.argv.slice(2);
const report = args.includes("--report");
const dir = args.find((a) => !a.startsWith("--")) ?? join(here, "..", "..", "docs", "catalog-ts");

const files = readdirSync(dir).filter((f) => f.endsWith(".md")).sort();
const jobs = [];
const texts = new Map();
for (const f of files) {
  const text = readFileSync(join(dir, f), "utf8");
  texts.set(f, text);
  const re = /### (TC-[A-Z]+\d+) · .*?\n[\s\S]*?```case\n([\s\S]*?)```[\s\S]*?```ts\n([\s\S]*?)```/g;
  let m;
  while ((m = re.exec(text))) jobs.push({ id: m[1], file: f, caseBlock: m[2], source: m[3], maxMs: 4000 });
}
const res = spawnSync(process.execPath, [join(here, "oracle.mjs")], { input: JSON.stringify(jobs.map(({ id, source, maxMs }) => ({ id, source, maxMs }))), encoding: "utf8", maxBuffer: 1 << 28 });
if (res.status !== 0) { console.error(res.stderr); process.exit(1); }
const answers = new Map(JSON.parse(res.stdout).map((a) => [a.id, a]));

for (const job of jobs) {
  const a = answers.get(job.id);
  const kind = /kind: (\S+)/.exec(job.caseBlock)[1];
  if (report) {
    const d = a.diagnostics.map((x) => `TS${x.code}@${x.line}:${x.col}`).join(" ");
    console.log(`${job.id} [${kind}] tsc: ${d || "clean"}${a.error ? `  throws ${a.error.name}: ${a.error.message}` : ""}${a.timedOut ? " TIMEOUT" : ""}`);
  }
}
if (!report) {
  for (const [f, text] of texts) {
    let out = text;
    for (const job of jobs.filter((j) => j.file === f)) {
      if (!job.caseBlock.includes("@RECORD")) continue;
      const a = answers.get(job.id);
      if (a.diagnostics.length) { console.error(`${job.id}: the compiler rejects this program: ${JSON.stringify(a.diagnostics)}`); process.exitCode = 1; continue; }
      const json = JSON.stringify(a.stdout);
      out = out.replace(new RegExp(`(id: ${job.id}\\n[\\s\\S]*?)stdout: @RECORD`), (_, pre) => `${pre}stdout: ${json}`);
    }
    writeFileSync(join(dir, f), out);
  }
}
