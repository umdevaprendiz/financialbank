package com.example.financialbank.configuration;

import com.example.financialbank.exception.TooManyRequestsException;
import com.example.financialbank.model.User;
import com.example.financialbank.security.RateLimiter;
import com.example.financialbank.security.SecurityAudit;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Set;

import static com.example.financialbank.security.RateLimiter.Rule.WRITE_USER;
import static com.example.financialbank.security.RateLimiter.Rule.WRITE_USER_DAY;

// Limite geral de gravações por conta: uma sessão (ou um script com o cookie de alguém)
// não consegue encher o banco de gastos, categorias ou orçamentos. Os limites ficam bem
// acima do uso normal (ver RateLimiter.Rule.WRITE_USER*). Leitura (GET) não conta.
@Configuration
public class WriteRateLimitConfig implements WebMvcConfigurer {

    private static final Set<String> WRITE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final RateLimiter rateLimiter;
    private final SecurityAudit audit;

    public WriteRateLimitConfig(RateLimiter rateLimiter, SecurityAudit audit) {
        this.rateLimiter = rateLimiter;
        this.audit = audit;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if (!WRITE_METHODS.contains(request.getMethod())) return true;
                Long userId = currentUserId();
                // Sem login (cadastro, login): esses já têm limite próprio por IP e por e-mail.
                if (userId == null) return true;

                String key = String.valueOf(userId);
                if (rateLimiter.isBlocked(WRITE_USER, key) || rateLimiter.isBlocked(WRITE_USER_DAY, key)) {
                    throw new TooManyRequestsException("Muitas alterações em pouco tempo. Espere um pouco e tente de novo.");
                }
                String ip = request.getRemoteAddr();
                if (rateLimiter.hit(WRITE_USER, key)) audit.limitReached(WRITE_USER, key, ip);
                if (rateLimiter.hit(WRITE_USER_DAY, key)) audit.limitReached(WRITE_USER_DAY, key, ip);
                return true;
            }
        }).addPathPatterns("/api/**");
    }

    private static Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof User user ? user.getId() : null;
    }
}
