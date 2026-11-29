package com.example.financialbank.integration;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Central de notificações (alertas de renda e de orçamento) e orçamento por categoria.
class NotificationsAndBudgetsIntegrationTest extends IntegrationTestSupport {

    @Test
    void avisaAos80EAos100PorCentoDaRendaUmaVezSo() throws Exception {
        Cookie session = newUserSession();
        income(session, 1000);

        addExpense(session, "{\"amount\": 850, \"paymentMethod\": \"PIX\"}");
        processEvents();
        mvc.perform(get("/api/notifications").cookie(session))
            .andExpect(jsonPath("$.totalItems").value(1))
            .andExpect(jsonPath("$.items[0].type").value("INCOME_ALERT"))
            .andExpect(jsonPath("$.items[0].title").value(org.hamcrest.Matchers.containsString("85% da renda")))
            .andExpect(jsonPath("$.items[0].read").value(false));

        // Mais um gasto ainda na faixa dos 80%: não repete o aviso.
        addExpense(session, "{\"amount\": 10, \"paymentMethod\": \"PIX\"}");
        processEvents();
        mvc.perform(get("/api/notifications/unread-count").cookie(session)).andExpect(jsonPath("$.count").value(1));

        addExpense(session, "{\"amount\": 200, \"paymentMethod\": \"PIX\"}");
        processEvents();
        JsonNode list = body(mvc.perform(get("/api/notifications").cookie(session)));
        assertThat(list.get("totalItems").asInt()).isEqualTo(2);
        assertThat(list.get("items").get(0).get("title").asString()).contains("passaram da renda");

        long id = list.get("items").get(0).get("id").asLong();
        mvc.perform(authed(patch("/api/notifications/" + id + "/read"), session))
            .andExpect(jsonPath("$.read").value(true));
        mvc.perform(get("/api/notifications/unread-count").cookie(session)).andExpect(jsonPath("$.count").value(1));

        // De outra pessoa: não existe.
        Cookie outro = newUserSession();
        mvc.perform(authed(patch("/api/notifications/" + id + "/read"), outro)).andExpect(status().isNotFound());

        mvc.perform(authed(post("/api/notifications/read-all"), session)).andExpect(jsonPath("$.updated").value(1));
        mvc.perform(get("/api/notifications/unread-count").cookie(session)).andExpect(jsonPath("$.count").value(0));
    }

    @Test
    void gastoDeMesPassadoNaoDisparaAlerta() throws Exception {
        Cookie session = newUserSession();
        income(session, 100);
        addExpense(session, "{\"amount\": 500, \"paymentMethod\": \"PIX\", \"date\": \""
            + currentMonth().minusMonths(1).atDay(5) + "\"}");
        processEvents();
        mvc.perform(get("/api/notifications").cookie(session)).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void orcamentoPorCategoriaMostraSituacaoEAvisa() throws Exception {
        Cookie session = newUserSession();
        long lazer = categoryId(session, "Lazer");
        long saude = categoryId(session, "Saúde");

        mvc.perform(authed(put("/api/finance/budgets/" + lazer), session).content("{\"monthlyLimit\": 100}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("OK"));
        addExpense(session, "{\"amount\": 85, \"paymentMethod\": \"PIX\", \"categoryId\": " + lazer + "}");
        processEvents();

        mvc.perform(get("/api/finance/budgets").cookie(session))
            .andExpect(jsonPath("$[0].category.name").value("Lazer"))
            .andExpect(jsonPath("$[0].spent").value(85.00))
            .andExpect(jsonPath("$[0].remaining").value(15.00))
            .andExpect(jsonPath("$[0].status").value("WARNING"));
        mvc.perform(get("/api/notifications").cookie(session))
            .andExpect(jsonPath("$.items[0].type").value("BUDGET_ALERT"))
            .andExpect(jsonPath("$.items[0].title").value("Lazer chegou a 85% do orçamento"));

        addExpense(session, "{\"amount\": 20, \"paymentMethod\": \"PIX\", \"categoryId\": " + lazer + "}");
        processEvents();
        mvc.perform(get("/api/finance/budgets").cookie(session)).andExpect(jsonPath("$[0].status").value("EXCEEDED"));
        mvc.perform(get("/api/notifications").cookie(session))
            .andExpect(jsonPath("$.items[0].title").value("Orçamento de Lazer estourado"));

        // Definir um limite menor do que o já gasto também avisa.
        addExpense(session, "{\"amount\": 50, \"paymentMethod\": \"PIX\", \"categoryId\": " + saude + "}");
        mvc.perform(authed(put("/api/finance/budgets/" + saude), session).content("{\"monthlyLimit\": 40}"))
            .andExpect(jsonPath("$.status").value("EXCEEDED"));
        processEvents();
        mvc.perform(get("/api/notifications").cookie(session))
            .andExpect(jsonPath("$.items[0].title").value("Orçamento de Saúde estourado"));

        mvc.perform(authed(delete("/api/finance/budgets/" + saude), session)).andExpect(status().isNoContent());
        mvc.perform(get("/api/finance/budgets").cookie(session)).andExpect(jsonPath("$.length()").value(1));

        // Categoria de outra pessoa.
        Cookie outro = newUserSession();
        mvc.perform(authed(put("/api/finance/budgets/" + lazer), outro).content("{\"monthlyLimit\": 10}"))
            .andExpect(status().isNotFound());
        mvc.perform(authed(put("/api/finance/budgets/" + lazer), session).content("{\"monthlyLimit\": 0}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void notificacaoNovaChegaAoVivoPeloStream() throws Exception {
        Cookie session = newUserSession();
        income(session, 100);

        MvcResult stream = mvc.perform(get("/api/notifications/stream").cookie(session))
            .andExpect(request().asyncStarted())
            .andReturn();
        assertThat(stream.getResponse().getContentAsString()).contains("event:ready");

        addExpense(session, "{\"amount\": 90, \"paymentMethod\": \"PIX\"}");
        processEvents();

        await().untilAsserted(() -> assertThat(stream.getResponse().getContentAsString())
            .contains("event:notification")
            .contains("90% da renda"));
    }

    // ---------- helpers ----------

    private void income(Cookie session, int value) throws Exception {
        mvc.perform(authed(put("/api/finance/income"), session).content("{\"averageIncome\": " + value + "}"))
            .andExpect(status().isOk());
    }

    private void addExpense(Cookie session, String body) throws Exception {
        mvc.perform(authed(post("/api/finance/expenses"), session).content(body)).andExpect(status().isOk());
    }

    private long categoryId(Cookie session, String name) throws Exception {
        for (JsonNode c : body(mvc.perform(get("/api/finance/categories").cookie(session)))) {
            if (c.get("name").asString().equals(name)) return c.get("id").asLong();
        }
        throw new AssertionError("Categoria não encontrada: " + name);
    }
}
