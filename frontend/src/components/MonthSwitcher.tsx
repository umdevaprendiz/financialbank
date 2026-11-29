import { addMonths, monthKey, monthName, type MonthKey } from "../lib/month";
import { ChevronLeftIcon, ChevronRightIcon } from "./Icons";

type Props = { month: MonthKey; onChange: (month: MonthKey) => void };

/** ‹ Novembro de 2026 › — não deixa passar do mês atual. */
export function MonthSwitcher({ month, onChange }: Props) {
  const current = monthKey();
  const isCurrent = month >= current;
  return (
    <div className="month-switcher" role="group" aria-label="Mês">
      <button type="button" className="icon-btn" aria-label="Mês anterior" onClick={() => onChange(addMonths(month, -1))}>
        <ChevronLeftIcon size={18} />
      </button>
      <span className="month-switcher-label" aria-live="polite">{monthName(month)}</span>
      <button
        type="button"
        className="icon-btn"
        aria-label="Próximo mês"
        disabled={isCurrent}
        onClick={() => onChange(addMonths(month, 1))}
      >
        <ChevronRightIcon size={18} />
      </button>
      {!isCurrent && (
        <button type="button" className="ghost month-switcher-today" onClick={() => onChange(current)}>
          Mês atual
        </button>
      )}
    </div>
  );
}
