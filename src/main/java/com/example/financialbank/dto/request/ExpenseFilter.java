package com.example.financialbank.dto.request;

import com.example.financialbank.enums.PaymentMethod;

import java.time.LocalDateTime;

// Filtros do histórico de gastos. Período [start, end); os outros campos nulos não filtram.
// uncategorized = true traz só os gastos sem categoria (aí categoryId é ignorado).
public record ExpenseFilter(
    LocalDateTime start,
    LocalDateTime end,
    Long categoryId,
    boolean uncategorized,
    PaymentMethod method,
    Boolean worthIt,
    String query
) {}
