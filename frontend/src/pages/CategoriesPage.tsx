import { useCallback, useEffect, useRef, useState } from "react";
import {
  createCategory,
  deleteCategory,
  getBudgets,
  getCategories,
  removeBudget,
  setBudget,
  updateCategory,
  type Budget,
  type Category,
  type CategoryIcon,
} from "../api/finance";
import { ApiError } from "../api/client";
import { MONEY_HINT, moneyText, parseMoney } from "../lib/money";
import { CategoryGlyph } from "../components/CategoryGlyph";
import { CATEGORY_COLORS, CATEGORY_ICONS } from "../lib/categories";
import { Dialog } from "../components/Dialog";
import { CheckIcon, PencilIcon, PlusIcon, TargetIcon, TrashIcon } from "../components/Icons";
import { currency } from "../lib/format";
import { monthKey, monthName } from "../lib/month";

export function CategoriesPage() {
  const [categories, setCategories] = useState<Category[] | null>(null);
  const [budgets, setBudgets] = useState<Map<number, Budget>>(new Map());
  const [error, setError] = useState<string | null>(null);
  const [editing, setEditing] = useState<Category | null>(null);
  const [removing, setRemoving] = useState<Category | null>(null);
  const [budgeting, setBudgeting] = useState<Category | null>(null);
  const formDialog = useRef<HTMLDialogElement>(null);
  const deleteDialog = useRef<HTMLDialogElement>(null);
  const budgetDialog = useRef<HTMLDialogElement>(null);

  const load = useCallback(async () => {
    try {
      const [categoryList, budgetList] = await Promise.all([getCategories(), getBudgets()]);
      setCategories(categoryList);
      setBudgets(new Map(budgetList.map((b) => [b.category.id, b])));
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao carregar as categorias.");
    }
  }, []);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- carregar as categorias ao montar a página
    load();
  }, [load]);

  function openForm(category: Category | null) {
    setEditing(category);
    requestAnimationFrame(() => formDialog.current?.showModal());
  }

  function openBudget(category: Category) {
    setBudgeting(category);
    requestAnimationFrame(() => budgetDialog.current?.showModal());
  }

  function openDelete(category: Category) {
    setRemoving(category);
    requestAnimationFrame(() => deleteDialog.current?.showModal());
  }

  async function afterChange(dialog: React.RefObject<HTMLDialogElement | null>) {
    dialog.current?.close();
    await load();
  }

  if (error) return <p className="error-text" role="alert">{error}</p>;
  if (!categories) {
    return (
      <div className="page-loading">
        <span className="spinner" aria-label="Carregando" />
      </div>
    );
  }

  return (
    <div className="page-narrow">
      <div className="page-head">
        <div>
          <h1>Categorias e orçamentos</h1>
          <p className="page-sub">
            Organize seus gastos do seu jeito e defina quanto quer gastar por mês em cada categoria.
            Você recebe um aviso ao chegar a 80% e ao passar do limite.
          </p>
        </div>
        <button type="button" onClick={() => openForm(null)}>
          <PlusIcon size={18} /> Nova categoria
        </button>
      </div>

      <section className="panel">
        {categories.length === 0 ? (
          <p className="empty-state">Nenhuma categoria. Crie a primeira.</p>
        ) : (
          <ul className="row-list">
            {categories.map((c) => {
              const budget = budgets.get(c.id);
              return (
              <li key={c.id} className="row-item">
                <CategoryGlyph category={c} />
                <div className="row-main">
                  <span className="row-title">{c.name}</span>
                  {budget ? <BudgetMeter budget={budget} /> : <span className="meta">Sem orçamento</span>}
                </div>
                <button type="button" className="icon-btn" aria-label={`Orçamento de ${c.name}`} title="Orçamento mensal" onClick={() => openBudget(c)}>
                  <TargetIcon size={18} />
                </button>
                <button type="button" className="icon-btn" aria-label={`Editar ${c.name}`} onClick={() => openForm(c)}>
                  <PencilIcon size={18} />
                </button>
                <button type="button" className="icon-btn" aria-label={`Apagar ${c.name}`} onClick={() => openDelete(c)}>
                  <TrashIcon size={18} />
                </button>
              </li>
              );
            })}
          </ul>
        )}
      </section>

      <Dialog dialogRef={formDialog} title={editing ? "Editar categoria" : "Nova categoria"} onClose={() => setEditing(null)}>
        <CategoryForm key={editing?.id ?? "new"} category={editing} onSaved={() => afterChange(formDialog)} />
      </Dialog>
      <Dialog dialogRef={budgetDialog} title="Orçamento mensal" onClose={() => setBudgeting(null)}>
        {budgeting && (
          <BudgetForm
            key={budgeting.id}
            category={budgeting}
            budget={budgets.get(budgeting.id) ?? null}
            onSaved={() => afterChange(budgetDialog)}
          />
        )}
      </Dialog>
      <Dialog dialogRef={deleteDialog} title="Apagar categoria" onClose={() => setRemoving(null)}>
        {removing && (
          <DeleteCategoryForm
            key={removing.id}
            category={removing}
            others={categories.filter((c) => c.id !== removing.id)}
            onDone={() => afterChange(deleteDialog)}
          />
        )}
      </Dialog>
    </div>
  );
}

