package com.example.financialbank.dto.response;

import com.example.financialbank.enums.PaymentMethod;
import com.example.financialbank.model.ExpenseEntry;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ExpenseView(
    Long id,
    BigDecimal amount,
    PaymentMethod paymentMethod,
    String description,
    Boolean worthIt,
    String reason,
    LocalDateTime dateCreation,
    CategoryView category
) {

    // Ler a categoria aqui dispara a consulta dela se não veio junto: chame dentro da
    // transação do service (as listagens já buscam a categoria no mesmo SELECT).
    public static ExpenseView of(ExpenseEntry e) {
        return new ExpenseView(e.getId(), e.getAmount(), e.getPaymentMethod(), e.getDescription(),
            e.getWorthIt(), e.getReason(), e.getDateCreation(), CategoryView.of(e.getCategory()));
    }
}
