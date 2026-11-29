package com.example.financialbank.dto.request;

import com.example.financialbank.enums.PaymentMethod;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SaveRecurringDTO(
    @NotBlank @Size(max = 200) String description,
    @NotNull @Positive
    @Digits(integer = 12, fraction = 2, message = "Use um valor com no máximo 2 casas decimais.")
    BigDecimal amount,
    @NotNull PaymentMethod paymentMethod,
    Long categoryId,
    @NotNull @Min(1) @Max(31) Integer dayOfMonth,
    // Quantos dias antes avisar (0 = não avisar).
    @NotNull @Min(0) @Max(15) Integer remindDaysBefore,
    @NotNull Boolean active
) {}
