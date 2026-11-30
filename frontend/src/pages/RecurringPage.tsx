import { useCallback, useEffect, useRef, useState } from "react";
import {
  createRecurring,
  deleteRecurring,
  getCategories,
  getRecurring,
  updateRecurring,
  type Category,
  type PaymentMethod,
  type Recurring,
} from "../api/finance";
import { ApiError } from "../api/client";
import { MONEY_HINT, moneyText, parseMoney } from "../lib/money";
import { currency } from "../lib/format";
import { METHOD_LABEL } from "../lib/labels";
import { dayMonth, parseLocalDate } from "../lib/month";
import { CategoryGlyph } from "../components/CategoryGlyph";
import { Dialog } from "../components/Dialog";
import { PencilIcon, PlusIcon, TrashIcon } from "../components/Icons";

export function RecurringPage() {
  const [items, setItems] = useState<Recurring[] | null>(null);
  const [categories, setCategories] = useState<Category[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [editing, setEditing] = useState<Recurring | null>(null);
  const [formKey, setFormKey] = useState(0);
  const dialog = useRef<HTMLDialogElement>(null);

  const load = useCallback(async () => {
    try {
      const [list, cats] = await Promise.all([getRecurring(), getCategories()]);
      setItems(list);
      setCategories(cats);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao carregar os gastos recorrentes.");
    }
  }, []);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- carregar a lista ao montar a página
    load();
  }, [load]);

  function openForm(item: Recurring | null) {
    setEditing(item);
    setFormKey((k) => k + 1);
    requestAnimationFrame(() => dialog.current?.showModal());
  }

  async function afterSave() {
    dialog.current?.close();
    await load();
  }

  if (error) return <p className="error-text" role="alert">{error}</p>;
  if (!items) {
    return (
      <div className="page-loading">
        <span className="spinner" aria-label="Carregando" />
      </div>
    );
  }

  const monthlyTotal = items.filter((i) => i.active).reduce((s, i) => s + Number(i.amount), 0);

  return (
    <div className="page-narrow">
      <div className="page-head">
        <div>
          <h1>Gastos recorrentes</h1>
          <p className="page-sub">
            Aluguel, assinaturas, mensalidades: cadastre uma vez e o gasto é lançado sozinho no dia do vencimento.
            Alguns dias antes, chega um lembrete no sino.
          </p>
        </div>
        <button type="button" onClick={() => openForm(null)}>
          <PlusIcon size={18} /> Novo recorrente
        </button>
      </div>

      {items.length > 0 && (
        <div className="stat-tiles stat-tiles-2">
          <section className="panel stat-tile">
            <span className="stat-tile-label">Comprometido por mês</span>
            <span className="stat-tile-value">{currency(monthlyTotal)}</span>
            <span className="meta">{items.filter((i) => i.active).length} ativo(s)</span>
          </section>
        </div>
      )}

      <section className="panel">
        {items.length === 0 ? (
          <p className="empty-state">Nenhum gasto recorrente ainda. Que tal começar pelo aluguel ou pelas assinaturas?</p>
        ) : (
          <ul className="row-list">
            {items.map((r) => (
              <li key={r.id} className={`row-item ${r.active ? "" : "row-muted"}`}>
                <CategoryGlyph category={r.category} />
                <div className="row-main">
                  <span className="row-title">{r.description}</span>
                  <span className="meta">
                    Todo dia {r.dayOfMonth} · {METHOD_LABEL[r.paymentMethod]}
                    {r.category ? ` · ${r.category.name}` : ""}
                    {" · "}
                    {!r.active
                      ? "pausado"
                      : r.nextDueDate
                        ? `próximo: ${dayMonth(parseLocalDate(r.nextDueDate))}`
                        : ""}
                    {r.active && r.postedThisMonth && <span className="pill positive legend-pill">lançado este mês</span>}
                  </span>
                </div>
                <span className="tx-amount">{currency(Number(r.amount))}</span>
                <button type="button" className="icon-btn" aria-label={`Editar ${r.description}`} onClick={() => openForm(r)}>
                  <PencilIcon size={18} />
                </button>
              </li>
            ))}
          </ul>
        )}
      </section>

      <Dialog dialogRef={dialog} title={editing ? "Editar recorrente" : "Novo gasto recorrente"} onClose={() => setEditing(null)}>
        <RecurringForm key={formKey} item={editing} categories={categories} onSaved={afterSave} />
      </Dialog>
    </div>
  );
}

