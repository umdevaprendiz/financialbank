package com.example.financialbank.dto.response;

import com.example.financialbank.enums.AvatarColor;
import com.example.financialbank.model.User;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Visão de um usuário para a área de administração: dados da conta, nada de finanças.
// criadoEm é o momento do aceite dos termos no cadastro (null em contas anteriores à V12).
public record AdminUserView(
    Long id,
    String nome,
    String email,
    LocalDate dataNascimento,
    String role,
    boolean ativo,
    LocalDateTime atualizadoEm,
    LocalDateTime criadoEm,
    AvatarColor avatar
) {

    public static AdminUserView of(User user) {
        return new AdminUserView(
            user.getId(),
            user.getNome(),
            user.getEmail(),
            user.getDataNascimento(),
            user.getRole() == null ? null : user.getRole().name(),
            user.isAtivo(),
            user.getAtualizadoEm(),
            user.getTermosAceitosEm(),
            user.getAvatar()
        );
    }
}
