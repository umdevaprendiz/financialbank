package com.example.financialbank.controller;

import com.example.financialbank.configuration.SecurityConfig;
import com.example.financialbank.configuration.TimeConfig;
import com.example.financialbank.enums.Role;
import com.example.financialbank.exception.BusinessException;
import com.example.financialbank.model.User;
import com.example.financialbank.security.RateLimiter;
import com.example.financialbank.security.SecurityAudit;
import com.example.financialbank.security.SessionRevoker;
import com.example.financialbank.service.AccountService;
import com.example.financialbank.service.UserService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Camada web com a configuração de segurança real (CSRF, CORS, sessão, limites).
// Não sobe banco: serviços que tocam o banco são mocks.
// A origem do CORS fica fixa aqui para o teste não depender do .env de quem roda.
@WebMvcTest(controllers = {AuthApiController.class, AuthController.class, AccountController.class},
        properties = "app.cors.allowed-origins=http://localhost:5173")
@Import({SecurityConfig.class, RateLimiter.class, SecurityAudit.class, TimeConfig.class})
class AuthSecurityWebTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;

    @MockitoBean
    private AuthenticationManager authenticationManager;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private SessionRevoker sessionRevoker;
    @MockitoBean
    private AccountService accountService;

    private record Csrf(String headerName, String token) {}

    // ---------- CSRF e sessão ----------

    @Test
    void requisicaoQueAlteraAlgoSemTokenCsrfEhRecusada() throws Exception {
        mvc.perform(post("/api/auth/login").with(ip("10.0.1.1"))
                .contentType(APPLICATION_JSON).content(loginBody("a@x.com", "gastos2026")))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("CSRF"));

        verifyNoInteractions(authenticationManager);
    }

    @Test
    void loginTrocaOIdDaSessaoEInvalidaOTokenCsrfDeAntes() throws Exception {
        User user = user(1L, "a@x.com");
        when(authenticationManager.authenticate(any()))
            .thenReturn(UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));

        MockHttpSession session = new MockHttpSession();
        Csrf before = fetchCsrf(session);
        String idBefore = session.getId();

        mvc.perform(post("/api/auth/login").session(session).with(ip("10.0.1.2"))
                .header(before.headerName(), before.token())
                .contentType(APPLICATION_JSON).content(loginBody("A@X.com", "gastos2026")))
            .andExpect(status().isOk());

        // Fixação de sessão: a sessão anônima ganhou um id novo ao virar sessão logada.
        assertThat(session.getId()).isNotEqualTo(idBefore);

        // O e-mail chega normalizado na autenticação.
        ArgumentCaptor<Authentication> captor = ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("a@x.com");

        // O token de antes do login não vale mais...
        mvc.perform(post("/api/auth/logout").session(session).header(before.headerName(), before.token()))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("CSRF"));

        // ...e com um token novo o logout funciona e encerra a sessão.
        Csrf after = fetchCsrf(session);
        mvc.perform(post("/api/auth/logout").session(session).header(after.headerName(), after.token()))
            .andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void rotaProtegidaSemSessaoResponde401EmJson() throws Exception {
        mvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error").exists());
    }

    // ---------- Limite de tentativas ----------

    @Test
    void bloqueiaOLoginDepoisDeCincoErrosNoMesmoEmail() throws Exception {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("senha errada"));

        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").with(csrf()).with(ip("10.0.2.1"))
                    .contentType(APPLICATION_JSON).content(loginBody("alvo@x.com", "errada123")))
                .andExpect(status().isUnauthorized());
        }

        // A sexta nem chega a testar a senha.
        mvc.perform(post("/api/auth/login").with(csrf()).with(ip("10.0.2.2"))
                .contentType(APPLICATION_JSON).content(loginBody("alvo@x.com", "certa2026")))
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.error").exists());
        verify(authenticationManager, times(5)).authenticate(any());
    }

    @Test
    void bloqueiaOLoginDeUmIpQueTestaMuitosEmails() throws Exception {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("senha errada"));

        for (int i = 0; i < 20; i++) {
            mvc.perform(post("/api/auth/login").with(csrf()).with(ip("10.0.3.1"))
                    .contentType(APPLICATION_JSON).content(loginBody("conta" + i + "@x.com", "errada123")))
                .andExpect(status().isUnauthorized());
        }

        mvc.perform(post("/api/auth/login").with(csrf()).with(ip("10.0.3.1"))
                .contentType(APPLICATION_JSON).content(loginBody("outra@x.com", "errada123")))
            .andExpect(status().isTooManyRequests());
    }

    @Test
    void limitaCadastrosPorIp() throws Exception {
        when(userService.registerUser(any())).thenReturn(user(8L, "x@x.com"));

        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/register").with(csrf()).with(ip("10.0.4.1"))
                    .contentType(APPLICATION_JSON).content(registerBody("n" + i + "@x.com", "gastos2026")))
                .andExpect(status().isCreated());
        }

        mvc.perform(post("/api/auth/register").with(csrf()).with(ip("10.0.4.1"))
                .contentType(APPLICATION_JSON).content(registerBody("n9@x.com", "gastos2026")))
            .andExpect(status().isTooManyRequests());
    }

    // ---------- Cadastro: só DTO, senha forte ----------

    @Test
    void cadastroDevolveSoDadosDaPropriaConta() throws Exception {
        User saved = user(7L, "novo@x.com");
        saved.setSenha("$2a$10$hashquenaopodevazar");
        when(userService.registerUser(any())).thenReturn(saved);

        mvc.perform(post("/api/auth/register").with(csrf()).with(ip("10.0.5.1"))
                .contentType(APPLICATION_JSON).content(registerBody("novo@x.com", "gastos2026")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(7))
            .andExpect(jsonPath("$.email").value("novo@x.com"))
            .andExpect(jsonPath("$.senha").doesNotExist())
            .andExpect(jsonPath("$.password").doesNotExist())
            .andExpect(jsonPath("$.role").doesNotExist())
            .andExpect(jsonPath("$.ativo").doesNotExist());
    }

    @Test
    void cadastroComSenhaFracaExplicaOMotivoNoCampo() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).with(ip("10.0.5.2"))
                .contentType(APPLICATION_JSON).content(registerBody("fraca@x.com", "12345678")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.senha").exists());

        verify(userService, never()).registerUser(any());
    }

    // ---------- Troca de senha ----------

    @Test
    void trocaDeSenhaDerrubaAsOutrasSessoesEPoupaAAtual() throws Exception {
        User me = user(3L, "eu@x.com");
        MockHttpSession session = new MockHttpSession();
        String currentId = session.getId();

        mvc.perform(put("/api/account/password").session(session).with(csrf()).with(authentication(auth(me)))
                .contentType(APPLICATION_JSON).content("{\"senhaAtual\":\"gastos2026\",\"novaSenha\":\"orcamento2027\"}"))
            .andExpect(status().isNoContent());

        verify(userService).changePassword(eq(3L), any());
        verify(sessionRevoker).revokeAllExcept("eu@x.com", currentId);
        assertThat(session.getId()).isNotEqualTo(currentId);
    }

    @Test
    void senhaAtualErradaNaoDerrubaNenhumaSessao() throws Exception {
        User me = user(4L, "eu2@x.com");
        doThrow(new BusinessException("Senha atual incorreta.")).when(userService).changePassword(eq(4L), any());

        mvc.perform(put("/api/account/password").with(csrf()).with(authentication(auth(me)))
                .contentType(APPLICATION_JSON).content("{\"senhaAtual\":\"chute1234\",\"novaSenha\":\"orcamento2027\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Senha atual incorreta."));

        verifyNoInteractions(sessionRevoker);
    }

    @Test
    void trocaDeSenhaExigeLogin() throws Exception {
        mvc.perform(put("/api/account/password").with(csrf())
                .contentType(APPLICATION_JSON).content("{\"senhaAtual\":\"gastos2026\",\"novaSenha\":\"orcamento2027\"}"))
            .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    // ---------- Limite de gravações por conta ----------

    @Test
    void muitasGravacoesSeguidasDaMesmaContaSaoFreadas() throws Exception {
        User me = user(50L, "script@x.com");
        for (int i = 0; i < 60; i++) {
            mvc.perform(put("/api/account/profile").with(csrf()).with(authentication(auth(me)))
                    .contentType(APPLICATION_JSON).content("{\"nome\":\"Nome " + i + "\"}"))
                .andExpect(status().isOk());
        }

        mvc.perform(put("/api/account/profile").with(csrf()).with(authentication(auth(me)))
                .contentType(APPLICATION_JSON).content("{\"nome\":\"Mais um\"}"))
            .andExpect(status().isTooManyRequests());

        // Leitura continua liberada, e outra conta não é afetada.
        mvc.perform(get("/api/account").with(authentication(auth(me)))).andExpect(status().isOk());
        mvc.perform(put("/api/account/profile").with(csrf()).with(authentication(auth(user(51L, "outra@x.com"))))
                .contentType(APPLICATION_JSON).content("{\"nome\":\"Outra\"}"))
            .andExpect(status().isOk());
    }

    // ---------- CORS ----------

    @Test
    void corsLiberaOFrontEOHeaderDoToken() throws Exception {
        mvc.perform(options("/api/auth/login")
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "content-type,x-csrf-token"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
            .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    void corsRecusaOutraOrigem() throws Exception {
        mvc.perform(options("/api/auth/login")
                .header("Origin", "https://site-malicioso.example")
                .header("Access-Control-Request-Method", "POST"))
            .andExpect(status().isForbidden());
    }

    // ---------- Erros do cliente não viram 500 ----------

    @Test
    void metodoErradoResponde405ComAllow() throws Exception {
        mvc.perform(get("/api/auth/login"))
            .andExpect(status().isMethodNotAllowed())
            .andExpect(header().exists("Allow"))
            .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void contentTypeErradoResponde415() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf()).with(ip("10.0.6.1"))
                .contentType("text/plain").content("email=a@x.com"))
            .andExpect(status().isUnsupportedMediaType())
            .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void senhaAcimaDe72BytesNoLoginEhSoCredencialErrada() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf()).with(ip("10.0.6.2"))
                .contentType(APPLICATION_JSON).content(loginBody("a@x.com", "x".repeat(100))))
            .andExpect(status().isUnauthorized());

        verifyNoInteractions(authenticationManager);
    }

    // ---------- helpers ----------

    private Csrf fetchCsrf(MockHttpSession session) throws Exception {
        String body = mvc.perform(get("/api/auth/csrf").session(session))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        JsonNode node = json.readTree(body);
        return new Csrf(node.get("headerName").asString(), node.get("token").asString());
    }

    private static RequestPostProcessor ip(String address) {
        return request -> {
            request.setRemoteAddr(address);
            return request;
        };
    }

    private static String loginBody(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private static String registerBody(String email, String senha) {
        return "{\"nome\":\"Pessoa\",\"dataNascimento\":\"2000-01-01\",\"email\":\"" + email + "\",\"senha\":\"" + senha
            + "\",\"aceitouTermos\":true}";
    }

    private static User user(Long id, String email) {
        User u = new User();
        u.setId(id);
        u.setEmail(email);
        u.setNome("Pessoa");
        u.setRole(Role.USER);
        u.setAtivo(true);
        return u;
    }

    private static UsernamePasswordAuthenticationToken auth(User u) {
        return UsernamePasswordAuthenticationToken.authenticated(u, null, u.getAuthorities());
    }
}
