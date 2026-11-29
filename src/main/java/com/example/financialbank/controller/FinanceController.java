package com.example.financialbank.controller;

import com.example.financialbank.dto.request.ExpenseFilter;
import com.example.financialbank.dto.request.SaveExpenseDTO;
import com.example.financialbank.dto.request.UpdateIncomeDTO;
import com.example.financialbank.dto.response.ExpenseView;
import com.example.financialbank.dto.response.MonthSummaryView;
import com.example.financialbank.dto.response.PageView;
import com.example.financialbank.enums.PaymentMethod;
import com.example.financialbank.exception.BusinessException;
import com.example.financialbank.model.User;
import com.example.financialbank.service.ExpenseService;
import com.example.financialbank.service.IncomeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.util.Map;

@RestController
@RequestMapping("/api/finance")
public class FinanceController {

    private final IncomeService incomeService;
    private final ExpenseService expenseService;
    private final Clock clock;

    public FinanceController(IncomeService incomeService, ExpenseService expenseService, Clock clock) {
        this.incomeService = incomeService;
        this.expenseService = expenseService;
        this.clock = clock;
    }

    @GetMapping("/income")
    public Map<String, BigDecimal> getIncome(@AuthenticationPrincipal User user) {
        return Map.of("averageIncome", incomeService.getIncome(user));
    }

    @PutMapping("/income")
    public Map<String, BigDecimal> updateIncome(@AuthenticationPrincipal User user, @Valid @RequestBody UpdateIncomeDTO dto) {
        return Map.of("averageIncome", incomeService.updateIncome(user, dto));
    }

    @PostMapping("/expenses")
    public ExpenseView addExpense(@AuthenticationPrincipal User user, @Valid @RequestBody SaveExpenseDTO dto) {
        return expenseService.addExpense(user, dto);
    }

    @PutMapping("/expenses/{id}")
    public ExpenseView updateExpense(@AuthenticationPrincipal User user, @PathVariable Long id,
                                     @Valid @RequestBody SaveExpenseDTO dto) {
        return expenseService.updateExpense(user, id, dto);
    }

    @DeleteMapping("/expenses/{id}")
    public ResponseEntity<Void> deleteExpense(@AuthenticationPrincipal User user, @PathVariable Long id) {
        expenseService.deleteExpense(user, id);
        return ResponseEntity.noContent().build();
    }

    // Histórico paginado, do mais recente para o mais antigo.
    //   month=2026-11            só aquele mês (sem month: todos os meses)
    //   category=12 | none       uma categoria, ou só os gastos sem categoria
    //   method=PIX  worthIt=false  q=mercado (descrição ou motivo)
    @GetMapping("/expenses")
    public PageView<ExpenseView> getExpenses(@AuthenticationPrincipal User user,
                                             @RequestParam(required = false) String month,
                                             @RequestParam(required = false) String category,
                                             @RequestParam(required = false) PaymentMethod method,
                                             @RequestParam(required = false) Boolean worthIt,
                                             @RequestParam(required = false) String q,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        YearMonth ym = month == null || month.isBlank() ? null : MonthParam.parse(month, clock);
        boolean uncategorized = "none".equalsIgnoreCase(category);
        Long categoryId = category == null || category.isBlank() || uncategorized ? null : parseId(category);
        ExpenseFilter filter = new ExpenseFilter(
            ym == null ? null : ym.atDay(1).atStartOfDay(),
            ym == null ? null : ym.plusMonths(1).atDay(1).atStartOfDay(),
            categoryId, uncategorized, method, worthIt,
            q == null ? null : q.strip().substring(0, Math.min(q.strip().length(), 100)));
        return expenseService.getHistory(user, filter, page, size);
    }

    private static Long parseId(String value) {
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("Categoria inválida no filtro.");
        }
    }

    @GetMapping("/summary")
    public MonthSummaryView getSummary(@AuthenticationPrincipal User user,
                                       @RequestParam(required = false) String month) {
        return expenseService.getSummary(user, MonthParam.parse(month, clock));
    }
}
