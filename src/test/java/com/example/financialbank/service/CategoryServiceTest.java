package com.example.financialbank.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryServiceTest {

    @Test
    void normalizaSemAcentoEmMinusculasESoPalavras() {
        assertThat(CategoryService.normalize("  Café da MANHÃ!! (padaria) ")).isEqualTo("cafe da manha padaria");
        assertThat(CategoryService.normalize("Ônibus/Metrô")).isEqualTo("onibus metro");
    }

    @Test
    void palavrasChaveDasCategoriasPadraoJaEstaoNormalizadas() {
        DefaultCategories.ALL.forEach(d -> d.keywords()
            .forEach(k -> assertThat(CategoryService.normalize(k)).as(d.name() + ": " + k).isEqualTo(k)));
    }
}
