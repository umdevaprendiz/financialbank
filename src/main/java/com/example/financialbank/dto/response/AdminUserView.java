package com.example.financialbank.dto.response;

import com.example.financialbank.model.User;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Visão de um usuário para a área de administração: dados da conta, nada de finanças.
public record AdminUserView(
    Long id,
    String nome,
    String email,
    LocalDate dataNascimento,
    String role,
    boolean ativo,
    LocalDateTime atualizadoEm
) {

    public static AdminUserView of(User user) {
        return new AdminUserView(
            user.getId(),
            user.getNome(),
            user.getEmail(),
            user.getDataNascimento(),
            user.getRole() == null ? null : user.getRole().name(),
            user.isAtivo(),
            user.getAtualizadoEm()
        );
    }
}
