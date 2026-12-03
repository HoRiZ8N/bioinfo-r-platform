import { saveBlob } from "../api";
import { barChart } from "../components/charts";
import { card } from "../components/ui";
import { formatNumber, h } from "../dom";

interface SequenceFeatures {
  id: string;
  length: number;
  blocks: number;
  theta: Record<string, number>;
  entropy: Record<string, number>;
  entropyLocal: Record<string, number>;
}

interface Lab6Result {
  blockLength: number;
  thetaPairs: string[];
  alphabets: string[];
  sequences: SequenceFeatures[];
}

function featureTable(r: Lab6Result, entropyKey: "entropy" | "entropyLocal"): HTMLElement {
  const thetaKeys = Object.keys(r.sequences[0]?.theta ?? {});
  const entropyKeys = Object.keys(r.sequences[0]?.[entropyKey] ?? {});
  return h(
    "div",
    { class: "table-wrap" },
    h(
      "table",
      { class: "table table-mono" },
      h(
        "thead",
        {},
        h(
          "tr",
          {},
          h("th", {}, "ID"),
          h("th", {}, "Длина"),
          h("th", {}, "Блоков"),
          thetaKeys.map((k) => h("th", {}, `Θ${k.replace("theta", "")}`)),
          entropyKeys.map((k) => h("th", {}, h("i", {}, "h"), h("sub", {}, k.slice(1)))),
        ),
      ),
      h(
        "tbody",
        {},
        r.sequences.map((sq) =>
          h(
            "tr",
            {},
            h("td", {}, sq.id),
            h("td", {}, String(sq.length)),
            h("td", {}, String(sq.blocks)),
            thetaKeys.map((k) => h("td", {}, formatNumber(sq.theta[k]))),
            entropyKeys.map((k) => h("td", {}, formatNumber(sq[entropyKey][k]))),
          ),
        ),
      ),
    ),
  );
}

function toCsv(r: Lab6Result): string {
  const thetaKeys = Object.keys(r.sequences[0]?.theta ?? {});
  const entropyKeys = Object.keys(r.sequences[0]?.entropy ?? {});
  const header = ["id", "length", "blocks", ...thetaKeys, ...entropyKeys.map((k) => `${k}_partial`), ...entropyKeys.map((k) => `${k}_local`)];
  const rows = r.sequences.map((sq) => [
    sq.id,
    sq.length,
    sq.blocks,
    ...thetaKeys.map((k) => sq.theta[k]),
    ...entropyKeys.map((k) => sq.entropy[k]),
    ...entropyKeys.map((k) => sq.entropyLocal[k]),
  ]);
  return [header, ...rows].map((row) => row.join(",")).join("\n");
}

export function renderLab6(r: Lab6Result): HTMLElement {
  const tableHost = h("div", {}, featureTable(r, "entropy"));
  const toggle = (key: "entropy" | "entropyLocal") => (e: Event) => {
    tableHost.replaceChildren(featureTable(r, key));
    (e.currentTarget as HTMLElement).parentElement?.querySelectorAll("button").forEach((b) => b.classList.remove("active"));
    (e.currentTarget as HTMLElement).classList.add("active");
  };
  const exportCsv = () => saveBlob(new Blob([toCsv(r)], { type: "text/csv" }), "vectorization.csv");
  const thetaKeys = Object.keys(r.sequences[0]?.theta ?? {});
  return h(
    "div",
    { class: "stack" },
    card(
      `Векторы признаков (l = ${r.blockLength})`,
      h(
        "div",
        { class: "toolbar" },
        h(
          "div",
          { class: "segmented" },
          h("button", { class: "active", onclick: toggle("entropy") }, "Энтропия частичных сумм"),
          h("button", { onclick: toggle("entropyLocal") }, "Энтропия локальных частот"),
        ),
        h("button", { class: "btn btn-ghost btn-sm", onclick: exportCsv }, "Скачать CSV"),
      ),
      tableHost,
    ),
    h(
      "div",
      { class: "grid-2" },
      thetaKeys.map((k) =>
        card(
          `Корреляционный фактор Θ${k.replace("theta", "")}`,
          barChart(
            r.sequences.map((sq) => sq.id),
            r.sequences.map((sq) => sq.theta[k]),
            { height: 220 },
          ),
        ),
      ),
    ),
  );
}
