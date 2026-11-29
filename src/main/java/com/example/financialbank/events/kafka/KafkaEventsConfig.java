package com.example.financialbank.events.kafka;

import com.example.financialbank.events.EventDispatcher;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import tools.jackson.core.JacksonException;

// Tudo o que só existe com app.events.transport=kafka: tópicos, tratamento de erro e os
// consumidores. Sem essa propriedade, nada aqui é criado e a API nem tenta falar com o Kafka.
@Configuration
@ConditionalOnProperty(name = "app.events.transport", havingValue = "kafka")
public class KafkaEventsConfig {

    // 3 partições: até 3 consumidores de cada grupo em paralelo, ordem garantida por usuário.
    @Bean
    public NewTopic eventsTopic(@Value("${app.events.topic}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    // Dead letter topic: evento que um consumidor não conseguiu processar nem depois das
    // novas tentativas. Fica guardado para análise (Kafka UI) em vez de travar a partição.
    @Bean
    public NewTopic deadLetterTopic(@Value("${app.events.topic}") String topic) {
        return TopicBuilder.name(deadLetter(topic)).partitions(1).replicas(1).build();
    }

    // 3 novas tentativas (0,5s, 1s, 2s) e depois DLT. JSON inválido não melhora tentando
    // de novo: vai direto.
    @Bean
    public DefaultErrorHandler eventsErrorHandler(KafkaTemplate<String, String> kafka,
                                                  @Value("${app.events.topic}") String topic) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafka,
            (record, exception) -> new TopicPartition(deadLetter(topic), -1));
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(3);
        backOff.setInitialInterval(500);
        backOff.setMultiplier(2);
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, backOff);
        handler.addNotRetryableExceptions(JacksonException.class);
        return handler;
    }

    @Bean
    public EventConsumers eventConsumers(ConsumerFactory<String, String> consumerFactory, EventDispatcher dispatcher,
                                         DefaultErrorHandler eventsErrorHandler,
                                         @Value("${app.events.topic}") String topic) {
        return new EventConsumers(consumerFactory, dispatcher, eventsErrorHandler, topic);
    }

    public static String deadLetter(String topic) {
        return topic + ".dlt";
    }
}
