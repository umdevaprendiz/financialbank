package com.example.financialbank.dto.response;

import com.example.financialbank.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;

// nextDueDate: o próximo dia em que o gasto será lançado (nulo se pausado).
// postedThisMonth: o lançamento deste mês já foi feito.
public record RecurringView(
    Long id,
    String description,
    BigDecimal amount,
    PaymentMethod paymentMethod,
    CategoryView category,
    int dayOfMonth,
    int remindDaysBefore,
    boolean active,
    boolean postedThisMonth,
    LocalDate nextDueDate
) {}
