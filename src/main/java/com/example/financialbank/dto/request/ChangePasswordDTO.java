package com.example.financialbank.dto.request;

import com.example.financialbank.validation.StrongPassword;
import jakarta.validation.constraints.NotBlank;

public record ChangePasswordDTO(
    @NotBlank String senhaAtual,
    @NotBlank @StrongPassword String novaSenha
) {}
