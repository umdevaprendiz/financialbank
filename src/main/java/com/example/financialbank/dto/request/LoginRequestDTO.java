package com.example.financialbank.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequestDTO(
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank String password
) {}
