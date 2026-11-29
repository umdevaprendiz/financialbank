package com.example.financialbank.dto.response;

import java.math.BigDecimal;

// Orçamento de uma categoria num mês: limite, quanto já foi e a situação.
//   status: OK (< 80%), WARNING (80% a 99%), EXCEEDED (100% ou mais)
public record BudgetView(
    CategoryView category,
    BigDecimal monthlyLimit,
    BigDecimal spent,
    BigDecimal remaining,
    BigDecimal percent,
    String status
) {}
