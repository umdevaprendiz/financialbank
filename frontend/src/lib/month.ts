/** Mês no formato da API: "2026-11". */
export type MonthKey = string;

export function monthKey(date = new Date()): MonthKey {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}`;
}

export function addMonths(key: MonthKey, delta: number): MonthKey {
  const [year, month] = key.split("-").map(Number);
  return monthKey(new Date(year, month - 1 + delta, 1));
}

export function monthDate(key: MonthKey) {
  const [year, month] = key.split("-").map(Number);
  return new Date(year, month - 1, 1);
}

export function monthName(key: MonthKey, withYear = true) {
  const label = monthDate(key).toLocaleDateString("pt-BR", withYear ? { month: "long", year: "numeric" } : { month: "long" });
  return label.charAt(0).toUpperCase() + label.slice(1);
}

export function shortMonthName(key: MonthKey) {
  return monthDate(key).toLocaleDateString("pt-BR", { month: "short" }).replace(".", "");
}

/** "2026-11-05" → Date local (sem o deslocamento de fuso que new Date("2026-11-05") aplica). */
export function parseLocalDate(iso: string) {
  const [year, month, day] = iso.slice(0, 10).split("-").map(Number);
  return new Date(year, month - 1, day);
}

/** Date → "2026-11-05", no fuso local. */
export function isoDate(date: Date) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

export function addDays(date: Date, days: number) {
  const d = new Date(date);
  d.setDate(d.getDate() + days);
  return d;
}

/** Segunda-feira da semana de `date` (semana de segunda a domingo). */
export function startOfWeek(date: Date) {
  const d = new Date(date.getFullYear(), date.getMonth(), date.getDate());
  const offset = (d.getDay() + 6) % 7;
  return addDays(d, -offset);
}

export function dayMonth(date: Date) {
  return date.toLocaleDateString("pt-BR", { day: "numeric", month: "short" }).replace(".", "");
}
