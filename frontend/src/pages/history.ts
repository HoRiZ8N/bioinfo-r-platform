import { api, onJobEvent } from "../api";
import { empty, pageHeader, statusBadge, table } from "../components/ui";
import { formatDate, formatDuration, h } from "../dom";
import { navigate, render, type PageContext } from "../router";

const PAGE_SIZE = 20;

export async function historyPage(ctx: PageContext): Promise<HTMLElement> {
  const taskId = ctx.query.get("task") ?? undefined;
  const page = Number(ctx.query.get("page") ?? 0);
  const [tasks, jobs] = await Promise.all([api.tasks(), api.jobs(page, PAGE_SIZE, taskId)]);
  ctx.onDispose(onJobEvent(() => render(document.getElementById("app")!)));
  const go = (params: Record<string, string | number | undefined>) => {
    const q = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => v !== undefined && v !== "" && q.set(k, String(v)));
    navigate(`/history${q.toString() ? `?${q}` : ""}`);
  };
  const filter = h(
    "select",
    { onchange: (e: Event) => go({ task: (e.target as HTMLSelectElement).value }) },
    h("option", { value: "" }, "Все задачи"),
    tasks.map((t) => h("option", { value: t.id }, `ЛР ${t.order}. ${t.title}`)),
  );
  filter.value = taskId ?? "";
  const pages = Math.ceil(jobs.total / PAGE_SIZE);
  return h(
    "div",
    { class: "page" },
    pageHeader("История запусков", `Всего: ${jobs.total}`, filter),
    jobs.items.length
      ? h(
          "div",
          { class: "card" },
          table(
            ["Задача", "Статус", "Создан", "Завершён", "Время", ""],
            jobs.items.map((j) => [
              h("a", { href: `#/jobs/${j.id}` }, j.taskTitle),
              statusBadge(j.status),
              formatDate(j.createdAt),
              formatDate(j.finishedAt),
              formatDuration(j.durationMs),
              h("a", { href: `#/jobs/${j.id}`, class: "btn btn-ghost btn-sm" }, "Открыть"),
            ]),
          ),
          pages > 1
            ? h(
                "div",
                { class: "pager" },
                h("button", { class: "btn btn-ghost btn-sm", disabled: page === 0, onclick: () => go({ task: taskId, page: page - 1 }) }, "← Назад"),
                h("span", { class: "muted" }, `${page + 1} из ${pages}`),
                h("button", { class: "btn btn-ghost btn-sm", disabled: page >= pages - 1, onclick: () => go({ task: taskId, page: page + 1 }) }, "Вперёд →"),
              )
            : null,
        )
      : empty("Запусков нет", h("a", { href: "#/tasks", class: "btn btn-primary btn-sm" }, "Выбрать задачу")),
  );
}
