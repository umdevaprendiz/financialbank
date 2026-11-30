package com.example.financialbank.dto.request;

import com.example.financialbank.enums.AvatarColor;
import com.example.financialbank.validation.StrongPassword;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record RegisterUserDTO(
    @NotBlank @Size(max = 120) String nome,
    @NotNull @Past LocalDate dataNascimento,
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @StrongPassword String senha,
    // LGPD: sem aceitar os Termos e a Política de Privacidade, a conta não é criada.
    @AssertTrue(message = "É preciso aceitar os Termos de Uso e a Política de Privacidade.") Boolean aceitouTermos,
    // Opcional: sem cor, a pessoa aparece com as iniciais.
    AvatarColor avatar
) {}
