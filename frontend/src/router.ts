import { h } from "./dom";
import { session } from "./session";

export interface PageContext {
  params: Record<string, string>;
  query: URLSearchParams;
  onDispose(fn: () => void): void;
}

export type PageRenderer = (ctx: PageContext) => Promise<HTMLElement> | HTMLElement;

interface Route {
  pattern: RegExp;
  keys: string[];
  render: PageRenderer;
  public: boolean;
  shell: boolean;
}

type Shell = (content: HTMLElement, path: string) => HTMLElement;

const routes: Route[] = [];
let disposers: (() => void)[] = [];
let shell: Shell = (content) => content;
let renderToken = 0;

export function route(path: string, render: PageRenderer, options: { public?: boolean; shell?: boolean } = {}): void {
  const keys: string[] = [];
  const pattern = new RegExp(
    "^" + path.replace(/:([a-zA-Z]+)/g, (_, key: string) => {
      keys.push(key);
      return "([^/]+)";
    }) + "$",
  );
  routes.push({ pattern, keys, render, public: options.public ?? false, shell: options.shell ?? true });
}

export function setShell(fn: Shell): void {
  shell = fn;
}

export function navigate(path: string): void {
  location.hash = `#${path}`;
}

export function currentPath(): string {
  return (location.hash.slice(1) || "/").split("?")[0];
}

export async function render(root: HTMLElement): Promise<void> {
  const token = ++renderToken;
  disposers.forEach((fn) => fn());
  disposers = [];
  const [path, queryString = ""] = (location.hash.slice(1) || "/").split("?");
  const matched = routes.map((r) => ({ r, m: r.pattern.exec(path) })).find((x) => x.m);
  if (!matched) {
    navigate("/");
    return;
  }
  if (!matched.r.public && !session.token) {
    navigate("/login");
    return;
  }
  if (matched.r.public && session.token) {
    navigate("/");
    return;
  }
  const params = Object.fromEntries(matched.r.keys.map((key, i) => [key, decodeURIComponent(matched.m![i + 1])]));
  const ctx: PageContext = { params, query: new URLSearchParams(queryString), onDispose: (fn) => disposers.push(fn) };
  try {
    const content = await matched.r.render(ctx);
    if (token !== renderToken) return;
    root.replaceChildren(matched.r.shell ? shell(content, path) : content);
  } catch (e) {
    if (token !== renderToken) return;
    const message = e instanceof Error ? e.message : String(e);
    root.replaceChildren(shell(h("div", { class: "page" }, h("div", { class: "alert alert-error" }, message)), path));
  }
  window.scrollTo(0, 0);
}
