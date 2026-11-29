package com.example.financialbank.integration;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Página "Gastos": período qualquer e evolução mensal.
class SpendingIntegrationTest extends IntegrationTestSupport {

    @Test
    void periodoEscolhidoComparaComOPeriodoAnteriorDeMesmoTamanho() throws Exception {
        Cookie session = newUserSession();
        YearMonth mes = currentMonth().minusMonths(1);
        LocalDate d = mes.atDay(1);

        addExpense(session, 40, "PIX", "Antes", d.plusDays(2));          // período anterior (dias 1 a 5)
        addExpense(session, 100, "CARTAO", "Mercado", d.plusDays(5));    // período (dias 6 a 10)
        addExpense(session, 25, "PIX", "Uber", d.plusDays(7));
        addExpense(session, 300, "BOLETO", "Aluguel", d.plusDays(9));
        addExpense(session, 999, "PIX", "Depois", d.plusDays(10));       // fora

        mvc.perform(get("/api/finance/spending")
                .param("from", d.plusDays(5).toString()).param("to", d.plusDays(9).toString()).cookie(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.days").value(5))
            .andExpect(jsonPath("$.total").value(425.00))
            .andExpect(jsonPath("$.count").value(3))
            .andExpect(jsonPath("$.dailyAverage").value(85.00))
            .andExpect(jsonPath("$.previousFrom").value(d.toString()))
            .andExpect(jsonPath("$.previousTotal").value(40.00))
            .andExpect(jsonPath("$.percentChange").value(962.50))
            .andExpect(jsonPath("$.topExpenses[0].description").value("Aluguel"))
            .andExpect(jsonPath("$.topExpenses.length()").value(3))
            .andExpect(jsonPath("$.byMethod[0].method").value("BOLETO"))
            .andExpect(jsonPath("$.daily.length()").value(5))
            .andExpect(jsonPath("$.daily[0].total").value(100.00))
            .andExpect(jsonPath("$.daily[1].total").value(0));
    }

    @Test
    void evolucaoTrazUmItemPorMesComZeroNosMesesSemGasto() throws Exception {
        Cookie session = newUserSession();
        YearMonth atual = currentMonth();
        addExpense(session, 50, "PIX", "Mês passado", atual.minusMonths(1).atDay(1));
        addExpense(session, 20, "PIX", "Hoje", LocalDate.now(APP_ZONE));
        addExpense(session, 30, "PIX", "Hoje 2", LocalDate.now(APP_ZONE));
        processEvents(); // a evolução vem da projeção, mantida pelos eventos

        mvc.perform(get("/api/finance/spending/evolution").param("months", "3").cookie(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0].month").value(atual.minusMonths(2).toString()))
            .andExpect(jsonPath("$[0].total").value(0))
            .andExpect(jsonPath("$[1].total").value(50.00))
            .andExpect(jsonPath("$[2].month").value(atual.toString()))
            .andExpect(jsonPath("$[2].total").value(50.00))
            .andExpect(jsonPath("$[2].count").value(2));
    }

    @Test
    void periodoInvalidoResponde400() throws Exception {
        Cookie session = newUserSession();
        mvc.perform(get("/api/finance/spending").param("from", "2026-05-10").param("to", "2026-05-01").cookie(session))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/finance/spending").param("from", "2024-01-01").param("to", "2026-01-01").cookie(session))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/finance/spending").param("from", "2026-05-01").cookie(session))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/finance/spending").param("from", "ontem").param("to", "hoje").cookie(session))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/finance/spending/evolution").param("months", "0").cookie(session))
            .andExpect(status().isBadRequest());
    }

    private void addExpense(Cookie session, int amount, String method, String description, LocalDate date) throws Exception {
        mvc.perform(authed(post("/api/finance/expenses"), session)
                .content("{\"amount\": " + amount + ", \"paymentMethod\": \"" + method + "\", \"description\": \""
                    + description + "\", \"date\": \"" + date + "\"}"))
            .andExpect(status().isOk());
    }
}
