package com.example.financialbank.events;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

// Ponto único para os services anunciarem que algo aconteceu. Não envia nada na hora:
// grava no outbox dentro da transação de quem chamou (MANDATORY: sem transação é bug).
// Se a transação desfizer, o evento some junto; se confirmar, o relay entrega logo em seguida.
@Component
public class EventPublisher {

    private final OutboxRepository outbox;
    private final OutboxRelay relay;
    private final JsonMapper json;
    private final Clock clock;

    public EventPublisher(OutboxRepository outbox, OutboxRelay relay, JsonMapper json, Clock clock) {
        this.outbox = outbox;
        this.relay = relay;
        this.json = json;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(String type, Long userId, Object payload) {
        LocalDateTime now = LocalDateTime.now(clock);
        DomainEvent event = new DomainEvent(UUID.randomUUID().toString(), type, userId, now, json.valueToTree(payload));

        OutboxEvent row = new OutboxEvent();
        row.setEventId(event.eventId());
        row.setEventType(type);
        row.setUserId(userId);
        row.setEnvelope(json.writeValueAsString(event));
        row.setCreatedAt(now);
        outbox.save(row);

        // Entrega assim que a transação confirmar, sem esperar a próxima volta do agendador.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                relay.requestRelay();
            }
        });
    }
}
