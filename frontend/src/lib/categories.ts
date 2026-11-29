import type { ComponentType } from "react";
import type { CategoryIcon } from "../api/finance";
import {
  EducationIcon, FoodIcon, FunIcon, GiftIcon, HealthIcon, HomeIcon, OtherIcon,
  PetIcon, ShoppingIcon, SubscriptionIcon, TransportIcon, TravelIcon,
} from "../components/Icons";

type IconComponent = ComponentType<{ size?: number }>;

export const CATEGORY_ICONS: Record<CategoryIcon, { label: string; Icon: IconComponent }> = {
  FOOD: { label: "Comida", Icon: FoodIcon },
  TRANSPORT: { label: "Transporte", Icon: TransportIcon },
  HOME: { label: "Casa", Icon: HomeIcon },
  FUN: { label: "Lazer", Icon: FunIcon },
  HEALTH: { label: "Saúde", Icon: HealthIcon },
  SUBSCRIPTION: { label: "Assinatura", Icon: SubscriptionIcon },
  EDUCATION: { label: "Estudo", Icon: EducationIcon },
  SHOPPING: { label: "Compras", Icon: ShoppingIcon },
  PET: { label: "Pet", Icon: PetIcon },
  GIFT: { label: "Presente", Icon: GiftIcon },
  TRAVEL: { label: "Viagem", Icon: TravelIcon },
  OTHER: { label: "Outros", Icon: OtherIcon },
};

/**
 * Cores oferecidas para categorias: a paleta categórica validada para o fundo escuro do app
 * (separação para daltonismo e contraste ≥ 3:1), na ordem dos slots, mais um cinza neutro
 * para grupos de "resto". As categorias padrão usam as mesmas (DefaultCategories, na API).
 */
export const CATEGORY_COLORS = [
  { hex: "#338CED", label: "Azul" },
  { hex: "#E76624", label: "Laranja" },
  { hex: "#00A888", label: "Verde-água" },
  { hex: "#D28E05", label: "Amarelo" },
  { hex: "#E24D8B", label: "Magenta" },
  { hex: "#0AAC23", label: "Verde" },
  { hex: "#9887EF", label: "Violeta" },
  { hex: "#EB6263", label: "Vermelho" },
  { hex: "#8A90A0", label: "Cinza" },
];

/** Cor dos gastos sem categoria: cinza mais apagado que o de "Outros". */
export const UNCATEGORIZED_COLOR = "#5B6170";
