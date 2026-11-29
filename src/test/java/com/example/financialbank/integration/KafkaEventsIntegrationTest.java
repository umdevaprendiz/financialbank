package com.example.financialbank.integration;

import com.example.financialbank.events.DomainEvent;
import com.example.financialbank.events.EventHandler;
import com.example.financialbank.events.EventPublisher;
import com.example.financialbank.events.kafka.KafkaEventsConfig;
import jakarta.servlet.http.Cookie;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// O caminho de produção: outbox -> Kafka (broker de verdade num container) -> um consumer
// group por consumidor. Precisa de Docker (no CI o runner já tem).
@SpringBootTest(properties = {"app.events.transport=kafka", "app.events.topic=" + KafkaEventsIntegrationTest.TOPIC})
@Testcontainers
@Import(KafkaEventsIntegrationTest.BrokenConsumerConfig.class)
// Fecha o contexto (e os consumidores) no fim desta classe, enquanto o broker ainda existe.
// Sem isso, os consumidores só paravam no fim da JVM, com o container já removido, e cada
// um esperava 30 s pelo broker antes de desistir.
@DirtiesContext
class KafkaEventsIntegrationTest extends IntegrationTestSupport {

    static final String TOPIC = "financialbank.events.it";

    @Container
    @ServiceConnection
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:3.9.1");

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EventPublisher publisher;
    @Autowired
    private TransactionTemplate tx;

    @Test
    void gastoLancadoChegaAProjecaoPeloKafka() throws Exception {
        String email = register();
        Cookie session = login(email);
        Long userId = users.findByEmail(email).orElseThrow().getId();

        mvc.perform(authed(post("/api/finance/expenses"), session).content("{\"amount\": 61.50, \"paymentMethod\": \"PIX\"}"))
            .andExpect(status().isOk());

        await().atMost(Duration.ofSeconds(60)).untilAsserted(() -> assertThat(jdbc.queryForObject(
            "select coalesce(sum(total), 0) from monthly_category_totals where user_id = ?", BigDecimal.class, userId))
            .isEqualByComparingTo("61.50"));

        // Saiu do outbox para o tópico, e o consumidor anotou que processou.
        assertThat(jdbc.queryForObject(
            "select count(*) from outbox_events where user_id = ? and published_at is null", Long.class, userId)).isZero();
        assertThat(jdbc.queryForObject("""
            select count(*) from processed_events p join outbox_events o on o.event_id = p.event_id
            where o.user_id = ? and p.consumer = 'monthly-totals'
            """, Long.class, userId)).isPositive();
    }

    @Test
    void consumidorQueSempreFalhaMandaOEventoParaODeadLetterSemTravarOsOutros() throws Exception {
        tx.executeWithoutResult(status -> publisher.publish("test.boom", null, Map.of("motivo", "teste de DLT")));

        List<ConsumerRecord<String, String>> deadLetters = new ArrayList<>();
        try (KafkaConsumer<String, String> consumer = deadLetterReader()) {
            consumer.subscribe(List.of(KafkaEventsConfig.deadLetter(TOPIC)));
            await().atMost(Duration.ofSeconds(60)).until(() -> {
                consumer.poll(Duration.ofMillis(500)).forEach(deadLetters::add);
                return deadLetters.stream().anyMatch(r -> r.value().contains("test.boom"));
            });
        }

        // Os outros consumidores continuam andando no mesmo tópico.
        String email = register();
        Cookie session = login(email);
        Long userId = users.findByEmail(email).orElseThrow().getId();
        mvc.perform(authed(post("/api/finance/expenses"), session).content("{\"amount\": 12, \"paymentMethod\": \"PIX\"}"))
            .andExpect(status().isOk());
        await().atMost(Duration.ofSeconds(60)).untilAsserted(() -> assertThat(jdbc.queryForObject(
            "select count(*) from monthly_category_totals where user_id = ?", Long.class, userId)).isEqualTo(1L));
    }

    private static KafkaConsumer<String, String> deadLetterReader() {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "it-dlt-reader");
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return new KafkaConsumer<>(props);
    }

    // Consumidor que sempre falha, só neste teste: ganha o próprio consumer group como os reais.
    @TestConfiguration
    static class BrokenConsumerConfig {
        @Bean
        EventHandler brokenConsumer() {
            return new EventHandler() {
                @Override
                public String name() {
                    return "it-broken";
                }

                @Override
                public boolean supports(String eventType) {
                    return "test.boom".equals(eventType);
                }

                @Override
                public void handle(DomainEvent event) {
                    throw new IllegalStateException("consumidor quebrado de propósito");
                }
            };
        }
    }
}
