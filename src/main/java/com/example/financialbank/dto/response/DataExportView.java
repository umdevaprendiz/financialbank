package com.example.financialbank.dto.response;

import com.example.financialbank.enums.AvatarColor;
import com.example.financialbank.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Cópia de tudo o que o FinancialBank guarda sobre a pessoa (LGPD, direito de acesso e
// portabilidade), num JSON legível. Fica de fora só o que não é dado dela: hash da senha,
// papel interno e sessões. Toda tabela nova com dado do usuário entra aqui também.
public record DataExportView(
    LocalDateTime exportedAt,
    Profile profile,
    BigDecimal averageIncome,
    List<CategoryView> categories,
    List<Expense> expenses,
    List<Budget> budgets,
    List<Recurring> recurring,
    List<MonthSummaryRecordView> monthSummaries,
    List<Notification> notifications
) {

    public record Profile(String nome, String email, LocalDate dataNascimento,
                          LocalDateTime atualizadoEm, LocalDateTime termosAceitosEm, AvatarColor avatar) {}

    public record Budget(String category, BigDecimal monthlyLimit) {}

    public record Recurring(String description, BigDecimal amount, PaymentMethod paymentMethod, String category,
                            int dayOfMonth, int remindDaysBefore, boolean active) {}

    public record Notification(LocalDateTime createdAt, String type, String title, String body, boolean read) {}

    public record Expense(Long id, LocalDateTime date, BigDecimal amount, PaymentMethod paymentMethod,
                          String category, String description, Boolean worthIt, String reason) {}
}
