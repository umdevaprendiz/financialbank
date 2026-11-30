import { useState } from "react";
import { updateIncome } from "../api/finance";
import { ApiError } from "../api/client";
import { MONEY_HINT, moneyText, parseMoney } from "../lib/money";

type Props = { initial?: number; submitLabel: string; onSaved: () => Promise<void> | void };

export function IncomeForm({ initial, submitLabel, onSaved }: Props) {
  const [value, setValue] = useState(initial ? moneyText(initial) : "");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    const n = parseMoney(value);
    if (n === null) {
      setError(MONEY_HINT);
      return;
    }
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
          <input id="income" type="text" inputMode="decimal" autoComplete="off" placeholder="0,00" value={value} onChange={(e) => setValue(e.target.value)} required />
        </div>
      </div>
      {error && <p className="error-text" role="alert">{error}</p>}
      <button type="submit" className="btn-block" disabled={saving}>{saving ? "Salvando..." : submitLabel}</button>
    </form>
  );
}
