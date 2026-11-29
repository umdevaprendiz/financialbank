package com.example.financialbank.dto.response;

import com.example.financialbank.enums.CategoryIcon;
import com.example.financialbank.model.Category;

public record CategoryView(Long id, String name, String color, CategoryIcon icon) {

    public static CategoryView of(Category category) {
        return category == null ? null
            : new CategoryView(category.getId(), category.getName(), category.getColor(), category.getIcon());
    }
}
