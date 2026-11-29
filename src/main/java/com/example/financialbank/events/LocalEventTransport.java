package com.example.financialbank.events;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

// Sem Kafka: o relay entrega direto aos consumidores, na própria API. Mesmo código dos
// consumidores, mesma idempotência; muda só o caminho. É o padrão para rodar pela IDE
// e nos testes; no docker compose o transporte é o Kafka.
@Component
@ConditionalOnProperty(name = "app.events.transport", havingValue = "local", matchIfMissing = true)
public class LocalEventTransport implements EventTransport {

    private final EventDispatcher dispatcher;

    public LocalEventTransport(EventDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    @Override
    public void send(OutboxEvent event) {
        dispatcher.dispatchAll(dispatcher.parse(event.getEnvelope()));
    }
}
