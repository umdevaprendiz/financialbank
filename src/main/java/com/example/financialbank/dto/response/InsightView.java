package com.example.financialbank.dto.response;

// Uma observação sobre os gastos do mês, em texto pronto para mostrar.
//   kind: TOP_CATEGORY, CATEGORY_UP, CATEGORY_DOWN, TERM_UP, NOT_WORTH_IT, PACE
//   tone: POSITIVE (boa notícia), NEGATIVE (atenção), NEUTRAL (informação)
public record InsightView(String kind, String tone, String title, String body) {}
