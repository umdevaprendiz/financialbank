package com.example.financialbank.enums;

// Ícones que o front sabe desenhar. Fica no banco como texto (VARCHAR), não como ENUM do
// MySQL: incluir um ícone novo não precisa de migration.
public enum CategoryIcon {
    FOOD,
    TRANSPORT,
    HOME,
    FUN,
    HEALTH,
    SUBSCRIPTION,
    EDUCATION,
    SHOPPING,
    PET,
    GIFT,
    TRAVEL,
    OTHER
}
