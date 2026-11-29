package com.example.financialbank.controller;

import com.example.financialbank.dto.request.RegisterUserDTO;
import com.example.financialbank.dto.response.UserView;
import com.example.financialbank.exception.TooManyRequestsException;
import com.example.financialbank.model.User;
import com.example.financialbank.security.RateLimiter;
import com.example.financialbank.security.SecurityAudit;
import com.example.financialbank.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.example.financialbank.security.RateLimiter.Rule.REGISTER_IP;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final RateLimiter rateLimiter;
    private final SecurityAudit audit;

    public AuthController(UserService userService, RateLimiter rateLimiter, SecurityAudit audit) {
        this.userService = userService;
        this.rateLimiter = rateLimiter;
        this.audit = audit;
    }

    @PostMapping("/register")
    public ResponseEntity<UserView> createUser(@Valid @RequestBody RegisterUserDTO dto, HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        if (rateLimiter.isBlocked(REGISTER_IP, ip)) {
            throw new TooManyRequestsException("Muitos cadastros a partir desta rede. Tente novamente mais tarde.");
        }
        // Conta toda tentativa válida, inclusive e-mail repetido: também freia quem usa o
        // cadastro para descobrir quais e-mails já têm conta.
        if (rateLimiter.hit(REGISTER_IP, ip)) audit.limitReached(REGISTER_IP, ip, ip);

        User user = userService.registerUser(dto);
        audit.registered(user.getId(), ip);
        return ResponseEntity.status(201).body(UserView.of(user));
    }
}
