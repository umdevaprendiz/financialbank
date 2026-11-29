package com.example.financialbank.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

class MoneyTest {

    @Test
    void formataEmReaisComEspacoComum() {
        assertThat(Money.brl(new BigDecimal("1234.5"))).isEqualTo("R$ 1.234,50");
    }

    @Test
    void percentualArredondaParaBaixoNoTexto() {
        assertThat(Money.whole(Money.percent(new BigDecimal("799.99"), new BigDecimal("1000")))).isEqualTo("79");
        assertThat(Money.percent(BigDecimal.TEN, BigDecimal.ZERO)).isEqualByComparingTo("0");
    }

    @Test
    void nomeDoMesEmPortugues() {
        assertThat(Money.monthName(YearMonth.of(2026, 3))).isEqualTo("março");
    }
}
