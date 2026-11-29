package com.example.financialbank.integration;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Página "Conta": perfil, cópia dos dados e exclusão da conta (LGPD).
class AccountIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void nomeTrocadoApareceNoMeSemPrecisarEntrarDeNovo() throws Exception {
        Cookie session = newUserSession();

        mvc.perform(authed(put("/api/account/profile"), session).content("{\"nome\": \"  Nome Novo  \"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Nome Novo"));
        mvc.perform(get("/api/auth/me").cookie(session))
            .andExpect(jsonPath("$.nome").value("Nome Novo"));

        mvc.perform(authed(put("/api/account/profile"), session).content("{\"nome\": \"   \"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void copiaDosDadosTrazGastosECategoriasESemSenha() throws Exception {
        Cookie session = newUserSession();
        mvc.perform(authed(put("/api/finance/income"), session).content("{\"averageIncome\": 4200}"))
            .andExpect(status().isOk());
        mvc.perform(authed(post("/api/finance/expenses"), session)
                .content("{\"amount\": 33.30, \"paymentMethod\": \"PIX\", \"description\": \"Farmácia\"}"))
            .andExpect(status().isOk());

        MvcResult result = mvc.perform(get("/api/account/export").cookie(session))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition", containsString("attachment")))
            .andExpect(header().string("Content-Disposition", containsString(".json")))
            .andExpect(jsonPath("$.profile.nome").value("Pessoa Teste"))
            .andExpect(jsonPath("$.averageIncome").value(4200.00))
            .andExpect(jsonPath("$.categories.length()").value(8))
            .andExpect(jsonPath("$.expenses.length()").value(1))
            .andExpect(jsonPath("$.expenses[0].description").value("Farmácia"))
            .andReturn();

        String json = result.getResponse().getContentAsString().toLowerCase();
        assertThat(json).doesNotContain("senha").doesNotContain("password").doesNotContain("$2a$");
    }

    @Test
    void excluirContaPedeASenhaEApagaTudoESaiDeTodosOsAparelhos() throws Exception {
        String email = register();
        Cookie aqui = login(email);
        Cookie outroAparelho = login(email);
        Long id = users.findByEmail(email).orElseThrow().getId();
        mvc.perform(authed(post("/api/finance/expenses"), aqui).content("{\"amount\": 10, \"paymentMethod\": \"PIX\"}"))
            .andExpect(status().isOk());

        mvc.perform(authed(delete("/api/account"), aqui).content("{\"senha\": \"errada123\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Senha incorreta."));
        assertThat(users.findById(id)).isPresent();

        mvc.perform(authed(delete("/api/account"), aqui).content("{\"senha\": \"" + PASSWORD + "\"}"))
            .andExpect(status().isNoContent());

        assertThat(users.findById(id)).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from expense_entries where user_id = ?", Long.class, id)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from categories where user_id = ?", Long.class, id)).isZero();
        // Os eventos (com id e valores da pessoa) não têm FK para users: saem à parte.
        assertThat(jdbc.queryForObject("select count(*) from outbox_events where user_id = ?", Long.class, id)).isZero();
        mvc.perform(get("/api/finance/summary").cookie(aqui)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/finance/summary").cookie(outroAparelho)).andExpect(status().isUnauthorized());
    }
}
