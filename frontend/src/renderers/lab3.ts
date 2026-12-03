import { deBruijnGraph, type GraphEdge } from "../components/graph";
import { toast } from "../components/toast";
import { card, seqText, stat, table } from "../components/ui";
import { h } from "../dom";

interface Lab3Result {
  k: number;
  reads: string[];
  kmers: string[];
  nodes: string[];
  edges: GraphEdge[];
  eulerPath: string[];
  cyclic: boolean;
  assembled: string;
  genome: string;
  genomeLength: number;
}

export function renderLab3(r: Lab3Result): HTMLElement {
  const copy = () => navigator.clipboard.writeText(r.genome).then(() => toast("Геном скопирован"));
  return h(
    "div",
    { class: "stack" },
    card(
      "Собранный геном",
      h(
        "div",
        { class: "genome" },
        seqText(r.genome),
        h("button", { class: "btn btn-ghost btn-sm", onclick: copy }, "Копировать"),
      ),
      h(
        "div",
        { class: "stats" },
        stat("Тип генома", r.cyclic ? "циклический" : "линейный"),
        stat("Длина", r.genomeLength, "п.н."),
        stat("k", r.k),
        stat("k-меров (рёбер)", r.kmers.length),
        stat("Вершин", r.nodes.length),
      ),
      r.cyclic
        ? h(
            "p",
            { class: "muted" },
            "Эйлеров путь замкнут, поэтому последние k−1 символов совпадают с началом и отброшены. Строка до обрезки: ",
            h("code", {}, r.assembled),
          )
        : null,
    ),
    card("Граф де Брюйна", deBruijnGraph(r.nodes, r.edges, r.eulerPath)),
    card(
      "Эйлеров путь",
      h(
        "div",
        { class: "path-chain" },
        r.eulerPath.flatMap((node, i) => [i > 0 ? h("span", { class: "path-arrow" }, "→") : null, h("code", {}, node)]),
      ),
    ),
    card(
      null,
      h(
        "details",
        {},
        h("summary", {}, `k-меры и рёбра (${r.edges.length})`),
        table(
          ["k-мер", "префикс", "суффикс"],
          r.edges.map((e) => [e.kmer, e.from, e.to]),
          "table-mono",
        ),
      ),
    ),
  );
}
