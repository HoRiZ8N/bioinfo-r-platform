import { h } from "../dom";

const CHUNK = 60;

export function alignmentView(top: string, bottom: string, topLabel: string, bottomLabel: string): HTMLElement {
  const blocks: HTMLElement[] = [];
  for (let start = 0; start < top.length; start += CHUNK) {
    const a = top.slice(start, start + CHUNK);
    const b = bottom.slice(start, start + CHUNK);
    const cols = [...a].map((ch, i) => {
      const other = b[i];
      const kind = ch === "-" || other === "-" ? "gap" : ch === other ? "match" : "mismatch";
      const mark = kind === "match" ? "|" : kind === "mismatch" ? "·" : "\u00a0";
      return h(
        "span",
        { class: `aln-col aln-${kind}` },
        h("span", { class: `nt nt-${ch === "-" ? "gap" : ch}` }, ch),
        h("span", { class: "aln-mark" }, mark),
        h("span", { class: `nt nt-${other === "-" ? "gap" : other}` }, other),
      );
    });
    blocks.push(
      h(
        "div",
        { class: "aln-block" },
        h(
          "div",
          { class: "aln-labels" },
          h("span", {}, topLabel),
          h("span", { class: "muted" }, String(start + 1)),
          h("span", {}, bottomLabel),
        ),
        h("div", { class: "aln-cols" }, cols),
      ),
    );
  }
  return h(
    "div",
    { class: "alignment" },
    blocks,
    h(
      "div",
      { class: "legend" },
      h("span", { class: "legend-item aln-match" }, "совпадение"),
      h("span", { class: "legend-item aln-mismatch" }, "замена"),
      h("span", { class: "legend-item aln-gap" }, "пропуск"),
    ),
  );
}
