package com.example.financialbank.controller;

import com.example.financialbank.dto.request.SetBudgetDTO;
import com.example.financialbank.dto.response.BudgetView;
import com.example.financialbank.model.User;
import com.example.financialbank.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.util.List;

// Orçamento mensal por categoria. A chave é a categoria: cada uma tem no máximo um.
@RestController
@RequestMapping("/api/finance/budgets")
public class BudgetController {

    private final BudgetService budgetService;
    private final Clock clock;

    public BudgetController(BudgetService budgetService, Clock clock) {
        this.budgetService = budgetService;
        this.clock = clock;
    }

    @GetMapping
    public List<BudgetView> list(@AuthenticationPrincipal User user, @RequestParam(required = false) String month) {
        return budgetService.list(user, MonthParam.parse(month, clock));
    }

    @PutMapping("/{categoryId}")
    public BudgetView set(@AuthenticationPrincipal User user, @PathVariable Long categoryId,
                          @Valid @RequestBody SetBudgetDTO dto) {
        return budgetService.set(user, categoryId, dto);
    }

    @DeleteMapping("/{categoryId}")
    public ResponseEntity<Void> remove(@AuthenticationPrincipal User user, @PathVariable Long categoryId) {
        budgetService.remove(user, categoryId);
        return ResponseEntity.noContent().build();
    }
}
