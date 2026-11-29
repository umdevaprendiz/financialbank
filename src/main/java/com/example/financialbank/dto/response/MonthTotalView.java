package com.example.financialbank.dto.response;

import java.math.BigDecimal;

// Total de um mês ("2026-11") na evolução mensal.
public record MonthTotalView(String month, BigDecimal total, long count) {}
