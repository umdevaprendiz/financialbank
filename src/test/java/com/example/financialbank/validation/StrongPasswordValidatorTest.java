package com.example.financialbank.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class StrongPasswordValidatorTest {

    private final StrongPasswordValidator validator = new StrongPasswordValidator();

    @ParameterizedTest
    @ValueSource(strings = {"gastos2026", "Orçamento9", "minha senha 1", "a1234567"})
    void aceitaSenhasQueSeguemARegra(String senha) {
        assertThat(validator.isValid(senha, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "abc123",          // curta
        "somenteletras",   // sem número
        "1234567890",      // sem letra
        "Senha123",        // comum (ignora maiúsculas)
        "admin123"         // comum
    })
    void recusaSenhasFracas(String senha) {
        assertThat(validator.isValid(senha, null)).isFalse();
    }

    @Test
    void recusaMaisDe72BytesMesmoComMenosDe72Caracteres() {
        // "ç" ocupa 2 bytes em UTF-8: 40 × 2 = 80 bytes, só 41 caracteres.
        String senha = "ç".repeat(40) + "1";
        assertThat(senha.length()).isLessThan(72);
        assertThat(validator.isValid(senha, null)).isFalse();
    }

    @Test
    void nuloEVazioFicamParaONotBlank() {
        assertThat(validator.isValid(null, null)).isTrue();
        assertThat(validator.isValid("", null)).isTrue();
    }
}
