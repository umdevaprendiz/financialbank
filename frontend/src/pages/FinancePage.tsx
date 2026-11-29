import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import {
  getCategories,
  getClosedMonths,
  getExpenses,
  getIncome,
  getInsights,
  getSummary,
  type Category,
  type ClosedMonth,
  type Insight,
  type ExpenseEntry,
  type ExpenseFilters,
  type MonthSummary,
  type PaymentMethod,
} from "../api/finance";
import { ApiError } from "../api/client";
import { useAuth } from "../context/useAuth";
import { currency, firstName, relativeTime, todayLabel } from "../lib/format";
import { monthKey, monthName, parseLocalDate, type MonthKey } from "../lib/month";
import { ArrowDownIcon, ArrowUpIcon, CheckIcon, PencilIcon, PlusIcon, SearchIcon, SparkIcon, TagIcon } from "../components/Icons";
import { LogoTile } from "../components/Logo";
import { Dialog } from "../components/Dialog";
import { ExpenseForm } from "../components/ExpenseForm";
import { METHOD_LABEL } from "../lib/labels";
import { IncomeForm } from "../components/IncomeForm";
import { MonthSwitcher } from "../components/MonthSwitcher";
import { ColumnChart, type Column } from "../components/ColumnChart";
import { CategoryBreakdown } from "../components/CategoryBreakdown";
import { CategoryGlyph } from "../components/CategoryGlyph";

const RING_C = 2 * Math.PI * 72;
const PAGE_SIZE = 20;

function ringColor(percent: number) {
  if (percent >= 100) return "var(--negative)";
  if (percent >= 80) return "var(--warning)";
  return "var(--accent)";
}

type Filters = Required<Pick<ExpenseFilters, "category" | "method" | "worthIt" | "q">>;
const NO_FILTERS: Filters = { category: "", method: "", worthIt: "", q: "" };