function CategoryForm({ category, onSaved }: { category: Category | null; onSaved: () => Promise<void> }) {
  const [name, setName] = useState(category?.name ?? "");
  const [color, setColor] = useState(category?.color ?? CATEGORY_COLORS[0].hex);
  const [icon, setIcon] = useState<CategoryIcon>(category?.icon ?? "OTHER");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const prefix = category ? `cat-${category.id}` : "cat-new";

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      const body = { name, color, icon };
      if (category) await updateCategory(category.id, body);
      else await createCategory(body);
      await onSaved();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao salvar a categoria.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit}>
      <div className="category-preview">
        <CategoryGlyph category={{ color, icon }} size={48} />
        <span>{name.trim() || "Nome da categoria"}</span>
      </div>

      <div className="field">
        <label htmlFor={`${prefix}-name`}>Nome</label>
        <input id={`${prefix}-name`} value={name} maxLength={40} onChange={(e) => setName(e.target.value)} required autoFocus />
      </div>

      <fieldset className="field">
        <legend>Cor</legend>
        <div className="swatch-group">
          {CATEGORY_COLORS.map((c) => (
            <label key={c.hex} className={`swatch ${color.toUpperCase() === c.hex ? "selected" : ""}`} style={{ background: c.hex }} title={c.label}>
              <input type="radio" name={`${prefix}-color`} checked={color.toUpperCase() === c.hex} onChange={() => setColor(c.hex)} />
              <span className="sr-only">{c.label}</span>
              {color.toUpperCase() === c.hex && <CheckIcon size={16} />}
            </label>
          ))}
        </div>
      </fieldset>

      <fieldset className="field">
        <legend>Ícone</legend>
        <div className="icon-grid">
          {(Object.keys(CATEGORY_ICONS) as CategoryIcon[]).map((key) => {
            const { label, Icon } = CATEGORY_ICONS[key];
            return (
              <label key={key} className={`icon-choice ${icon === key ? "selected" : ""}`} title={label}>
                <input type="radio" name={`${prefix}-icon`} checked={icon === key} onChange={() => setIcon(key)} />
                <Icon size={20} />
                <span className="sr-only">{label}</span>
              </label>
            );
          })}
        </div>
      </fieldset>

      {error && <p className="error-text" role="alert">{error}</p>}
      <button type="submit" className="btn-block" disabled={saving}>{saving ? "Salvando..." : "Salvar"}</button>
    </form>
  );
}

