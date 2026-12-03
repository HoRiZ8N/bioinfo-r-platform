import { alignmentView } from "../components/alignment";
import { dpMatrix, substitutionTable, type MatrixData } from "../components/matrix";
import { card, stat } from "../components/ui";
import { h } from "../dom";

interface Lab4Result {
  seq1: string;
  seq2: string;
  scoring: { match: number; mismatch: number; gap: number };
  substitution: { labels: string[]; values: number[][] };
  score: number;
  alignedSeq1: string;
  alignedSeq2: string;
  length: number;
  matches: number;
  mismatches: number;
  gaps: number;
  identity: number;
  matrix: MatrixData | null;
  path: number[][];
}

export function renderLab4(r: Lab4Result): HTMLElement {
  return h(
    "div",
    { class: "stack" },
    card(
      "Оптимальное глобальное выравнивание",
      h(
        "div",
        { class: "stats" },
        stat("Счёт выравнивания", r.score),
        stat("Идентичность", `${r.identity}%`),
        stat("Совпадений", r.matches),
        stat("Замен", r.mismatches),
        stat("Пропусков", r.gaps),
        stat("Длина", r.length),
      ),
      alignmentView(r.alignedSeq1, r.alignedSeq2, "Посл. 1", "Посл. 2"),
    ),
    h(
      "div",
      { class: "grid-side" },
      card(
        "Точечная матрица сходства F",
        r.matrix
          ? dpMatrix(r.matrix, r.path)
          : h("p", { class: "muted" }, "Матрица слишком большая для отображения"),
        h("p", { class: "muted small" }, "Строки — последовательность 2, столбцы — последовательность 1. Выделен путь обратного прохода."),
      ),
      card(
        "Матрица замен S",
        substitutionTable(r.substitution.labels, r.substitution.values),
        h("p", { class: "muted small" }, `Штраф за удаление d = ${r.scoring.gap}`),
      ),
    ),
  );
}
