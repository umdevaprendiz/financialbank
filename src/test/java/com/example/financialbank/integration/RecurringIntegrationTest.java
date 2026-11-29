package com.example.financialbank.integration;

import com.example.financialbank.service.RecurringService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Gastos recorrentes: lançamento automático no vencimento (sem duplicar) e lembrete antes.
class RecurringIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private RecurringService recurring;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void lancaNoVencimentoUmaVezSoEAvisa() throws Exception {
        Cookie session = newUserSession();
        LocalDate today = LocalDate.now(APP_ZONE);

        // Vence hoje: não lança para trás; o primeiro lançamento é no mês que vem.
        JsonNode created = body(mvc.perform(authed(post("/api/finance/recurring"), session).content(
                "{\"description\": \"Aluguel\", \"amount\": 1500, \"paymentMethod\": \"BOLETO\", \"dayOfMonth\": "
                    + today.getDayOfMonth() + ", \"remindDaysBefore\": 3, \"active\": true}"))
            .andExpect(status().isCreated()));
        long id = created.get("id").asLong();
        assertThat(created.get("postedThisMonth").asBoolean()).isTrue();
        assertThat(LocalDate.parse(created.get("nextDueDate").asString())).isAfter(today);

        // Como se o mês anterior tivesse sido o último lançado: hoje é dia de lançar.
        jdbc.update("update recurring_expenses set last_posted_month = ? where id = ?",
            currentMonth().minusMonths(1).toString(), id);
        recurring.runDaily(today);
        recurring.runDaily(today); // a segunda volta não pode lançar de novo

        mvc.perform(get("/api/finance/expenses").cookie(session))
            .andExpect(jsonPath("$.totalItems").value(1))
            .andExpect(jsonPath("$.items[0].description").value("Aluguel"))
            .andExpect(jsonPath("$.items[0].reason").value(RecurringService.REASON))
            .andExpect(jsonPath("$.items[0].dateCreation").value(org.hamcrest.Matchers.startsWith(today.toString())));
        mvc.perform(get("/api/notifications").cookie(session))
            .andExpect(jsonPath("$.items[0].type").value("RECURRING_POSTED"))
            .andExpect(jsonPath("$.items[0].title").value("Lançamos Aluguel"));
        mvc.perform(get("/api/finance/recurring").cookie(session))
            .andExpect(jsonPath("$[0].postedThisMonth").value(true));
    }

    @Test
    void lembraAlgunsDiasAntesDoVencimento() throws Exception {
        Cookie session = newUserSession();
        LocalDate today = LocalDate.now(APP_ZONE);
        int day = today.plusDays(2).getDayOfMonth();

        mvc.perform(authed(post("/api/finance/recurring"), session).content(
                "{\"description\": \"Netflix\", \"amount\": 55.90, \"paymentMethod\": \"CARTAO\", \"dayOfMonth\": "
                    + day + ", \"remindDaysBefore\": 3, \"active\": true}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nextDueDate").value(today.plusDays(2).toString()));
        recurring.runDaily(today);
        recurring.runDaily(today);

        mvc.perform(get("/api/notifications").cookie(session))
            .andExpect(jsonPath("$.totalItems").value(1))
            .andExpect(jsonPath("$.items[0].type").value("RECURRING_REMINDER"))
            .andExpect(jsonPath("$.items[0].title").value("Netflix vence em 2 dias"));
        mvc.perform(get("/api/finance/expenses").cookie(session)).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void pausadoNaoLancaEValidacoes() throws Exception {
        Cookie session = newUserSession();
        LocalDate today = LocalDate.now(APP_ZONE);
        long id = body(mvc.perform(authed(post("/api/finance/recurring"), session).content(
                "{\"description\": \"Academia\", \"amount\": 99, \"paymentMethod\": \"PIX\", \"dayOfMonth\": 1,"
                    + " \"remindDaysBefore\": 0, \"active\": false}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nextDueDate").doesNotExist())).get("id").asLong();
        jdbc.update("update recurring_expenses set last_posted_month = null where id = ?", id);
        recurring.runDaily(today);
        mvc.perform(get("/api/finance/expenses").cookie(session)).andExpect(jsonPath("$.totalItems").value(0));

        mvc.perform(authed(post("/api/finance/recurring"), session).content(
                "{\"description\": \"X\", \"amount\": 1, \"paymentMethod\": \"PIX\", \"dayOfMonth\": 32, \"remindDaysBefore\": 0, \"active\": true}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.dayOfMonth").exists());

        Cookie outro = newUserSession();
        mvc.perform(authed(put("/api/finance/recurring/" + id), outro).content(
                "{\"description\": \"X\", \"amount\": 1, \"paymentMethod\": \"PIX\", \"dayOfMonth\": 2, \"remindDaysBefore\": 0, \"active\": true}"))
            .andExpect(status().isNotFound());
        mvc.perform(authed(delete("/api/finance/recurring/" + id), session)).andExpect(status().isNoContent());
        mvc.perform(get("/api/finance/recurring").cookie(session)).andExpect(jsonPath("$.length()").value(0));
    }
}
