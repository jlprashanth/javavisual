import { checkPage } from "./check";
import { el } from "./dom";
import "./style.css";
import { watchPage } from "./watch";
import { writePage } from "./write";

const PAGES = [
  { id: "watch", title: "Watch", build: watchPage },
  { id: "write", title: "Write", build: writePage },
  { id: "check", title: "Phone check", build: checkPage },
];

const tabs = el("nav", { class: "tabs", role: "tablist" });
const main = el("main");
document.body.append(tabs, main);

const sections = PAGES.map((page) => {
  const section = el("section", { id: page.id }, el("p", { class: "quiet" }, "Loading…"));
  const tab = el("button", { class: "tab", type: "button", role: "tab" }, page.title);
  let built = false;
  const open = () => {
    sections.forEach((other) => {
      other.section.hidden = other.section !== section;
      other.tab.setAttribute("aria-selected", String(other.tab === tab));
    });
    history.replaceState(null, "", `#${page.id}`);
    if (built) return;
    built = true;
    Promise.resolve(page.build(section)).catch((error) => {
      built = false;
      section.replaceChildren(el("p", { class: "diagnostic" }, String(error)));
    });
  };
  tab.onclick = open;
  tabs.append(tab);
  main.append(section);
  return { section, tab, open, id: page.id };
});

(sections.find((s) => `#${s.id}` === location.hash) ?? sections[0]).open();
