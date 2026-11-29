import { useState } from "react";

export type Column = {
  key: string;
  /** Texto no eixo (vazio = sem rótulo, para não amontoar). */
  axisLabel: string;
  /** Nome completo para tooltip, leitor de tela e tabela ("5 de novembro"). */
  title: string;
  value: number;
  highlight?: boolean;
};

type Props = {
  columns: Column[];
  format: (value: number) => string;
  /** Nome do gráfico para leitores de tela e cabeçalho da tabela. */
  label: string;
  valueLabel?: string;
  height?: number;
};

/**
 * Colunas de uma série só (sem legenda: o título do painel diz o que é). Barras finas
 * (até 24px) com ponta arredondada e base reta, tooltip no hover e no foco do teclado,
 * e uma tabela escondida com todos os valores para quem usa leitor de tela.
 */
export function ColumnChart({ columns, format, label, valueLabel = "Valor", height = 150 }: Props) {
  const [active, setActive] = useState<number | null>(null);
  const max = Math.max(...columns.map((c) => c.value), 0);
  const current = active === null ? null : columns[active];

  return (
    <div className="col-chart" onMouseLeave={() => setActive(null)}>
      <div className="col-chart-plot" style={{ height }} aria-hidden="true">
        {columns.map((c, i) => (
          <div
            key={c.key}
            className={`col-chart-slot ${c.highlight ? "highlight" : ""} ${active === i ? "active" : ""}`}
            onMouseEnter={() => setActive(i)}
          >
            <div
              className={`col-chart-bar ${c.value === 0 ? "empty" : ""}`}
              style={{ height: c.value > 0 && max > 0 ? Math.max(4, (c.value / max) * height) : 2 }}
            />
          </div>
        ))}
        {current && active !== null && (
          <div
            className="chart-tooltip"
            style={{ left: `${((active + 0.5) / columns.length) * 100}%` }}
          >
            <span className="chart-tooltip-title">{current.title}</span>
            <strong>{format(current.value)}</strong>
          </div>
        )}
      </div>
      <div className="col-chart-axis" aria-hidden="true">
        {columns.map((c) => (
          <span key={c.key} className={c.highlight ? "highlight" : ""}>{c.axisLabel}</span>
        ))}
      </div>
      <table className="sr-only">
        <caption>{label}</caption>
        <thead>
          <tr><th scope="col">Período</th><th scope="col">{valueLabel}</th></tr>
        </thead>
        <tbody>
          {columns.map((c) => (
            <tr key={c.key}><th scope="row">{c.title}</th><td>{format(c.value)}</td></tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
