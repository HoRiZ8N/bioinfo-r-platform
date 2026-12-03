import { api } from "../api";
import { formatBytes, h } from "../dom";
import type { Dataset, ParamDef, Params, Preset, TaskManifest } from "../types";

interface Field {
  def: ParamDef;
  el: HTMLElement;
  get(): unknown;
  set(value: unknown): void;
}

export interface ParamForm {
  el: HTMLElement;
  values(): Params;
  setValues(values: Params): void;
  applyPreset(preset: Preset): string[];
}

function wrap(def: ParamDef, control: HTMLElement, extra?: HTMLElement): HTMLElement {
  return h(
    "label",
    { class: "field" },
    h("span", { class: "field-label" }, def.label, def.required ? h("span", { class: "req" }, " *") : null),
    control,
    def.hint ? h("span", { class: "field-hint" }, def.hint) : null,
    extra ?? null,
  );
}

function textField(def: ParamDef, rows: number, transform: (v: string) => unknown = (v) => v): Field {
  const area = h("textarea", { rows, class: def.type === "dna" || def.type === "stringList" ? "mono" : "", spellcheck: "false" });
  if (def.type === "dna") area.addEventListener("input", () => (area.value = area.value.toUpperCase()));
  return {
    def,
    el: wrap(def, area),
    get: () => transform(area.value),
    set: (v) => (area.value = Array.isArray(v) ? v.join("\n") : v === undefined || v === null ? "" : String(v)),
  };
}

function numberField(def: ParamDef): Field {
  const input = h("input", {
    type: "number",
    step: def.type === "integer" ? "1" : "any",
    min: def.min,
    max: def.max,
  });
  return {
    def,
    el: wrap(def, input),
    get: () => (input.value === "" ? null : Number(input.value)),
    set: (v) => (input.value = v === undefined || v === null ? "" : String(v)),
  };
}

function selectField(def: ParamDef): Field {
  const select = h("select", {}, (def.options ?? []).map((o) => h("option", { value: o }, def.optionLabels?.[o] ?? o)));
  return { def, el: wrap(def, select), get: () => select.value, set: (v) => (select.value = String(v ?? "")) };
}

function multiselectField(def: ParamDef): Field {
  const boxes = (def.options ?? []).map((o) => ({ o, input: h("input", { type: "checkbox", value: o }) }));
  const group = h(
    "div",
    { class: "chips" },
    boxes.map(({ o, input }) =>
      h("label", { class: "chip" }, input, h("span", {}, def.optionLabels ? `${o}: ${def.optionLabels[o]}` : o)),
    ),
  );
  return {
    def,
    el: h("div", { class: "field" }, h("span", { class: "field-label" }, def.label), group),
    get: () => boxes.filter((b) => b.input.checked).map((b) => b.o),
    set: (v) => {
      const selected = new Set(Array.isArray(v) ? v.map(String) : []);
      boxes.forEach((b) => (b.input.checked = selected.has(b.o)));
    },
  };
}

function datasetField(def: ParamDef, datasets: Dataset[]): Field {
  const options = datasets.filter((d) => !def.datasetKind || d.kind === def.datasetKind);
  const select = h(
    "select",
    {},
    h("option", { value: "" }, options.length ? "— не выбран —" : "— нет подходящих наборов —"),
    options.map((d) =>
      h(
        "option",
        { value: d.id },
        `${d.name}${d.system ? " · системный" : ""} · ${formatBytes(d.sizeBytes)}${d.sequenceCount ? ` · ${d.sequenceCount} посл.` : ""}`,
      ),
    ),
  );
  const link = h("a", { href: "#/datasets", class: "field-hint" }, "Загрузить свой файл →");
  return {
    def,
    el: wrap(def, select, link),
    get: () => select.value || null,
    set: (v) => (select.value = v ? String(v) : ""),
  };
}

function idListField(def: ParamDef, source: () => string | null): Field {
  const area = h("textarea", { rows: 3, class: "mono", spellcheck: "false" });
  if (!def.suggestFrom) {
    return { def, el: wrap(def, area), get: () => area.value, set: (v) => (area.value = v == null ? "" : String(v)) };
  }
  const results = h("div", { class: "suggest-list" });
  const search = h("input", { type: "search", placeholder: "Поиск по ID или описанию в выбранном FASTA…" });
  let timer = 0;
  const append = (id: string) => {
    const current = area.value.split(/[\s,;]+/).filter(Boolean);
    if (!current.includes(id)) area.value = [...current, id].join(", ");
  };
  const load = async () => {
    const datasetId = source();
    if (!datasetId) {
      results.replaceChildren(h("div", { class: "muted small" }, "Сначала выберите FASTA-файл"));
      return;
    }
    const items = await api.sequences(datasetId, search.value);
    results.replaceChildren(
      ...items.map((x) =>
        h(
          "button",
          { type: "button", class: "suggest-item", onclick: () => append(x.id) },
          h("code", {}, x.id),
          h("span", { class: "muted" }, ` ${x.length} п.н. ${x.description}`),
        ),
      ),
    );
  };
  search.addEventListener("input", () => {
    clearTimeout(timer);
    timer = window.setTimeout(load, 250);
  });
  search.addEventListener("focus", load);
  return {
    def,
    el: wrap(def, area, h("div", { class: "suggest" }, search, results)),
    get: () => area.value,
    set: (v) => (area.value = v == null ? "" : String(v)),
  };
}

export function buildParamForm(task: TaskManifest, datasets: Dataset[]): ParamForm {
  const fields = new Map<string, Field>();
  for (const def of task.params) {
    const field = ((): Field => {
      switch (def.type) {
        case "dna":
          return textField(def, 2, (v) => v.replace(/\s/g, ""));
        case "stringList":
          return textField(def, 6, (v) => v.split(/[\s,;]+/).filter(Boolean));
        case "number":
        case "integer":
          return numberField(def);
        case "select":
          return selectField(def);
        case "multiselect":
          return multiselectField(def);
        case "dataset":
          return datasetField(def, datasets);
        case "idList":
          return idListField(def, () => (def.suggestFrom ? (fields.get(def.suggestFrom)?.get() as string | null) : null));
      }
    })();
    field.set(def.default ?? null);
    fields.set(def.name, field);
  }
  const values = (): Params => {
    const out: Params = {};
    fields.forEach((field, name) => {
      const v = field.get();
      if (v !== null && v !== "" && !(Array.isArray(v) && v.length === 0)) out[name] = v;
    });
    return out;
  };
  const setValues = (input: Params) => {
    Object.entries(input).forEach(([name, value]) => fields.get(name)?.set(value));
  };
  const applyPreset = (preset: Preset): string[] => {
    const missing: string[] = [];
    task.params.filter((p) => p.type !== "dataset").forEach((p) => fields.get(p.name)?.set(preset.values[p.name] ?? p.default ?? null));
    Object.entries(preset.datasets ?? {}).forEach(([param, name]) => {
      const found = datasets.find((d) => d.system && d.name === name) ?? datasets.find((d) => d.name === name);
      if (found) fields.get(param)?.set(found.id);
      else missing.push(name);
    });
    return missing;
  };
  return {
    el: h("div", { class: "form-grid" }, [...fields.values()].map((f) => f.el)),
    values,
    setValues,
    applyPreset,
  };
}
