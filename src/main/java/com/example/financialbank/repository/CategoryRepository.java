package com.example.financialbank.repository;

import com.example.financialbank.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

// Sempre pelo id do usuário da sessão: ninguém enxerga nem usa a categoria de outra pessoa.
public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByUserIdOrderByIdAsc(Long userId);

    Optional<Category> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    // Move os gastos de uma categoria para outra antes de apagar a primeira.
    @Modifying
    @Query("update ExpenseEntry e set e.category = :target where e.user.id = :userId and e.category = :source")
    int moveExpenses(@Param("userId") Long userId, @Param("source") Category source, @Param("target") Category target);
}
