import type { Category } from "../api/finance";
import { CATEGORY_ICONS, UNCATEGORIZED_COLOR } from "../lib/categories";
import { OtherIcon } from "./Icons";

type Props = {
  category: Pick<Category, "icon" | "color"> | null;
  size?: number;
};

/** Quadradinho com o ícone da categoria na cor dela. Sem categoria: traço neutro. */
export function CategoryGlyph({ category, size = 40 }: Props) {
  const color = category?.color ?? UNCATEGORIZED_COLOR;
  const Icon = category ? CATEGORY_ICONS[category.icon]?.Icon ?? OtherIcon : OtherIcon;
  return (
    <span
      className="category-glyph"
      aria-hidden="true"
      style={{ width: size, height: size, color, background: `color-mix(in srgb, ${color} 16%, transparent)` }}
    >
      <Icon size={Math.round(size * 0.5)} />
    </span>
  );
}
