package com.example.financialbank.controller;

import com.example.financialbank.dto.request.LoginRequestDTO;
import com.example.financialbank.dto.response.UserView;
import com.example.financialbank.exception.TooManyRequestsException;
import com.example.financialbank.model.User;
import com.example.financialbank.security.RateLimiter;
import com.example.financialbank.security.SecurityAudit;
import com.example.financialbank.service.AccountService;
import com.example.financialbank.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

import static com.example.financialbank.security.RateLimiter.Rule.LOGIN_EMAIL;
import static com.example.financialbank.security.RateLimiter.Rule.LOGIN_IP;
import static com.example.financialbank.validation.StrongPasswordValidator.exceedsMaxBytes;

@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    private final AuthenticationManager authenticationManager;
    private final RateLimiter rateLimiter;
    private final CsrfTokenRepository csrfTokenRepository;
    private final AccountService accountService;
    private final SecurityAudit audit;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public AuthApiController(AuthenticationManager authenticationManager, RateLimiter rateLimiter,
                             CsrfTokenRepository csrfTokenRepository, AccountService accountService,
                             SecurityAudit audit) {
        this.authenticationManager = authenticationManager;
        this.rateLimiter = rateLimiter;
        this.csrfTokenRepository = csrfTokenRepository;
        this.accountService = accountService;
        this.audit = audit;
    }

    // O front busca o token aqui e manda de volta no header indicado em toda requisição
    // que altera algo (POST, PUT, PATCH, DELETE).
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequestDTO body,
                                   HttpServletRequest request, HttpServletResponse response) {
        String email = UserService.normalizeEmail(body.email());
        String ip = request.getRemoteAddr();

        // Por e-mail: protege uma conta específica. Por IP: freia quem testa muitos e-mails.
        if (rateLimiter.isBlocked(LOGIN_EMAIL, email) || rateLimiter.isBlocked(LOGIN_IP, ip)) {
            throw new TooManyRequestsException("Muitas tentativas. Tente novamente em alguns minutos.");
        }

        // Senha acima do limite do BCrypt nunca pertence a uma conta: é só credencial errada
        // (sem este teste, o BCrypt lançaria exceção e a resposta viraria 500).
        if (exceedsMaxBytes(body.password())) {
            return invalidCredentials(email, ip);
        }

        Authentication auth;
        try {
            auth = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, body.password()));
        } catch (AuthenticationException e) {
            return invalidCredentials(email, ip);
        }

        // Só zera o contador do e-mail: zerar o do IP deixaria alguém "limpar" o próprio
        // histórico entrando na própria conta entre uma rodada de tentativas e outra.
        rateLimiter.reset(LOGIN_EMAIL, email);
        startAuthenticatedSession(auth, request, response);
        if (auth.getPrincipal() instanceof User user) {
            audit.loginSucceeded(user.getId(), ip);
        }
        return ResponseEntity.ok(Map.of("email", auth.getName()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        // getSession(false): não cria uma sessão nova só para destruí-la em seguida.
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.noContent().build();
    }

    // Lê do banco, não da cópia guardada na sessão: o nome trocado aparece na hora,
    // sem precisar entrar de novo.
    @GetMapping("/me")
    public ResponseEntity<UserView> me(@AuthenticationPrincipal User user) {
        if (user == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(accountService.get(user.getId()));
    }

    private ResponseEntity<Map<String, String>> invalidCredentials(String email, String ip) {
        audit.loginFailed(email, ip);
        if (rateLimiter.hit(LOGIN_EMAIL, email)) audit.limitReached(LOGIN_EMAIL, email, ip);
        if (rateLimiter.hit(LOGIN_IP, ip)) audit.limitReached(LOGIN_IP, ip, ip);
        return ResponseEntity.status(401).body(Map.of("error", "Credenciais inválidas"));
    }

    private void startAuthenticatedSession(Authentication auth, HttpServletRequest request, HttpServletResponse response) {
        // Proteção contra fixação de sessão: se já existia uma sessão (por exemplo, a anônima
        // criada para guardar o token CSRF), ela ganha um id novo. Sem isso, quem conseguisse
        // plantar um id de sessão conhecido no navegador da vítima herdaria o login dela.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        // Token CSRF novo para a sessão autenticada; o de antes do login deixa de valer.
        csrfTokenRepository.saveToken(null, request, response);
    }
}
