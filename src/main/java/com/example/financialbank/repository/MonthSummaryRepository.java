package com.example.financialbank.repository;

import com.example.financialbank.model.MonthSummary;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MonthSummaryRepository extends JpaRepository<MonthSummary, Long> {

    List<MonthSummary> findByUserIdOrderByMonthDesc(Long userId, Pageable limit);

    Optional<MonthSummary> findByUserIdAndMonth(Long userId, String month);

    // Quem gastou algo no mês e ainda não tem o resumo dele.
    @Query(value = """
        select distinct e.user_id from expense_entries e
        where e.date_creation >= :start and e.date_creation < :end
          and not exists (select 1 from month_summaries s where s.user_id = e.user_id and s.month = :month)
        """, nativeQuery = true)
    List<Long> usersWithoutSummary(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end,
                                   @Param("month") String month);
}
