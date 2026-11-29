package com.example.financialbank.dto.response;

import com.example.financialbank.model.MonthSummary;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// O resumo guardado no fechamento de um mês (month_summaries).
public record MonthSummaryRecordView(
    String month,
    BigDecimal total,
    int expenseCount,
    BigDecimal income,
    BigDecimal previousTotal,
    String topCategory,
    BigDecimal topCategoryTotal,
    BigDecimal notWorthItTotal,
    LocalDateTime closedAt
) {

    public static MonthSummaryRecordView of(MonthSummary s) {
        return new MonthSummaryRecordView(s.getMonth(), s.getTotal(), s.getExpenseCount(), s.getIncome(),
            s.getPreviousTotal(), s.getTopCategory(), s.getTopCategoryTotal(), s.getNotWorthItTotal(), s.getCreatedAt());
    }
}
