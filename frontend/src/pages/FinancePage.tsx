import { useEffect, useMemo, useRef, useState, type ReactNode, type RefObject } from "react";
import {
  addExpense,
  getExpenses,
  getIncome,
  getSummary,
  updateIncome,
  type ExpenseEntry,
  type PaymentMethod,
  type PersonalFinanceSummary,
} from "../api/finance";
import { ApiError } from "../api/client";
import { useAuth } from "../context/useAuth";
import { currency, daysLeftInMonth, firstName, relativeTime, todayLabel } from "../lib/format";
import { ArrowDownIcon, ArrowUpIcon, CloseIcon, PencilIcon, PlusIcon } from "../components/Icons";
import { LogoTile } from "../components/Logo";

const METHOD_LABEL: Record<PaymentMethod, string> = {
  DINHEIRO: "Dinheiro",
  PIX: "PIX",
  CARTAO: "Cartão",
  BOLETO: "Boleto",
  TRANSFERENCIA: "Transferência",
};

const METHOD_SHORT: Record<PaymentMethod, string> = {
  DINHEIRO: "R$",
  PIX: "PX",
  CARTAO: "CC",
  BOLETO: "BL",
  TRANSFERENCIA: "TR",
};

type WorthIt = "sim" | "nao" | "";

const RING_C = 2 * Math.PI * 72;
const HISTORY_PREVIEW = 8;

function ringColor(percent: number) {
  if (percent >= 100) return "var(--negative)";
  if (percent >= 80) return "var(--warning)";
  return "var(--accent)";
}

function sameMonth(a: Date, b: Date) {
  return a.getFullYear() === b.getFullYear() && a.getMonth() === b.getMonth();
}

/** Soma dos gastos de cada um dos últimos `n` dias (hoje por último). */
function lastDays(expenses: ExpenseEntry[], n: number) {
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const days = Array.from({ length: n }, (_, i) => {
    const d = new Date(today);
    d.setDate(d.getDate() - (n - 1 - i));
    return { key: d.toDateString(), label: String(d.getDate()), total: 0, isToday: i === n - 1 };
  });
  const index = new Map(days.map((d, i) => [d.key, i]));
  for (const e of expenses) {
    const d = new Date(e.dateCreation);
    d.setHours(0, 0, 0, 0);
    const i = index.get(d.toDateString());
    if (i !== undefined) days[i].total += Number(e.amount);
  }
  return days;
}

