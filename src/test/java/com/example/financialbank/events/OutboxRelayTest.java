package com.example.financialbank.events;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxRelayTest {

    @Test
    void esperaEntreTentativasDobraAteCincoMinutos() {
        assertThat(OutboxRelay.backoff(1)).hasSeconds(2);
        assertThat(OutboxRelay.backoff(3)).hasSeconds(8);
        assertThat(OutboxRelay.backoff(8)).hasMinutes(4).hasSeconds(256);
        assertThat(OutboxRelay.backoff(9)).hasMinutes(5);
        assertThat(OutboxRelay.backoff(60)).hasMinutes(5);
    }
}
