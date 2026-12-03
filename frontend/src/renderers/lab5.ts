import { alignmentView } from "../components/alignment";
import { dpMatrix, substitutionTable, type MatrixData } from "../components/matrix";
import { card, stat, table } from "../components/ui";
import { h } from "../dom";

interface Lab5Result {
  query: string;
  reference: string;
  scoring: { match: number; mismatch: number; gap: number };
  substitution: { labels: string[]; values: number[][] };
  score: number;
  alignedQuery: string;
  alignedReference: string;
  metrics: {
    alignmentLength: number;
    queryLength: number;
    coverage: number;
    matches: number;
    gaps: number;
    identityPercent: number;
    gapPercent: number;
  };
  coordinates: { queryStart: number; queryEnd: number; referenceStart: number; referenceEnd: number };
  matrix: MatrixData | null;
  path: number[][];
}

function highlighted(seq: string, start: number, end: number): HTMLElement {
  return h(
    "div",
    { class: "seq seq-wrap" },
    h("span", { class: "muted" }, seq.slice(0, start - 1)),
    h("mark", {}, seq.slice(start - 1, end)),
    h("span", { class: "muted" }, seq.slice(end)),
  );
}

export function renderLab5(r: Lab5Result): HTMLElement {
  const m = r.metrics;
  const c = r.coordinates;
  return h(
    "div",
    { class: "stack" },
    card(
      "Локальное выравнивание",
      h(
        "div",
        { class: "stats" },
        stat("Балл выравнивания", r.score),
        stat("Длина выравнивания", m.alignmentLength, "п.н."),
        stat("Покрытие", m.coverage),
        stat("Совпадения", `${m.identityPercent}%`, `${m.matches} из ${m.alignmentLength}`),
        stat("Пропуски", `${m.gapPercent}%`, `${m.gaps} из ${m.alignmentLength}`),
      ),
      alignmentView(r.alignedQuery, r.alignedReference, "Запрос", "Референс"),
    ),
    h(
      "div",
      { class: "grid-2" },
      card(
        "Координаты",
        table(
          ["Координата", "Значение"],
          [
            ["Начало запроса", c.queryStart],
            ["Конец запроса", c.queryEnd],
            ["Начало референса", c.referenceStart],
            ["Конец референса", c.referenceEnd],
          ],
        ),
      ),
      card(
        "Область сходства",
        h("div", { class: "label" }, `Запрос (${r.query.length} п.н.)`),
        highlighted(r.query, c.queryStart, c.queryEnd),
        h("div", { class: "label" }, `Референс (${r.reference.length} п.н.)`),
        highlighted(r.reference, c.referenceStart, c.referenceEnd),
      ),
    ),
    h(
      "div",
      { class: "grid-side" },
      card(
        "Матрица выравнивания F",
        r.matrix ? dpMatrix(r.matrix, r.path) : h("p", { class: "muted" }, "Матрица слишком большая для отображения"),
        h("p", { class: "muted small" }, "Строки — запрос, столбцы — референс. Выделен путь от максимума до нуля."),
      ),
      card(
        "Матрица замен S",
        substitutionTable(r.substitution.labels, r.substitution.values),
        h("p", { class: "muted small" }, `Штраф за пропуск d = ${r.scoring.gap}`),
      ),
    ),
  );
}
