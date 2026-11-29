package com.example.financialbank.integration;

import com.example.financialbank.events.DomainEvent;
import com.example.financialbank.events.EventDispatcher;
import com.example.financialbank.events.EventHandler;
import com.example.financialbank.events.EventPublisher;
import com.example.financialbank.events.OutboxEvent;
import com.example.financialbank.events.OutboxRepository;
import com.example.financialbank.events.projection.MonthlyTotalsProjection;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Outbox + transporte local + projeção, sem Kafka (o mesmo caminho de quem roda pela IDE).
class EventsIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private OutboxRepository outbox;
    @Autowired
    private EventDispatcher dispatcher;
    @Autowired
    private MonthlyTotalsProjection projection;
    @Autowired
    private EventPublisher publisher;
    @Autowired
    private TransactionTemplate tx;

    @Test
    void gastoLancadoEditadoEApagadoMantemAProjecaoCerta() throws Exception {
        String email = register();
        Cookie session = login(email);
        Long userId = users.findByEmail(email).orElseThrow().getId();
        long lazer = categoryId(session, "Lazer");
        long saude = categoryId(session, "Saúde");
        String mes = currentMonth().toString();
        String mesPassado = currentMonth().minusMonths(1).toString();

        long a = addExpense(session, "{\"amount\": 100, \"paymentMethod\": \"PIX\", \"categoryId\": " + lazer + "}");
        long b = addExpense(session, "{\"amount\": 40, \"paymentMethod\": \"PIX\", \"categoryId\": " + lazer + "}");
        addExpense(session, "{\"amount\": 15, \"paymentMethod\": \"PIX\"}");
        processEvents();
        assertThat(totals(userId)).containsEntry(mes + "/" + lazer, "140.00 x2").containsEntry(mes + "/0", "15.00 x1");

        // Edição move de categoria e de mês: sai de um lugar e entra no outro.
        mvc.perform(authed(put("/api/finance/expenses/" + a), session).content(
                "{\"amount\": 90, \"paymentMethod\": \"PIX\", \"categoryId\": " + saude + ", \"date\": \""
                    + currentMonth().minusMonths(1).atDay(10) + "\"}"))
            .andExpect(status().isOk());
        mvc.perform(authed(delete("/api/finance/expenses/" + b), session)).andExpect(status().isNoContent());
        processEvents();

        assertThat(totals(userId))
            .doesNotContainKey(mes + "/" + lazer) // o último gasto saiu: a linha some
            .containsEntry(mesPassado + "/" + saude, "90.00 x1")
            .containsEntry(mes + "/0", "15.00 x1")
            .hasSize(2);
        assertThat(pendingEventsOf(userId)).isZero();
    }

    @Test
    void eventoEntregueDuasVezesSoContaUma() throws Exception {
        String email = register();
        Cookie session = login(email);
        Long userId = users.findByEmail(email).orElseThrow().getId();
        addExpense(session, "{\"amount\": 50, \"paymentMethod\": \"PIX\"}");
        processEvents();

        OutboxEvent created = outbox.findAll().stream()
            .filter(e -> userId.equals(e.getUserId()) && e.getEventType().equals("expense.created"))
            .max(Comparator.comparing(OutboxEvent::getId)).orElseThrow();
        DomainEvent event = dispatcher.parse(created.getEnvelope());

        // Como um retry do Kafka ou um relay repetido depois de uma queda.
        assertThat(dispatcher.dispatchTo(projection, event)).isFalse();
        assertThat(dispatcher.dispatchTo(projection, event)).isFalse();
        assertThat(totals(userId)).containsEntry(currentMonth() + "/0", "50.00 x1");
    }

    @Test
    void apagarCategoriaRecalculaAProjecaoDaPessoa() throws Exception {
        String email = register();
        Cookie session = login(email);
        Long userId = users.findByEmail(email).orElseThrow().getId();
        long lazer = categoryId(session, "Lazer");
        long outros = categoryId(session, "Outros");
        addExpense(session, "{\"amount\": 70, \"paymentMethod\": \"PIX\", \"categoryId\": " + lazer + "}");
        processEvents();

        mvc.perform(authed(delete("/api/finance/categories/" + lazer + "?moveTo=" + outros), session))
            .andExpect(status().isNoContent());
        processEvents();

        assertThat(totals(userId)).containsOnlyKeys(currentMonth() + "/" + outros);
    }

    @Test
    void consumidorQueFalhaDeixaOEventoParaNovaTentativaSemPerderOsOutros() {
        // Um evento que nenhum consumidor real conhece, mas o consumidor de teste abaixo sim.
        FailingHandler failing = new FailingHandler();
        tx.executeWithoutResult(status -> publisher.publish("test.boom", null, Map.of("x", 1)));
        OutboxEvent row = outbox.findAll().stream().filter(e -> e.getEventType().equals("test.boom"))
            .max(Comparator.comparing(OutboxEvent::getId)).orElseThrow();
        DomainEvent event = dispatcher.parse(row.getEnvelope());

        // O dispatcher desfaz a marcação de "processado" quando o consumidor falha...
        try {
            dispatcher.dispatchTo(failing, event);
        } catch (IllegalStateException expected) {
            // ok
        }
        assertThat(jdbc.queryForObject("select count(*) from processed_events where event_id = ? and consumer = ?",
            Long.class, event.eventId(), failing.name())).isZero();

        // ...e, quando o consumidor volta a funcionar, a próxima entrega processa normalmente.
        failing.broken = false;
        assertThat(dispatcher.dispatchTo(failing, event)).isTrue();
        assertThat(dispatcher.dispatchTo(failing, event)).isFalse();
        outbox.delete(row);
    }

    // ---------- helpers ----------

    private static final class FailingHandler implements EventHandler {
        volatile boolean broken = true;

        @Override
        public String name() {
            return "test-failing";
        }

        @Override
        public boolean supports(String eventType) {
            return "test.boom".equals(eventType);
        }

        @Override
        public void handle(DomainEvent event) {
            if (broken) throw new IllegalStateException("consumidor quebrado");
        }
    }

    // "2026-11/12" -> "140.00 x2"
    private Map<String, String> totals(Long userId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
            "select month, category_key, total, count from monthly_category_totals where user_id = ?", userId);
        return rows.stream().collect(Collectors.toMap(
            r -> r.get("month") + "/" + r.get("category_key"),
            r -> ((BigDecimal) r.get("total")).setScale(2) + " x" + r.get("count")));
    }

    private long pendingEventsOf(Long userId) {
        Long n = jdbc.queryForObject(
            "select count(*) from outbox_events where user_id = ? and published_at is null", Long.class, userId);
        return n == null ? 0 : n;
    }

    private long addExpense(Cookie session, String body) throws Exception {
        return body(mvc.perform(authed(post("/api/finance/expenses"), session).content(body))
            .andExpect(status().isOk())).get("id").asLong();
    }

    private long categoryId(Cookie session, String name) throws Exception {
        for (JsonNode c : body(mvc.perform(get("/api/finance/categories").cookie(session)))) {
            if (c.get("name").asString().equals(name)) return c.get("id").asLong();
        }
        throw new AssertionError("Categoria não encontrada: " + name);
    }
}
