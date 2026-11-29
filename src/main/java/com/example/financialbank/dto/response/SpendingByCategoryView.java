package com.example.financialbank.dto.response;

import com.example.financialbank.enums.CategoryIcon;

import java.math.BigDecimal;

// categoryId nulo = gastos sem categoria.
public record SpendingByCategoryView(Long categoryId, String name, String color, CategoryIcon icon,
                                     BigDecimal total, long count) {}