function RecurringForm({ item, categories, onSaved }: { item: Recurring | null; categories: Category[]; onSaved: () => Promise<void> }) {
  const [description, setDescription] = useState(item?.description ?? "");
  const [amount, setAmount] = useState(item ? moneyText(item.amount) : "");
  const [method, setMethod] = useState<PaymentMethod>(item?.paymentMethod ?? "BOLETO");
  const [categoryId, setCategoryId] = useState<string>(item?.category ? String(item.category.id) : "");
  const [day, setDay] = useState(item ? String(item.dayOfMonth) : "5");
  const [remind, setRemind] = useState(item ? String(item.remindDaysBefore) : "3");
  const [active, setActive] = useState(item?.active ?? true);
  const [saving, setSaving] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const prefix = item ? `rec-${item.id}` : "rec-new";

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    const value = parseMoney(amount);
    if (value === null || value <= 0) {
      setError(MONEY_HINT);
      return;
    }
    setSaving(true);
    setError(null);
    const input = {
      description,
      amount: value,
      paymentMethod: method,
      categoryId: categoryId ? Number(categoryId) : null,
      dayOfMonth: Number(day),
      remindDaysBefore: Number(remind),
      active,
    };
    try {
      if (item) await updateRecurring(item.id, input);
      else await createRecurring(input);
      await onSaved();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao salvar.");
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete() {
    if (!item) return;
    setSaving(true);
    try {
      await deleteRecurring(item.id);
      await onSaved();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao excluir.");
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit}>
      <div className="field">
        <label htmlFor={`${prefix}-desc`}>Descrição</label>
        <input id={`${prefix}-desc`} value={description} maxLength={200} onChange={(e) => setDescription(e.target.value)} placeholder="Ex.: aluguel, Netflix, academia" required autoFocus />
      </div>
      <div className="form-row">
        <div className="field">
          <label htmlFor={`${prefix}-amount`}>Valor</label>
          <div className="money-input">
            <span>R$</span>
            <input id={`${prefix}-amount`} type="text" inputMode="decimal" autoComplete="off" placeholder="0,00" value={amount} onChange={(e) => setAmount(e.target.value)} required />
          </div>
        </div>
        <div className="field">
          <label htmlFor={`${prefix}-day`}>Dia do vencimento</label>
          <input id={`${prefix}-day`} type="number" min={1} max={31} value={day} onChange={(e) => setDay(e.target.value)} required />
        </div>
      </div>
      <p className="hint-text form-hint">Em meses mais curtos, um vencimento no dia 31 cai no último dia do mês.</p>

      <fieldset className="field">
        <legend>Forma de pagamento</legend>
        <div className="chip-group">
          {(Object.keys(METHOD_LABEL) as PaymentMethod[]).map((m) => (
            <label key={m} className={`chip ${method === m ? "selected" : ""}`}>
              <input type="radio" name={`${prefix}-method`} checked={method === m} onChange={() => setMethod(m)} />
              {METHOD_LABEL[m]}
            </label>
          ))}
        </div>
      </fieldset>

      <div className="form-row">
        <div className="field">
          <label htmlFor={`${prefix}-cat`}>Categoria</label>
          <select id={`${prefix}-cat`} value={categoryId} onChange={(e) => setCategoryId(e.target.value)}>
            <option value="">Sem categoria</option>
            {categories.map((c) => <option key={c.id} value={String(c.id)}>{c.name}</option>)}
          </select>
        </div>
        <div className="field">
          <label htmlFor={`${prefix}-remind`}>Lembrete</label>
          <select id={`${prefix}-remind`} value={remind} onChange={(e) => setRemind(e.target.value)}>
            <option value="0">Sem lembrete</option>
            <option value="1">1 dia antes</option>
            <option value="3">3 dias antes</option>
            <option value="5">5 dias antes</option>
            <option value="7">7 dias antes</option>
          </select>
        </div>
      </div>

      <fieldset className="field">
        <legend>Situação</legend>
        <div className="segmented">
          <label className={active ? "selected" : ""}>
            <input type="radio" name={`${prefix}-active`} checked={active} onChange={() => setActive(true)} />
            Ativo
          </label>
          <label className={!active ? "selected" : ""}>
            <input type="radio" name={`${prefix}-active`} checked={!active} onChange={() => setActive(false)} />
            Pausado
          </label>
        </div>
      </fieldset>

      {!item && <p className="hint-text form-hint">Se o vencimento deste mês já passou, o primeiro lançamento automático é no mês que vem.</p>}
      {error && <p className="error-text" role="alert">{error}</p>}
      <button type="submit" className="btn-block" disabled={saving}>{saving ? "Salvando..." : item ? "Salvar alterações" : "Cadastrar"}</button>

      {item && (
        <div className="danger-zone">
          {confirmDelete ? (
            <>
              <span>Excluir? Os gastos já lançados continuam.</span>
              <button type="button" className="danger" onClick={handleDelete} disabled={saving}>Excluir</button>
              <button type="button" className="ghost" onClick={() => setConfirmDelete(false)}>Cancelar</button>
            </>
          ) : (
            <button type="button" className="ghost danger-text" onClick={() => setConfirmDelete(true)}>
              <TrashIcon size={16} /> Excluir recorrente
            </button>
          )}
        </div>
      )}
    </form>
  );
}
