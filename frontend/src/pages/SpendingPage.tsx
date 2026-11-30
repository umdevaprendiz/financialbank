import { useEffect, useMemo, useRef, useState } from "react";
import { getCategories, getEvolution, getSpending, type Category, type MonthTotal, type Spending } from "../api/finance";
import { ApiError } from "../api/client";
import { currency, relativeTime } from "../lib/format";
import { METHOD_LABEL } from "../lib/labels";
import {
  addDays, addMonths, dayMonth, isoDate, monthDate, monthKey, monthName, parseLocalDate, shortMonthName, startOfWeek,
} from "../lib/month";
import { ArrowDownIcon, ArrowUpIcon, ChevronLeftIcon, ChevronRightIcon, PlusIcon } from "../components/Icons";
import { Dialog } from "../components/Dialog";
import { ExpenseForm } from "../components/ExpenseForm";
import { ColumnChart, type Column } from "../components/ColumnChart";
import { CategoryBreakdown } from "../components/CategoryBreakdown";
import { CategoryGlyph } from "../components/CategoryGlyph";

type Mode = "week" | "month" | "custom";
type Period = { from: string; to: string };

const MODES: [Mode, string][] = [["week", "Semana"], ["month", "Mês"], ["custom", "Período"]];
const MAX_DAYS = 366;

function weekOf(date: Date): Period {
  const start = startOfWeek(date);
  return { from: isoDate(start), to: isoDate(addDays(start, 6)) };
}

function monthOf(key: string): Period {
  const start = monthDate(key);
  return { from: isoDate(start), to: isoDate(new Date(start.getFullYear(), start.getMonth() + 1, 0)) };
}

function periodFor(mode: Mode, anchor: Date, custom: Period): Period {
  if (mode === "week") return weekOf(anchor);
  if (mode === "month") return monthOf(monthKey(anchor));
  return custom;
}

function periodLabel(mode: Mode, period: Period) {
  const from = parseLocalDate(period.from);
  const to = parseLocalDate(period.to);
  if (mode === "month") return monthName(monthKey(from));
  return `${dayMonth(from)} – ${dayMonth(to)}${from.getFullYear() !== new Date().getFullYear() ? ` de ${from.getFullYear()}` : ""}`;
}

/** Períodos longos viram uma coluna por semana: 90 colunas finas não dão para ler. */
function columnsFor(spending: Spending): Column[] {
  const today = isoDate(new Date());
  if (spending.daily.length <= 62) {
    const last = spending.daily.length - 1;
    return spending.daily.map((d, i) => {
      const date = parseLocalDate(d.date);
      const n = date.getDate();
      const labeled = spending.daily.length <= 8 || n === 1 || n % 5 === 0 || i === last;
      return {
        key: d.date,
        axisLabel: labeled ? (spending.daily.length <= 8 ? date.toLocaleDateString("pt-BR", { weekday: "short" }).replace(".", "") : String(n)) : "",
        title: date.toLocaleDateString("pt-BR", { weekday: "short", day: "numeric", month: "long" }),
        value: Number(d.total),
        highlight: d.date === today,
      };
    });
  }
  const weeks: Column[] = [];
  for (let i = 0; i < spending.daily.length; i += 7) {
    const chunk = spending.daily.slice(i, i + 7);
    const start = parseLocalDate(chunk[0].date);
    const end = parseLocalDate(chunk[chunk.length - 1].date);
    weeks.push({
      key: chunk[0].date,
      axisLabel: weeks.length % 4 === 0 ? dayMonth(start) : "",
      title: `${dayMonth(start)} a ${dayMonth(end)}`,
      value: chunk.reduce((s, d) => s + Number(d.total), 0),
      highlight: chunk.some((d) => d.date === today),
    });
  }
  return weeks;
}

