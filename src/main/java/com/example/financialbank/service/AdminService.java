package com.example.financialbank.service;

import com.example.financialbank.dto.request.UserUpdateDTO;
import com.example.financialbank.exception.BusinessException;
import com.example.financialbank.model.User;
import com.example.financialbank.repository.UserRepository;
import com.example.financialbank.security.SessionRevoker;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class AdminService {

    private final UserRepository repository;
    private final PasswordEncoder encoder;
    private final SessionRevoker sessionRevoker;
    private final Clock clock;

    public AdminService(UserRepository repository, PasswordEncoder encoder, SessionRevoker sessionRevoker, Clock clock) {
        this.repository = repository;
        this.encoder = encoder;
        this.sessionRevoker = sessionRevoker;
        this.clock = clock;
    }

    public List<User> listarUsuarios() {
        return repository.findAll(Sort.by("id"));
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

        user.setAtualizadoEm(LocalDateTime.now(clock));
        User salvo;
        try {
            // Mesmo caso do cadastro: duas edições simultâneas para o mesmo e-mail.
            salvo = repository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("Email já está em uso");
        }

        if (derrubarSessoes) {
            sessionRevoker.revokeAll(emailAnterior);
        }
        return salvo;
    }

    @Transactional
    public User bloquearUsuario(Long id, User quemPediu) {
        recusarSeForAPropriaConta(id, quemPediu, "bloquear");
        User user = buscarPorId(id);
        user.setAtivo(false);
        user.setAtualizadoEm(LocalDateTime.now(clock));
        // Bloquear sem derrubar a sessão deixava a pessoa usando o app até a sessão expirar.
        sessionRevoker.revokeAll(user.getEmail());
        return user;
    }

    @Transactional
    public User desbloquearUsuario(Long id) {
        User user = buscarPorId(id);
        user.setAtivo(true);
        user.setAtualizadoEm(LocalDateTime.now(clock));
        return user;
    }

    // Gastos e renda do usuário saem junto (ON DELETE CASCADE no banco, migration V4).
    @Transactional
    public void deletarUsuario(Long id, User quemPediu) {
        recusarSeForAPropriaConta(id, quemPediu, "excluir");
        User user = buscarPorId(id);
        repository.delete(user);
        sessionRevoker.revokeAll(user.getEmail());
    }

    // Sem isso, um clique errado deixava o sistema sem ninguém para administrá-lo.
    private static void recusarSeForAPropriaConta(Long id, User quemPediu, String acao) {
        if (quemPediu != null && Objects.equals(id, quemPediu.getId())) {
            throw new BusinessException("Não é possível " + acao + " a própria conta.");
        }
    }
}
