package com.example.financialbank.service;

import org.junit.jupiter.api.Test;

import com.example.financialbank.dto.response.DailyTotalView;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExpenseServiceTest {

    @Test
    void percentualComDuasCasas() {
        assertThat(ExpenseService.percentOf(new BigDecimal("200"), new BigDecimal("5000")))
            .isEqualByComparingTo("4.00");
        assertThat(ExpenseService.percentOf(new BigDecimal("1"), new BigDecimal("3")))
            .isEqualByComparingTo("33.33");
    }

    @Test
    void variacaoNegativaQuandoGastouMenosQueNoMesAnterior() {
        // Este mês 150, mês anterior 200: -25%.
        assertThat(ExpenseService.percentOf(new BigDecimal("-50"), new BigDecimal("200")))
            .isEqualByComparingTo("-25.00");
    }

    @Test
    void semBaseDevolveZeroEmVezDeDividirPorZero() {
        assertThat(ExpenseService.percentOf(new BigDecimal("100"), BigDecimal.ZERO))
            .isEqualByComparingTo("0");
    }

    @Test
    void diasSemGastoEntramComZero() {
        LocalDate first = LocalDate.of(2026, 2, 1);
        List<DailyTotalView> days = ExpenseService.fillDays(first, 28,
            List.of(new DailyTotalView(LocalDate.of(2026, 2, 3), new BigDecimal("12.50"))));

        assertThat(days).hasSize(28);
        assertThat(days.get(0).total()).isEqualByComparingTo("0");
        assertThat(days.get(2).total()).isEqualByComparingTo("12.50");
        assertThat(days.get(27).date()).isEqualTo(LocalDate.of(2026, 2, 28));
    }
}
