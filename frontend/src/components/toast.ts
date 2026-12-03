import { h } from "../dom";

let container: HTMLElement | null = null;

export function toast(message: string, kind: "ok" | "error" = "ok"): void {
  if (!container) {
    container = h("div", { class: "toasts" });
    document.body.append(container);
  }
  const item = h("div", { class: `toast toast-${kind}` }, message);
  container.append(item);
  setTimeout(() => item.classList.add("toast-hide"), 3500);
  setTimeout(() => item.remove(), 4000);
}

export function errorMessage(e: unknown): string {
  return e instanceof Error ? e.message : String(e);
}
