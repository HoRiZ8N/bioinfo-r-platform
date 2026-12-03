import { barChart } from "../components/charts";
import { card, stat, table } from "../components/ui";
import { formatNumber, h } from "../dom";

interface Lab2Result {
  pollutant: string;
  meanIds: number[];
  mean: number;
  observations: number;
  perSource: { id: number; total: number; observed: number; mean: number | null }[];
  complete: { id: number; nobs: number }[];
}

const POLLUTANT: Record<string, string> = { sulfate: "сульфаты", nitrate: "нитраты" };

function idRange(ids: number[]): string {
  return ids.length > 6 ? `${ids[0]}…${ids[ids.length - 1]} (${ids.length} шт.)` : ids.join(", ");
}

export function renderLab2(r: Lab2Result): HTMLElement {
  return h(
    "div",
    { class: "stack" },
    card(
      "Задание 1. Среднее значение уровня загрязнения",
      h(
        "div",
        { class: "stats" },
        stat(`Среднее, ${POLLUTANT[r.pollutant] ?? r.pollutant}`, r.mean, "мкг/м³, без учёта NA"),
        stat("Наблюдений учтено", r.observations),
        stat("Источники", idRange(r.meanIds)),
      ),
      h("h3", {}, "Среднее по источникам"),
      barChart(
        r.perSource.map((x) => String(x.id).padStart(3, "0")),
        r.perSource.map((x) => x.mean ?? Number.NaN),
      ),
      h(
        "details",
        {},
        h("summary", {}, "Таблица по источникам"),
        table(
          ["ID", "Всего строк", "Без пропусков", "Среднее"],
          r.perSource.map((x) => [x.id, x.total, x.observed, x.mean === null ? "—" : formatNumber(x.mean, 3)]),
        ),
      ),
    ),
    card(
      "Задание 2. Количество полных наблюдений",
      h(
        "div",
        { class: "grid-2" },
        table(["id", "nobs"], r.complete.map((x) => [x.id, x.nobs])),
        barChart(
          r.complete.map((x) => String(x.id)),
          r.complete.map((x) => x.nobs),
          { height: 200 },
        ),
      ),
    ),
  );
}
