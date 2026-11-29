import type { SpendingByCategory } from "../api/finance";
import { currency } from "../lib/format";
import { CategoryGlyph } from "./CategoryGlyph";
import { UNCATEGORIZED_COLOR } from "../lib/categories";

type Props = { items: SpendingByCategory[]; total: number; limit?: number };

/**
 * Barras horizontais em ordem de valor. Cada linha leva ícone, nome e valor escritos,
 * então a cor da barra só reforça a identidade (nunca é o único jeito de saber quem é quem).
 */
export function CategoryBreakdown({ items, total, limit }: Props) {
  if (items.length === 0) return <p className="empty-state">Nenhum gasto no período.</p>;
  const shown = limit ? items.slice(0, limit) : items;
  const max = Math.max(...items.map((i) => Number(i.total)), 1);

  return (
    <ul className="breakdown-list">
      {shown.map((item) => {
        const value = Number(item.total);
        const share = total > 0 ? (value / total) * 100 : 0;
        const category = item.categoryId === null || !item.icon || !item.color
          ? null
          : { icon: item.icon, color: item.color };
        return (
          <li key={item.categoryId ?? "none"}>
            <CategoryGlyph category={category} size={32} />
            <div className="breakdown-body">
              <div className="breakdown-top">
                <span className="breakdown-name">
                  {item.name ?? "Sem categoria"} <span className="meta">{item.count}x</span>
                </span>
                <span className="breakdown-value">
                  {currency(value)} <span className="meta">{share.toFixed(0)}%</span>
                </span>
              </div>
              <div className="method-track">
                <span style={{ width: `${(value / max) * 100}%`, background: item.color ?? UNCATEGORIZED_COLOR }} />
              </div>
            </div>
          </li>
        );
      })}
    </ul>
  );
}
