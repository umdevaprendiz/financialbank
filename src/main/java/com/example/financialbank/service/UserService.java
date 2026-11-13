package com.example.financialbank.service;

import com.example.financialbank.configuration.Role;
import com.example.financialbank.dto.ChangePasswordDTO;
import com.example.financialbank.dto.RegisterUserDTO;
import com.example.financialbank.enums.SituationEmail;
import com.example.financialbank.exception.BusinessException;
import com.example.financialbank.model.User;
import com.example.financialbank.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.context.annotation.Primary;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;


@Service
@Primary
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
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
            throw new BusinessException("Email já cadastrado.");
        }

        User user = new User();
        user.setNome(dto.nome().trim());
        user.setDataNascimento(dto.dataNascimento());
        user.setEmail(email);
        user.setSenha(passwordEncoder.encode(dto.senha()));
        user.setRole(Role.USER);
        user.setSituationEmail(SituationEmail.PENDING);

        return userRepository.save(user);
    }

    // O User que vem da sessão é uma cópia desserializada (pode estar desatualizada),
    // então a senha atual é conferida e trocada no registro carregado do banco.
    @Transactional
    public void changePassword(Long userId, ChangePasswordDTO dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));

        if (!passwordEncoder.matches(dto.senhaAtual(), user.getSenha())) {
            throw new BusinessException("Senha atual incorreta.");
        }
        if (passwordEncoder.matches(dto.novaSenha(), user.getSenha())) {
            throw new BusinessException("A nova senha precisa ser diferente da atual.");
        }

        user.setSenha(passwordEncoder.encode(dto.novaSenha()));
        user.setAtualizadoEm(LocalDateTime.now());
        userRepository.save(user);
    }
}
