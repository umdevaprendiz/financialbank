package com.example.financialbank.service;

import com.example.financialbank.dto.response.NotificationView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

// Conexões abertas de Server-Sent Events (uma por aba aberta), por usuário. Quando uma
// notificação nasce, vai na hora para as abas da pessoa: o sino acende sem recarregar.
//
// Fica em memória: com mais de uma instância da API, a notificação só chega ao vivo para
// quem está conectado na instância que a criou (os outros veem ao abrir/atualizar o sino).
// Para várias instâncias, o caminho é cada uma ouvir um tópico de notificações no Kafka.
@Component
public class NotificationStream {

    private static final Logger log = LoggerFactory.getLogger(NotificationStream.class);
    // O navegador reconecta sozinho quando a conexão fecha; 30 min evita conexões eternas.
    private static final Duration TIMEOUT = Duration.ofMinutes(30);
    // Uma pessoa com dezenas de abas não deve segurar dezenas de conexões.
    private static final int MAX_PER_USER = 5;

    private final Map<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long userId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT.toMillis());
        List<SseEmitter> list = emitters.computeIfAbsent(userId, id -> new CopyOnWriteArrayList<>());
        while (list.size() >= MAX_PER_USER) {
            SseEmitter oldest = list.removeFirst();
            oldest.complete();
        }
        list.add(emitter);
        Runnable remove = () -> remove(userId, emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(e -> remove.run());
        // Primeiro evento: confirma a conexão (e o nginx/proxy entrega os cabeçalhos na hora).
        send(userId, emitter, SseEmitter.event().name("ready").data("ok"));
        return emitter;
    }

    public void push(Long userId, NotificationView notification) {
        for (SseEmitter emitter : emitters.getOrDefault(userId, List.of())) {
            send(userId, emitter, SseEmitter.event().name("notification").id(String.valueOf(notification.id())).data(notification));
        }
    }

    // Comentário vazio a cada 25 s: mantém a conexão viva em proxies que fecham conexão parada.
    @Scheduled(fixedDelay = 25_000)
    public void heartbeat() {
        emitters.forEach((userId, list) -> list.forEach(e -> send(userId, e, SseEmitter.event().comment("ping"))));
    }

    int connections(Long userId) {
        return emitters.getOrDefault(userId, List.of()).size();
    }

    private void send(Long userId, SseEmitter emitter, SseEmitter.SseEventBuilder event) {
        try {
            emitter.send(event);
        } catch (IOException | IllegalStateException e) {
            // Aba fechada: a conexão some da lista.
            log.debug("Conexão SSE encerrada para o usuário {}", userId);
            remove(userId, emitter);
        }
    }

    private void remove(Long userId, SseEmitter emitter) {
        List<SseEmitter> list = emitters.get(userId);
        if (list == null) return;
        list.remove(emitter);
        if (list.isEmpty()) emitters.remove(userId, list);
    }
}
