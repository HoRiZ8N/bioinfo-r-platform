import { h } from "../dom";
import type { JobStatus } from "../types";

const STATUS_LABELS: Record<JobStatus, string> = {
  QUEUED: "В очереди",
  RUNNING: "Выполняется",
  SUCCEEDED: "Готово",
  FAILED: "Ошибка",
};

export function statusBadge(status: JobStatus): HTMLElement {
  return h("span", { class: `badge badge-${status.toLowerCase()}` }, STATUS_LABELS[status]);
}

export function pageHeader(title: string, subtitle?: string, ...actions: HTMLElement[]): HTMLElement {
  return h(
    "header",
    { class: "page-header" },
    h("div", {}, h("h1", {}, title), subtitle ? h("p", { class: "muted" }, subtitle) : null),
    actions.length ? h("div", { class: "actions" }, actions) : null,
  );
}

export function card(title: string | null, ...children: (HTMLElement | string | null)[]): HTMLElement {
  return h("section", { class: "card" }, title ? h("h2", { class: "card-title" }, title) : null, children);
}

export function stat(label: string, value: string | number, hint?: string): HTMLElement {
  return h(
    "div",
    { class: "stat" },
    h("div", { class: "stat-value" }, String(value)),
    h("div", { class: "stat-label" }, label),
    hint ? h("div", { class: "stat-hint" }, hint) : null,
  );
}

export function table(headers: string[], rows: (string | number | Node)[][], className = ""): HTMLElement {
  return h(
    "div",
    { class: "table-wrap" },
    h(
      "table",
      { class: `table ${className}` },
      h("thead", {}, h("tr", {}, headers.map((x) => h("th", {}, x)))),
      h(
        "tbody",
        {},
        rows.map((row) => h("tr", {}, row.map((cell) => h("td", {}, cell instanceof Node ? cell : String(cell))))),
      ),
    ),
  );
}

export function empty(text: string, action?: HTMLElement): HTMLElement {
  return h("div", { class: "empty" }, h("p", {}, text), action ?? null);
}

export function spinner(text = "Загрузка…"): HTMLElement {
  return h("div", { class: "spinner-row" }, h("span", { class: "spinner" }), text);
}

export function seqText(value: string): HTMLElement {
  return h(
    "span",
    { class: "seq" },
    [...value].map((ch) => h("span", { class: `nt nt-${ch === "-" ? "gap" : ch}` }, ch)),
  );
}
