package com.example.financialbank.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Locale;

// Registro de segurança: tudo o que ajuda a perceber e investigar uma tentativa de invasão
// (senha errada, limite de tentativas atingido, token CSRF recusado, acesso negado) e as
// ações sensíveis sobre a conta. Fica num logger próprio, "financialbank.security", para
// filtrar no log: docker compose logs app | grep financialbank.security
//
// Nunca registra senha nem token. O e-mail sai mascarado (an***@gmail.com): dá para ver que
// uma conta está sendo atacada sem espalhar o endereço inteiro pelo log.
@Component
public class SecurityAudit {

    private static final Logger log = LoggerFactory.getLogger("financialbank.security");
    private static final int MAX_FIELD = 120;

    public void loginFailed(String email, String ip) {
        log.warn("Login recusado (senha errada ou conta inexistente) email={} ip={}", mask(email), clean(ip));
    }

    public void loginSucceeded(Long userId, String ip) {
        log.info("Login userId={} ip={}", userId, clean(ip));
    }

    public void registered(Long userId, String ip) {
        log.info("Conta criada userId={} ip={}", userId, clean(ip));
    }

    // Chamado uma vez, quando a tentativa que estoura o limite acontece (não a cada pedido
    // bloqueado depois), para um ataque não encher o log com a mesma linha.
    public void limitReached(RateLimiter.Rule rule, String key, String ip) {
        String subject = switch (rule) {
            case LOGIN_EMAIL -> "email=" + mask(key);
            case WRITE_USER, WRITE_USER_DAY, PASSWORD_CHECK_USER -> "userId=" + clean(key);
            default -> "";
        };
        log.warn("Limite de tentativas atingido regra={} {} ip={}", rule, subject, clean(ip));
    }

    public void passwordCheckFailed(Long userId, String ip) {
        log.warn("Senha atual recusada userId={} ip={}", userId, clean(ip));
    }

    public void passwordChanged(Long userId, String ip) {
        log.info("Senha trocada userId={} ip={}", userId, clean(ip));
    }

    public void accountDeleted(Long userId, String ip) {
        log.info("Conta excluída userId={} ip={}", userId, clean(ip));
    }

    public void csrfRejected(String method, String path, String ip) {
        log.info("Token CSRF recusado {} {} ip={}", clean(method), clean(path), clean(ip));
    }

    public void accessDenied(String method, String path, Long userId, String ip) {
        log.warn("Acesso negado {} {} userId={} ip={}", clean(method), clean(path), userId, clean(ip));
    }

    // "ana.souza@gmail.com" -> "an***@gmail.com". Sem "@" (não é e-mail): só "***".
    static String mask(String email) {
        if (email == null || email.isBlank()) return "-";
        String value = clean(email).toLowerCase(Locale.ROOT);
        int at = value.lastIndexOf('@');
        if (at <= 0) return "***";
        String local = value.substring(0, at);
        String visible = local.length() <= 2 ? local.substring(0, 1) : local.substring(0, 2);
        return visible + "***" + value.substring(at);
    }

    // Quebra de linha e caracteres de controle viram "_": quem digita o e-mail não consegue
    // forjar uma linha falsa no log. Também corta valores enormes.
    static String clean(String value) {
        if (value == null) return "-";
        String trimmed = value.length() > MAX_FIELD ? value.substring(0, MAX_FIELD) + "..." : value;
        StringBuilder out = new StringBuilder(trimmed.length());
        trimmed.codePoints().forEach(c -> out.appendCodePoint(Character.isISOControl(c) ? '_' : c));
        return out.toString();
    }
}
