// Phone check: the three planted bugs, graded on this phone, with how long each took.
import { engine } from "./client";
import { el } from "./dom";
import type { Language } from "./protocol";
import { DAY19, DAY78, JAVA_FEEDBACK, TS_DAY14, TS_FEEDBACK } from "./lessons";

const CHECKS: { name: string; language: Language; lesson: string; feedback: string; headline: string; step: number }[] = [
  { name: "Day 19", language: "java", lesson: DAY19, feedback: JAVA_FEEDBACK, headline: "The program did not stop.", step: 10 },
  { name: "Day 78", language: "java", lesson: DAY78, feedback: JAVA_FEEDBACK, headline: "The program crashed on line 6.", step: 399 },
  {
    name: "TypeScript Day 14",
    language: "typescript",
    lesson: TS_DAY14,
    feedback: TS_FEEDBACK,
    headline: 'Line 2, position 1: expected "f", but your code printed "s".',
    step: 4,
  },
];

/** The browser's name, from its user agent. Every browser on an iPhone is Safari's engine with its own name. */
export function browserName(agent: string): string {
  const device = /iPhone/.test(agent) ? "iPhone" : /iPad/.test(agent) ? "iPad" : /Android/.test(agent) ? "Android" : "computer";
  const names: [RegExp, string][] = [
    [/CriOS\/(\d+)/, "Chrome"],
    [/FxiOS\/(\d+)/, "Firefox"],
    [/EdgiOS\/(\d+)|EdgA?\/(\d+)/, "Edge"],
    [/OPT?\/(\d+)|OPR\/(\d+)/, "Opera"],
    [/SamsungBrowser\/(\d+)/, "Samsung Internet"],
    [/Firefox\/(\d+)/, "Firefox"],
    [/HeadlessChrome\/(\d+)|Chrome\/(\d+)/, "Chrome"],
    [/Version\/(\d+).*Safari/, "Safari"],
  ];
  for (const [pattern, name] of names) {
    const found = pattern.exec(agent);
    if (found) return `${name} ${found.slice(1).find(Boolean)} (${device})`;
  }
  return `Unknown browser (${device})`;
}

export function checkPage(host: HTMLElement) {
  const run = el("button", { class: "button" }, "Phone check");
  const report = el("pre", { class: "output report" });
  const copy = el("button", { class: "button outlined" }, "Copy");
  const after = el("div", { class: "check-result" }, report, copy);
  after.hidden = true;

  run.onclick = async () => {
    run.disabled = true;
    after.hidden = false;
    copy.disabled = true;
    const lines = [`JavaVisual web trial: phone check`, `Browser: ${browserName(navigator.userAgent)}`, navigator.userAgent, ""];
    const show = (now?: string) => (report.textContent = [...lines, ...(now ? [now] : [])].join("\n"));
    show("Loading the engine…");
    try {
      for (const check of CHECKS) {
        show(`${check.name}: loading…`);
        try {
          await engine.load(check.language);
          show(`${check.name}: running…`);
          const got = await engine.gradeBug(check.language, check.lesson, check.feedback);
          const passed = got.headline === check.headline && got.step === check.step;
          // More than one try: the first overflowed the worker's stack (worker.ts).
          const tries = got.tries > 1 ? ` (${got.tries} tries)` : "";
          lines.push(`${check.name}: ${passed ? "pass" : "FAIL"}, ${Math.round(got.ms)} ms${tries}`);
          if (!passed) lines.push(`  got: ${got.headline} (step ${got.step})`, `  expected: ${check.headline} (step ${check.step})`);
        } catch (error) {
          lines.push(`${check.name}: FAIL`, `  ${error}`);
        }
        show();
      }
    } catch (error) {
      lines.push(String(error));
      show();
    }
    run.disabled = false;
    copy.disabled = false;
  };

  copy.onclick = async () => {
    try {
      await navigator.clipboard.writeText(report.textContent ?? "");
      copy.textContent = "Copied";
    } catch {
      getSelection()?.selectAllChildren(report);
      copy.textContent = "Selected: copy it from the menu";
    }
    setTimeout(() => (copy.textContent = "Copy"), 2500);
  };

  host.replaceChildren(el("p", {}, "Grades three lessons' buggy code on this phone and times each one."), run, after);
}
