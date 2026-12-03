import { api } from "../api";
import { buildParamForm } from "../components/paramForm";
import { errorMessage, toast } from "../components/toast";
import { card, pageHeader } from "../components/ui";
import { h } from "../dom";
import { navigate, type PageContext } from "../router";
import type { ParamDef, Params } from "../types";

export const PREFILL_KEY = "bior.prefill";

export async function tasksPage(): Promise<HTMLElement> {
  const tasks = await api.tasks();
  return h(
    "div",
    { class: "page" },
    pageHeader("Задачи", "Лабораторные работы курса «Введение в биоинформатику»"),
    h(
      "div",
      { class: "task-list" },
      tasks.map((t) =>
        h(
          "a",
          { href: `#/tasks/${t.id}`, class: "task-card" },
          h("div", { class: "task-num" }, `ЛР ${t.order}`),
          h("div", {}, h("h3", {}, t.title), h("p", { class: "muted" }, t.summary)),
          h("span", { class: "task-go" }, "Открыть →"),
        ),
      ),
    ),
  );
}

function parseSweep(def: ParamDef, text: string): number[] {
  const trimmed = text.trim();
  const range = /^(-?[\d.]+)\s*:\s*(-?[\d.]+)(?:\s*:\s*(-?[\d.]+))?$/.exec(trimmed);
  if (range) {
    const [from, to] = [Number(range[1]), Number(range[2])];
    const step = Math.abs(Number(range[3] ?? 1)) * (to >= from ? 1 : -1);
    const out: number[] = [];
    for (let v = from; to >= from ? v <= to + 1e-9 : v >= to - 1e-9; v += step) out.push(Number(v.toFixed(6)));
    return out;
  }
  const values = trimmed.split(/[\s,;]+/).filter(Boolean).map(Number);
  if (values.some((v) => Number.isNaN(v))) throw new Error(`${def.label}: ожидаются числа через запятую или диапазон вида 1:5`);
  return values;
}

export async function taskRunPage(ctx: PageContext): Promise<HTMLElement> {
  const [task, datasets] = await Promise.all([api.task(ctx.params.id), api.datasets()]);
  const form = buildParamForm(task, datasets);
  const prefill = sessionStorage.getItem(PREFILL_KEY);
  if (prefill) {
    const data = JSON.parse(prefill) as { taskId: string; params: Params };
    if (data.taskId === task.id) form.setValues(data.params);
    sessionStorage.removeItem(PREFILL_KEY);
  }

  const presetSelect = h(
    "select",
    {
      onchange: () => {
        const preset = task.presets.find((p) => String(p.variant) === presetSelect.value);
        if (!preset) return;
        const missing = form.applyPreset(preset);
        if (missing.length) toast(`Не найдены наборы данных: ${missing.join(", ")}. Загрузите их на странице «Наборы данных».`, "error");
      },
    },
    h("option", { value: "" }, "— выберите вариант —"),
    task.presets.map((p) => h("option", { value: String(p.variant) }, `Вариант ${p.variant}`)),
  );

  const sweepDefs = task.params.filter((p) => task.sweepable.includes(p.name));
  const sweepInputs = new Map(sweepDefs.map((d) => [d.name, h("input", { placeholder: "например: -1, -2, -3 или 1:5" })]));
  const titleInput = h("input", { placeholder: "необязательно" });
  let mode: "single" | "sweep" = "single";
  const sweepBox = h(
    "div",
    { class: "sweep", hidden: true },
    h("p", { class: "muted small" }, "Значения из полей ниже заменяют соответствующие параметры формы. Будут выполнены все комбинации (не более 50)."),
    h("div", { class: "form-grid" }, sweepDefs.map((d) => h("label", { class: "field" }, h("span", { class: "field-label" }, `${d.label} — значения`), sweepInputs.get(d.name)!))),
    h("label", { class: "field" }, h("span", { class: "field-label" }, "Название эксперимента"), titleInput),
  );
  const submitButton = h("button", { type: "submit", class: "btn btn-primary" }, "Запустить");
  const modeSwitch = sweepDefs.length
    ? h(
        "div",
        { class: "segmented" },
        h("button", { type: "button", class: "active", onclick: (e: Event) => setMode("single", e) }, "Одиночный запуск"),
        h("button", { type: "button", onclick: (e: Event) => setMode("sweep", e) }, "Эксперимент"),
      )
    : null;
  function setMode(next: "single" | "sweep", e: Event): void {
    mode = next;
    modeSwitch?.querySelectorAll("button").forEach((b) => b.classList.toggle("active", b === e.currentTarget));
    sweepBox.hidden = next !== "sweep";
    submitButton.textContent = next === "sweep" ? "Запустить эксперимент" : "Запустить";
  }

  const formEl = h(
    "form",
    {
      class: "form",
      onsubmit: async (e: Event) => {
        e.preventDefault();
        submitButton.disabled = true;
        try {
          if (mode === "single") {
            const job = await api.submitJob(task.id, form.values());
            navigate(`/jobs/${job.id}`);
          } else {
            const sweep: Record<string, number[]> = {};
            sweepDefs.forEach((d) => {
              const text = sweepInputs.get(d.name)!.value;
              if (text.trim()) sweep[d.name] = parseSweep(d, text);
            });
            const result = await api.submitExperiment({ taskId: task.id, title: titleInput.value, params: form.values(), sweep });
            navigate(`/experiments/${result.experiment.id}`);
          }
        } catch (err) {
          toast(errorMessage(err), "error");
        } finally {
          submitButton.disabled = false;
        }
      },
    },
    form.el,
    sweepBox,
    h("div", { class: "form-actions" }, submitButton, h("span", { class: "muted small" }, `Лимит времени: ${task.timeoutSec} с`)),
  );

  return h(
    "div",
    { class: "page" },
    pageHeader(`ЛР ${task.order}. ${task.title}`, task.summary, h("a", { href: `#/history?task=${task.id}`, class: "btn btn-ghost" }, "История по задаче")),
    card(
      null,
      h(
        "div",
        { class: "toolbar" },
        h("label", { class: "inline-field" }, h("span", {}, "Вариант из методички"), presetSelect),
        modeSwitch,
      ),
      formEl,
    ),
  );
}
