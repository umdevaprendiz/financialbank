package com.example.financialbank.events;

// Nomes dos eventos que circulam entre as partes da API (e pelo Kafka, quando ligado).
// Texto estável: é o que fica gravado no outbox e nas mensagens; não renomear.
public final class EventType {

    public static final String EXPENSE_CREATED = "expense.created";
    public static final String EXPENSE_UPDATED = "expense.updated";
    public static final String EXPENSE_DELETED = "expense.deleted";
    // Categoria apagada ou gastos movidos de uma para outra: muda o total por categoria
    // de vários gastos de uma vez, sem um evento por gasto.
    public static final String CATEGORIES_CHANGED = "categories.changed";
    public static final String INCOME_CHANGED = "income.changed";
    public static final String BUDGET_CHANGED = "budget.changed";
    public static final String MONTH_CLOSED = "month.closed";

    private EventType() {
    }

    public static boolean isExpense(String type) {
        return EXPENSE_CREATED.equals(type) || EXPENSE_UPDATED.equals(type) || EXPENSE_DELETED.equals(type);
    }
}
