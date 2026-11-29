package com.example.financialbank.controller;

import com.example.financialbank.dto.request.ChangePasswordDTO;
import com.example.financialbank.dto.request.DeleteAccountDTO;
import com.example.financialbank.dto.request.UpdateProfileDTO;
import com.example.financialbank.dto.response.DataExportView;
import com.example.financialbank.dto.response.UserView;
import com.example.financialbank.exception.BusinessException;
import com.example.financialbank.exception.TooManyRequestsException;
import com.example.financialbank.model.User;
import com.example.financialbank.security.RateLimiter;
import com.example.financialbank.security.SecurityAudit;
import com.example.financialbank.security.SessionRevoker;
import com.example.financialbank.service.AccountService;
import com.example.financialbank.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDate;
import java.util.function.Supplier;

import static com.example.financialbank.security.RateLimiter.Rule.PASSWORD_CHECK_USER;

// Ações sobre a própria conta. Sempre usa o usuário da sessão, nunca um id vindo do cliente.
@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final UserService userService;
    private final AccountService accountService;
    private final SessionRevoker sessionRevoker;
    private final RateLimiter rateLimiter;
    private final SecurityAudit audit;
    private final Clock clock;

    public AccountController(UserService userService, AccountService accountService,
                             SessionRevoker sessionRevoker, RateLimiter rateLimiter,
                             SecurityAudit audit, Clock clock) {
        this.userService = userService;
        this.accountService = accountService;
        this.sessionRevoker = sessionRevoker;
        this.rateLimiter = rateLimiter;
        this.audit = audit;
        this.clock = clock;
    }

    @GetMapping
    public UserView get(@AuthenticationPrincipal User user) {
        return accountService.get(user.getId());
    }

    @PutMapping("/profile")
    public UserView updateProfile(@AuthenticationPrincipal User user, @Valid @RequestBody UpdateProfileDTO dto) {
        return accountService.updateProfile(user.getId(), dto);
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal User user,
                                               @Valid @RequestBody ChangePasswordDTO dto,
                                               HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        checkingPassword(user, ip, () -> {
            userService.changePassword(user.getId(), dto);
            return null;
        });
        audit.passwordChanged(user.getId(), ip);

        // Senha nova: derruba as outras sessões dessa conta (outros aparelhos) e troca o id
        // da sessão atual. A ordem importa: o banco ainda conhece a sessão atual pelo id antigo,
        // então ela é poupada antes de ganhar o id novo.
        sessionRevoker.revokeAllExcept(user.getEmail(), request.getSession().getId());
        request.changeSessionId();

        return ResponseEntity.noContent().build();
    }

    // LGPD: a pessoa baixa uma cópia de tudo o que está guardado sobre ela.
    @GetMapping("/export")
    public ResponseEntity<DataExportView> export(@AuthenticationPrincipal User user) {
        String filename = "financialbank-meus-dados-" + LocalDate.now(clock) + ".json";
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
            .body(accountService.export(user.getId()));
    }

    // LGPD: exclusão definitiva da conta e de todos os dados. Pede a senha de novo.
    @DeleteMapping
    public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal User user,
                                              @Valid @RequestBody DeleteAccountDTO dto,
                                              HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        String email = checkingPassword(user, ip, () -> accountService.deleteAccount(user.getId(), dto.senha()));
        audit.accountDeleted(user.getId(), ip);

        // Sai de todos os aparelhos, inclusive deste.
        sessionRevoker.revokeAll(email);
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.noContent().build();
    }

    // Limite por conta: uma sessão roubada não vira um jeito de adivinhar a senha atual.
    private <T> T checkingPassword(User user, String ip, Supplier<T> action) {
        String key = String.valueOf(user.getId());
        if (rateLimiter.isBlocked(PASSWORD_CHECK_USER, key)) {
            throw new TooManyRequestsException("Muitas tentativas. Tente novamente em alguns minutos.");
        }
        T result;
        try {
            result = action.get();
        } catch (BusinessException e) {
            audit.passwordCheckFailed(user.getId(), ip);
            if (rateLimiter.hit(PASSWORD_CHECK_USER, key)) audit.limitReached(PASSWORD_CHECK_USER, key, ip);
            throw e;
        }
        rateLimiter.reset(PASSWORD_CHECK_USER, key);
        return result;
    }
}
