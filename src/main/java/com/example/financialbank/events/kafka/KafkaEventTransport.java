package com.example.financialbank.events.kafka;

import com.example.financialbank.events.EventTransport;
import com.example.financialbank.events.OutboxEvent;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

// Publica o evento no tópico e espera a confirmação do broker (acks=all) antes de o relay
// marcar como publicado. Chave = id do usuário: os eventos de uma pessoa caem sempre na
// mesma partição e são consumidos na ordem em que aconteceram.
@Component
@ConditionalOnProperty(name = "app.events.transport", havingValue = "kafka")
public class KafkaEventTransport implements EventTransport {

    private final KafkaTemplate<String, String> kafka;
    private final String topic;

    public KafkaEventTransport(KafkaTemplate<String, String> kafka, @Value("${app.events.topic}") String topic) {
        this.kafka = kafka;
        this.topic = topic;
    }

    @Override
    public void send(OutboxEvent event) {
        String key = event.getUserId() == null ? null : String.valueOf(event.getUserId());
        ProducerRecord<String, String> record = new ProducerRecord<>(topic, key, event.getEnvelope());
        // Dá para ver o tipo no Kafka UI sem abrir o JSON.
        record.headers().add("event-type", event.getEventType().getBytes(StandardCharsets.UTF_8));
        record.headers().add("event-id", event.getEventId().getBytes(StandardCharsets.UTF_8));
        try {
            kafka.send(record).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Envio ao Kafka interrompido", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Kafka não confirmou o evento: " + e.getMessage(), e);
        }
    }
}
