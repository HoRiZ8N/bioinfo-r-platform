import { h, s } from "../dom";

interface BarChartOptions {
  height?: number;
  format?: (value: number) => string;
  yLabel?: string;
  highlight?: number;
}

export function barChart(labels: string[], values: number[], options: BarChartOptions = {}): HTMLElement {
  const height = options.height ?? 220;
  const format = options.format ?? ((v: number) => (Number.isInteger(v) ? String(v) : v.toFixed(3)));
  const barWidth = Math.max(10, Math.min(48, 640 / Math.max(values.length, 1)));
  const gap = Math.max(4, barWidth * 0.25);
  const longest = Math.max(0, ...labels.map((l) => l.length));
  const left = Math.max(52, longest * 5);
  const bottom = 24 + longest * 4.2;
  const top = 18;
  const width = left + values.length * (barWidth + gap) + gap;
  const finite = values.filter((v) => Number.isFinite(v));
  const tickFormat = finite.every(Number.isInteger) ? (v: number) => String(Math.round(v)) : format;
  const max = Math.max(0, ...finite);
  const min = Math.min(0, ...finite);
  const span = max - min || 1;
  const plotHeight = height - top - bottom;
  const y = (v: number) => top + ((max - v) / span) * plotHeight;
  const ticks = [min, min + span / 2, max];
  const svg = s(
    "svg",
    { viewBox: `0 0 ${width} ${height}`, class: "chart", preserveAspectRatio: "xMinYMin meet", style: `max-width:${width}px` },
    ticks.map((t) =>
      s(
        "g",
        {},
        s("line", { x1: left, x2: width, y1: y(t), y2: y(t), class: "chart-grid" }),
        s("text", { x: left - 8, y: y(t) + 4, class: "chart-tick", "text-anchor": "end" }, tickFormat(t)),
      ),
    ),
    values.map((v, i) => {
      const x = left + gap + i * (barWidth + gap);
      const value = Number.isFinite(v) ? v : 0;
      const y0 = y(Math.max(value, 0));
      const barHeight = Math.max(1, Math.abs(y(value) - y(0)));
      return s(
        "g",
        {},
        s(
          "rect",
          {
            x,
            y: y0,
            width: barWidth,
            height: barHeight,
            rx: 3,
            class: `chart-bar${options.highlight === i ? " chart-bar-hl" : ""}${value < 0 ? " chart-bar-neg" : ""}`,
          },
          s("title", {}, `${labels[i]}: ${Number.isFinite(v) ? format(v) : "нет данных"}`),
        ),
        s(
          "text",
          {
            x: x + barWidth / 2,
            y: height - bottom + 14,
            class: "chart-label",
            "text-anchor": "end",
            transform: `rotate(-35 ${x + barWidth / 2} ${height - bottom + 14})`,
          },
          labels[i],
        ),
      );
    }),
    options.yLabel ? s("text", { x: 12, y: top - 6, class: "chart-tick" }, options.yLabel) : null,
  );
  return h("div", { class: "chart-wrap" }, svg);
}
