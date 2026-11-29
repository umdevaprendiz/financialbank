package com.example.financialbank.security;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

// Limitador em memória (janela deslizante) contra força bruta e cadastro em massa.
// Cada regra conta por uma chave própria: e-mail, IP ou id do usuário.
// Todo acesso a uma chave passa por compute(), que o ConcurrentHashMap executa de forma
// atômica por chave — então o ArrayDeque interno nunca é mexido por duas threads ao mesmo tempo.
// Suficiente para uma instância só; com várias instâncias, precisa virar um contador
// compartilhado (Redis).
@Component
public class RateLimiter {

    public enum Rule {
        LOGIN_EMAIL(5, Duration.ofMinutes(15)),
        LOGIN_IP(20, Duration.ofMinutes(15)),
        REGISTER_IP(5, Duration.ofHours(1)),
        // Toda ação que confere a senha atual de quem já está logado (trocar senha, excluir conta).
        PASSWORD_CHECK_USER(5, Duration.ofMinutes(15)),
        // Toda requisição que grava algo (POST, PUT, PATCH, DELETE) de quem está logado.
        // Ninguém lança 60 gastos por minuto à mão: isso é script tentando encher o banco.
        WRITE_USER(60, Duration.ofMinutes(1)),
        WRITE_USER_DAY(1000, Duration.ofDays(1));

        final int maxHits;
        final Duration window;

        Rule(int maxHits, Duration window) {
            this.maxHits = maxHits;
            this.window = window;
        }
    }

    private final Clock clock;
    private final Map<Rule, ConcurrentHashMap<String, Deque<Instant>>> hitsByRule = new EnumMap<>(Rule.class);

    public RateLimiter() {
        this(Clock.systemUTC());
    }

    RateLimiter(Clock clock) {
        this.clock = clock;
        for (Rule rule : Rule.values()) {
            hitsByRule.put(rule, new ConcurrentHashMap<>());
        }
    }

    public boolean isBlocked(Rule rule, String key) {
        Instant now = clock.instant();
        int[] count = {0};
        hitsByRule.get(rule).computeIfPresent(key, (k, hits) -> {
            prune(hits, rule, now);
            count[0] = hits.size();
            return hits.isEmpty() ? null : hits;
        });
        return count[0] >= rule.maxHits;
    }

    // Devolve true só na tentativa que faz a chave atingir o limite: é o momento de registrar
    // o bloqueio no log de segurança, uma vez, em vez de a cada pedido recusado depois.
    public boolean hit(Rule rule, String key) {
        Instant now = clock.instant();
        boolean[] reached = {false};
        hitsByRule.get(rule).compute(key, (k, hits) -> {
            Deque<Instant> deque = hits == null ? new ArrayDeque<>() : hits;
            prune(deque, rule, now);
            deque.addLast(now);
            reached[0] = deque.size() == rule.maxHits;
            return deque;
        });
        return reached[0];
    }

    public void reset(Rule rule, String key) {
        hitsByRule.get(rule).remove(key);
    }

    // Sem isso, cada e-mail ou IP que tentou uma vez ficava no mapa para sempre.
    @Scheduled(fixedDelay = 5, timeUnit = TimeUnit.MINUTES)
    public void evictExpired() {
        Instant now = clock.instant();
        hitsByRule.forEach((rule, hits) -> hits.keySet().forEach(key ->
            hits.computeIfPresent(key, (k, deque) -> {
                prune(deque, rule, now);
                return deque.isEmpty() ? null : deque;
            })));
    }

    int trackedKeys(Rule rule) {
        return hitsByRule.get(rule).size();
    }

    private static void prune(Deque<Instant> hits, Rule rule, Instant now) {
        Instant threshold = now.minus(rule.window);
        while (!hits.isEmpty() && !hits.peekFirst().isAfter(threshold)) {
            hits.pollFirst();
        }
    }
}