function DeleteCategoryForm({ category, others, onDone }: { category: Category; others: Category[]; onDone: () => Promise<void> }) {
  const [moveTo, setMoveTo] = useState("");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await deleteCategory(category.id, moveTo ? Number(moveTo) : undefined);
      await onDone();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao apagar a categoria.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit}>
      <p className="dialog-text">
        Os gastos de <strong>{category.name}</strong> não são apagados. Para onde eles vão?
      </p>
      <div className="field">
        <label htmlFor={`move-${category.id}`}>Mover os gastos para</label>
        <select id={`move-${category.id}`} value={moveTo} onChange={(e) => setMoveTo(e.target.value)}>
          <option value="">Deixar sem categoria</option>
          {others.map((c) => <option key={c.id} value={String(c.id)}>{c.name}</option>)}
        </select>
      </div>
      {error && <p className="error-text" role="alert">{error}</p>}
      <button type="submit" className="btn-block danger" disabled={saving}>
        <TrashIcon size={16} /> {saving ? "Apagando..." : `Apagar ${category.name}`}
      </button>
    </form>
  );
}

function BudgetMeter({ budget }: { budget: Budget }) {
  const percent = Number(budget.percent);
  const status = budget.status;
  return (
    <div className="budget-meter">
      <div className={`budget-track budget-${status}`} role="meter" aria-valuemin={0} aria-valuemax={100}
           aria-valuenow={Math.min(percent, 100)} aria-label={`${percent.toFixed(0)}% do orçamento usado`}>
        <span style={{ width: `${Math.min(percent, 100)}%` }} />
      </div>
      <span className="meta">
        {currency(Number(budget.spent))} de {currency(Number(budget.monthlyLimit))}
        {status === "EXCEEDED" && <span className="pill negative">estourou</span>}
        {status === "WARNING" && <span className="pill warning">{Math.floor(percent)}%</span>}
      </span>
    </div>
  );
}

function BudgetForm({ category, budget, onSaved }: { category: Category; budget: Budget | null; onSaved: () => Promise<void> }) {
  const [value, setValue] = useState(budget ? moneyText(budget.monthlyLimit) : "");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    const n = parseMoney(value);
    if (n === null || n <= 0) {
      setError(MONEY_HINT);
      return;
    }
    setSaving(true);
    setError(null);
    try {
      await setBudget(category.id, n);
      await onSaved();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao salvar o orçamento.");
    } finally {
      setSaving(false);
    }
  }

  async function handleRemove() {
    setSaving(true);
    setError(null);
    try {
      await removeBudget(category.id);
      await onSaved();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao remover o orçamento.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit}>
      <div className="category-preview">
        <CategoryGlyph category={category} size={48} />
        <span>{category.name}</span>
      </div>
      {budget && (
        <p className="dialog-text">
          Em {monthName(monthKey(), false).toLowerCase()}: {currency(Number(budget.spent))} gastos de {currency(Number(budget.monthlyLimit))}.
        </p>
      )}
      <div className="field">
        <label htmlFor={`budget-${category.id}`}>Limite por mês</label>
        <div className="money-input money-input-lg">
          <span>R$</span>
          <input id={`budget-${category.id}`} type="text" inputMode="decimal" autoComplete="off" placeholder="0,00" value={value} onChange={(e) => setValue(e.target.value)} required autoFocus />
        </div>
        <p className="hint-text">Aviso ao chegar a 80% do limite e ao passar dele, uma vez por mês cada.</p>
      </div>
      {error && <p className="error-text" role="alert">{error}</p>}
      <button type="submit" className="btn-block" disabled={saving}>{saving ? "Salvando..." : "Salvar orçamento"}</button>
      {budget && (
        <div className="danger-zone">
          <button type="button" className="ghost danger-text" onClick={handleRemove} disabled={saving}>
            <TrashIcon size={16} /> Remover orçamento
          </button>
        </div>
      )}
    </form>
  );
}
