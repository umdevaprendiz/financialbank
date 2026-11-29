package com.example.financialbank.dto.response;

import com.example.financialbank.model.User;

import java.time.LocalDate;

// O que a API devolve sobre a própria conta. Nunca devolver a entidade User:
// ela carrega senha (hash), papel, relacionamentos e o que mais for adicionado depois.
public record UserView(Long id, String nome, String email, LocalDate dataNascimento) {

    public static UserView of(User user) {
        return new UserView(user.getId(), user.getNome(), user.getEmail(), user.getDataNascimento());
    }
}