export function FinancePage() {
  const { user } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();
  const urlMonth = searchParams.get("mes");
  const month: MonthKey = urlMonth && /^\d{4}-\d{2}$/.test(urlMonth) && urlMonth <= monthKey() ? urlMonth : monthKey();
  const setMonth = useCallback(
    (next: MonthKey) => setSearchParams(next === monthKey() ? {} : { mes: next }, { replace: true }),
    [setSearchParams],
  );
  const [insights, setInsights] = useState<Insight[]>([]);
  const [closed, setClosed] = useState<ClosedMonth[]>([]);
  const [income, setIncome] = useState<number | null>(null);
  const [categories, setCategories] = useState<Category[]>([]);
  const [summary, setSummary] = useState<MonthSummary | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [filters, setFilters] = useState<Filters>(NO_FILTERS);
  const [search, setSearch] = useState("");
  const [expenses, setExpenses] = useState<ExpenseEntry[]>([]);
  const [page, setPage] = useState(0);
  const [hasNext, setHasNext] = useState(false);
  const [totalItems, setTotalItems] = useState(0);
  const [loadingList, setLoadingList] = useState(false);
  const [editing, setEditing] = useState<ExpenseEntry | null>(null);

  const expenseDialog = useRef<HTMLDialogElement>(null);
  const editDialog = useRef<HTMLDialogElement>(null);
  const incomeDialog = useRef<HTMLDialogElement>(null);

  const loadBase = useCallback(async () => {
    try {
      const [incomeData, categoryData] = await Promise.all([getIncome(), getCategories()]);
      setIncome(Number(incomeData.averageIncome));
      setCategories(categoryData);
    } catch (err) {
      setLoadError(err instanceof ApiError ? err.message : "Erro ao carregar dados financeiros.");
    }
  }, []);

  const loadSummary = useCallback(async () => {
    try {
      const [summaryData, insightData] = await Promise.all([getSummary(month), getInsights(month)]);
      setSummary(summaryData);
      setInsights(insightData);
    } catch (err) {
      setLoadError(err instanceof ApiError ? err.message : "Erro ao carregar o resumo do mês.");
    }
  }, [month]);

  const loadExpenses = useCallback(
    async (nextPage: number) => {
      setLoadingList(true);
      try {
        const data = await getExpenses({ month, ...filters }, nextPage, PAGE_SIZE);
        setExpenses((prev) => (nextPage === 0 ? data.items : [...prev, ...data.items]));
        setPage(data.page);
        setHasNext(data.hasNext);
        setTotalItems(data.totalItems);
      } catch (err) {
        setLoadError(err instanceof ApiError ? err.message : "Erro ao carregar os gastos.");
      } finally {
        setLoadingList(false);
      }
    },
    [month, filters],
  );

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- carregar renda e categorias ao montar a página
    loadBase();
    getClosedMonths().then(setClosed).catch(() => undefined);
  }, [loadBase]);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- recarregar o resumo quando o mês muda
    loadSummary();
  }, [loadSummary]);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- recarregar a lista quando o mês ou os filtros mudam
    loadExpenses(0);
  }, [loadExpenses]);

  // A busca por texto espera a pessoa parar de digitar.
  useEffect(() => {
    const timer = setTimeout(() => setFilters((f) => (f.q === search.trim() ? f : { ...f, q: search.trim() })), 350);
    return () => clearTimeout(timer);
  }, [search]);

  const days = useMemo<Column[]>(() => {
    const daily = summary?.daily ?? [];
    const last = daily.length;
    return daily.map((d, i) => {
      const date = parseLocalDate(d.date);
      const n = date.getDate();
      const isToday = summary?.currentMonth === true && i === last - 1;
      // Rótulo só em alguns dias (1, 5, 10, 15...) e no último/hoje: 31 números não cabem.
      const labeled = n === 1 || n % 5 === 0 || i === last - 1;
      return {
        key: d.date,
        axisLabel: labeled ? String(n) : "",
        title: date.toLocaleDateString("pt-BR", { weekday: "short", day: "numeric", month: "long" }),
        value: Number(d.total),
        highlight: isToday,
      };
    });
  }, [summary]);

  async function afterExpenseChange(dialog: React.RefObject<HTMLDialogElement | null>) {
    dialog.current?.close();
    await Promise.all([loadSummary(), loadExpenses(0)]);
  }

  async function afterIncomeChange() {
    incomeDialog.current?.close();
    await Promise.all([loadBase(), loadSummary()]);
  }

  function openEdit(expense: ExpenseEntry) {
    setEditing(expense);
    // Abre depois que o formulário do gasto escolhido foi montado.
    requestAnimationFrame(() => editDialog.current?.showModal());
  }

  if (loadError) return <p className="error-text" role="alert">{loadError}</p>;

  if (income === null) {
    return (
      <div className="page-loading">
        <span className="spinner" aria-label="Carregando" />
      </div>
    );
  }

  if (income === 0) {
    return (
      <div className="onboarding">
        <LogoTile size={48} />
        <h1>Qual a sua renda média por mês?</h1>
        <p className="subtitle">É com ela que a gente calcula quanto ainda resta no mês. Dá pra mudar quando quiser.</p>
        <div className="card">
          <IncomeForm submitLabel="Salvar e continuar" onSaved={afterIncomeChange} />
        </div>
      </div>
    );
  }

  const isCurrent = summary?.currentMonth ?? month === monthKey();
  const closedMonth = closed.find((c) => c.month === month) ?? null;
  const percent = summary ? Number(summary.percentOfIncomeSpent) : 0;
  const remaining = summary ? Number(summary.remaining) : income;
  const spent = summary ? Number(summary.totalSpent) : 0;
  const change = summary ? Number(summary.percentChangeVsPreviousMonth) : 0;
  const previous = summary ? Number(summary.previousMonthTotal) : 0;
  const daysLeft = summary?.daysLeft ?? 0;
  const perDay = remaining > 0 && daysLeft > 0 ? remaining / daysLeft : 0;
  const projected = summary?.projectedTotal == null ? null : Number(summary.projectedTotal);

  const remainingText = currency(Math.abs(remaining));
  const commaAt = remainingText.lastIndexOf(",");
  const remainingMain = commaAt > 0 ? remainingText.slice(0, commaAt) : remainingText;
  const remainingCents = commaAt > 0 ? remainingText.slice(commaAt) : "";

  const byMethod = summary?.byMethod ?? [];
  const maxMethod = Math.max(...byMethod.map((m) => Number(m.total)), 1);
  const filtering = Object.values(filters).some(Boolean);

  const balanceLabel = remaining < 0
    ? (isCurrent ? "Você passou da renda em" : `Passou da renda em ${monthName(month, false).toLowerCase()}`)
    : (isCurrent ? "Disponível este mês" : `Sobrou em ${monthName(month, false).toLowerCase()}`);

  return (
    <div>
      <div className="fin-head">
        <div>
          <div className="fin-date">{todayLabel()}</div>
          <h1 className="fin-hello">Olá, {firstName(user?.nome) || "Usuário"}</h1>
        </div>
        <MonthSwitcher month={month} onChange={setMonth} />
      </div>

      <div className="fin-grid">
        <section className="panel balance" aria-label="Saldo do mês">
          <div>
            <div className="balance-label">{balanceLabel}</div>
            <div className={`balance-amount ${remaining < 0 ? "negative" : ""}`}>
              {remaining < 0 ? "−" : ""}{remainingMain}
              <span className="balance-cents">{remainingCents}</span>
            </div>
            <div className="balance-sub">
              <span>Gasto <strong>{currency(spent)}</strong> de {currency(income)}</span>
              {previous > 0 && (
                <span className={`pill ${change > 0 ? "negative" : "positive"}`}>
                  {change > 0 ? <ArrowUpIcon size={12} /> : <ArrowDownIcon size={12} />}
                  {Math.abs(change).toFixed(1)}% vs. mês anterior
                </span>
              )}
            </div>
            <div className="balance-actions">
              <button type="button" onClick={() => expenseDialog.current?.showModal()}>
                <PlusIcon size={18} /> Lançar gasto
              </button>
              <button type="button" className="secondary" onClick={() => incomeDialog.current?.showModal()}>
                <PencilIcon size={16} /> Ajustar renda
              </button>
            </div>
          </div>
          <div className="ring">
            <svg width="176" height="176" viewBox="0 0 176 176" role="img" aria-label={`${Math.round(percent)}% da renda usada`}>
              <circle cx="88" cy="88" r="72" fill="none" stroke="var(--border)" strokeWidth="14" />
              <circle
                cx="88" cy="88" r="72" fill="none"
                stroke={ringColor(percent)} strokeWidth="14" strokeLinecap="round"
                strokeDasharray={`${(Math.min(percent, 100) / 100) * RING_C} ${RING_C}`}
                transform="rotate(-90 88 88)"
              />
            </svg>
            <div className="ring-center" aria-hidden="true">
              <strong>{Math.round(percent)}%</strong>
              <span>da renda</span>
            </div>
          </div>
        </section>

        <section className="panel">
          <h2 style={{ marginBottom: 14 }}>{isCurrent ? "Este mês" : monthName(month)}</h2>
          <div className="stat-rows">
            {isCurrent ? (
              <div className="stat-row">
                <span className="label">Dá pra gastar por dia</span>
                <span className="value">
                  {currency(perDay)}
                  <small>{remaining > 0 ? `pelos próximos ${daysLeft} dias` : "a renda do mês já foi"}</small>
                </span>
              </div>
            ) : (
              <div className="stat-row">
                <span className="label">Média por dia</span>
                <span className="value">{currency(Number(summary?.dailyAverage ?? 0))}</span>
              </div>
            )}
            {projected !== null && (
              <div className="stat-row">
                <span className="label">No ritmo de hoje, o mês fecha em</span>
                <span className={`value ${projected > income ? "negative-text" : ""}`}>
                  {currency(projected)}
                  <small>{projected > income ? `${currency(projected - income)} acima da renda` : `${currency(income - projected)} abaixo da renda`}</small>
                </span>
              </div>
            )}
            <div className="stat-row">
              <span className="label">Vs. mês anterior</span>
              <span className="value">
                {previous > 0 ? `${change > 0 ? "+" : ""}${change.toFixed(1)}%` : "—"}
                <small>{previous > 0 ? `${currency(previous)} no mês anterior` : "Sem gastos no mês anterior"}</small>
              </span>
            </div>
            <div className="stat-row">
              <span className="label">Não valeu a pena</span>
              <span className="value">
                {currency(Number(summary?.notWorthItTotal ?? 0))}
                <small>{summary?.notWorthItCount ?? 0} gasto(s)</small>
              </span>
            </div>
            <div className="stat-row">
              <span className="label">Lançamentos</span>
              <span className="value">{summary?.count ?? 0}</span>
            </div>
          </div>
        </section>

        <section className="panel">
          <div className="card-head" style={{ marginBottom: 20 }}>
            <h2>Gastos por dia</h2>
            <span className="meta">Média de {currency(Number(summary?.dailyAverage ?? 0))}/dia</span>
          </div>
          {days.length === 0 ? (
            <p className="empty-state">Sem dias para mostrar.</p>
          ) : (
            <ColumnChart columns={days} format={currency} label={`Gastos por dia em ${monthName(month)}`} valueLabel="Gasto" height={200} />
          )}
        </section>

        <section className="panel">
          <div className="card-head" style={{ marginBottom: 18 }}>
            <h2>Por categoria</h2>
            <Link to="/categorias" className="meta-link"><TagIcon size={14} /> Categorias</Link>
          </div>
          <CategoryBreakdown items={summary?.byCategory ?? []} total={spent} limit={6} />
        </section>

        {(insights.length > 0 || closedMonth) && (
          <section className="panel fin-span-md" aria-labelledby="insights-title">
            <div className="card-head">
              <h2 id="insights-title"><SparkIcon size={16} /> {isCurrent ? "Observações do mês" : `Observações de ${monthName(month, false).toLowerCase()}`}</h2>
              {closedMonth && (
                <span className="pill neutral"><CheckIcon size={12} /> mês fechado</span>
              )}
            </div>
            {closedMonth && (
              <p className="closed-month">
                Fechou com {currency(Number(closedMonth.total))} em {closedMonth.expenseCount} gasto(s)
                {Number(closedMonth.income) > 0 && (Number(closedMonth.income) >= Number(closedMonth.total)
                  ? `, sobraram ${currency(Number(closedMonth.income) - Number(closedMonth.total))}`
                  : `, ${currency(Number(closedMonth.total) - Number(closedMonth.income))} acima da renda`)}
                {closedMonth.topCategory ? `. Onde mais saiu dinheiro: ${closedMonth.topCategory}.` : "."}
              </p>
            )}
            <ul className="insight-list">
              {insights.map((i) => (
                <li key={i.kind + i.title} className={`insight insight-${i.tone}`}>
                  <span className="insight-mark" aria-hidden="true" />
                  <div>
                    <strong>{i.title}</strong>
                    <span>{i.body}</span>
                  </div>
                </li>
              ))}
            </ul>
          </section>
        )}

        <section className="panel fin-span-md">
          <h2 style={{ marginBottom: 18 }}>Por forma de pagamento</h2>
          {byMethod.length === 0 ? (
            <p className="empty-state">Nenhum gasto no período.</p>
          ) : (
            <ul className="method-list method-list-grid">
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
            <h2>Movimentações</h2>
            <span className="meta">{totalItems} {totalItems === 1 ? "gasto" : "gastos"}{filtering ? " no filtro" : ""}</span>
          </div>

          <div className="filter-row" role="search">
            <label className="search-input">
              <SearchIcon size={16} />
              <span className="sr-only">Buscar na descrição ou no motivo</span>
              <input type="search" placeholder="Buscar..." value={search} maxLength={100} onChange={(e) => setSearch(e.target.value)} />
            </label>
            <label>
              <span className="sr-only">Categoria</span>
              <select value={filters.category} onChange={(e) => setFilters({ ...filters, category: e.target.value })}>
                <option value="">Todas as categorias</option>
                {categories.map((c) => <option key={c.id} value={String(c.id)}>{c.name}</option>)}
                <option value="none">Sem categoria</option>
              </select>
            </label>
            <label>
              <span className="sr-only">Forma de pagamento</span>
              <select value={filters.method} onChange={(e) => setFilters({ ...filters, method: e.target.value as PaymentMethod | "" })}>
                <option value="">Todas as formas</option>
                {(Object.keys(METHOD_LABEL) as PaymentMethod[]).map((m) => <option key={m} value={m}>{METHOD_LABEL[m]}</option>)}
              </select>
            </label>
            <label>
              <span className="sr-only">Valeu a pena?</span>
              <select value={filters.worthIt} onChange={(e) => setFilters({ ...filters, worthIt: e.target.value as Filters["worthIt"] })}>
                <option value="">Valeu ou não</option>
                <option value="true">Valeu a pena</option>
                <option value="false">Não valeu</option>
              </select>
            </label>
            {filtering && (
              <button type="button" className="ghost" onClick={() => { setSearch(""); setFilters(NO_FILTERS); }}>
                Limpar
              </button>
            )}
          </div>

          {expenses.length === 0 && !loadingList && (
            <p className="empty-state">
              {filtering ? "Nenhum gasto com esses filtros." : isCurrent ? "Nenhum gasto lançado ainda. Que tal o primeiro?" : "Nenhum gasto neste mês."}
            </p>
          )}
          <ul className={loadingList && page === 0 ? "is-refreshing" : ""}>
            {expenses.map((e) => (
              <li key={e.id}>
                <button type="button" className="tx-row" onClick={() => openEdit(e)} aria-label={`Editar ${e.description || METHOD_LABEL[e.paymentMethod]}, ${currency(Number(e.amount))}`}>
                  <CategoryGlyph category={e.category} />
                  <div className="tx-text">
                    <div className="tx-title">{e.description || e.category?.name || METHOD_LABEL[e.paymentMethod]}</div>
                    <span className="meta">
                      {relativeTime(e.dateCreation)} · {e.category?.name ?? "Sem categoria"} · {METHOD_LABEL[e.paymentMethod]}
                      {e.reason ? ` · ${e.reason}` : ""}
                    </span>
                  </div>
                  {e.worthIt !== null && (
                    <span className={`pill ${e.worthIt ? "positive" : "negative"}`}>{e.worthIt ? "valeu" : "não valeu"}</span>
                  )}
                  <span className="tx-amount">−{currency(Number(e.amount))}</span>
                </button>
              </li>
            ))}
          </ul>
          {hasNext && (
            <div className="load-more">
              <button type="button" className="secondary" disabled={loadingList} onClick={() => loadExpenses(page + 1)}>
                {loadingList ? "Carregando..." : "Carregar mais"}
              </button>
            </div>
          )}
        </section>
      </div>

      <Dialog dialogRef={expenseDialog} title="Lançar gasto">
        <ExpenseForm categories={categories} onSaved={() => afterExpenseChange(expenseDialog)} />
      </Dialog>
      <Dialog dialogRef={editDialog} title="Editar gasto" onClose={() => setEditing(null)}>
        {editing && (
          <ExpenseForm key={editing.id} categories={categories} expense={editing} onSaved={() => afterExpenseChange(editDialog)} />
        )}
      </Dialog>
      <Dialog dialogRef={incomeDialog} title="Ajustar renda">
        <IncomeForm initial={income} submitLabel="Salvar renda" onSaved={afterIncomeChange} />
      </Dialog>
    </div>
  );
}
