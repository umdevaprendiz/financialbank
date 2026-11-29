package com.example.financialbank.events;

import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;

// O "envelope" de todo evento: o mesmo JSON fica no outbox e viaja como valor da mensagem
// no Kafka. eventId é o que os consumidores usam para não processar o mesmo evento duas vezes.
public record DomainEvent(
    String eventId,
    String type,
    Long userId,
    LocalDateTime occurredAt,
    JsonNode payload
) {}
