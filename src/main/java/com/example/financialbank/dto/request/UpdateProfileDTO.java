package com.example.financialbank.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// O que a própria pessoa pode mudar no perfil. E-mail e senha têm fluxos próprios.
public record UpdateProfileDTO(@NotBlank @Size(max = 120) String nome) {}
