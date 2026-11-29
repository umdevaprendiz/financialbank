package com.example.financialbank.dto.request;

import com.example.financialbank.enums.PaymentMethod;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

// Lançar e editar um gasto usam o mesmo corpo: a edição troca o gasto inteiro.
public record SaveExpenseDTO(
    // Centavos no máximo (a coluna guarda 2 casas) e um teto que nenhum gasto real atinge.
    @NotNull @Positive
    @Digits(integer = 12, fraction = 2, message = "Use um valor com no máximo 2 casas decimais.")
    BigDecimal amount,
    @NotNull PaymentMethod paymentMethod,
    @Size(max = 200) String description,
    Boolean worthIt,
    @Size(max = 300) String reason,
    // Opcional: sem categoria vale.
    Long categoryId,
    // Opcional: sem data, é hoje. Não aceita dia futuro (conferido no service, com o fuso do app).
    LocalDate date
) {}
