package com.example.financialbank.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static com.example.financialbank.security.RateLimiter.Rule.LOGIN_EMAIL;
import static com.example.financialbank.security.RateLimiter.Rule.REGISTER_IP;
import static org.assertj.core.api.Assertions.assertThat;

class RateLimiterTest {

    private final MutableClock clock = new MutableClock();
    private final RateLimiter limiter = new RateLimiter(clock);

    @Test
    void bloqueiaAoAtingirOLimiteDaRegra() {
        for (int i = 0; i < 4; i++) limiter.hit(LOGIN_EMAIL, "a@x.com");
        assertThat(limiter.isBlocked(LOGIN_EMAIL, "a@x.com")).isFalse();

        limiter.hit(LOGIN_EMAIL, "a@x.com");
        assertThat(limiter.isBlocked(LOGIN_EMAIL, "a@x.com")).isTrue();
    }

    @Test
    void hitAvisaUmaVezSoQuandoOLimiteEhAtingido() {
        for (int i = 0; i < 4; i++) assertThat(limiter.hit(LOGIN_EMAIL, "a@x.com")).isFalse();
        assertThat(limiter.hit(LOGIN_EMAIL, "a@x.com")).isTrue();
        // Depois do limite, as tentativas seguintes não geram outro aviso.
        assertThat(limiter.hit(LOGIN_EMAIL, "a@x.com")).isFalse();
    }

    @Test
    void chavesERegrasNaoSeMisturam() {
        for (int i = 0; i < 5; i++) limiter.hit(LOGIN_EMAIL, "a@x.com");

        assertThat(limiter.isBlocked(LOGIN_EMAIL, "b@x.com")).isFalse();
        assertThat(limiter.isBlocked(REGISTER_IP, "a@x.com")).isFalse();
    }

    @Test
    void liberaQuandoAsTentativasSaemDaJanela() {
        for (int i = 0; i < 5; i++) limiter.hit(LOGIN_EMAIL, "a@x.com");
        clock.advance(Duration.ofMinutes(15).plusSeconds(1));

        assertThat(limiter.isBlocked(LOGIN_EMAIL, "a@x.com")).isFalse();
    }

    @Test
    void resetZeraAChave() {
        for (int i = 0; i < 5; i++) limiter.hit(LOGIN_EMAIL, "a@x.com");
        limiter.reset(LOGIN_EMAIL, "a@x.com");

        assertThat(limiter.isBlocked(LOGIN_EMAIL, "a@x.com")).isFalse();
    }

    @Test
    void limpezaRemoveChavesVencidasDaMemoria() {
        limiter.hit(LOGIN_EMAIL, "a@x.com");
        limiter.hit(LOGIN_EMAIL, "b@x.com");
        clock.advance(Duration.ofMinutes(10));
        limiter.hit(LOGIN_EMAIL, "c@x.com");
        clock.advance(Duration.ofMinutes(6));

        limiter.evictExpired();

        // a e b passaram de 15 min; c ainda está dentro da janela.
        assertThat(limiter.trackedKeys(LOGIN_EMAIL)).isEqualTo(1);
    }

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-11-12T12:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
