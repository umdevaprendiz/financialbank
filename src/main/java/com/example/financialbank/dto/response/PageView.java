package com.example.financialbank.dto.response;

import org.springframework.data.domain.Page;

import java.util.List;

// Página de resultados num formato próprio e estável. Devolver o Page do Spring direto
// expõe detalhes internos (pageable, sort...) que mudam entre versões.
public record PageView<T>(List<T> items, int page, int size, long totalItems, int totalPages, boolean hasNext) {

    public static <T> PageView<T> of(Page<T> page) {
        return new PageView<>(page.getContent(), page.getNumber(), page.getSize(),
            page.getTotalElements(), page.getTotalPages(), page.hasNext());
    }
}
