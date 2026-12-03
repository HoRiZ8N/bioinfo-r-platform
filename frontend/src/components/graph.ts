import { h, s } from "../dom";

export interface GraphEdge {
  from: string;
  to: string;
  kmer: string;
}

export function deBruijnGraph(nodes: string[], edges: GraphEdge[], eulerPath: string[]): HTMLElement {
  const order = [...new Set([...eulerPath, ...nodes])];
  const labelLength = Math.max(...order.map((n) => n.length));
  const nodeWidth = Math.max(44, labelLength * 9 + 18);
  const radius = Math.max(150, (order.length * (nodeWidth + 16)) / (2 * Math.PI));
  const size = radius * 2 + nodeWidth + 80;
  const center = size / 2;
  const position = new Map(
    order.map((node, i) => {
      const angle = (2 * Math.PI * i) / order.length - Math.PI / 2;
      return [node, { x: center + radius * Math.cos(angle), y: center + radius * Math.sin(angle) }];
    }),
  );
  const step = new Map<string, number>();
  for (let i = 0; i < eulerPath.length - 1; i++) {
    const key = `${eulerPath[i]}>${eulerPath[i + 1]}`;
    if (!step.has(key)) step.set(key, i + 1);
  }
  const edgeEls = edges.map((edge) => {
    const a = position.get(edge.from)!;
    const b = position.get(edge.to)!;
    const n = step.get(`${edge.from}>${edge.to}`);
    if (edge.from === edge.to) {
      const d = `M ${a.x - 10} ${a.y - 14} C ${a.x - 40} ${a.y - 70}, ${a.x + 40} ${a.y - 70}, ${a.x + 10} ${a.y - 14}`;
      return s("g", { class: "g-edge" }, s("path", { d, "marker-end": "url(#arrow)" }), s("title", {}, edge.kmer));
    }
    const dx = b.x - a.x;
    const dy = b.y - a.y;
    const len = Math.hypot(dx, dy) || 1;
    const ux = dx / len;
    const uy = dy / len;
    const trim = nodeWidth / 2 + 4;
    const sx = a.x + ux * trim * 0.8;
    const sy = a.y + uy * 18;
    const ex = b.x - ux * trim * 0.8;
    const ey = b.y - uy * 18;
    const bend = Math.min(40, len * 0.15);
    const cx = (sx + ex) / 2 - uy * bend;
    const cy = (sy + ey) / 2 + ux * bend;
    return s(
      "g",
      { class: "g-edge" },
      s("path", { d: `M ${sx} ${sy} Q ${cx} ${cy} ${ex} ${ey}`, "marker-end": "url(#arrow)" }),
      n ? s("circle", { cx, cy, r: 10, class: "g-step-bg" }) : null,
      n ? s("text", { x: cx, y: cy + 4, class: "g-step", "text-anchor": "middle" }, String(n)) : null,
      s("title", {}, `${edge.kmer}${n ? ` — шаг ${n}` : ""}`),
    );
  });
  const start = eulerPath[0];
  const end = eulerPath[eulerPath.length - 1];
  const nodeEls = order.map((node) => {
    const p = position.get(node)!;
    const cls = node === start ? "g-node g-start" : node === end ? "g-node g-end" : "g-node";
    return s(
      "g",
      { class: cls },
      s("rect", { x: p.x - nodeWidth / 2, y: p.y - 15, width: nodeWidth, height: 30, rx: 15 }),
      s("text", { x: p.x, y: p.y + 5, "text-anchor": "middle" }, node),
    );
  });
  const svg = s(
    "svg",
    { viewBox: `0 0 ${size} ${size}`, class: "graph", style: `max-width:${Math.min(size, 760)}px` },
    s(
      "defs",
      {},
      s(
        "marker",
        { id: "arrow", viewBox: "0 0 10 10", refX: 9, refY: 5, markerWidth: 7, markerHeight: 7, orient: "auto-start-reverse" },
        s("path", { d: "M 0 0 L 10 5 L 0 10 z", class: "g-arrow" }),
      ),
    ),
    edgeEls,
    nodeEls,
  );
  return h(
    "div",
    { class: "graph-wrap" },
    svg,
    h(
      "div",
      { class: "legend" },
      h("span", { class: "legend-item g-legend-start" }, "начало пути"),
      h("span", { class: "legend-item g-legend-end" }, "конец пути"),
      h("span", { class: "legend-item" }, "числа на рёбрах — порядок обхода эйлерова пути"),
    ),
  );
}
