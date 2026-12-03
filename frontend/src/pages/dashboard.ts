import { api, onJobEvent } from "../api";
import { card, empty, pageHeader, statusBadge, table } from "../components/ui";
import { formatDate, formatDuration, h } from "../dom";
import { render, type PageContext } from "../router";
import { session } from "../session";

export async function dashboardPage(ctx: PageContext): Promise<HTMLElement> {
  const [stats, recent, experiments] = await Promise.all([api.stats(), api.jobs(0, 6), api.experiments(0, 3)]);
  const total = stats.reduce((sum, s) => sum + s.total, 0);
  const succeeded = stats.reduce((sum, s) => sum + (s.byStatus.SUCCEEDED ?? 0), 0);
  const failed = stats.reduce((sum, s) => sum + (s.byStatus.FAILED ?? 0), 0);
  const user = session.user;
  ctx.onDispose(onJobEvent(() => render(document.getElementById("app")!)));
  return h(
    "div",
    { class: "page" },
    pageHeader(`Здравствуйте, ${user?.fullName ?? ""}`, user?.organization ?? "Личный кабинет", h("a", { href: "#/tasks", class: "btn btn-primary" }, "Новый запуск")),
    h(
      "div",
      { class: "stats stats-lg" },
      h("div", { class: "stat" }, h("div", { class: "stat-value" }, String(total)), h("div", { class: "stat-label" }, "всего запусков")),
      h("div", { class: "stat" }, h("div", { class: "stat-value ok" }, String(succeeded)), h("div", { class: "stat-label" }, "успешных")),
      h("div", { class: "stat" }, h("div", { class: "stat-value err" }, String(failed)), h("div", { class: "stat-label" }, "с ошибкой")),
    ),
    h(
      "div",
      { class: "lab-grid" },
      stats.map((s) =>
        h(
          "a",
          { href: `#/tasks/${s.taskId}`, class: "lab-card" },
          h("div", { class: "lab-num" }, s.taskId.match(/lab(\d+)/)?.[1] ?? "•"),
          h("div", { class: "lab-title" }, s.taskTitle),
          h(
            "div",
            { class: "lab-meta" },
            `${s.total} запуск(ов)`,
            s.byStatus.FAILED ? h("span", { class: "err" }, ` · ${s.byStatus.FAILED} с ошибкой`) : null,
          ),
        ),
      ),
    ),
    h(
      "div",
      { class: "grid-side" },
      card(
        "Последние запуски",
        recent.items.length
          ? table(
              ["Задача", "Статус", "Создан", "Время"],
              recent.items.map((j) => [
                h("a", { href: `#/jobs/${j.id}` }, j.taskTitle),
                statusBadge(j.status),
                formatDate(j.createdAt),
                formatDuration(j.durationMs),
              ]),
            )
          : empty("Запусков пока нет", h("a", { href: "#/tasks", class: "btn btn-primary btn-sm" }, "Выбрать задачу")),
        recent.total > recent.items.length ? h("a", { href: "#/history", class: "more" }, "Вся история →") : null,
      ),
      card(
        "Эксперименты",
        experiments.items.length
          ? h(
              "ul",
              { class: "list" },
              experiments.items.map((e) =>
                h("li", {}, h("a", { href: `#/experiments/${e.id}` }, e.title), h("div", { class: "muted small" }, formatDate(e.createdAt))),
              ),
            )
          : h("p", { class: "muted" }, "Варьируйте параметры алгоритма и сравнивайте результаты на одном графике."),
      ),
    ),
  );
}
