package com.example.financialbank.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDateTime;

// Sem isto, outbox_events e processed_events cresceriam para sempre (uma linha por evento,
// e mais uma por consumidor). Roda de madrugada e apaga em lotes, para não segurar a tabela.
//
// - Evento já publicado: só serve para investigar, guarda alguns dias.
// - Evento que desistiu (failed_at): guarda mais, para dar tempo de alguém olhar e reenviar.
// - processed_events (idempotência): precisa durar MAIS que a retenção do tópico no Kafka
//   (7 dias, padrão). Se um consumidor reler o tópico desde o início, o que ainda está no
//   Kafka continua marcado como processado e não é aplicado de novo.
@Component
public class EventsCleanup {

    private static final Logger log = LoggerFactory.getLogger(EventsCleanup.class);
    private static final int BATCH = 5000;

    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final int publishedDays;
    private final int failedDays;
    private final int processedDays;

    public EventsCleanup(JdbcTemplate jdbc, Clock clock,
                         @Value("${app.events.retention.published-days:7}") int publishedDays,
                         @Value("${app.events.retention.failed-days:30}") int failedDays,
                         @Value("${app.events.retention.processed-days:30}") int processedDays) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.publishedDays = publishedDays;
        this.failedDays = failedDays;
        this.processedDays = processedDays;
    }

    @Scheduled(cron = "${app.events.cleanup-cron:0 30 3 * * *}", zone = "${app.time-zone}")
    public void cleanUp() {
        LocalDateTime now = LocalDateTime.now(clock);
        int published = deleteOlderThan("outbox_events", "published_at", now.minusDays(publishedDays));
        int failed = deleteOlderThan("outbox_events", "failed_at", now.minusDays(failedDays));
        int processed = deleteOlderThan("processed_events", "processed_at", now.minusDays(processedDays));
        if (published + failed + processed > 0) {
            log.info("Limpeza de eventos: {} publicados, {} com falha e {} marcas de processamento apagados",
                published, failed, processed);
        }
    }

    // Tabela e coluna são constantes desta classe, nunca vêm de fora.
    private int deleteOlderThan(String table, String column, LocalDateTime limit) {
        String sql = "delete from " + table + " where " + column + " < ? limit " + BATCH;
        int total = 0;
        int deleted;
        do {
            deleted = jdbc.update(sql, Timestamp.valueOf(limit));
            total += deleted;
        } while (deleted == BATCH);
        return total;
    }
}