export function FinancePage() {
  const { user } = useAuth();
  const [income, setIncome] = useState<number | null>(null);
  const [summary, setSummary] = useState<PersonalFinanceSummary | null>(null);
  const [expenses, setExpenses] = useState<ExpenseEntry[]>([]);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [showAll, setShowAll] = useState(false);
  const expenseDialog = useRef<HTMLDialogElement>(null);
  const incomeDialog = useRef<HTMLDialogElement>(null);

  async function loadAll() {
    try {
      const [incomeData, summaryData, expenseData] = await Promise.all([getIncome(), getSummary(), getExpenses()]);
      setIncome(Number(incomeData.averageIncome));
      setSummary(summaryData);
      setExpenses(expenseData);
    } catch (err) {
      setLoadError(err instanceof ApiError ? err.message : "Erro ao carregar dados financeiros.");
    }
  }

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- carregar os dados financeiros ao montar a página
    loadAll();
  }, []);

  const days = useMemo(() => lastDays(expenses, 14), [expenses]);

  const month = useMemo(() => {
    const now = new Date();
    const thisMonth = expenses.filter((e) => sameMonth(new Date(e.dateCreation), now));
    const notWorth = thisMonth.filter((e) => e.worthIt === false);
    return {
      count: thisMonth.length,
      notWorthTotal: notWorth.reduce((s, e) => s + Number(e.amount), 0),
      notWorthCount: notWorth.length,
    };
  }, [expenses]);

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
          <IncomeForm submitLabel="Salvar e continuar" onSaved={loadAll} />
        </div>
      </div>
    );
  }

  const percent = summary ? Number(summary.percentOfIncomeSpent) : 0;
  const remaining = summary ? Number(summary.remaining) : income;
  const spent = summary ? Number(summary.totalSpentThisMonth) : 0;
  const change = summary ? Number(summary.percentChangeVsPreviousMonth) : 0;
  const previous = summary ? Number(summary.previousMonthTotal) : 0;
  const daysLeft = daysLeftInMonth();
  const perDay = remaining > 0 ? remaining / daysLeft : 0;
  const avgPerDay = spent / new Date().getDate();

  const remainingText = currency(remaining);
  const commaAt = remainingText.lastIndexOf(",");
  const remainingMain = commaAt > 0 ? remainingText.slice(0, commaAt) : remainingText;
  const remainingCents = commaAt > 0 ? remainingText.slice(commaAt) : "";

  const maxDay = Math.max(...days.map((d) => d.total), 1);
  const byMethod = summary?.byMethod ?? [];
  const maxMethod = Math.max(...byMethod.map((m) => Number(m.total)), 1);
  const visibleExpenses = showAll ? expenses : expenses.slice(0, HISTORY_PREVIEW);

  async function afterSave(dialog: RefObject<HTMLDialogElement | null>) {
    dialog.current?.close();
    await loadAll();
  }

  return (
    <div>
      <div className="fin-head">
        <div>
          <div className="fin-date">{todayLabel()}</div>
          <h1 className="fin-hello">Olá, {firstName(user?.nome) || "Usuário"}</h1>
        </div>
      </div>

      <div className="fin-grid">
        <section className="panel balance" aria-label="Saldo do mês">
          <div>
            <div className="balance-label">{remaining < 0 ? "Você passou da renda em" : "Disponível este mês"}</div>
            <div className={`balance-amount ${remaining < 0 ? "negative" : ""}`}>
              {remainingMain}
              <span className="balance-cents">{remainingCents}</span>
            </div>
            <div className="balance-sub">
              <span>Gasto <strong>{currency(spent)}</strong> de {currency(income)}</span>
              {previous > 0 && (
                <span className={`pill ${change > 0 ? "negative" : "positive"}`}>
                  {change > 0 ? <ArrowUpIcon size={12} /> : <ArrowDownIcon size={12} />}
                  {Math.abs(change).toFixed(1)}% vs. mês passado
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
            <svg width="176" height="176" viewBox="0 0 176 176" role="img" aria-label={`${Math.round(percent)}% da renda já usada`}>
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
          <h2 style={{ marginBottom: 14 }}>Este mês</h2>
          <div className="stat-rows">
            <div className="stat-row">
              <span className="label">Dá pra gastar por dia</span>
              <span className="value">
                {currency(perDay)}
                <small>{remaining > 0 ? `pelos próximos ${daysLeft} dias` : "a renda do mês já foi"}</small>
              </span>
            </div>
            <div className="stat-row">
              <span className="label">Vs. mês passado</span>
              <span className="value">
                {previous > 0 ? `${change > 0 ? "+" : ""}${change.toFixed(1)}%` : "—"}
                <small>{previous > 0 ? `${currency(previous)} no mês anterior` : "Sem gastos no mês anterior"}</small>
              </span>
            </div>
            <div className="stat-row">
              <span className="label">Não valeu a pena</span>
              <span className="value">
                {currency(month.notWorthTotal)}
                <small>{month.notWorthCount} gasto(s)</small>
              </span>
            </div>
            <div className="stat-row">
              <span className="label">Lançamentos</span>
              <span className="value">{month.count}</span>
            </div>
          </div>
        </section>

        <section className="panel">
          <div className="card-head" style={{ marginBottom: 20 }}>
            <h2>Gastos por dia</h2>
            <span className="meta">Média de {currency(avgPerDay)}/dia no mês</span>
          </div>
          <div className="daily-chart" role="img" aria-label="Gastos de cada um dos últimos 14 dias">
            {days.map((d) => (
              <div key={d.key} className={`daily-col ${d.isToday ? "today" : ""}`} title={`Dia ${d.label}: ${currency(d.total)}`}>
                <div className="daily-bar" style={{ height: d.total > 0 ? Math.max(6, (d.total / maxDay) * 150) : 4 }} />
                <span className="daily-label">{d.label}</span>
              </div>
            ))}
          </div>
        </section>

        <section className="panel">
          <h2 style={{ marginBottom: 18 }}>Por forma de pagamento</h2>
          {byMethod.length === 0 ? (
            <p className="empty-state">Nenhum gasto neste mês.</p>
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
            <h2>Movimentações</h2>
            {expenses.length > HISTORY_PREVIEW && (
              <button type="button" className="ghost" onClick={() => setShowAll((v) => !v)}>
                {showAll ? "Ver menos" : `Ver todas (${expenses.length})`}
              </button>
            )}
          </div>
          {expenses.length === 0 && <p className="empty-state">Nenhum gasto lançado ainda. Que tal o primeiro?</p>}
          <ul>
            {visibleExpenses.map((e) => (
              <li key={e.id} className={`tx-row m-${e.paymentMethod}`}>
                <span className="method-badge" aria-hidden="true">{METHOD_SHORT[e.paymentMethod]}</span>
                <div className="tx-text">
                  <div className="tx-title">{e.description || METHOD_LABEL[e.paymentMethod]}</div>
                  <span className="meta">
                    {relativeTime(e.dateCreation)} · {METHOD_LABEL[e.paymentMethod]}
                    {e.reason ? ` · ${e.reason}` : ""}
                  </span>
                </div>
                {e.worthIt !== null && (
                  <span className={`pill ${e.worthIt ? "positive" : "negative"}`}>{e.worthIt ? "valeu" : "não valeu"}</span>
                )}
                <span className="tx-amount">−{currency(Number(e.amount))}</span>
              </li>
            ))}
          </ul>
        </section>
      </div>

      <Dialog dialogRef={expenseDialog} title="Lançar gasto">
        <ExpenseForm onSaved={() => afterSave(expenseDialog)} />
      </Dialog>
      <Dialog dialogRef={incomeDialog} title="Ajustar renda">
        <IncomeForm initial={income} submitLabel="Salvar renda" onSaved={() => afterSave(incomeDialog)} />
      </Dialog>
    </div>
  );
}

function Dialog({ dialogRef, title, children }: { dialogRef: RefObject<HTMLDialogElement | null>; title: string; children: ReactNode }) {
  const titleId = `dlg-${title.replace(/\s+/g, "-").toLowerCase()}`;
  return (
    <dialog
      ref={dialogRef}
      className="dialog"
      aria-labelledby={titleId}
      onClick={(e) => {
        // Clique no fundo escuro (fora do cartão) fecha.
        if (e.target === e.currentTarget) e.currentTarget.close();
      }}
    >
      <div className="dialog-card">
        <div className="dialog-head">
          <h2 id={titleId}>{title}</h2>
          <button type="button" className="icon-btn" aria-label="Fechar" onClick={() => dialogRef.current?.close()}>
            <CloseIcon />
          </button>
        </div>
        {children}
      </div>
    </dialog>
  );
}

function IncomeForm({ initial, submitLabel, onSaved }: { initial?: number; submitLabel: string; onSaved: () => Promise<void> | void }) {
  const [value, setValue] = useState(initial ? String(initial) : "");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    const n = Number(value);
    if (Number.isNaN(n) || n < 0) return;
    setSaving(true);
    setError(null);
    try {
      await updateIncome(n);
      await onSaved();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao salvar a renda.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit}>
      <div className="field">
        <label htmlFor="income">Renda média mensal</label>
        <div className="money-input money-input-lg">
          <span>R$</span>
          <input id="income" type="number" min="0" step="0.01" placeholder="0,00" value={value} onChange={(e) => setValue(e.target.value)} required />
        </div>
      </div>
      {error && <p className="error-text" role="alert">{error}</p>}
      <button type="submit" className="btn-block" disabled={saving}>{saving ? "Salvando..." : submitLabel}</button>
    </form>
  );
}

function ExpenseForm({ onSaved }: { onSaved: () => Promise<void> | void }) {
  const [amount, setAmount] = useState("");
  const [method, setMethod] = useState<PaymentMethod>("PIX");
  const [description, setDescription] = useState("");
  const [worthIt, setWorthIt] = useState<WorthIt>("");
  const [reason, setReason] = useState("");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    const value = Number(amount);
    if (Number.isNaN(value) || value <= 0) return;
    setSaving(true);
    setError(null);
    try {
      await addExpense({
        amount: value,
        paymentMethod: method,
        description,
        worthIt: worthIt === "" ? null : worthIt === "sim",
        reason,
      });
      setAmount("");
      setDescription("");
      setWorthIt("");
      setReason("");
      await onSaved();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao lançar gasto.");
    } finally {
      setSaving(false);
    }
  }

  const worthOptions: [WorthIt, string][] = [["sim", "Sim"], ["nao", "Não"], ["", "Não sei"]];

  return (
    <form onSubmit={handleSubmit}>
      <div className="field">
        <label htmlFor="amount">Valor</label>
        <div className="money-input money-input-lg">
          <span>R$</span>
          <input id="amount" type="number" min="0.01" step="0.01" placeholder="0,00" value={amount} onChange={(e) => setAmount(e.target.value)} required />
        </div>
      </div>

      <fieldset className="field">
        <legend>Forma de pagamento</legend>
        <div className="chip-group">
          {(Object.keys(METHOD_LABEL) as PaymentMethod[]).map((m) => (
            <label key={m} className={`chip ${method === m ? "selected" : ""}`}>
              <input type="radio" name="method" value={m} checked={method === m} onChange={() => setMethod(m)} />
              {METHOD_LABEL[m]}
            </label>
          ))}
        </div>
      </fieldset>

      <div className="field">
        <label htmlFor="description">Descrição</label>
        <input id="description" value={description} onChange={(e) => setDescription(e.target.value)} placeholder="Ex.: almoço, uber, aluguel..." />
      </div>

      <fieldset className="field">
        <legend>Valeu a pena?</legend>
        <div className="segmented">
          {worthOptions.map(([value, label]) => (
            <label key={label} className={worthIt === value ? `selected ${value === "nao" ? "neg" : ""}` : ""}>
              <input type="radio" name="worthIt" value={value} checked={worthIt === value} onChange={() => setWorthIt(value)} />
              {label}
            </label>
          ))}
        </div>
      </fieldset>

      <div className="field">
        <label htmlFor="reason">Por quê?</label>
        <input id="reason" value={reason} onChange={(e) => setReason(e.target.value)} placeholder="Opcional" />
      </div>

      {error && <p className="error-text" role="alert">{error}</p>}
      <button type="submit" className="btn-block" disabled={saving}>{saving ? "Salvando..." : "Lançar gasto"}</button>
    </form>
  );
}
