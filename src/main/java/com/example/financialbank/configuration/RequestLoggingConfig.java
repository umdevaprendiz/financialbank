package com.example.financialbank.configuration;

import com.example.financialbank.model.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

// Coloca em toda linha de log da requisição um requestId e o id do usuário logado (MDC).
// Com os logs em JSON (perfil prod), dá para filtrar tudo o que aconteceu numa requisição
// ou com uma pessoa. O requestId vem do nginx (X-Request-Id) quando existe, para casar o
// log do proxy com o da API, e volta na resposta para quem for reportar um erro.
@Configuration
public class RequestLoggingConfig {

    static final String HEADER = "X-Request-Id";
    // Só aceita do cliente um id "comportado": nada de quebrar o log com texto arbitrário.
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9-]{8,64}");

    @Bean
    public FilterRegistrationBean<OncePerRequestFilter> requestIdAndUserInLogs() {
        OncePerRequestFilter filter = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
                String incoming = request.getHeader(HEADER);
                String requestId = incoming != null && SAFE_ID.matcher(incoming).matches()
                    ? incoming : UUID.randomUUID().toString();
                MDC.put("requestId", requestId);
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth != null && auth.getPrincipal() instanceof User user && user.getId() != null) {
                    MDC.put("userId", String.valueOf(user.getId()));
                }
                response.setHeader(HEADER, requestId);
                try {
                    chain.doFilter(request, response);
                } finally {
                    MDC.remove("requestId");
                    MDC.remove("userId");
                }
            }
        };
        FilterRegistrationBean<OncePerRequestFilter> registration = new FilterRegistrationBean<>(filter);
        // Depois do Spring Security (ordem -100), para já saber quem está logado.
        registration.setOrder(0);
        return registration;
    }
}
