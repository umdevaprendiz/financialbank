package com.example.financialbank.integration;

import com.example.financialbank.enums.PaymentMethod;
import com.example.financialbank.enums.Role;
import com.example.financialbank.model.ExpenseEntry;
import com.example.financialbank.model.User;
import com.example.financialbank.repository.ExpenseEntryRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Fluxo real contra o MySQL (o mesmo que o CI sobe): migrations, consultas JPQL,
// sessão no banco (Spring Session JDBC) e exclusão em cascata.
class FinanceFlowIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private ExpenseEntryRepository expenses;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void cadastroLoginRendaGastosEResumoDoMes() throws Exception {
        String email = register();
        Cookie session = login(email);

        mvc.perform(authed(put("/api/finance/income"), session).content("{\"averageIncome\": 5000}"))
            .andExpect(status().isOk());

        mvc.perform(authed(post("/api/finance/expenses"), session)
                .content("{\"amount\": 120.50, \"paymentMethod\": \"PIX\", \"description\": \"  Mercado  \", \"worthIt\": true}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.description").value("Mercado"));
        mvc.perform(authed(post("/api/finance/expenses"), session)
                .content("{\"amount\": 79.50, \"paymentMethod\": \"CARTAO\", \"description\": \"\", \"worthIt\": false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.description").doesNotExist());

