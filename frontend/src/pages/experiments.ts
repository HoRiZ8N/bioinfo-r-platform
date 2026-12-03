import { api, onJobEvent } from "../api";
import { barChart } from "../components/charts";
import { errorMessage, toast } from "../components/toast";
import { card, empty, pageHeader, statusBadge, table } from "../components/ui";
import { formatDate, formatNumber, h } from "../dom";
import { EXPERIMENT_METRICS } from "../renderers";
import { navigate, render, type PageContext } from "../router";

export async function experimentsPage(): Promise<HTMLElement> {
  const list = await api.experiments(0, 100);
  return h(
    "div",
    { class: "page" },
    pageHeader("Эксперименты", "Серии запусков с варьированием параметров алгоритма"),
    list.items.length
      ? card(
          null,
          table(
            ["Название", "Задача", "Варьируемые параметры", "Создан"],
            list.items.map((e) => [
              h("a", { href: `#/experiments/${e.id}` }, e.title),
              e.taskTitle,
              Object.entries(e.sweep).map(([k, v]) => `${k}: ${v.join(", ")}`).join("; "),
              formatDate(e.createdAt),
            ]),
          ),
        )
      : empty("Экспериментов пока нет. Откройте задачу и выберите режим «Эксперимент»."),
  );
}

export async function experimentPage(ctx: PageContext): Promise<HTMLElement> {
  const { experiment, jobs } = await api.experiment(ctx.params.id);
  ctx.onDispose(
    onJobEvent((event) => {
      if (event.experimentId === experiment.id) render(document.getElementById("app")!);
    }),
  );
  const swept = Object.keys(experiment.sweep);
  const label = (params: Record<string, unknown>) => swept.map((k) => `${k}=${params[k]}`).join(", ");
  const metrics = EXPERIMENT_METRICS[experiment.taskId] ?? [];
  const done = jobs.filter((j) => j.status === "SUCCEEDED");
  const pending = jobs.filter((j) => j.status === "QUEUED" || j.status === "RUNNING").length;
  const remove = async () => {
    if (!confirm("Удалить эксперимент со всеми запусками?")) return;
    try {
      await api.deleteExperiment(experiment.id);
      navigate("/experiments");
    } catch (e) {
      toast(errorMessage(e), "error");
    }
  };
  return h(
    "div",
    { class: "page" },
    pageHeader(experiment.title, `${experiment.taskTitle} · ${formatDate(experiment.createdAt)}`, h("button", { class: "btn btn-danger", onclick: remove }, "Удалить")),
    h("div", { class: "meta-row" }, h("span", {}, `Запусков: ${jobs.length}`), h("span", {}, `Готово: ${done.length}`), pending ? h("span", { class: "badge badge-running" }, `в работе: ${pending}`) : null),
    h(
      "div",
      { class: "stack" },
      done.length
        ? metrics.map((m) =>
            card(
              m.label,
              barChart(
                done.map((j) => label(j.params)),
                done.map((j) => m.value(j.result)),
              ),
            ),
          )
        : [],
    ),
    card(
      "Запуски",
      table(
        [...swept, "Статус", ...metrics.map((m) => m.label), ""],
        jobs.map((j) => [
          ...swept.map((k) => String(j.params[k])),
          statusBadge(j.status),
          ...metrics.map((m) => (j.status === "SUCCEEDED" ? formatNumber(m.value(j.result), 3) : "—")),
          h("a", { href: `#/jobs/${j.id}`, class: "btn btn-ghost btn-sm" }, "Открыть"),
        ]),
      ),
    ),
  );
}
