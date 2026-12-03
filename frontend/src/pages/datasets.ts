import { api, downloadFile } from "../api";
import { errorMessage, toast } from "../components/toast";
import { card, pageHeader, table } from "../components/ui";
import { formatBytes, formatDate, h } from "../dom";
import { render } from "../router";
import type { Dataset, DatasetKind } from "../types";

const KIND_LABELS: Record<DatasetKind, string> = {
  ARCHIVE: "ZIP-архив",
  TEXT: "Текст",
  FASTA: "FASTA",
};

function sequencesPanel(dataset: Dataset): HTMLElement {
  const results = h("div", { class: "suggest-list" });
  const search = h("input", { type: "search", placeholder: "ID или часть описания" });
  const load = async () => {
    const items = await api.sequences(dataset.id, search.value);
    results.replaceChildren(
      ...items.map((x) => h("div", { class: "suggest-item" }, h("code", {}, x.id), h("span", { class: "muted" }, ` ${x.length} п.н. ${x.description}`))),
    );
  };
  let timer = 0;
  search.addEventListener("input", () => {
    clearTimeout(timer);
    timer = window.setTimeout(load, 250);
  });
  return h("details", { ontoggle: load }, h("summary", {}, `Последовательности (${dataset.sequenceCount})`), h("div", { class: "suggest" }, search, results));
}

export async function datasetsPage(): Promise<HTMLElement> {
  const datasets = await api.datasets();
  const app = document.getElementById("app")!;
  const fileInput = h("input", { type: "file", required: true });
  const kindSelect = h(
    "select",
    {},
    h("option", { value: "" }, "Определить по расширению"),
    (Object.keys(KIND_LABELS) as DatasetKind[]).map((k) => h("option", { value: k }, KIND_LABELS[k])),
  );
  const uploadButton = h("button", { type: "submit", class: "btn btn-primary" }, "Загрузить");
  const uploadForm = h(
    "form",
    {
      class: "upload-row",
      onsubmit: async (e: Event) => {
        e.preventDefault();
        const file = fileInput.files?.[0];
        if (!file) return;
        uploadButton.disabled = true;
        uploadButton.textContent = "Загрузка…";
        try {
          await api.uploadDataset(file, (kindSelect.value || undefined) as DatasetKind | undefined);
          toast(`Файл ${file.name} загружен`);
          render(app);
        } catch (err) {
          toast(errorMessage(err), "error");
          uploadButton.disabled = false;
          uploadButton.textContent = "Загрузить";
        }
      },
    },
    h("label", { class: "field" }, h("span", { class: "field-label" }, "Файл"), fileInput),
    h("label", { class: "field" }, h("span", { class: "field-label" }, "Тип"), kindSelect),
    uploadButton,
  );
  const remove = (d: Dataset) => async () => {
    if (!confirm(`Удалить ${d.name}?`)) return;
    try {
      await api.deleteDataset(d.id);
      render(app);
    } catch (err) {
      toast(errorMessage(err), "error");
    }
  };
  const download = (d: Dataset) => () => downloadFile(`/api/datasets/${d.id}/download`, d.name).catch((e) => toast(errorMessage(e), "error"));
  return h(
    "div",
    { class: "page" },
    pageHeader("Наборы данных", "Системные наборы из методички и ваши собственные файлы"),
    card(
      "Загрузить файл",
      h("p", { class: "muted small" }, "ZIP с CSV-файлами (лаб. 2), текстовый файл с двумя последовательностями (лаб. 5), FASTA (лаб. 6)."),
      uploadForm,
    ),
    card(
      "Доступные наборы",
      table(
        ["Название", "Тип", "Размер", "Источник", "Добавлен", ""],
        datasets.map((d) => [
          h("div", {}, h("strong", {}, d.name), d.kind === "FASTA" && d.sequenceCount ? sequencesPanel(d) : null),
          KIND_LABELS[d.kind],
          formatBytes(d.sizeBytes),
          d.system ? h("span", { class: "badge badge-system" }, "системный") : h("span", { class: "badge" }, "мой"),
          formatDate(d.createdAt),
          h(
            "div",
            { class: "row-actions" },
            h("button", { class: "btn btn-ghost btn-sm", onclick: download(d) }, "Скачать"),
            d.system ? null : h("button", { class: "btn btn-danger btn-sm", onclick: remove(d) }, "Удалить"),
          ),
        ]),
      ),
    ),
  );
}
