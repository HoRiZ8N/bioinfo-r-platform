import { api, onJobEvent, saveBlob } from "../api";
import { errorMessage, toast } from "../components/toast";
import { card, pageHeader, spinner, statusBadge, table } from "../components/ui";
import { formatDate, formatDuration, h } from "../dom";
import { renderResult } from "../renderers";
import { navigate, render, type PageContext } from "../router";
import { PREFILL_KEY } from "./tasks";

function paramValue(value: unknown): string {
  if (Array.isArray(value)) return value.join(", ");
  return String(value);
}

export async function jobPage(ctx: PageContext): Promise<HTMLElement> {
  const job = await api.job(ctx.params.id);
  ctx.onDispose(
    onJobEvent((event) => {
      if (event.id === job.id && event.status !== job.status) render(document.getElementById("app")!);
    }),
  );

  const rerun = () => {
    sessionStorage.setItem(PREFILL_KEY, JSON.stringify({ taskId: job.taskId, params: job.params }));
    navigate(`/tasks/${job.taskId}`);
  };
  const remove = async () => {
    if (!confirm("Удалить запуск из истории?")) return;
    try {
      await api.deleteJob(job.id);
      navigate("/history");
    } catch (e) {
      toast(errorMessage(e), "error");
    }
  };
  const exportJson = () =>
    saveBlob(new Blob([JSON.stringify(job.result, null, 2)], { type: "application/json" }), `${job.taskId}-${job.id.slice(0, 8)}.json`);

  const body =
    job.status === "SUCCEEDED"
      ? renderResult(job.taskId, job.result)
      : job.status === "FAILED"
        ? card("Ошибка выполнения", h("pre", { class: "alert alert-error pre" }, job.error ?? "Неизвестная ошибка"))
        : card(null, spinner(job.status === "QUEUED" ? "Задача в очереди на выполнение…" : "R-скрипт выполняется на сервере…"));

  return h(
    "div",
    { class: "page" },
    pageHeader(
      job.taskTitle,
      undefined,
      job.status === "SUCCEEDED" ? h("button", { class: "btn btn-ghost", onclick: exportJson }, "Скачать JSON") : h("span"),
      h("button", { class: "btn btn-ghost", onclick: rerun }, "Изменить и запустить"),
      job.status === "SUCCEEDED" || job.status === "FAILED" ? h("button", { class: "btn btn-danger", onclick: remove }, "Удалить") : h("span"),
    ),
    h(
      "div",
      { class: "meta-row" },
      statusBadge(job.status),
      h("span", {}, `Создан: ${formatDate(job.createdAt)}`),
      h("span", {}, `Длительность: ${formatDuration(job.durationMs)}`),
      job.experimentId ? h("a", { href: `#/experiments/${job.experimentId}` }, "← к эксперименту") : null,
    ),
    h(
      "details",
      { class: "card params-card" },
      h("summary", {}, "Параметры запуска"),
      table(
        ["Параметр", "Значение"],
        Object.entries(job.params).map(([k, v]) => [k, h("code", { class: "wrap" }, paramValue(v))]),
      ),
    ),
    body,
  );
}
