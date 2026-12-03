import { h } from "../dom";

export interface MatrixData {
  rows: string[];
  cols: string[];
  values: number[][];
}

export function dpMatrix(matrix: MatrixData, path: number[][]): HTMLElement {
  const onPath = new Set(path.map(([i, j]) => `${i}:${j}`));
  const flat = matrix.values.flat();
  const min = Math.min(...flat);
  const max = Math.max(...flat);
  const span = max - min || 1;
  const cell = (v: number, i: number, j: number) => {
    const t = (v - min) / span;
    return h(
      "td",
      {
        class: onPath.has(`${i}:${j}`) ? "dp-path" : "",
        style: `--heat:${(t * 100).toFixed(1)}%`,
        title: `F[${i},${j}] = ${v}`,
      },
      String(v),
    );
  };
  return h(
    "div",
    { class: "table-wrap dp-wrap" },
    h(
      "table",
      { class: "dp" },
      h("thead", {}, h("tr", {}, h("th", {}), matrix.cols.map((c) => h("th", { class: c ? `nt nt-${c}` : "" }, c || "·")))),
      h(
        "tbody",
        {},
        matrix.values.map((row, i) =>
          h(
            "tr",
            {},
            h("th", { class: matrix.rows[i] ? `nt nt-${matrix.rows[i]}` : "" }, matrix.rows[i] || "·"),
            row.map((v, j) => cell(v, i, j)),
          ),
        ),
      ),
    ),
  );
}

export function substitutionTable(labels: string[], values: number[][]): HTMLElement {
  return h(
    "table",
    { class: "table table-compact subst" },
    h("thead", {}, h("tr", {}, h("th", {}, "S"), labels.map((l) => h("th", { class: `nt nt-${l}` }, l)))),
    h(
      "tbody",
      {},
      values.map((row, i) => h("tr", {}, h("th", { class: `nt nt-${labels[i]}` }, labels[i]), row.map((v) => h("td", {}, String(v))))),
    ),
  );
}
