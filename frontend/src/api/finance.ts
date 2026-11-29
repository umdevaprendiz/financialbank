import { del, get, post, put } from "./client";

export type PaymentMethod = "DINHEIRO" | "PIX" | "CARTAO" | "BOLETO" | "TRANSFERENCIA";

export type CategoryIcon =
  | "FOOD" | "TRANSPORT" | "HOME" | "FUN" | "HEALTH" | "SUBSCRIPTION"
  | "EDUCATION" | "SHOPPING" | "PET" | "GIFT" | "TRAVEL" | "OTHER";

export type Category = { id: number; name: string; color: string; icon: CategoryIcon };

export type ExpenseEntry = {
  id: number;
  amount: number;
  paymentMethod: PaymentMethod;
  description: string | null;
  worthIt: boolean | null;
  reason: string | null;
  dateCreation: string;
  category: Category | null;
};

export type Page<T> = {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
  hasNext: boolean;
};

export type SpendingByMethod = { method: PaymentMethod; total: number; count: number };
export type SpendingByCategory = {
  categoryId: number | null;
  name: string | null;
  color: string | null;
  icon: CategoryIcon | null;
  total: number;
  count: number;
};
export type DailyTotal = { date: string; total: number };

export type MonthSummary = {
  month: string;
  currentMonth: boolean;
  averageIncome: number;
  totalSpent: number;
  remaining: number;
  percentOfIncomeSpent: number;
  count: number;
  notWorthItTotal: number;
  notWorthItCount: number;
  previousMonthTotal: number;
  percentChangeVsPreviousMonth: number;
  dailyAverage: number;
  projectedTotal: number | null;
  daysLeft: number;
  byMethod: SpendingByMethod[];
  byCategory: SpendingByCategory[];
  daily: DailyTotal[];
};

export type ExpenseInput = {
  amount: number;
  paymentMethod: PaymentMethod;
  description: string;
  worthIt: boolean | null;
  reason: string;
  categoryId: number | null;
  /** AAAA-MM-DD; vazio = hoje. */
  date: string | null;
};

export type ExpenseFilters = {
  month?: string;
  /** id da categoria, ou "none" para os gastos sem categoria. */
  category?: string;
  method?: PaymentMethod | "";
  worthIt?: "true" | "false" | "";
  q?: string;
};

function query(params: Record<string, string | number | undefined | null>) {
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== "") search.set(key, String(value));
  }
  const text = search.toString();
  return text ? `?${text}` : "";
}

export const getIncome = () => get<{ averageIncome: number }>("/api/finance/income");
export const updateIncome = (averageIncome: number) =>
  put<{ averageIncome: number }>("/api/finance/income", { averageIncome });

export const addExpense = (expense: ExpenseInput) => post<ExpenseEntry>("/api/finance/expenses", expense);
export const updateExpense = (id: number, expense: ExpenseInput) =>
  put<ExpenseEntry>(`/api/finance/expenses/${id}`, expense);
export const deleteExpense = (id: number) => del<void>(`/api/finance/expenses/${id}`);

export const getExpenses = (filters: ExpenseFilters = {}, page = 0, size = 20) =>
  get<Page<ExpenseEntry>>(`/api/finance/expenses${query({ ...filters, page, size })}`);

export const getSummary = (month?: string) => get<MonthSummary>(`/api/finance/summary${query({ month })}`);

export const getCategories = () => get<Category[]>("/api/finance/categories");
export const createCategory = (category: Omit<Category, "id">) => post<Category>("/api/finance/categories", category);
export const updateCategory = (id: number, category: Omit<Category, "id">) =>
  put<Category>(`/api/finance/categories/${id}`, category);
export const deleteCategory = (id: number, moveTo?: number) =>
  del<void>(`/api/finance/categories/${id}${query({ moveTo })}`);
export const suggestCategory = (description: string) =>
  get<{ category: Category | null }>(`/api/finance/categories/suggestion${query({ description })}`);

export type Spending = {
  from: string;
  to: string;
  days: number;
  total: number;
  count: number;
  dailyAverage: number;
  previousFrom: string;
  previousTo: string;
  previousTotal: number;
  percentChange: number;
  byCategory: SpendingByCategory[];
  byMethod: SpendingByMethod[];
  topExpenses: ExpenseEntry[];
  daily: DailyTotal[];
};

export type MonthTotal = { month: string; total: number; count: number };

export const getSpending = (from: string, to: string) =>
  get<Spending>(`/api/finance/spending${query({ from, to })}`);
export const getEvolution = (months = 6, until?: string) =>
  get<MonthTotal[]>(`/api/finance/spending/evolution${query({ months, until })}`);

export type BudgetStatus = "OK" | "WARNING" | "EXCEEDED";
export type Budget = {
  category: Category;
  monthlyLimit: number;
  spent: number;
  remaining: number;
  percent: number;
  status: BudgetStatus;
};

export const getBudgets = (month?: string) => get<Budget[]>(`/api/finance/budgets${query({ month })}`);
export const setBudget = (categoryId: number, monthlyLimit: number) =>
  put<Budget>(`/api/finance/budgets/${categoryId}`, { monthlyLimit });
export const removeBudget = (categoryId: number) => del<void>(`/api/finance/budgets/${categoryId}`);

export type Recurring = {
  id: number;
  description: string;
  amount: number;
  paymentMethod: PaymentMethod;
  category: Category | null;
  dayOfMonth: number;
  remindDaysBefore: number;
  active: boolean;
  postedThisMonth: boolean;
  nextDueDate: string | null;
};

export type RecurringInput = {
  description: string;
  amount: number;
  paymentMethod: PaymentMethod;
  categoryId: number | null;
  dayOfMonth: number;
  remindDaysBefore: number;
  active: boolean;
};

export const getRecurring = () => get<Recurring[]>("/api/finance/recurring");
export const createRecurring = (input: RecurringInput) => post<Recurring>("/api/finance/recurring", input);
export const updateRecurring = (id: number, input: RecurringInput) => put<Recurring>(`/api/finance/recurring/${id}`, input);
export const deleteRecurring = (id: number) => del<void>(`/api/finance/recurring/${id}`);

export type Insight = { kind: string; tone: "POSITIVE" | "NEGATIVE" | "NEUTRAL"; title: string; body: string };
export const getInsights = (month?: string) => get<Insight[]>(`/api/finance/insights${query({ month })}`);

export type ClosedMonth = {
  month: string;
  total: number;
  expenseCount: number;
  income: number;
  previousTotal: number;
  topCategory: string | null;
  topCategoryTotal: number | null;
  notWorthItTotal: number;
  closedAt: string;
};
export const getClosedMonths = () => get<ClosedMonth[]>("/api/finance/month-summaries");