export function SpendingPage() {
  const [mode, setMode] = useState<Mode>("month");
  const [anchor, setAnchor] = useState(() => new Date());
  const [custom, setCustom] = useState<Period>(() => monthOf(monthKey()));
  const [spending, setSpending] = useState<Spending | null>(null);
  const [evolution, setEvolution] = useState<MonthTotal[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [categories, setCategories] = useState<Category[]>([]);
  // Muda a cada gasto lançado aqui, para buscar os números de novo.
  const [version, setVersion] = useState(0);
  const expenseDialog = useRef<HTMLDialogElement>(null);

  const period = periodFor(mode, anchor, custom);
  const customDays = Math.round((parseLocalDate(custom.to).getTime() - parseLocalDate(custom.from).getTime()) / 86_400_000) + 1;
  const customInvalid = mode === "custom" && (customDays < 1 || customDays > MAX_DAYS);
  const today = isoDate(new Date());
  const isCurrent = period.from <= today && today <= period.to;
  const untilMonth = monthKey(parseLocalDate(period.to > today ? today : period.to));

  useEffect(() => {
    getCategories()
      .then(setCategories)
      .catch(() => {
        // Sem as categorias o gasto ainda pode ser lançado, só fica sem categoria.
      });
  }, []);

  useEffect(() => {
    if (customInvalid) return;
    let cancelled = false;
    // eslint-disable-next-line react-hooks/set-state-in-effect -- mostra o carregamento enquanto busca o novo período
    setLoading(true);
    Promise.all([getSpending(period.from, period.to), getEvolution(6, untilMonth)])
      .then(([s, e]) => {
        if (cancelled) return;
        setSpending(s);
        setEvolution(e);
        setError(null);
      })
      .catch((err) => !cancelled && setError(err instanceof ApiError ? err.message : "Erro ao carregar os gastos."))
      .finally(() => !cancelled && setLoading(false));
    return () => {
      cancelled = true;
    };
  }, [period.from, period.to, untilMonth, customInvalid, version]);

  function afterExpenseAdded() {
    expenseDialog.current?.close();
    setVersion((v) => v + 1);
  }

  function shift(direction: -1 | 1) {
    if (mode === "week") setAnchor((a) => addDays(a, 7 * direction));
    else if (mode === "month") setAnchor((a) => monthDate(addMonths(monthKey(a), direction)));
  }

  const columns = useMemo(() => (spending ? columnsFor(spending) : []), [spending]);
  const months = useMemo<Column[]>(
    () => evolution.map((m) => ({
      key: m.month,
      axisLabel: shortMonthName(m.month),
      title: monthName(m.month),
      value: Number(m.total),
      highlight: m.month === untilMonth,
    })),
    [evolution, untilMonth],
  );

  const total = spending ? Number(spending.total) : 0;
  const previous = spending ? Number(spending.previousTotal) : 0;
  const change = spending ? Number(spending.percentChange) : 0;
  const isCurrentMonth = mode === "month" && monthKey(anchor) === monthKey();
  const projected = isCurrentMonth && spending ? Number(spending.dailyAverage) * spending.days : null;
  const byMethod = spending?.byMethod ?? [];
  const maxMethod = Math.max(...byMethod.map((m) => Number(m.total)), 1);
  const nextDisabled = mode !== "custom" && period.to >= today;

  return (
    <div>
      <div className="fin-head">
        <div>
          <div className="fin-date">Quanto e com o que você gastou</div>
          <h1 className="fin-hello">Gastos</h1>
        </div>
        <div className="period-controls">
          <div className="segmented segmented-compact" role="radiogroup" aria-label="Tipo de período">
            {MODES.map(([value, label]) => (
              <label key={value} className={mode === value ? "selected" : ""}>
                <input type="radio" name="period-mode" checked={mode === value} onChange={() => { setMode(value); setAnchor(new Date()); }} />
                {label}
              </label>
            ))}
          </div>
          {mode === "custom" ? (
            <div className="period-custom">
              <label>
                <span className="sr-only">De</span>
                <input type="date" value={custom.from} max={custom.to} onChange={(e) => e.target.value && setCustom({ ...custom, from: e.target.value })} />
              </label>
              <span className="meta">até</span>
              <label>
                <span className="sr-only">Até</span>
                <input type="date" value={custom.to} min={custom.from} onChange={(e) => e.target.value && setCustom({ ...custom, to: e.target.value })} />
              </label>
            </div>
          ) : (
            <div className="month-switcher" role="group" aria-label="Período">
              <button type="button" className="icon-btn" aria-label="Período anterior" onClick={() => shift(-1)}>
                <ChevronLeftIcon size={18} />
              </button>
              <span className="month-switcher-label" aria-live="polite">{periodLabel(mode, period)}</span>
              <button type="button" className="icon-btn" aria-label="Próximo período" disabled={nextDisabled} onClick={() => shift(1)}>
                <ChevronRightIcon size={18} />
              </button>
            </div>
          )}
          <button type="button" onClick={() => expenseDialog.current?.showModal()}>
            <PlusIcon size={18} /> Lançar gasto
          </button>
        </div>
      </div>

      {customInvalid && <p className="error-text" role="alert">Escolha um período de 1 a {MAX_DAYS} dias.</p>}
      {error && <p className="error-text" role="alert">{error}</p>}

      {!spending ? (
        <div className="page-loading"><span className="spinner" aria-label="Carregando" /></div>
      ) : (
        <div className={loading ? "is-refreshing" : ""}>
          <div className="stat-tiles">
            <section className="panel stat-tile">
              <span className="stat-tile-label">Total no período</span>
              <span className="stat-tile-value">{currency(total)}</span>
              {previous > 0 ? (
                <span className={`pill ${change > 0 ? "negative" : "positive"}`}>
                  {change > 0 ? <ArrowUpIcon size={12} /> : <ArrowDownIcon size={12} />}
                  {Math.abs(change).toFixed(1)}% vs. período anterior
                </span>
              ) : (
                <span className="meta">Sem gastos no período anterior</span>
              )}
            </section>
            <section className="panel stat-tile">
              <span className="stat-tile-label">Média por dia</span>
              <span className="stat-tile-value">{currency(Number(spending.dailyAverage))}</span>
              <span className="meta">{isCurrent ? "pelos dias que já passaram" : `em ${spending.days} dias`}</span>
            </section>
            <section className="panel stat-tile">
              <span className="stat-tile-label">Lançamentos</span>
              <span className="stat-tile-value">{spending.count}</span>
              <span className="meta">{spending.count > 0 ? `${currency(total / spending.count)} em média cada` : "nenhum no período"}</span>
            </section>
            {projected !== null && (
              <section className="panel stat-tile">
                <span className="stat-tile-label">Projeção do mês</span>
                <span className="stat-tile-value">{currency(projected)}</span>
                <span className="meta">no ritmo de hoje</span>
              </section>
            )}
          </div>

          <div className="fin-grid">
            <section className="panel">
              <div className="card-head" style={{ marginBottom: 20 }}>
                <h2>{spending.daily.length > 62 ? "Gastos por semana" : "Gastos por dia"}</h2>
                <span className="meta">{periodLabel(mode, period)}</span>
              </div>
              <ColumnChart columns={columns} format={currency} label={`Gastos em ${periodLabel(mode, period)}`} valueLabel="Gasto" height={200} />
            </section>

            <section className="panel">
              <h2 style={{ marginBottom: 18 }}>Por categoria</h2>
              <CategoryBreakdown items={spending.byCategory} total={total} />
            </section>

            <section className="panel">
              <div className="card-head" style={{ marginBottom: 20 }}>
                <h2>Últimos 6 meses</h2>
                <span className="meta">Total gasto em cada mês</span>
              </div>
              <ColumnChart columns={months} format={currency} label="Total gasto por mês" valueLabel="Total" height={200} />
            </section>

            <section className="panel">
              <h2 style={{ marginBottom: 18 }}>Por forma de pagamento</h2>
              {byMethod.length === 0 ? (
                <p className="empty-state">Nenhum gasto no período.</p>
              ) : (
                <ul className="method-list">
                  {byMethod.map((m) => (
                    <li key={m.method} className={`m-${m.method}`}>
                      <div className="method-top">
                        <span>{METHOD_LABEL[m.method]} <span className="meta">{m.count}x</span></span>
                        <span className="display-num">{currency(Number(m.total))}</span>
                      </div>
                      <div className="method-track">
                        <span style={{ width: `${(Number(m.total) / maxMethod) * 100}%` }} />
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </section>

            <section className="panel fin-span">
              <div className="card-head">
                <h2>Maiores gastos</h2>
                <span className="meta">os {spending.topExpenses.length} maiores do período</span>
              </div>
              {spending.topExpenses.length === 0 ? (
                <p className="empty-state">Nenhum gasto no período.</p>
              ) : (
                <ol className="top-list">
                  {spending.topExpenses.map((e, i) => (
                    <li key={e.id} className="top-row">
                      <span className="top-rank" aria-hidden="true">{i + 1}</span>
                      <CategoryGlyph category={e.category} />
                      <div className="tx-text">
                        <div className="tx-title">{e.description || e.category?.name || METHOD_LABEL[e.paymentMethod]}</div>
                        <span className="meta">
                          {relativeTime(e.dateCreation)} · {e.category?.name ?? "Sem categoria"} · {METHOD_LABEL[e.paymentMethod]}
                        </span>
                      </div>
                      <span className="tx-amount">
                        −{currency(Number(e.amount))}
                        {total > 0 && <small>{((Number(e.amount) / total) * 100).toFixed(0)}% do período</small>}
                      </span>
                    </li>
                  ))}
                </ol>
              )}
            </section>
          </div>
        </div>
      )}

      <Dialog dialogRef={expenseDialog} title="Lançar gasto">
        <ExpenseForm categories={categories} onSaved={afterExpenseAdded} />
      </Dialog>
    </div>
  );
}
