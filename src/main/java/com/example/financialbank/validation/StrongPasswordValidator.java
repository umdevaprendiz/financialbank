package com.example.financialbank.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

public class StrongPasswordValidator implements ConstraintValidator<StrongPassword, String> {

    static final int MIN_LENGTH = 8;
    // O BCrypt ignora tudo depois do 72º byte: duas senhas diferentes a partir dali
    // virariam a mesma. Conta bytes (UTF-8), não caracteres — acento ocupa 2 bytes.
    static final int MAX_BYTES = 72;

    // Senhas muito usadas que passariam na regra de letra + número.
    private static final Set<String> COMMON = Set.of(
        "senha123", "senha1234", "senha12345", "mudar123", "password1", "password123",
        "abc12345", "abcd1234", "qwerty123", "qwerty12", "a1b2c3d4", "12345abc",
        "123456ab", "1234abcd", "brasil123", "iloveyou1", "admin123", "admin1234"
    );

    // Nenhuma senha aceita no cadastro passa disso. No login e na troca de senha, uma senha
    // maior é recusada antes do BCrypt, que lança exceção (viraria erro 500) em vez de
    // simplesmente não bater.
    public static boolean exceedsMaxBytes(String value) {
        return value != null && value.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES;
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isEmpty()) return true;
        if (value.length() < MIN_LENGTH) return false;
        if (exceedsMaxBytes(value)) return false;
        if (value.chars().noneMatch(Character::isLetter)) return false;
        if (value.chars().noneMatch(Character::isDigit)) return false;
        return !COMMON.contains(value.toLowerCase(Locale.ROOT));
    }
}
