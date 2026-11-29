package com.example.financialbank.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Entrega um evento a um consumidor exatamente uma vez em efeito: anota (evento, consumidor)
// em processed_events e roda o consumidor na MESMA transação. Se o consumidor falhar,
// a anotação é desfeita e uma nova entrega processa de novo; se o evento chegar repetido
// depois de processado, o INSERT IGNORE não insere nada e o consumidor nem é chamado.
@Component
public class EventDispatcher {

    private static final Logger log = LoggerFactory.getLogger(EventDispatcher.class);

    private final List<EventHandler> handlers;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final JsonMapper json;
    private final Clock clock;

    public EventDispatcher(List<EventHandler> handlers, JdbcTemplate jdbc, PlatformTransactionManager txManager,
                           JsonMapper json, Clock clock) {
        this.handlers = List.copyOf(handlers);
        this.jdbc = jdbc;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.json = json;
        this.clock = clock;
    }

    public List<EventHandler> handlers() {
        return handlers;
    }

    public DomainEvent parse(String envelope) {
        return json.readValue(envelope, DomainEvent.class);
    }

    // Transporte local: todos os consumidores interessados. Um que falha não impede os
    // outros; no fim, se algum falhou, lança para o relay tentar de novo (os que já
    // processaram são pulados pela idempotência).
    public void dispatchAll(DomainEvent event) {
        List<String> failed = new ArrayList<>();
        RuntimeException first = null;
        for (EventHandler handler : handlers) {
            if (!handler.supports(event.type())) continue;
            try {
                dispatchTo(handler, event);
            } catch (RuntimeException e) {
                failed.add(handler.name());
                if (first == null) first = e;
            }
        }
        if (first != null) {
            throw new IllegalStateException("Consumidores com falha " + failed + ": " + first.getMessage(), first);
        }
    }

    // true = processou agora; false = já tinha processado antes (entrega repetida).
    public boolean dispatchTo(EventHandler handler, DomainEvent event) {
        if (!handler.supports(event.type())) return false;
        Boolean processed = tx.execute(status -> {
            int inserted = jdbc.update(
                "insert ignore into processed_events (event_id, consumer, processed_at) values (?, ?, ?)",
                event.eventId(), handler.name(), Timestamp.valueOf(LocalDateTime.now(clock)));
            if (inserted == 0) {
                log.debug("Evento {} já processado por {}", event.eventId(), handler.name());
                return false;
            }
            handler.handle(event);
            return true;
        });
        return Boolean.TRUE.equals(processed);
    }
}
