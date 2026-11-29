package com.example.financialbank.repository;

import com.example.financialbank.dto.request.ExpenseFilter;
import com.example.financialbank.model.ExpenseEntry;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

// Monta o WHERE do histórico só com os filtros que vieram. O usuário entra sempre.
public final class ExpenseSpecifications {

    private ExpenseSpecifications() {
    }

    public static Specification<ExpenseEntry> forUser(Long userId, ExpenseFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            where.add(cb.equal(root.get("user").get("id"), userId));
            if (filter.start() != null) {
                where.add(cb.greaterThanOrEqualTo(root.get("dateCreation"), filter.start()));
            }
            if (filter.end() != null) {
                where.add(cb.lessThan(root.get("dateCreation"), filter.end()));
            }
            if (filter.uncategorized()) {
                where.add(cb.isNull(root.get("category")));
            } else if (filter.categoryId() != null) {
                where.add(cb.equal(root.get("category").get("id"), filter.categoryId()));
            }
            if (filter.method() != null) {
                where.add(cb.equal(root.get("paymentMethod"), filter.method()));
            }
            if (filter.worthIt() != null) {
                where.add(cb.equal(root.get("worthIt"), filter.worthIt()));
            }
            if (filter.query() != null && !filter.query().isBlank()) {
                // A collation da coluna já ignora maiúscula e acento ("cafe" acha "Café").
                String pattern = "%" + escapeLike(filter.query().trim()) + "%";
                where.add(cb.or(
                    cb.like(root.get("description"), pattern, '\\'),
                    cb.like(root.get("reason"), pattern, '\\')));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
