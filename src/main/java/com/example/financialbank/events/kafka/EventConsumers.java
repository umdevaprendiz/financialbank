package com.example.financialbank.events.kafka;

import com.example.financialbank.events.EventDispatcher;
import com.example.financialbank.events.EventHandler;
import org.springframework.context.SmartLifecycle;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.MessageListener;

import java.util.ArrayList;
import java.util.List;

// Um consumidor Kafka por EventHandler, cada um no seu consumer group
// ("financialbank-<nome>"). Assim cada um tem o próprio offset: se as notificações
// travarem num evento, a projeção continua andando, e um consumidor novo começa lendo
// o tópico desde o início. Criar um EventHandler novo já ganha consumidor sozinho.
public class EventConsumers implements SmartLifecycle {

    private final List<ConcurrentMessageListenerContainer<String, String>> containers = new ArrayList<>();
    private volatile boolean running;

    public EventConsumers(ConsumerFactory<String, String> consumerFactory, EventDispatcher dispatcher,
                          DefaultErrorHandler errorHandler, String topic) {
        for (EventHandler handler : dispatcher.handlers()) {
            ContainerProperties props = new ContainerProperties(topic);
            props.setGroupId("financialbank-" + handler.name());
            // Offset confirmado registro a registro, só depois de processado.
            props.setAckMode(ContainerProperties.AckMode.RECORD);
            props.setMessageListener((MessageListener<String, String>) record ->
                dispatcher.dispatchTo(handler, dispatcher.parse(record.value())));

            ConcurrentMessageListenerContainer<String, String> container =
                new ConcurrentMessageListenerContainer<>(consumerFactory, props);
            container.setBeanName("events-" + handler.name());
            container.setCommonErrorHandler(errorHandler);
            containers.add(container);
        }
    }

    public List<ConcurrentMessageListenerContainer<String, String>> containers() {
        return containers;
    }

    @Override
    public void start() {
        containers.forEach(ConcurrentMessageListenerContainer::start);
        running = true;
    }

    @Override
    public void stop() {
        containers.forEach(ConcurrentMessageListenerContainer::stop);
        running = false;
    }

    @Override
    public boolean isRunning() {
        return running;
    }
}
