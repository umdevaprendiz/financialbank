package com.example.financialbank.dto.request;

import jakarta.validation.constraints.NotBlank;

// Excluir a conta pede a senha de novo: uma sessão esquecida aberta não basta para apagar tudo.
public record DeleteAccountDTO(@NotBlank String senha) {}
