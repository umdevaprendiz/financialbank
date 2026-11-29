package com.example.financialbank.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Gastos de um período qualquer (semana, mês, intervalo escolhido), datas inclusivas.
// "previous" é o período de mesmo tamanho logo antes, para comparar.
public record SpendingView(
    LocalDate from,
    LocalDate to,
    int days,
    BigDecimal total,
    long count,
    BigDecimal dailyAverage,
    LocalDate previousFrom,
    LocalDate previousTo,
    BigDecimal previousTotal,
    BigDecimal percentChange,
    List<SpendingByCategoryView> byCategory,
    List<SpendingByMethodView> byMethod,
    List<ExpenseView> topExpenses,
    List<DailyTotalView> daily
) {}
