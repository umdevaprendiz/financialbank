package com.example.financialbank.service;

import com.example.financialbank.dto.request.ChangePasswordDTO;
import com.example.financialbank.dto.request.RegisterUserDTO;
import com.example.financialbank.enums.Role;
import com.example.financialbank.exception.BusinessException;
import com.example.financialbank.model.User;
import com.example.financialbank.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

import static com.example.financialbank.validation.StrongPasswordValidator.exceedsMaxBytes;

@Service
@Primary
@Transactional(readOnly = true)
public class UserService implements UserDetailsService {

    private static final String EMAIL_EM_USO = "Email já cadastrado.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CategoryService categoryService;
    private final Clock clock;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       CategoryService categoryService, Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.categoryService = categoryService;
        this.clock = clock;
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return userRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado"));
    }

    // Recebe um DTO, nunca a entidade User direto do cliente — aceitar User inteiro
    // permitiria o cliente mandar id/role/ativo no corpo da requisição e sobrescrever
    // outro usuário existente ou se auto-promover a ADMIN.
    @Transactional
    public User registerUser(RegisterUserDTO dto) {
        String email = normalizeEmail(dto.email());

        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(EMAIL_EM_USO);
        }

        User user = new User();
        user.setNome(dto.nome().trim());
        user.setDataNascimento(dto.dataNascimento());
        user.setEmail(email);
        user.setSenha(passwordEncoder.encode(dto.senha()));
        user.setRole(Role.USER);
        user.setAtualizadoEm(LocalDateTime.now(clock));
        user.setTermosAceitosEm(LocalDateTime.now(clock));
        user.setAvatar(dto.avatar());

        User saved;
        try {
            // saveAndFlush: o INSERT acontece aqui dentro, então dá para traduzir o erro.
            // Dois cadastros com o mesmo e-mail ao mesmo tempo passam juntos pelo existsByEmail;
            // o índice único do banco barra o segundo, que recebe a mesma mensagem amigável.
            saved = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(EMAIL_EM_USO);
        }
        categoryService.createDefaults(saved);
        return saved;
    }

    // O User que vem da sessão é uma cópia desserializada (pode estar desatualizada),
    // então a senha atual é conferida e trocada no registro carregado do banco.
    @Transactional
    public void changePassword(Long userId, ChangePasswordDTO dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));

        if (exceedsMaxBytes(dto.senhaAtual()) || !passwordEncoder.matches(dto.senhaAtual(), user.getSenha())) {
            throw new BusinessException("Senha atual incorreta.");
        }
        if (passwordEncoder.matches(dto.novaSenha(), user.getSenha())) {
            throw new BusinessException("A nova senha precisa ser diferente da atual.");
        }

        user.setSenha(passwordEncoder.encode(dto.novaSenha()));
        user.setAtualizadoEm(LocalDateTime.now(clock));
    }
}
