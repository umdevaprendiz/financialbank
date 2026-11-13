package com.example.financialbank.service;

import com.example.financialbank.dto.UserUpdateDTO;
import com.example.financialbank.exception.BusinessException;
import com.example.financialbank.model.User;
import com.example.financialbank.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AdminService {

    private final UserRepository repository;
    private final PasswordEncoder encoder;
    private final SessionRevoker sessionRevoker;

    public AdminService(UserRepository repository, PasswordEncoder encoder, SessionRevoker sessionRevoker) {
        this.repository = repository;
        this.encoder = encoder;
        this.sessionRevoker = sessionRevoker;
    }

    public List<User> listarUsuarios() {
        return repository.findAll();
    }

    public User buscarPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));
    }

    @Transactional
    public User editarUsuario(Long id, UserUpdateDTO dto) {
        User user = buscarPorId(id);
        // As sessões ficam indexadas pelo e-mail: guarda o antigo antes de qualquer troca.
        String emailAnterior = user.getEmail();
        boolean derrubarSessoes = false;

        if (dto.nome() != null && !dto.nome().isBlank()) {
            user.setNome(dto.nome().trim());
        }

        if (dto.email() != null && !dto.email().isBlank()) {
            String novoEmail = UserService.normalizeEmail(dto.email());
            if (!novoEmail.equals(emailAnterior)) {
                if (repository.existsByEmail(novoEmail)) {
                    throw new BusinessException("Email já está em uso");
                }
                user.setEmail(novoEmail);
                derrubarSessoes = true;
            }
        }

        if (dto.senha() != null && !dto.senha().isBlank()) {
            user.setSenha(encoder.encode(dto.senha()));
            derrubarSessoes = true;
        }

        user.setAtualizadoEm(LocalDateTime.now());
        User salvo = repository.save(user);

        if (derrubarSessoes) {
            sessionRevoker.revokeAll(emailAnterior);
        }
        return salvo;
    }

    @Transactional
    public User bloquearUsuario(Long id) {
        User user = buscarPorId(id);
        user.setAtivo(false);
        User salvo = repository.save(user);
        // Bloquear sem derrubar a sessão deixava a pessoa usando o app até a sessão expirar.
        sessionRevoker.revokeAll(user.getEmail());
        return salvo;
    }

    @Transactional
    public User desbloquearUsuario(Long id) {
        User user = buscarPorId(id);
        user.setAtivo(true);
        return repository.save(user);
    }

    @Transactional
    public void deletarUsuario(Long id) {
        User user = buscarPorId(id);
        repository.delete(user);
        sessionRevoker.revokeAll(user.getEmail());
    }
}
