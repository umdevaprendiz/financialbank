package com.example.financialbank.service;

import com.example.financialbank.dto.request.SetBudgetDTO;
import com.example.financialbank.dto.response.BudgetView;
import com.example.financialbank.dto.response.CategoryView;
import com.example.financialbank.dto.response.SpendingByCategoryView;
import com.example.financialbank.events.EventPublisher;
import com.example.financialbank.events.EventType;
import com.example.financialbank.model.Budget;
import com.example.financialbank.model.Category;
import com.example.financialbank.model.User;
import com.example.financialbank.repository.BudgetRepository;
import com.example.financialbank.repository.ExpenseEntryRepository;
import com.example.financialbank.repository.UserRepository;
import com.example.financialbank.util.Money;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class BudgetService {

    public static final BigDecimal WARNING_PERCENT = new BigDecimal("80");
    public static final BigDecimal LIMIT_PERCENT = new BigDecimal("100");

    private final BudgetRepository budgets;
    private final ExpenseEntryRepository expenses;
    private final CategoryService categories;
    private final UserRepository users;
    private final EventPublisher events;
    private final Clock clock;

    public BudgetService(BudgetRepository budgets, ExpenseEntryRepository expenses, CategoryService categories,
                         UserRepository users, EventPublisher events, Clock clock) {
        this.budgets = budgets;
        this.expenses = expenses;
        this.categories = categories;
        this.users = users;
        this.events = events;
        this.clock = clock;
    }

    // Os orçamentos da pessoa com o quanto já foi gasto no mês, do mais apertado ao mais folgado.
    public List<BudgetView> list(User user, YearMonth month) {
        Map<Long, BigDecimal> spentByCategory = expenses.sumByCategory(user.getId(),
                month.atDay(1).atStartOfDay(), month.plusMonths(1).atDay(1).atStartOfDay()).stream()
            .filter(s -> s.categoryId() != null)
            .collect(Collectors.toMap(SpendingByCategoryView::categoryId, SpendingByCategoryView::total));
        return budgets.findByUserIdOrderByCategoryIdAsc(user.getId()).stream()
            .map(b -> view(b, spentByCategory.getOrDefault(b.getCategory().getId(), BigDecimal.ZERO)))
            .sorted((a, b) -> b.percent().compareTo(a.percent()))
            .toList();
    }

    @Transactional
    public BudgetView set(User user, Long categoryId, SetBudgetDTO dto) {
        Category category = categories.findOwned(user.getId(), categoryId);
        Budget budget = budgets.findByUserIdAndCategoryId(user.getId(), categoryId).orElseGet(() -> {
            Budget b = new Budget();
            b.setUser(users.getReferenceById(user.getId()));
            b.setCategory(category);
            return b;
        });
        boolean changed = budget.getMonthlyLimit() == null || budget.getMonthlyLimit().compareTo(dto.monthlyLimit()) != 0;
        budget.setMonthlyLimit(dto.monthlyLimit());
        budget.setUpdatedAt(LocalDateTime.now(clock));
        budgets.save(budget);
        if (changed) {
            // Um limite novo, menor que o já gasto, também merece aviso (consumidor de alertas).
            events.publish(EventType.BUDGET_CHANGED, user.getId(), Map.of("categoryId", categoryId));
        }
        YearMonth month = YearMonth.now(clock);
        return view(budget, expenses.sumByCategory(user.getId(), month.atDay(1).atStartOfDay(),
                month.plusMonths(1).atDay(1).atStartOfDay()).stream()
            .filter(s -> Objects.equals(s.categoryId(), categoryId))
            .map(SpendingByCategoryView::total).findFirst().orElse(BigDecimal.ZERO));
    }

    @Transactional
    public void remove(User user, Long categoryId) {
        categories.findOwned(user.getId(), categoryId);
        budgets.findByUserIdAndCategoryId(user.getId(), categoryId).ifPresent(budgets::delete);
    }

    static String status(BigDecimal percent) {
        if (percent.compareTo(LIMIT_PERCENT) >= 0) return "EXCEEDED";
        if (percent.compareTo(WARNING_PERCENT) >= 0) return "WARNING";
        return "OK";
    }

    private static BudgetView view(Budget b, BigDecimal spent) {
        BigDecimal percent = Money.percent(spent, b.getMonthlyLimit());
        return new BudgetView(CategoryView.of(b.getCategory()), b.getMonthlyLimit(), spent,
            b.getMonthlyLimit().subtract(spent), percent, status(percent));
    }
}
