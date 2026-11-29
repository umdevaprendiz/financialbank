package com.example.financialbank.integration;

import com.example.financialbank.events.OutboxRelay;
import com.example.financialbank.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Base dos testes de integração: sobem a API inteira contra o MySQL (o mesmo que o CI sobe),
// com sessão no banco (Spring Session JDBC) e o cookie SESSION indo e voltando como no navegador.
// Cada teste cria os próprios usuários e eles são apagados no fim (os dados saem em cascata).
@SpringBootTest
@AutoConfigureMockMvc
abstract class IntegrationTestSupport {

    // Estático e compartilhado entre as classes: o contexto do Spring (e o limitador por IP)
    // é reaproveitado entre elas, então cada cadastro/login precisa de um IP que ninguém usou.
    private static final AtomicInteger IP_SEQ = new AtomicInteger(1);
    static final String PASSWORD = "gastos2026";
    // Mesmo fuso do app (app.time-zone), para "mês atual" bater com o da API.
    static final ZoneId APP_ZONE = ZoneId.of("America/Sao_Paulo");

    @Autowired
    MockMvc mvc;
    @Autowired
    UserRepository users;
    @Autowired
    ObjectMapper json;
    @Autowired
    OutboxRelay outboxRelay;

    private final List<String> createdEmails = new ArrayList<>();

    @AfterEach
    void deleteCreatedUsers() {
        createdEmails.forEach(email -> users.findByEmail(email).ifPresent(users::delete));
    }

    String register() throws Exception {
        String email = "it-" + UUID.randomUUID() + "@teste.com";
        createdEmails.add(email);
        mvc.perform(post("/api/auth/register").with(csrf()).with(newIp())
                .contentType(APPLICATION_JSON).content(registerBody(email)))
            .andExpect(status().isCreated());
        return email;
    }

    Cookie login(String email) throws Exception {
        Cookie cookie = mvc.perform(post("/api/auth/login").with(csrf()).with(newIp())
                .contentType(APPLICATION_JSON).content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getCookie("SESSION");
        assertThat(cookie).isNotNull();
        return cookie;
    }

    Cookie newUserSession() throws Exception {
        return login(register());
    }

    static MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder builder, Cookie session) {
        return builder.with(csrf()).cookie(session).contentType(APPLICATION_JSON);
    }

    // Cada cadastro/login sai de um IP diferente para não esbarrar no limite por IP.
    static RequestPostProcessor newIp() {
        int n = IP_SEQ.getAndIncrement();
        return request -> {
            request.setRemoteAddr("10.99." + (n / 250) + "." + (n % 250 + 1));
            return request;
        };
    }

    static String registerBody(String email) {
        return "{\"nome\":\"Pessoa Teste\",\"dataNascimento\":\"1995-05-05\",\"email\":\"" + email
            + "\",\"senha\":\"" + PASSWORD + "\",\"aceitouTermos\":true}";
    }

    // Entrega agora os eventos que estão no outbox (transporte local), sem esperar o agendador.
    void processEvents() {
        outboxRelay.relayPending();
    }

    static YearMonth currentMonth() {
        return YearMonth.now(APP_ZONE);
    }

    JsonNode body(org.springframework.test.web.servlet.ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }
}
