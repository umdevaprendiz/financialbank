package com.example.financialbank.events;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

// Lê o outbox e entrega cada evento pendente ao transporte, em ordem de criação.
// Roda logo depois de cada transação que publicou evento (requestRelay) e, como rede de
// segurança, a cada poucos segundos (eventos que falharam ou que ficaram para trás num restart).
//
// Entrega "pelo menos uma vez": se a API cair entre enviar e marcar como publicado, o evento
// sai de novo na próxima volta. Os consumidores são idempotentes, então isso não duplica nada.
// Com mais de uma instância da API, duas podem pegar o mesmo evento: mesmo raciocínio.
@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);
    private static final int BATCH = 100;
    // Depois disso o evento vai para a "fila de mortos" (failed_at) e para de ser tentado.
    static final int MAX_ATTEMPTS = 10;
    private static final Duration MAX_BACKOFF = Duration.ofMinutes(5);

    private final OutboxRepository outbox;
    private final EventTransport transport;
    private final Clock clock;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "outbox-relay");
        t.setDaemon(true);
        return t;
    });
    private final AtomicBoolean requested = new AtomicBoolean();

    // @Lazy: o transporte Kafka depende de beans que dependem do EventPublisher, que depende daqui.
    public OutboxRelay(OutboxRepository outbox, @Lazy EventTransport transport, Clock clock) {
        this.outbox = outbox;
        this.transport = transport;
        this.clock = clock;
    }

    // Vários pedidos seguidos viram uma volta só.
    public void requestRelay() {
        if (requested.compareAndSet(false, true)) {
            executor.execute(() -> {
                requested.set(false);
                try {
                    relayPending();
                } catch (RuntimeException e) {
                    log.warn("Falha ao entregar eventos do outbox", e);
                }
            });
        }
    }

    @Scheduled(fixedDelayString = "${app.events.relay-interval:5s}")
    public void scheduledRelay() {
        relayPending();
    }

    // synchronized: o agendador, o pedido pós-transação e os testes não rodam juntos.
    // Devolve quantos eventos foram entregues.
    public synchronized int relayPending() {
        int delivered = 0;
        List<OutboxEvent> batch;
        do {
            batch = outbox.findPending(LocalDateTime.now(clock), PageRequest.of(0, BATCH));
            for (OutboxEvent event : batch) {
                if (deliver(event)) delivered++;
            }
        } while (batch.size() == BATCH);
        return delivered;
    }

    private boolean deliver(OutboxEvent event) {
        try {
            transport.send(event);
            event.setPublishedAt(LocalDateTime.now(clock));
            event.setLastError(null);
            outbox.save(event);
            return true;
        } catch (RuntimeException e) {
            int attempts = event.getAttempts() + 1;
            event.setAttempts(attempts);
            event.setLastError(truncate(e.getMessage()));
            if (attempts >= MAX_ATTEMPTS) {
                event.setFailedAt(LocalDateTime.now(clock));
                log.error("Evento {} ({}) desistido depois de {} tentativas", event.getEventId(), event.getEventType(), attempts, e);
            } else {
                event.setNextAttemptAt(LocalDateTime.now(clock).plus(backoff(attempts)));
                log.warn("Evento {} ({}) não entregue, tentativa {}: {}", event.getEventId(), event.getEventType(), attempts, e.getMessage());
            }
            outbox.save(event);
            return false;
        }
    }

    // 2s, 4s, 8s... até 5 minutos entre tentativas.
    static Duration backoff(int attempts) {
        Duration d = Duration.ofSeconds(1L << Math.min(attempts, 20));
        return d.compareTo(MAX_BACKOFF) > 0 ? MAX_BACKOFF : d;
    }

    private static String truncate(String message) {
        if (message == null) return null;
        return message.length() > 500 ? message.substring(0, 500) : message;
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }
}
