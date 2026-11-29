package com.example.financialbank.integration;

import com.example.financialbank.service.MonthCloseService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Observações automáticas do mês (O5) e fechamento do mês (O6).
class InsightsAndMonthCloseIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private MonthCloseService monthClose;

    @Test
    void observacoesComparamComOMesAnterior() throws Exception {
        Cookie session = newUserSession();
        mvc.perform(authed(put("/api/finance/income"), session).content("{\"averageIncome\": 100000}")).andExpect(status().isOk());
        long alimentacao = categoryId(session, "Alimentação");
        long lazer = categoryId(session, "Lazer");
        LocalDate antes = currentMonth().minusMonths(1).atDay(5);
        LocalDate agora = currentMonth().atDay(1);

        add(session, 50, "iFood sábado", alimentacao, antes, null);
        add(session, 50, "ifood domingo", alimentacao, antes, null);
        add(session, 200, "Show", lazer, antes, null);

        add(session, 50, "iFood segunda", alimentacao, agora, false);
        add(session, 50, "iFood terça", alimentacao, agora, null);
        add(session, 50, "ifood quarta", alimentacao, agora, null);
        add(session, 30, "Mercado", alimentacao, agora, null);
        add(session, 50, "Cinema", lazer, agora, null);

        Map<String, JsonNode> byKind = new HashMap<>();
        for (JsonNode i : body(mvc.perform(get("/api/finance/insights").cookie(session)).andExpect(status().isOk()))) {
            byKind.putIfAbsent(i.get("kind").asString(), i);
        }

        assertThat(byKind.get("TOP_CATEGORY").get("title").asString()).isEqualTo("Alimentação foi onde mais saiu dinheiro");
        assertThat(byKind.get("CATEGORY_UP").get("title").asString()).isEqualTo("+80% com Alimentação");
        assertThat(byKind.get("CATEGORY_DOWN").get("title").asString()).isEqualTo("−75% com Lazer");
        assertThat(byKind.get("CATEGORY_DOWN").get("tone").asString()).isEqualTo("POSITIVE");
        assertThat(byKind.get("TERM_UP").get("title").asString()).isEqualTo("+50% com ifood");
        assertThat(byKind.get("NOT_WORTH_IT").get("title").asString()).startsWith("R$ 50,00 não valeram a pena");
        assertThat(byKind.get("PACE").get("tone").asString()).isEqualTo("POSITIVE");

        // Mês sem gastos: nada a dizer.
        mvc.perform(get("/api/finance/insights?month=" + currentMonth().minusMonths(3)).cookie(session))
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void fechamentoDoMesGuardaResumoUmaVezEAvisa() throws Exception {
        Cookie session = newUserSession();
        mvc.perform(authed(put("/api/finance/income"), session).content("{\"averageIncome\": 1000}")).andExpect(status().isOk());
        YearMonth mesPassado = currentMonth().minusMonths(1);
        long moradia = categoryId(session, "Moradia");
        add(session, 600, "Aluguel", moradia, mesPassado.atDay(10), null);
        add(session, 100, "Mercado", null, mesPassado.atDay(12), false);

        assertThat(monthClose.closeMonth(mesPassado)).isGreaterThanOrEqualTo(1);
        monthClose.closeMonth(mesPassado); // de novo: não duplica (índice único + checagem)
        processEvents();

        mvc.perform(get("/api/finance/month-summaries").cookie(session))
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].month").value(mesPassado.toString()))
            .andExpect(jsonPath("$[0].total").value(700.00))
            .andExpect(jsonPath("$[0].expenseCount").value(2))
            .andExpect(jsonPath("$[0].topCategory").value("Moradia"))
            .andExpect(jsonPath("$[0].notWorthItTotal").value(100.00));
        mvc.perform(get("/api/finance/month-summaries/" + mesPassado).cookie(session)).andExpect(status().isOk());
        mvc.perform(get("/api/finance/month-summaries/" + currentMonth()).cookie(session)).andExpect(status().isNotFound());

        mvc.perform(get("/api/notifications").cookie(session))
            .andExpect(jsonPath("$.totalItems").value(1))
            .andExpect(jsonPath("$.items[0].type").value("MONTH_CLOSED"))
            .andExpect(jsonPath("$.items[0].body").value(org.hamcrest.Matchers.containsString("sobraram R$ 300,00")))
            .andExpect(jsonPath("$.items[0].link").value("/financas?mes=" + mesPassado));
    }

    // ---------- helpers ----------

    private void add(Cookie session, int amount, String description, Long categoryId, LocalDate date, Boolean worthIt)
        throws Exception {
        mvc.perform(authed(post("/api/finance/expenses"), session).content("{\"amount\": " + amount
                + ", \"paymentMethod\": \"PIX\", \"description\": \"" + description + "\", \"categoryId\": " + categoryId
                + ", \"date\": \"" + date + "\", \"worthIt\": " + worthIt + "}"))
            .andExpect(status().isOk());
    }

    private long categoryId(Cookie session, String name) throws Exception {
        for (JsonNode c : body(mvc.perform(get("/api/finance/categories").cookie(session)))) {
            if (c.get("name").asString().equals(name)) return c.get("id").asLong();
        }
        throw new AssertionError("Categoria não encontrada: " + name);
    }
}
