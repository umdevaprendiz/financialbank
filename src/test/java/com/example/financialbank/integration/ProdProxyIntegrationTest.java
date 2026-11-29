package com.example.financialbank.integration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

// Perfil prod num Tomcat de verdade (não MockMvc), porque o que se testa aqui é o
// tratamento de X-Forwarded-For feito pelo próprio Tomcat atrás do proxy.
// O teste conecta de 127.0.0.1, que conta como proxy interno, igual ao nginx no compose.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"APP_CORS_ALLOWED_ORIGINS=http://localhost:8081", "APP_COOKIE_SECURE=false"})
@ActiveProfiles("prod")
class ProdProxyIntegrationTest {

    @LocalServerPort
    private int port;

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void ipInventadoNoInicioDoXForwardedForNaoFuraOLimiteDeLoginPorIp() throws Exception {
        Session session = openSession();

        // O nginx acrescenta o IP real no fim; o que vem antes foi o cliente que escreveu.
        // Cada tentativa "inventa" um IP diferente, mas o IP real (198.51.100.7) é sempre o mesmo.
        for (int i = 0; i < 20; i++) {
            HttpResponse<String> res = login(session, "203.0.113." + i + ", 198.51.100.7", "naoexiste" + i + "@x.com");
            assertThat(res.statusCode()).isEqualTo(401);
        }

        HttpResponse<String> blocked = login(session, "203.0.113.200, 198.51.100.7", "outro@x.com");
        assertThat(blocked.statusCode()).isEqualTo(429);

        // Outro IP real continua podendo tentar.
        HttpResponse<String> otherClient = login(session, "198.51.100.8", "outro@x.com");
        assertThat(otherClient.statusCode()).isEqualTo(401);
    }

    @Test
    void documentacaoDaApiNaoExisteEmProducao() throws Exception {
        assertThat(send(HttpRequest.newBuilder(uri("/api/docs")).GET().build()).statusCode()).isNotEqualTo(200);
        assertThat(send(HttpRequest.newBuilder(uri("/api/docs/ui")).GET().build()).statusCode()).isNotEqualTo(200);
    }

    @Test
    void soOHealthDoActuatorFicaExposto() throws Exception {
        assertThat(send(HttpRequest.newBuilder(uri("/actuator/health")).GET().build()).statusCode()).isEqualTo(200);
        // Os demais endpoints do actuator não existem para fora (sem sessão: 401; nunca 200).
        assertThat(send(HttpRequest.newBuilder(uri("/actuator/env")).GET().build()).statusCode()).isNotEqualTo(200);
    }

    // ---------- helpers ----------

    private record Session(String cookie, String headerName, String token) {}

    private Session openSession() throws Exception {
        HttpResponse<String> res = send(HttpRequest.newBuilder(uri("/api/auth/csrf")).GET().build());
        assertThat(res.statusCode()).isEqualTo(200);
        String cookie = res.headers().firstValue("Set-Cookie").orElseThrow().split(";", 2)[0];
        JsonNode body = json.readTree(res.body());
        return new Session(cookie, body.get("headerName").asString(), body.get("token").asString());
    }

    private HttpResponse<String> login(Session s, String forwardedFor, String email) throws Exception {
        return send(HttpRequest.newBuilder(uri("/api/auth/login"))
            .header("Content-Type", "application/json")
            .header("Cookie", s.cookie())
            .header(s.headerName(), s.token())
            .header("X-Forwarded-For", forwardedFor)
            .POST(HttpRequest.BodyPublishers.ofString("{\"email\":\"" + email + "\",\"password\":\"errada123\"}"))
            .build());
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }
}
