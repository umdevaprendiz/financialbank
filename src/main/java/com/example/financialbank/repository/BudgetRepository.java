package com.example.financialbank.repository;

import com.example.financialbank.model.Budget;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    @EntityGraph(attributePaths = "category")
    List<Budget> findByUserIdOrderByCategoryIdAsc(Long userId);

    @EntityGraph(attributePaths = "category")
    Optional<Budget> findByUserIdAndCategoryId(Long userId, Long categoryId);
}
