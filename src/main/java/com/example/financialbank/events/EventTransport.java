package com.example.financialbank.events;

// Como um evento do outbox chega aos consumidores. Duas implementações, escolhidas por
// app.events.transport:
//   local (padrão) -> entrega dentro da própria API, para rodar sem Kafka (IDE, testes)
//   kafka          -> publica no tópico; cada consumidor lê no seu próprio consumer group
// Lançar exceção = não entregou; o relay tenta de novo mais tarde.
public interface EventTransport {

    void send(OutboxEvent event);
}
