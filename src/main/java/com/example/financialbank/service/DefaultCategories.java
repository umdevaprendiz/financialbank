package com.example.financialbank.service;

import com.example.financialbank.enums.CategoryIcon;

import java.util.List;

// Categorias que toda conta nova ganha (a migration V6 deu as mesmas para quem já existia).
// As palavras-chave alimentam a sugestão de categoria enquanto a pessoa ainda não tem
// histórico: "uber" sugere Transporte. Ficam sem acento e em minúsculas, como o texto
// depois de normalizado (CategoryService.normalize).
// As cores são a paleta categórica validada para o fundo escuro do app (separação para
// daltonismo e contraste); "Outros" fica num cinza neutro, como todo grupo de "resto".
// O front oferece as mesmas cores para as categorias que a pessoa criar.
final class DefaultCategories {

    record Definition(String name, String color, CategoryIcon icon, List<String> keywords) {}

    static final List<Definition> ALL = List.of(
        new Definition("Alimentação", "#338CED", CategoryIcon.FOOD, List.of(
            "mercado", "supermercado", "ifood", "delivery", "restaurante", "almoco", "jantar", "lanche",
            "padaria", "cafe", "acougue", "feira", "hortifruti", "pizza", "hamburguer", "rappi", "comida")),
        new Definition("Transporte", "#E76624", CategoryIcon.TRANSPORT, List.of(
            "uber", "99", "taxi", "onibus", "metro", "trem", "gasolina", "combustivel", "etanol",
            "estacionamento", "pedagio", "posto", "brt", "passagem", "bilhete")),
        new Definition("Moradia", "#00A888", CategoryIcon.HOME, List.of(
            "aluguel", "condominio", "luz", "energia", "agua", "gas", "iptu", "internet", "reforma",
            "faxina", "diarista", "moveis")),
        new Definition("Lazer", "#D28E05", CategoryIcon.FUN, List.of(
            "cinema", "bar", "show", "festa", "viagem", "passeio", "jogo", "balada", "ingresso", "teatro",
            "parque", "cerveja")),
        new Definition("Saúde", "#E24D8B", CategoryIcon.HEALTH, List.of(
            "farmacia", "remedio", "medico", "consulta", "exame", "dentista", "academia", "plano",
            "hospital", "psicologo", "terapia", "drogaria")),
        new Definition("Assinaturas", "#0AAC23", CategoryIcon.SUBSCRIPTION, List.of(
            "netflix", "spotify", "prime", "disney", "hbo", "youtube", "deezer", "icloud",
            "assinatura", "globoplay", "chatgpt")),
        new Definition("Educação", "#9887EF", CategoryIcon.EDUCATION, List.of(
            "curso", "livro", "faculdade", "escola", "mensalidade", "material", "apostila", "udemy",
            "alura", "ingles")),
        new Definition("Outros", "#8A90A0", CategoryIcon.OTHER, List.of())
    );

    private DefaultCategories() {
    }
}
