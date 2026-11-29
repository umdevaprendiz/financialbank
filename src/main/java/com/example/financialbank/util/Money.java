package com.example.financialbank.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;

// Formatação dos textos de notificação, em português do Brasil.
public final class Money {

    private static final Locale PT_BR = Locale.of("pt", "BR");

    private Money() {
    }

    public static String brl(BigDecimal value) {
        // Espaço comum no lugar do não separável que o Java usa depois do "R$".
        return NumberFormat.getCurrencyInstance(PT_BR).format(value).replace(' ', ' ');
    }

    // Truncado (não arredondado): R$ 799,99 de R$ 1.000 é 79,99%, não 80%. Assim um aviso
    // de "chegou a 80%" nunca sai antes de chegar de verdade.
    public static BigDecimal percent(BigDecimal part, BigDecimal whole) {
        if (whole.signum() == 0) return BigDecimal.ZERO;
        return part.multiply(BigDecimal.valueOf(100)).divide(whole, 2, RoundingMode.DOWN);
    }

    // 87.6 -> "87" (para baixo: "passou de 80%" nunca aparece como 79%).
    public static String whole(BigDecimal percent) {
        return percent.setScale(0, RoundingMode.DOWN).toPlainString();
    }

    // 72.97 -> "73": para fatias ("72% do mês"), igual ao que a tela mostra nos gráficos.
    public static String rounded(BigDecimal percent) {
        return percent.setScale(0, RoundingMode.HALF_UP).toPlainString();
    }

    public static String monthName(YearMonth month) {
        return month.getMonth().getDisplayName(TextStyle.FULL, PT_BR);
    }
}
