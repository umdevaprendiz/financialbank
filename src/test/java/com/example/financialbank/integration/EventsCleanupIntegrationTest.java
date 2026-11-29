package com.example.financialbank.integration;

import com.example.financialbank.events.EventsCleanup;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EventsCleanupIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EventsCleanup cleanup;
    @Autowired
    private Clock clock;

    @Test
    void apagaSoOQueJaPassouDaRetencaoENuncaOQueEstaPendente() {
        LocalDateTime now = LocalDateTime.now(clock);
        String publicadoAntigo = outbox(now.minusDays(10), now.minusDays(10), null);
        String publicadoRecente = outbox(now.minusDays(2), now.minusDays(2), null);
        String falhouAntigo = outbox(now.minusDays(40), null, now.minusDays(40));
        String falhouRecente = outbox(now.minusDays(10), null, now.minusDays(10));
        // Pendente há muito tempo (Kafka fora do ar, por exemplo): nunca pode sumir.
        String pendenteAntigo = outbox(now.minusDays(90), null, null);
        String marcaAntiga = processed(now.minusDays(31));
        String marcaRecente = processed(now.minusDays(8));

        cleanup.cleanUp();

        assertThat(outboxExists(publicadoAntigo)).isFalse();
        assertThat(outboxExists(publicadoRecente)).isTrue();
        assertThat(outboxExists(falhouAntigo)).isFalse();
        assertThat(outboxExists(falhouRecente)).isTrue();
        assertThat(outboxExists(pendenteAntigo)).isTrue();
        assertThat(processedExists(marcaAntiga)).isFalse();
        assertThat(processedExists(marcaRecente)).isTrue();

        // Este teste não pode deixar evento pendente para o relay dos outros testes.
        jdbc.update("delete from outbox_events where event_id = ?", pendenteAntigo);
    }

    private String outbox(LocalDateTime createdAt, LocalDateTime publishedAt, LocalDateTime failedAt) {
        String id = UUID.randomUUID().toString();
        jdbc.update("""
            insert into outbox_events (event_id, event_type, user_id, envelope, created_at, published_at, failed_at,
                                       next_attempt_at)
            values (?, 'test.cleanup', null, '{}', ?, ?, ?, ?)
            """, id, Timestamp.valueOf(createdAt), ts(publishedAt), ts(failedAt),
            // Próxima tentativa só amanhã: o relay que roda em segundo plano não mexe nestas linhas.
            Timestamp.valueOf(LocalDateTime.now(clock).plusDays(1)));
        return id;
    }

    private String processed(LocalDateTime processedAt) {
        String id = UUID.randomUUID().toString();
        jdbc.update("insert into processed_events (event_id, consumer, processed_at) values (?, 'test-cleanup', ?)",
            id, Timestamp.valueOf(processedAt));
        return id;
    }

    private boolean outboxExists(String eventId) {
        Long n = jdbc.queryForObject("select count(*) from outbox_events where event_id = ?", Long.class, eventId);
        return n != null && n > 0;
    }

    private boolean processedExists(String eventId) {
        Long n = jdbc.queryForObject("select count(*) from processed_events where event_id = ?", Long.class, eventId);
        return n != null && n > 0;
    }

    private static Timestamp ts(LocalDateTime value) {
        return value == null ? null : Timestamp.valueOf(value);
    }
}
