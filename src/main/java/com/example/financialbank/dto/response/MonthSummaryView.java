package com.example.financialbank.dto.response;

import java.math.BigDecimal;
import java.util.List;

// Resumo de um mês. A renda é a média cadastrada hoje (não existe histórico de renda),
// então num mês antigo "restante" e "% da renda" usam a renda atual.
public record MonthSummaryView(
    String month,
    boolean currentMonth,
    BigDecimal averageIncome,
    BigDecimal totalSpent,
    BigDecimal remaining,
    BigDecimal percentOfIncomeSpent,
    long count,
    BigDecimal notWorthItTotal,
    long notWorthItCount,
    BigDecimal previousMonthTotal,
    BigDecimal percentChangeVsPreviousMonth,
    // Mês atual: média pelos dias que já passaram. Mês fechado: pelos dias do mês.
    BigDecimal dailyAverage,
    // Só no mês atual: no ritmo de hoje, quanto o mês vai fechar. Nulo nos outros.
    BigDecimal projectedTotal,
    // Só no mês atual: dias que faltam, contando hoje. Zero nos outros.
    int daysLeft,
    List<SpendingByMethodView> byMethod,
    List<SpendingByCategoryView> byCategory,
    // Um item por dia do mês (até hoje, no mês atual), inclusive os dias sem gasto.
    List<DailyTotalView> daily
) {}
