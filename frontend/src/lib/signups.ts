// Contas de cadastro por dia e por mês, para o painel de administração.
// A API manda a data no fuso do app ("2026-11-28T14:03:00"), então basta ler o texto:
// converter para Date poderia mudar o dia no fuso de quem está olhando.

const monthKey = (year: number, month: number) => `${year}-${String(month + 1).padStart(2, "0")}`;

export type MonthSignups = {
  /** Cadastros em cada dia do mês (o índice 0 é o dia 1). */
  daily: number[];
  total: number;
  previousTotal: number;
  monthName: string;
  previousMonthName: string;
  /** Dia de hoje dentro do mês. */
  today: number;
};

const monthName = (date: Date) => date.toLocaleDateString("pt-BR", { month: "long" });

export function monthSignups(createdAt: (string | null)[], now = new Date()): MonthSignups {
  const year = now.getFullYear();
  const month = now.getMonth();
  const previous = new Date(year, month - 1, 1);
  const current = monthKey(year, month);
  const before = monthKey(previous.getFullYear(), previous.getMonth());

  const daily = new Array<number>(new Date(year, month + 1, 0).getDate()).fill(0);
  let previousTotal = 0;
  for (const value of createdAt) {
    if (!value) continue;
    if (value.startsWith(current)) daily[Number(value.slice(8, 10)) - 1] += 1;
    else if (value.startsWith(before)) previousTotal += 1;
  }

  return {
    daily,
    total: daily.reduce((a, b) => a + b, 0),
    previousTotal,
    monthName: monthName(now),
    previousMonthName: monthName(previous),
    today: now.getDate(),
  };
}

/** Topo do eixo: sempre quatro faixas de tamanho inteiro. */
export const axisTop = (max: number) => Math.max(1, Math.ceil(max / 4)) * 4;

export function comparison(total: number, previousTotal: number, previousMonthName: string) {
  if (previousTotal === 0) return `nenhuma em ${previousMonthName}`;
  const percent = Math.round(((total - previousTotal) / previousTotal) * 100);
  if (percent === 0) return `igual a ${previousMonthName}`;
  return `${percent > 0 ? "+" : "−"}${Math.abs(percent)}% sobre ${previousMonthName}`;
}
