package com.example.financialbank.controller;

import com.example.financialbank.dto.request.SaveCategoryDTO;
import com.example.financialbank.dto.response.CategoryView;
import com.example.financialbank.model.User;
import com.example.financialbank.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/finance/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<CategoryView> list(@AuthenticationPrincipal User user) {
        return categoryService.list(user);
    }

    @PostMapping
    public ResponseEntity<CategoryView> create(@AuthenticationPrincipal User user, @Valid @RequestBody SaveCategoryDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.create(user, dto));
    }

    @PutMapping("/{id}")
    public CategoryView update(@AuthenticationPrincipal User user, @PathVariable Long id,
                               @Valid @RequestBody SaveCategoryDTO dto) {
        return categoryService.update(user, id, dto);
    }

    // ?moveTo=ID leva os gastos para outra categoria; sem ele, ficam sem categoria.
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id,
                                       @RequestParam(required = false) Long moveTo) {
        categoryService.delete(user, id, moveTo);
        return ResponseEntity.noContent().build();
    }

    // Sugestão para o formulário de gasto. {"category": null} quando não há palpite bom.
    @GetMapping("/suggestion")
    public Map<String, CategoryView> suggest(@AuthenticationPrincipal User user,
                                             @RequestParam(defaultValue = "") String description) {
        String text = description.length() > 200 ? description.substring(0, 200) : description;
        return Collections.singletonMap("category", categoryService.suggest(user, text).orElse(null));
    }
}
