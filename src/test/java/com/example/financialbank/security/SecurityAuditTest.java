package com.example.financialbank.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityAuditTest {

    @Test
    void emailSaiMascaradoNoLog() {
        assertThat(SecurityAudit.mask("Ana.Souza@Gmail.com")).isEqualTo("an***@gmail.com");
        assertThat(SecurityAudit.mask("a@x.com")).isEqualTo("a***@x.com");
        assertThat(SecurityAudit.mask("sem-arroba")).isEqualTo("***");
        assertThat(SecurityAudit.mask(null)).isEqualTo("-");
    }

    @Test
    void quebraDeLinhaNaoForjaOutraLinhaNoLog() {
        String forjado = "x@x.com\n2026-11-29 INFO Login userId=1";
        assertThat(SecurityAudit.clean(forjado)).doesNotContain("\n").startsWith("x@x.com_2026");
        assertThat(SecurityAudit.clean("a".repeat(500))).hasSize(123);
    }
}
