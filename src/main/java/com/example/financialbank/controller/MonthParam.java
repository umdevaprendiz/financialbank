package com.example.financialbank.controller;

import com.example.financialbank.exception.BusinessException;

import java.time.Clock;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

// Converte "?month=2026-11" das rotas. Sem o parâmetro, vale o mês atual (no fuso do app).
final class MonthParam {

    private static final YearMonth OLDEST = YearMonth.of(2000, 1);

    private MonthParam() {
    }

    static YearMonth parse(String value, Clock clock) {
        YearMonth current = YearMonth.now(clock);
        if (value == null || value.isBlank()) return current;
        YearMonth month;
        try {
            month = YearMonth.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new BusinessException("Mês inválido. Use o formato AAAA-MM.");
        }
        if (month.isBefore(OLDEST) || month.isAfter(current.plusMonths(1))) {
            throw new BusinessException("Mês fora do intervalo permitido.");
        }
        return month;
    }
}
