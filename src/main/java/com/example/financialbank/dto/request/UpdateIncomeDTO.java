package com.example.financialbank.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record UpdateIncomeDTO(
    @NotNull @PositiveOrZero
    @Digits(integer = 12, fraction = 2, message = "Use um valor com no máximo 2 casas decimais.")
    BigDecimal averageIncome
) {}
