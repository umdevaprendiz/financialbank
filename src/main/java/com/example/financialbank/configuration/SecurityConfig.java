package com.example.financialbank.configuration;

import com.example.financialbank.model.User;
import com.example.financialbank.security.SecurityAudit;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import static com.example.financialbank.enums.Role.ADMIN;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final UserDetailsService userDetailsService;
    private final List<String> allowedOrigins;
    private final SecurityAudit audit;

    public SecurityConfig(UserDetailsService userDetailsService,
                          @Value("${app.cors.allowed-origins}") String[] allowedOrigins,
                          SecurityAudit audit) {
        this.userDetailsService = userDetailsService;
        this.audit = audit;
        this.allowedOrigins = Arrays.stream(allowedOrigins).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, CsrfTokenRepository csrfTokenRepository) throws Exception {
        http
                .cors(Customizer.withDefaults())
                // CSRF ligado: o cookie de sessão vai junto automaticamente em qualquer requisição
                // ao domínio da API, então sem o token um site malicioso poderia lançar gastos
                // ou trocar a senha em nome de quem está logado. O token fica na sessão e o front
                // o obtém em GET /api/auth/csrf.
                .csrf(csrf -> csrf.csrfTokenRepository(csrfTokenRepository))
                .userDetailsService(userDetailsService)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers("/api/auth/login", "/api/auth/register").permitAll()
                        // Health check para o Docker/hospedagem. Só diz UP/DOWN, sem detalhes,
                        // e o nginx do front não repassa /actuator para fora.
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                        // Sem isso, um erro numa rota pública (ex.: 400) virava 401 para quem não
                        // está logado, porque o redirecionamento interno para /error exigia sessão.
                        .requestMatchers("/error").permitAll()
                        // Documentação da API (só existe com springdoc ligado: fora do perfil prod).
                        .requestMatchers(HttpMethod.GET, "/api/docs", "/api/docs/**", "/swagger-ui/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole(ADMIN.name())
                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) ->
                                writeError(response, HttpServletResponse.SC_UNAUTHORIZED, null,
                                        "Sessão expirada ou inexistente. Entre novamente."))
                        .accessDeniedHandler((request, response, e) -> {
                            if (e instanceof CsrfException) {
                                // Acontece também com quem só deixou a página aberta até a sessão
                                // expirar (o front pega um token novo e repete): por isso é INFO.
                                audit.csrfRejected(request.getMethod(), request.getRequestURI(), request.getRemoteAddr());
                                // "code" permite ao front buscar um token novo e repetir a requisição.
                                writeError(response, HttpServletResponse.SC_FORBIDDEN, "CSRF",
                                        "Token de segurança inválido ou ausente. Recarregue a página.");
                            } else {
                                audit.accessDenied(request.getMethod(), request.getRequestURI(),
                                        currentUserId(), request.getRemoteAddr());
                                writeError(response, HttpServletResponse.SC_FORBIDDEN, null, "Acesso negado.");
                            }
                        })
                );

        return http.build();
    }

    @Bean
    public CsrfTokenRepository csrfTokenRepository() {
        return new HttpSessionCsrfTokenRepository();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        // Vem de app.cors.allowed-origins (APP_CORS_ALLOWED_ORIGINS em produção).
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        // Só o que o front realmente manda, incluindo o header do token CSRF.
        config.setAllowedHeaders(List.of("Content-Type", "Accept", "X-CSRF-TOKEN"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    private static Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof User user ? user.getId() : null;
    }

    // Mesmo formato de erro do GlobalExceptionHandler: {"error": "..."}.
    // As mensagens são constantes deste arquivo, sem aspas nem barras para escapar.
    private static void writeError(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        String body = code == null
                ? "{\"error\":\"" + message + "\"}"
                : "{\"error\":\"" + message + "\",\"code\":\"" + code + "\"}";
        response.getWriter().write(body);
    }
}
