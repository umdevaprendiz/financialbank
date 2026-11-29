package com.example.financialbank.integration;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Gastos com categoria, data escolhida, edição, exclusão, filtros e resumo de qualquer mês.
class ExpenseAndCategoryIntegrationTest extends IntegrationTestSupport {

    @Test
    void cadastroJaVemComAsCategoriasPadrao() throws Exception {
        Cookie session = newUserSession();

        mvc.perform(get("/api/finance/categories").cookie(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(8))
            .andExpect(jsonPath("$[0].name").value("Alimentação"))
            .andExpect(jsonPath("$[0].icon").value("FOOD"))
            .andExpect(jsonPath("$[7].name").value("Outros"));
    }

    @Test
    void editarEApagarSoFuncionaNoProprioGasto() throws Exception {
        Cookie dono = newUserSession();
        Cookie outro = newUserSession();
        long alimentacao = categoryId(dono, "Alimentação");
        long id = addExpense(dono, "{\"amount\": 30, \"paymentMethod\": \"PIX\", \"description\": \"Mercado\"}");

        // Para outra pessoa, o gasto "não existe".
        mvc.perform(authed(put("/api/finance/expenses/" + id), outro)
                .content("{\"amount\": 1, \"paymentMethod\": \"PIX\"}"))
            .andExpect(status().isNotFound());
        mvc.perform(authed(delete("/api/finance/expenses/" + id), outro))
            .andExpect(status().isNotFound());

        String ontem = LocalDate.now(APP_ZONE).minusDays(1).toString();
        mvc.perform(authed(put("/api/finance/expenses/" + id), dono)
                .content("{\"amount\": 45.90, \"paymentMethod\": \"CARTAO\", \"description\": \"Mercado do mês\","
                    + " \"categoryId\": " + alimentacao + ", \"date\": \"" + ontem + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.amount").value(45.90))
            .andExpect(jsonPath("$.paymentMethod").value("CARTAO"))
            .andExpect(jsonPath("$.category.name").value("Alimentação"))
            .andExpect(jsonPath("$.dateCreation").value(org.hamcrest.Matchers.startsWith(ontem)));

        mvc.perform(authed(delete("/api/finance/expenses/" + id), dono))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/finance/expenses").cookie(dono))
            .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void dataNoFuturoECategoriaDeOutraPessoaSaoRecusadas() throws Exception {
        Cookie dono = newUserSession();
        Cookie outro = newUserSession();
        long categoriaDoOutro = categoryId(outro, "Lazer");
        String amanha = LocalDate.now(APP_ZONE).plusDays(1).toString();

        mvc.perform(authed(post("/api/finance/expenses"), dono)
                .content("{\"amount\": 10, \"paymentMethod\": \"PIX\", \"date\": \"" + amanha + "\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("A data do gasto não pode ser no futuro."));

        mvc.perform(authed(post("/api/finance/expenses"), dono)
                .content("{\"amount\": 10, \"paymentMethod\": \"PIX\", \"categoryId\": " + categoriaDoOutro + "}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Categoria inválida."));
    }

    @Test
    void historicoFiltraPorMesCategoriaTextoEPagina() throws Exception {
        Cookie session = newUserSession();
        long transporte = categoryId(session, "Transporte");
        YearMonth mesPassado = currentMonth().minusMonths(1);

        addExpense(session, "{\"amount\": 12, \"paymentMethod\": \"PIX\", \"description\": \"Café da manhã\"}");
        addExpense(session, "{\"amount\": 20, \"paymentMethod\": \"PIX\", \"description\": \"Uber\", \"categoryId\": " + transporte + "}");
        addExpense(session, "{\"amount\": 25, \"paymentMethod\": \"CARTAO\", \"description\": \"Uber volta\", \"categoryId\": "
            + transporte + ", \"worthIt\": false}");
        addExpense(session, "{\"amount\": 99, \"paymentMethod\": \"BOLETO\", \"description\": \"Conta antiga\", \"date\": \""
            + mesPassado.atDay(1) + "\"}");

        mvc.perform(get("/api/finance/expenses?month=" + mesPassado).cookie(session))
            .andExpect(jsonPath("$.totalItems").value(1))
            .andExpect(jsonPath("$.items[0].description").value("Conta antiga"));
        mvc.perform(get("/api/finance/expenses?month=" + currentMonth() + "&category=" + transporte).cookie(session))
            .andExpect(jsonPath("$.totalItems").value(2));
        mvc.perform(get("/api/finance/expenses?category=none").cookie(session))
            .andExpect(jsonPath("$.totalItems").value(2));
        mvc.perform(get("/api/finance/expenses?method=CARTAO&worthIt=false").cookie(session))
            .andExpect(jsonPath("$.totalItems").value(1));
        // Busca sem acento acha "Café" (collation da coluna).
        mvc.perform(get("/api/finance/expenses?q=cafe").cookie(session))
            .andExpect(jsonPath("$.totalItems").value(1));

        mvc.perform(get("/api/finance/expenses?size=3").cookie(session))
            .andExpect(jsonPath("$.items.length()").value(3))
            .andExpect(jsonPath("$.totalPages").value(2))
            .andExpect(jsonPath("$.hasNext").value(true));
        mvc.perform(get("/api/finance/expenses?size=3&page=1").cookie(session))
            .andExpect(jsonPath("$.items.length()").value(1))
            .andExpect(jsonPath("$.hasNext").value(false));

        mvc.perform(get("/api/finance/expenses?size=500").cookie(session)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/finance/expenses?month=2026-13").cookie(session)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/finance/expenses?category=abc").cookie(session)).andExpect(status().isBadRequest());
    }

    @Test
    void resumoDeUmMesAnteriorTrazCategoriasEUmItemPorDia() throws Exception {
        Cookie session = newUserSession();
        long lazer = categoryId(session, "Lazer");
        YearMonth mesPassado = currentMonth().minusMonths(1);
        String dia3 = mesPassado.atDay(3).toString();

        addExpense(session, "{\"amount\": 50, \"paymentMethod\": \"PIX\", \"categoryId\": " + lazer + ", \"date\": \"" + dia3 + "\"}");
        addExpense(session, "{\"amount\": 30, \"paymentMethod\": \"PIX\", \"categoryId\": " + lazer + ", \"date\": \"" + dia3
            + "\", \"worthIt\": false}");
        addExpense(session, "{\"amount\": 20, \"paymentMethod\": \"DINHEIRO\", \"date\": \"" + mesPassado.atDay(10) + "\"}");

        mvc.perform(get("/api/finance/summary?month=" + mesPassado).cookie(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.month").value(mesPassado.toString()))
            .andExpect(jsonPath("$.currentMonth").value(false))
            .andExpect(jsonPath("$.totalSpent").value(100.00))
            .andExpect(jsonPath("$.count").value(3))
            .andExpect(jsonPath("$.notWorthItTotal").value(30.00))
            .andExpect(jsonPath("$.notWorthItCount").value(1))
            .andExpect(jsonPath("$.projectedTotal").doesNotExist())
            .andExpect(jsonPath("$.byCategory[0].name").value("Lazer"))
            .andExpect(jsonPath("$.byCategory[0].total").value(80.00))
            .andExpect(jsonPath("$.byCategory[1].categoryId").doesNotExist())
            .andExpect(jsonPath("$.daily.length()").value(mesPassado.lengthOfMonth()))
            .andExpect(jsonPath("$.daily[2].total").value(80.00))
            .andExpect(jsonPath("$.daily[0].total").value(0));

        // Mês atual: projeção no ritmo de hoje e um item por dia só até hoje.
        JsonNode atual = body(mvc.perform(get("/api/finance/summary").cookie(session)).andExpect(status().isOk()));
        assertThat(atual.get("currentMonth").asBoolean()).isTrue();
        assertThat(atual.get("projectedTotal").isNull()).isFalse();
        assertThat(atual.get("daily").size()).isEqualTo(LocalDate.now(APP_ZONE).getDayOfMonth());
        assertThat(atual.get("previousMonthTotal").decimalValue()).isEqualByComparingTo("100");
    }

    @Test
    void sugestaoDeCategoriaAprendeComOHistorico() throws Exception {
        Cookie session = newUserSession();
        long lazer = categoryId(session, "Lazer");

        // Sem histórico: palavra-chave das categorias padrão.
        mvc.perform(get("/api/finance/categories/suggestion").param("description", "Uber pro centro").cookie(session))
            .andExpect(jsonPath("$.category.name").value("Transporte"));
        mvc.perform(get("/api/finance/categories/suggestion").param("description", "xyz").cookie(session))
            .andExpect(jsonPath("$.category").doesNotExist());

        // A pessoa decidiu que padaria é Lazer: o histórico dela vale mais que a palavra-chave.
        addExpense(session, "{\"amount\": 9, \"paymentMethod\": \"PIX\", \"description\": \"Padaria do João\", \"categoryId\": " + lazer + "}");
        mvc.perform(get("/api/finance/categories/suggestion").param("description", "padaria do joao").cookie(session))
            .andExpect(jsonPath("$.category.name").value("Lazer"));
        mvc.perform(get("/api/finance/categories/suggestion").param("description", "Padaria nova").cookie(session))
            .andExpect(jsonPath("$.category.name").value("Lazer"));
    }

    @Test
    void criarEditarEApagarCategoria() throws Exception {
        Cookie session = newUserSession();

        // "saude" já existe como "Saúde": o índice único ignora acento e maiúscula.
        mvc.perform(authed(post("/api/finance/categories"), session)
                .content("{\"name\": \"saude\", \"color\": \"#112233\", \"icon\": \"HEALTH\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Já existe uma categoria com esse nome."));
        mvc.perform(authed(post("/api/finance/categories"), session)
                .content("{\"name\": \"Pets\", \"color\": \"azul\", \"icon\": \"PET\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.color").exists());

        JsonNode pets = body(mvc.perform(authed(post("/api/finance/categories"), session)
                .content("{\"name\": \" Pets \", \"color\": \"#aabbcc\", \"icon\": \"PET\"}"))
            .andExpect(status().isCreated()));
        long petsId = pets.get("id").asLong();
        assertThat(pets.get("name").asString()).isEqualTo("Pets");
        assertThat(pets.get("color").asString()).isEqualTo("#AABBCC");

        mvc.perform(authed(put("/api/finance/categories/" + petsId), session)
                .content("{\"name\": \"Bichos\", \"color\": \"#AABBCC\", \"icon\": \"PET\"}"))
            .andExpect(jsonPath("$.name").value("Bichos"));

        // Apagar levando os gastos para outra categoria.
        long outros = categoryId(session, "Outros");
        long gasto = addExpense(session, "{\"amount\": 80, \"paymentMethod\": \"PIX\", \"categoryId\": " + petsId + "}");
        mvc.perform(authed(delete("/api/finance/categories/" + petsId + "?moveTo=" + outros), session))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/finance/expenses").cookie(session))
            .andExpect(jsonPath("$.items[0].id").value(gasto))
            .andExpect(jsonPath("$.items[0].category.name").value("Outros"));

        // Apagar sem destino: o gasto fica sem categoria, não some.
        mvc.perform(authed(delete("/api/finance/categories/" + outros), session))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/finance/expenses").cookie(session))
            .andExpect(jsonPath("$.totalItems").value(1))
            .andExpect(jsonPath("$.items[0].category").doesNotExist());

        // Categoria de outra pessoa: 404.
        Cookie outro = newUserSession();
        mvc.perform(authed(delete("/api/finance/categories/" + categoryId(session, "Lazer")), outro))
            .andExpect(status().isNotFound());
    }

    // ---------- helpers ----------

    private long addExpense(Cookie session, String body) throws Exception {
        return body(mvc.perform(authed(post("/api/finance/expenses"), session).content(body))
            .andExpect(status().isOk())).get("id").asLong();
    }

    private long categoryId(Cookie session, String name) throws Exception {
        for (JsonNode c : body(mvc.perform(get("/api/finance/categories").cookie(session)))) {
            if (c.get("name").asString().equals(name)) return c.get("id").asLong();
        }
        throw new AssertionError("Categoria não encontrada: " + name);
    }
}
