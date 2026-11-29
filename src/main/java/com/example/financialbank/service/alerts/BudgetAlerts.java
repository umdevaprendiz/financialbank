package com.example.financialbank.service.alerts;

import com.example.financialbank.model.Budget;
import com.example.financialbank.repository.BudgetRepository;
import com.example.financialbank.repository.ExpenseEntryRepository;
import com.example.financialbank.service.BudgetService;
import com.example.financialbank.service.NotificationService;
import com.example.financialbank.util.Money;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Objects;

// Aviso de orçamento por categoria: ao chegar a 80% e ao estourar, uma vez por mês cada.
@Component
public class BudgetAlerts {

    private final BudgetRepository budgets;
    private final ExpenseEntryRepository expenses;
    private final NotificationService notifications;

    public BudgetAlerts(BudgetRepository budgets, ExpenseEntryRepository expenses, NotificationService notifications) {
        this.budgets = budgets;
        this.expenses = expenses;
        this.notifications = notifications;
    }

    public void check(Long userId, Long categoryId, YearMonth month) {
        Budget budget = budgets.findByUserIdAndCategoryId(userId, categoryId).orElse(null);
        if (budget == null) return;
        BigDecimal spent = expenses.sumByCategory(userId, month.atDay(1).atStartOfDay(),
                month.plusMonths(1).atDay(1).atStartOfDay()).stream()
            .filter(s -> Objects.equals(s.categoryId(), categoryId))
            .map(s -> s.total()).findFirst().orElse(BigDecimal.ZERO);
        BigDecimal limit = budget.getMonthlyLimit();
        BigDecimal percent = Money.percent(spent, limit);
        String name = budget.getCategory().getName();

        if (percent.compareTo(BudgetService.LIMIT_PERCENT) >= 0) {
            notifications.notify(userId, NotificationService.BUDGET_ALERT,
                "Orçamento de " + name + " estourado",
                "Em " + Money.monthName(month) + " já foram " + Money.brl(spent) + " em " + name
                    + ", acima do limite de " + Money.brl(limit) + ".",
                "/categorias", "budget-100:" + categoryId + ":" + month);
        } else if (percent.compareTo(BudgetService.WARNING_PERCENT) >= 0) {
            notifications.notify(userId, NotificationService.BUDGET_ALERT,
                name + " chegou a " + Money.whole(percent) + "% do orçamento",
                "Restam " + Money.brl(limit.subtract(spent)) + " do limite de " + Money.brl(limit)
                    + " para " + Money.monthName(month) + ".",
                "/categorias", "budget-80:" + categoryId + ":" + month);
        }
    }
}
