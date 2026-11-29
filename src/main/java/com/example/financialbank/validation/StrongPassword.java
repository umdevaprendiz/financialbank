package com.example.financialbank.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// Regra única de senha para cadastro, troca de senha e edição pelo admin.
// null e vazio passam, como no @Email: combine com @NotBlank quando o campo for obrigatório.
@Documented
@Constraint(validatedBy = StrongPasswordValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface StrongPassword {

    String message() default "A senha precisa ter de 8 a 72 caracteres, com pelo menos uma letra e um número, e não pode ser uma senha comum.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
