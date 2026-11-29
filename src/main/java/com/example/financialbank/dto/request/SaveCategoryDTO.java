package com.example.financialbank.dto.request;

import com.example.financialbank.enums.CategoryIcon;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SaveCategoryDTO(
    @NotBlank @Size(max = 40) String name,
    @NotNull @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Use uma cor no formato #RRGGBB.") String color,
    @NotNull CategoryIcon icon
) {}
