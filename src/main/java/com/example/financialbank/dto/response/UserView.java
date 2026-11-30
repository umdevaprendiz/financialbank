package com.example.financialbank.dto.response;

import com.example.financialbank.enums.AvatarColor;
import com.example.financialbank.enums.Role;
import com.example.financialbank.model.User;

import java.time.LocalDate;

// O que a API devolve sobre a própria conta. Nunca devolver a entidade User:
// ela carrega senha (hash), relacionamentos e o que mais for adicionado depois.
// "admin" só serve para o front mostrar o menu; quem protege as rotas é o Spring Security.
public record UserView(Long id, String nome, String email, LocalDate dataNascimento, boolean admin,
                       AvatarColor avatar) {

    public static UserView of(User user) {
        return new UserView(user.getId(), user.getNome(), user.getEmail(), user.getDataNascimento(),
            user.getRole() == Role.ADMIN, user.getAvatar());
    }
}