        mvc.perform(get("/api/finance/summary").cookie(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalSpent").value(200.00))
            .andExpect(jsonPath("$.remaining").value(4800.00))
            .andExpect(jsonPath("$.percentOfIncomeSpent").value(4.00))
            .andExpect(jsonPath("$.byMethod[0].method").value("PIX"))
            .andExpect(jsonPath("$.byMethod[0].total").value(120.50))
            .andExpect(jsonPath("$.byMethod[0].count").value(1))
            .andExpect(jsonPath("$.byMethod[1].method").value("CARTAO"));

        // Mais recente primeiro.
        mvc.perform(get("/api/finance/expenses").cookie(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items.length()").value(2))
            .andExpect(jsonPath("$.totalItems").value(2))
            .andExpect(jsonPath("$.items[0].amount").value(79.50));

        mvc.perform(get("/api/finance/expenses?worthIt=false").cookie(session))
            .andExpect(jsonPath("$.items.length()").value(1));
    }

    @Test
    void valorComMaisDeDuasCasasDecimaisEhRecusado() throws Exception {
        Cookie session = login(register());

        mvc.perform(authed(post("/api/finance/expenses"), session)
                .content("{\"amount\": 10.555, \"paymentMethod\": \"PIX\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.amount").exists());
    }

    @Test
    void cadastroSemAceitarOsTermosEhRecusado() throws Exception {
        String body = registerBody("sem-aceite-" + java.util.UUID.randomUUID() + "@teste.com")
            .replace("\"aceitouTermos\":true", "\"aceitouTermos\":false");
        mvc.perform(post("/api/auth/register").with(csrf()).with(newIp()).contentType(APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.aceitouTermos").value("É preciso aceitar os Termos de Uso e a Política de Privacidade."));
    }

    @Test
    void cadastroComEmailRepetidoEhRecusadoSemErroInterno() throws Exception {
        String email = register();

        mvc.perform(post("/api/auth/register").with(csrf()).with(newIp())
                .contentType(APPLICATION_JSON).content(registerBody(email.toUpperCase())))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Email já cadastrado."));
    }

    @Test
    void adminExcluiUsuarioComGastosERendaEOsDadosSaemJunto() throws Exception {
        String alvoEmail = register();
        Cookie alvo = login(alvoEmail);
        mvc.perform(authed(put("/api/finance/income"), alvo).content("{\"averageIncome\": 3000}"))
            .andExpect(status().isOk());
        mvc.perform(authed(post("/api/finance/expenses"), alvo).content("{\"amount\": 50, \"paymentMethod\": \"PIX\"}"))
            .andExpect(status().isOk());
        Long alvoId = users.findByEmail(alvoEmail).orElseThrow().getId();

        String adminEmail = register();
        User admin = users.findByEmail(adminEmail).orElseThrow();
        admin.setRole(Role.ADMIN);
        users.save(admin);
        Cookie adminSession = login(adminEmail);

        // O front usa isto para mostrar o menu de admin só a quem é admin.
        mvc.perform(get("/api/auth/me").cookie(adminSession)).andExpect(jsonPath("$.admin").value(true));
        mvc.perform(get("/api/auth/me").cookie(alvo)).andExpect(jsonPath("$.admin").value(false));

        // Antes da V4 isto era 500: as chaves estrangeiras impediam apagar o usuário.
        mvc.perform(delete("/api/admin/users/" + alvoId).with(csrf()).cookie(adminSession))
            .andExpect(status().isNoContent());

        assertThat(users.findById(alvoId)).isEmpty();
        assertThat(count("expense_entries", alvoId)).isZero();
        assertThat(count("income_settings", alvoId)).isZero();
        assertThat(count("categories", alvoId)).isZero();

        // A sessão do usuário excluído deixou de valer.
        mvc.perform(get("/api/finance/summary").cookie(alvo))
            .andExpect(status().isUnauthorized());

        // E o admin não consegue excluir nem bloquear a si mesmo.
        mvc.perform(delete("/api/admin/users/" + admin.getId()).with(csrf()).cookie(adminSession))
            .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/admin/users/" + admin.getId() + "/bloquear").with(csrf()).cookie(adminSession))
            .andExpect(status().isBadRequest());
    }

    @Test
    void rotaDeAdminEhNegadaParaUsuarioComum() throws Exception {
        Cookie session = login(register());

        mvc.perform(get("/api/admin/users").cookie(session))
            .andExpect(status().isForbidden());
    }

    @Test
    void idNaoNumericoNaRotaResponde400() throws Exception {
        String adminEmail = register();
        User admin = users.findByEmail(adminEmail).orElseThrow();
        admin.setRole(Role.ADMIN);
        users.save(admin);
        Cookie session = login(adminEmail);

        mvc.perform(get("/api/admin/users/abc").cookie(session))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void periodoDoMesIncluiOUltimoInstanteENaoContaGastoDuasVezes() throws Exception {
        String email = register();
        User user = users.findByEmail(email).orElseThrow();

        saveExpense(user, "10.00", LocalDateTime.of(2026, 1, 31, 23, 59, 59, 900_000_000));
        saveExpense(user, "25.00", LocalDateTime.of(2026, 2, 1, 0, 0));

        LocalDateTime jan = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime feb = LocalDateTime.of(2026, 2, 1, 0, 0);
        LocalDateTime mar = LocalDateTime.of(2026, 3, 1, 0, 0);

        assertThat(expenses.sumAmount(user.getId(), jan, feb)).isEqualByComparingTo("10.00");
        assertThat(expenses.sumAmount(user.getId(), feb, mar)).isEqualByComparingTo("25.00");
    }

    @Test
    void documentacaoDaApiListaAsRotasEmDesenvolvimento() throws Exception {
        mvc.perform(get("/api/docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.info.title").value("FinancialBank API"))
            .andExpect(jsonPath("$.paths['/api/finance/expenses']").exists())
            .andExpect(jsonPath("$.paths['/api/notifications/stream']").exists());
    }

    @Test
    void todaRespostaLevaUmRequestIdEAceitaODoProxy() throws Exception {
        mvc.perform(get("/api/auth/csrf"))
            .andExpect(header().exists("X-Request-Id"));
        mvc.perform(get("/api/auth/csrf").header("X-Request-Id", "abc123-do-nginx"))
            .andExpect(header().string("X-Request-Id", "abc123-do-nginx"));
        // Texto arbitrário vindo do cliente não entra no log: vira um id novo.
        mvc.perform(get("/api/auth/csrf").header("X-Request-Id", "id falso com espacos e {chaves}"))
            .andExpect(header().string("X-Request-Id", org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("falso"))));
    }

    @Test
    void healthCheckRespondeSemDetalhes() throws Exception {
        mvc.perform(get("/actuator/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"))
            .andExpect(jsonPath("$.components").doesNotExist());
        mvc.perform(get("/actuator/health/readiness"))
            .andExpect(status().isOk());
    }

    // ---------- helpers ----------

    private void saveExpense(User user, String amount, LocalDateTime when) {
        ExpenseEntry e = new ExpenseEntry();
        e.setUser(user);
        e.setAmount(new BigDecimal(amount));
        e.setPaymentMethod(PaymentMethod.PIX);
        e.setDateCreation(when);
        expenses.save(e);
    }

    private long count(String table, Long userId) {
        Long n = jdbc.queryForObject("select count(*) from " + table + " where user_id = ?", Long.class, userId);
        return n == null ? 0 : n;
    }
}
