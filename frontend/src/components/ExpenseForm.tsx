import { useEffect, useRef, useState } from "react";
import {
  addExpense,
  deleteExpense,
  suggestCategory,
  updateExpense,
  type Category,
  type ExpenseEntry,
  type PaymentMethod,
} from "../api/finance";
import { ApiError } from "../api/client";
import { isoDate } from "../lib/month";
import { METHOD_LABEL } from "../lib/labels";
import { MONEY_HINT, moneyText, parseMoney } from "../lib/money";
import { CategoryGlyph } from "./CategoryGlyph";
import { SparkIcon, TrashIcon } from "./Icons";

type WorthIt = "sim" | "nao" | "";

type Props = {
  categories: Category[];
  /** Com um gasto: modo edição (e o botão de excluir aparece). */
  expense?: ExpenseEntry;
  onSaved: () => Promise<void> | void;
};

function worthFrom(value: boolean | null | undefined): WorthIt {
  if (value === true) return "sim";
  if (value === false) return "nao";
  return "";
}

export function ExpenseForm({ categories, expense, onSaved }: Props) {
  const today = isoDate(new Date());
  const [amount, setAmount] = useState(expense ? moneyText(expense.amount) : "");
  const [method, setMethod] = useState<PaymentMethod>(expense?.paymentMethod ?? "PIX");
  const [description, setDescription] = useState(expense?.description ?? "");
  const [categoryId, setCategoryId] = useState<number | null>(expense?.category?.id ?? null);
  const [date, setDate] = useState(expense ? expense.dateCreation.slice(0, 10) : today);
  const [worthIt, setWorthIt] = useState<WorthIt>(worthFrom(expense?.worthIt));
  const [reason, setReason] = useState(expense?.reason ?? "");
  const [suggested, setSuggested] = useState(false);
  const [saving, setSaving] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [error, setError] = useState<string | null>(null);
  // A pessoa escolheu a categoria na mão: a sugestão não mexe mais nela.
  const pickedByHand = useRef(Boolean(expense?.category));

  useEffect(() => {
    const text = description.trim();
    if (pickedByHand.current || text.length < 2) return;
    // Espera a pessoa parar de digitar antes de perguntar à API.
    const timer = setTimeout(() => {
      suggestCategory(text)
        .then(({ category }) => {
          if (pickedByHand.current || !category) return;
          setCategoryId(category.id);
          setSuggested(true);
        })
        .catch(() => {
          // Sugestão é só conveniência: se falhar, a pessoa escolhe.
        });
    }, 400);
    return () => clearTimeout(timer);
  }, [description]);

  function pickCategory(id: number | null) {
    pickedByHand.current = true;
    setSuggested(false);
    setCategoryId(id);
  }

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
      amount: value,
      paymentMethod: method,
      description,
      worthIt: worthIt === "" ? null : worthIt === "sim",
      reason,
      categoryId,
      date: date || null,
    };
    try {
      if (expense) {
        await updateExpense(expense.id, input);
      } else {
        await addExpense(input);
        setAmount("");
        setDescription("");
        setWorthIt("");
        setReason("");
        setCategoryId(null);
        setDate(today);
        setSuggested(false);
        pickedByHand.current = false;
      }
      await onSaved();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao salvar o gasto.");
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete() {
    if (!expense) return;
    setSaving(true);
    setError(null);
    try {
      await deleteExpense(expense.id);
      await onSaved();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao excluir o gasto.");
    } finally {
      setSaving(false);
    }
  }

  const worthOptions: [WorthIt, string][] = [["sim", "Sim"], ["nao", "Não"], ["", "Não sei"]];
  const prefix = expense ? `edit-${expense.id}` : "new";

  return (
    <form onSubmit={handleSubmit}>
      <div className="form-row">
        <div className="field">
          <label htmlFor={`${prefix}-amount`}>Valor</label>
          <div className="money-input money-input-lg">
            <span>R$</span>
            <input id={`${prefix}-amount`} type="text" inputMode="decimal" autoComplete="off" placeholder="0,00" value={amount} onChange={(e) => setAmount(e.target.value)} required />
          </div>
        </div>
        <div className="field">
          <label htmlFor={`${prefix}-date`}>Dia</label>
          <input id={`${prefix}-date`} type="date" max={today} value={date} onChange={(e) => setDate(e.target.value)} required />
        </div>
      </div>

      <div className="field">
        <label htmlFor={`${prefix}-description`}>Descrição</label>
        <input id={`${prefix}-description`} value={description} maxLength={200} onChange={(e) => setDescription(e.target.value)} placeholder="Ex.: almoço, uber, aluguel..." />
      </div>

      <fieldset className="field">
        <legend>
          Categoria
          {suggested && (
            <span className="pill accent legend-pill"><SparkIcon size={12} /> sugerida</span>
          )}
        </legend>
        <div className="chip-group">
          {categories.map((c) => (
            <label key={c.id} className={`chip chip-category ${categoryId === c.id ? "selected" : ""}`}>
              <input type="radio" name={`${prefix}-category`} checked={categoryId === c.id} onChange={() => pickCategory(c.id)} />
              <CategoryGlyph category={c} size={22} />
              {c.name}
            </label>
          ))}
          <label className={`chip ${categoryId === null ? "selected" : ""}`}>
            <input type="radio" name={`${prefix}-category`} checked={categoryId === null} onChange={() => pickCategory(null)} />
            Sem categoria
          </label>
        </div>
      </fieldset>

      <fieldset className="field">
        <legend>Forma de pagamento</legend>
        <div className="chip-group">
          {(Object.keys(METHOD_LABEL) as PaymentMethod[]).map((m) => (
            <label key={m} className={`chip ${method === m ? "selected" : ""}`}>
              <input type="radio" name={`${prefix}-method`} value={m} checked={method === m} onChange={() => setMethod(m)} />
              {METHOD_LABEL[m]}
            </label>
          ))}
        </div>
      </fieldset>

      <fieldset className="field">
        <legend>Valeu a pena?</legend>
        <div className="segmented">
          {worthOptions.map(([value, label]) => (
            <label key={label} className={worthIt === value ? `selected ${value === "nao" ? "neg" : ""}` : ""}>
              <input type="radio" name={`${prefix}-worthIt`} value={value} checked={worthIt === value} onChange={() => setWorthIt(value)} />
              {label}
            </label>
          ))}
        </div>
      </fieldset>

      <div className="field">
        <label htmlFor={`${prefix}-reason`}>Por quê?</label>
        <input id={`${prefix}-reason`} value={reason} maxLength={300} onChange={(e) => setReason(e.target.value)} placeholder="Opcional" />
      </div>

      {error && <p className="error-text" role="alert">{error}</p>}
      <button type="submit" className="btn-block" disabled={saving}>
        {saving ? "Salvando..." : expense ? "Salvar alterações" : "Lançar gasto"}
      </button>

      {expense && (
        <div className="danger-zone">
          {confirmDelete ? (
            <>
              <span>Excluir este gasto de vez?</span>
              <button type="button" className="danger" onClick={handleDelete} disabled={saving}>Excluir</button>
              <button type="button" className="ghost" onClick={() => setConfirmDelete(false)}>Cancelar</button>
            </>
          ) : (
            <button type="button" className="ghost danger-text" onClick={() => setConfirmDelete(true)}>
              <TrashIcon size={16} /> Excluir gasto
            </button>
          )}
        </div>
      )}
    </form>
  );
}
