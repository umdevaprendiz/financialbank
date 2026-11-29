package com.example.financialbank.dto.request;

import com.example.financialbank.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

// O que o admin pode mudar num usuário. Campos nulos ou vazios ficam como estão.
public record UserUpdateDTO(
    @Size(max = 120) String nome,
    @Email @Size(max = 254) String email,
    @StrongPassword String senha
) {}
