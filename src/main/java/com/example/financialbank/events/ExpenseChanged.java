package com.example.financialbank.events;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Payload de expense.created / updated / deleted. "previous*" é como o gasto estava antes
// (edição e exclusão); "amount/categoryId/date" é como ficou (nulos na exclusão).
// Com os dois lados, um consumidor ajusta totais por diferença, sem reler o banco.
public record ExpenseChanged(
    Long expenseId,
    BigDecimal amount,
    Long categoryId,
    LocalDateTime date,
    BigDecimal previousAmount,
    Long previousCategoryId,
    LocalDateTime previousDate
) {}
