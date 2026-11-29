package com.example.financialbank.repository;

import com.example.financialbank.model.RecurringExpense;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RecurringExpenseRepository extends JpaRepository<RecurringExpense, Long> {

    @EntityGraph(attributePaths = "category")
    List<RecurringExpense> findByUserIdOrderByDayOfMonthAscIdAsc(Long userId);

    @EntityGraph(attributePaths = "category")
    Optional<RecurringExpense> findByIdAndUserId(Long id, Long userId);

    // Todos os ativos de todo mundo, para o agendador diário.
    @EntityGraph(attributePaths = {"category", "user"})
    List<RecurringExpense> findByActiveTrue();

    // "Reserva" o lançamento do mês: só uma execução (de uma instância) consegue mudar a
    // linha de "não lançado" para "lançado em <mês>". Quem recebe 0 não lança.
    @Modifying
    @Query("""
        update RecurringExpense r set r.lastPostedMonth = :month
        where r.id = :id and (r.lastPostedMonth is null or r.lastPostedMonth <> :month)
        """)
    int claimMonth(@Param("id") Long id, @Param("month") String month);
}
