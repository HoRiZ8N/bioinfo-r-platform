import { h } from "../dom";
import { renderLab2 } from "./lab2";
import { renderLab3 } from "./lab3";
import { renderLab4 } from "./lab4";
import { renderLab5 } from "./lab5";
import { renderLab6 } from "./lab6";

type Renderer = (result: never) => HTMLElement;

const RENDERERS: Record<string, Renderer> = {
  "lab2-pollution": renderLab2,
  "lab3-debruijn": renderLab3,
  "lab4-needleman-wunsch": renderLab4,
  "lab5-smith-waterman": renderLab5,
  "lab6-vectorization": renderLab6,
};

export function renderResult(taskId: string, result: unknown): HTMLElement {
  const renderer = RENDERERS[taskId];
  if (!renderer) return h("pre", { class: "code" }, JSON.stringify(result, null, 2));
  return (renderer as (r: unknown) => HTMLElement)(result);
}

export interface Metric {
  label: string;
  value: (result: unknown) => number;
}

export const EXPERIMENT_METRICS: Record<string, Metric[]> = {
  "lab3-debruijn": [{ label: "Длина генома", value: (r) => (r as { genomeLength: number }).genomeLength }],
  "lab4-needleman-wunsch": [
    { label: "Счёт", value: (r) => (r as { score: number }).score },
    { label: "Идентичность, %", value: (r) => (r as { identity: number }).identity },
    { label: "Пропусков", value: (r) => (r as { gaps: number }).gaps },
  ],
  "lab5-smith-waterman": [
    { label: "Балл", value: (r) => (r as { score: number }).score },
    { label: "Длина выравнивания", value: (r) => (r as { metrics: { alignmentLength: number } }).metrics.alignmentLength },
    { label: "Совпадения, %", value: (r) => (r as { metrics: { identityPercent: number } }).metrics.identityPercent },
  ],
  "lab6-vectorization": [
    {
      label: "Среднее Θ первой пары",
      value: (r) => {
        const seqs = (r as { sequences: { theta: Record<string, number> }[] }).sequences;
        const key = Object.keys(seqs[0].theta)[0];
        return seqs.reduce((sum, x) => sum + x.theta[key], 0) / seqs.length;
      },
    },
  ],
};
